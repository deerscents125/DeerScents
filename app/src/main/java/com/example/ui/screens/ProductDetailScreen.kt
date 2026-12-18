package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.UserProfile
import com.example.ui.components.DeerScentsFooter
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.components.ProductVisual
import com.example.ui.components.ShopOnWhatsAppButton
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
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
import com.example.util.formatPkr
import com.example.util.formatTimestamp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    product: Product?,
    reviews: List<ProductReview>,
    profile: UserProfile?,
    onSelectProductForReviews: (String) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onAddToCart: (Product, String) -> Unit,
    onBuyNow: (Product, String) -> Unit,
    onSubmitReview: (String, Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (product == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(PureWhite),
            contentAlignment = Alignment.Center
        ) {
            Text("Perfume not found", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    LaunchedEffect(product.id) {
        onSelectProductForReviews(product.id)
    }

    val sizes = product.sizeOptions.ifEmpty { listOf(product.bottleSize) }
    var selectedSize by remember(product.id) { mutableStateOf(sizes.first()) }
    var reviewRating by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    val isWishlisted = product.id in (profile?.wishlistIds ?: emptyList())
    val effectivePrice = product.effectivePricePkr()
    val hasPrice = (effectivePrice ?: 0L) > 0L
    val isOnSale = product.isOnSale()
    val outOfStock = product.stockCount != null && product.stockCount <= 0L
    val gallery = product.galleryUrls()
    val pageCount = gallery.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()

    val avgRating = if (reviews.isNotEmpty()) {
        reviews.map { it.rating }.average()
    } else product.ratingAvg

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Product Multi-Image Gallery Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .background(AlabasterSurface)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val urlForPage = gallery.getOrNull(pageIndex)
                        ProductVisual(
                            imageKey = product.imageKey,
                            imageUrl = urlForPage,
                            contentDescription = "${product.name} photo ${pageIndex + 1}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeerScentsLogoBadge(size = 42.dp)
                            Surface(
                                color = RoyalBlueDeep.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, LuxuryGold)
                            ) {
                                Text(
                                    text = "DEER SCENTS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = LuxuryGold,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { onToggleWishlist(product.id) },
                            modifier = Modifier.testTag("detail_wishlist_button")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PureWhite,
                                border = BorderStroke(1.dp, SoftBorder)
                            ) {
                                Icon(
                                    imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Toggle wishlist",
                                    tint = if (isWishlisted) CrimsonError else RoyalBlue,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }

                    if (pageCount > 1) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(RoyalBlueDeep.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(pageCount) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(if (pagerState.currentPage == idx) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (pagerState.currentPage == idx) LuxuryGold else PureWhite.copy(alpha = 0.55f))
                                )
                            }
                        }
                    }
                }

                if (gallery.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(gallery) { index, url ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) RoyalBlue else SoftBorder,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(index) }
                                    }
                            ) {
                                ProductVisual(
                                    imageKey = product.imageKey,
                                    imageUrl = url,
                                    contentDescription = "Thumbnail ${index + 1}",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Core Product Details
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = RoyalBlue,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = product.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (!product.offerTag.isNullOrBlank()) {
                        Surface(
                            color = LuxuryGoldContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = product.offerTag,
                                style = MaterialTheme.typography.labelSmall.copy(color = OnGoldContainer),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )

                if (product.subtitle.isNotBlank()) {
                    Text(
                        text = product.subtitle,
                        style = MaterialTheme.typography.bodyLarge.copy(color = InkSecondary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        if (hasPrice) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = formatPkr(effectivePrice),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = if (isOnSale) CrimsonError else RoyalBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                if (isOnSale) {
                                    Text(
                                        text = formatPkr(product.pricePkr),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = InkSecondary,
                                            textDecoration = TextDecoration.LineThrough
                                        )
                                    )
                                    Surface(
                                        color = CrimsonError,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "-${product.discountPercent()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = PureWhite,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Price pending Admin update",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = InkSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        val stockText = when {
                            product.stockCount == null -> "Stock pending Admin update • Ask on WhatsApp"
                            product.stockCount <= 0L -> "Currently Out of Stock"
                            else -> "In Stock: ${product.stockCount} bottles available"
                        }
                        Text(
                            text = stockText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (outOfStock) CrimsonError else EmeraldSuccess
                            )
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = LuxuryGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (reviews.isEmpty()) "No reviews" else String.format("%.1f (%d)", avgRating, reviews.size),
                            style = MaterialTheme.typography.labelMedium.copy(color = InkPrimary)
                        )
                    }
                }

                // Bottle Size Selector
                Text(
                    text = "Bottle Size",
                    style = MaterialTheme.typography.titleSmall.copy(color = InkPrimary)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sizes.forEach { size ->
                        val active = size == selectedSize
                        FilterChip(
                            selected = active,
                            onClick = { selectedSize = size },
                            label = { Text(size) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                // Fragrance Notes
                Text(
                    text = "DEER SCENTS Fragrance Notes",
                    style = MaterialTheme.typography.titleSmall.copy(color = InkPrimary)
                )
                if (product.fragranceNotes.isEmpty()) {
                    Surface(
                        color = AlabasterSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SoftBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Fragrance notes will appear once updated by Deer Scents Administration.",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        product.fragranceNotes.forEach { note ->
                            Surface(
                                color = LuxuryGoldContainer,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.labelMedium.copy(color = OnGoldContainer),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Description
                Text(
                    text = "DEER SCENTS Atelier Description",
                    style = MaterialTheme.typography.titleSmall.copy(color = InkPrimary)
                )
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary)
                )

                // Primary Actions: Add to Cart, Buy Now, Shop on WhatsApp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAddToCart(product, selectedSize) },
                        enabled = hasPrice && !outOfStock,
                        border = BorderStroke(1.5.dp, RoyalBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_add_to_cart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Cart")
                    }

                    Button(
                        onClick = { onBuyNow(product, selectedSize) },
                        enabled = hasPrice && !outOfStock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalBlue,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_buy_now_button")
                    ) {
                        Text("Buy Now", fontWeight = FontWeight.Bold)
                    }
                }

                ShopOnWhatsAppButton(
                    label = "SHOP ON WHATSAPP (${product.name})",
                    onClick = {
                        WhatsAppHelper.openProductInquiry(
                            context = context,
                            productName = product.name,
                            bottleSize = selectedSize,
                            pricePkr = effectivePrice
                        )
                    }
                )
            }
        }

        // Customer Reviews Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "DEER SCENTS Customer Reviews (${reviews.size})",
                    style = MaterialTheme.typography.titleLarge.copy(color = InkPrimary)
                )

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AlabasterSurface),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Write a Review", style = MaterialTheme.typography.titleSmall)
                        Row {
                            (1..5).forEach { star ->
                                IconButton(
                                    onClick = { reviewRating = star },
                                    modifier = Modifier.testTag("review_star_$star")
                                ) {
                                    Icon(
                                        imageVector = if (star <= reviewRating) Icons.Filled.Star else Icons.Filled.StarOutline,
                                        contentDescription = "Rate $star stars",
                                        tint = LuxuryGold
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = reviewComment,
                            onValueChange = { reviewComment = it },
                            label = { Text("Share your impression of ${product.name}") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("review_comment_input")
                        )
                        Button(
                            onClick = {
                                if (reviewComment.isNotBlank()) {
                                    onSubmitReview(product.id, reviewRating, reviewComment)
                                    reviewComment = ""
                                }
                            },
                            enabled = reviewComment.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.testTag("submit_review_button")
                        ) {
                            Text("Post Review")
                        }
                    }
                }
            }
        }

        if (reviews.isEmpty()) {
            item {
                Text(
                    text = "Be the first to review ${product.name}.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary),
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        } else {
            items(reviews, key = { it.id }) { review ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = review.userName,
                                style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue)
                            )
                            Text(
                                text = formatTimestamp(review.createdAt),
                                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                            )
                        }
                        Row {
                            repeat(review.rating.toInt().coerceIn(1, 5)) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = LuxuryGold,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = review.comment,
                            style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary)
                        )
                    }
                }
            }
        }

        item {
            DeerScentsFooter(onOpenSupport = { WhatsAppHelper.openSupport(context) })
        }
    }
}
