package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CoinTransaction
import com.example.data.model.GiftRedemption
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.SpecialOffer
import com.example.data.model.UserProfile
import com.example.ui.components.DeerCoinIcon
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder
import com.example.util.formatNumber
import com.example.util.formatPkr
import com.example.util.formatTimestamp

@Composable
fun AdminOrdersSection(
    orders: List<Order>,
    onUpdateOrderStatus: (orderId: String, status: String, paymentStatus: String?) -> Unit
) {
    var statusFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    val allStatuses = listOf("All", "pending", "confirmed", "processing", "shipped", "delivered", "cancelled")
    val filtered = remember(orders, statusFilter, searchQuery) {
        val q = searchQuery.trim()
        orders.filter { order ->
            (statusFilter == "All" || order.status == statusFilter) &&
                (q.isEmpty() ||
                    order.id.contains(q, ignoreCase = true) ||
                    order.customerName.contains(q, ignoreCase = true) ||
                    order.customerPhone.contains(q, ignoreCase = true) ||
                    order.itemsSummary.contains(q, ignoreCase = true))
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("6. Orders Management (${orders.size})", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search order #, customer name, phone, or perfume...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(allStatuses) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.uppercase()) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item { Text("No orders matching $statusFilter.", style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary)) }
        } else {
            items(filtered, key = { it.id }) { order ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Order #${order.id.takeLast(6).uppercase()}", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                            Text(formatPkr(order.totalPkr), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Text("${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary))
                        Text("Items: ${order.itemsSummary} (${order.itemCount} qty)", style = MaterialTheme.typography.bodySmall)
                        Text("Address: ${order.shippingAddress}", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                        Text("Payment: ${order.paymentStatus} • Placed: ${formatTimestamp(order.createdAt)}", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))

                        Text("Order Status:", style = MaterialTheme.typography.labelSmall.copy(color = RoyalBlue))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("pending", "confirmed", "processing", "shipped", "delivered", "cancelled")) { st ->
                                FilterChip(
                                    selected = order.status == st,
                                    onClick = { onUpdateOrderStatus(order.id, st, null) },
                                    label = { Text(st, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricBlue, selectedLabelColor = PureWhite)
                                )
                            }
                        }
                        Text("Payment Status:", style = MaterialTheme.typography.labelSmall.copy(color = RoyalBlue))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Pending", "Cash on Delivery", "Paid", "Refunded")) { ps ->
                                FilterChip(
                                    selected = order.paymentStatus == ps,
                                    onClick = { onUpdateOrderStatus(order.id, order.status, ps) },
                                    label = { Text(ps, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldSuccess, selectedLabelColor = PureWhite)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCustomersSection(
    users: List<UserProfile>,
    orders: List<Order>,
    onInspectCustomerLedger: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(users, search) {
        users.filter {
            search.isBlank() || it.displayName.contains(search, true) || (it.email ?: "").contains(search, true) || (it.phone ?: "").contains(search, true)
        }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("7. Customers Directory (${users.size})", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Search name, email, or phone...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        items(filtered, key = { it.id }) { u ->
            val orderCount = orders.count { it.userId == u.userId }
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(u.displayName, style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DeerCoinIcon(size = 16.dp, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("${formatNumber(u.deerCoins)} Coins", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    Text("${u.email ?: "No email"} • ${u.phone ?: "No phone"}", style = MaterialTheme.typography.bodySmall)
                    if (!u.shippingAddress.isNullOrBlank()) Text("Address: ${u.shippingAddress}", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                    Text("Orders: $orderCount • Games Played: ${u.gamesPlayed} • Gift Eligible: ${u.eligibleGiftCoins}/5,000", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
                    OutlinedButton(onClick = { onInspectCustomerLedger(u.userId) }) {
                        Text("Inspect & Adjust Deer Coins")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDeerCoinsLedgerSection(
    users: List<UserProfile>,
    selectedCustomerId: String?,
    selectedCustomerTxs: List<CoinTransaction>,
    onSelectCustomer: (String) -> Unit,
    onAdjustCustomerCoins: (userId: String, delta: Long, reason: String) -> Unit
) {
    val activeUid = selectedCustomerId ?: users.firstOrNull()?.userId
    val selectedUser = users.firstOrNull { it.userId == activeUid }
    var deltaText by remember { mutableStateOf("") }
    var reasonText by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeerCoinIcon(size = 28.dp)
                Text("10. Deer Coins Wallet & Ledger", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
            }
            Text("All coins are earned strictly at +1 Deer Coin per unique completed stage. Select any customer below to inspect their ledger or issue manual adjustments.", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(users, key = { it.userId }) { u ->
                    FilterChip(
                        selected = u.userId == activeUid,
                        onClick = { onSelectCustomer(u.userId) },
                        label = { Text("${u.displayName} (${u.deerCoins})") }
                    )
                }
            }
        }
        if (selectedUser != null) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer), border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${selectedUser.displayName}: ${formatNumber(selectedUser.deerCoins)} Deer Coins", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Eligible Gift Progress: ${formatNumber(selectedUser.eligibleGiftCoins)} / 5,000 • Lifetime: ${formatNumber(selectedUser.totalCoinsEarned)}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = deltaText,
                                onValueChange = { deltaText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                                label = { Text("Adjust (+/-)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = reasonText,
                                onValueChange = { reasonText = it },
                                label = { Text("Audit Reason*") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                        Button(
                            onClick = {
                                val delta = deltaText.toLongOrNull() ?: 0L
                                if (delta != 0L) {
                                    onAdjustCustomerCoins(selectedUser.userId, delta, reasonText)
                                    deltaText = ""; reasonText = ""
                                }
                            },
                            enabled = (deltaText.toLongOrNull() ?: 0L) != 0L && reasonText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Apply Server Ledger Adjustment") }
                    }
                }
            }
        }
        item { Text("Customer Transactions (${selectedCustomerTxs.size})", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)) }
        items(selectedCustomerTxs, key = { it.id }) { tx ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        DeerCoinIcon(size = 20.dp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(tx.title, style = MaterialTheme.typography.titleSmall)
                            Text("${tx.txType} • ${formatTimestamp(tx.createdAt)}", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
                        }
                    }
                    Text(
                        text = if (tx.amount >= 0L) "+${tx.amount}" else "${tx.amount}",
                        style = MaterialTheme.typography.titleSmall.copy(color = if (tx.amount >= 0L) EmeraldSuccess else CrimsonError, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun AdminGiftRedemptionsSection(
    products: List<Product>,
    appSettings: AppSettings,
    giftRedemptions: List<GiftRedemption>,
    onSaveGiftPerfumeSettings: (AppSettings) -> Unit,
    onUpdateGiftStatus: (requestId: String, status: String) -> Unit
) {
    var selectedPerfumeId by remember(appSettings.giftPerfumeId) { mutableStateOf(appSettings.giftPerfumeId ?: "") }
    var selectedPerfumeName by remember(appSettings.giftPerfumeName) { mutableStateOf(appSettings.giftPerfumeName ?: "") }
    var thresholdText by remember(appSettings.giftCoinThreshold) { mutableStateOf(appSettings.giftCoinThreshold.toString()) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("11. Perfume Gift Redemptions (5,000 Coins)", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer), border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Configure Admin-Selected Milestone Perfume", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(products.filter { !it.archived }, key = { it.id }) { p ->
                            FilterChip(
                                selected = selectedPerfumeId == p.id,
                                onClick = { selectedPerfumeId = p.id; selectedPerfumeName = "${p.name} (${p.bottleSize})" },
                                label = { Text("${p.name} (${p.bottleSize})") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it.filter { c -> c.isDigit() } },
                        label = { Text("Required Gameplay Coins (Default 5,000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveGiftPerfumeSettings(
                                appSettings.copy(
                                    giftPerfumeId = selectedPerfumeId.ifBlank { null },
                                    giftPerfumeName = selectedPerfumeName.ifBlank { null },
                                    giftCoinThreshold = (thresholdText.toLongOrNull() ?: 5000L).coerceIn(5000L, 100000L)
                                )
                            )
                        },
                        enabled = selectedPerfumeId.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save 5,000-Coin Gift Perfume") }
                }
            }
        }
        item { Text("Customer Gift Redemption Requests (${giftRedemptions.size})", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)) }
        if (giftRedemptions.isEmpty()) {
            item { Text("No 5,000-coin perfume gift requests yet.", style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary)) }
        } else {
            items(giftRedemptions, key = { it.id }) { req ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(req.perfumeName, style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                            Text("${formatNumber(req.coinsSpent)} Coins", style = MaterialTheme.typography.labelMedium)
                        }
                        Text("${req.customerName} • ${req.customerPhone}", style = MaterialTheme.typography.bodySmall)
                        Text("Address: ${req.shippingAddress}", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("pending", "approved", "shipped", "delivered", "rejected")) { st ->
                                FilterChip(
                                    selected = req.status == st,
                                    onClick = { onUpdateGiftStatus(req.id, st) },
                                    label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPromotionsSection(
    offers: List<SpecialOffer>,
    appSettings: AppSettings,
    onUpsertOffer: (id: String?, title: String, subtitle: String, badge: String, code: String?, pct: Long?, active: Boolean) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onSaveShopAnnouncement: (AppSettings) -> Unit
) {
    var showOfferEditor by remember { mutableStateOf(false) }
    var announcement by remember(appSettings.shopAnnouncement) { mutableStateOf(appSettings.shopAnnouncement) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item { Text("13. Promotions, Promo Codes & Banners", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)) }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live Home / Shop Announcement Banner", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Announcement Text (leave empty to hide)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onSaveShopAnnouncement(appSettings.copy(shopAnnouncement = announcement)) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Publish Banner") }
                }
            }
        }
        item {
            Button(
                onClick = { showOfferEditor = true },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.fillMaxWidth().testTag("admin_add_offer_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Create Special Offer Card")
            }
        }
        items(offers, key = { it.id }) { offer ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, SoftBorder)) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${offer.badgeText} ${if (!offer.promoCode.isNullOrBlank()) "• ${offer.promoCode}" else ""}", style = MaterialTheme.typography.labelSmall.copy(color = RoyalBlue))
                        Text(offer.title, style = MaterialTheme.typography.titleMedium)
                        Text(offer.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                    }
                    IconButton(onClick = { onDeleteOffer(offer.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete offer", tint = CrimsonError)
                    }
                }
            }
        }
    }

    if (showOfferEditor) {
        var title by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var badge by remember { mutableStateOf("LIMITED OFFER") }
        var code by remember { mutableStateOf("") }
        var discountPct by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showOfferEditor = false },
            title = { Text("Create Special Perfume Offer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Badge") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title*") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Offer Details") }, maxLines = 2)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Promo Code (optional)") }, singleLine = true)
                    OutlinedTextField(
                        value = discountPct,
                        onValueChange = { discountPct = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Discount % (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpsertOffer(null, title, subtitle, badge, code.takeIf { it.isNotBlank() }, discountPct.toLongOrNull(), true)
                        showOfferEditor = false
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                ) { Text("Save Offer") }
            },
            dismissButton = { TextButton(onClick = { showOfferEditor = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminSalesAnalyticsSection(
    orders: List<Order>,
    users: List<UserProfile>,
    leaderboard: List<LeaderboardEntry>
) {
    val active = orders.filter { it.status != "cancelled" }
    val revenue = active.sumOf { it.totalPkr }
    val deliveredRevenue = orders.filter { it.status == "delivered" }.sumOf { it.totalPkr }
    val avgOrder = if (active.isNotEmpty()) revenue / active.size else 0L
    val totalPlaytimeMin = users.sumOf { it.totalPlaytimeSec } / 60L
    val totalSessions = users.sumOf { it.gamesPlayed }
    val totalStagesDone = leaderboard.sumOf { it.totalStagesCleared }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item { Text("14. Sales & Gaming Analytics", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)) }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("PKR Commerce Metrics", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Text("Gross Active Sales: ${formatPkr(revenue)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Delivered Revenue: ${formatPkr(deliveredRevenue)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Average Order Value: ${formatPkr(avgOrder)}", style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = SoftBorder)
                    Text("Delivered: ${orders.count { it.status == "delivered" }} • Shipped: ${orders.count { it.status == "shipped" }} • Pending: ${orders.count { it.status == "pending" }} • Cancelled: ${orders.count { it.status == "cancelled" }}", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Arcade Engagement & Leaderboard", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Text("Players: ${users.size} • Sessions: ${formatNumber(totalSessions)} • Stages Cleared: ${formatNumber(totalStagesDone)} • Playtime: ${totalPlaytimeMin}m", style = MaterialTheme.typography.bodySmall)
                    leaderboard.take(8).forEachIndexed { idx, lb ->
                        Text("#${idx + 1} ${lb.displayName} — ${formatNumber(lb.totalScore)} pts • ${lb.totalStagesCleared} stages", style = MaterialTheme.typography.bodySmall.copy(color = InkPrimary))
                    }
                }
            }
        }
    }
}
