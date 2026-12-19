package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppSettings
import com.example.data.model.CoinPackage
import com.example.data.model.CoinPurchaseRequest
import com.example.data.model.CoinTransaction
import com.example.data.model.CoinTransfer
import com.example.data.model.DiscountCoupon
import com.example.data.model.FraudAnomaly
import com.example.data.model.GameConfig
import com.example.data.model.GiftRedemption
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.RewardCatalogItem
import com.example.data.model.RewardRedemption
import com.example.data.model.SpecialOffer
import com.example.data.model.SuspiciousActivityReport
import com.example.data.model.Tournament
import com.example.data.model.UserProfile
import com.example.data.model.WalletDispute
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep

private val ADMIN_SECTION_TITLES = listOf(
    "1. Overview",
    "2. Perfumes",
    "3. Categories",
    "4. Images",
    "5. Price & Stock",
    "6. Orders",
    "7. Customers",
    "8. Games",
    "9. Levels & Cups",
    "10. Coin Ledger",
    "11. Gift Claims",
    "12. AdMob",
    "13. Promotions",
    "14. Analytics",
    "15. Settings",
    "16. Security",
    "17. Coin Economy",
    "18. Transfers & Fraud",
    "19. Rewards & VIP",
    "20. Coin Analytics"
)

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    isAdminSessionUnlocked: Boolean,
    ownerEmail: String?,
    products: List<Product>,
    categories: List<ProductCategory>,
    offers: List<SpecialOffer>,
    tournaments: List<Tournament>,
    orders: List<Order>,
    giftRedemptions: List<GiftRedemption>,
    gameConfigs: List<GameConfig>,
    appSettings: AppSettings,
    users: List<UserProfile>,
    adminUsers: List<AdminUserRecord>,
    selectedCustomerTxs: List<CoinTransaction>,
    leaderboard: List<LeaderboardEntry>,
    auditLogs: List<AdminAuditLog>,
    coinPackages: List<CoinPackage> = emptyList(),
    purchaseRequests: List<CoinPurchaseRequest> = emptyList(),
    transfers: List<CoinTransfer> = emptyList(),
    suspiciousActivities: List<SuspiciousActivityReport> = emptyList(),
    disputes: List<WalletDispute> = emptyList(),
    rewardCatalog: List<RewardCatalogItem> = emptyList(),
    discountCoupons: List<DiscountCoupon> = emptyList(),
    rewardRedemptions: List<RewardRedemption> = emptyList(),
    onBack: () -> Unit,
    onSeedInitialCatalog: () -> Unit,
    onUpsertProduct: (
        productId: String?, name: String, subtitle: String, description: String, category: String,
        bottleSize: String, sizeOptions: List<String>, fragranceNotes: List<String>, pricePkr: Long?,
        salePricePkr: Long?, stockCount: Long?, imageKey: String, imageUrls: List<String>,
        featured: Boolean, newArrival: Boolean, bestSeller: Boolean, archived: Boolean, offerTag: String?
    ) -> Unit,
    onUpdateProductPriceStock: (String, Long?, Long?, Long?, List<String>) -> Unit,
    onUpdateProductImages: (String, List<String>, String) -> Unit,
    onUploadAndAttachImages: (Context, Product, List<Uri>, () -> Unit) -> Unit,
    onRemoveSingleImage: (Product, String) -> Unit,
    onUploadEditorImages: (Context, String, List<Uri>, (List<String>, String?) -> Unit) -> Unit,
    onToggleArchiveProduct: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpsertCategory: (String?, String, String, Long, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onUpsertOffer: (String?, String, String, String, String?, Long?, Boolean) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onUpdateOrderStatus: (String, String, String?) -> Unit,
    onSelectCustomerForLedger: (String) -> Unit,
    onAdjustCustomerCoins: (String, Long, String) -> Unit,
    onUpdateGiftStatus: (String, String) -> Unit,
    onSaveGameConfig: (String, Boolean, Double, Long, String) -> Unit,
    onUpsertTournament: (String?, String, String, Long, String, Boolean) -> Unit,
    onDeleteTournament: (String) -> Unit,
    onSaveAppSettings: (AppSettings) -> Unit,
    onAddAdminUser: (String, String, String, List<String>) -> Unit,
    onRemoveAdminUser: (String) -> Unit,
    onChangeOwnerPin: (String, String, (Result<Unit>) -> Unit) -> Unit,
    onLogoutAdminSession: () -> Unit,
    onAdjustCustomerCoinsByType: (String, String, Long, String) -> Unit = { _, _, _, _ -> },
    onSetUserGovernance: (String, Boolean, Boolean, String) -> Unit = { _, _, _, _ -> },
    onUpsertCoinPackage: (String?, String, Long, Long, Long, String, Long, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteCoinPackage: (String) -> Unit = {},
    onProcessPurchaseRequest: (String, Boolean, String, String) -> Unit = { _, _, _, _ -> },
    onReviewSuspiciousActivity: (String, String, String, String, Boolean) -> Unit = { _, _, _, _, _ -> },
    onResolveDispute: (String, String, Boolean, String) -> Unit = { _, _, _, _ -> },
    onUpsertRewardItem: (String?, String, String, String, Long, Long, String, Long, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onUpsertCoupon: (String?, String, String, Long, Long, Long, Long, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onUpdateRewardRedemptionStatus: (String, String) -> Unit = { _, _ -> },
    fraudAnomalies: List<FraudAnomaly> = emptyList(),
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (!isAdmin || !isAdminSessionUnlocked) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(PureWhite)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DeerScentsLogoBadge(size = 64.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text("Owner PIN Session Locked", style = MaterialTheme.typography.titleLarge)
            Text(
                "Please unlock with your private Owner Admin PIN to manage DEER SCENTS.",
                style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)) {
                Text("Return")
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCustomerId by remember { mutableStateOf<String?>(null) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductEditor by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        // Owner Security Strip (Change PIN + Secure Logout)
        Surface(color = RoyalBlueDeep, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "OWNER VAULT UNLOCKED",
                    style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showChangePinDialog = true },
                        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGold),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = "Change PIN")
                        Spacer(Modifier.width(4.dp))
                        Text("Change PIN", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onLogoutAdminSession,
                        border = BorderStroke(1.dp, CrimsonError),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Admin Logout")
                        Spacer(Modifier.width(4.dp))
                        Text("Logout", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = RoyalBlue,
            contentColor = LuxuryGold,
            edgePadding = 8.dp
        ) {
            ADMIN_SECTION_TITLES.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        when (selectedTab) {
            0 -> AdminOverviewSection(
                products = products,
                orders = orders,
                users = users,
                giftRedemptions = giftRedemptions,
                totalTransfersCount = transfers.size,
                pendingPurchaseCount = purchaseRequests.count {
                    it.status == "pending_manual_approval" || it.status == "pending_server_verification"
                },
                pendingDisputesCount = disputes.count { it.status == "open" },
                pendingRewardClaimsCount = rewardRedemptions.count { it.status == "pending" },
                onSeedInitialCatalog = onSeedInitialCatalog,
                onJumpToTab = { selectedTab = it }
            )
            1 -> AdminProductsSection(
                products = products,
                onAddClick = { editingProduct = null; showProductEditor = true },
                onEditClick = { p -> editingProduct = p; showProductEditor = true },
                onToggleArchive = onToggleArchiveProduct,
                onDeleteProduct = onDeleteProduct,
                onSeedInitialCatalog = onSeedInitialCatalog
            )
            2 -> AdminCategoriesSection(
                categories = categories,
                onUpsertCategory = onUpsertCategory,
                onDeleteCategory = onDeleteCategory
            )
            3 -> AdminProductImagesSection(
                products = products,
                onUploadAndAttachImages = onUploadAndAttachImages,
                onRemoveSingleImage = onRemoveSingleImage,
                onUpdateProductImages = onUpdateProductImages
            )
            4 -> AdminPriceStockSection(
                products = products,
                onUpdatePriceStock = onUpdateProductPriceStock
            )
            5 -> AdminOrdersSection(
                orders = orders,
                onUpdateOrderStatus = onUpdateOrderStatus
            )
            6 -> AdminCustomersSection(
                users = users,
                orders = orders,
                onInspectCustomerLedger = { uid ->
                    selectedCustomerId = uid
                    onSelectCustomerForLedger(uid)
                    selectedTab = 9
                }
            )
            7 -> AdminGamesConfigTab(
                gameConfigs = gameConfigs,
                onSaveGameConfig = onSaveGameConfig,
                appSettings = appSettings,
                onSaveAppSettings = onSaveAppSettings
            )
            8 -> AdminLevelsTournamentsSection(
                tournaments = tournaments,
                onUpsertTournament = onUpsertTournament,
                onDeleteTournament = onDeleteTournament
            )
            9 -> AdminDeerCoinsLedgerSection(
                users = users,
                selectedCustomerId = selectedCustomerId,
                selectedCustomerTxs = selectedCustomerTxs,
                onSelectCustomer = { uid ->
                    selectedCustomerId = uid
                    onSelectCustomerForLedger(uid)
                },
                onAdjustCustomerCoins = onAdjustCustomerCoins
            )
            10 -> AdminGiftRedemptionsSection(
                products = products,
                appSettings = appSettings,
                giftRedemptions = giftRedemptions,
                onSaveGiftPerfumeSettings = onSaveAppSettings,
                onUpdateGiftStatus = onUpdateGiftStatus
            )
            11 -> AdminAdMobControlSection(
                appSettings = appSettings,
                onSaveAppSettings = onSaveAppSettings
            )
            12 -> AdminPromotionsSection(
                offers = offers,
                appSettings = appSettings,
                onUpsertOffer = onUpsertOffer,
                onDeleteOffer = onDeleteOffer,
                onSaveShopAnnouncement = onSaveAppSettings
            )
            13 -> AdminSalesAnalyticsSection(
                orders = orders,
                users = users,
                leaderboard = leaderboard
            )
            14 -> AdminAppSettingsSection(
                appSettings = appSettings,
                onSaveAppSettings = onSaveAppSettings
            )
            15 -> AdminUsersSecuritySection(
                ownerEmail = ownerEmail,
                admins = adminUsers,
                auditLogs = auditLogs,
                onOpenChangePin = { showChangePinDialog = true },
                onAdminLogout = onLogoutAdminSession,
                onAddAdmin = onAddAdminUser,
                onRemoveAdmin = onRemoveAdminUser
            )
            16 -> AdminCoinEconomyTab(
                appSettings = appSettings,
                users = users,
                coinPackages = coinPackages,
                purchaseRequests = purchaseRequests,
                onSaveAppSettings = onSaveAppSettings,
                onAdjustCustomerCoinsByType = onAdjustCustomerCoinsByType,
                onSetUserGovernance = onSetUserGovernance,
                onUpsertCoinPackage = onUpsertCoinPackage,
                onDeleteCoinPackage = onDeleteCoinPackage,
                onProcessPurchaseRequest = onProcessPurchaseRequest
            )
            17 -> AdminTransfersDisputesTab(
                appSettings = appSettings,
                transfers = transfers,
                suspiciousActivities = suspiciousActivities,
                disputes = disputes,
                onSaveAppSettings = onSaveAppSettings,
                onReviewSuspiciousActivity = onReviewSuspiciousActivity,
                onResolveDispute = onResolveDispute,
                fraudAnomalies = fraudAnomalies,
                users = users,
                onFreezeUserWallet = { uid, freeze, reason ->
                    onSetUserGovernance(uid, freeze, false, reason)
                }
            )
            18 -> AdminRewardsVipTab(
                appSettings = appSettings,
                rewardCatalog = rewardCatalog,
                discountCoupons = discountCoupons,
                rewardRedemptions = rewardRedemptions,
                onSaveAppSettings = onSaveAppSettings,
                onUpsertRewardItem = onUpsertRewardItem,
                onUpsertCoupon = onUpsertCoupon,
                onUpdateRewardRedemptionStatus = onUpdateRewardRedemptionStatus
            )
            19 -> AdminCoinAnalyticsTab(
                appSettings = appSettings,
                users = users,
                transfers = transfers,
                purchaseRequests = purchaseRequests,
                rewardRedemptions = rewardRedemptions,
                selectedCustomerTxs = selectedCustomerTxs,
                onInspectCustomerLedger = { uid ->
                    selectedCustomerId = uid
                    onSelectCustomerForLedger(uid)
                    selectedTab = 9
                }
            )
        }
    }

    if (showProductEditor) {
        ProductEditorDialog(
            initial = editingProduct,
            categories = categories,
            onUploadImagesToStorage = onUploadEditorImages,
            onDismiss = { showProductEditor = false },
            onSave = { name, sub, desc, cat, size, sizes, notes, price, salePrice, stock, imgKey, imgUrls, feat, newArr, best, archived, offerTag ->
                onUpsertProduct(
                    editingProduct?.id,
                    name, sub, desc, cat, size, sizes, notes, price, salePrice, stock,
                    imgKey, imgUrls, feat, newArr, best, archived, offerTag
                )
                showProductEditor = false
            }
        )
    }

    if (showChangePinDialog) {
        ChangeAdminPinDialog(
            onDismiss = { showChangePinDialog = false },
            onChangePin = onChangeOwnerPin
        )
    }
}
