package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.GiftRedemption
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.UserProfile
import com.example.ui.components.ProductVisual
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarmAmber
import com.example.util.formatNumber
import com.example.util.formatPkr

@Composable
fun AdminOverviewSection(
    products: List<Product>,
    orders: List<Order>,
    users: List<UserProfile>,
    giftRedemptions: List<GiftRedemption>,
    totalTransfersCount: Int = 0,
    pendingPurchaseCount: Int = 0,
    pendingDisputesCount: Int = 0,
    pendingRewardClaimsCount: Int = 0,
    onSeedInitialCatalog: () -> Unit,
    onJumpToTab: (Int) -> Unit
) {
    val activeOrders = orders.filter { it.status != "cancelled" }
    val totalSalesPkr = activeOrders.sumOf { it.totalPkr }
    val pendingOrders = orders.count { it.status == "pending" }
    val pendingGifts = giftRedemptions.count { it.status == "pending" }
    val totalCoinsInCirculation = users.sumOf { it.effectiveTotalCoins() }
    val totalPurchased = users.sumOf { it.effectivePurchasedCoins() }
    val totalRewardCoins = users.sumOf { it.effectiveRewardCoins() }
    val totalIssued = users.sumOf { it.totalCoinsEarned + it.totalPurchasedCoins }
    val totalRedeemed = users.sumOf { it.totalRedeemedCoins }
    val totalPendingRequests = pendingOrders + pendingGifts + pendingPurchaseCount + pendingDisputesCount + pendingRewardClaimsCount
    val lowStockProducts = products.filter { !it.archived && it.stockCount != null && it.stockCount <= 5L }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                "1. Executive Dashboard Overview",
                style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OverviewKpiCard("Total Users", "${users.size}", "${formatNumber(totalCoinsInCirculation)} Coins active", Modifier.weight(1f))
                OverviewKpiCard("Total Coins Issued", formatNumber(totalIssued), "${formatNumber(totalRedeemed)} Redeemed", Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OverviewKpiCard("Purchased Coins", formatNumber(totalPurchased), "Verified top-up balance", Modifier.weight(1f))
                OverviewKpiCard("Promo Reward Coins", formatNumber(totalRewardCoins), "Non-cash loyalty wallet", Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OverviewKpiCard("Total Sales", formatPkr(totalSalesPkr), "${activeOrders.size} valid orders", Modifier.weight(1f))
                OverviewKpiCard("Pending Requests", "$totalPendingRequests", "Orders $pendingOrders • Disputes $pendingDisputesCount • Transfers $totalTransfersCount", Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OverviewKpiCard("Perfumes", "${products.count { !it.archived }}", "$pendingGifts gift claims pending", Modifier.weight(1f))
                OverviewKpiCard("Coin Purchases", "$pendingPurchaseCount pending", "$pendingRewardClaimsCount reward claims pending", Modifier.weight(1f))
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer),
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Official Attached Perfume Products", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Text(
                        "Ensure all 5 attached perfumes (MEGAMARE, AQUA DE NOIR, AROMA, AROMA (2), WhatsApp Image 2026-12-12 at 6.47.07 PM) exist with empty prices ready for you to fill.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = onSeedInitialCatalog, colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync 5 Attached Perfumes")
                    }
                }
            }
        }

        if (lowStockProducts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                    border = BorderStroke(1.dp, WarmAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Low Stock Alerts (${lowStockProducts.size})", style = MaterialTheme.typography.titleSmall.copy(color = WarmAmber, fontWeight = FontWeight.Bold))
                        lowStockProducts.forEach { p ->
                            Text("• ${p.name} (${p.bottleSize}): ${p.stockCount} remaining", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { onJumpToTab(4) }) { Text("Update Prices & Stock →") }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                border = BorderStroke(1.dp, SoftBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Actions", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onJumpToTab(1) }, modifier = Modifier.weight(1f)) { Text("Manage Perfumes") }
                        OutlinedButton(onClick = { onJumpToTab(5) }, modifier = Modifier.weight(1f)) { Text("Orders ($pendingOrders)") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onJumpToTab(10) }, modifier = Modifier.weight(1f)) { Text("Gifts ($pendingGifts)") }
                        OutlinedButton(onClick = { onJumpToTab(11) }, modifier = Modifier.weight(1f)) { Text("AdMob Setup") }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewKpiCard(title: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
        border = BorderStroke(1.dp, SoftBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
            Text(sub, style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
        }
    }
}

@Composable
fun AdminProductsSection(
    products: List<Product>,
    onAddClick: () -> Unit,
    onEditClick: (Product) -> Unit,
    onToggleArchive: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSeedInitialCatalog: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showHidden by remember { mutableStateOf(true) }

    val filtered = remember(products, search, showHidden) {
        products.filter { p ->
            (showHidden || !p.archived) &&
                (search.isBlank() || p.name.contains(search, ignoreCase = true) || p.category.contains(search, ignoreCase = true))
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("2. Perfumes Catalog (${products.size})", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.weight(1f).testTag("admin_add_product_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Perfume")
                }
                OutlinedButton(
                    onClick = onSeedInitialCatalog,
                    modifier = Modifier.weight(1f).testTag("admin_sync_attached_button")
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync 5 Attached")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search perfume or category...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Show Hidden Perfumes", style = MaterialTheme.typography.bodySmall)
                Switch(checked = showHidden, onCheckedChange = { showHidden = it })
            }
        }

        items(filtered, key = { it.id }) { p ->
            val gallery = p.galleryUrls()
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                border = BorderStroke(1.dp, if (p.archived) WarmAmber else SoftBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProductVisual(
                        imageKey = p.imageKey,
                        imageUrl = gallery.firstOrNull() ?: p.imageUrl,
                        contentDescription = p.name,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${p.name} (${p.bottleSize})" + if (p.archived) " [HIDDEN]" else "",
                            style = MaterialTheme.typography.titleSmall.copy(color = InkPrimary, fontWeight = FontWeight.Bold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${p.category} • ${formatPkr(p.effectivePricePkr())}",
                                style = MaterialTheme.typography.bodySmall.copy(color = if (p.isOnSale()) CrimsonError else RoyalBlue)
                            )
                            if (p.isOnSale()) {
                                Text(
                                    text = formatPkr(p.pricePkr),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = InkSecondary,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                )
                            }
                        }
                        Text(
                            "Stock: ${p.stockCount?.toString() ?: "Unset"} • ${gallery.size} photos",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                        )
                    }
                    IconButton(onClick = { onEditClick(p) }, modifier = Modifier.testTag("admin_edit_product_${p.id}")) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit perfume", tint = RoyalBlue)
                    }
                    IconButton(onClick = { onToggleArchive(p.id, !p.archived) }, modifier = Modifier.testTag("admin_hide_product_${p.id}")) {
                        Icon(
                            imageVector = if (p.archived) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = if (p.archived) "Show perfume in store" else "Hide perfume from store",
                            tint = if (p.archived) EmeraldSuccess else WarmAmber
                        )
                    }
                    IconButton(onClick = { onDeleteProduct(p.id) }, modifier = Modifier.testTag("admin_delete_product_${p.id}")) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete perfume", tint = CrimsonError)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCategoriesSection(
    categories: List<ProductCategory>,
    onUpsertCategory: (id: String?, name: String, desc: String, sort: Long, active: Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var sortText by remember { mutableStateOf("10") }
    var active by remember { mutableStateOf(true) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("3. Categories Management", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editingId == null) "Add Perfume Category" else "Edit Category", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sortText,
                            onValueChange = { sortText = it.filter { c -> c.isDigit() } },
                            label = { Text("Sort Order") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Active")
                            Switch(checked = active, onCheckedChange = { active = it })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onUpsertCategory(editingId, name, desc, sortText.toLongOrNull() ?: 0L, active)
                                editingId = null; name = ""; desc = ""; sortText = "10"; active = true
                            },
                            enabled = name.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.weight(1f)
                        ) { Text(if (editingId == null) "Save Category" else "Update Category") }
                        if (editingId != null) {
                            OutlinedButton(onClick = { editingId = null; name = ""; desc = ""; sortText = "10"; active = true }) { Text("Cancel") }
                        }
                    }
                }
            }
        }
        items(categories, key = { it.id }) { cat ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, SoftBorder)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cat.name} (#${cat.sortOrder})" + if (!cat.active) " [Hidden]" else "", style = MaterialTheme.typography.titleSmall)
                        if (cat.description.isNotBlank()) Text(cat.description, style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
                    }
                    IconButton(onClick = { editingId = cat.id; name = cat.name; desc = cat.description; sortText = cat.sortOrder.toString(); active = cat.active }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit category", tint = RoyalBlue)
                    }
                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete category", tint = CrimsonError)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminProductImagesSection(
    products: List<Product>,
    onUploadAndAttachImages: (context: Context, product: Product, uris: List<Uri>, onFinished: () -> Unit) -> Unit,
    onRemoveSingleImage: (product: Product, urlToRemove: String) -> Unit,
    onUpdateProductImages: (productId: String, imageUrls: List<String>, imageKey: String) -> Unit
) {
    val context = LocalContext.current
    var pendingProduct by remember { mutableStateOf<Product?>(null) }
    var uploadingProductId by remember { mutableStateOf<String?>(null) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(8)
    ) { uris ->
        val prod = pendingProduct
        pendingProduct = null
        if (prod != null && uris.isNotEmpty()) {
            uploadingProductId = prod.id
            onUploadAndAttachImages(context, prod, uris) {
                uploadingProductId = null
            }
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("4. Product Multi-Image Storage Manager", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
            Text(
                "Upload up to 10 photos per perfume to Firebase Storage. Customers swipe through all photos live on the product page.",
                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
            )
        }
        items(products, key = { it.id }) { p ->
            val gallery = p.galleryUrls()
            val isUploading = uploadingProductId == p.id

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProductVisual(p.imageKey, gallery.firstOrNull() ?: p.imageUrl, p.name, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = if (gallery.isNotEmpty()) "${gallery.size} Firebase Storage photo(s) live" else "Using Preset: ${p.imageKey}",
                                style = MaterialTheme.typography.bodySmall.copy(color = RoyalBlue)
                            )
                        }
                    }

                    if (gallery.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(gallery, key = { it }) { url ->
                                val isCover = url == gallery.first()
                                Box(modifier = Modifier.size(72.dp)) {
                                    ProductVisual(
                                        imageKey = p.imageKey,
                                        imageUrl = url,
                                        contentDescription = "Gallery image",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (!isCover) {
                                                    val reordered = listOf(url) + gallery.filter { it != url }
                                                    onUpdateProductImages(p.id, reordered, p.imageKey)
                                                }
                                            }
                                    )
                                    if (isCover) {
                                        Surface(
                                            color = RoyalBlueDeep.copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.align(Alignment.BottomStart).padding(3.dp)
                                        ) {
                                            Text(
                                                text = "COVER",
                                                style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = CrimsonError,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(22.dp)
                                            .clickable { onRemoveSingleImage(p, url) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove photo",
                                            tint = PureWhite,
                                            modifier = Modifier.padding(3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                pendingProduct = p
                                multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !isUploading,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isUploading) {
                                CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Uploading...")
                            } else {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Photos (Multi-Select)")
                            }
                        }
                        if (gallery.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onUpdateProductImages(p.id, emptyList(), p.imageKey) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError)
                            ) {
                                Text("Clear All")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPriceStockSection(
    products: List<Product>,
    onUpdatePriceStock: (productId: String, pricePkr: Long?, salePricePkr: Long?, stockCount: Long?, sizeOptions: List<String>) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("5. Prices, Sale Price, Sizes & Stock", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
            Text("Leave Sale Price blank for regular pricing. Changes sync immediately to every user's phone.", style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary))
        }
        items(products, key = { it.id }) { p ->
            var priceText by remember(p.id, p.pricePkr) { mutableStateOf(p.pricePkr?.toString() ?: "") }
            var salePriceText by remember(p.id, p.salePricePkr) { mutableStateOf(p.salePricePkr?.toString() ?: "") }
            var stockText by remember(p.id, p.stockCount) { mutableStateOf(p.stockCount?.toString() ?: "") }
            var sizesText by remember(p.id, p.sizeOptions) { mutableStateOf(p.sizeOptions.joinToString(", ")) }

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${p.name} • ${p.category}", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Price (PKR)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = salePriceText,
                            onValueChange = { salePriceText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Sale PKR") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Stock") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = sizesText,
                        onValueChange = { sizesText = it },
                        label = { Text("Sizes (e.g. 15ml, 30ml, 50ml, 100ml)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val parsedSizes = sizesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            onUpdatePriceStock(
                                p.id,
                                priceText.toLongOrNull(),
                                salePriceText.toLongOrNull(),
                                stockText.toLongOrNull(),
                                parsedSizes
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Price & Stock")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductEditorDialog(
    initial: Product?,
    categories: List<ProductCategory>,
    onUploadImagesToStorage: (context: Context, productIdHint: String, uris: List<Uri>, onComplete: (List<String>, String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        name: String, subtitle: String, description: String, category: String, bottleSize: String,
        sizeOptions: List<String>, fragranceNotes: List<String>, pricePkr: Long?, salePricePkr: Long?,
        stockCount: Long?, imageKey: String, imageUrls: List<String>, featured: Boolean,
        newArrival: Boolean, bestSeller: Boolean, archived: Boolean, offerTag: String?
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var subtitle by remember { mutableStateOf(initial?.subtitle ?: "DEER SCENTS Signature") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Signature") }
    var bottleSize by remember { mutableStateOf(initial?.bottleSize ?: "50ml") }
    var sizeOptionsText by remember { mutableStateOf((initial?.sizeOptions ?: listOf("15ml", "30ml", "50ml")).joinToString(", ")) }
    var notesText by remember { mutableStateOf((initial?.fragranceNotes ?: emptyList()).joinToString(", ")) }
    var priceText by remember { mutableStateOf(initial?.pricePkr?.toString() ?: "") }
    var salePriceText by remember { mutableStateOf(initial?.salePricePkr?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initial?.stockCount?.toString() ?: "") }
    var imageKey by remember { mutableStateOf(initial?.imageKey ?: "attached_megamare") }
    var galleryUrls by remember { mutableStateOf(initial?.galleryUrls() ?: emptyList()) }
    var isUploading by remember { mutableStateOf(false) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var newArrival by remember { mutableStateOf(initial?.newArrival ?: true) }
    var bestSeller by remember { mutableStateOf(initial?.bestSeller ?: false) }
    var archived by remember { mutableStateOf(initial?.archived ?: false) }
    var offerTag by remember { mutableStateOf(initial?.offerTag ?: "") }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            isUploading = true
            val hint = initial?.id ?: name.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "new_perfume" }
            onUploadImagesToStorage(context, hint, uris) { uploaded, _ ->
                if (uploaded.isNotEmpty()) {
                    galleryUrls = (galleryUrls + uploaded).distinct().take(10)
                }
                isUploading = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add New Perfume" else "Edit ${initial.name}") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Perfume Name*") }, singleLine = true)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                if (categories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories.filter { it.active }) { cat ->
                            FilterChip(selected = category == cat.name, onClick = { category = cat.name }, label = { Text(cat.name) })
                        }
                    }
                }
                OutlinedTextField(value = bottleSize, onValueChange = { bottleSize = it }, label = { Text("Primary Size (e.g. 50ml)") }, singleLine = true)
                OutlinedTextField(value = sizeOptionsText, onValueChange = { sizeOptionsText = it }, label = { Text("Sizes (e.g. 15ml, 30ml, 50ml, 100ml)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Price (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salePriceText,
                        onValueChange = { salePriceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Sale Price (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Stock Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(value = notesText, onValueChange = { notesText = it }, label = { Text("Fragrance Notes (comma separated)") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3)
                OutlinedTextField(value = offerTag, onValueChange = { offerTag = it }, label = { Text("Offer Tag (optional)") }, singleLine = true)

                Text("Bottle Visual Preset:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "attached_megamare",
                        "attached_aqua_de_noir",
                        "attached_aroma",
                        "attached_aroma_2",
                        "attached_whatsapp_20261212"
                    ).forEach { preset ->
                        FilterChip(
                            selected = imageKey == preset,
                            onClick = { imageKey = preset },
                            label = { Text(preset.removePrefix("attached_")) }
                        )
                    }
                }

                if (galleryUrls.isNotEmpty()) {
                    Text("Uploaded Photos (${galleryUrls.size} — tap photo to set cover):", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(galleryUrls, key = { it }) { url ->
                            val isCover = url == galleryUrls.first()
                            Box(modifier = Modifier.size(64.dp)) {
                                ProductVisual(
                                    imageKey = imageKey,
                                    imageUrl = url,
                                    contentDescription = "Photo",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (!isCover) {
                                                galleryUrls = listOf(url) + galleryUrls.filter { it != url }
                                            }
                                        }
                                )
                                if (isCover) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Cover photo",
                                        tint = LuxuryGold,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(3.dp)
                                            .size(16.dp)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = CrimsonError,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(20.dp)
                                        .clickable { galleryUrls = galleryUrls.filter { it != url } }
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove photo", tint = PureWhite, modifier = Modifier.padding(2.dp))
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !isUploading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Uploading to Firebase Storage...")
                    } else {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Multiple Photos (Storage)")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it }); Text("Feat")
                    Checkbox(checked = newArrival, onCheckedChange = { newArrival = it }); Text("New")
                    Checkbox(checked = bestSeller, onCheckedChange = { bestSeller = it }); Text("Best")
                    Checkbox(checked = archived, onCheckedChange = { archived = it }); Text("Hide")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name, subtitle, description, category, bottleSize,
                        sizeOptionsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        notesText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        priceText.toLongOrNull(), salePriceText.toLongOrNull(), stockText.toLongOrNull(),
                        imageKey, galleryUrls, featured, newArrival, bestSeller, archived,
                        offerTag.takeIf { it.isNotBlank() }
                    )
                },
                enabled = name.isNotBlank() && !isUploading,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            ) { Text("Save Perfume") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
