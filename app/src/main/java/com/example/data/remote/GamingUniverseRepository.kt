package com.example.data.remote

import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppSettings
import com.example.data.model.GameConfig
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LudoRoom
import com.example.data.model.Tournament
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GamingUniverseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    private fun <T> Flow<T>.logErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeGameConfigs(): Flow<List<GameConfig>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("gameConfigs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, "gameConfigs")
        )
    }

    fun observeAppSettings(): Flow<AppSettings> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("appSettings").document("admob_global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppSettings(id = "admob_global")
                    } else {
                        AppSettings(id = "admob_global")
                    }
                }
                .logErrors(uid, OperationType.GET, "appSettings/admob_global")
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("totalScore", 0L)
                .orderBy("totalScore", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, "leaderboard")
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, "users")
        )
    }

    fun observeAdminAuditLogs(): Flow<List<AdminAuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("adminAuditLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, "adminAuditLogs")
        )
    }

    fun observeTournaments(): Flow<List<Tournament>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tournaments")
                .orderBy("targetStage", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, "tournaments")
        )
    }

    fun observeAdminUsers(): Flow<List<AdminUserRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminUserRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, "admins")
        )
    }

    suspend fun upsertTournament(
        tournamentId: String?,
        title: String,
        gameId: String,
        targetStage: Long,
        prizeDescription: String,
        active: Boolean
    ): Result<Unit> {
        val targetId = tournamentId?.takeIf { it.isNotBlank() } ?: "tour_${System.currentTimeMillis()}"
        val path = "tournaments/$targetId"
        return try {
            val uid = requireUserId()
            require(title.trim().isNotEmpty()) { "Tournament title required" }
            val ref = db.collection("tournaments").document(targetId)
            if (tournamentId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "title" to title.trim().take(100),
                        "gameId" to gameId.trim().take(50),
                        "targetStage" to targetStage.coerceIn(1L, 1000L),
                        "prizeDescription" to prizeDescription.trim().take(250),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to title.trim().take(100),
                        "gameId" to gameId.trim().take(50),
                        "targetStage" to targetStage.coerceIn(1L, 1000L),
                        "prizeDescription" to prizeDescription.trim().take(250),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAdminAction(uid, "UPSERT_TOURNAMENT", path, "title=${title.trim()}, stage=$targetStage")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            val uid = requireUserId()
            db.collection("tournaments").document(tournamentId).delete().await()
            logAdminAction(uid, "DELETE_TOURNAMENT", path, "Deleted tournament $tournamentId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAdminUser(
        targetUid: String,
        email: String,
        roleLabel: String,
        permissions: List<String>
    ): Result<Unit> {
        val cleanUid = targetUid.trim().take(128)
        val path = "admins/$cleanUid"
        return try {
            val uid = requireUserId()
            require(cleanUid.isNotEmpty() && email.trim().contains("@")) { "Valid Firebase UID and email required" }
            val ref = db.collection("admins").document(cleanUid)
            val snap = ref.get().await()
            val cleanRole = roleLabel.trim().ifBlank { "Manager" }.take(60)
            val cleanPerms = permissions.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(20)
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to cleanUid,
                        "email" to email.trim().take(160),
                        "roleLabel" to cleanRole,
                        "permissions" to cleanPerms,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "email" to email.trim().take(160),
                        "roleLabel" to cleanRole,
                        "permissions" to cleanPerms
                    )
                ).await()
            }
            logAdminAction(uid, "UPSERT_ADMIN", path, "email=${email.trim()}, role=$cleanRole")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdminUser(targetUid: String): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            val uid = requireUserId()
            db.collection("admins").document(targetUid).delete().await()
            logAdminAction(uid, "REMOVE_ADMIN", path, "Removed admin $targetUid")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertGameConfig(
        gameId: String,
        enabled: Boolean,
        difficultyMultiplier: Double,
        baseCoinReward: Long,
        dailyMissionText: String
    ): Result<Unit> {
        val path = "gameConfigs/$gameId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "gameId" to gameId.take(50),
                "enabled" to enabled,
                "difficultyMultiplier" to difficultyMultiplier.coerceIn(0.5, 2.5),
                "baseCoinReward" to baseCoinReward.coerceIn(0L, 500L),
                "dailyMissionText" to dailyMissionText.trim().ifBlank { "Complete stage mission" }.take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("gameConfigs").document(gameId).set(payload).await()
            logAdminAction(
                uid = uid,
                action = "UPDATE_GAME_CONFIG",
                targetPath = path,
                details = "enabled=$enabled, diff=$difficultyMultiplier, reward=$baseCoinReward"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(
        settings: AppSettings
    ): Result<Unit> {
        val path = "appSettings/admob_global"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "bannerEnabled" to settings.bannerEnabled,
                "interstitialEnabled" to settings.interstitialEnabled,
                "rewardedEnabled" to settings.rewardedEnabled,
                "interstitialFrequency" to settings.interstitialFrequency.coerceIn(1L, 20L),
                "dailyCoinCap" to settings.dailyCoinCap.coerceIn(0L, 5000L),
                "adMobAppId" to settings.adMobAppId.trim().take(100),
                "bannerAdUnitId" to settings.bannerAdUnitId.trim().take(100),
                "interstitialAdUnitId" to settings.interstitialAdUnitId.trim().take(100),
                "rewardedAdUnitId" to settings.rewardedAdUnitId.trim().take(100),
                "testMode" to settings.testMode,
                "liveAdsVerified" to settings.liveAdsVerified,
                "giftCoinThreshold" to settings.giftCoinThreshold.coerceIn(1000L, 100_000L),
                "whatsappCatalogUrl" to settings.whatsappCatalogUrl.trim().take(200),
                "supportPhone" to settings.supportPhone.trim().take(40),
                "shopAnnouncement" to settings.shopAnnouncement.trim().take(300),
                // Master Control Switches
                "coinEarningEnabled" to settings.coinEarningEnabled,
                "coinBuyingEnabled" to settings.coinBuyingEnabled,
                "coinTransfersEnabled" to settings.coinTransfersEnabled,
                "allowRewardCoinTransfers" to settings.allowRewardCoinTransfers,
                "allowPurchasedCoinTransfers" to settings.allowPurchasedCoinTransfers,
                "coinRedemptionEnabled" to settings.coinRedemptionEnabled,
                // Strictly disabled until legal approval & regulated payment partner integration
                "cashWithdrawalEnabled" to false,
                // Merchant / Backend Readiness Flags
                "jazzCashMerchantApproved" to settings.jazzCashMerchantApproved,
                "easypaisaMerchantApproved" to settings.easypaisaMerchantApproved,
                "serverPaymentVerifierConfigured" to settings.serverPaymentVerifierConfigured,
                "manualPaymentsEnabled" to settings.manualPaymentsEnabled,
                "easypaisaNumber" to settings.easypaisaNumber.trim().take(40),
                "jazzCashNumber" to settings.jazzCashNumber.trim().take(40),
                "paymentAccountName" to settings.paymentAccountName.trim().ifBlank { "DEER SCENTS" }.take(80),
                // Reward Rates, Limits & VIP Thresholds
                "coinValuePkr" to settings.coinValuePkr.coerceIn(1L, 100L),
                "dailyLoginRewardCoins" to settings.dailyLoginRewardCoins.coerceIn(0L, 500L),
                "dailyStreakBonusCoins" to settings.dailyStreakBonusCoins.coerceIn(0L, 500L),
                "challengeWinRewardCoins" to settings.challengeWinRewardCoins.coerceIn(0L, 500L),
                "weeklyCompetitionRewardCoins" to settings.weeklyCompetitionRewardCoins.coerceIn(0L, 1000L),
                "weeklyDoubleCoinsActive" to settings.weeklyDoubleCoinsActive,
                "coinEarnMultiplier" to settings.coinEarnMultiplier.coerceIn(1.0, 5.0),
                "perfumePurchaseRewardCoins" to settings.perfumePurchaseRewardCoins.coerceIn(0L, 1000L),
                "specialEventRewardCoins" to settings.specialEventRewardCoins.coerceIn(0L, 1000L),
                "specialEventTitle" to settings.specialEventTitle.trim().take(100),
                "specialEventActive" to settings.specialEventActive,
                "referralRewardCoins" to settings.referralRewardCoins.coerceIn(0L, 500L),
                "referralGamesRequired" to settings.referralGamesRequired.coerceIn(1L, 50L),
                "minTransferCoins" to settings.minTransferCoins.coerceIn(1L, 10_000L),
                "dailyTransferLimitCoins" to settings.dailyTransferLimitCoins.coerceIn(1L, 100_000L),
                "maxSingleTransferCoins" to settings.maxSingleTransferCoins.coerceIn(1L, 50_000L),
                "maxTransfersPerDay" to settings.maxTransfersPerDay.coerceIn(1L, 100L),
                "transferFeePercent" to settings.transferFeePercent.coerceIn(0L, 25L),
                "minAccountAgeHours" to settings.minAccountAgeHours.coerceIn(0L, 720L),
                "vipSilverThreshold" to settings.vipSilverThreshold.coerceIn(100L, 100_000L),
                "vipGoldThreshold" to settings.vipGoldThreshold.coerceIn(200L, 200_000L),
                "vipPlatinumThreshold" to settings.vipPlatinumThreshold.coerceIn(500L, 500_000L),
                "vipRoyalThreshold" to settings.vipRoyalThreshold.coerceIn(1000L, 500_000L),
                "vipImperialThreshold" to settings.vipImperialThreshold.coerceIn(2000L, 1_000_000L),
                "deerArrowsHintCostCoins" to settings.deerArrowsHintCostCoins.coerceIn(1L, 500L),
                "deerArrowsFreeHintsPerDay" to settings.deerArrowsFreeHintsPerDay.coerceIn(0L, 20L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            settings.giftPerfumeId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                payload["giftPerfumeId"] = it.take(128)
            }
            settings.giftPerfumeName?.trim()?.takeIf { it.isNotEmpty() }?.let {
                payload["giftPerfumeName"] = it.take(100)
            }
            db.collection("appSettings").document("admob_global").set(payload).await()
            logAdminAction(
                uid = uid,
                action = "UPDATE_APP_SETTINGS",
                targetPath = path,
                details = "earn=${settings.coinEarningEnabled}, buy=${settings.coinBuyingEnabled}, transfer=${settings.coinTransfersEnabled}, redeem=${settings.coinRedemptionEnabled}, cap=${settings.dailyCoinCap}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logAdminAction(
        uid: String,
        action: String,
        targetPath: String,
        details: String
    ) {
        try {
            val email = auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: "authorized-admin"
            db.collection("adminAuditLogs").document().set(
                mapOf(
                    "adminUid" to uid,
                    "adminEmail" to email.take(160),
                    "action" to action.take(80),
                    "targetPath" to targetPath.take(200),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    // --- Real-Time Online Ludo Multiplayer ---
    fun observeOpenLudoRooms(): Flow<List<LudoRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ludoRooms")
                .whereEqualTo("privateRoom", false)
                .whereEqualTo("status", "waiting")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LudoRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, "ludoRooms")
        )
    }

    fun observeMyLudoRooms(userId: String): Flow<List<LudoRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        emitAll(
            db.collection("ludoRooms")
                .whereArrayContains("playerUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LudoRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "finished" }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, "ludoRooms")
        )
    }

    fun observeLudoRoom(roomId: String): Flow<LudoRoom?> = flow {
        val uid = requireUserId()
        val path = "ludoRooms/$roomId"
        emitAll(
            db.collection("ludoRooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(LudoRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun createLudoRoom(
        displayName: String,
        privateRoom: Boolean,
        maxPlayers: Int
    ): Result<String> {
        val code = generateRoomCode()
        val docId = "room_${code.lowercase()}_${System.currentTimeMillis().toString().takeLast(4)}"
        val path = "ludoRooms/$docId"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Player" }.take(30)
            val safeMax = maxPlayers.coerceIn(2, 4).toLong()
            val payload = mapOf(
                "roomCode" to code,
                "hostUserId" to uid,
                "status" to "waiting",
                "privateRoom" to privateRoom,
                "maxPlayers" to safeMax,
                "playerUids" to listOf(uid),
                "playerNames" to listOf(cleanName),
                "turnIndex" to 0L,
                "diceValue" to 0L,
                "hasRolled" to false,
                "tokens" to List(16) { -1L },
                "lastMoveText" to "$cleanName opened room $code",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ludoRooms").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinLudoRoomByCode(roomCode: String, displayName: String): Result<String> {
        val cleanCode = roomCode.trim().uppercase()
        return try {
            requireUserId()
            require(cleanCode.length in 4..10) { "Enter valid 6-character room code" }
            val query = db.collection("ludoRooms")
                .whereEqualTo("roomCode", cleanCode)
                .whereEqualTo("status", "waiting")
                .limit(1)
                .get()
                .await()
            val doc = query.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No open room found for code $cleanCode"))
            joinLudoRoomById(doc.id, displayName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "ludoRooms")
            Result.failure(e)
        }
    }

    suspend fun joinLudoRoomById(roomId: String, displayName: String): Result<String> {
        val path = "ludoRooms/$roomId"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Player" }.take(30)
            val ref = db.collection("ludoRooms").document(roomId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Room no longer exists")
                val uids = (snap.get("playerUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val names = (snap.get("playerNames") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val maxP = (snap.getLong("maxPlayers") ?: 4L).toInt()
                val status = snap.getString("status") ?: "waiting"

                if (uid in uids) {
                    return@runTransaction roomId
                }
                if (status != "waiting") throw IllegalStateException("Match already started")
                if (uids.size >= maxP) throw IllegalStateException("Room is already full")

                val nextUids = uids + uid
                val nextNames = names + cleanName
                val nextStatus = if (nextUids.size >= maxP) "playing" else "waiting"
                tx.update(
                    ref,
                    mapOf(
                        "playerUids" to nextUids,
                        "playerNames" to nextNames,
                        "status" to nextStatus,
                        "lastMoveText" to "$cleanName joined the table",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                roomId
            }.await()
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startLudoRoomMatch(roomId: String): Result<Unit> {
        val path = "ludoRooms/$roomId"
        return try {
            requireUserId()
            db.collection("ludoRooms").document(roomId).update(
                mapOf(
                    "status" to "playing",
                    "lastMoveText" to "Host started the match!",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLudoMove(
        roomId: String,
        status: String,
        turnIndex: Int,
        diceValue: Int,
        hasRolled: Boolean,
        tokens: List<Int>,
        lastMoveText: String,
        winnerUid: String? = null
    ): Result<Unit> {
        val path = "ludoRooms/$roomId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "turnIndex" to turnIndex.coerceIn(0, 3).toLong(),
                "diceValue" to diceValue.coerceIn(0, 6).toLong(),
                "hasRolled" to hasRolled,
                "tokens" to tokens.map { it.toLong() },
                "lastMoveText" to lastMoveText.take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (winnerUid != null) {
                updates["winnerUid"] = winnerUid
            }
            db.collection("ludoRooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
}
