package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.GameStat
import com.example.data.model.Product
import com.example.data.model.SpecialOffer
import com.example.data.model.UserProfile
import com.example.ui.components.DeerCoinIcon
import com.example.ui.components.DeerScentsAllPerfumesCornerRibbon
import com.example.ui.components.DeerScentsCornerPerfumeFrame
import com.example.ui.components.DeerScentsFooter
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.components.DeerScentsLuxuryCampaignPostersCard
import com.example.ui.components.GameIconBadge
import com.example.ui.components.LuxuryProductCard
import com.example.ui.components.ShopOnWhatsAppButton
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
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
import com.example.util.todayDateKey

@Composable
fun HomeScreen(
    profile: UserProfile?,
    products: List<Product>,
    offers: List<SpecialOffer>,
    gameStats: List<GameStat>,
    appSettings: AppSettings,
    cartCount: Int,
    onNavigateShop: () -> Unit,
    onNavigateGames: () -> Unit,
    onNavigateCoins: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onLaunchGame: (ArcadeGameId) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onQuickAddToCart: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = todayDateKey()
    val wishlist = profile?.wishlistIds ?: emptyList()

    val visibleProducts = products.filter { !it.archived }
    val featured = visibleProducts.filter { it.featured }.ifEmpty { visibleProducts.take(4) }
    val newArrivals = visibleProducts.filter { it.newArrival }.ifEmpty { visibleProducts.take(4) }
    val bestSellers = visibleProducts.filter { it.bestSeller }.ifEmpty { visibleProducts.take(4) }
    val activeOffers = offers.filter { it.active }
    val featuredGames = ArcadeGameId.entries.filter { it.isFeaturedInArcade }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Royal Luxury Hero Banner with Logo & Welcome Message
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(RoyalBlue, RoyalBlueDeep))
                    )
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DeerScentsLogoBadge(size = 56.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Assalam-o-Alaikum, ${profile?.displayName?.split(" ")?.firstOrNull() ?: "Guest"}",
                                style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "DEER SCENTS ATELIER",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(276.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_deer_scents_aroma_front,
                            contentDescription = "DEER SCENTS AROMA official front showcase",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        DeerScentsCornerPerfumeFrame(
                            showSideRails = true,
                            badgeSize = 36.dp,
                            showLabels = false,
                            onPerfumeClick = onOpenProduct,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 78.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            RoyalBlueDeep.copy(alpha = 0.0f),
                                            RoyalBlueDeep.copy(alpha = 0.15f),
                                            RoyalBlueDeep.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                                .padding(16.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "DEER SCENTS Signature Perfumes & Arcade Rewards",
                                    style = MaterialTheme.typography.titleLarge.copy(color = PureWhite)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onNavigateShop,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = LuxuryGold,
                                            contentColor = RoyalBlueDeep
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("home_explore_shop_button")
                                    ) {
                                        Text("Explore Shop", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = onNavigateGames,
                                        border = BorderStroke(1.dp, ElectricCyan),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("home_play_zone_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SportsEsports,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Gaming Zone")
                                    }
                                }
                            }
                        }
                    }

                    // Official Prominent SHOP ON WHATSAPP button
                    ShopOnWhatsAppButton()
                }
            }
        }

        // 2. Deer Coins Wallet Preview + Cart + Support Quick Actions
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer),
                    border = BorderStroke(1.dp, LuxuryGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateCoins)
                        .testTag("home_wallet_preview_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            DeerCoinIcon(size = 46.dp, contentDescription = "DEER SCENTS Coins wallet")
                            Column {
                                Text(
                                    text = "DEER SCENTS COINS WALLET",
                                    style = MaterialTheme.typography.labelSmall.copy(color = RoyalBlue)
                                )
                                Text(
                                    text = "${formatNumber(profile?.deerCoins ?: 0L)} Coins",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = OnGoldContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "+1 Coin per unique stage • 5,000 = Perfume Gift",
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                            }
                        }

                        Button(
                            onClick = onNavigateGames,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalBlue,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("home_earn_coins_play_button")
                        ) {
                            Text("Play & Earn")
                        }
                    }
                }

                if (appSettings.shopAnnouncement.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RoyalBlueDeep,
                        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = appSettings.shopAnnouncement,
                            style = MaterialTheme.typography.bodyMedium.copy(color = LuxuryGold),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Cart & Customer Support quick row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenCart,
                        shape = RoundedCornerShape(14.dp),
                        color = AlabasterSurface,
                        border = BorderStroke(1.dp, SoftBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_cart_quick_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                tint = RoyalBlue
                            )
                            Column {
                                Text("Shopping Cart", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (cartCount == 0) "Empty bag" else "$cartCount items ready",
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { WhatsAppHelper.openSupport(context) },
                        shape = RoundedCornerShape(14.dp),
                        color = AlabasterSurface,
                        border = BorderStroke(1.dp, SoftBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_support_quick_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SupportAgent,
                                contentDescription = null,
                                tint = RoyalBlue
                            )
                            Column {
                                Text("Customer Support", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "WhatsApp Desk",
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                            }
                        }
                    }
                }

                DeerScentsLuxuryCampaignPostersCard(onOpenPerfume = onOpenProduct)

                DeerScentsAllPerfumesCornerRibbon(onSelectPerfume = onOpenProduct)
            }
        }

        // 3. Special Perfume Offers
        if (activeOffers.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "DEER SCENTS Special Offers",
                        actionText = "Shop All",
                        onAction = onNavigateShop
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeOffers, key = { it.id }) { offer ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = RoyalBlue),
                                modifier = Modifier.width(270.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalOffer,
                                            contentDescription = null,
                                            tint = LuxuryGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = offer.badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold)
                                        )
                                    }
                                    Text(
                                        text = offer.title,
                                        style = MaterialTheme.typography.titleMedium.copy(color = PureWhite)
                                    )
                                    Text(
                                        text = offer.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.8f)),
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Featured Perfume Collection (or Admin initialize prompt if empty)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeaderRow(
                    title = "DEER SCENTS Perfumes",
                    actionText = "View All",
                    onAction = onNavigateShop
                )
                if (visibleProducts.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                        border = BorderStroke(1.dp, SoftBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Official Signature Collection",
                                style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue)
                            )
                            Text(
                                text = "MEGAMARE • AQUA DE NOIR • AROMA • WANTED • ROYAL (50ml). Explore our official WhatsApp Catalog while storefront inventory updates.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary)
                            )
                            ShopOnWhatsAppButton(label = "BROWSE ON WHATSAPP")
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(featured, key = { "feat_${it.id}" }) { product ->
                            LuxuryProductCard(
                                product = product,
                                isWishlisted = product.id in wishlist,
                                onProductClick = { onOpenProduct(product.id) },
                                onWishlistToggle = { onToggleWishlist(product.id) },
                                onAddOrWhatsAppClick = {
                                    val effective = product.effectivePricePkr()
                                    if ((effective ?: 0L) > 0L) {
                                        onQuickAddToCart(product)
                                    } else {
                                        WhatsAppHelper.openProductInquiry(
                                            context, product.name, product.bottleSize, effective
                                        )
                                    }
                                },
                                modifier = Modifier.width(195.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. Electric Blue Gaming Zone Spotlight + Daily Challenges
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = GamingArenaBg),
                border = BorderStroke(1.5.dp, ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DeerScentsLogoBadge(size = 42.dp)
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "DEER SCENTS ELECTRIC GAMING",
                                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                                    )
                                }
                                Text(
                                    text = "${featuredGames.size} DEER SCENTS Games",
                                    style = MaterialTheme.typography.titleLarge.copy(color = PureWhite)
                                )
                            }
                        }

                        Surface(
                            color = ElectricBlue,
                            shape = RoundedCornerShape(50),
                            onClick = onNavigateGames
                        ) {
                            Text(
                                text = "All ${featuredGames.size} Games",
                                style = MaterialTheme.typography.labelMedium.copy(color = PureWhite),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Daily Challenge Card
                    val completedToday = featuredGames.count { g -> gameStats.any { it.gameId == g.id && it.dailyMissionCompletedDate == today } }
                    Surface(
                        color = GamingArenaCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = LuxuryGold
                                )
                                Column {
                                    Text(
                                        text = "DEER SCENTS Daily Challenges ($completedToday/${featuredGames.size} Done)",
                                        style = MaterialTheme.typography.titleSmall.copy(color = PureWhite)
                                    )
                                    Text(
                                        text = "12,000+ progressive DEER SCENTS stages • Racing, Ludo, Village, Lake Bridge & Serpent",
                                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.75f))
                                    )
                                }
                            }
                        }
                    }

                    // Quick Launch Row
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(featuredGames) { game ->
                            Surface(
                                onClick = { onLaunchGame(game) },
                                color = GamingArenaCard,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .width(172.dp)
                                    .testTag("home_game_card_${game.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GameIconBadge(game = game, size = 30.dp)
                                        Text(
                                            text = game.genre,
                                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = game.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = game.coinRewardLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. New Arrivals
        if (newArrivals.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeaderRow(
                        title = "DEER SCENTS New Arrivals",
                        actionText = "Shop",
                        onAction = onNavigateShop
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(newArrivals, key = { "new_${it.id}" }) { product ->
                            LuxuryProductCard(
                                product = product,
                                isWishlisted = product.id in wishlist,
                                onProductClick = { onOpenProduct(product.id) },
                                onWishlistToggle = { onToggleWishlist(product.id) },
                                onAddOrWhatsAppClick = {
                                    val effective = product.effectivePricePkr()
                                    if ((effective ?: 0L) > 0L) {
                                        onQuickAddToCart(product)
                                    } else {
                                        WhatsAppHelper.openProductInquiry(
                                            context, product.name, product.bottleSize, effective
                                        )
                                    }
                                },
                                modifier = Modifier.width(195.dp)
                            )
                        }
                    }
                }
            }
        }

        // 7. Best-Selling Perfumes
        if (bestSellers.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeaderRow(
                        title = "DEER SCENTS Best Sellers",
                        actionText = "Shop",
                        onAction = onNavigateShop
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bestSellers, key = { "best_${it.id}" }) { product ->
                            LuxuryProductCard(
                                product = product,
                                isWishlisted = product.id in wishlist,
                                onProductClick = { onOpenProduct(product.id) },
                                onWishlistToggle = { onToggleWishlist(product.id) },
                                onAddOrWhatsAppClick = {
                                    val effective = product.effectivePricePkr()
                                    if ((effective ?: 0L) > 0L) {
                                        onQuickAddToCart(product)
                                    } else {
                                        WhatsAppHelper.openProductInquiry(
                                            context, product.name, product.bottleSize, effective
                                        )
                                    }
                                },
                                modifier = Modifier.width(195.dp)
                            )
                        }
                    }
                }
            }
        }

        // 8. Brand Footer with Deer Scents Logo & WhatsApp Contact
        item {
            DeerScentsFooter(
                onOpenSupport = { WhatsAppHelper.openSupport(context) }
            )
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )
        )
        Surface(
            onClick = onAction,
            color = AlabasterSurface,
            shape = RoundedCornerShape(50)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium.copy(color = RoyalBlue)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
