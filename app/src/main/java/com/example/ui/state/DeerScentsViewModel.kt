package com.example.ui.state

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminSessionState
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppSettings
import com.example.data.model.CartItem
import com.example.data.model.CoinPackage
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.CoinTransaction
import com.example.data.model.CoinTransfer
import com.example.data.model.DiscountCoupon
import com.example.data.model.FraudAnomaly
import com.example.data.model.GameConfig
import com.example.data.model.GameStat
import com.example.data.model.GiftRedemption
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LudoRoom
import com.example.data.model.Order
import com.example.data.model.OwnerPinMeta
import com.example.data.model.PaymentProviderId
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.ProductReview
import com.example.data.model.RewardCatalogItem
import com.example.data.model.RewardRedemption
import com.example.data.model.SpecialOffer
import com.example.data.model.SuspiciousActivityReport
import com.example.data.model.Tournament
import com.example.data.model.TransferReceipt
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletDirectoryEntry
import com.example.data.model.WalletDispute
import com.example.data.remote.AdminSecurityRepository
import com.example.data.remote.DeerCoinAdminRepository
import com.example.data.remote.DeerCoinEconomyRepository
import com.example.data.remote.DeerScentsRepository
import com.example.data.remote.GamingUniverseRepository
import com.example.data.remote.PinVerifyOutcome
import com.example.util.FirebaseStorageHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DeerScentsViewModel(
    private val repository: DeerScentsRepository,
    private val gamingRepository: GamingUniverseRepository,
    private val adminSecurityRepository: AdminSecurityRepository,
    private val economyRepository: DeerCoinEconomyRepository,
    private val coinAdminRepository: DeerCoinAdminRepository,
    val currentUserId: String,
    private val displayName: String,
    val email: String?,
    val isEmailVerified: Boolean
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isAdminCheckComplete = MutableStateFlow(false)
    val isAdminCheckComplete: StateFlow<Boolean> = _isAdminCheckComplete.asStateFlow()

    private val _selectedProductIdForReviews = MutableStateFlow<String?>(null)
    private val _activeLudoRoomId = MutableStateFlow<String?>(null)
    private val _selectedAdminCustomerId = MutableStateFlow<String?>(null)
    val activeLudoRoomId: StateFlow<String?> = _activeLudoRoomId.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _walletCelebrationEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val walletCelebrationEvents: SharedFlow<String> = _walletCelebrationEvents.asSharedFlow()

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("DeerScentsVM", "Error in $tag", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts().toUiStateFlow("products")

    val categoriesState: StateFlow<UiState<List<ProductCategory>>> =
        repository.observeCategories().toUiStateFlow("categories")

    val offersState: StateFlow<UiState<List<SpecialOffer>>> =
        repository.observeOffers().toUiStateFlow("offers")

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        gamingRepository.observeTournaments().toUiStateFlow("tournaments")

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("profile")

    val cartState: StateFlow<UiState<List<CartItem>>> =
        repository.observeCart(currentUserId).toUiStateFlow("cart")

    val gameStatsState: StateFlow<UiState<List<GameStat>>> =
        repository.observeGameStats(currentUserId).toUiStateFlow("gameStats")

    val completedStageKeysState: StateFlow<UiState<Set<String>>> =
        repository.observeCompletedStageKeys(currentUserId).toUiStateFlow("completedStageKeys")

    val coinTransactionsState: StateFlow<UiState<List<CoinTransaction>>> =
        repository.observeCoinTransactions(currentUserId).toUiStateFlow("coinTransactions")

    val userOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeUserOrders(currentUserId).toUiStateFlow("orders")

    val userGiftRedemptionsState: StateFlow<UiState<List<GiftRedemption>>> =
        repository.observeUserGiftRedemptions(currentUserId).toUiStateFlow("userGiftRedemptions")

    val gameConfigsState: StateFlow<UiState<List<GameConfig>>> =
        gamingRepository.observeGameConfigs().toUiStateFlow("gameConfigs")

    val appSettingsState: StateFlow<UiState<AppSettings>> =
        gamingRepository.observeAppSettings().toUiStateFlow("appSettings")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        gamingRepository.observeLeaderboard().toUiStateFlow("leaderboard")

    val openLudoRoomsState: StateFlow<UiState<List<LudoRoom>>> =
        gamingRepository.observeOpenLudoRooms().toUiStateFlow("openLudoRooms")

    val myLudoRoomsState: StateFlow<UiState<List<LudoRoom>>> =
        gamingRepository.observeMyLudoRooms(currentUserId).toUiStateFlow("myLudoRooms")

    val activeLudoRoomState: StateFlow<UiState<LudoRoom?>> =
        _activeLudoRoomId.flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(null) else gamingRepository.observeLudoRoom(roomId)
        }.toUiStateFlow("activeLudoRoom")

    val ownerPinMetaState: StateFlow<UiState<OwnerPinMeta?>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) adminSecurityRepository.observeOwnerPinMeta() else flowOf(null)
        }.toUiStateFlow("ownerPinMeta")

    val adminSessionState: StateFlow<UiState<AdminSessionState?>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) adminSecurityRepository.observeAdminSession(currentUserId) else flowOf(null)
        }.toUiStateFlow("adminSession")

    private val _isAdminSessionUnlocked = MutableStateFlow(false)
    val isAdminSessionUnlocked: StateFlow<Boolean> = _isAdminSessionUnlocked.asStateFlow()

    val adminOrdersState: StateFlow<UiState<List<Order>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) repository.observeAllOrdersForAdmin() else flowOf(emptyList())
        }.toUiStateFlow("adminOrders")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) gamingRepository.observeAllUsersForAdmin() else flowOf(emptyList())
        }.toUiStateFlow("adminUsers")

    val adminGiftRedemptionsState: StateFlow<UiState<List<GiftRedemption>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) repository.observeAllGiftRedemptionsForAdmin() else flowOf(emptyList())
        }.toUiStateFlow("adminGiftRedemptions")

    val adminUsersAccessState: StateFlow<UiState<List<AdminUserRecord>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) gamingRepository.observeAdminUsers() else flowOf(emptyList())
        }.toUiStateFlow("adminUsersAccess")

    val selectedCustomerTxState: StateFlow<UiState<List<CoinTransaction>>> =
        _selectedAdminCustomerId.flatMapLatest { uid ->
            if (uid.isNullOrBlank() || !_isAdminSessionUnlocked.value) flowOf(emptyList())
            else repository.observeUserCoinTransactionsAdmin(uid)
        }.toUiStateFlow("selectedCustomerTx")

    val adminAuditLogsState: StateFlow<UiState<List<AdminAuditLog>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) gamingRepository.observeAdminAuditLogs() else flowOf(emptyList())
        }.toUiStateFlow("adminAuditLogs")

    // Deer Coin Economy User Flows
    val coinPackagesState: StateFlow<UiState<List<CoinPackage>>> =
        economyRepository.observeCoinPackages().toUiStateFlow("coinPackages")

    val rewardCatalogState: StateFlow<UiState<List<RewardCatalogItem>>> =
        economyRepository.observeRewardCatalog().toUiStateFlow("rewardCatalog")

    val discountCouponsState: StateFlow<UiState<List<DiscountCoupon>>> =
        economyRepository.observeDiscountCoupons().toUiStateFlow("discountCoupons")

    val userClaimedRewardKeysState: StateFlow<UiState<Set<String>>> =
        economyRepository.observeUserClaimedRewardKeys(currentUserId).toUiStateFlow("claimedRewards")

    val userPurchaseRequestsState: StateFlow<UiState<List<CoinPurchaseRequest>>> =
        economyRepository.observeUserPurchaseRequests(currentUserId).toUiStateFlow("userPurchaseRequests")

    val userTransfersState: StateFlow<UiState<List<CoinTransfer>>> =
        economyRepository.observeUserTransfers(currentUserId).toUiStateFlow("userTransfers")

    val userRewardRedemptionsState: StateFlow<UiState<List<RewardRedemption>>> =
        economyRepository.observeUserRewardRedemptions(currentUserId).toUiStateFlow("userRewardRedemptions")

    val userDisputesState: StateFlow<UiState<List<WalletDispute>>> =
        economyRepository.observeUserDisputes(currentUserId).toUiStateFlow("userDisputes")

    // Super Admin Coin Economy Flows
    val adminPurchaseRequestsState: StateFlow<UiState<List<CoinPurchaseRequest>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) coinAdminRepository.observeAllPurchaseRequestsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("adminPurchaseRequests")

    val adminTransfersState: StateFlow<UiState<List<CoinTransfer>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) coinAdminRepository.observeAllTransfersAdmin() else flowOf(emptyList())
        }.toUiStateFlow("adminTransfers")

    val adminRewardRedemptionsState: StateFlow<UiState<List<RewardRedemption>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) coinAdminRepository.observeAllRewardRedemptionsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("adminRewardRedemptions")

    val adminDisputesState: StateFlow<UiState<List<WalletDispute>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) coinAdminRepository.observeAllDisputesAdmin() else flowOf(emptyList())
        }.toUiStateFlow("adminDisputes")

    val adminSuspiciousActivitiesState: StateFlow<UiState<List<SuspiciousActivityReport>>> =
        _isAdminSessionUnlocked.flatMapLatest { unlocked ->
            if (unlocked) coinAdminRepository.observeSuspiciousActivitiesAdmin() else flowOf(emptyList())
        }.toUiStateFlow("adminSuspiciousActivities")

    val productReviewsState: StateFlow<UiState<List<ProductReview>>> =
        _selectedProductIdForReviews.flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList()) else repository.observeProductReviews(pid)
        }.toUiStateFlow("reviews")

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(displayName, email)
            val admin = repository.checkIsAdmin(currentUserId, email, isEmailVerified)
            _isAdmin.value = admin
            _isAdminCheckComplete.value = true
        }
        viewModelScope.launch {
            adminSessionState.collect { st ->
                val session = (st as? UiState.Success)?.data
                val nowSec = System.currentTimeMillis() / 1000L
                val valid = _isAdmin.value &&
                    session?.unlocked == true &&
                    (session.expiresAt == null || session.expiresAt.seconds > nowSec)
                _isAdminSessionUnlocked.value = valid
                if (valid) {
                    repository.seedInitialSignatureCatalog()
                    coinAdminRepository.seedEconomyDefaultsIfEmpty()
                }
            }
        }
    }

    fun refreshAdminAccess() {
        viewModelScope.launch {
            _isAdminCheckComplete.value = false
            val liveUser = Firebase.auth.currentUser
            runCatching { liveUser?.getIdToken(true)?.await() }
            val liveVerified = isEmailVerified || (liveUser?.isEmailVerified == true)
            _isAdmin.value = repository.checkIsAdmin(currentUserId, email, liveVerified)
            _isAdminCheckComplete.value = true
        }
    }

    fun setupOwnerPin(pin: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = adminSecurityRepository.setupOwnerPin(pin.toCharArray())
            if (res.isSuccess) {
                _isAdminSessionUnlocked.value = true
                repository.seedInitialSignatureCatalog()
                coinAdminRepository.seedEconomyDefaultsIfEmpty()
                _toastEvents.tryEmit("Private Admin PIN created & verified!")
            }
            onDone(res)
        }
    }

    fun verifyOwnerPin(pin: String, onOutcome: (PinVerifyOutcome) -> Unit) {
        viewModelScope.launch {
            val outcome = adminSecurityRepository.verifyAndUnlockPin(pin.toCharArray())
            if (outcome is PinVerifyOutcome.Unlocked) {
                _isAdminSessionUnlocked.value = true
                repository.seedInitialSignatureCatalog()
                coinAdminRepository.seedEconomyDefaultsIfEmpty()
            }
            onOutcome(outcome)
        }
    }

    fun changeOwnerPin(currentPin: String, newPin: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = adminSecurityRepository.changeOwnerPin(currentPin.toCharArray(), newPin.toCharArray())
            if (res.isSuccess) {
                _toastEvents.tryEmit("Admin PIN updated securely")
            }
            onDone(res)
        }
    }

    fun logoutAdminSession(onDone: () -> Unit) {
        viewModelScope.launch {
            adminSecurityRepository.lockAdminSession()
            _isAdminSessionUnlocked.value = false
            _toastEvents.tryEmit("Admin session locked securely")
            onDone()
        }
    }

    private fun currentDailyCap(): Long =
        (appSettingsState.value as? UiState.Success)?.data?.dailyCoinCap ?: 250L

    fun selectProductForReviews(productId: String) {
        _selectedProductIdForReviews.value = productId
    }

    fun selectActiveLudoRoom(roomId: String?) {
        _activeLudoRoomId.value = roomId
    }

    fun addToCart(product: Product, selectedSize: String, quantity: Long = 1L) {
        viewModelScope.launch {
            repository.addToCart(product, selectedSize, quantity)
                .onSuccess { _toastEvents.tryEmit("${product.name} ($selectedSize) added to cart") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Could not add to cart") }
        }
    }

    fun updateCartQuantity(cartItemId: String, newQuantity: Long) {
        viewModelScope.launch {
            repository.updateCartQuantity(cartItemId, newQuantity)
                .onFailure { _toastEvents.tryEmit(it.message ?: "Could not update cart") }
        }
    }

    fun toggleWishlist(productId: String, currentWishlist: List<String>) {
        viewModelScope.launch {
            repository.toggleWishlist(productId, currentWishlist)
                .onSuccess {
                    val added = productId !in currentWishlist
                    _toastEvents.tryEmit(if (added) "Added to Wishlist" else "Removed from Wishlist")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to update wishlist") }
        }
    }

    fun submitReview(productId: String, userName: String, rating: Int, comment: String) {
        viewModelScope.launch {
            repository.addProductReview(productId, userName, rating, comment)
                .onSuccess { _toastEvents.tryEmit("Review submitted — thank you!") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to post review") }
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        shippingAddress: String,
        cartItems: List<CartItem>,
        coinsToRedeem: Long,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.placeOrder(customerName, customerPhone, shippingAddress, cartItems, coinsToRedeem)
                .onSuccess { orderId ->
                    _toastEvents.tryEmit("Order placed successfully!")
                    onSuccess(orderId)
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Order placement failed") }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelOrder(orderId)
                .onSuccess { _toastEvents.tryEmit("Order cancelled") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Unable to cancel order") }
        }
    }

    fun updateShippingProfile(displayName: String, phone: String, shippingAddress: String) {
        viewModelScope.launch {
            repository.updateUserShippingProfile(displayName, phone, shippingAddress)
                .onSuccess { _toastEvents.tryEmit("Profile saved") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save profile") }
        }
    }

    fun selectAdminCustomerForLedger(userId: String?) {
        _selectedAdminCustomerId.value = userId
    }

    fun requestGiftRedemption(
        customerName: String,
        customerPhone: String,
        shippingAddress: String,
        perfumeId: String,
        perfumeName: String,
        coinsRequired: Long,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.requestGiftRedemption(
                customerName = customerName,
                customerPhone = customerPhone,
                shippingAddress = shippingAddress,
                perfumeId = perfumeId,
                perfumeName = perfumeName,
                coinsRequired = coinsRequired
            ).onSuccess {
                _toastEvents.tryEmit("Gift redemption submitted! Admin will ship $perfumeName soon.")
                onSuccess()
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Gift claim failed")
            }
        }
    }

    fun claimDailyCheckIn(lastCheckInDate: String?) {
        viewModelScope.launch {
            repository.claimDailyCheckIn(lastCheckInDate, currentDailyCap())
                .onSuccess {
                    _toastEvents.tryEmit("Daily attendance logged! Play Arcade games to earn Deer Coins.")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Check-in failed") }
        }
    }

    fun recordGameResult(
        gameId: String,
        gameTitle: String,
        score: Long,
        coinsEarned: Long,
        newUnlockedStage: Long,
        completedStageNumber: Long,
        playtimeSec: Long,
        dailyMissionCompleted: Boolean
    ) {
        viewModelScope.launch {
            repository.recordGameResult(
                gameId = gameId,
                gameTitle = gameTitle,
                score = score,
                coinsEarned = coinsEarned,
                newUnlockedStage = newUnlockedStage,
                completedStageNumber = completedStageNumber,
                playtimeSec = playtimeSec,
                dailyMissionCompleted = dailyMissionCompleted,
                dailyCoinCap = currentDailyCap()
            ).onSuccess { credited ->
                if (credited > 0L) {
                    _toastEvents.tryEmit("+$credited Deer Coin earned from $gameTitle!")
                } else if (coinsEarned > 0L) {
                    _toastEvents.tryEmit("Stage saved! Replays or daily coin limit award 0 extra coins.")
                }
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Failed to save game reward")
            }
        }
    }

    // --- Real-Time Online Ludo Multiplayer ---
    fun createLudoRoom(privateRoom: Boolean, maxPlayers: Int) {
        val playerName = (profileState.value as? UiState.Success)?.data?.displayName ?: displayName
        viewModelScope.launch {
            gamingRepository.createLudoRoom(playerName, privateRoom, maxPlayers)
                .onSuccess { roomId ->
                    _activeLudoRoomId.value = roomId
                    _toastEvents.tryEmit("Ludo room created!")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to create room") }
        }
    }

    fun joinLudoRoomByCode(roomCode: String) {
        val playerName = (profileState.value as? UiState.Success)?.data?.displayName ?: displayName
        viewModelScope.launch {
            gamingRepository.joinLudoRoomByCode(roomCode, playerName)
                .onSuccess { roomId ->
                    _activeLudoRoomId.value = roomId
                    _toastEvents.tryEmit("Joined room $roomCode!")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Room join failed") }
        }
    }

    fun joinLudoRoomById(roomId: String) {
        val playerName = (profileState.value as? UiState.Success)?.data?.displayName ?: displayName
        viewModelScope.launch {
            gamingRepository.joinLudoRoomById(roomId, playerName)
                .onSuccess { joinedId ->
                    _activeLudoRoomId.value = joinedId
                    _toastEvents.tryEmit("Joined online match!")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Unable to join match") }
        }
    }

    fun startLudoRoomMatch(roomId: String) {
        viewModelScope.launch {
            gamingRepository.startLudoRoomMatch(roomId)
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to start match") }
        }
    }

    fun updateLudoRoomMove(
        roomId: String,
        status: String,
        turnIndex: Int,
        diceValue: Int,
        hasRolled: Boolean,
        tokens: List<Int>,
        lastMoveText: String,
        winnerUid: String? = null
    ) {
        viewModelScope.launch {
            gamingRepository.updateLudoMove(
                roomId = roomId,
                status = status,
                turnIndex = turnIndex,
                diceValue = diceValue,
                hasRolled = hasRolled,
                tokens = tokens,
                lastMoveText = lastMoveText,
                winnerUid = winnerUid
            ).onFailure { _toastEvents.tryEmit(it.message ?: "Sync failed") }
        }
    }

    // --- Admin Actions ---
    fun seedInitialCatalog() {
        viewModelScope.launch {
            repository.seedInitialSignatureCatalog()
                .onSuccess { _toastEvents.tryEmit("5 attached perfume products synced") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Admin permission required") }
        }
    }

    fun showToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    fun uploadProductImagesToStorage(
        context: Context,
        productIdHint: String,
        uris: List<Uri>,
        onComplete: (List<String>, String?) -> Unit
    ) {
        viewModelScope.launch {
            val outcome = FirebaseStorageHelper.uploadProductImages(context, productIdHint, uris)
            if (outcome.errorMessage != null) {
                _toastEvents.tryEmit(outcome.errorMessage)
            } else if (outcome.uploadedUrls.isNotEmpty()) {
                _toastEvents.tryEmit("Uploaded ${outcome.uploadedUrls.size} photo(s) to Firebase Storage")
            }
            onComplete(outcome.uploadedUrls, outcome.errorMessage)
        }
    }

    fun uploadAndAttachImagesToProduct(
        context: Context,
        product: Product,
        uris: List<Uri>,
        onFinished: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val outcome = FirebaseStorageHelper.uploadProductImages(context, product.id, uris)
            if (outcome.uploadedUrls.isNotEmpty()) {
                val merged = (product.galleryUrls() + outcome.uploadedUrls).distinct().take(10)
                repository.updateProductImages(product.id, merged, product.imageKey)
                    .onSuccess { _toastEvents.tryEmit("${outcome.uploadedUrls.size} image(s) added & synced live!") }
                    .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save image URLs") }
            }
            if (outcome.errorMessage != null) {
                _toastEvents.tryEmit(outcome.errorMessage)
            }
            onFinished()
        }
    }

    fun removeSingleProductImage(product: Product, urlToRemove: String) {
        viewModelScope.launch {
            val remaining = product.galleryUrls().filter { it != urlToRemove }
            repository.updateProductImages(product.id, remaining, product.imageKey)
                .onSuccess {
                    _toastEvents.tryEmit("Image removed")
                    FirebaseStorageHelper.deleteImageByUrlBestEffort(urlToRemove)
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to remove image") }
        }
    }

    fun upsertProduct(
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
        offerTag: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.upsertProduct(
                productId, name, subtitle, description, category, bottleSize,
                sizeOptions, fragranceNotes, pricePkr, salePricePkr, stockCount,
                imageKey, imageUrls, featured, newArrival, bestSeller, archived, offerTag
            ).onSuccess {
                _toastEvents.tryEmit("Perfume saved to live catalog")
                onDone()
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Failed to save perfume")
            }
        }
    }

    fun updateProductPriceStock(
        productId: String,
        pricePkr: Long?,
        salePricePkr: Long?,
        stockCount: Long?,
        sizeOptions: List<String>
    ) {
        viewModelScope.launch {
            repository.updateProductPriceStock(productId, pricePkr, salePricePkr, stockCount, sizeOptions)
                .onSuccess { _toastEvents.tryEmit("Price & stock updated live") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to update price/stock") }
        }
    }

    fun updateProductImages(productId: String, imageUrls: List<String>, imageKey: String) {
        viewModelScope.launch {
            repository.updateProductImages(productId, imageUrls, imageKey)
                .onSuccess {
                    _toastEvents.tryEmit(if (imageUrls.isEmpty()) "Product images cleared" else "Product images synced live!")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Image update failed") }
        }
    }

    fun setProductArchived(productId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setProductArchived(productId, archived)
                .onSuccess { _toastEvents.tryEmit(if (archived) "Perfume archived from Shop" else "Perfume restored to Shop") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Archive update failed") }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { _toastEvents.tryEmit("Perfume permanently deleted") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Delete failed") }
        }
    }

    fun upsertCategory(
        categoryId: String?,
        name: String,
        description: String,
        sortOrder: Long,
        active: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.upsertCategory(categoryId, name, description, sortOrder, active)
                .onSuccess {
                    _toastEvents.tryEmit("Category saved")
                    onDone()
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Category save failed") }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
                .onSuccess { _toastEvents.tryEmit("Category deleted") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Delete failed") }
        }
    }

    fun upsertOffer(
        offerId: String?,
        title: String,
        subtitle: String,
        badgeText: String,
        promoCode: String?,
        discountPercent: Long?,
        active: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.upsertOffer(offerId, title, subtitle, badgeText, promoCode, discountPercent, active)
                .onSuccess {
                    _toastEvents.tryEmit("Offer saved")
                    onDone()
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save offer") }
        }
    }

    fun deleteOffer(offerId: String) {
        viewModelScope.launch {
            repository.deleteOffer(offerId)
                .onSuccess { _toastEvents.tryEmit("Offer deleted") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Delete failed") }
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: String, paymentStatus: String? = null) {
        viewModelScope.launch {
            repository.updateOrderStatusAdmin(orderId, newStatus, paymentStatus)
                .onSuccess { _toastEvents.tryEmit("Order updated") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Status update failed") }
        }
    }

    fun updateGiftRedemptionStatus(requestId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateGiftRedemptionStatusAdmin(requestId, newStatus)
                .onSuccess { _toastEvents.tryEmit("Gift request marked $newStatus") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Gift status update failed") }
        }
    }

    fun adjustCustomerCoins(targetUserId: String, amountDelta: Long, reason: String) {
        viewModelScope.launch {
            repository.adjustUserCoinsAdmin(targetUserId, amountDelta, reason)
                .onSuccess { _toastEvents.tryEmit("Customer Deer Coins adjusted") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Adjustment failed") }
        }
    }

    fun upsertGameConfig(
        gameId: String,
        enabled: Boolean,
        difficultyMultiplier: Double,
        baseCoinReward: Long,
        dailyMissionText: String
    ) {
        viewModelScope.launch {
            gamingRepository.upsertGameConfig(
                gameId = gameId,
                enabled = enabled,
                difficultyMultiplier = difficultyMultiplier,
                baseCoinReward = baseCoinReward,
                dailyMissionText = dailyMissionText
            ).onSuccess { _toastEvents.tryEmit("Game settings updated") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save game settings") }
        }
    }

    fun upsertTournament(
        tournamentId: String?,
        title: String,
        gameId: String,
        targetStage: Long,
        prizeDescription: String,
        active: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            gamingRepository.upsertTournament(tournamentId, title, gameId, targetStage, prizeDescription, active)
                .onSuccess {
                    _toastEvents.tryEmit("Tournament saved")
                    onDone()
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Tournament save failed") }
        }
    }

    fun deleteTournament(tournamentId: String) {
        viewModelScope.launch {
            gamingRepository.deleteTournament(tournamentId)
                .onSuccess { _toastEvents.tryEmit("Tournament deleted") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Delete failed") }
        }
    }

    fun upsertAdminUser(targetUid: String, email: String, roleLabel: String, permissions: List<String>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            gamingRepository.upsertAdminUser(targetUid, email, roleLabel, permissions)
                .onSuccess {
                    _toastEvents.tryEmit("Admin permissions saved")
                    onDone()
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save admin") }
        }
    }

    fun removeAdminUser(targetUid: String) {
        viewModelScope.launch {
            gamingRepository.removeAdminUser(targetUid)
                .onSuccess { _toastEvents.tryEmit("Admin removed") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Remove failed") }
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        viewModelScope.launch {
            gamingRepository.saveAppSettings(settings)
                .onSuccess { _toastEvents.tryEmit("Settings saved & synced") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to save settings") }
        }
    }

    // --- Deer Coin Economy User Actions ---
    fun ensureWalletDirectorySynced(profile: UserProfile? = null) {
        viewModelScope.launch {
            economyRepository.ensureWalletDirectorySynced(profile)
        }
    }

    fun setWalletPin(pin: String, onDone: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = economyRepository.setWalletPin(pin)
            res.onSuccess {
                _toastEvents.tryEmit("Wallet PIN saved securely")
                _walletCelebrationEvents.tryEmit("PIN Protected")
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Failed to save Wallet PIN")
            }
            onDone(res)
        }
    }

    fun verifyWalletPin(pin: String, profile: UserProfile): Boolean =
        economyRepository.verifyWalletPin(pin, profile)

    fun claimPromotionalReward(claimType: String, referenceId: String? = null) {
        viewModelScope.launch {
            economyRepository.claimPromotionalReward(claimType, referenceId)
                .onSuccess { coins ->
                    _toastEvents.tryEmit("+$coins Deer Coins credited!")
                    _walletCelebrationEvents.tryEmit("+$coins Coins!")
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Could not claim reward") }
        }
    }

    fun claimReferralCode(enteredCode: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            economyRepository.claimReferralCode(enteredCode)
                .onSuccess { coins ->
                    _toastEvents.tryEmit("+$coins Referral Deer Coins credited!")
                    _walletCelebrationEvents.tryEmit("+$coins Referral Bonus!")
                    onDone()
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Referral failed") }
        }
    }

    fun claimTwoSidedReferralPayout(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            economyRepository.claimTwoSidedReferralPayout()
                .onSuccess { coins ->
                    _toastEvents.tryEmit("+$coins bonus delivered to your referrer!")
                    _walletCelebrationEvents.tryEmit("Referral Unlocked!")
                    onDone()
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Milestone not unlocked yet") }
        }
    }

    fun lookupTransferRecipient(queryText: String, onResult: (Result<WalletDirectoryEntry>) -> Unit) {
        viewModelScope.launch {
            onResult(economyRepository.lookupRecipient(queryText))
        }
    }

    fun sendCoinsTransfer(
        recipient: WalletDirectoryEntry,
        coinType: String,
        amount: Long,
        note: String,
        onDone: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            val res = economyRepository.sendCoinsTransfer(recipient, coinType, amount, note)
            res.onSuccess {
                _toastEvents.tryEmit("Sent $amount Deer Coins to ${recipient.displayName}")
                _walletCelebrationEvents.tryEmit("Sent $amount Coins!")
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Transfer failed")
            }
            onDone(res)
        }
    }

    fun sendCoinsTransferReceipt(
        recipient: WalletDirectoryEntry,
        coinType: String,
        amount: Long,
        note: String,
        onDone: (Result<TransferReceipt>) -> Unit
    ) {
        viewModelScope.launch {
            val res = economyRepository.sendCoinsTransferReceipt(recipient, coinType, amount, note)
            res.onSuccess { receipt ->
                _toastEvents.tryEmit("Sent ${receipt.grossAmount} Deer Coins to ${receipt.recipientName}")
                _walletCelebrationEvents.tryEmit("Transfer Complete!")
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Transfer failed")
            }
            onDone(res)
        }
    }

    fun submitManualCoinPurchase(
        pkg: CoinPackage,
        provider: PaymentProviderId,
        senderPhone: String,
        providerRef: String,
        note: String,
        screenshotDataUrl: String?,
        onDone: (Result<String>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = economyRepository.submitManualCoinPurchase(
                pkg = pkg,
                provider = provider,
                senderPhone = senderPhone,
                providerRef = providerRef,
                note = note,
                screenshotDataUrl = screenshotDataUrl
            )
            res.onSuccess {
                _toastEvents.tryEmit("Payment proof submitted! Admin will approve shortly.")
                _walletCelebrationEvents.tryEmit("Request Submitted!")
            }.onFailure {
                _toastEvents.tryEmit(it.message ?: "Could not submit payment proof")
            }
            onDone(res)
        }
    }

    fun submitCoinPurchaseIntent(pkg: CoinPackage, provider: PaymentProviderId) {
        viewModelScope.launch {
            economyRepository.submitCoinPurchaseIntent(pkg, provider)
                .onSuccess { _toastEvents.tryEmit("Payment request queued for server verification.") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Coin purchase unavailable") }
        }
    }

    fun redeemCatalogReward(reward: RewardCatalogItem, shippingAddress: String, onVoucher: (String) -> Unit = {}) {
        viewModelScope.launch {
            economyRepository.redeemCatalogReward(reward, shippingAddress)
                .onSuccess { code ->
                    _toastEvents.tryEmit("Reward unlocked! Code: $code")
                    _walletCelebrationEvents.tryEmit("Reward Redeemed!")
                    onVoucher(code)
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Redemption failed") }
        }
    }

    fun submitTransferDispute(transfer: CoinTransfer, reason: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            economyRepository.submitTransferDispute(transfer, reason)
                .onSuccess {
                    _toastEvents.tryEmit("Dispute submitted for Admin review")
                    onDone()
                }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to submit dispute") }
        }
    }

    fun detectFraudAnomalies(users: List<UserProfile>, transfers: List<CoinTransfer>): List<FraudAnomaly> =
        coinAdminRepository.detectFraudAnomalies(users, transfers)

    fun spendGameHintCoins(amount: Long, reason: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            economyRepository.spendGameHintCoins(amount, reason)
                .onSuccess { onDone(true) }
                .onFailure {
                    _toastEvents.tryEmit(it.message ?: "Could not spend hint coins")
                    onDone(false)
                }
        }
    }

    // --- Super Admin Coin Economy Actions ---
    fun adjustCustomerCoinsByType(targetUserId: String, coinType: String, amountDelta: Long, reason: String) {
        viewModelScope.launch {
            coinAdminRepository.adjustUserCoinsByTypeAdmin(targetUserId, coinType, amountDelta, reason)
                .onSuccess { _toastEvents.tryEmit("$coinType Deer Coin wallet adjusted") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Adjustment failed") }
        }
    }

    fun setUserGovernanceAdmin(targetUserId: String, walletFrozen: Boolean, accountRestricted: Boolean, reason: String) {
        viewModelScope.launch {
            coinAdminRepository.setUserGovernanceAdmin(targetUserId, walletFrozen, accountRestricted, reason)
                .onSuccess { _toastEvents.tryEmit("User wallet governance updated") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Governance update failed") }
        }
    }

    fun upsertCoinPackageAdmin(
        packageId: String?,
        title: String,
        pricePkr: Long,
        coinsAmount: Long,
        bonusCoins: Long,
        badgeText: String,
        sortOrder: Long,
        active: Boolean
    ) {
        viewModelScope.launch {
            coinAdminRepository.upsertCoinPackageAdmin(packageId, title, pricePkr, coinsAmount, bonusCoins, badgeText, sortOrder, active)
                .onSuccess { _toastEvents.tryEmit("Coin package saved") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Package save failed") }
        }
    }

    fun deleteCoinPackageAdmin(packageId: String) {
        viewModelScope.launch {
            coinAdminRepository.deleteCoinPackageAdmin(packageId)
                .onSuccess { _toastEvents.tryEmit("Package deleted") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Delete failed") }
        }
    }

    fun upsertRewardItemAdmin(
        rewardId: String?,
        title: String,
        description: String,
        rewardType: String,
        coinsCost: Long,
        discountPkr: Long,
        minVipLevel: String,
        stockCount: Long,
        active: Boolean
    ) {
        viewModelScope.launch {
            coinAdminRepository.upsertRewardItemAdmin(rewardId, title, description, rewardType, coinsCost, discountPkr, minVipLevel, stockCount, active)
                .onSuccess { _toastEvents.tryEmit("Reward item saved") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Reward save failed") }
        }
    }

    fun upsertCouponAdmin(
        couponId: String?,
        code: String,
        title: String,
        discountPkr: Long,
        discountPercent: Long,
        minOrderPkr: Long,
        maxUses: Long,
        active: Boolean
    ) {
        viewModelScope.launch {
            coinAdminRepository.upsertCouponAdmin(couponId, code, title, discountPkr, discountPercent, minOrderPkr, maxUses, active)
                .onSuccess { _toastEvents.tryEmit("Discount coupon saved") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Coupon save failed") }
        }
    }

    fun processPurchaseRequestAdmin(requestId: String, approve: Boolean, providerRef: String, note: String) {
        viewModelScope.launch {
            coinAdminRepository.processPurchaseRequestAdmin(requestId, approve, providerRef, note)
                .onSuccess { _toastEvents.tryEmit(if (approve) "Purchase verified & credited" else "Purchase request rejected") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Failed to process purchase request") }
        }
    }

    fun updateRewardRedemptionStatusAdmin(redemptionId: String, newStatus: String) {
        viewModelScope.launch {
            coinAdminRepository.updateRewardRedemptionStatusAdmin(redemptionId, newStatus)
                .onSuccess { _toastEvents.tryEmit("Reward redemption updated") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Update failed") }
        }
    }

    fun reviewSuspiciousActivityAdmin(reportId: String, targetUserId: String, status: String, note: String, clearFlag: Boolean) {
        viewModelScope.launch {
            coinAdminRepository.reviewSuspiciousActivityAdmin(reportId, targetUserId, status, note, clearFlag)
                .onSuccess { _toastEvents.tryEmit("Suspicious activity updated") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Review failed") }
        }
    }

    fun resolveDisputeAdmin(disputeId: String, transferId: String, reverseCoins: Boolean, note: String) {
        viewModelScope.launch {
            coinAdminRepository.resolveDisputeAdmin(disputeId, transferId, reverseCoins, note)
                .onSuccess { _toastEvents.tryEmit(if (reverseCoins) "Dispute resolved & coins reversed" else "Dispute resolved") }
                .onFailure { _toastEvents.tryEmit(it.message ?: "Dispute resolution failed") }
        }
    }
}
