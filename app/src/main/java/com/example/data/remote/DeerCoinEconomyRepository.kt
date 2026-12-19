package com.example.data.remote

import com.example.data.model.AppSettings
import com.example.data.model.CoinPackage
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.CoinTransfer
import com.example.data.model.DeerCoinEconomyDefaults
import com.example.data.model.DefaultPaymentVerificationGateway
import com.example.data.model.DiscountCoupon
import com.example.data.model.PaymentProviderId
import com.example.data.model.RewardCatalogItem
import com.example.data.model.RewardRedemption
import com.example.data.model.TransferReceipt
import com.example.data.model.UserProfile
import com.example.data.model.WalletDirectoryEntry
import com.example.data.model.WalletDispute
import com.example.util.QrCodeHelper
import com.example.util.WalletAuthHelper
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DeerCoinEconomyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun weekKey(): String {
        val cal = Calendar.getInstance(Locale.US)
        return "${cal.get(Calendar.YEAR)}_W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    private fun <T> Flow<T>.logErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fs == null && error is CancellationException) throw error
        val exceptionToLog = fs ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeCoinPackages(): Flow<List<CoinPackage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("coinPackages")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(CoinPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    list.ifEmpty { DeerCoinEconomyDefaults.defaultCoinPackages() }
                }
                .logErrors(uid, OperationType.LIST, "coinPackages")
        )
    }

    fun observeRewardCatalog(): Flow<List<RewardCatalogItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rewardCatalog")
                .orderBy("coinsCost", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(RewardCatalogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    list.ifEmpty { DeerCoinEconomyDefaults.defaultRewardCatalog() }
                }
                .logErrors(uid, OperationType.LIST, "rewardCatalog")
        )
    }

    fun observeDiscountCoupons(): Flow<List<DiscountCoupon>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("discountCoupons")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiscountCoupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, "discountCoupons")
        )
    }

    fun observeUserClaimedRewardKeys(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        emitAll(
            db.collection("users").document(uid).collection("rewardClaims")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logErrors(uid, OperationType.LIST, "users/$uid/rewardClaims")
        )
    }

    fun observeUserPurchaseRequests(userId: String): Flow<List<CoinPurchaseRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        emitAll(
            db.collection("coinPurchaseRequests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinPurchaseRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, "coinPurchaseRequests")
        )
    }

    fun observeUserTransfers(userId: String): Flow<List<CoinTransfer>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val sentFlow = db.collection("coinTransfers")
            .whereEqualTo("senderUid", uid)
            .snapshots()
            .map { it.toObjects(CoinTransfer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val receivedFlow = db.collection("coinTransfers")
            .whereEqualTo("recipientUid", uid)
            .snapshots()
            .map { it.toObjects(CoinTransfer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        emitAll(
            combine(sentFlow, receivedFlow) { sent, received ->
                (sent + received)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }.logErrors(uid, OperationType.LIST, "coinTransfers")
        )
    }

    fun observeUserRewardRedemptions(userId: String): Flow<List<RewardRedemption>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        emitAll(
            db.collection("rewardRedemptions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RewardRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, "rewardRedemptions")
        )
    }

    fun observeUserDisputes(userId: String): Flow<List<WalletDispute>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        emitAll(
            db.collection("walletDisputes")
                .whereEqualTo("reporterUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletDispute::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, "walletDisputes")
        )
    }

    suspend fun ensureWalletDirectorySynced(profile: UserProfile? = null) {
        val user = auth.currentUser ?: return
        val uid = user.uid
        runCatching {
            val snap = db.collection("users").document(uid).get().await()
            val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
                ?: snap.getString("displayName")?.takeIf { it.isNotBlank() }
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: "Deer Scents Member"
            val deerId = profile?.deerId()?.takeIf { it.isNotBlank() }
                ?: snap.getString("referralCode")?.takeIf { it.isNotBlank() }
                ?: DeerCoinEconomyDefaults.buildReferralCode(uid)
            val frozen = snap.getBoolean("walletFrozen") ?: profile?.walletFrozen ?: false
            val restricted = snap.getBoolean("accountRestricted") ?: profile?.accountRestricted ?: false
            val vip = snap.getString("vipLevel") ?: profile?.vipLevel ?: "Bronze"
            val maskedEmail = DeerCoinEconomyDefaults.maskEmail(snap.getString("email") ?: user.email ?: profile?.email)
            val createdMs = snap.getTimestamp("createdAt")?.toDate()?.time
                ?: profile?.createdAt?.toDate()?.time
                ?: System.currentTimeMillis()
            db.collection("walletDirectory").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(80),
                    "referralCode" to deerId.take(24),
                    "walletFrozen" to frozen,
                    "accountRestricted" to restricted,
                    "vipLevel" to vip,
                    "maskedEmail" to maskedEmail.take(160),
                    "createdAtMs" to createdMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun setWalletPin(pin: String): Result<Unit> {
        val clean = pin.trim()
        return try {
            val uid = requireUserId()
            require(clean.length in 4..6 && clean.all { it.isDigit() }) {
                "Wallet PIN must be 4 to 6 digits."
            }
            val salt = WalletAuthHelper.generateSaltHex()
            val hash = WalletAuthHelper.hashPin(clean, salt)
            db.collection("users").document(uid).update(
                mapOf(
                    "walletPinHash" to hash,
                    "walletPinSalt" to salt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users")
            Result.failure(e)
        }
    }

    fun verifyWalletPin(pin: String, profile: UserProfile): Boolean {
        val hash = profile.walletPinHash ?: return false
        val salt = profile.walletPinSalt ?: return false
        return WalletAuthHelper.verifyPin(pin.trim(), salt, hash)
    }

    private fun yesterdayKey(): String {
        val cal = Calendar.getInstance(Locale.US)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    suspend fun claimPromotionalReward(
        claimType: String,
        referenceId: String? = null
    ): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val today = todayKey()
        val yesterday = yesterdayKey()
        val claimId = when (claimType) {
            "DAILY_LOGIN" -> "daily_login_$today"
            "CHALLENGE" -> "challenge_$today"
            "WEEKLY_COMP" -> "weekly_comp_${weekKey()}"
            "PURCHASE_BONUS" -> {
                val oid = referenceId?.trim()?.takeIf { it.isNotEmpty() }
                    ?: return Result.failure(IllegalArgumentException("Delivered order ID required"))
                "purchase_bonus_$oid"
            }
            "SPECIAL_EVENT" -> "special_event_$today"
            else -> return Result.failure(IllegalArgumentException("Unsupported reward type"))
        }
        val path = "users/$uid/rewardClaims/$claimId"
        return try {
            requireUserId()
            val userRef = db.collection("users").document(uid)
            val claimRef = userRef.collection("rewardClaims").document(claimId)
            val settingsRef = db.collection("appSettings").document("admob_global")

            val awarded = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val claimSnap = tx.get(claimRef)
                val settingsSnap = tx.get(settingsRef)
                val settings = if (settingsSnap.exists()) {
                    settingsSnap.toObject(AppSettings::class.java) ?: AppSettings()
                } else AppSettings()

                require(settings.coinEarningEnabled) { "Coin earning is currently paused by Super Admin." }
                require(!(userSnap.getBoolean("walletFrozen") ?: false)) { "Your wallet is currently frozen." }
                require(!(userSnap.getBoolean("accountRestricted") ?: false)) { "Your account is temporarily restricted." }
                require(!claimSnap.exists()) { "This reward has already been claimed." }

                val rewardAmount = when (claimType) {
                    "DAILY_LOGIN" -> settings.dailyLoginRewardCoins
                    "CHALLENGE" -> {
                        val played = userSnap.getLong("gamesPlayed") ?: 0L
                        require(played > 0L) { "Play at least 1 arcade round to unlock the Challenge Bonus." }
                        settings.challengeWinRewardCoins
                    }
                    "WEEKLY_COMP" -> {
                        val played = userSnap.getLong("gamesPlayed") ?: 0L
                        require(played >= 3L) { "Play at least 3 arcade games to claim the Weekly Competition reward." }
                        settings.weeklyCompetitionRewardCoins
                    }
                    "PURCHASE_BONUS" -> {
                        val oid = referenceId!!
                        val orderSnap = tx.get(db.collection("orders").document(oid))
                        require(orderSnap.exists() && orderSnap.getString("userId") == uid) { "Order not found." }
                        require(orderSnap.getString("status") == "delivered") {
                            "Perfume purchase reward unlocks once your order is delivered."
                        }
                        settings.perfumePurchaseRewardCoins
                    }
                    "SPECIAL_EVENT" -> {
                        require(settings.specialEventActive) { "No active special event right now." }
                        settings.specialEventRewardCoins
                    }
                    else -> 0L
                }.coerceIn(0L, 500L)

                require(rewardAmount > 0L) { "Reward amount is currently set to 0 by Admin." }

                val curTotal = (userSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                val curPurchased = (userSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                val curReward = (userSnap.getLong("rewardCoins") ?: (curTotal - curPurchased)).coerceAtLeast(0L)
                val curLifetimeEarned = (userSnap.getLong("totalCoinsEarned") ?: 0L).coerceAtLeast(0L)
                val prevDailyDate = userSnap.getString("dailyCoinsDate")
                val prevDailyEarned = if (prevDailyDate == today) (userSnap.getLong("dailyCoinsEarned") ?: 0L) else 0L
                val nextLifetimeEarned = curLifetimeEarned + rewardAmount
                val nextVip = DeerCoinEconomyDefaults.computeVipLevel(nextLifetimeEarned, settings)

                val claimPayload = mutableMapOf<String, Any>(
                    "claimType" to claimType,
                    "coinsAwarded" to rewardAmount,
                    "claimedAt" to FieldValue.serverTimestamp()
                )
                if (!referenceId.isNullOrBlank()) {
                    claimPayload["referenceId"] = referenceId.take(128)
                }
                tx.set(claimRef, claimPayload)

                val title = when (claimType) {
                    "DAILY_LOGIN" -> "Daily Login Reward"
                    "CHALLENGE" -> "Arcade Challenge Bonus"
                    "WEEKLY_COMP" -> "Weekly Competition Reward"
                    "PURCHASE_BONUS" -> "Perfume Purchase Bonus"
                    "SPECIAL_EVENT" -> settings.specialEventTitle.ifBlank { "Special Event Bonus" }
                    else -> "Promotional Reward"
                }
                val txRef = userRef.collection("coinTransactions").document("reward_$claimId")
                val txPayload = mutableMapOf<String, Any>(
                    "title" to title.take(120),
                    "amount" to rewardAmount,
                    "txType" to "EARN",
                    "coinType" to "REWARD",
                    "source" to claimType.lowercase(Locale.US),
                    "referenceId" to claimId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                tx.set(txRef, txPayload)

                val userUpdates = mutableMapOf<String, Any>(
                    "deerCoins" to (curTotal + rewardAmount),
                    "rewardCoins" to (curReward + rewardAmount),
                    "purchasedCoins" to curPurchased,
                    "totalCoinsEarned" to nextLifetimeEarned,
                    "dailyCoinsDate" to today,
                    "dailyCoinsEarned" to (prevDailyEarned + rewardAmount),
                    "lastClaimedRewardKey" to claimId,
                    "vipLevel" to nextVip,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (claimType == "DAILY_LOGIN") {
                    val lastStreak = userSnap.getString("lastStreakDate")
                    val prevStreak = (userSnap.getLong("dailyStreakCount") ?: 0L).coerceAtLeast(0L)
                    val nextStreak = if (lastStreak == yesterday) prevStreak + 1L else 1L
                    userUpdates["lastDailyCheckIn"] = today
                    userUpdates["lastStreakDate"] = today
                    userUpdates["dailyStreakCount"] = nextStreak
                }
                if (claimType == "WEEKLY_COMP") userUpdates["lastWeeklyClaimKey"] = weekKey()
                tx.update(userRef, userUpdates)
                rewardAmount
            }.await()

            // Award optional DAILY_STREAK bonus cleanly in a separate rule-validated claim when streak >= 2
            var totalAwarded = awarded
            if (claimType == "DAILY_LOGIN") {
                runCatching {
                    val streakClaimId = "daily_streak_$today"
                    val streakBonus = db.runTransaction { tx ->
                        val uSnap = tx.get(userRef)
                        val streakClaimRef = userRef.collection("rewardClaims").document(streakClaimId)
                        if (tx.get(streakClaimRef).exists()) return@runTransaction 0L
                        val streak = uSnap.getLong("dailyStreakCount") ?: 0L
                        if (streak < 2L) return@runTransaction 0L
                        val sSnap = tx.get(settingsRef)
                        val s = if (sSnap.exists()) sSnap.toObject(AppSettings::class.java) ?: AppSettings() else AppSettings()
                        val bonus = s.dailyStreakBonusCoins.coerceIn(0L, 500L)
                        if (bonus <= 0L || !s.coinEarningEnabled) return@runTransaction 0L

                        val curTotal = (uSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                        val curPurchased = (uSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                        val curReward = (uSnap.getLong("rewardCoins") ?: (curTotal - curPurchased)).coerceAtLeast(0L)
                        val curLife = (uSnap.getLong("totalCoinsEarned") ?: 0L).coerceAtLeast(0L)
                        val prevDailyEarned = if (uSnap.getString("dailyCoinsDate") == today) (uSnap.getLong("dailyCoinsEarned") ?: 0L) else 0L

                        tx.set(
                            streakClaimRef,
                            mapOf(
                                "claimType" to "DAILY_STREAK",
                                "coinsAwarded" to bonus,
                                "claimedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            userRef.collection("coinTransactions").document("reward_$streakClaimId"),
                            mapOf(
                                "title" to "Day $streak Login Streak Bonus",
                                "amount" to bonus,
                                "txType" to "EARN",
                                "coinType" to "REWARD",
                                "source" to "daily_streak",
                                "referenceId" to streakClaimId,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            userRef,
                            mapOf(
                                "deerCoins" to (curTotal + bonus),
                                "rewardCoins" to (curReward + bonus),
                                "purchasedCoins" to curPurchased,
                                "totalCoinsEarned" to (curLife + bonus),
                                "dailyCoinsDate" to today,
                                "dailyCoinsEarned" to (prevDailyEarned + bonus),
                                "lastClaimedRewardKey" to streakClaimId,
                                "vipLevel" to DeerCoinEconomyDefaults.computeVipLevel(curLife + bonus, s),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        bonus
                    }.await()
                    totalAwarded += streakBonus
                }
            }
            Result.success(totalAwarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimReferralCode(enteredCode: String): Result<Long> {
        val cleanCode = enteredCode.trim().uppercase(Locale.US)
        return try {
            val uid = requireUserId()
            require(cleanCode.length >= 4) { "Enter a valid Deer Scents referral code." }

            val querySnap = db.collection("walletDirectory")
                .whereEqualTo("referralCode", cleanCode)
                .limit(1)
                .get()
                .await()
            val refEntry = querySnap.documents.firstOrNull()
                ?: return Result.failure(IllegalArgumentException("No Deer Scents member found for code $cleanCode."))
            val referrerUid = refEntry.id
            require(referrerUid != uid) { "You cannot claim your own referral code." }

            val claimId = "referral_$uid"
            val userRef = db.collection("users").document(uid)
            val claimRef = userRef.collection("rewardClaims").document(claimId)
            val settingsRef = db.collection("appSettings").document("admob_global")

            val awarded = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val claimSnap = tx.get(claimRef)
                val settingsSnap = tx.get(settingsRef)
                val settings = if (settingsSnap.exists()) {
                    settingsSnap.toObject(AppSettings::class.java) ?: AppSettings()
                } else AppSettings()

                require(settings.coinEarningEnabled) { "Coin earning is currently paused by Super Admin." }
                require(!(userSnap.getBoolean("walletFrozen") ?: false)) { "Your wallet is frozen." }
                require(!(userSnap.getBoolean("accountRestricted") ?: false)) { "Your account is restricted." }
                require(!(userSnap.getBoolean("referralClaimed") ?: false) && !claimSnap.exists()) {
                    "Referral reward has already been claimed on this account."
                }
                val rewardAmount = settings.referralRewardCoins.coerceIn(1L, 500L)
                val curTotal = (userSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                val curPurchased = (userSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                val curReward = (userSnap.getLong("rewardCoins") ?: (curTotal - curPurchased)).coerceAtLeast(0L)
                val curLifetime = (userSnap.getLong("totalCoinsEarned") ?: 0L).coerceAtLeast(0L)

                tx.set(
                    claimRef,
                    mapOf(
                        "claimType" to "REFERRAL",
                        "coinsAwarded" to rewardAmount,
                        "referenceId" to referrerUid,
                        "claimedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("coinTransactions").document("reward_$claimId"),
                    mapOf(
                        "title" to "Referral Welcome Reward ($cleanCode)",
                        "amount" to rewardAmount,
                        "txType" to "EARN",
                        "coinType" to "REWARD",
                        "source" to "referral",
                        "referenceId" to claimId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "deerCoins" to (curTotal + rewardAmount),
                        "rewardCoins" to (curReward + rewardAmount),
                        "purchasedCoins" to curPurchased,
                        "totalCoinsEarned" to (curLifetime + rewardAmount),
                        "lastClaimedRewardKey" to claimId,
                        "referredByUid" to referrerUid,
                        "referralClaimed" to true,
                        "vipLevel" to DeerCoinEconomyDefaults.computeVipLevel(curLifetime + rewardAmount, settings),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                rewardAmount
            }.await()
            Result.success(awarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "walletDirectory")
            Result.failure(e)
        }
    }

    suspend fun claimTwoSidedReferralPayout(): Result<Long> {
        return try {
            val uid = requireUserId()
            val userSnap = db.collection("users").document(uid).get().await()
            val referrerUid = userSnap.getString("referredByUid")?.trim().orEmpty()
            require(referrerUid.isNotEmpty() && referrerUid != uid) {
                "Apply a friend's Deer ID referral code first."
            }
            require(!(userSnap.getBoolean("referralRewardPaidToReferrer") ?: false)) {
                "Referrer bonus has already been delivered."
            }
            val bonusSnap = db.collection("referralBonuses").document(uid).get().await()
            require(!bonusSnap.exists()) { "Referrer bonus has already been delivered." }

            val settingsSnap = db.collection("appSettings").document("admob_global").get().await()
            val settings = if (settingsSnap.exists()) {
                settingsSnap.toObject(AppSettings::class.java) ?: AppSettings()
            } else AppSettings()
            val requiredGames = settings.referralGamesRequired.coerceAtLeast(1L)
            val played = userSnap.getLong("gamesPlayed") ?: 0L
            require(played >= requiredGames) {
                "Play ${requiredGames - played} more arcade game(s) to unlock your friend's bonus!"
            }
            val rewardAmount = settings.referralRewardCoins.coerceIn(1L, 500L)

            val batch = db.batch()
            val refBonusDoc = db.collection("referralBonuses").document(uid)
            val referrerUserRef = db.collection("users").document(referrerUid)
            val referrerTxRef = referrerUserRef.collection("coinTransactions").document("ref_bonus_$uid")
            val refereeUserRef = db.collection("users").document(uid)

            batch.set(
                refBonusDoc,
                mapOf(
                    "refereeUid" to uid,
                    "referrerUid" to referrerUid,
                    "coinsAwarded" to rewardAmount,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                referrerUserRef,
                mapOf(
                    "deerCoins" to FieldValue.increment(rewardAmount),
                    "rewardCoins" to FieldValue.increment(rewardAmount),
                    "totalCoinsEarned" to FieldValue.increment(rewardAmount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                referrerTxRef,
                mapOf(
                    "title" to "Referral Friend Milestone Bonus",
                    "amount" to rewardAmount,
                    "txType" to "EARN",
                    "coinType" to "REWARD",
                    "source" to "referral_milestone",
                    "referenceId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                refereeUserRef,
                mapOf(
                    "referralRewardPaidToReferrer" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(rewardAmount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referralBonuses")
            Result.failure(e)
        }
    }

    suspend fun lookupRecipient(queryText: String): Result<WalletDirectoryEntry> {
        val clean = QrCodeHelper.extractDeerId(queryText).trim()
        return try {
            val uid = requireUserId()
            require(clean.length >= 3) { "Enter a valid Deer ID (e.g. DS-7K4M2Q) or scan a Deer Scents QR." }
            val byIdSnap = db.collection("walletDirectory").document(clean).get().await()
            val entry = if (byIdSnap.exists()) {
                byIdSnap.toObject(WalletDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                val upper = clean.uppercase(Locale.US)
                val byCode = db.collection("walletDirectory")
                    .whereEqualTo("referralCode", upper)
                    .limit(1)
                    .get()
                    .await()
                val found = byCode.documents.firstOrNull()?.toObject(
                    WalletDirectoryEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (found != null) found else {
                    // Fallback: try without prefix in case user typed 6-char suffix only
                    val normalized = if (upper.startsWith("DS-")) upper else "DS-$upper"
                    db.collection("walletDirectory")
                        .whereEqualTo("referralCode", normalized)
                        .limit(1)
                        .get()
                        .await()
                        .documents.firstOrNull()
                        ?.toObject(WalletDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            if (entry == null) {
                Result.failure(IllegalArgumentException("No member found for \"$clean\". Ask them to open their Wallet tab once to activate their Deer ID."))
            } else if (entry.userId == uid) {
                Result.failure(IllegalArgumentException("Cannot transfer Deer Coins to your own account."))
            } else {
                Result.success(entry)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "walletDirectory")
            Result.failure(e)
        }
    }

    suspend fun sendCoinsTransfer(
        recipient: WalletDirectoryEntry,
        coinType: String,
        amount: Long,
        note: String
    ): Result<String> = sendCoinsTransferReceipt(recipient, coinType, amount, note).map { it.transferId }

    suspend fun sendCoinsTransferReceipt(
        recipient: WalletDirectoryEntry,
        coinType: String,
        amount: Long,
        note: String
    ): Result<TransferReceipt> {
        val transferId = "tr_${System.currentTimeMillis()}_${(1000..9999).random()}"
        val path = "coinTransfers/$transferId"
        return try {
            val senderUid = requireUserId()
            require(recipient.userId != senderUid) { "Cannot transfer to yourself." }
            require(coinType in listOf("PURCHASED", "REWARD")) { "Invalid coin wallet type." }
            require(amount >= 1L) { "Transfer amount must be at least 1 Deer Coin." }

            val today = todayKey()
            val senderRef = db.collection("users").document(senderUid)
            val recipientRef = db.collection("users").document(recipient.userId)
            val recipientDirRef = db.collection("walletDirectory").document(recipient.userId)
            val transferRef = db.collection("coinTransfers").document(transferId)
            val settingsRef = db.collection("appSettings").document("admob_global")

            var flaggedSuspicious = false
            var suspiciousReasonText: String? = null
            var senderNameForReport = "Member"
            var receipt: TransferReceipt? = null

            db.runTransaction { tx ->
                val senderSnap = tx.get(senderRef)
                val dirSnap = tx.get(recipientDirRef)
                val settingsSnap = tx.get(settingsRef)
                val settings = if (settingsSnap.exists()) {
                    settingsSnap.toObject(AppSettings::class.java) ?: AppSettings()
                } else AppSettings()

                require(settings.coinTransfersEnabled) { "User-to-user transfers are currently paused by Admin." }
                if (coinType == "PURCHASED") {
                    require(settings.allowPurchasedCoinTransfers) {
                        "Purchased coin transfers are currently paused by Admin."
                    }
                } else {
                    require(settings.allowRewardCoinTransfers) {
                        "Reward coin transfers are currently paused by Admin."
                    }
                }

                require(!(senderSnap.getBoolean("walletFrozen") ?: false)) { "Your wallet is frozen." }
                require(!(senderSnap.getBoolean("accountRestricted") ?: false)) { "Your account is restricted." }
                require(dirSnap.exists()) { "Recipient wallet directory entry missing." }
                require(!(dirSnap.getBoolean("walletFrozen") ?: false)) { "Recipient wallet is frozen." }
                require(!(dirSnap.getBoolean("accountRestricted") ?: false)) { "Recipient account is restricted." }

                require(amount >= settings.minTransferCoins) {
                    "Minimum transfer is ${settings.minTransferCoins} Deer Coins."
                }
                require(amount <= settings.maxSingleTransferCoins) {
                    "Exceeds max single transfer limit of ${settings.maxSingleTransferCoins} coins."
                }

                val minAgeHours = settings.minAccountAgeHours
                if (minAgeHours > 0L) {
                    val createdMs = senderSnap.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    val elapsedHours = (System.currentTimeMillis() - createdMs) / 3_600_000L
                    require(elapsedHours >= minAgeHours) {
                        "Account must be at least $minAgeHours hour(s) old before sending coins."
                    }
                }

                val prevDate = senderSnap.getString("transfersDate")
                val prevCount = if (prevDate == today) (senderSnap.getLong("transfersSentToday") ?: 0L) else 0L
                val prevAmountToday = if (prevDate == today) (senderSnap.getLong("transfersAmountToday") ?: 0L) else 0L
                require(prevCount + 1L <= settings.maxTransfersPerDay) {
                    "Daily transfer count limit (${settings.maxTransfersPerDay}/day) reached."
                }
                require(prevAmountToday + amount <= settings.dailyTransferLimitCoins) {
                    "Exceeds daily transfer limit of ${settings.dailyTransferLimitCoins} coins."
                }

                val (feeAmount, netReceived) = DeerCoinEconomyDefaults.computeTransferFee(
                    amount = amount,
                    feePercent = settings.transferFeePercent
                )
                require(netReceived > 0L) { "Amount after fee must be at least 1 Deer Coin." }

                val curTotal = (senderSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                val curPurchased = (senderSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                val curReward = (senderSnap.getLong("rewardCoins") ?: (curTotal - curPurchased)).coerceAtLeast(0L)

                if (coinType == "PURCHASED") {
                    require(curPurchased >= amount && curTotal >= amount) {
                        "Insufficient Purchased Deer Coins (available: $curPurchased)."
                    }
                } else {
                    require(curReward >= amount && curTotal >= amount) {
                        "Insufficient Reward Deer Coins (available: $curReward)."
                    }
                }

                senderNameForReport = (senderSnap.getString("displayName") ?: "Member").take(80)
                val senderDeerId = senderSnap.getString("referralCode")?.takeIf { it.isNotBlank() }
                    ?: DeerCoinEconomyDefaults.buildReferralCode(senderUid)
                val recipientDeerId = recipient.referralCode.takeIf { it.isNotBlank() }
                    ?: DeerCoinEconomyDefaults.buildReferralCode(recipient.userId)

                val highVelocity = prevCount + 1L >= settings.maxTransfersPerDay ||
                    (prevAmountToday + amount) >= (settings.dailyTransferLimitCoins * 80L / 100L)
                if (highVelocity) {
                    flaggedSuspicious = true
                    suspiciousReasonText = "High daily transfer velocity ($amount coins; #${prevCount + 1L} today)"
                }

                val cleanNote = note.trim().take(160)
                val transferPayload = mutableMapOf<String, Any>(
                    "senderUid" to senderUid,
                    "senderName" to senderNameForReport,
                    "senderDeerId" to senderDeerId,
                    "recipientUid" to recipient.userId,
                    "recipientName" to recipient.displayName.take(80),
                    "recipientDeerId" to recipientDeerId,
                    "coinType" to coinType,
                    "amount" to amount,
                    "feeAmount" to feeAmount,
                    "feePercentApplied" to settings.transferFeePercent,
                    "netReceivedAmount" to netReceived,
                    "note" to cleanNote,
                    "idempotencyKey" to transferId,
                    "status" to "completed",
                    "suspiciousFlag" to flaggedSuspicious,
                    "disputeStatus" to "none",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (suspiciousReasonText != null) {
                    transferPayload["suspiciousReason"] = suspiciousReasonText!!
                }
                tx.set(transferRef, transferPayload)

                val nextSenderBalance = curTotal - amount
                val senderUpdates = mutableMapOf<String, Any>(
                    "deerCoins" to nextSenderBalance,
                    "purchasedCoins" to if (coinType == "PURCHASED") (curPurchased - amount) else curPurchased,
                    "rewardCoins" to if (coinType == "REWARD") (curReward - amount) else curReward,
                    "transfersDate" to today,
                    "transfersSentToday" to (prevCount + 1L),
                    "transfersAmountToday" to (prevAmountToday + amount),
                    "lastTransferId" to transferId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (flaggedSuspicious) {
                    senderUpdates["suspiciousFlag"] = true
                    senderUpdates["suspiciousReason"] = suspiciousReasonText!!
                }
                tx.update(senderRef, senderUpdates)

                val coinKey = if (coinType == "PURCHASED") "purchasedCoins" else "rewardCoins"
                val recipientUpdates = mutableMapOf<String, Any>(
                    "deerCoins" to FieldValue.increment(netReceived),
                    coinKey to FieldValue.increment(netReceived),
                    "lastTransferId" to transferId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(recipientRef, recipientUpdates)

                val feeSuffix = if (feeAmount > 0L) " (Fee: $feeAmount)" else ""
                tx.set(
                    senderRef.collection("coinTransactions").document("transfer_out_$transferId"),
                    mapOf(
                        "title" to "Sent to ${recipient.displayName}$feeSuffix".take(120),
                        "amount" to -amount,
                        "txType" to "TRANSFER_OUT",
                        "coinType" to coinType,
                        "source" to "p2p_transfer",
                        "referenceId" to transferId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    recipientRef.collection("coinTransactions").document("transfer_in_$transferId"),
                    mapOf(
                        "title" to "Received from $senderNameForReport".take(120),
                        "amount" to netReceived,
                        "txType" to "TRANSFER_IN",
                        "coinType" to coinType,
                        "source" to "p2p_transfer",
                        "referenceId" to transferId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                receipt = TransferReceipt(
                    transferId = transferId,
                    senderName = senderNameForReport,
                    senderDeerId = senderDeerId,
                    recipientName = recipient.displayName,
                    recipientDeerId = recipientDeerId,
                    coinType = coinType,
                    grossAmount = amount,
                    feeAmount = feeAmount,
                    feePercent = settings.transferFeePercent,
                    netReceived = netReceived,
                    remainingBalance = nextSenderBalance,
                    note = cleanNote
                )
            }.await()

            if (flaggedSuspicious && suspiciousReasonText != null) {
                runCatching {
                    db.collection("suspiciousActivities").document("sar_$transferId").set(
                        mapOf(
                            "userId" to senderUid,
                            "userName" to senderNameForReport,
                            "category" to "TRANSFER_VELOCITY",
                            "severity" to "MEDIUM",
                            "details" to suspiciousReasonText!!,
                            "relatedDocId" to transferId,
                            "status" to "open",
                            "resolutionNote" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(receipt!!)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitManualCoinPurchase(
        pkg: CoinPackage,
        provider: PaymentProviderId,
        senderPhone: String,
        providerRef: String,
        note: String,
        screenshotDataUrl: String?
    ): Result<String> {
        val reqId = "buy_${System.currentTimeMillis()}_${(1000..9999).random()}"
        val path = "coinPurchaseRequests/$reqId"
        return try {
            val uid = requireUserId()
            val settingsSnap = db.collection("appSettings").document("admob_global").get().await()
            val settings = if (settingsSnap.exists()) {
                settingsSnap.toObject(AppSettings::class.java) ?: AppSettings()
            } else AppSettings()

            require(settings.coinBuyingEnabled && settings.manualPaymentsEnabled) {
                "Coin purchases are temporarily paused by Admin."
            }
            val cleanRef = providerRef.trim()
            val cleanPhone = senderPhone.trim()
            require(cleanPhone.length >= 7) { "Enter the ${provider.displayName} sender phone number." }
            require(cleanRef.length >= 4 || !screenshotDataUrl.isNullOrBlank()) {
                "Enter your transaction reference ID or attach a payment screenshot."
            }

            val userSnap = db.collection("users").document(uid).get().await()
            require(!(userSnap.getBoolean("walletFrozen") ?: false)) { "Your wallet is currently frozen." }
            val userName = (userSnap.getString("displayName") ?: "Member").take(80)

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to userName,
                "packageId" to pkg.id,
                "packageTitle" to pkg.title.take(80),
                "provider" to provider.id,
                "amountPkr" to pkg.pricePkr,
                "coinsRequested" to (pkg.coinsAmount + pkg.bonusCoins),
                "idempotencyKey" to reqId,
                "senderPhone" to cleanPhone.take(40),
                "paymentNote" to note.trim().take(240),
                "status" to "pending_manual_approval",
                "verificationNote" to "Awaiting manual Admin approval for ${provider.displayName} payment",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanRef.isNotEmpty()) {
                payload["providerReference"] = cleanRef.take(128)
            }
            if (!screenshotDataUrl.isNullOrBlank()) {
                payload["screenshotDataUrl"] = screenshotDataUrl.take(350_000)
            }
            db.collection("coinPurchaseRequests").document(reqId).set(payload).await()
            Result.success(reqId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitCoinPurchaseIntent(
        pkg: CoinPackage,
        provider: PaymentProviderId
    ): Result<String> {
        val reqId = "buy_${System.currentTimeMillis()}_${(1000..9999).random()}"
        val path = "coinPurchaseRequests/$reqId"
        return try {
            val uid = requireUserId()
            val settingsSnap = db.collection("appSettings").document("admob_global").get().await()
            val settings = if (settingsSnap.exists()) {
                settingsSnap.toObject(AppSettings::class.java) ?: AppSettings()
            } else AppSettings()

            val availability = DefaultPaymentVerificationGateway.checkAvailability(provider, settings)
            require(availability.serverVerifierReady) {
                "${provider.displayName} auto-verification is not active yet — please use Manual Payment Confirmation."
            }

            val userSnap = db.collection("users").document(uid).get().await()
            require(!(userSnap.getBoolean("walletFrozen") ?: false)) { "Your wallet is currently frozen." }
            val userName = (userSnap.getString("displayName") ?: "Member").take(80)

            db.collection("coinPurchaseRequests").document(reqId).set(
                mapOf(
                    "userId" to uid,
                    "userName" to userName,
                    "packageId" to pkg.id,
                    "packageTitle" to pkg.title.take(80),
                    "provider" to provider.id,
                    "amountPkr" to pkg.pricePkr,
                    "coinsRequested" to (pkg.coinsAmount + pkg.bonusCoins),
                    "idempotencyKey" to reqId,
                    "status" to "pending_server_verification",
                    "verificationNote" to "Awaiting trusted server webhook verification from ${provider.displayName}",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(reqId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemCatalogReward(
        reward: RewardCatalogItem,
        shippingAddress: String
    ): Result<String> {
        val redId = "rwd_${System.currentTimeMillis()}_${(1000..9999).random()}"
        val path = "rewardRedemptions/$redId"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val redRef = db.collection("rewardRedemptions").document(redId)
            val settingsRef = db.collection("appSettings").document("admob_global")

            val voucherCode = "DS-${reward.rewardType.take(3)}-${(10000..99999).random()}"
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val settingsSnap = tx.get(settingsRef)
                val settings = if (settingsSnap.exists()) {
                    settingsSnap.toObject(AppSettings::class.java) ?: AppSettings()
                } else AppSettings()

                require(settings.coinRedemptionEnabled) { "Coin redemption is currently paused by Super Admin." }
                require(!(userSnap.getBoolean("walletFrozen") ?: false)) { "Your wallet is currently frozen." }
                require(!(userSnap.getBoolean("accountRestricted") ?: false)) { "Your account is restricted." }
                require(reward.active && reward.stockCount > 0L) { "This reward is currently unavailable." }

                val curTotal = (userSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                val curPurchased = (userSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                val curReward = (userSnap.getLong("rewardCoins") ?: (curTotal - curPurchased)).coerceAtLeast(0L)
                require(curReward >= reward.coinsCost && curTotal >= reward.coinsCost) {
                    "Requires ${reward.coinsCost} Promotional Reward Coins (available: $curReward)."
                }

                val userVip = userSnap.getString("vipLevel") ?: "Bronze"
                require(DeerCoinEconomyDefaults.levelRank(userVip) >= DeerCoinEconomyDefaults.levelRank(reward.minVipLevel)) {
                    "Requires ${reward.minVipLevel} level or higher (current: $userVip)."
                }

                val userName = (userSnap.getString("displayName") ?: "Member").take(80)
                val redPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "userName" to userName,
                    "rewardId" to reward.id,
                    "rewardTitle" to reward.title.take(100),
                    "rewardType" to reward.rewardType,
                    "coinsSpent" to reward.coinsCost,
                    "voucherCode" to voucherCode,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (shippingAddress.isNotBlank()) {
                    redPayload["shippingAddress"] = shippingAddress.trim().take(300)
                }
                tx.set(redRef, redPayload)

                tx.update(
                    userRef,
                    mapOf(
                        "deerCoins" to (curTotal - reward.coinsCost),
                        "rewardCoins" to (curReward - reward.coinsCost),
                        "purchasedCoins" to curPurchased,
                        "totalRedeemedCoins" to FieldValue.increment(reward.coinsCost),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("coinTransactions").document("redeem_$redId"),
                    mapOf(
                        "title" to "Redeemed Reward: ${reward.title}",
                        "amount" to -reward.coinsCost,
                        "txType" to "REDEEM",
                        "coinType" to "REWARD",
                        "source" to "reward_catalog",
                        "referenceId" to redId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(voucherCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTransferDispute(
        transfer: CoinTransfer,
        reason: String
    ): Result<Unit> {
        val disputeId = "disp_${transfer.id}"
        return try {
            val uid = requireUserId()
            require(transfer.senderUid == uid || transfer.recipientUid == uid) { "Unauthorized dispute." }
            require(reason.trim().length >= 5) { "Describe the issue in at least 5 characters." }

            val counterParty = if (transfer.senderUid == uid) transfer.recipientUid else transfer.senderUid
            val reporterName = if (transfer.senderUid == uid) transfer.senderName else transfer.recipientName

            val batch = db.batch()
            batch.set(
                db.collection("walletDisputes").document(disputeId),
                mapOf(
                    "transferId" to transfer.id,
                    "reporterUid" to uid,
                    "reporterName" to reporterName.take(80),
                    "counterPartyUid" to counterParty,
                    "amount" to transfer.amount,
                    "coinType" to transfer.coinType,
                    "reason" to reason.trim().take(400),
                    "status" to "open",
                    "adminResolutionNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("coinTransfers").document(transfer.id),
                mapOf(
                    "disputeStatus" to "open",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "walletDisputes/$disputeId")
            Result.failure(e)
        }
    }

    suspend fun spendGameHintCoins(amount: Long, reason: String): Result<Unit> {
        if (amount <= 0L) return Result.success(Unit)
        val txId = "hint_${System.currentTimeMillis()}_${(1000..9999).random()}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                require(!(snap.getBoolean("walletFrozen") ?: false)) { "Your wallet is currently frozen." }
                require(!(snap.getBoolean("accountRestricted") ?: false)) { "Your account is restricted." }
                val total = (snap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                val purchased = (snap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                val reward = (snap.getLong("rewardCoins") ?: (total - purchased)).coerceAtLeast(0L)
                require(total >= amount) { "Need $amount Deer Coins for a hint (balance: $total)." }
                val fromReward = amount.coerceAtMost(reward)
                val fromPurchased = amount - fromReward
                tx.update(
                    userRef,
                    mapOf(
                        "deerCoins" to (total - amount),
                        "rewardCoins" to (reward - fromReward),
                        "purchasedCoins" to (purchased - fromPurchased),
                        "totalRedeemedCoins" to FieldValue.increment(amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("coinTransactions").document(txId),
                    mapOf(
                        "title" to reason.take(110),
                        "amount" to -amount,
                        "txType" to "REDEEM",
                        "coinType" to if (fromReward >= fromPurchased) "REWARD" else "PURCHASED",
                        "source" to "game_hint",
                        "referenceId" to txId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/hint/$txId")
            Result.failure(e)
        }
    }
}

