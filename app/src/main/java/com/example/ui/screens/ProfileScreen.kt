package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.ui.components.DEER_SCENTS_ALL_PERFUME_SHOWCASE
import com.example.ui.components.DeerCoinIcon
import com.example.ui.components.DeerScentsFooter
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.components.DeerScentsSideCornerPerfumeBadge
import com.example.ui.components.ProductVisual
import com.example.ui.components.ShopOnWhatsAppButton
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarmAmber
import com.example.util.WhatsAppHelper
import com.example.util.formatNumber
import com.example.util.formatPkr
import com.example.util.formatTimestamp

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    products: List<Product>,
    orders: List<Order>,
    isAdmin: Boolean,
    canClaimInitialSuperAdmin: Boolean = false,
    onSaveProfile: (name: String, phone: String, address: String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onCancelOrder: (String) -> Unit,
    onOpenHiddenAdminPinGate: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var phoneInput by remember(profile?.phone) { mutableStateOf(profile?.phone ?: "") }
    var addressInput by remember(profile?.shippingAddress) { mutableStateOf(profile?.shippingAddress ?: "") }

    // Hidden owner-only gesture: tap the official DEER SCENTS logo exactly 5 times within 5 seconds.
    // No visible Admin button or hint is ever shown to customers.
    val logoTapTimestamps = remember { mutableStateListOf<Long>() }
    val silentLogoInteraction = remember { MutableInteractionSource() }

    val wishlistIds = profile?.wishlistIds ?: emptyList()
    val wishlistProducts = remember(products, wishlistIds) {
        products.filter { !it.archived && it.id in wishlistIds }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(RoyalBlue, RoyalBlueDeep)))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    DeerScentsLogoBadge(
                        size = 64.dp,
                        modifier = Modifier
                            .clickable(
                                interactionSource = silentLogoInteraction,
                                indication = null
                            ) {
                                val now = System.currentTimeMillis()
                                logoTapTimestamps.removeAll { now - it > 5_000L }
                                logoTapTimestamps.add(now)
                                if (logoTapTimestamps.size >= 5) {
                                    logoTapTimestamps.clear()
                                    if (isAdmin || canClaimInitialSuperAdmin) {
                                        onOpenHiddenAdminPinGate()
                                    }
                                }
                            }
                            .testTag("profile_brand_logo")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: "DEER SCENTS Member",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (!profile?.email.isNullOrBlank()) {
                            Text(
                                text = profile?.email ?: "",
                                style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGold)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DeerCoinIcon(size = 16.dp, contentDescription = null)
                            Text(
                                text = "${formatNumber(profile?.deerCoins ?: 0L)} DEER SCENTS Coins • ${orders.size} Orders",
                                style = MaterialTheme.typography.labelMedium.copy(color = PureWhite.copy(alpha = 0.85f))
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DEER_SCENTS_ALL_PERFUME_SHOWCASE.take(2).forEach { entry ->
                            DeerScentsSideCornerPerfumeBadge(
                                entry = entry,
                                size = 32.dp,
                                showLabel = false,
                                onClick = { entry.productId?.let(onOpenProduct) }
                            )
                        }
                    }
                }
            }
        }

        // WhatsApp Support & Catalog
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShopOnWhatsAppButton()
                OutlinedButton(
                    onClick = { WhatsAppHelper.openSupport(context) },
                    border = BorderStroke(1.5.dp, RoyalBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_whatsapp_support_button")
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, tint = EmeraldSuccess)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("WhatsApp Customer Support (+92 315 3858444)", color = RoyalBlue)
                }
            }
        }

        // Wishlist Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(20.dp))
                    Text(
                        text = "DEER SCENTS Wishlist (${wishlistProducts.size})",
                        style = MaterialTheme.typography.titleLarge.copy(color = InkPrimary)
                    )
                }

                if (wishlistProducts.isEmpty()) {
                    Text(
                        text = "Tap the heart icon on any perfume to save it here.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(wishlistProducts, key = { it.id }) { p ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                                border = BorderStroke(1.dp, SoftBorder),
                                modifier = Modifier
                                    .width(150.dp)
                                    .clickable { onOpenProduct(p.id) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    ProductVisual(
                                        imageKey = p.imageKey,
                                        imageUrl = p.galleryUrls().firstOrNull() ?: p.imageUrl,
                                        contentDescription = p.name,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(formatPkr(p.effectivePricePkr()), style = MaterialTheme.typography.labelSmall.copy(color = RoyalBlue))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Customer Delivery Details
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                border = BorderStroke(1.dp, SoftBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "DEER SCENTS Account & Delivery",
                        style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue)
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        label = { Text("Shipping Address") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveProfile(nameInput, phoneInput, addressInput) },
                        enabled = nameInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_save_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Profile")
                    }
                }
            }
        }

        // Order History
        item {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                Text(
                    text = "My DEER SCENTS Orders (${orders.size})",
                    style = MaterialTheme.typography.titleLarge.copy(color = InkPrimary)
                )
            }
        }

        if (orders.isEmpty()) {
            item {
                Text(
                    text = "No in-app orders placed yet.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
                val statusColor = when (order.status) {
                    "delivered" -> EmeraldSuccess
                    "confirmed", "processing", "shipped", "dispatched" -> ElectricBlue
                    "cancelled" -> CrimsonError
                    else -> WarmAmber
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Order #${order.id.takeLast(6).uppercase()}",
                                style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue)
                            )
                            Surface(
                                color = statusColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = order.status.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(color = statusColor),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${formatPkr(order.totalPkr)} • ${order.paymentStatus} • ${formatTimestamp(order.createdAt)}",
                            style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                        )
                        OrderStatusTimeline(status = order.status)
                        if (order.status == "pending") {
                            OutlinedButton(
                                onClick = { onCancelOrder(order.id) },
                                border = BorderStroke(1.dp, CrimsonError),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError)
                            ) {
                                Text("Cancel Order")
                            }
                        }
                    }
                }
            }
        }

        // Sign Out Button
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonError),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
        }

        item {
            DeerScentsFooter(onOpenSupport = { WhatsAppHelper.openSupport(context) })
        }
    }
}

@Composable
private fun OrderStatusTimeline(status: String) {
    if (status == "cancelled") {
        Surface(
            color = CrimsonError.copy(alpha = 0.1f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Order Cancelled",
                style = MaterialTheme.typography.labelSmall.copy(color = CrimsonError, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        return
    }
    val stepIndex = when (status.lowercase()) {
        "confirmed", "processing" -> 1
        "shipped", "dispatched" -> 2
        "delivered" -> 3
        else -> 0
    }
    val steps = listOf("Pending", "Confirmed", "Shipped", "Delivered")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, label ->
            val reached = idx <= stepIndex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (reached) EmeraldSuccess else SoftBorder)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (reached) EmeraldSuccess else InkSecondary,
                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal
                    )
                )
            }
        }
    }
}
