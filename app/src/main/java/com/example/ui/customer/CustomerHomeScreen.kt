package com.example.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.data.StoreRepository
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.CartItem
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.ui.components.ProductCard
import com.example.ui.theme.*

@Composable
fun CustomerHomeScreen(
    products: List<Product>,
    categories: List<ProductCategory>,
    cart: Map<String, CartItem>,
    isBengali: Boolean,
    hasAdminAccess: Boolean = false,
    onOpenAdminPanel: () -> Unit = {},
    onAddToCart: (Product) -> Unit,
    onRemoveFromCart: (Product) -> Unit,
    onViewCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedProductForDetails by remember { mutableStateOf<Product?>(null) }

    val filteredProducts = remember(products, searchQuery, selectedCategoryId) {
        products.filter { product ->
            val matchesCategory = selectedCategoryId == null || product.categoryId == selectedCategoryId
            val matchesSearch = searchQuery.isBlank() ||
                    product.nameEn.contains(searchQuery, ignoreCase = true) ||
                    product.nameBn.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    val cartTotalCount = remember(cart) { cart.values.sumOf { it.quantity } }
    val cartTotalPrice = remember(cart) { cart.values.sumOf { it.totalCost } }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("search_grocery_input"),
                placeholder = {
                    Text(
                        if (isBengali) "পণ্য খুঁজুন (যেমন: চাল, তেল, ডাল...)" else "Search groceries (Rice, Oil, Dal...)",
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = StoreGreenPrimary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StoreGreenPrimary,
                    unfocusedBorderColor = StoreOutline,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                singleLine = true
            )

            // Owner Admin Panel Card (Only visible to verified store owner)
            if (hasAdminAccess) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("owner_admin_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFBF8EE)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, StoreGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(StoreGold),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = "Admin",
                                        tint = StoreGreenDark,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (isBengali) "স্টোর ওনার মোড" else "Store Owner Mode",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = StoreGreenDark
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = StoreGreenPrimary
                                        ) {
                                            Text(
                                                text = if (isBengali) "অনুমোদিত" else "AUTHORIZED",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = StoreRepository.OWNER_EMAIL,
                                        fontSize = 12.sp,
                                        color = StoreTextSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (isBengali)
                                "আপনি ডিসকাউন্ট স্টোরের একমাত্র অনুমোদিত মালিক হিসেবে লগইন করেছেন। আপনার সেলার ড্যাশবোর্ড থেকে পণ্য, স্টক, সরবরাহকারী, গ্রাহকদের অর্ডার এবং বিক্রয় প্রতিবেদন পরিচালনা করুন।"
                            else
                                "You are logged in as the authorized store owner. Access the seller dashboard to manage products, stock inventory, suppliers, orders, expenses, and sales reports.",
                            fontSize = 12.sp,
                            color = StoreGreenDark.copy(alpha = 0.85f),
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onOpenAdminPanel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_screen_open_admin_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StoreGreenPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dashboard,
                                contentDescription = null,
                                tint = StoreGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBengali) "অ্যাডমিন / সেলার প্যানেলে প্রবেশ করুন" else "Enter Admin / Seller Panel",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = StoreGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Promo Hero Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(StoreGreenDark, StoreGreenPrimary, Color(0xFF1B6E3E))
                            )
                        )
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocalOffer,
                                contentDescription = "Offer",
                                tint = StoreGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBengali) "নিত্যপ্রয়োজনীয় বাজারে বিশেষ ডিসকাউন্ট!" else "Special Grocery Discounts & Bundles!",
                                color = StoreGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBengali) "সেরা দামে তাজা পণ্য সরাসরি আপনার ঠিকানায় হোম ডেলিভারি" else "Best market prices in BDT with home delivery & store pickup across Bangladesh",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Category Chips Row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = {
                            Text(
                                text = if (isBengali) "সব পণ্য" else "All Items",
                                fontWeight = if (selectedCategoryId == null) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StoreGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategoryId == category.id,
                        onClick = {
                            selectedCategoryId = if (selectedCategoryId == category.id) null else category.id
                        },
                        label = {
                            Text(
                                text = if (isBengali && category.nameBn.isNotBlank()) category.nameBn else category.nameEn,
                                fontWeight = if (selectedCategoryId == category.id) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StoreGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Products Grid
            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ProductionQuantityLimits,
                            contentDescription = "No Products",
                            modifier = Modifier.size(56.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isBengali) "কোন পণ্য খুঁজে পাওয়া যায়নি" else "No grocery items found",
                            color = Color.Gray,
                            fontSize = 15.sp
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = if (cartTotalCount > 0) 80.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        val qty = cart[product.id]?.quantity ?: 0
                        ProductCard(
                            product = product,
                            cartQuantity = qty,
                            isBengali = isBengali,
                            onAddToCart = { onAddToCart(product) },
                            onRemoveOneFromCart = { onRemoveFromCart(product) },
                            onProductClick = { selectedProductForDetails = product }
                        )
                    }
                }
            }
        }

        // Floating Bottom Cart Checkout Bar if items in cart
        if (cartTotalCount > 0) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("floating_cart_bar"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = StoreGreenDark
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onViewCart() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = StoreGold, contentColor = StoreGreenDark) {
                                    Text(cartTotalCount.toString(), fontWeight = FontWeight.Bold)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Cart",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isBengali) "মোট: ৳${cartTotalPrice.toInt()}" else "Total: ৳${cartTotalPrice.toInt()}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (isBengali) "${cartTotalCount}টি পণ্য ব্যাগে আছে" else "$cartTotalCount items in cart",
                                color = StoreGoldLight,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Button(
                        onClick = onViewCart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StoreGold,
                            contentColor = StoreOnGold
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isBengali) "অর্ডার করুন" else "Checkout",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Go",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Product Details Modal Dialog
        selectedProductForDetails?.let { product ->
            AlertDialog(
                onDismissRequest = { selectedProductForDetails = null },
                confirmButton = {
                    Button(
                        onClick = {
                            onAddToCart(product)
                            selectedProductForDetails = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary)
                    ) {
                        Text(if (isBengali) "ব্যাগে যোগ করুন" else "Add to Bag")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedProductForDetails = null }) {
                        Text(if (isBengali) "বন্ধ করুন" else "Close")
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        AsyncImage(
                            model = product.imageUrl.ifBlank { "https://images.unsplash.com/photo-1542838132-92c53300491e?w=500&q=80" },
                            contentDescription = product.nameEn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isBengali && product.nameBn.isNotBlank()) product.nameBn else product.nameEn,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = StoreGreenDark
                        )
                        Text(
                            text = product.nameEn,
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "৳${product.effectivePrice.toInt()}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = StoreGreenPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "(${if (isBengali) "প্রতি" else "per"} ${product.unit})",
                                fontSize = 13.sp,
                                color = StoreTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (product.description.isNotBlank()) product.description else (if (isBengali) "উচ্চ মানের তাজা মুদি পণ্য।" else "High quality grocery essential."),
                            fontSize = 13.sp,
                            color = StoreTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${if (isBengali) "মজুদ স্টক:" else "Available Stock:"} ${product.stockQuantity.toInt()} ${product.unit}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (product.stockQuantity > product.minStockAlert) StoreSuccessGreen else Color(0xFFC05621)
                        )
                    }
                }
            )
        }
    }
}
