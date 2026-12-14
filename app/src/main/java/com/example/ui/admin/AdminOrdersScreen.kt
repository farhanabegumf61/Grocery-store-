package com.example.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CustomerOrder
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AdminOrdersScreen(
    orders: List<CustomerOrder>,
    isBengali: Boolean,
    onUpdateOrderStatus: (orderId: String, status: String, paymentStatus: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf("all") } // "all", "pending", "processing", "shipped", "delivered", "cancelled"
    var searchQuery by remember { mutableStateOf("") }

    val filteredOrders = remember(orders, selectedFilter, searchQuery) {
        orders.filter { order ->
            val matchesFilter = if (selectedFilter == "all") true else order.orderStatus == selectedFilter
            val matchesSearch = searchQuery.isBlank() ||
                    order.orderNumber.contains(searchQuery, ignoreCase = true) ||
                    order.customerPhone.contains(searchQuery, ignoreCase = true) ||
                    order.customerName.contains(searchQuery, ignoreCase = true) ||
                    order.transactionId.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    val filterOptions = listOf(
        "all" to (if (isBengali) "সকল" else "All"),
        "pending" to (if (isBengali) "অপেক্ষমান" else "Pending"),
        "processing" to (if (isBengali) "প্রক্রিয়াকরণ" else "Processing"),
        "shipped" to (if (isBengali) "ডেলিভারিতে" else "Shipped"),
        "delivered" to (if (isBengali) "সম্পন্ন" else "Delivered"),
        "cancelled" to (if (isBengali) "বাতিল" else "Cancelled")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBengali) "অর্ডার ও ডেলিভারি ব্যবস্থাপনা (${orders.size})" else "Orders & Delivery (${orders.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = StoreGreenDark
            )
        }

        // Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (isBengali) "অর্ডার নং, ফোন বা TrxID দিয়ে খুঁজুন..." else "Search by Order #, phone or TrxID...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        // Filter Pills
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterOptions) { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { Text(label, fontWeight = if (selectedFilter == key) FontWeight.Bold else FontWeight.Normal) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StoreGreenPrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isBengali) "এই ক্যাটাগরিতে কোন অর্ডার নেই" else "No orders in this category",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    AdminOrderCard(
                        order = order,
                        isBengali = isBengali,
                        onUpdateStatus = { newStatus, paymentStatus ->
                            onUpdateOrderStatus(order.id, newStatus, paymentStatus)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: CustomerOrder,
    isBengali: Boolean,
    onUpdateStatus: (newStatus: String, paymentStatus: String?) -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Order Number & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "#${order.orderNumber}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StoreGreenDark
                    )
                    order.createdAt?.let { ts ->
                        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(ts.seconds * 1000))
                        Text(text = dateStr, fontSize = 11.sp, color = Color.Gray)
                    }
                }

                Text(
                    text = "৳${order.totalAmount.toInt()}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = StoreGreenPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Divider()
            Spacer(modifier = Modifier.height(8.dp))

            // Customer & Delivery Address details
            Text(
                text = "গ্রাহক: ${order.customerName} | ফোন: ${order.customerPhone}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = StoreTextPrimary
            )
            Text(
                text = "ঠিকানা: ${order.shippingAddress}, ${order.district}, ${order.division}",
                fontSize = 12.sp,
                color = StoreTextSecondary
            )
            Text(
                text = "ডেলিভারি মাধ্যম: ${if (order.deliveryType == "home_delivery") "বাসায় ডেলিভারি" else "দোকান থেকে পিকআপ"}",
                fontSize = 11.sp,
                color = StoreTextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Payment verification status & TrxID
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (order.paymentStatus == "verified") Color(0xFFE8F5E9) else Color(0xFFFFF8E1))
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (order.paymentStatus == "verified") Icons.Default.CheckCircle else Icons.Default.Pending,
                                contentDescription = null,
                                tint = if (order.paymentStatus == "verified") StoreSuccessGreen else Color(0xFFF57F17),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "পেমেন্ট: ${order.paymentMethod.uppercase()} (${if (order.paymentStatus == "verified") "যাচাইকৃত/Verified" else "অপেক্ষমান/Pending"})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (order.paymentStatus == "verified") StoreGreenDark else Color(0xFF856404)
                            )
                        }
                        if (order.transactionId.isNotBlank()) {
                            Text(
                                text = "TrxID: ${order.transactionId}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF8B004F)
                            )
                        }
                    }

                    // Verify Payment Button (if not verified yet)
                    if (order.paymentStatus != "verified") {
                        Button(
                            onClick = { onUpdateStatus(order.orderStatus, "verified") },
                            colors = ButtonDefaults.buttonColors(containerColor = StoreSuccessGreen),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(if (isBengali) "পেমেন্ট নিশ্চিত করুন" else "Verify Payment", fontSize = 10.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Ordered Items
            order.items.forEach { item ->
                val name = item["productNameBn"] as? String ?: item["productNameEn"] as? String ?: "Item"
                val qty = (item["quantity"] as? Number)?.toInt() ?: 1
                val total = (item["total"] as? Number)?.toDouble() ?: 0.0
                Text(
                    text = "• $name × $qty = ৳${total.toInt()}",
                    fontSize = 12.sp,
                    color = StoreTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Divider()
            Spacer(modifier = Modifier.height(8.dp))

            // Action Status Progression buttons
            Text(
                text = "বর্তমান স্ট্যাটাস: ${order.orderStatus.uppercase()}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = StoreGreenDark
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (order.orderStatus == "pending") {
                    Button(
                        onClick = { onUpdateStatus("processing", null) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B7A78)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(if (isBengali) "প্রক্রিয়াকরণ করুন" else "Process", fontSize = 11.sp)
                    }
                }

                if (order.orderStatus in listOf("pending", "processing")) {
                    Button(
                        onClick = { onUpdateStatus("shipped", null) },
                        colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(if (isBengali) "ডেলিভারিতে পাঠান" else "Ship Order", fontSize = 11.sp)
                    }
                }

                if (order.orderStatus == "shipped") {
                    Button(
                        onClick = { onUpdateStatus("delivered", "verified") },
                        colors = ButtonDefaults.buttonColors(containerColor = StoreSuccessGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(if (isBengali) "ডেলিভার সম্পন্ন" else "Mark Delivered", fontSize = 11.sp)
                    }
                }

                if (order.orderStatus !in listOf("delivered", "cancelled")) {
                    OutlinedButton(
                        onClick = { onUpdateStatus("cancelled", null) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(0.7f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(if (isBengali) "বাতিল" else "Cancel", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
