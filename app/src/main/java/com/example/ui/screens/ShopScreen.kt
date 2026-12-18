package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.UserProfile
import com.example.ui.components.DeerScentsAllPerfumesCornerRibbon
import com.example.ui.components.DeerScentsFooter
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.components.DeerScentsLuxuryCampaignPostersCard
import com.example.ui.components.LuxuryProductCard
import com.example.ui.components.ShopOnWhatsAppButton
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder
import com.example.util.WhatsAppHelper

private enum class ProductSortOption(val label: String) {
    FEATURED("Featured"),
    NAME_ASC("Name A–Z"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low")
}

@Composable
fun ShopScreen(
    products: List<Product>,
    liveCategories: List<ProductCategory>,
    profile: UserProfile?,
    onOpenProduct: (String) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onQuickAddToCart: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var sortOption by remember { mutableStateOf(ProductSortOption.FEATURED) }
    var showSortMenu by remember { mutableStateOf(false) }

    val activeProducts = remember(products) { products.filter { !it.archived } }
    val wishlist = profile?.wishlistIds ?: emptyList()
    val categories = remember(activeProducts, liveCategories) {
        val adminCatNames = liveCategories.filter { it.active }.sortedBy { it.sortOrder }.map { it.name }
        val productCatNames = activeProducts.map { it.category }.filter { it.isNotBlank() }
        listOf("All") + (adminCatNames + productCatNames).distinct()
    }

    val filteredProducts = remember(activeProducts, searchQuery, selectedCategory, sortOption) {
        activeProducts
            .filter { product ->
                val matchesCategory = selectedCategory == "All" || product.category == selectedCategory
                val q = searchQuery.trim().lowercase()
                val matchesSearch = q.isEmpty() ||
                    product.name.lowercase().contains(q) ||
                    product.category.lowercase().contains(q) ||
                    product.fragranceNotes.any { it.lowercase().contains(q) } ||
                    product.bottleSize.lowercase().contains(q)
                matchesCategory && matchesSearch
            }
            .let { list ->
                when (sortOption) {
                    ProductSortOption.FEATURED -> list.sortedByDescending { it.featured }
                    ProductSortOption.NAME_ASC -> list.sortedBy { it.name }
                    ProductSortOption.PRICE_LOW -> list.sortedBy { it.effectivePricePkr() ?: Long.MAX_VALUE }
                    ProductSortOption.PRICE_HIGH -> list.sortedByDescending { it.effectivePricePkr() ?: -1L }
                }
            }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Shop Banner + Search + Filters
            item(span = { GridItemSpan(columns) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DeerScentsLogoBadge(size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DEER SCENTS Atelier",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "${filteredProducts.size} DEER SCENTS fragrances • Prices in PKR",
                                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                            )
                        }

                        Box {
                            OutlinedButton(
                                onClick = { showSortMenu = true },
                                border = BorderStroke(1.dp, SoftBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("shop_sort_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sort,
                                    contentDescription = "Sort perfumes",
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(sortOption.label, style = MaterialTheme.typography.labelMedium)
                            }

                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                ProductSortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            sortOption = option
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search perfume, note, or bottle size...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = RoyalBlue
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = SoftBorder,
                            focusedContainerColor = AlabasterSurface,
                            unfocusedContainerColor = AlabasterSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { category ->
                            val selected = category == selectedCategory
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategory = category },
                                label = { Text(category) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalBlue,
                                    selectedLabelColor = PureWhite,
                                    containerColor = AlabasterSurface,
                                    labelColor = InkPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = SoftBorder
                                )
                            )
                        }
                    }

                    ShopOnWhatsAppButton()

                    DeerScentsLuxuryCampaignPostersCard(onOpenPerfume = onOpenProduct)

                    DeerScentsAllPerfumesCornerRibbon(onSelectPerfume = onOpenProduct)
                }
            }

            if (filteredProducts.isEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AlabasterSurface,
                        border = BorderStroke(1.dp, SoftBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DeerScentsLogoBadge(size = 56.dp)
                            Text(
                                text = if (activeProducts.isEmpty()) "Perfume Catalog Syncing" else "No Matching Perfumes",
                                style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue)
                            )
                            Text(
                                text = "Our signature 50ml collection (MEGAMARE, AQUA DE NOIR, AROMA, WANTED, ROYAL) is also available directly on our official WhatsApp Catalog.",
                                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                            )
                        }
                    }
                }
            } else {
                items(filteredProducts, key = { it.id }) { product ->
                    val index = filteredProducts.indexOf(product)
                    val leftPad = if (index % columns == 0) 16.dp else 0.dp
                    val rightPad = if (index % columns == columns - 1) 16.dp else 0.dp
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
                        modifier = Modifier.padding(start = leftPad, end = rightPad)
                    )
                }
            }

            item(span = { GridItemSpan(columns) }) {
                Spacer(modifier = Modifier.height(8.dp))
                DeerScentsFooter(onOpenSupport = { WhatsAppHelper.openSupport(context) })
            }
        }
    }
}
