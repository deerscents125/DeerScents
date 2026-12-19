package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.CartItem
import com.example.data.model.CoinTransaction
import com.example.data.model.DeerCoinEconomyDefaults
import com.example.data.model.GameStat
import com.example.data.model.GiftRedemption
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.ProductReview
import com.example.data.model.SpecialOffer
import com.example.data.model.StageCatalog
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeerScentsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.logFirestoreErrors(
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

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "products")
        )
    }

    fun observeProductReviews(productId: String): Flow<List<ProductReview>> = flow {
        val uid = requireUserId()
        val path = "products/$productId/reviews"
        emitAll(
            db.collection("products").document(productId).collection("reviews")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCategories(): Flow<List<ProductCategory>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "categories")
        )
    }

    fun observeOffers(): Flow<List<SpecialOffer>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("offers")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SpecialOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "offers")
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/cart"
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeGameStats(userId: String): Flow<List<GameStat>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/gameStats"
        emitAll(
            db.collection("users").document(uid).collection("gameStats")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameStat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCompletedStageKeys(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/stageCompletions"
        emitAll(
            db.collection("users").document(uid).collection("stageCompletions")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCoinTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/coinTransactions"
        emitAll(
            db.collection("users").document(uid).collection("coinTransactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeUserOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "orders")
        )
    }

    fun observeAllOrdersForAdmin(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "orders")
        )
    }

    suspend fun checkIsAdmin(uid: String, email: String?, emailVerified: Boolean): Boolean {
        return try {
            val liveUser = auth.currentUser
            val verified = emailVerified || (liveUser?.isEmailVerified == true)
            val resolvedEmail = (email ?: liveUser?.email ?: "").trim().lowercase(Locale.US)
            if (verified && resolvedEmail == PRIMARY_ADMIN_EMAIL) {
                return true
            }
            val serverRes = runCatching {
                db.collection("admins").document(uid).get(Source.SERVER).await()
            }
            val adminDoc = if (serverRes.isSuccess) {
                serverRes.getOrNull()
            } else {
                val fs = serverRes.exceptionOrNull() as? FirebaseFirestoreException
                if (fs?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null
                else runCatching { db.collection("admins").document(uid).get().await() }.getOrNull()
            }
            adminDoc != null && adminDoc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            val safeName = displayName.trim().ifBlank { "Deer Scents Guest" }.take(80)
            val referralCode = DeerCoinEconomyDefaults.buildReferralCode(uid)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.take(160),
                    "deerCoins" to 0L,
                    "purchasedCoins" to 0L,
                    "rewardCoins" to 0L,
                    "totalCoinsEarned" to 0L,
                    "totalPurchasedCoins" to 0L,
                    "totalRedeemedCoins" to 0L,
                    "eligibleGiftCoins" to 0L,
                    "dailyCoinsEarned" to 0L,
                    "dailyCoinsDate" to todayKey(),
                    "gamesPlayed" to 0L,
                    "totalPlaytimeSec" to 0L,
                    "wishlistIds" to emptyList<String>(),
                    "referralCode" to referralCode,
                    "referralClaimed" to false,
                    "walletFrozen" to false,
                    "accountRestricted" to false,
                    "suspiciousFlag" to false,
                    "vipLevel" to "Bronze",
                    "transfersSentToday" to 0L,
                    "transfersAmountToday" to 0L,
                    "transfersDate" to todayKey(),
                    "megaDeerChampionUnlocked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else if (!snap.contains("rewardCoins") || snap.getString("referralCode").isNullOrBlank()) {
                val legacyCoins = (snap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                val patch = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!snap.contains("rewardCoins")) {
                    patch["rewardCoins"] = legacyCoins
                }
                if (!snap.contains("purchasedCoins")) {
                    patch["purchasedCoins"] = 0L
                }
                if (snap.getString("referralCode").isNullOrBlank()) {
                    patch["referralCode"] = referralCode
                }
                runCatching { ref.update(patch).await() }
            }

            // Sync non-PII wallet lookup directory for safe user-to-user coin transfers
            val resolvedName = snap.getString("displayName")?.takeIf { it.isNotBlank() } ?: safeName
            val resolvedRefCode = snap.getString("referralCode")?.takeIf { it.isNotBlank() } ?: referralCode
            val isFrozen = snap.getBoolean("walletFrozen") ?: false
            val isRestricted = snap.getBoolean("accountRestricted") ?: false
            val vip = snap.getString("vipLevel") ?: "Bronze"
            val maskedEmail = DeerCoinEconomyDefaults.maskEmail(snap.getString("email") ?: email)
            val createdMs = snap.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
            runCatching {
                db.collection("walletDirectory").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to resolvedName.take(80),
                        "referralCode" to resolvedRefCode.take(24),
                        "walletFrozen" to isFrozen,
                        "accountRestricted" to isRestricted,
                        "vipLevel" to vip,
                        "maskedEmail" to maskedEmail.take(160),
                        "createdAtMs" to createdMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserShippingProfile(
        displayName: String,
        phone: String,
        shippingAddress: String
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Name is required" }
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) updates["phone"] = phone.trim().take(30)
            if (shippingAddress.isNotBlank()) updates["shippingAddress"] = shippingAddress.trim().take(300)
            db.collection("users").document(uid).update(updates).await()
            runCatching {
                db.collection("walletDirectory").document(uid).update(
                    mapOf(
                        "displayName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(productId: String, currentWishlist: List<String>): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val next = if (productId in currentWishlist) {
                currentWishlist - productId
            } else {
                (currentWishlist + productId).distinct().take(50)
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "wishlistIds" to next,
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

    companion object {
        const val PRIMARY_ADMIN_EMAIL = "deerscents125@gmail.com"

        private data class AttachedPerfumeSeed(
            val docId: String,
            val name: String,
            val imageKey: String,
            val category: String,
            val bottleSize: String,
            val featured: Boolean,
            val bestSeller: Boolean
        )

        private val attachedPerfumeSeeds = listOf(
            AttachedPerfumeSeed(
                docId = "megamare_50ml",
                name = "MEGAMARE",
                imageKey = "attached_megamare",
                category = "Marine Reserve",
                bottleSize = "50ml",
                featured = true,
                bestSeller = true
            ),
            AttachedPerfumeSeed(
                docId = "aqua_de_noir_50ml",
                name = "AQUA DE NOIR",
                imageKey = "attached_aqua_de_noir",
                category = "Noir Collection",
                bottleSize = "50ml",
                featured = true,
                bestSeller = true
            ),
            AttachedPerfumeSeed(
                docId = "aroma_50ml",
                name = "AROMA",
                imageKey = "attached_aroma",
                category = "Signature",
                bottleSize = "50ml",
                featured = true,
                bestSeller = true
            ),
            AttachedPerfumeSeed(
                docId = "aroma_2_50ml",
                name = "AROMA (2)",
                imageKey = "attached_aroma_2",
                category = "Signature",
                bottleSize = "50ml",
                featured = true,
                bestSeller = false
            ),
            AttachedPerfumeSeed(
                docId = "whatsapp_image_2026_12_12_at_6_47_07_pm",
                name = "WhatsApp Image 2026-12-12 at 6.47.07 PM",
                imageKey = "attached_whatsapp_20261212",
                category = "Signature",
                bottleSize = "50ml",
                featured = true,
                bestSeller = false
            )
        )

        fun defaultAttachedPerfumeProducts(): List<Product> = attachedPerfumeSeeds.map { seed ->
            Product(
                id = seed.docId,
                name = seed.name,
                subtitle = "DEER SCENTS Official Collection • ${seed.bottleSize}",
                description = "Official DEER SCENTS luxury fragrance (${seed.bottleSize}). Set price in PKR, sale price, bottle sizes, and stock in Admin Panel.",
                category = seed.category,
                bottleSize = seed.bottleSize,
                sizeOptions = listOf("15ml", "30ml", "50ml"),
                fragranceNotes = emptyList(),
                pricePkr = null,
                salePricePkr = null,
                stockCount = null,
                imageKey = seed.imageKey,
                imageUrls = emptyList(),
                featured = seed.featured,
                newArrival = true,
                bestSeller = seed.bestSeller,
                archived = false
            )
        }
    }

    suspend fun seedInitialSignatureCatalog(): Result<Unit> = syncAttachedPerfumeProducts()

    /**
     * Ensures all 5 attached perfume image products exist in Firestore with prices left empty
     * for Admin to fill. Never overwrites existing products or prices already entered by Admin.
     */
    suspend fun syncAttachedPerfumeProducts(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            var createdCount = 0
            for (seed in attachedPerfumeSeeds) {
                val ref = db.collection("products").document(seed.docId)
                val snap = ref.get().await()
                if (!snap.exists()) {
                    val payload = mapOf(
                        "name" to seed.name,
                        "subtitle" to "DEER SCENTS Official Collection • ${seed.bottleSize}",
                        "description" to "Official DEER SCENTS luxury fragrance (${seed.bottleSize}). Set price in PKR, sale price, bottle sizes, and stock in Admin Panel.",
                        "category" to seed.category,
                        "bottleSize" to seed.bottleSize,
                        "sizeOptions" to listOf("15ml", "30ml", "50ml"),
                        "fragranceNotes" to emptyList<String>(),
                        "imageKey" to seed.imageKey,
                        "imageUrls" to emptyList<String>(),
                        "featured" to seed.featured,
                        "newArrival" to true,
                        "bestSeller" to seed.bestSeller,
                        "archived" to false,
                        "ratingAvg" to 0.0,
                        "reviewCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(ref, payload)
                    createdCount++
                }
            }
            if (createdCount > 0) {
                batch.commit().await()
                writeAuditLogBestEffort(
                    action = "SYNC_ATTACHED_PERFUMES",
                    targetPath = "products",
                    details = "Added $createdCount attached perfume product(s) with empty prices"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "products")
            Result.failure(e)
        }
    }

    suspend fun upsertCategory(
        categoryId: String?,
        name: String,
        description: String,
        sortOrder: Long,
        active: Boolean
    ): Result<Unit> {
        val targetId = categoryId?.takeIf { it.isNotBlank() }
            ?: name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
                .ifBlank { "cat_${System.currentTimeMillis().toString().takeLast(5)}" }
        val path = "categories/$targetId"
        return try {
            requireUserId()
            val cleanName = name.trim().take(50)
            require(cleanName.isNotEmpty()) { "Category name required" }
            val ref = db.collection("categories").document(targetId)
            if (categoryId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "name" to cleanName,
                        "description" to description.trim().take(250),
                        "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "description" to description.trim().take(250),
                        "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLogBestEffort("UPSERT_CATEGORY", path, "name=$cleanName, active=$active")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            writeAuditLogBestEffort("DELETE_CATEGORY", path, "Deleted category $categoryId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertProduct(
        productId: String?,
        name: String,
        subtitle: String,
        description: String,
        category: String,
        bottleSize: String,
        sizeOptions: List<String>,
        fragranceNotes: List<String>,
        pricePkr: Long?,
        salePricePkr: Long?,
        stockCount: Long?,
        imageKey: String,
        imageUrls: List<String>,
        featured: Boolean,
        newArrival: Boolean,
        bestSeller: Boolean,
        archived: Boolean = false,
        offerTag: String?
    ): Result<Unit> {
        val targetId = productId?.takeIf { it.isNotBlank() }
            ?: name.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(40)
                .ifBlank { "perfume" } + "_" + System.currentTimeMillis().toString().takeLast(5)
        val path = "products/$targetId"
        return try {
            requireUserId()
            require(name.trim().isNotEmpty()) { "Product name required" }
            val ref = db.collection("products").document(targetId)
            val cleanSizes = sizeOptions.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(8)
                .ifEmpty { listOf(bottleSize.trim().ifBlank { "50ml" }) }
            val cleanNotes = fragranceNotes.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(15)
            val cleanGallery = imageUrls.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)
            val coverImage = cleanGallery.firstOrNull()?.take(340_000)

            if (productId.isNullOrBlank()) {
                val payload = mapOf(
                    "name" to name.trim().take(100),
                    "subtitle" to subtitle.trim().take(160),
                    "description" to description.trim().take(1500),
                    "category" to category.trim().ifBlank { "Signature" }.take(50),
                    "bottleSize" to bottleSize.trim().ifBlank { "50ml" }.take(30),
                    "sizeOptions" to cleanSizes,
                    "fragranceNotes" to cleanNotes,
                    "pricePkr" to pricePkr?.coerceIn(0L, 10_000_000L),
                    "salePricePkr" to salePricePkr?.coerceIn(0L, 10_000_000L),
                    "stockCount" to stockCount?.coerceIn(0L, 1_000_000L),
                    "imageKey" to imageKey.trim().ifBlank { "attached_megamare" }.take(60),
                    "imageUrl" to coverImage,
                    "imageUrls" to cleanGallery,
                    "featured" to featured,
                    "newArrival" to newArrival,
                    "bestSeller" to bestSeller,
                    "archived" to archived,
                    "offerTag" to offerTag?.trim()?.takeIf { it.isNotEmpty() }?.take(50),
                    "ratingAvg" to 0.0,
                    "reviewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to name.trim().take(100),
                    "subtitle" to subtitle.trim().take(160),
                    "description" to description.trim().take(1500),
                    "category" to category.trim().ifBlank { "Signature" }.take(50),
                    "bottleSize" to bottleSize.trim().ifBlank { "50ml" }.take(30),
                    "sizeOptions" to cleanSizes,
                    "fragranceNotes" to cleanNotes,
                    "imageKey" to imageKey.trim().ifBlank { "attached_megamare" }.take(60),
                    "imageUrls" to cleanGallery,
                    "featured" to featured,
                    "newArrival" to newArrival,
                    "bestSeller" to bestSeller,
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["pricePkr"] = pricePkr?.coerceIn(0L, 10_000_000L) ?: FieldValue.delete()
                updates["salePricePkr"] = salePricePkr?.coerceIn(0L, 10_000_000L) ?: FieldValue.delete()
                updates["stockCount"] = stockCount?.coerceIn(0L, 1_000_000L) ?: FieldValue.delete()
                updates["imageUrl"] = coverImage ?: FieldValue.delete()
                updates["offerTag"] = offerTag?.trim()?.takeIf { it.isNotEmpty() }?.take(50) ?: FieldValue.delete()
                ref.update(updates).await()
            }
            writeAuditLogBestEffort(
                action = if (productId.isNullOrBlank()) "CREATE_PRODUCT" else "UPDATE_PRODUCT",
                targetPath = path,
                details = "name=${name.trim()}, pricePkr=$pricePkr, salePricePkr=$salePricePkr, stock=$stockCount, imgs=${cleanGallery.size}, archived=$archived"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProductPriceStock(
        productId: String,
        pricePkr: Long?,
        salePricePkr: Long?,
        stockCount: Long?,
        sizeOptions: List<String>
    ): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            val cleanSizes = sizeOptions.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(8)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanSizes.isNotEmpty()) {
                updates["sizeOptions"] = cleanSizes
                updates["bottleSize"] = cleanSizes.first().take(30)
            }
            updates["pricePkr"] = pricePkr?.coerceIn(0L, 10_000_000L) ?: FieldValue.delete()
            updates["salePricePkr"] = salePricePkr?.coerceIn(0L, 10_000_000L) ?: FieldValue.delete()
            updates["stockCount"] = stockCount?.coerceIn(0L, 1_000_000L) ?: FieldValue.delete()
            db.collection("products").document(productId).update(updates).await()
            writeAuditLogBestEffort("UPDATE_PRICE_STOCK", path, "price=$pricePkr, sale=$salePricePkr, stock=$stockCount")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProductImages(
        productId: String,
        imageUrls: List<String>,
        imageKey: String
    ): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            val cleanGallery = imageUrls.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)
            val coverImage = cleanGallery.firstOrNull()?.take(340_000)
            val updates = mutableMapOf<String, Any>(
                "imageKey" to imageKey.trim().ifBlank { "attached_megamare" }.take(60),
                "imageUrls" to cleanGallery,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["imageUrl"] = coverImage ?: FieldValue.delete()
            db.collection("products").document(productId).update(updates).await()
            writeAuditLogBestEffort(
                action = if (cleanGallery.isEmpty()) "REMOVE_PRODUCT_IMAGES" else "UPDATE_PRODUCT_IMAGES",
                targetPath = path,
                details = "imageKey=$imageKey, galleryCount=${cleanGallery.size}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setProductArchived(productId: String, archived: Boolean): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLogBestEffort(if (archived) "ARCHIVE_PRODUCT" else "RESTORE_PRODUCT", path, "archived=$archived")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            writeAuditLogBestEffort("DELETE_PRODUCT", path, "Removed product $productId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertOffer(
        offerId: String?,
        title: String,
        subtitle: String,
        badgeText: String,
        promoCode: String?,
        discountPercent: Long?,
        active: Boolean
    ): Result<Unit> {
        val targetId = offerId?.takeIf { it.isNotBlank() } ?: "offer_${System.currentTimeMillis()}"
        val path = "offers/$targetId"
        return try {
            requireUserId()
            require(title.isNotBlank()) { "Offer title required" }
            val ref = db.collection("offers").document(targetId)
            if (offerId.isNullOrBlank()) {
                val payload = mapOf(
                    "title" to title.trim().take(100),
                    "subtitle" to subtitle.trim().take(250),
                    "badgeText" to badgeText.trim().ifBlank { "SPECIAL OFFER" }.take(40),
                    "promoCode" to promoCode?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
                    "discountPercent" to discountPercent?.coerceIn(0L, 90L),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to title.trim().take(100),
                    "subtitle" to subtitle.trim().take(250),
                    "badgeText" to badgeText.trim().ifBlank { "SPECIAL OFFER" }.take(40),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["promoCode"] = promoCode?.trim()?.takeIf { it.isNotEmpty() }?.take(30) ?: FieldValue.delete()
                updates["discountPercent"] = discountPercent?.coerceIn(0L, 90L) ?: FieldValue.delete()
                ref.update(updates).await()
            }
            writeAuditLogBestEffort("UPSERT_OFFER", path, "title=${title.trim()}, active=$active")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOffer(offerId: String): Result<Unit> {
        val path = "offers/$offerId"
        return try {
            requireUserId()
            db.collection("offers").document(offerId).delete().await()
            writeAuditLogBestEffort("DELETE_OFFER", path, "Deleted offer $offerId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addProductReview(
        productId: String,
        userName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val path = "products/$productId/reviews"
        return try {
            val uid = requireUserId()
            require(comment.trim().isNotEmpty()) { "Review comment cannot be empty" }
            val ref = db.collection("products").document(productId)
                .collection("reviews").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "userName" to userName.trim().ifBlank { "Verified Customer" }.take(80),
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "comment" to comment.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addToCart(product: Product, selectedSize: String, quantity: Long = 1L): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val cleanSize = selectedSize.trim().ifBlank { product.bottleSize }.take(30)
        val cartDocId = "${product.id}_${cleanSize.replace(Regex("[^a-zA-Z0-9_-]"), "")}".take(120)
        val path = "users/$uid/cart/$cartDocId"
        return try {
            val currentUid = requireUserId()
            val price = product.effectivePricePkr() ?: 0L
            require(price > 0L) { "Price pending Admin update. Please shop via WhatsApp for this perfume." }
            val coverUrl = product.galleryUrls().firstOrNull()?.take(340_000)
            val ref = db.collection("users").document(currentUid).collection("cart").document(cartDocId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existingQty = snap.getLong("quantity") ?: 1L
                val nextQty = (existingQty + quantity).coerceIn(1L, 50L)
                ref.update(
                    mapOf(
                        "pricePkr" to price,
                        "quantity" to nextQty,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "productId" to product.id,
                    "productName" to product.name.take(100),
                    "bottleSize" to cleanSize,
                    "pricePkr" to price,
                    "quantity" to quantity.coerceIn(1L, 50L),
                    "imageKey" to product.imageKey.ifBlank { "attached_megamare" }.take(60),
                    "imageUrl" to coverUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(cartItemId: String, newQty: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/cart/$cartItemId"
        return try {
            val currentUid = requireUserId()
            val ref = db.collection("users").document(currentUid).collection("cart").document(cartItemId)
            if (newQty <= 0L) {
                ref.delete().await()
            } else {
                ref.update(
                    mapOf(
                        "quantity" to newQty.coerceIn(1L, 50L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        shippingAddress: String,
        cartItems: List<CartItem>,
        coinsToRedeem: Long,
        channel: String = "IN_APP"
    ): Result<String> {
        val path = "orders"
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty()) { "Cart is empty" }
            require(customerName.trim().length >= 2) { "Full name required" }
            require(customerPhone.trim().length >= 6) { "Valid phone number required" }
            require(shippingAddress.trim().length >= 6) { "Complete shipping address required" }

            val subtotal = cartItems.sumOf { it.pricePkr * it.quantity }.coerceAtLeast(0L)
            val summary = cartItems.joinToString(" • ") {
                "${it.productName} (${it.bottleSize}) x${it.quantity}"
            }.take(1500)
            val totalItems = cartItems.sumOf { it.quantity }.coerceIn(1L, 100L)

            val settingsSnap = runCatching { db.collection("appSettings").document("admob_global").get().await() }.getOrNull()
            val settings = settingsSnap?.toObject(AppSettings::class.java) ?: AppSettings()
            val coinValuePkr = settings.coinValuePkr.coerceIn(1L, 100L)

            val orderRef = db.collection("orders").document()
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val walletCoins = (userSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
                val curPurchased = (userSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
                val curReward = (userSnap.getLong("rewardCoins") ?: (walletCoins - curPurchased)).coerceAtLeast(0L)
                val curRedeemedTotal = (userSnap.getLong("totalRedeemedCoins") ?: 0L).coerceAtLeast(0L)
                val isFrozen = userSnap.getBoolean("walletFrozen") ?: false
                val isRestricted = userSnap.getBoolean("accountRestricted") ?: false

                val safeCoins = if (coinsToRedeem > 0L) {
                    require(!isFrozen && !isRestricted) { "Wallet is frozen or restricted for coin redemption." }
                    require(settings.coinRedemptionEnabled) { "Coin redemption is currently paused by Super Admin." }
                    val maxCoinsAllowed = minOf(walletCoins, subtotal / coinValuePkr, 100_000L)
                    coinsToRedeem.coerceIn(0L, maxCoinsAllowed)
                } else 0L

                val discount = (safeCoins * coinValuePkr).coerceIn(0L, subtotal)
                val total = (subtotal - discount).coerceAtLeast(0L)

                tx.set(
                    orderRef,
                    mapOf(
                        "userId" to uid,
                        "customerName" to customerName.trim().take(80),
                        "customerPhone" to customerPhone.trim().take(30),
                        "shippingAddress" to shippingAddress.trim().take(300),
                        "itemsSummary" to summary,
                        "itemCount" to totalItems,
                        "subtotalPkr" to subtotal,
                        "coinsRedeemed" to safeCoins,
                        "discountPkr" to discount,
                        "totalPkr" to total,
                        "status" to "pending",
                        "paymentStatus" to "Cash on Delivery",
                        "channel" to channel,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                cartItems.forEach { item ->
                    tx.delete(userRef.collection("cart").document(item.id))
                }
                if (safeCoins > 0L) {
                    val deductReward = minOf(safeCoins, curReward)
                    val deductPurchased = (safeCoins - deductReward).coerceAtMost(curPurchased)
                    val usedRewardMajority = deductReward >= deductPurchased
                    tx.update(
                        userRef,
                        mapOf(
                            "deerCoins" to (walletCoins - safeCoins).coerceAtLeast(0L),
                            "rewardCoins" to (curReward - deductReward).coerceAtLeast(0L),
                            "purchasedCoins" to (curPurchased - deductPurchased).coerceAtLeast(0L),
                            "totalRedeemedCoins" to (curRedeemedTotal + safeCoins),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val txRef = userRef.collection("coinTransactions").document()
                    tx.set(
                        txRef,
                        mapOf(
                            "title" to "Redeemed on Perfume Order #${orderRef.id.takeLast(5)}",
                            "amount" to -safeCoins,
                            "txType" to "REDEEM",
                            "coinType" to if (usedRewardMajority) "REWARD" else "PURCHASED",
                            "source" to "order_checkout",
                            "referenceId" to orderRef.id,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to "cancelled",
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

    suspend fun updateOrderStatusAdmin(
        orderId: String,
        newStatus: String,
        paymentStatus: String? = null
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!paymentStatus.isNullOrBlank()) {
                updates["paymentStatus"] = paymentStatus
            }
            db.collection("orders").document(orderId).update(updates).await()
            writeAuditLogBestEffort("UPDATE_ORDER_STATUS", path, "status=$newStatus, payment=${paymentStatus ?: "unchanged"}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserGiftRedemptions(userId: String): Flow<List<GiftRedemption>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        emitAll(
            db.collection("giftRedemptions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GiftRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "giftRedemptions")
        )
    }

    fun observeAllGiftRedemptionsForAdmin(): Flow<List<GiftRedemption>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("giftRedemptions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GiftRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "giftRedemptions")
        )
    }

    suspend fun requestGiftRedemption(
        customerName: String,
        customerPhone: String,
        shippingAddress: String,
        perfumeId: String,
        perfumeName: String,
        coinsRequired: Long
    ): Result<String> {
        val path = "giftRedemptions"
        return try {
            val uid = requireUserId()
            require(coinsRequired >= 5000L) { "Minimum 5,000 Deer Coins required" }
            require(customerName.trim().length >= 2) { "Full name required" }
            require(customerPhone.trim().length >= 6) { "Phone number required" }
            require(shippingAddress.trim().length >= 6) { "Shipping address required" }
            require(perfumeId.isNotBlank() && perfumeName.isNotBlank()) { "Admin has not assigned a gift perfume yet." }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            require(!(userSnap.getBoolean("walletFrozen") ?: false)) { "Your wallet is currently frozen." }
            require(!(userSnap.getBoolean("accountRestricted") ?: false)) { "Your account is temporarily restricted." }

            val settingsSnap = runCatching { db.collection("appSettings").document("admob_global").get().await() }.getOrNull()
            val redemptionOn = settingsSnap?.getBoolean("coinRedemptionEnabled") ?: true
            require(redemptionOn) { "Reward redemption is currently paused by Super Admin." }

            val walletCoins = (userSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
            val curPurchased = (userSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
            val curReward = (userSnap.getLong("rewardCoins") ?: (walletCoins - curPurchased)).coerceAtLeast(0L)
            // Purchased coins do NOT qualify toward Mega Deer Champion! Only qualifying game reward coins count.
            val eligibleCoins = (userSnap.getLong("eligibleGiftCoins") ?: 0L).coerceAtLeast(0L)
            require(eligibleCoins >= coinsRequired && curReward >= coinsRequired && walletCoins >= coinsRequired) {
                "Mega Deer Champion requires $coinsRequired qualifying game reward coins (purchased coins do not count)."
            }

            val reqRef = db.collection("giftRedemptions").document()
            val txRef = userRef.collection("coinTransactions").document()
            val batch = db.batch()
            batch.set(
                reqRef,
                mapOf(
                    "userId" to uid,
                    "customerName" to customerName.trim().take(80),
                    "customerPhone" to customerPhone.trim().take(30),
                    "shippingAddress" to shippingAddress.trim().take(300),
                    "perfumeId" to perfumeId.take(128),
                    "perfumeName" to perfumeName.take(100),
                    "coinsSpent" to coinsRequired,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "deerCoins" to (walletCoins - coinsRequired).coerceAtLeast(0L),
                    "rewardCoins" to (curReward - coinsRequired).coerceAtLeast(0L),
                    "eligibleGiftCoins" to (eligibleCoins - coinsRequired).coerceAtLeast(0L),
                    "totalRedeemedCoins" to FieldValue.increment(coinsRequired),
                    "megaDeerChampionUnlocked" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "title" to "Mega Deer Champion Gift: $perfumeName",
                    "amount" to -coinsRequired,
                    "txType" to "REDEEM",
                    "coinType" to "REWARD",
                    "source" to "gift_redemption",
                    "referenceId" to reqRef.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(reqRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGiftRedemptionStatusAdmin(requestId: String, newStatus: String): Result<Unit> {
        val path = "giftRedemptions/$requestId"
        return try {
            requireUserId()
            db.collection("giftRedemptions").document(requestId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLogBestEffort("UPDATE_GIFT_STATUS", path, "status=$newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserCoinTransactionsAdmin(userId: String): Flow<List<CoinTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/coinTransactions"
        emitAll(
            db.collection("users").document(userId).collection("coinTransactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun adjustUserCoinsAdmin(
        targetUserId: String,
        amountDelta: Long,
        reason: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(amountDelta != 0L && amountDelta in -50_000L..50_000L) { "Adjustment must be between -50,000 and +50,000" }
            val cleanReason = reason.trim().ifBlank { "Admin Ledger Adjustment" }.take(100)
            val userRef = db.collection("users").document(targetUserId)
            val snap = userRef.get().await()
            val curCoins = (snap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
            val curPurchased = (snap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
            val curReward = (snap.getLong("rewardCoins") ?: (curCoins - curPurchased)).coerceAtLeast(0L)
            val nextReward = (curReward + amountDelta).coerceAtLeast(0L)
            val actualDelta = nextReward - curReward
            val nextCoins = (curPurchased + nextReward).coerceAtLeast(0L)
            val curEligible = (snap.getLong("eligibleGiftCoins") ?: 0L).coerceAtLeast(0L)
            val nextEligible = (curEligible + actualDelta).coerceAtLeast(0L)

            val txRef = userRef.collection("coinTransactions").document()
            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "deerCoins" to nextCoins,
                "rewardCoins" to nextReward,
                "purchasedCoins" to curPurchased,
                "eligibleGiftCoins" to nextEligible,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (actualDelta > 0L) {
                updates["totalCoinsEarned"] = FieldValue.increment(actualDelta)
            }
            batch.update(userRef, updates)
            batch.set(
                txRef,
                mapOf(
                    "title" to cleanReason,
                    "amount" to actualDelta,
                    "txType" to "ADMIN_ADJUST",
                    "coinType" to "REWARD",
                    "source" to "admin_ledger",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeAuditLogBestEffort("ADMIN_COIN_ADJUST", path, "type=REWARD, delta=$actualDelta, reason=$cleanReason")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLogBestEffort(action: String, targetPath: String, details: String) {
        val current = auth.currentUser ?: return
        try {
            val safeEmail = current.email?.takeIf { it.isNotBlank() } ?: "authorized-admin"
            db.collection("adminAuditLogs").document().set(
                mapOf(
                    "adminUid" to current.uid,
                    "adminEmail" to safeEmail.take(160),
                    "action" to action.take(80),
                    "targetPath" to targetPath.take(200),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun claimDailyCheckIn(currentLastDate: String?, dailyCoinCap: Long = 250L): Result<Long> {
        // Policy: Coins are strictly earned through verified gameplay; daily check-in records attendance only (0 free coins).
        val today = todayKey()
        if (currentLastDate == today) return Result.success(0L)
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid).update(
                mapOf(
                    "lastDailyCheckIn" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(0L)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordGameResult(
        gameId: String,
        gameTitle: String,
        score: Long,
        coinsEarned: Long,
        newUnlockedStage: Long,
        completedStageNumber: Long,
        playtimeSec: Long,
        dailyMissionCompleted: Boolean,
        dailyCoinCap: Long = 250L
    ): Result<Long> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/gameStats/$gameId"
        return try {
            val currentUid = requireUserId()
            val today = todayKey()
            val gameEnum = ArcadeGameId.entries.firstOrNull { it.id == gameId }
            val maxStages = (gameEnum?.totalStages ?: 1000).toLong()

            val userRef = db.collection("users").document(currentUid)
            val userSnap = userRef.get().await()
            val displayName = (userSnap.getString("displayName") ?: auth.currentUser?.displayName ?: "Player").take(80)
            val currentDailyDate = userSnap.getString("dailyCoinsDate")
            val currentDailyEarned = if (currentDailyDate == today) (userSnap.getLong("dailyCoinsEarned") ?: 0L) else 0L
            val isFrozen = userSnap.getBoolean("walletFrozen") ?: false
            val isRestricted = userSnap.getBoolean("accountRestricted") ?: false
            val curTotalCoins = (userSnap.getLong("deerCoins") ?: 0L).coerceAtLeast(0L)
            val curPurchased = (userSnap.getLong("purchasedCoins") ?: 0L).coerceAtLeast(0L)
            val curReward = (userSnap.getLong("rewardCoins") ?: (curTotalCoins - curPurchased)).coerceAtLeast(0L)
            val curLifetimeEarned = (userSnap.getLong("totalCoinsEarned") ?: 0L).coerceAtLeast(0L)
            val curEligibleGift = (userSnap.getLong("eligibleGiftCoins") ?: 0L).coerceAtLeast(0L)

            val settingsSnap = runCatching { db.collection("appSettings").document("admob_global").get().await() }.getOrNull()
            val settings = settingsSnap?.toObject(AppSettings::class.java) ?: AppSettings()
            val gameCfgSnap = runCatching { db.collection("gameConfigs").document(gameId).get().await() }.getOrNull()
            val gameEnabled = gameCfgSnap?.getBoolean("enabled") ?: true
            val configuredReward = (gameCfgSnap?.getLong("baseCoinReward") ?: 1L).coerceIn(0L, 50L)

            val statRef = userRef.collection("gameStats").document(gameId)
            val snap = statRef.get().await()

            val prevHigh = snap.getLong("highScore") ?: 0L
            val prevStage = snap.getLong("unlockedStage") ?: 1L
            val prevCompleted = snap.getLong("completedStages") ?: 0L
            val prevPlays = snap.getLong("playsCount") ?: 0L
            val prevAchievements = (snap.get("achievements") as? List<*>)
                ?.filterIsInstance<String>()
                ?: emptyList()

            val validPlaytime = playtimeSec >= 4L
            val validStageCleared = completedStageNumber in 1L..maxStages &&
                completedStageNumber <= prevStage &&
                coinsEarned > 0L &&
                validPlaytime &&
                gameEnabled &&
                settings.coinEarningEnabled &&
                !isFrozen &&
                !isRestricted
            val stageKey = "${gameId}_s$completedStageNumber"
            val stageCompletionRef = userRef.collection("stageCompletions").document(stageKey)
            val alreadyCompleted = if (validStageCleared) {
                stageCompletionRef.get().await().exists()
            } else {
                true
            }
            val effectiveDailyCap = settings.dailyCoinCap.takeIf { it > 0L } ?: dailyCoinCap
            val remainingDaily = (effectiveDailyCap - currentDailyEarned).coerceAtLeast(0L)
            val underDailyCap = effectiveDailyCap <= 0L || remainingDaily > 0L
            val safeCoins = if (validStageCleared && !alreadyCompleted && underDailyCap && configuredReward > 0L) {
                configuredReward.coerceIn(1L, 50L)
            } else 0L

            val requestedNextUnlock = if (completedStageNumber in 1L..maxStages && completedStageNumber <= prevStage && coinsEarned > 0L) {
                (completedStageNumber + 1L).coerceAtMost(maxStages)
            } else {
                prevStage
            }
            val safeStage = newUnlockedStage.coerceIn(1L, maxStages).coerceAtMost(prevStage + 1L)
            val safeScore = score.coerceIn(0L, 100_000_000L)
            val safePlaytime = playtimeSec.coerceIn(1L, 7200L)

            val nextUnlocked = maxOf(prevStage, minOf(safeStage, requestedNextUnlock)).coerceIn(1L, maxStages)
            val stageCreditDelta = if (safeCoins > 0L) 1L else 0L
            val nextCompleted = (prevCompleted + stageCreditDelta).coerceIn(0L, maxStages)
            val nextHigh = maxOf(prevHigh, safeScore)
            val nextAchievements = if (gameEnum != null) {
                StageCatalog.computeUnlockedAchievements(
                    game = gameEnum,
                    currentAchievements = prevAchievements,
                    unlockedStage = nextUnlocked,
                    highScore = nextHigh,
                    playsCount = prevPlays + 1L,
                    missionCompleted = dailyMissionCompleted
                )
            } else prevAchievements

            val batch = db.batch()
            if (!snap.exists()) {
                val statPayload = mapOf(
                    "gameId" to gameId,
                    "highScore" to safeScore,
                    "unlockedStage" to nextUnlocked,
                    "completedStages" to nextCompleted,
                    "playsCount" to 1L,
                    "totalPlaytimeSec" to safePlaytime,
                    "dailyMissionCompletedDate" to if (dailyMissionCompleted) today else null,
                    "totalCoinsFromGame" to safeCoins,
                    "achievements" to nextAchievements,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(statRef, statPayload)
            } else {
                val updates = mutableMapOf<String, Any>(
                    "highScore" to nextHigh,
                    "unlockedStage" to nextUnlocked,
                    "completedStages" to nextCompleted,
                    "playsCount" to FieldValue.increment(1L),
                    "totalPlaytimeSec" to FieldValue.increment(safePlaytime),
                    "totalCoinsFromGame" to FieldValue.increment(safeCoins),
                    "achievements" to nextAchievements,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (dailyMissionCompleted) {
                    updates["dailyMissionCompletedDate"] = today
                }
                batch.update(statRef, updates)
            }

            val nextLifetimeEarned = curLifetimeEarned + safeCoins
            val nextEligibleGift = curEligibleGift + safeCoins
            val nextVip = DeerCoinEconomyDefaults.computeVipLevel(nextLifetimeEarned, settings)
            val unlockedChampion = (userSnap.getBoolean("megaDeerChampionUnlocked") ?: false) ||
                (nextEligibleGift >= settings.giftCoinThreshold)

            val userUpdates = mutableMapOf<String, Any>(
                "gamesPlayed" to FieldValue.increment(1L),
                "totalPlaytimeSec" to FieldValue.increment(safePlaytime),
                "dailyCoinsDate" to today,
                "dailyCoinsEarned" to (currentDailyEarned + safeCoins),
                "vipLevel" to nextVip,
                "megaDeerChampionUnlocked" to unlockedChampion,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeCoins > 0L) {
                userUpdates["deerCoins"] = (curTotalCoins + safeCoins)
                userUpdates["rewardCoins"] = (curReward + safeCoins)
                userUpdates["purchasedCoins"] = curPurchased
                userUpdates["totalCoinsEarned"] = nextLifetimeEarned
                userUpdates["eligibleGiftCoins"] = nextEligibleGift
                userUpdates["lastAwardedStageKey"] = stageKey

                batch.set(
                    stageCompletionRef,
                    mapOf(
                        "gameId" to gameId,
                        "stageNumber" to completedStageNumber,
                        "coinsAwarded" to safeCoins,
                        "completedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = userRef.collection("coinTransactions").document("stage_$stageKey")
                batch.set(
                    txRef,
                    mapOf(
                        "title" to "$gameTitle • Stage $completedStageNumber Cleared",
                        "amount" to safeCoins,
                        "txType" to "EARN",
                        "coinType" to "REWARD",
                        "source" to gameId,
                        "referenceId" to stageKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(userRef, userUpdates)

            val allStats = userRef.collection("gameStats").get().await()
            var totalScoreSum = nextHigh
            var totalStagesSum = nextCompleted
            allStats.documents.forEach { doc ->
                if (doc.id != gameId) {
                    totalScoreSum += (doc.getLong("highScore") ?: 0L)
                    totalStagesSum += (doc.getLong("completedStages") ?: 0L)
                }
            }
            val lbRef = db.collection("leaderboard").document(currentUid)
            batch.set(
                lbRef,
                mapOf(
                    "userId" to currentUid,
                    "displayName" to displayName,
                    "totalScore" to totalScoreSum.coerceIn(0L, 1_000_000_000L),
                    "totalStagesCleared" to totalStagesSum.coerceIn(0L, 10_000L),
                    "gamesPlayed" to ((userSnap.getLong("gamesPlayed") ?: 0L) + 1L),
                    "totalPlaytimeSec" to ((userSnap.getLong("totalPlaytimeSec") ?: 0L) + safePlaytime),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(safeCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
