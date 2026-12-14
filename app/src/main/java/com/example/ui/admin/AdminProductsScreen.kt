package com.example.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductsScreen(
    products: List<Product>,
    categories: List<ProductCategory>,
    isBengali: Boolean,
    onSaveProduct: (Product) -> Unit,
    onDeleteProduct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }
    var productToEdit by remember { mutableStateOf<Product?>(null) }
    var productToDelete by remember { mutableStateOf<Product?>(null) }

    val filteredProducts = remember(products, searchQuery) {
        if (searchQuery.isBlank()) products
        else products.filter {
            it.nameEn.contains(searchQuery, ignoreCase = true) ||
            it.nameBn.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Top action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBengali) "পণ্য তালিকা (${products.size})" else "Product Catalog (${products.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = StoreGreenDark
            )

            Button(
                onClick = {
                    productToEdit = Product()
                    showEditDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("admin_add_product_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = StoreGold)
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBengali) "+ নতুন পণ্য" else "+ Add Item")
            }
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (isBengali) "পণ্য খুঁজুন..." else "Search product catalog...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        // Products List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredProducts, key = { it.id }) { product ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_product_item_${product.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = product.imageUrl.ifBlank { "https://images.unsplash.com/photo-1542838132-92c53300491e?w=500&q=80" },
                            contentDescription = product.nameEn,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StoreSurfaceVariant),
                            contentScale = ContentScale.Crop
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBengali && product.nameBn.isNotBlank()) product.nameBn else product.nameEn,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = StoreTextPrimary
                            )
                            Text(
                                text = "${product.nameEn} • ${product.unit}",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "বিক্রয়: ৳${product.effectivePrice.toInt()}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = StoreGreenPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ক্রয়: ৳${product.purchasePrice.toInt()}",
                                    fontSize = 12.sp,
                                    color = Color(0xFF555555)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val margin = product.effectivePrice - product.purchasePrice
                                Text(
                                    text = "লাভ: ৳${margin.toInt()}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (margin >= 0) StoreSuccessGreen else MaterialTheme.colorScheme.error
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Stock status
                            Text(
                                text = "${if (isBengali) "মজুদ স্টক:" else "Current Stock:"} ${product.stockQuantity.toInt()} ${product.unit}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (product.stockQuantity <= product.minStockAlert) Color(0xFFE65100) else StoreSuccessGreen
                            )
                        }

                        // Edit and Delete buttons
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    productToEdit = product
                                    showEditDialog = true
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = StoreGreenPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { productToDelete = product },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Product Dialog
    if (showEditDialog) {
        var nameEn by remember { mutableStateOf(productToEdit?.nameEn.orEmpty()) }
        var nameBn by remember { mutableStateOf(productToEdit?.nameBn.orEmpty()) }
        var purchasePriceStr by remember { mutableStateOf(productToEdit?.purchasePrice?.let { if (it > 0) it.toInt().toString() else "" } ?: "") }
        var sellingPriceStr by remember { mutableStateOf(productToEdit?.sellingPrice?.let { if (it > 0) it.toInt().toString() else "" } ?: "") }
        var discountPriceStr by remember { mutableStateOf(productToEdit?.discountPrice?.let { if (it > 0) it.toInt().toString() else "" } ?: "") }
        var unit by remember { mutableStateOf(productToEdit?.unit ?: "kg") }
        var stockStr by remember { mutableStateOf(productToEdit?.stockQuantity?.toInt()?.toString() ?: "50") }
        var minStockStr by remember { mutableStateOf(productToEdit?.minStockAlert?.toInt()?.toString() ?: "10") }
        var imageUrl by remember { mutableStateOf(productToEdit?.imageUrl.orEmpty()) }
        var description by remember { mutableStateOf(productToEdit?.description.orEmpty()) }
        var selectedCatId by remember { mutableStateOf(productToEdit?.categoryId ?: categories.firstOrNull()?.id ?: "") }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = {
                Text(if (productToEdit?.id.isNullOrBlank()) (if (isBengali) "নতুন পণ্য যোগ করুন" else "Add New Grocery Item") else (if (isBengali) "পণ্য সম্পাদনা" else "Edit Product"))
            },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(
                            value = nameBn,
                            onValueChange = { nameBn = it },
                            label = { Text("পণ্যের নাম (বাংলা)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = nameEn,
                            onValueChange = { nameEn = it },
                            label = { Text("Product Name (English)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = purchasePriceStr,
                                onValueChange = { purchasePriceStr = it },
                                label = { Text("ক্রয় মূল্য (BDT)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = sellingPriceStr,
                                onValueChange = { sellingPriceStr = it },
                                label = { Text("বিক্রয় মূল্য (BDT)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = discountPriceStr,
                                onValueChange = { discountPriceStr = it },
                                label = { Text("ছাড়ের মূল্য (ঐচ্ছিক)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = unit,
                                onValueChange = { unit = it },
                                label = { Text("একক (kg/liter/pcs)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = stockStr,
                                onValueChange = { stockStr = it },
                                label = { Text("মজুদ পরিমাণ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = minStockStr,
                                onValueChange = { minStockStr = it },
                                label = { Text("সতর্কতা স্টক") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = imageUrl,
                            onValueChange = { imageUrl = it },
                            label = { Text("ছবির লিঙ্ক (Image URL)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("বিবরণ") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val purchase = purchasePriceStr.toDoubleOrNull() ?: 0.0
                        val selling = sellingPriceStr.toDoubleOrNull() ?: 0.0
                        val discount = discountPriceStr.toDoubleOrNull() ?: 0.0
                        val stock = stockStr.toDoubleOrNull() ?: 0.0
                        val minStock = minStockStr.toDoubleOrNull() ?: 5.0
                        val categoryName = categories.firstOrNull { it.id == selectedCatId }?.nameEn ?: "Grocery"

                        val updated = (productToEdit ?: Product()).copy(
                            nameEn = nameEn.ifBlank { "Grocery Item" },
                            nameBn = nameBn.ifBlank { nameEn },
                            categoryId = selectedCatId,
                            categoryName = categoryName,
                            purchasePrice = purchase,
                            sellingPrice = selling,
                            discountPrice = discount,
                            unit = unit.ifBlank { "kg" },
                            stockQuantity = stock,
                            minStockAlert = minStock,
                            imageUrl = imageUrl,
                            description = description
                        )
                        onSaveProduct(updated)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary)
                ) {
                    Text(if (isBengali) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text(if (isBengali) "বাতিল" else "Cancel")
                }
            }
        )
    }

    // Delete Confirmation Dialog
    productToDelete?.let { prod ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text(if (isBengali) "পণ্য ডিলিট করবেন?" else "Delete Product?") },
            text = { Text("${prod.nameBn.ifBlank { prod.nameEn }} তালিকা থেকে মুছে ফেলতে চান?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(prod.id)
                        productToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isBengali) "মুছে ফেলুন" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text(if (isBengali) "বাতিল" else "Cancel")
                }
            }
        )
    }
}
