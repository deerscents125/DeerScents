package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.UiState
import com.example.data.remote.AdminSecurityRepository
import com.example.data.remote.DeerCoinAdminRepository
import com.example.data.remote.DeerCoinEconomyRepository
import com.example.data.remote.DeerScentsRepository
import com.example.data.remote.GamingUniverseRepository
import com.example.data.remote.authStateFlow
import com.example.data.remote.signOut
import com.example.ui.components.AuthScreen
import com.example.ui.components.BrandedSplashOverlay
import com.example.ui.components.DeerCoinIcon
import com.example.ui.components.DeerScentsTopAppBar
import com.example.ui.games.GameArenaScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminPinAuthScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.DeerCoinsScreen
import com.example.ui.screens.GamesHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.state.DeerScentsViewModel
import com.example.ui.theme.DeerScentsTheme
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.util.AdMobManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_SHOP = "shop"
const val ROUTE_GAMES = "games"
const val ROUTE_COINS = "coins"
const val ROUTE_PROFILE = "profile"
const val ROUTE_PRODUCT_DETAIL = "product_detail/{productId}"
const val ROUTE_CART = "cart"
const val ROUTE_GAME_ARENA = "game_arena/{gameId}"
const val ROUTE_ADMIN_PIN = "admin_pin"
const val ROUTE_ADMIN = "admin"

private data class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector?,
    val unselectedIcon: ImageVector?,
    val testTag: String
)

private val MAIN_TABS = listOf(
    MainTab(ROUTE_HOME, "HOME", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    MainTab(ROUTE_SHOP, "SHOP", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_shop"),
    MainTab(ROUTE_GAMES, "GAMES", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
    MainTab(ROUTE_COINS, "COINS", null, null, "nav_coins"),
    MainTab(ROUTE_PROFILE, "PROFILE", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeerScentsTheme {
                DeerScentsRoot()
            }
        }
    }
}

@Composable
fun DeerScentsRoot() {
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    if (showSplash) {
        BrandedSplashOverlay(onFinished = { showSplash = false })
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedDeerScentsApp(user = user)
        }
    }
}

@Composable
private fun AuthenticatedDeerScentsApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DeerScentsViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DeerScentsViewModel(
                    repository = DeerScentsRepository(db),
                    gamingRepository = GamingUniverseRepository(db),
                    adminSecurityRepository = AdminSecurityRepository(db),
                    economyRepository = DeerCoinEconomyRepository(db),
                    coinAdminRepository = DeerCoinAdminRepository(db),
                    currentUserId = user.uid,
                    displayName = user.displayName ?: "Deer Scents Guest",
                    email = user.email,
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val offersState by viewModel.offersState.collectAsStateWithLifecycle()
    val tournamentsState by viewModel.tournamentsState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val gameStatsState by viewModel.gameStatsState.collectAsStateWithLifecycle()
    val completedStageKeysState by viewModel.completedStageKeysState.collectAsStateWithLifecycle()
    val coinTxState by viewModel.coinTransactionsState.collectAsStateWithLifecycle()
    val userOrdersState by viewModel.userOrdersState.collectAsStateWithLifecycle()
    val userGiftRedemptionsState by viewModel.userGiftRedemptionsState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminGiftRedemptionsState by viewModel.adminGiftRedemptionsState.collectAsStateWithLifecycle()
    val reviewsState by viewModel.productReviewsState.collectAsStateWithLifecycle()
    val gameConfigsState by viewModel.gameConfigsState.collectAsStateWithLifecycle()
    val appSettingsState by viewModel.appSettingsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val openLudoRoomsState by viewModel.openLudoRoomsState.collectAsStateWithLifecycle()
    val myLudoRoomsState by viewModel.myLudoRoomsState.collectAsStateWithLifecycle()
    val activeLudoRoomState by viewModel.activeLudoRoomState.collectAsStateWithLifecycle()
    val ownerPinMetaState by viewModel.ownerPinMetaState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminUsersAccessState by viewModel.adminUsersAccessState.collectAsStateWithLifecycle()
    val selectedCustomerTxState by viewModel.selectedCustomerTxState.collectAsStateWithLifecycle()
    val adminAuditLogsState by viewModel.adminAuditLogsState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isAdminCheckComplete by viewModel.isAdminCheckComplete.collectAsStateWithLifecycle()
    val isAdminSessionUnlocked by viewModel.isAdminSessionUnlocked.collectAsStateWithLifecycle()
    val coinPackagesState by viewModel.coinPackagesState.collectAsStateWithLifecycle()
    val rewardCatalogState by viewModel.rewardCatalogState.collectAsStateWithLifecycle()
    val discountCouponsState by viewModel.discountCouponsState.collectAsStateWithLifecycle()
    val userClaimedRewardKeysState by viewModel.userClaimedRewardKeysState.collectAsStateWithLifecycle()
    val userPurchaseRequestsState by viewModel.userPurchaseRequestsState.collectAsStateWithLifecycle()
    val userTransfersState by viewModel.userTransfersState.collectAsStateWithLifecycle()
    val userRewardRedemptionsState by viewModel.userRewardRedemptionsState.collectAsStateWithLifecycle()
    val userDisputesState by viewModel.userDisputesState.collectAsStateWithLifecycle()
    val adminPurchaseRequestsState by viewModel.adminPurchaseRequestsState.collectAsStateWithLifecycle()
    val adminTransfersState by viewModel.adminTransfersState.collectAsStateWithLifecycle()
    val adminRewardRedemptionsState by viewModel.adminRewardRedemptionsState.collectAsStateWithLifecycle()
    val adminDisputesState by viewModel.adminDisputesState.collectAsStateWithLifecycle()
    val adminSuspiciousActivitiesState by viewModel.adminSuspiciousActivitiesState.collectAsStateWithLifecycle()

    val liveProducts = (productsState as? UiState.Success)?.data
    val products = if (!liveProducts.isNullOrEmpty()) {
        liveProducts
    } else {
        DeerScentsRepository.defaultAttachedPerfumeProducts()
    }
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val offers = (offersState as? UiState.Success)?.data ?: emptyList()
    val tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    val profile = (profileState as? UiState.Success)?.data
    val cartItems = (cartState as? UiState.Success)?.data ?: emptyList()
    val gameStats = (gameStatsState as? UiState.Success)?.data ?: emptyList()
    val completedStageKeys = (completedStageKeysState as? UiState.Success)?.data ?: emptySet()
    val coinTxs = (coinTxState as? UiState.Success)?.data ?: emptyList()
    val userOrders = (userOrdersState as? UiState.Success)?.data ?: emptyList()
    val userGiftRedemptions = (userGiftRedemptionsState as? UiState.Success)?.data ?: emptyList()
    val adminOrders = (adminOrdersState as? UiState.Success)?.data ?: emptyList()
    val adminGiftRedemptions = (adminGiftRedemptionsState as? UiState.Success)?.data ?: emptyList()
    val reviews = (reviewsState as? UiState.Success)?.data ?: emptyList()
    val gameConfigs = (gameConfigsState as? UiState.Success)?.data ?: emptyList()
    val appSettings = (appSettingsState as? UiState.Success)?.data ?: AppSettings()
    val leaderboard = (leaderboardState as? UiState.Success)?.data ?: emptyList()
    val openLudoRooms = (openLudoRoomsState as? UiState.Success)?.data ?: emptyList()
    val myLudoRooms = (myLudoRoomsState as? UiState.Success)?.data ?: emptyList()
    val activeLudoRoom = (activeLudoRoomState as? UiState.Success)?.data
    val ownerPinMeta = (ownerPinMetaState as? UiState.Success)?.data
    val adminUsers = (adminUsersState as? UiState.Success)?.data ?: emptyList()
    val adminUsersAccess = (adminUsersAccessState as? UiState.Success)?.data ?: emptyList()
    val selectedCustomerTxs = (selectedCustomerTxState as? UiState.Success)?.data ?: emptyList()
    val adminAuditLogs = (adminAuditLogsState as? UiState.Success)?.data ?: emptyList()
    val coinPackages = (coinPackagesState as? UiState.Success)?.data ?: emptyList()
    val rewardCatalog = (rewardCatalogState as? UiState.Success)?.data ?: emptyList()
    val discountCoupons = (discountCouponsState as? UiState.Success)?.data ?: emptyList()
    val userClaimedRewardKeys = (userClaimedRewardKeysState as? UiState.Success)?.data ?: emptySet()
    val userPurchaseRequests = (userPurchaseRequestsState as? UiState.Success)?.data ?: emptyList()
    val userTransfers = (userTransfersState as? UiState.Success)?.data ?: emptyList()
    val userRewardRedemptions = (userRewardRedemptionsState as? UiState.Success)?.data ?: emptyList()
    val userDisputes = (userDisputesState as? UiState.Success)?.data ?: emptyList()
    val adminPurchaseRequests = (adminPurchaseRequestsState as? UiState.Success)?.data ?: emptyList()
    val adminTransfers = (adminTransfersState as? UiState.Success)?.data ?: emptyList()
    val adminRewardRedemptions = (adminRewardRedemptionsState as? UiState.Success)?.data ?: emptyList()
    val adminDisputes = (adminDisputesState as? UiState.Success)?.data ?: emptyList()
    val adminSuspiciousActivities = (adminSuspiciousActivitiesState as? UiState.Success)?.data ?: emptyList()

    var celebrationTrigger by remember { mutableIntStateOf(0) }
    var celebrationLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel) {
        viewModel.walletCelebrationEvents.collect { label ->
            celebrationLabel = label
            celebrationTrigger += 1
        }
    }

    LaunchedEffect(appSettings) {
        AdMobManager.applySettings(context, appSettings)
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    var autoPromptedAdminPin by remember(user.uid) { mutableStateOf(false) }
    LaunchedEffect(isAdminCheckComplete, isAdmin, isAdminSessionUnlocked) {
        if (isAdminCheckComplete && isAdmin && !isAdminSessionUnlocked && !autoPromptedAdminPin) {
            autoPromptedAdminPin = true
            navController.navigate(ROUTE_ADMIN_PIN) {
                launchSingleTop = true
            }
        }
    }

    val isGameArena = currentRoute.startsWith("game_arena/")
    LaunchedEffect(currentRoute, appSettings) {
        if ((currentRoute == ROUTE_GAMES || isGameArena) && AdMobManager.hasAnyAdsEnabled(appSettings)) {
            AdMobManager.initialize(context, appSettings)
        }
    }
    val isHiddenAdminGate = currentRoute == ROUTE_ADMIN_PIN
    val isTopLevelTab = MAIN_TABS.any { it.route == currentRoute }
    val cartCount = cartItems.sumOf { it.quantity }.toInt()
    val deerCoins = profile?.deerCoins ?: 0L

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val topTitle = when {
        currentRoute == ROUTE_HOME -> "DEER SCENTS Atelier"
        currentRoute == ROUTE_SHOP -> "DEER SCENTS Shop"
        currentRoute == ROUTE_GAMES -> "DEER SCENTS Arcade"
        currentRoute == ROUTE_COINS -> "DEER SCENTS Coins"
        currentRoute == ROUTE_PROFILE -> "DEER SCENTS Account"
        currentRoute == ROUTE_CART -> "DEER SCENTS Bag"
        currentRoute == ROUTE_ADMIN -> "DEER SCENTS Admin"
        currentRoute == ROUTE_ADMIN_PIN -> "DEER SCENTS Security"
        currentRoute.startsWith("product_detail/") -> "DEER SCENTS Fragrance"
        else -> "DEER SCENTS"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && !isGameArena && !isHiddenAdminGate

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = PureWhite,
            topBar = {
                if (!isGameArena && !isHiddenAdminGate) {
                    DeerScentsTopAppBar(
                        title = topTitle,
                        deerCoins = deerCoins,
                        cartCount = cartCount,
                        onCartClick = { navController.navigate(ROUTE_CART) },
                        onCoinsClick = { navigateTab(ROUTE_COINS) },
                        showBack = !isTopLevelTab,
                        onBackClick = { navController.popBackStack() }
                    )
                }
            },
            bottomBar = {
                if (!isGameArena && !isHiddenAdminGate && !useRail) {
                    NavigationBar(
                        containerColor = PureWhite,
                        tonalElevation = 6.dp
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    if (tab.route == ROUTE_COINS) {
                                        DeerCoinIcon(size = 24.dp, contentDescription = tab.label)
                                    } else {
                                        val vec = (if (selected) tab.selectedIcon else tab.unselectedIcon) ?: Icons.Filled.Home
                                        Icon(
                                            imageVector = vec,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RoyalBlue,
                                    selectedTextColor = RoyalBlue,
                                    indicatorColor = LuxuryGoldContainer,
                                    unselectedIconColor = InkSecondary,
                                    unselectedTextColor = InkSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = PureWhite) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    if (tab.route == ROUTE_COINS) {
                                        DeerCoinIcon(size = 24.dp, contentDescription = tab.label)
                                    } else {
                                        val vec = (if (selected) tab.selectedIcon else tab.unselectedIcon) ?: Icons.Filled.Home
                                        Icon(
                                            imageVector = vec,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RoyalBlue,
                                    selectedTextColor = RoyalBlue,
                                    indicatorColor = LuxuryGoldContainer,
                                    unselectedIconColor = InkSecondary,
                                    unselectedTextColor = InkSecondary
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                profile = profile,
                                products = products,
                                offers = offers,
                                gameStats = gameStats,
                                appSettings = appSettings,
                                cartCount = cartCount,
                                onNavigateShop = { navigateTab(ROUTE_SHOP) },
                                onNavigateGames = { navigateTab(ROUTE_GAMES) },
                                onNavigateCoins = { navigateTab(ROUTE_COINS) },
                                onOpenCart = { navController.navigate(ROUTE_CART) },
                                onOpenProduct = { pid -> navController.navigate("product_detail/$pid") },
                                onLaunchGame = { game -> navController.navigate("game_arena/${game.id}") },
                                onToggleWishlist = { pid ->
                                    viewModel.toggleWishlist(pid, profile?.wishlistIds ?: emptyList())
                                },
                                onQuickAddToCart = { p -> viewModel.addToCart(p, p.bottleSize) }
                            )
                        }

                        composable(ROUTE_SHOP) {
                            ShopScreen(
                                products = products,
                                liveCategories = categories,
                                profile = profile,
                                onOpenProduct = { pid -> navController.navigate("product_detail/$pid") },
                                onToggleWishlist = { pid ->
                                    viewModel.toggleWishlist(pid, profile?.wishlistIds ?: emptyList())
                                },
                                onQuickAddToCart = { p -> viewModel.addToCart(p, p.bottleSize) }
                            )
                        }

                        composable(ROUTE_GAMES) {
                            GamesHubScreen(
                                profile = profile,
                                gameStats = gameStats,
                                gameConfigs = gameConfigs,
                                tournaments = tournaments,
                                leaderboard = leaderboard,
                                appSettings = appSettings,
                                onLaunchGame = { game -> navController.navigate("game_arena/${game.id}") },
                                onOpenProduct = { pid -> navController.navigate("product_detail/$pid") }
                            )
                        }

                        composable(ROUTE_COINS) {
                            DeerCoinsScreen(
                                currentUserId = user.uid,
                                profile = profile,
                                gameStats = gameStats,
                                transactions = coinTxs,
                                giftRedemptions = userGiftRedemptions,
                                orders = userOrders,
                                appSettings = appSettings,
                                coinPackages = coinPackages,
                                rewardCatalog = rewardCatalog,
                                discountCoupons = discountCoupons,
                                claimedRewardKeys = userClaimedRewardKeys,
                                purchaseRequests = userPurchaseRequests,
                                transfers = userTransfers,
                                rewardRedemptions = userRewardRedemptions,
                                disputes = userDisputes,
                                onLaunchGame = { game -> navController.navigate("game_arena/${game.id}") },
                                onNavigateGames = { navigateTab(ROUTE_GAMES) },
                                onNavigateShop = { navigateTab(ROUTE_SHOP) },
                                onOpenProduct = { pid -> navController.navigate("product_detail/$pid") },
                                onClaimPerfumeGift = { name, phone, addr, pid, pname, coinsReq ->
                                    viewModel.requestGiftRedemption(name, phone, addr, pid, pname, coinsReq)
                                },
                                onClaimPromotionalReward = { claimType, refId ->
                                    viewModel.claimPromotionalReward(claimType, refId)
                                },
                                onClaimReferralCode = { code, done ->
                                    viewModel.claimReferralCode(code, done)
                                },
                                onLookupRecipient = { q, cb ->
                                    viewModel.lookupTransferRecipient(q, cb)
                                },
                                onSendTransfer = { rec, ct, amt, note, done ->
                                    viewModel.sendCoinsTransfer(rec, ct, amt, note, done)
                                },
                                onSubmitPurchaseIntent = { pkg, provider ->
                                    viewModel.submitCoinPurchaseIntent(pkg, provider)
                                },
                                onRedeemCatalogReward = { reward, addr ->
                                    viewModel.redeemCatalogReward(reward, addr)
                                },
                                onSubmitDispute = { tr, reason, done ->
                                    viewModel.submitTransferDispute(tr, reason, done)
                                },
                                onNotify = { msg -> viewModel.showToast(msg) },
                                leaderboard = leaderboard,
                                onEnsureWalletSynced = { p -> viewModel.ensureWalletDirectorySynced(p) },
                                onVerifyPin = { pin -> profile?.let { viewModel.verifyWalletPin(pin, it) } == true },
                                onCreatePin = { pin, done -> viewModel.setWalletPin(pin, done) },
                                onSendTransferReceipt = { rec, ct, amt, note, done ->
                                    viewModel.sendCoinsTransferReceipt(rec, ct, amt, note, done)
                                },
                                onSubmitManualPurchase = { pkg, provider, phone, ref, note, screenshot, done ->
                                    viewModel.submitManualCoinPurchase(pkg, provider, phone, ref, note, screenshot, done)
                                },
                                onClaimTwoSidedReferral = { done ->
                                    viewModel.claimTwoSidedReferralPayout(done)
                                },
                                celebrationTrigger = celebrationTrigger,
                                celebrationLabel = celebrationLabel
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                profile = profile,
                                products = products,
                                orders = userOrders,
                                isAdmin = isAdmin,
                                onSaveProfile = { n, ph, addr -> viewModel.updateShippingProfile(n, ph, addr) },
                                onOpenProduct = { pid -> navController.navigate("product_detail/$pid") },
                                onCancelOrder = { oid -> viewModel.cancelOrder(oid) },
                                onOpenHiddenAdminPinGate = {
                                    if (isAdmin) {
                                        if (isAdminSessionUnlocked) {
                                            navController.navigate(ROUTE_ADMIN)
                                        } else {
                                            navController.navigate(ROUTE_ADMIN_PIN)
                                        }
                                    }
                                },
                                onSignOut = { signOut(credentialManager, scope) }
                            )
                        }

                        composable(
                            route = ROUTE_PRODUCT_DETAIL,
                            arguments = listOf(navArgument("productId") { type = NavType.StringType })
                        ) { entry ->
                            val productId = entry.arguments?.getString("productId") ?: ""
                            val product = products.firstOrNull { it.id == productId }
                            ProductDetailScreen(
                                product = product,
                                reviews = reviews,
                                profile = profile,
                                onSelectProductForReviews = { viewModel.selectProductForReviews(it) },
                                onToggleWishlist = { pid ->
                                    viewModel.toggleWishlist(pid, profile?.wishlistIds ?: emptyList())
                                },
                                onAddToCart = { p, size -> viewModel.addToCart(p, size) },
                                onBuyNow = { p, size ->
                                    viewModel.addToCart(p, size)
                                    navController.navigate(ROUTE_CART)
                                },
                                onSubmitReview = { pid, rating, comment ->
                                    viewModel.submitReview(
                                        pid,
                                        profile?.displayName ?: user.displayName ?: "Customer",
                                        rating,
                                        comment
                                    )
                                }
                            )
                        }

                        composable(ROUTE_CART) {
                            CartScreen(
                                cartItems = cartItems,
                                profile = profile,
                                appSettings = appSettings,
                                onUpdateQuantity = { cid, qty -> viewModel.updateCartQuantity(cid, qty) },
                                onPlaceOrder = { name, phone, addr, coins ->
                                    viewModel.placeOrder(name, phone, addr, cartItems, coins) {
                                        navigateTab(ROUTE_PROFILE)
                                    }
                                },
                                onNavigateShop = { navigateTab(ROUTE_SHOP) }
                            )
                        }

                        composable(
                            route = ROUTE_GAME_ARENA,
                            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                        ) { entry ->
                            val gid = entry.arguments?.getString("gameId") ?: ArcadeGameId.CAR_RACING.id
                            val game = ArcadeGameId.entries.firstOrNull { it.id == gid } ?: ArcadeGameId.CAR_RACING
                            val stat = gameStats.firstOrNull { it.gameId == game.id }
                            val cfg = gameConfigs.firstOrNull { it.gameId == game.id }
                            GameArenaScreen(
                                game = game,
                                gameStat = stat,
                                completedStageKeys = completedStageKeys,
                                gameConfig = cfg,
                                appSettings = appSettings,
                                currentUserId = user.uid,
                                openLudoRooms = openLudoRooms,
                                myLudoRooms = myLudoRooms,
                                activeLudoRoom = activeLudoRoom,
                                onCreateLudoRoom = { priv, maxP -> viewModel.createLudoRoom(priv, maxP) },
                                onJoinLudoByCode = { code -> viewModel.joinLudoRoomByCode(code) },
                                onJoinLudoById = { rid -> viewModel.joinLudoRoomById(rid) },
                                onStartLudoMatch = { rid -> viewModel.startLudoRoomMatch(rid) },
                                onUpdateLudoMove = { rid, st, turn, dice, rolled, toks, text, winner ->
                                    viewModel.updateLudoRoomMove(rid, st, turn, dice, rolled, toks, text, winner)
                                },
                                onLeaveLudoRoom = { viewModel.selectActiveLudoRoom(null) },
                                onSaveOutcome = { score, coins, nextStage, completedStage, playtimeSec, missionDone ->
                                    viewModel.recordGameResult(
                                        gameId = game.id,
                                        gameTitle = game.title,
                                        score = score,
                                        coinsEarned = coins,
                                        newUnlockedStage = nextStage,
                                        completedStageNumber = completedStage,
                                        playtimeSec = playtimeSec,
                                        dailyMissionCompleted = missionDone
                                    )
                                },
                                onExit = {
                                    viewModel.selectActiveLudoRoom(null)
                                    navController.popBackStack()
                                },
                                availableCoins = deerCoins,
                                onSpendHintCoins = { amount, reason, done ->
                                    viewModel.spendGameHintCoins(amount, reason, done)
                                }
                            )
                        }

                        composable(ROUTE_ADMIN_PIN) {
                            LaunchedEffect(Unit) {
                                if (!isAdmin) {
                                    viewModel.refreshAdminAccess()
                                }
                            }
                            AdminPinAuthScreen(
                                isAuthorizedAdmin = isAdmin,
                                isEmailVerified = user.isEmailVerified,
                                ownerEmail = user.email,
                                ownerPinMeta = ownerPinMeta,
                                isLoadingMeta = ownerPinMetaState is UiState.Loading,
                                isCheckingAdmin = !isAdminCheckComplete,
                                onRefreshAdminAccess = { viewModel.refreshAdminAccess() },
                                onSetupPin = { pin, onDone -> viewModel.setupOwnerPin(pin, onDone) },
                                onVerifyPin = { pin, onOutcome -> viewModel.verifyOwnerPin(pin, onOutcome) },
                                onUnlockedSuccess = {
                                    navController.navigate(ROUTE_ADMIN) {
                                        popUpTo(ROUTE_ADMIN_PIN) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onCancel = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_ADMIN) {
                            AdminDashboardScreen(
                                isAdmin = isAdmin,
                                isAdminSessionUnlocked = isAdminSessionUnlocked,
                                ownerEmail = user.email,
                                products = products,
                                categories = categories,
                                offers = offers,
                                tournaments = tournaments,
                                orders = adminOrders,
                                giftRedemptions = adminGiftRedemptions,
                                gameConfigs = gameConfigs,
                                appSettings = appSettings,
                                users = adminUsers,
                                adminUsers = adminUsersAccess,
                                selectedCustomerTxs = selectedCustomerTxs,
                                leaderboard = leaderboard,
                                auditLogs = adminAuditLogs,
                                coinPackages = coinPackages,
                                purchaseRequests = adminPurchaseRequests,
                                transfers = adminTransfers,
                                suspiciousActivities = adminSuspiciousActivities,
                                disputes = adminDisputes,
                                rewardCatalog = rewardCatalog,
                                discountCoupons = discountCoupons,
                                rewardRedemptions = adminRewardRedemptions,
                                onBack = { navController.popBackStack() },
                                onSeedInitialCatalog = { viewModel.seedInitialCatalog() },
                                onUpsertProduct = { id, n, sub, desc, cat, size, sizes, notes, price, salePrice, stock, imgKey, imgUrls, feat, newArr, best, archived, tag ->
                                    viewModel.upsertProduct(
                                        id, n, sub, desc, cat, size, sizes, notes, price, salePrice,
                                        stock, imgKey, imgUrls, feat, newArr, best, archived, tag
                                    )
                                },
                                onUpdateProductPriceStock = { pid, price, salePrice, stock, sizes ->
                                    viewModel.updateProductPriceStock(pid, price, salePrice, stock, sizes)
                                },
                                onUpdateProductImages = { pid, urls, key ->
                                    viewModel.updateProductImages(pid, urls, key)
                                },
                                onUploadAndAttachImages = { ctx, prod, uris, done ->
                                    viewModel.uploadAndAttachImagesToProduct(ctx, prod, uris, done)
                                },
                                onRemoveSingleImage = { prod, url ->
                                    viewModel.removeSingleProductImage(prod, url)
                                },
                                onUploadEditorImages = { ctx, hint, uris, onComplete ->
                                    viewModel.uploadProductImagesToStorage(ctx, hint, uris, onComplete)
                                },
                                onToggleArchiveProduct = { pid, archived ->
                                    viewModel.setProductArchived(pid, archived)
                                },
                                onDeleteProduct = { viewModel.deleteProduct(it) },
                                onUpsertCategory = { cid, name, desc, sort, active ->
                                    viewModel.upsertCategory(cid, name, desc, sort, active)
                                },
                                onDeleteCategory = { viewModel.deleteCategory(it) },
                                onUpsertOffer = { id, t, sub, badge, code, pct, active ->
                                    viewModel.upsertOffer(id, t, sub, badge, code, pct, active)
                                },
                                onDeleteOffer = { viewModel.deleteOffer(it) },
                                onUpdateOrderStatus = { oid, status, payStatus ->
                                    viewModel.updateOrderStatus(oid, status, payStatus)
                                },
                                onSelectCustomerForLedger = { uid ->
                                    viewModel.selectAdminCustomerForLedger(uid)
                                },
                                onAdjustCustomerCoins = { uid, delta, reason ->
                                    viewModel.adjustCustomerCoins(uid, delta, reason)
                                },
                                onUpdateGiftStatus = { reqId, st ->
                                    viewModel.updateGiftRedemptionStatus(reqId, st)
                                },
                                onSaveGameConfig = { gid, en, diff, rew, mission ->
                                    viewModel.upsertGameConfig(gid, en, diff, rew, mission)
                                },
                                onUpsertTournament = { tid, title, gid, stage, prize, active ->
                                    viewModel.upsertTournament(tid, title, gid, stage, prize, active)
                                },
                                onDeleteTournament = { viewModel.deleteTournament(it) },
                                onSaveAppSettings = { settings ->
                                    viewModel.saveAppSettings(settings)
                                },
                                onAddAdminUser = { uid, mail, role, perms ->
                                    viewModel.upsertAdminUser(uid, mail, role, perms)
                                },
                                onRemoveAdminUser = { uid ->
                                    viewModel.removeAdminUser(uid)
                                },
                                onChangeOwnerPin = { curPin, newPin, onDone ->
                                    viewModel.changeOwnerPin(curPin, newPin, onDone)
                                },
                                onLogoutAdminSession = {
                                    viewModel.logoutAdminSession {
                                        navController.popBackStack(ROUTE_PROFILE, inclusive = false)
                                    }
                                },
                                onAdjustCustomerCoinsByType = { uid, coinType, delta, reason ->
                                    viewModel.adjustCustomerCoinsByType(uid, coinType, delta, reason)
                                },
                                onSetUserGovernance = { uid, frozen, restricted, reason ->
                                    viewModel.setUserGovernanceAdmin(uid, frozen, restricted, reason)
                                },
                                onUpsertCoinPackage = { id, title, pricePkr, coinsAmount, bonus, badge, sort, active ->
                                    viewModel.upsertCoinPackageAdmin(id, title, pricePkr, coinsAmount, bonus, badge, sort, active)
                                },
                                onDeleteCoinPackage = { viewModel.deleteCoinPackageAdmin(it) },
                                onProcessPurchaseRequest = { reqId, approve, ref, note ->
                                    viewModel.processPurchaseRequestAdmin(reqId, approve, ref, note)
                                },
                                onReviewSuspiciousActivity = { repId, uid, st, note, clear ->
                                    viewModel.reviewSuspiciousActivityAdmin(repId, uid, st, note, clear)
                                },
                                onResolveDispute = { dispId, trId, reverse, note ->
                                    viewModel.resolveDisputeAdmin(dispId, trId, reverse, note)
                                },
                                onUpsertRewardItem = { id, title, desc, type, cost, discPkr, vip, stock, active ->
                                    viewModel.upsertRewardItemAdmin(id, title, desc, type, cost, discPkr, vip, stock, active)
                                },
                                onUpsertCoupon = { id, code, title, discPkr, discPct, minOrd, maxUses, active ->
                                    viewModel.upsertCouponAdmin(id, code, title, discPkr, discPct, minOrd, maxUses, active)
                                },
                                onUpdateRewardRedemptionStatus = { id, st ->
                                    viewModel.updateRewardRedemptionStatusAdmin(id, st)
                                },
                                fraudAnomalies = remember(adminUsers, adminTransfers) {
                                    viewModel.detectFraudAnomalies(adminUsers, adminTransfers)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
