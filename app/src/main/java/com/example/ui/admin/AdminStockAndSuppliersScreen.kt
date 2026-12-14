package com.example.ui.admin

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Product
import com.example.model.PurchaseLog
import com.example.model.Supplier
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStockAndSuppliersScreen(
    products: List<Product>,
    suppliers: List<Supplier>,
    purchaseLogs: List<PurchaseLog>,
    isBengali: Boolean,
    onRecordIncomingStock: (
        supplierId: String,
        supplierName: String,
        productId: String,
        productName: String,
        quantity: Double,
        unitCost: Double,
        invoiceNumber: String,
        notes: String
    ) -> Unit,
    onSaveSupplier: (Supplier) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableStateOf(0) } // 0: Incoming Stock / Restock, 1: Suppliers, 2: Low Stock Alerts
    var showRestockDialog by remember { mutableStateOf(false) }
    var showAddSupplierDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Tab selector
        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = Color.Transparent,
            contentColor = StoreGreenPrimary,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text(if (isBengali) "স্টক গ্রহণ ও লগ" else "Restock Logs", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text(if (isBengali) "সরবরাহকারী" else "Suppliers", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedSubTab == 2,
                onClick = { selectedSubTab = 2 },
                text = { Text(if (isBengali) "কম স্টক সতর্কতা" else "Low Stock", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
        }

        when (selectedSubTab) {
            0 -> {
                // Incoming stock logs
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBengali) "নতুন ইনকামিং স্টক ক্রয় লগ" else "Incoming Stock Purchases",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StoreGreenDark
                    )
                    Button(
                        onClick = { showRestockDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("admin_incoming_stock_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = StoreGold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isBengali) "+ নতুন স্টক" else "+ Restock")
                    }
                }

                if (purchaseLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text(if (isBengali) "কোন স্টক ক্রয়ের লগ নেই" else "No purchase logs recorded yet", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(purchaseLogs, key = { it.id }) { log ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(log.productName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = StoreGreenDark)
                                        Text("+${log.quantity.toInt()} ইউনিট", fontWeight = FontWeight.Bold, color = StoreSuccessGreen, fontSize = 13.sp)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("সরবরাহকারী: ${log.supplierName}", fontSize = 12.sp, color = StoreTextSecondary)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("একক খরচ: ৳${log.unitCost.toInt()} | মোট: ৳${log.totalCost.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        if (log.invoiceNumber.isNotBlank()) {
                                            Text("চালান নং: ${log.invoiceNumber}", fontSize = 11.sp, color = Color.Gray)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Suppliers list
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBengali) "সরবরাহকারী তালিকা (${suppliers.size})" else "Suppliers Directory (${suppliers.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StoreGreenDark
                    )
                    Button(
                        onClick = { showAddSupplierDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = StoreGold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isBengali) "+ সরবরাহকারী" else "+ Supplier")
                    }
                }

                if (suppliers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text(if (isBengali) "কোন সরবরাহকারী নেই" else "No suppliers registered", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(suppliers, key = { it.id }) { sup ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(sup.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = StoreGreenDark)
                                    Text("কোম্পানি: ${sup.company}", fontSize = 13.sp, color = StoreTextPrimary)
                                    Text("মোবাইল: ${sup.phone} | ঠিকানা: ${sup.address}", fontSize = 12.sp, color = StoreTextSecondary)
                                    if (sup.notes.isNotBlank()) {
                                        Text("বিবরণ: ${sup.notes}", fontSize = 11.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Low stock warnings
                val lowStockItems = products.filter { it.stockQuantity <= it.minStockAlert }
                if (lowStockItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StoreSuccessGreen, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(if (isBengali) "সকল পণ্যের পর্যাপ্ত স্টক রয়েছে" else "All items are well stocked", color = StoreSuccessGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(lowStockItems, key = { it.id }) { prod ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E7)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.nameBn.ifBlank { prod.nameEn }, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF856404))
                                        Text("বর্তমান স্টক: ${prod.stockQuantity.toInt()} ${prod.unit} (সতর্কতা সীমা: ${prod.minStockAlert.toInt()})", fontSize = 12.sp, color = Color(0xFFB78103))
                                    }
                                    Button(
                                        onClick = { showRestockDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37), contentColor = StoreGreenDark),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(if (isBengali) "রিস্টক করুন" else "Restock")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Record Restock Dialog
    if (showRestockDialog) {
        var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
        var selectedSupplier by remember { mutableStateOf(suppliers.firstOrNull()) }
        var quantityStr by remember { mutableStateOf("50") }
        var unitCostStr by remember { mutableStateOf(selectedProduct?.purchasePrice?.let { if (it > 0) it.toInt().toString() else "70" } ?: "70") }
        var invoiceNo by remember { mutableStateOf("INV-${(100..999).random()}") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showRestockDialog = false },
            title = { Text(if (isBengali) "নতুন ইনকামিং স্টক গ্রহণ" else "Record Incoming Stock") },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("পণ্য নির্বাচন:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    // Product Selection
                    var prodExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = prodExpanded, onExpandedChange = { prodExpanded = !prodExpanded }) {
                        OutlinedTextField(
                            value = selectedProduct?.let { it.nameBn.ifBlank { it.nameEn } } ?: "Select Product",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = prodExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = prodExpanded, onDismissRequest = { prodExpanded = false }) {
                            products.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.nameBn.ifBlank { p.nameEn }} (${p.unit})") },
                                    onClick = {
                                        selectedProduct = p
                                        unitCostStr = if (p.purchasePrice > 0) p.purchasePrice.toInt().toString() else unitCostStr
                                        prodExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Supplier Selection
                    Text("সরবরাহকারী নির্বাচন:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    var supExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = supExpanded, onExpandedChange = { supExpanded = !supExpanded }) {
                        OutlinedTextField(
                            value = selectedSupplier?.name ?: "Dhaka Wholesale Market",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = supExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = supExpanded, onDismissRequest = { supExpanded = false }) {
                            suppliers.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text("${s.name} (${s.company})") },
                                    onClick = {
                                        selectedSupplier = s
                                        supExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = quantityStr,
                            onValueChange = { quantityStr = it },
                            label = { Text("ক্রয় পরিমাণ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unitCostStr,
                            onValueChange = { unitCostStr = it },
                            label = { Text("একক খরচ (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = invoiceNo,
                        onValueChange = { invoiceNo = it },
                        label = { Text("চালান / ইনভয়েস নং") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = selectedProduct ?: products.firstOrNull()
                        val s = selectedSupplier ?: suppliers.firstOrNull()
                        val qty = quantityStr.toDoubleOrNull() ?: 1.0
                        val cost = unitCostStr.toDoubleOrNull() ?: 50.0

                        if (p != null) {
                            onRecordIncomingStock(
                                s?.id ?: "sup_direct",
                                s?.name ?: "Karwan Bazar Wholesale",
                                p.id,
                                p.nameBn.ifBlank { p.nameEn },
                                qty,
                                cost,
                                invoiceNo,
                                notes
                            )
                        }
                        showRestockDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary)
                ) {
                    Text(if (isBengali) "স্টকে যোগ করুন" else "Add to Stock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestockDialog = false }) {
                    Text(if (isBengali) "বাতিল" else "Cancel")
                }
            }
        )
    }

    // Add Supplier Dialog
    if (showAddSupplierDialog) {
        var sName by remember { mutableStateOf("") }
        var sPhone by remember { mutableStateOf("") }
        var sCompany by remember { mutableStateOf("") }
        var sAddress by remember { mutableStateOf("") }
        var sNotes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddSupplierDialog = false },
            title = { Text(if (isBengali) "নতুন সরবরাহকারী যুক্ত করুন" else "Add Supplier") },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("ব্যক্তির নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sPhone, onValueChange = { sPhone = it }, label = { Text("ফোন নম্বর") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sCompany, onValueChange = { sCompany = it }, label = { Text("কোম্পানি / আড়তের নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sAddress, onValueChange = { sAddress = it }, label = { Text("ঠিকানা / বাজার") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sNotes, onValueChange = { sNotes = it }, label = { Text("সরবরাহকৃত পণ্য ও নোট") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (sName.isNotBlank() && sCompany.isNotBlank()) {
                            onSaveSupplier(
                                Supplier(
                                    name = sName,
                                    phone = sPhone,
                                    company = sCompany,
                                    address = sAddress,
                                    notes = sNotes
                                )
                            )
                        }
                        showAddSupplierDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary)
                ) {
                    Text(if (isBengali) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSupplierDialog = false }) {
                    Text(if (isBengali) "বাতিল" else "Cancel")
                }
            }
        )
    }
}
