package com.example.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.CartItem
import com.example.model.Product
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartAndCheckoutScreen(
    cart: Map<String, CartItem>,
    isBengali: Boolean,
    onAddToCart: (Product) -> Unit,
    onRemoveFromCart: (Product) -> Unit,
    onClearCart: () -> Unit,
    onBackToShopping: () -> Unit,
    onPlaceOrder: (
        deliveryType: String,
        address: String,
        division: String,
        district: String,
        name: String,
        phone: String,
        paymentMethod: String,
        trxId: String,
        notes: String
    ) -> Unit,
    isSubmitting: Boolean,
    modifier: Modifier = Modifier
) {
    val cartList = remember(cart) { cart.values.toList() }
    val subtotal = remember(cart) { cart.values.sumOf { it.totalCost } }

    var deliveryType by remember { mutableStateOf("home_delivery") } // "home_delivery" or "store_pickup"
    val deliveryFee = if (deliveryType == "home_delivery") 50.0 else 0.0
    val totalAmount = subtotal + deliveryFee

    // Customer Bangladesh Address Form State
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var detailedAddress by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("Dhaka") }
    var selectedDivision by remember { mutableStateOf("Dhaka") }
    var divisionExpanded by remember { mutableStateOf(false) }

    val bangladeshDivisions = listOf(
        "Dhaka", "Chattogram", "Rajshahi", "Khulna", "Barishal", "Sylhet", "Rangpur", "Mymensingh"
    )

    // Payment method state
    var selectedPaymentMethod by remember { mutableStateOf("cod") } // "cod", "bkash_manual", "nagad_manual", "online_gateway"
    var transactionId by remember { mutableStateOf("") }
    var orderNotes by remember { mutableStateOf("") }
    var formErrorMessage by remember { mutableStateOf<String?>(null) }

    if (cartList.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.RemoveShoppingCart,
                    contentDescription = "Empty Cart",
                    modifier = Modifier.size(64.dp),
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (isBengali) "আপনার বাজারের ব্যাগটি খালি" else "Your grocery shopping cart is empty",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = StoreTextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isBengali) "তাজা পণ্য যোগ করতে বাজারে ফিরে যান" else "Browse fresh groceries and discounts",
                    fontSize = 13.sp,
                    color = StoreTextSecondary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onBackToShopping,
                    colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isBengali) "বাজার করুন" else "Start Shopping")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBengali) "আপনার শপিং ব্যাগ (${cartList.size})" else "Shopping Bag (${cartList.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = StoreGreenDark
                )
                TextButton(onClick = onClearCart) {
                    Text(if (isBengali) "সব মুছুন" else "Clear All", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Cart items list
        items(cartList, key = { it.product.id }) { item ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.product.imageUrl.ifBlank { "https://images.unsplash.com/photo-1542838132-92c53300491e?w=500&q=80" },
                        contentDescription = item.product.nameEn,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StoreSurfaceVariant)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBengali && item.product.nameBn.isNotBlank()) item.product.nameBn else item.product.nameEn,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = StoreTextPrimary
                        )
                        Text(
                            text = "৳${item.product.effectivePrice.toInt()} × ${item.quantity} ${item.product.unit}",
                            fontSize = 12.sp,
                            color = StoreTextSecondary
                        )
                        Text(
                            text = "= ৳${item.totalCost.toInt()}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = StoreGreenPrimary
                        )
                    }

                    // Stepper
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(StoreGreenContainer)
                    ) {
                        IconButton(
                            onClick = { onRemoveFromCart(item.product) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = item.quantity.toString(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = { onAddToCart(item.product) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Delivery Method: Home Delivery vs Store Pickup
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isBengali) "ডেলিভারি মাধ্যম নির্বাচন করুন" else "Select Delivery Type",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StoreGreenDark
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Home delivery
                        OutlinedCard(
                            onClick = { deliveryType = "home_delivery" },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = CardDefaults.outlinedCardBorder(
                                enabled = true
                            ).let {
                                if (deliveryType == "home_delivery")
                                    androidx.compose.foundation.BorderStroke(2.dp, StoreGreenPrimary)
                                else it
                            },
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (deliveryType == "home_delivery") StoreGreenContainer.copy(alpha = 0.3f) else Color.White
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.LocalShipping, contentDescription = "Home", tint = StoreGreenPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isBengali) "বাসায় ডেলিভারি" else "Home Delivery",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("৳50", fontSize = 11.sp, color = StoreGreenPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Store pickup
                        OutlinedCard(
                            onClick = { deliveryType = "store_pickup" },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = CardDefaults.outlinedCardBorder(
                                enabled = true
                            ).let {
                                if (deliveryType == "store_pickup")
                                    androidx.compose.foundation.BorderStroke(2.dp, StoreGreenPrimary)
                                else it
                            },
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (deliveryType == "store_pickup") StoreGreenContainer.copy(alpha = 0.3f) else Color.White
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Storefront, contentDescription = "Pickup", tint = StoreGold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isBengali) "দোকান থেকে পিকআপ" else "Store Pickup",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(if (isBengali) "ফ্রি (৳0)" else "Free (৳0)", fontSize = 11.sp, color = StoreSuccessGreen, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Bangladesh Delivery Address Form
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isBengali) "ডেলিভারি তথ্য (বাংলাদেশ ঠিকানা)" else "Delivery Information (Bangladesh Address)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StoreGreenDark
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Customer Name
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text(if (isBengali) "গ্রাহকের পুরো নাম" else "Recipient Name") },
                        modifier = Modifier.fillMaxWidth().testTag("checkout_name_input"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Phone Number
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = { Text(if (isBengali) "মোবাইল নম্বর (যেমন: 017...)" else "Contact Mobile Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input"),
                        singleLine = true
                    )

                    if (deliveryType == "home_delivery") {
                        Spacer(modifier = Modifier.height(8.dp))

                        // Division Dropdown
                        ExposedDropdownMenuBox(
                            expanded = divisionExpanded,
                            onExpandedChange = { divisionExpanded = !divisionExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = selectedDivision,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(if (isBengali) "বিভাগ" else "Division") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = divisionExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = divisionExpanded,
                                onDismissRequest = { divisionExpanded = false }
                            ) {
                                bangladeshDivisions.forEach { div ->
                                    DropdownMenuItem(
                                        text = { Text(div) },
                                        onClick = {
                                            selectedDivision = div
                                            divisionExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // District & Thana
                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = { Text(if (isBengali) "জেলা ও থানা / এলাকা" else "District & Thana / Area") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Detailed Address
                        OutlinedTextField(
                            value = detailedAddress,
                            onValueChange = { detailedAddress = it },
                            label = { Text(if (isBengali) "বাসা নং, রোড, সম্পূর্ণ ঠিকানা" else "House / Road / Detailed Address") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = orderNotes,
                        onValueChange = { orderNotes = it },
                        label = { Text(if (isBengali) "বিশেষ নির্দেশনা (ঐচ্ছিক)" else "Delivery Notes (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Payment Method Selection
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isBengali) "পেমেন্ট মাধ্যম" else "Payment Method",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StoreGreenDark
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Cash on Delivery
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPaymentMethod = "cod" }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPaymentMethod == "cod",
                            onClick = { selectedPaymentMethod = "cod" }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isBengali) "ক্যাশ অন ডেলিভারি (পণ্য হাতে পেয়ে টাকা দিন)" else "Cash on Delivery (Pay upon arrival)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (isBengali) "কোন অগ্রিম পেমেন্টের প্রয়োজন নেই" else "Zero advance payment required",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 4.dp))

                    // bKash Manual Payment
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPaymentMethod = "bkash_manual" }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPaymentMethod == "bkash_manual",
                            onClick = { selectedPaymentMethod = "bkash_manual" }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isBengali) "বিকাশ ম্যানুয়াল পেমেন্ট" else "bKash Manual Payment",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = Color(0xFFE2136E)
                            )
                            Text(
                                text = if (isBengali) "মার্চেন্ট নং: 01712-345678 (টাকা পাঠিয়ে TrxID দিন)" else "Merchant No: 01712-345678 (Enter TrxID after send)",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    if (selectedPaymentMethod == "bkash_manual") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFF0F5))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text(
                                    text = if (isBengali)
                                        "১. আপনার বিকাশ অ্যাপ থেকে 'Send Money' বা 'Payment' করুন 01712-345678 নম্বরে (মোট: ৳${totalAmount.toInt()})\n২. প্রাপ্ত Transaction ID (TrxID) নিচে প্রদান করুন:"
                                    else
                                        "1. Send ৳${totalAmount.toInt()} to bKash merchant 01712-345678\n2. Enter the bKash Transaction ID (TrxID) below:",
                                    fontSize = 11.sp,
                                    color = Color(0xFF8B004F)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = transactionId,
                                    onValueChange = { transactionId = it.trim() },
                                    label = { Text("bKash TrxID (যেমন: BLK892837)") },
                                    modifier = Modifier.fillMaxWidth().testTag("bkash_trxid_input"),
                                    singleLine = true
                                )
                            }
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 4.dp))

                    // Nagad Manual Payment
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPaymentMethod = "nagad_manual" }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPaymentMethod == "nagad_manual",
                            onClick = { selectedPaymentMethod = "nagad_manual" }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isBengali) "নগদ ম্যানুয়াল পেমেন্ট" else "Nagad Manual Payment",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = Color(0xFFF7931E)
                            )
                            Text(
                                text = if (isBengali) "নগদ নং: 01912-345678 (টাকা পাঠিয়ে TrxID দিন)" else "Nagad No: 01912-345678 (Enter TrxID after send)",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    if (selectedPaymentMethod == "nagad_manual") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFF8EC))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text(
                                    text = if (isBengali)
                                        "১. নগদ থেকে 01912-345678 নম্বরে মোট ৳${totalAmount.toInt()} পাঠান\n২. মেসেজে প্রাপ্ত ৮-১০ ডিজিটের TrxID নিচে লিখুন:"
                                    else
                                        "1. Send ৳${totalAmount.toInt()} to Nagad 01912-345678\n2. Enter the Nagad Transaction ID below:",
                                    fontSize = 11.sp,
                                    color = Color(0xFFC05621)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = transactionId,
                                    onValueChange = { transactionId = it.trim() },
                                    label = { Text("Nagad TrxID (যেমন: 7K9L2M1N)") },
                                    modifier = Modifier.fillMaxWidth().testTag("nagad_trxid_input"),
                                    singleLine = true
                                )
                            }
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 4.dp))

                    // Online Payment Gateway (Disabled until credentials configured)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPaymentMethod = "online_gateway" }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPaymentMethod == "online_gateway",
                            onClick = { selectedPaymentMethod = "online_gateway" },
                            enabled = false // Disabled per prompt instructions
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isBengali) "স্বয়ংক্রিয় অনলাইন গেটওয়ে" else "Automatic Payment Gateway",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = Color.Gray
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE2E8F0))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isBengali) "নিষ্ক্রিয়" else "Disabled",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4A5568)
                                    )
                                }
                            }
                            Text(
                                text = if (isBengali) "অননুমোদিত মার্চেন্ট ক্রেডেনশিয়াল কনফিগার না হওয়া পর্যন্ত নিষ্ক্রিয়" else "Gateway processing inactive until merchant credentials configured",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }

        // Price Summary Breakdown
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = StoreGoldContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isBengali) "মূল্যের বিবরণ" else "Price Breakdown",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StoreOnGold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isBengali) "পণ্যসমূহের মূল্য" else "Items Subtotal", color = StoreOnGold, fontSize = 13.sp)
                        Text("৳${subtotal.toInt()}", fontWeight = FontWeight.SemiBold, color = StoreOnGold, fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isBengali) "ডেলিভারি চার্জ" else "Delivery Fee", color = StoreOnGold, fontSize = 13.sp)
                        Text(
                            text = if (deliveryFee > 0) "৳${deliveryFee.toInt()}" else (if (isBengali) "ফ্রি (৳০)" else "FREE"),
                            fontWeight = FontWeight.SemiBold,
                            color = if (deliveryFee > 0) StoreOnGold else StoreSuccessGreen,
                            fontSize = 13.sp
                        )
                    }
                    Divider(modifier = Modifier.padding(vertical = 8.dp), color = StoreGold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (isBengali) "সর্বমোট প্রদেয় টাকা" else "Total Payable (BDT)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = StoreGreenDark
                        )
                        Text(
                            text = "৳${totalAmount.toInt()}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = StoreGreenDark
                        )
                    }
                }
            }
        }

        // Error message if any
        formErrorMessage?.let { error ->
            item {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Submit Place Order Button
        item {
            Button(
                onClick = {
                    if (customerName.isBlank()) {
                        formErrorMessage = if (isBengali) "অনুগ্রহ করে আপনার নাম লিখুন" else "Please enter recipient name"
                        return@Button
                    }
                    if (customerPhone.isBlank() || customerPhone.length < 11) {
                        formErrorMessage = if (isBengali) "সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন" else "Please enter valid 11-digit mobile number"
                        return@Button
                    }
                    if (deliveryType == "home_delivery" && detailedAddress.isBlank()) {
                        formErrorMessage = if (isBengali) "সম্পূর্ণ ঠিকানা লিখুন" else "Please provide delivery street address"
                        return@Button
                    }
                    if (selectedPaymentMethod == "online_gateway") {
                        formErrorMessage = if (isBengali) "অনলাইন গেটওয়ে এখনো কনফিগার করা হয়নি। ক্যাশ অন ডেলিভারি বা বিকাশ নির্বাচন করুন।" else "Online gateway is disabled. Please choose Cash on Delivery or bKash."
                        return@Button
                    }

                    formErrorMessage = null
                    val finalAddress = if (deliveryType == "home_delivery") detailedAddress else "Discount Store Hub, Mirpur-10 (Store Pickup)"
                    onPlaceOrder(
                        deliveryType,
                        finalAddress,
                        selectedDivision,
                        district,
                        customerName,
                        customerPhone,
                        selectedPaymentMethod,
                        transactionId,
                        orderNotes
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_place_order_button"),
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StoreGreenPrimary
                )
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Place Order", tint = StoreGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBengali) "অর্ডার সম্পন্ন করুন (৳${totalAmount.toInt()})" else "Confirm Order (৳${totalAmount.toInt()})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}
