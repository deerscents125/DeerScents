package com.example.data.remote

import com.example.data.model.CoinPackage
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.CoinTransfer
import com.example.data.model.DeerCoinEconomyDefaults
import com.example.data.model.DiscountCoupon
import com.example.data.model.FraudAnomaly
import com.example.data.model.RewardCatalogItem
import com.example.data.model.RewardRedemption
import com.example.data.model.SuspiciousActivityReport
import com.example.data.model.UserProfile
import com.example.data.model.WalletDispute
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
import java.util.Locale

class DeerCoinAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Admin sign-in required.")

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

    fun observeAllPurchaseRequestsAdmin(): Flow<List<CoinPurchaseRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("coinPurchaseRequests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(CoinPurchaseRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "coinPurchaseRequests")
        )
    }

    fun observeAllTransfersAdmin(): Flow<List<CoinTransfer>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("coinTransfers")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(CoinTransfer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "coinTransfers")
        )
    }

    fun observeAllRewardRedemptionsAdmin(): Flow<List<RewardRedemption>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rewardRedemptions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(RewardRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "rewardRedemptions")
        )
    }

    fun observeAllDisputesAdmin(): Flow<List<WalletDispute>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("walletDisputes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(WalletDispute::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "walletDisputes")
        )
    }

    fun observeSuspiciousActivitiesAdmin(): Flow<List<SuspiciousActivityReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("suspiciousActivities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(SuspiciousActivityReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "suspiciousActivities")
        )
    }

    suspend fun seedEconomyDefaultsIfEmpty() {
        try {
            val pkgs = db.collection("coinPackages").limit(1).get().await()
            if (pkgs.isEmpty) {
                val batch = db.batch()
                DeerCoinEconomyDefaults.defaultCoinPackages().forEach { pkg ->
                    batch.set(
                        db.collection("coinPackages").document(pkg.id),
                        mapOf(
                            "title" to pkg.title,
                            "pricePkr" to pkg.pricePkr,
                            "coinsAmount" to pkg.coinsAmount,
                            "bonusCoins" to pkg.bonusCoins,
                            "badgeText" to pkg.badgeText,
                            "sortOrder" to pkg.sortOrder,
                            "active" to pkg.active,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            val rewards = db.collection("rewardCatalog").limit(1).get().await()
            if (rewards.isEmpty) {
                val batch = db.batch()
                DeerCoinEconomyDefaults.defaultRewardCatalog().forEach { item ->
                    batch.set(
                        db.collection("rewardCatalog").document(item.id),
                        mapOf(
                            "title" to item.title,
                            "description" to item.description,
                            "rewardType" to item.rewardType,
                            "coinsCost" to item.coinsCost,
                            "discountPkr" to item.discountPkr,
                            "minVipLevel" to item.minVipLevel,
                            "stockCount" to item.stockCount,
                            "active" to item.active,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun adjustUserCoinsByTypeAdmin(
        targetUserId: String,
        coinType: String,
        amountDelta: Long,
        reason: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(coinType in listOf("REWARD", "PURCHASED")) { "Select REWARD or PURCHASED coin wallet" }
            require(amountDelta != 0L && amountDelta in -100_000L..100_000L) {
                "Adjustment must be between -100,000 and +100,000"
            }
            val cleanReason = reason.trim().ifBlank { "Super Admin $coinType Coin Adjustment" }.take(100)
            val userRef = db.collection("users").document(targetUserId)

            val actualDelta = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val curTotal = (snap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                val curPurchased = (snap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                val curReward = (snap.getLong("rewardCoins") ?: (curTotal - curPurchased)).coerceAtLeast(0L)

                val nextPurchased: Long
                val nextReward: Long
                val applied: Long
                if (coinType == "PURCHASED") {
                    nextPurchased = (curPurchased + amountDelta).coerceAtLeast(0L)
                    nextReward = curReward
                    applied = nextPurchased - curPurchased
                } else {
                    nextPurchased = curPurchased
                    nextReward = (curReward + amountDelta).coerceAtLeast(0L)
                    applied = nextReward - curReward
                }
                val nextTotal = (nextPurchased + nextReward).coerceAtLeast(0L)
                val updates = mutableMapOf<String, Any>(
                    "deerCoins" to nextTotal,
                    "purchasedCoins" to nextPurchased,
                    "rewardCoins" to nextReward,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (coinType == "REWARD" && applied > 0L) {
                    updates["totalCoinsEarned"] = FieldValue.increment(applied)
                }
                if (coinType == "PURCHASED" && applied > 0L) {
                    updates["totalPurchasedCoins"] = FieldValue.increment(applied)
                }
                tx.update(userRef, updates)
                tx.set(
                    userRef.collection("coinTransactions").document(),
                    mapOf(
                        "title" to cleanReason,
                        "amount" to applied,
                        "txType" to "ADMIN_ADJUST",
                        "coinType" to coinType,
                        "source" to "super_admin",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                applied
            }.await()

            logAdminAction("ADMIN_COIN_ADJUST", path, "coinType=$coinType, delta=$actualDelta, reason=$cleanReason")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserGovernanceAdmin(
        targetUserId: String,
        walletFrozen: Boolean,
        accountRestricted: Boolean,
        reason: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val cleanReason = reason.trim().take(240)
            val batch = db.batch()
            val userUpdates = mutableMapOf<String, Any>(
                "walletFrozen" to walletFrozen,
                "accountRestricted" to accountRestricted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanReason.isNotEmpty()) {
                userUpdates["restrictionReason"] = cleanReason
            }
            batch.update(db.collection("users").document(targetUserId), userUpdates)
            batch.update(
                db.collection("walletDirectory").document(targetUserId),
                mapOf(
                    "walletFrozen" to walletFrozen,
                    "accountRestricted" to accountRestricted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAdminAction(
                action = "UPDATE_WALLET_GOVERNANCE",
                targetPath = path,
                details = "frozen=$walletFrozen, restricted=$accountRestricted, reason=$cleanReason"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCoinPackageAdmin(
        packageId: String?,
        title: String,
        pricePkr: Long,
        coinsAmount: Long,
        bonusCoins: Long,
        badgeText: String,
        sortOrder: Long,
        active: Boolean
    ): Result<Unit> {
        val targetId = packageId?.takeIf { it.isNotBlank() } ?: "pkg_${System.currentTimeMillis()}"
        val path = "coinPackages/$targetId"
        return try {
            requireUserId()
            require(title.trim().isNotEmpty()) { "Package title required" }
            val ref = db.collection("coinPackages").document(targetId)
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().take(80),
                "pricePkr" to pricePkr.coerceIn(1L, 1_000_000L),
                "coinsAmount" to coinsAmount.coerceIn(1L, 1_000_000L),
                "bonusCoins" to bonusCoins.coerceIn(0L, 100_000L),
                "badgeText" to badgeText.trim().take(60),
                "sortOrder" to sortOrder.coerceIn(0L, 100L),
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (packageId.isNullOrBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            logAdminAction("UPSERT_COIN_PACKAGE", path, "price=$pricePkr, coins=$coinsAmount, bonus=$bonusCoins, active=$active")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoinPackageAdmin(packageId: String): Result<Unit> {
        val path = "coinPackages/$packageId"
        return try {
            requireUserId()
            db.collection("coinPackages").document(packageId).delete().await()
            logAdminAction("DELETE_COIN_PACKAGE", path, "Deleted package $packageId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertRewardItemAdmin(
        rewardId: String?,
        title: String,
        description: String,
        rewardType: String,
        coinsCost: Long,
        discountPkr: Long,
        minVipLevel: String,
        stockCount: Long,
        active: Boolean
    ): Result<Unit> {
        val targetId = rewardId?.takeIf { it.isNotBlank() } ?: "reward_${System.currentTimeMillis()}"
        val path = "rewardCatalog/$targetId"
        return try {
            requireUserId()
            require(title.trim().isNotEmpty()) { "Reward title required" }
            val ref = db.collection("rewardCatalog").document(targetId)
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().take(100),
                "description" to description.trim().take(300),
                "rewardType" to rewardType,
                "coinsCost" to coinsCost.coerceIn(1L, 100_000L),
                "discountPkr" to discountPkr.coerceIn(0L, 100_000L),
                "minVipLevel" to minVipLevel,
                "stockCount" to stockCount.coerceIn(0L, 1_000_000L),
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (rewardId.isNullOrBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            logAdminAction("UPSERT_REWARD_ITEM", path, "title=$title, cost=$coinsCost, type=$rewardType")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCouponAdmin(
        couponId: String?,
        code: String,
        title: String,
        discountPkr: Long,
        discountPercent: Long,
        minOrderPkr: Long,
        maxUses: Long,
        active: Boolean
    ): Result<Unit> {
        val targetId = couponId?.takeIf { it.isNotBlank() } ?: "coupon_${System.currentTimeMillis()}"
        val path = "discountCoupons/$targetId"
        return try {
            requireUserId()
            val cleanCode = code.trim().uppercase(Locale.US).take(30)
            require(cleanCode.length >= 2) { "Coupon code required" }
            val ref = db.collection("discountCoupons").document(targetId)
            val payload = mutableMapOf<String, Any>(
                "code" to cleanCode,
                "title" to title.trim().take(100),
                "discountPkr" to discountPkr.coerceIn(0L, 100_000L),
                "discountPercent" to discountPercent.coerceIn(0L, 90L),
                "minOrderPkr" to minOrderPkr.coerceIn(0L, 1_000_000L),
                "maxUses" to maxUses.coerceIn(1L, 100_000L),
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (couponId.isNullOrBlank()) {
                payload["usedCount"] = 0L
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            logAdminAction("UPSERT_COUPON", path, "code=$cleanCode, active=$active")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun processPurchaseRequestAdmin(
        requestId: String,
        approve: Boolean,
        providerRef: String,
        note: String
    ): Result<Unit> {
        val path = "coinPurchaseRequests/$requestId"
        return try {
            requireUserId()
            val safeRef = providerRef.trim().ifBlank { "MANUAL_APPROVED" }.take(128)
            val reqRef = db.collection("coinPurchaseRequests").document(requestId)
            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                require(reqSnap.exists()) { "Purchase request not found." }
                val st = reqSnap.getString("status").orEmpty()
                require(st == "pending_manual_approval" || st == "pending_server_verification") {
                    "Purchase request was already processed (duplicate credit prevented)."
                }
                val buyerUid = reqSnap.getString("userId").orEmpty()
                val coins = (reqSnap.getLong("coinsRequested") ?: 0L).coerceAtLeast(1L)
                val provider = reqSnap.getString("provider").orEmpty()
                val effectiveRef = reqSnap.getString("providerReference")?.takeIf { it.isNotBlank() } ?: safeRef
                val userRef = db.collection("users").document(buyerUid)
                val userSnap = tx.get(userRef)

                if (approve) {
                    val curTotal = (userSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                    val curPurchased = (userSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                    val curReward = (userSnap.getLong("rewardCoins") ?: (curTotal - curPurchased)).coerceAtLeast(0L)
                    val curTotalPurchased = (userSnap.getLong("totalPurchasedCoins") ?: 0L).coerceAtLeast(0L)

                    tx.update(
                        userRef,
                        mapOf(
                            "deerCoins" to (curTotal + coins),
                            "purchasedCoins" to (curPurchased + coins),
                            "rewardCoins" to curReward,
                            "totalPurchasedCoins" to (curTotalPurchased + coins),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        userRef.collection("coinTransactions").document("purchase_$requestId"),
                        mapOf(
                            "title" to "Purchased $coins Coins ($provider)",
                            "amount" to coins,
                            "txType" to "PURCHASE",
                            "coinType" to "PURCHASED",
                            "source" to provider.lowercase(Locale.US),
                            "referenceId" to effectiveRef.take(128),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to if (approve) "verified_credited" else "rejected",
                        "providerReference" to if (approve) effectiveRef.take(128) else safeRef,
                        "verificationNote" to note.trim().ifBlank { if (approve) "Verified by Admin" else "Rejected by Admin" }.take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            logAdminAction("PROCESS_PURCHASE_REQ", path, "approve=$approve, ref=${providerRef.trim()}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRewardRedemptionStatusAdmin(redemptionId: String, newStatus: String): Result<Unit> {
        val path = "rewardRedemptions/$redemptionId"
        return try {
            requireUserId()
            db.collection("rewardRedemptions").document(redemptionId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("UPDATE_REWARD_REDEMPTION", path, "status=$newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewSuspiciousActivityAdmin(
        reportId: String,
        targetUserId: String,
        status: String,
        note: String,
        clearUserFlag: Boolean
    ): Result<Unit> {
        val path = "suspiciousActivities/$reportId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("suspiciousActivities").document(reportId),
                mapOf(
                    "status" to status,
                    "resolutionNote" to note.trim().take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (clearUserFlag && targetUserId.isNotBlank()) {
                batch.update(
                    db.collection("users").document(targetUserId),
                    mapOf(
                        "suspiciousFlag" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAdminAction("REVIEW_SUSPICIOUS_ACTIVITY", path, "status=$status, clearUser=$clearUserFlag")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveDisputeAdmin(
        disputeId: String,
        transferId: String,
        reverseCoins: Boolean,
        note: String
    ): Result<Unit> {
        val path = "walletDisputes/$disputeId"
        return try {
            requireUserId()
            val dispRef = db.collection("walletDisputes").document(disputeId)
            val trRef = db.collection("coinTransfers").document(transferId)
            db.runTransaction { tx ->
                val trSnap = tx.get(trRef)
                require(trSnap.exists()) { "Transfer record not found." }
                val senderUid = trSnap.getString("senderUid").orEmpty()
                val recipientUid = trSnap.getString("recipientUid").orEmpty()
                val coinType = trSnap.getString("coinType") ?: "REWARD"
                val amount = (trSnap.getLong("amount") ?: 0L).coerceAtLeast(1L)

                if (reverseCoins && trSnap.getString("status") == "completed") {
                    val recRef = db.collection("users").document(recipientUid)
                    val sndRef = db.collection("users").document(senderUid)
                    val recSnap = tx.get(recRef)
                    val sndSnap = tx.get(sndRef)

                    val recTotal = (recSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                    val recPurch = (recSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                    val recRew = (recSnap.getLong("rewardCoins") ?: (recTotal - recPurch)).coerceAtLeast(0L)
                    val availRec = if (coinType == "PURCHASED") recPurch else recRew
                    require(availRec >= amount && recTotal >= amount) {
                        "Recipient balance insufficient to reverse $amount $coinType coins."
                    }

                    val sndTotal = (sndSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                    val sndPurch = (sndSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                    val sndRew = (sndSnap.getLong("rewardCoins") ?: (sndTotal - sndPurch)).coerceAtLeast(0L)

                    tx.update(
                        recRef,
                        mapOf(
                            "deerCoins" to (recTotal - amount),
                            "purchasedCoins" to if (coinType == "PURCHASED") (recPurch - amount) else recPurch,
                            "rewardCoins" to if (coinType == "REWARD") (recRew - amount) else recRew,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        sndRef,
                        mapOf(
                            "deerCoins" to (sndTotal + amount),
                            "purchasedCoins" to if (coinType == "PURCHASED") (sndPurch + amount) else sndPurch,
                            "rewardCoins" to if (coinType == "REWARD") (sndRew + amount) else sndRew,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        recRef.collection("coinTransactions").document(),
                        mapOf(
                            "title" to "Dispute Reversal Debit",
                            "amount" to -amount,
                            "txType" to "ADMIN_ADJUST",
                            "coinType" to coinType,
                            "source" to "dispute_reversal",
                            "referenceId" to transferId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        sndRef.collection("coinTransactions").document(),
                        mapOf(
                            "title" to "Dispute Refund Credit",
                            "amount" to amount,
                            "txType" to "ADMIN_ADJUST",
                            "coinType" to coinType,
                            "source" to "dispute_reversal",
                            "referenceId" to transferId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    trRef,
                    mapOf(
                        "status" to if (reverseCoins) "reversed" else "completed",
                        "disputeStatus" to "resolved",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    dispRef,
                    mapOf(
                        "status" to if (reverseCoins) "resolved_reversed" else "resolved_upheld",
                        "adminResolutionNote" to note.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            logAdminAction("RESOLVE_DISPUTE", path, "reverse=$reverseCoins, note=${note.trim()}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun detectFraudAnomalies(
        users: List<UserProfile>,
        transfers: List<CoinTransfer>
    ): List<FraudAnomaly> {
        val anomalies = mutableListOf<FraudAnomaly>()
        val userMap = users.associateBy { it.userId }

        // 1. Abnormal earn / send velocity
        users.forEach { u ->
            if (u.dailyCoinsEarned >= 200L) {
                anomalies += FraudAnomaly(
                    key = "earn_${u.userId}",
                    userId = u.userId,
                    userName = u.displayName.ifBlank { u.deerId() },
                    category = "HIGH_EARN",
                    severity = if (u.dailyCoinsEarned >= 400L) "HIGH" else "MEDIUM",
                    summary = "Earned ${u.dailyCoinsEarned} coins in a single day"
                )
            }
            if (u.transfersSentToday >= 4L || u.transfersAmountToday >= 400L) {
                anomalies += FraudAnomaly(
                    key = "send_${u.userId}",
                    userId = u.userId,
                    userName = u.displayName.ifBlank { u.deerId() },
                    category = "SEND_VELOCITY",
                    severity = if (u.transfersSentToday >= 5L) "HIGH" else "MEDIUM",
                    summary = "Sent ${u.transfersAmountToday} coins across ${u.transfersSentToday} transfers today"
                )
            }
        }

        // 2. Circular A <-> B transfers
        val directedPairs = transfers
            .filter { it.status == "completed" && it.senderUid.isNotBlank() && it.recipientUid.isNotBlank() }
            .groupBy { it.senderUid to it.recipientUid }
        val seenPairs = mutableSetOf<String>()
        directedPairs.keys.forEach { (a, b) ->
            val rev = b to a
            if (directedPairs.containsKey(rev)) {
                val canonical = if (a < b) "${a}_${b}" else "${b}_${a}"
                if (seenPairs.add(canonical)) {
                    val abCount = directedPairs[a to b]?.size ?: 0
                    val baCount = directedPairs[rev]?.size ?: 0
                    val total = (directedPairs[a to b].orEmpty().sumOf { it.amount }) +
                        (directedPairs[rev].orEmpty().sumOf { it.amount })
                    val nameA = userMap[a]?.displayName ?: a.take(6)
                    val nameB = userMap[b]?.displayName ?: b.take(6)
                    anomalies += FraudAnomaly(
                        key = "cycle_$canonical",
                        userId = a,
                        userName = "$nameA ↔ $nameB",
                        category = "CIRCULAR_TRANSFER",
                        severity = if (abCount + baCount >= 3 || total >= 300L) "HIGH" else "MEDIUM",
                        summary = "Circular loop: $abCount + $baCount transfers totaling $total coins"
                    )
                }
            }
        }

        // 3. Many-to-one fan-in (3+ unique senders -> 1 recipient)
        transfers
            .filter { it.status == "completed" && it.recipientUid.isNotBlank() }
            .groupBy { it.recipientUid }
            .forEach { (recipientUid, list) ->
                val uniqueSenders = list.map { it.senderUid }.distinct()
                if (uniqueSenders.size >= 3) {
                    val totalReceived = list.sumOf { it.effectiveNetAmount() }
                    val rName = userMap[recipientUid]?.displayName ?: list.firstOrNull()?.recipientName ?: recipientUid.take(6)
                    anomalies += FraudAnomaly(
                        key = "fanin_$recipientUid",
                        userId = recipientUid,
                        userName = rName,
                        category = "FAN_IN_CLUSTER",
                        severity = if (uniqueSenders.size >= 5) "HIGH" else "MEDIUM",
                        summary = "${uniqueSenders.size} unique accounts sent $totalReceived coins to this wallet"
                    )
                }
            }

        return anomalies.sortedByDescending { if (it.severity == "HIGH") 2 else 1 }
    }

    private suspend fun logAdminAction(action: String, targetPath: String, details: String) {
        val current = auth.currentUser ?: return
        try {
            db.collection("adminAuditLogs").document().set(
                mapOf(
                    "adminUid" to current.uid,
                    "adminEmail" to (current.email?.takeIf { it.isNotBlank() } ?: "authorized-admin").take(160),
                    "action" to action.take(80),
                    "targetPath" to targetPath.take(200),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }
}
