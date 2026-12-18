package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.CartItem
import com.example.data.model.UserProfile
import com.example.ui.components.DeerCoinIcon
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.components.ProductVisual
import com.example.ui.components.ShopOnWhatsAppButton
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder
import com.example.util.WhatsAppHelper
import com.example.util.formatNumber
import com.example.util.formatPkr

@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    profile: UserProfile?,
    appSettings: AppSettings = AppSettings(),
    onUpdateQuantity: (String, Long) -> Unit,
    onPlaceOrder: (name: String, phone: String, address: String, coinsToRedeem: Long) -> Unit,
    onNavigateShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var customerName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var customerPhone by remember(profile?.phone) { mutableStateOf(profile?.phone ?: "") }
    var shippingAddress by remember(profile?.shippingAddress) { mutableStateOf(profile?.shippingAddress ?: "") }
    var applyDeerCoins by remember { mutableStateOf(false) }

    val subtotal = cartItems.sumOf { it.pricePkr * it.quantity }
    val coinRate = appSettings.coinValuePkr.coerceIn(1L, 100L)
    val availableCoins = profile?.effectiveTotalCoins() ?: 0L
    val redemptionAllowed = appSettings.coinRedemptionEnabled &&
        profile?.walletFrozen != true &&
        profile?.accountRestricted != true
    val maxRedeemableCoins = if (redemptionAllowed) minOf(availableCoins, subtotal / coinRate, 50_000L) else 0L
    val coinsRedeemed = if (applyDeerCoins && redemptionAllowed) maxRedeemableCoins else 0L
    val discountPkr = coinsRedeemed * coinRate
    val totalPkr = (subtotal - discountPkr).coerceAtLeast(0L)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DeerScentsLogoBadge(size = 44.dp)
                Column {
                    Text(
                        text = "DEER SCENTS Shopping Bag",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${cartItems.sumOf { it.quantity }} bottles selected",
                        style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                    )
                }
            }
        }

        if (cartItems.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Your DEER SCENTS bag is empty",
                            style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue)
                        )
                        Text(
                            text = "Explore our luxury perfumes or play arcade games to earn Deer Coins discounts.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary)
                        )
                        Button(
                            onClick = onNavigateShop,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.testTag("empty_cart_browse_button")
                        ) {
                            Text("Browse Perfumes")
                        }
                        ShopOnWhatsAppButton()
                    }
                }
            }
        } else {
            items(cartItems, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProductVisual(
                            imageKey = item.imageKey,
                            imageUrl = item.imageUrl,
                            contentDescription = item.productName,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.productName,
                                style = MaterialTheme.typography.titleMedium.copy(color = InkPrimary)
                            )
                            Text(
                                text = "Bottle: ${item.bottleSize}",
                                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                            )
                            Text(
                                text = formatPkr(item.pricePkr * item.quantity),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateQuantity(item.id, item.quantity - 1L) },
                                modifier = Modifier.testTag("cart_dec_${item.id}")
                            ) {
                                Icon(
                                    imageVector = if (item.quantity <= 1L) Icons.Filled.DeleteOutline else Icons.Filled.Remove,
                                    contentDescription = "Decrease quantity",
                                    tint = if (item.quantity <= 1L) CrimsonError else RoyalBlue
                                )
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall
                            )
                            IconButton(
                                onClick = { onUpdateQuantity(item.id, item.quantity + 1L) },
                                modifier = Modifier.testTag("cart_inc_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Increase quantity",
                                    tint = RoyalBlue
                                )
                            }
                        }
                    }
                }
            }

            // Deer Coins Redemption Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer),
                    border = BorderStroke(1.dp, LuxuryGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            DeerCoinIcon(size = 28.dp, contentDescription = null)
                            Column {
                                Text(
                                    text = "Redeem Deer Coins (${formatNumber(availableCoins)} available)",
                                    style = MaterialTheme.typography.titleSmall.copy(color = OnGoldContainer)
                                )
                                Text(
                                    text = when {
                                        !redemptionAllowed -> "Coin redemption is currently disabled for your wallet"
                                        maxRedeemableCoins > 0L -> "Apply $maxRedeemableCoins coins for ${formatPkr(maxRedeemableCoins * coinRate)} off ($coinRate PKR/coin)"
                                        else -> "Earn or unlock Deer Coins in Wallet to redeem discounts"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                            }
                        }
                        Switch(
                            checked = applyDeerCoins,
                            onCheckedChange = { applyDeerCoins = it },
                            enabled = maxRedeemableCoins > 0L,
                            colors = SwitchDefaults.colors(checkedTrackColor = RoyalBlue)
                        )
                    }
                }
            }

            // Shipping & Order Summary
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "DEER SCENTS Delivery Details (Pakistan)",
                            style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue)
                        )
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input")
                        )
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("Phone / WhatsApp Number") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone_input")
                        )
                        OutlinedTextField(
                            value = shippingAddress,
                            onValueChange = { shippingAddress = it },
                            label = { Text("Complete Shipping Address & City") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_address_input")
                        )

                        HorizontalDivider(color = SoftBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
                            Text(formatPkr(subtotal), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (discountPkr > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Deer Coins Discount", style = MaterialTheme.typography.bodyMedium.copy(color = EmeraldSuccess))
                                Text("- ${formatPkr(discountPkr)}", style = MaterialTheme.typography.bodyMedium.copy(color = EmeraldSuccess))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total (PKR)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = formatPkr(totalPkr),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldSuccess.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalShipping,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "Payment: Cash on Delivery (COD)",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = "Pay ${formatPkr(totalPkr)} in cash when your perfume parcel arrives.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                    )
                                }
                            }
                        }

                        val canPlace = customerName.trim().length >= 2 &&
                            customerPhone.trim().length >= 6 &&
                            shippingAddress.trim().length >= 6

                        Button(
                            onClick = {
                                onPlaceOrder(customerName, customerPhone, shippingAddress, coinsRedeemed)
                            },
                            enabled = canPlace,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("place_order_button")
                        ) {
                            Text("Confirm COD Order (${formatPkr(totalPkr)})", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                WhatsAppHelper.openOrderAssistance(
                                    context = context,
                                    items = cartItems,
                                    totalPkr = totalPkr,
                                    customerName = customerName,
                                    shippingAddress = shippingAddress
                                )
                            },
                            border = BorderStroke(1.5.dp, EmeraldSuccess),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldSuccess),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("whatsapp_order_assistance_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("WhatsApp Order Assistance", fontWeight = FontWeight.Bold)
                        }

                        Text(
                            text = "Note: WhatsApp Order Assistance opens WhatsApp Business (+92 315 3858444) directly; WhatsApp chats are not automatically synchronized with in-app orders.",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                        )
                    }
                }
            }
        }
    }
}
