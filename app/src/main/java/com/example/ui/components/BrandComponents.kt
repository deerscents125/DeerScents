package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Foundation
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.ArcadeGameId
import com.example.data.model.Product
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GamingArenaBg
import com.example.ui.theme.GamingArenaCard
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.SoftBorder
import com.example.util.WhatsAppHelper
import com.example.util.formatNumber
import com.example.util.formatPkr

@Composable
fun DeerScentsLogoBadge(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.img_deer_scents_logo),
        contentDescription = "DEER SCENTS official logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, LuxuryGold, CircleShape)
    )
}

@Composable
fun DeerCoinIcon(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = "Deer Coin"
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF2B2), LuxuryGold, Color(0xFF9C721A))
                )
            )
            .border((size * 0.08f).coerceAtLeast(1.dp), Color(0xFFFFE082), CircleShape)
            .padding((size * 0.10f).coerceAtLeast(1.5.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_deer_scents_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
    }
}

@Composable
fun GameIconBadge(
    game: ArcadeGameId,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val (bgGradient, glyph, accent) = when (game) {
        ArcadeGameId.CAR_RACING -> Triple(
            listOf(RoyalBlueDeep, ElectricBlue),
            Icons.Filled.DirectionsCar,
            LuxuryGold
        )
        ArcadeGameId.BUBBLE_SHOOTER -> Triple(
            listOf(RoyalBlue, Color(0xFF0088CC)),
            Icons.Filled.BlurOn,
            ElectricCyan
        )
        ArcadeGameId.FRUIT_SLICE -> Triple(
            listOf(Color(0xFF0B2E5B), RoyalBlue),
            Icons.Filled.ContentCut,
            LuxuryGold
        )
        ArcadeGameId.ENDLESS_RUNNER -> Triple(
            listOf(GamingArenaBg, ElectricBlue),
            Icons.Filled.DirectionsRun,
            ElectricCyan
        )
        ArcadeGameId.DEER_LUDO -> Triple(
            listOf(RoyalBlueDeep, Color(0xFF193C8D)),
            Icons.Filled.Casino,
            LuxuryGold
        )
        ArcadeGameId.SHADOW_NINJA -> Triple(
            listOf(GamingArenaBg, GamingArenaCard),
            Icons.Filled.AutoAwesome,
            ElectricCyan
        )
        ArcadeGameId.ESSENCE_CATCH -> Triple(
            listOf(RoyalBlue, RoyalBlueDeep),
            Icons.Filled.WaterDrop,
            LuxuryGold
        )
        ArcadeGameId.SCENT_MATCH -> Triple(
            listOf(RoyalBlueDeep, ElectricBlue),
            Icons.Filled.GridView,
            LuxuryGold
        )
        ArcadeGameId.DEER_RUNNER -> Triple(
            listOf(GamingArenaCard, ElectricBlue),
            Icons.Filled.DirectionsRun,
            ElectricCyan
        )
        ArcadeGameId.ROYAL_BREAKER -> Triple(
            listOf(RoyalBlue, GamingArenaCard),
            Icons.Filled.SportsEsports,
            LuxuryGold
        )
        ArcadeGameId.DEER_SERPENT -> Triple(
            listOf(Color(0xFF0B2E1E), RoyalBlueDeep),
            Icons.Filled.AutoAwesome,
            LuxuryGold
        )
        ArcadeGameId.LAKE_BRIDGE_RUSH -> Triple(
            listOf(Color(0xFF093A5C), Color(0xFF1565C0)),
            Icons.Filled.Water,
            LuxuryGold
        )
        ArcadeGameId.ROYAL_VILLAGE -> Triple(
            listOf(Color(0xFF1B4D25), Color(0xFF2E7D32)),
            Icons.Filled.Foundation,
            LuxuryGold
        )
        ArcadeGameId.DEER_ARROWS -> Triple(
            listOf(Color(0xFF0A0F1E), Color(0xFF1A2A52)),
            Icons.Filled.NorthEast,
            LuxuryGold
        )
        ArcadeGameId.DEER_LAKE_DUO -> Triple(
            listOf(Color(0xFF062C43), Color(0xFF145DA0)),
            Icons.Filled.Groups,
            LuxuryGold
        )
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(bgGradient))
                .border(1.5.dp, LuxuryGold, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = glyph,
                contentDescription = "${game.title} DEER SCENTS game icon",
                tint = accent,
                modifier = Modifier.size(size * 0.56f)
            )
        }
        Image(
            painter = painterResource(id = R.drawable.img_deer_scents_logo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(size * 0.40f)
                .clip(CircleShape)
                .border(1.dp, LuxuryGold, CircleShape)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeerScentsTopAppBar(
    title: String,
    deerCoins: Long,
    cartCount: Int,
    onCartClick: () -> Unit,
    onCoinsClick: () -> Unit,
    showBack: Boolean = false,
    onBackClick: () -> Unit = {}
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = RoyalBlue,
            titleContentColor = PureWhite,
            actionIconContentColor = PureWhite,
            navigationIconContentColor = PureWhite
        ),
        navigationIcon = {
            if (showBack) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("top_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back"
                    )
                }
            } else {
                Box(modifier = Modifier.padding(start = 12.dp, end = 4.dp)) {
                    DeerScentsLogoBadge(size = 38.dp)
                }
            }
        },
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "DEER SCENTS • LUXURY PERFUMERY & GAMING",
                    style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        actions = {
            Surface(
                onClick = onCoinsClick,
                color = RoyalBlueDeep,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .testTag("topbar_coins_badge")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    DeerCoinIcon(size = 18.dp, contentDescription = "Deer Coins")
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = formatNumber(deerCoins),
                        style = MaterialTheme.typography.labelSmall.copy(color = PureWhite)
                    )
                }
            }

            IconButton(
                onClick = onCartClick,
                modifier = Modifier.testTag("topbar_cart_button")
            ) {
                BadgedBox(
                    badge = {
                        if (cartCount > 0) {
                            Badge(
                                containerColor = LuxuryGold,
                                contentColor = RoyalBlueDeep
                            ) {
                                Text(cartCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.ShoppingBag,
                        contentDescription = "Shopping cart",
                        tint = PureWhite
                    )
                }
            }
        }
    )
}

@Composable
fun ProductVisual(
    imageKey: String,
    imageUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val fallbackDrawable = when (imageKey.lowercase()) {
        "attached_whatsapp_20261212" -> R.drawable.img_perfume_att_whatsapp_2026_12_12
        "attached_megamare", "megamare" -> R.drawable.img_perfume_att_megamare
        "attached_aqua_de_noir", "aqua_de_noir" -> R.drawable.img_perfume_att_aqua_de_noir
        "attached_aroma", "aroma" -> R.drawable.img_perfume_att_aroma
        "attached_aroma_2", "aroma_2" -> R.drawable.img_perfume_att_aroma_2
        "royal", "royal_aroma" -> R.drawable.img_perfume_royal_aroma
        "megamare_noir" -> R.drawable.img_perfume_megamare_noir
        "aroma_front" -> R.drawable.img_deer_scents_aroma_front
        "campaign_aroma_sunset" -> R.drawable.img_campaign_aroma_sunset
        "campaign_most_wanted" -> R.drawable.img_campaign_most_wanted
        "campaign_megamare_duo" -> R.drawable.img_campaign_megamare_duo
        else -> R.drawable.img_perfume_att_megamare
    }
    val decodedBitmapState = androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = imageUrl
    ) {
        value = if (imageUrl != null && imageUrl.startsWith("data:image")) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                com.example.util.ImageCompressionHelper.decodeDataUriBitmap(imageUrl)?.asImageBitmap()
            }
        } else {
            null
        }
    }
    val decodedBitmap = decodedBitmapState.value
    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        !imageUrl.isNullOrBlank() && !imageUrl.startsWith("data:image") -> {
            val fallbackPainter = rememberAsyncImagePainter(model = fallbackDrawable)
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                modifier = modifier
            )
        }
        else -> {
            AsyncImage(
                model = fallbackDrawable,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
    }
}

@Composable
fun ShopOnWhatsAppButton(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    label: String = "SHOP ON WHATSAPP"
) {
    val context = LocalContext.current
    Button(
        onClick = {
            if (onClick != null) onClick() else WhatsAppHelper.openOfficialCatalog(context)
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldSuccess,
            contentColor = PureWhite
        ),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shop_on_whatsapp_button")
    ) {
        Icon(
            imageVector = Icons.Filled.Chat,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun LuxuryProductCard(
    product: Product,
    isWishlisted: Boolean,
    onProductClick: () -> Unit,
    onWishlistToggle: () -> Unit,
    onAddOrWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectivePrice = product.effectivePricePkr()
    val hasPrice = (effectivePrice ?: 0L) > 0L
    val isOnSale = product.isOnSale()
    val gallery = product.galleryUrls()
    val coverUrl = gallery.firstOrNull() ?: product.imageUrl
    val outOfStock = product.stockCount != null && product.stockCount <= 0L

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SoftBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clickable(onClick = onProductClick)
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .background(AlabasterSurface)
            ) {
                ProductVisual(
                    imageKey = product.imageKey,
                    imageUrl = coverUrl,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )

                // Top badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    val badgeLabel = when {
                        isOnSale -> "-${product.discountPercent()}% SALE"
                        !product.offerTag.isNullOrBlank() -> product.offerTag
                        product.bestSeller -> "BEST SELLER"
                        product.newArrival -> "NEW"
                        else -> product.bottleSize
                    }
                    Surface(
                        color = if (isOnSale) Color(0xFFC62828) else RoyalBlue,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isOnSale) PureWhite else LuxuryGold,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = onWishlistToggle,
                        modifier = Modifier.testTag("wishlist_toggle_${product.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PureWhite.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, SoftBorder)
                        ) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
                                tint = if (isWishlisted) Color(0xFFD32F2F) else RoyalBlue,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = RoyalBlueDeep.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "DEER SCENTS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (gallery.size > 1) {
                    Surface(
                        color = RoyalBlueDeep.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "${gallery.size} photos",
                            style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "DEER SCENTS • ${product.category.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricBlue),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${product.name} • ${product.bottleSize}",
                    style = MaterialTheme.typography.titleMedium.copy(color = InkPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (hasPrice) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatPkr(effectivePrice),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = if (isOnSale) Color(0xFFC62828) else RoyalBlue,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (isOnSale) {
                            Text(
                                text = formatPkr(product.pricePkr),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = InkSecondary,
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Price pending",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = InkSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                val stockLabel = when {
                    product.stockCount == null -> "Catalog Inquiry"
                    product.stockCount <= 0L -> "Out of Stock"
                    product.stockCount <= 5L -> "Only ${product.stockCount} left"
                    else -> "In Stock (${product.stockCount})"
                }
                Text(
                    text = stockLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (outOfStock) Color(0xFFC62828) else InkSecondary
                    ),
                    maxLines = 1
                )

                Button(
                    onClick = onAddOrWhatsAppClick,
                    enabled = !outOfStock,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasPrice) RoyalBlue else EmeraldSuccess,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (hasPrice) "Add to Cart" else "WhatsApp Price",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun DeerScentsFooter(
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        color = RoyalBlue,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DeerScentsLogoBadge(size = 44.dp)
                Column {
                    Text(
                        text = "DEER SCENTS",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Luxury Perfumery & Gaming • Pakistan (PKR)",
                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.85f))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { WhatsAppHelper.openOfficialCatalog(context) },
                    border = BorderStroke(1.dp, LuxuryGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("footer_whatsapp_contact_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = null,
                        tint = LuxuryGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onOpenSupport,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("footer_support_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Support", maxLines = 1)
                }
            }

            Text(
                text = "Official WhatsApp Catalog: wa.me/c/923153858444",
                style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.7f))
            )
        }
    }
}

@Composable
fun GoldAccentBanner(
    title: String,
    subtitle: String,
    badge: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LuxuryGoldContainer,
        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = badge.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(color = RoyalBlue)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(color = OnGoldContainer)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                )
            }
            DeerCoinIcon(size = 40.dp, contentDescription = null)
        }
    }
}

data class DeerScentsPerfumeShowcaseEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val drawableRes: Int,
    val productId: String?,
    val isCampaignPoster: Boolean = false
)

val DEER_SCENTS_ALL_PERFUME_SHOWCASE: List<DeerScentsPerfumeShowcaseEntry> = listOf(
    DeerScentsPerfumeShowcaseEntry(
        id = "megamare",
        title = "MEGAMARE",
        subtitle = "DEER SCENTS • Marine Reserve 50ml",
        drawableRes = R.drawable.img_perfume_att_megamare,
        productId = "megamare_50ml"
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "aroma",
        title = "AROMA",
        subtitle = "DEER SCENTS • Signature 50ml",
        drawableRes = R.drawable.img_perfume_att_aroma,
        productId = "aroma_50ml"
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "most_wanted",
        title = "MOST WANTED SCENT",
        subtitle = "DEER SCENTS • MEGAMARE Edition",
        drawableRes = R.drawable.img_campaign_most_wanted,
        productId = "megamare_50ml",
        isCampaignPoster = true
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "aqua_de_noir",
        title = "AQUA DE NOIR",
        subtitle = "DEER SCENTS • Noir Collection 50ml",
        drawableRes = R.drawable.img_perfume_att_aqua_de_noir,
        productId = "aqua_de_noir_50ml"
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "aroma_sunset",
        title = "AROMA SUNSET",
        subtitle = "DEER SCENTS • Extrait de Parfum",
        drawableRes = R.drawable.img_campaign_aroma_sunset,
        productId = "aroma_50ml",
        isCampaignPoster = true
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "megamare_duo",
        title = "MEGAMARE LUXURY DUO",
        subtitle = "DEER SCENTS • Sunset Boulevard",
        drawableRes = R.drawable.img_campaign_megamare_duo,
        productId = "megamare_50ml",
        isCampaignPoster = true
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "royal_aroma",
        title = "ROYAL AROMA",
        subtitle = "DEER SCENTS • Royal Reserve",
        drawableRes = R.drawable.img_perfume_royal_aroma,
        productId = "aroma_50ml"
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "megamare_noir",
        title = "MEGAMARE NOIR",
        subtitle = "DEER SCENTS • Deep Noir",
        drawableRes = R.drawable.img_perfume_megamare_noir,
        productId = "megamare_50ml"
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "aroma_2",
        title = "AROMA II",
        subtitle = "DEER SCENTS • Collector 50ml",
        drawableRes = R.drawable.img_perfume_att_aroma_2,
        productId = "aroma_2_50ml"
    ),
    DeerScentsPerfumeShowcaseEntry(
        id = "wanted_edition",
        title = "WANTED",
        subtitle = "DEER SCENTS • Limited 50ml",
        drawableRes = R.drawable.img_perfume_att_whatsapp_2026_12_12,
        productId = "whatsapp_image_2026_12_12_at_6_47_07_pm"
    )
)

@Composable
fun DeerScentsSideCornerPerfumeBadge(
    entry: DeerScentsPerfumeShowcaseEntry,
    size: Dp = 38.dp,
    showLabel: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val containerModifier = if (onClick != null) {
        modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(2.dp)
    } else {
        modifier
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = containerModifier
    ) {
        Surface(
            shape = CircleShape,
            color = RoyalBlueDeep,
            border = BorderStroke(1.5.dp, LuxuryGold),
            shadowElevation = 4.dp,
            modifier = Modifier.size(size)
        ) {
            val context = LocalContext.current
            val targetPx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(64) }
            val imageRequest = remember(context, entry.drawableRes, targetPx) {
                ImageRequest.Builder(context)
                    .data(entry.drawableRes)
                    .size(targetPx)
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = "DEER SCENTS ${entry.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
        if (showLabel) {
            Surface(
                color = RoyalBlueDeep.copy(alpha = 0.88f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.6.dp, LuxuryGold.copy(alpha = 0.7f)),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = LuxuryGold,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/**
 * Displays DEER SCENTS perfumes neatly along the 4 corners (top-left, top-right,
 * bottom-left, bottom-right) and optionally along left & right sides without
 * obstructing central content or interactive buttons.
 */
@Composable
fun DeerScentsCornerPerfumeFrame(
    modifier: Modifier = Modifier,
    showSideRails: Boolean = true,
    badgeSize: Dp = 36.dp,
    showLabels: Boolean = false,
    onPerfumeClick: ((String) -> Unit)? = null
) {
    val topLeft = DEER_SCENTS_ALL_PERFUME_SHOWCASE[0]
    val topRight = DEER_SCENTS_ALL_PERFUME_SHOWCASE[1]
    val bottomLeft = DEER_SCENTS_ALL_PERFUME_SHOWCASE[3]
    val bottomRight = DEER_SCENTS_ALL_PERFUME_SHOWCASE[2]
    val leftSide = listOf(
        DEER_SCENTS_ALL_PERFUME_SHOWCASE[4],
        DEER_SCENTS_ALL_PERFUME_SHOWCASE[6]
    )
    val rightSide = listOf(
        DEER_SCENTS_ALL_PERFUME_SHOWCASE[5],
        DEER_SCENTS_ALL_PERFUME_SHOWCASE[7]
    )

    Box(modifier = modifier.fillMaxSize()) {
        DeerScentsSideCornerPerfumeBadge(
            entry = topLeft,
            size = badgeSize,
            showLabel = showLabels,
            onClick = if (onPerfumeClick != null && topLeft.productId != null) {
                { onPerfumeClick(topLeft.productId) }
            } else null,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
        )
        DeerScentsSideCornerPerfumeBadge(
            entry = topRight,
            size = badgeSize,
            showLabel = showLabels,
            onClick = if (onPerfumeClick != null && topRight.productId != null) {
                { onPerfumeClick(topRight.productId) }
            } else null,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
        )
        DeerScentsSideCornerPerfumeBadge(
            entry = bottomLeft,
            size = badgeSize,
            showLabel = showLabels,
            onClick = if (onPerfumeClick != null && bottomLeft.productId != null) {
                { onPerfumeClick(bottomLeft.productId) }
            } else null,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
        )
        DeerScentsSideCornerPerfumeBadge(
            entry = bottomRight,
            size = badgeSize,
            showLabel = showLabels,
            onClick = if (onPerfumeClick != null && bottomRight.productId != null) {
                { onPerfumeClick(bottomRight.productId) }
            } else null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
        )

        if (showSideRails) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
            ) {
                leftSide.forEach { entry ->
                    DeerScentsSideCornerPerfumeBadge(
                        entry = entry,
                        size = badgeSize * 0.85f,
                        showLabel = false,
                        onClick = if (onPerfumeClick != null && entry.productId != null) {
                            { onPerfumeClick(entry.productId) }
                        } else null
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
            ) {
                rightSide.forEach { entry ->
                    DeerScentsSideCornerPerfumeBadge(
                        entry = entry,
                        size = badgeSize * 0.85f,
                        showLabel = false,
                        onClick = if (onPerfumeClick != null && entry.productId != null) {
                            { onPerfumeClick(entry.productId) }
                        } else null
                    )
                }
            }
        }
    }
}

/**
 * Full-width luxury DEER SCENTS campaign & side/corner perfume showcase strip displaying
 * all attached campaign artworks (AROMA Sunset, MOST WANTED SCENT, MEGAMARE Luxury Duo)
 * alongside every signature bottle in the collection.
 */
@Composable
fun DeerScentsAllPerfumesCornerRibbon(
    onSelectPerfume: (String) -> Unit,
    darkMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val containerColor = if (darkMode) Color(0xFF0E1630) else AlabasterSurface
    val titleColor = if (darkMode) LuxuryGold else RoyalBlue
    val subtitleColor = if (darkMode) PureWhite.copy(alpha = 0.82f) else InkSecondary
    val cardBg = if (darkMode) RoyalBlueDeep else PureWhite
    val cardTitleColor = if (darkMode) PureWhite else InkPrimary

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, LuxuryGold.copy(alpha = 0.72f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    DeerScentsLogoBadge(size = 30.dp)
                    Column {
                        Text(
                            text = "DEER SCENTS • ALL PERFUMES GALLERY",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = titleColor,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "MEGAMARE • AROMA • MOST WANTED • AQUA DE NOIR • ROYAL",
                            style = MaterialTheme.typography.labelSmall.copy(color = subtitleColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = RoyalBlue,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.8.dp, LuxuryGold)
                ) {
                    Text(
                        text = "${DEER_SCENTS_ALL_PERFUME_SHOWCASE.size} EDITIONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = DEER_SCENTS_ALL_PERFUME_SHOWCASE,
                    key = { "showcase_${it.id}" }
                ) { entry ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .width(if (entry.isCampaignPoster) 152.dp else 118.dp)
                            .clickable { entry.productId?.let(onSelectPerfume) }
                            .testTag("corner_showcase_${entry.id}")
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(106.dp)
                            ) {
                                AsyncImage(
                                    model = entry.drawableRes,
                                    contentDescription = "DEER SCENTS ${entry.title}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = RoyalBlueDeep.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "DEER SCENTS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = LuxuryGold,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = cardTitleColor,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.subtitle.removePrefix("DEER SCENTS • "),
                                    style = MaterialTheme.typography.labelSmall.copy(color = subtitleColor),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
fun DeerScentsLuxuryCampaignPostersCard(
    onOpenPerfume: (String) -> Unit,
    darkMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgColor = if (darkMode) Color(0xFF0A1128) else RoyalBlueDeep
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.4.dp, LuxuryGold.copy(alpha = 0.85f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    DeerScentsLogoBadge(size = 34.dp)
                    Column {
                        Text(
                            text = "DEER SCENTS • MOST WANTED CAMPAIGNS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = LuxuryGold,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "MEGAMARE • AROMA SUNSET • LUXURY DUO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PureWhite.copy(alpha = 0.82f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val posters = listOf(
                    Triple(R.drawable.img_campaign_most_wanted, "MOST WANTED\nMEGAMARE", "megamare_50ml"),
                    Triple(R.drawable.img_campaign_aroma_sunset, "AROMA\nSUNSET", "aroma_50ml"),
                    Triple(R.drawable.img_campaign_megamare_duo, "MEGAMARE\nLUXURY DUO", "megamare_50ml")
                )
                posters.forEachIndexed { idx, (resId, label, pid) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(142.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, LuxuryGold.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .clickable { onOpenPerfume(pid) }
                            .testTag("campaign_poster_$idx")
                    ) {
                        AsyncImage(
                            model = resId,
                            contentDescription = "DEER SCENTS $label",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            RoyalBlueDeep.copy(alpha = 0.15f),
                                            RoyalBlueDeep.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                                .padding(6.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = LuxuryGold,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}


