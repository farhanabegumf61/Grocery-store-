package com.example.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
fun OrderTrackingScreen(
    orders: List<CustomerOrder>,
    isBengali: Boolean,
    onUpdateTrxId: (orderId: String, trxId: String) -> Unit,
    onBackToShopping: () -> Unit,
    modifier: Modifier = Modifier
) {
    var orderToUpdateTrx by remember { mutableStateOf<CustomerOrder?>(null) }
    var inputTrxId by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBengali) "আপনার অর্ডারসমূহ (${orders.size})" else "My Orders (${orders.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = StoreGreenDark
            )
            TextButton(onClick = onBackToShopping) {
                Icon(Icons.Default.Storefront, contentDescription = "Shop", tint = StoreGreenPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBengali) "বাজার করুন" else "Go Shopping", color = StoreGreenPrimary)
            }
        }

        if (orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = "No Orders",
                        modifier = Modifier.size(56.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isBengali) "আপনার এখনো কোন অর্ডার নেই" else "You haven't placed any orders yet",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StoreTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isBengali) "পণ্য নির্বাচন করে অর্ডার করুন" else "Select groceries to place your first order",
                        fontSize = 13.sp,
                        color = StoreTextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onBackToShopping,
                        colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary)
                    ) {
                        Text(if (isBengali) "পণ্য দেখুন" else "Browse Groceries")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(orders, key = { it.id }) { order ->
                    OrderCard(
                        order = order,
                        isBengali = isBengali,
                        onAddTrxIdClick = {
                            orderToUpdateTrx = order
                            inputTrxId = order.transactionId
                        }
                    )
                }
            }
        }
    }

    // Modal Dialog to update bKash/Nagad Transaction ID
    orderToUpdateTrx?.let { order ->
        AlertDialog(
            onDismissRequest = { orderToUpdateTrx = null },
            title = {
                Text(if (isBengali) "ট্রানজেকশন আইডি (TrxID) দিন" else "Enter Transaction ID")
            },
            text = {
                Column {
                    Text(
                        text = if (isBengali)
                            "অর্ডার #${order.orderNumber} এর জন্য বিকাশ/নগদ TrxID লিখে সাবমিট করুন:"
                        else
                            "Enter the TrxID for order #${order.orderNumber}:",
                        fontSize = 13.sp,
                        color = StoreTextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputTrxId,
                        onValueChange = { inputTrxId = it.trim() },
                        label = { Text("Transaction ID (TrxID)") },
                        modifier = Modifier.fillMaxWidth().testTag("modal_trxid_input"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputTrxId.isNotBlank()) {
                            onUpdateTrxId(order.id, inputTrxId)
                        }
                        orderToUpdateTrx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary)
                ) {
                    Text(if (isBengali) "সংরক্ষণ করুন" else "Save TrxID")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToUpdateTrx = null }) {
                    Text(if (isBengali) "বাতিল" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun OrderCard(
    order: CustomerOrder,
    isBengali: Boolean,
    onAddTrxIdClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Order ID & Date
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

                // Status pill
                val (statusColor, statusText) = when (order.orderStatus.lowercase()) {
                    "pending" -> Color(0xFFE28743) to (if (isBengali) "অপেক্ষমান" else "Pending")
                    "processing" -> Color(0xFF2B7A78) to (if (isBengali) "প্রক্রিয়াকরণ" else "Processing")
                    "shipped" -> Color(0xFF3AAFA9) to (if (isBengali) "ডেলিভারিতে" else "Shipped")
                    "delivered" -> StoreSuccessGreen to (if (isBengali) "ডেলিভার সম্পন্ন" else "Delivered")
                    "cancelled" -> Color(0xFFD9534F) to (if (isBengali) "বাতিল" else "Cancelled")
                    else -> Color.Gray to order.orderStatus
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Step Progress Timeline
            OrderStatusTimeline(status = order.orderStatus, isBengali = isBengali)

            Spacer(modifier = Modifier.height(12.dp))
            Divider()
            Spacer(modifier = Modifier.height(10.dp))

            // Items breakdown
            Text(
                text = if (isBengali) "অর্ডারকৃত সামগ্রী:" else "Ordered Items:",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = StoreTextSecondary
            )

            order.items.forEach { itemMap ->
                val name = if (isBengali) (itemMap["productNameBn"] as? String)?.ifBlank { itemMap["productNameEn"] as? String } else itemMap["productNameEn"] as? String
                val qty = (itemMap["quantity"] as? Number)?.toInt() ?: 1
                val unit = itemMap["unit"] as? String ?: ""
                val total = (itemMap["total"] as? Number)?.toDouble() ?: 0.0

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "• ${name ?: "Item"} ($qty $unit)",
                        fontSize = 13.sp,
                        color = StoreTextPrimary
                    )
                    Text(
                        text = "৳${total.toInt()}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Payment and Delivery summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${if (isBengali) "পেমেন্ট:" else "Payment:"} ${
                            when (order.paymentMethod) {
                                "cod" -> if (isBengali) "ক্যাশ অন ডেলিভারি" else "Cash on Delivery"
                                "bkash_manual" -> "bKash Manual"
                                "nagad_manual" -> "Nagad Manual"
                                else -> order.paymentMethod
                            }
                        }",
                        fontSize = 12.sp,
                        color = StoreTextSecondary
                    )

                    if (order.transactionId.isNotBlank()) {
                        Text(
                            text = "TrxID: ${order.transactionId}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StoreGreenPrimary
                        )
                    } else if (order.paymentMethod in listOf("bkash_manual", "nagad_manual")) {
                        TextButton(
                            onClick = onAddTrxIdClick,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(
                                text = if (isBengali) "+ TrxID যুক্ত করুন" else "+ Add TrxID",
                                fontSize = 11.sp,
                                color = Color(0xFFE2136E)
                            )
                        }
                    }

                    Text(
                        text = "${if (isBengali) "ডেলিভারি:" else "Delivery:"} ${if (order.deliveryType == "home_delivery") (if (isBengali) "বাসায় ডেলিভারি" else "Home") else (if (isBengali) "পিকআপ" else "Pickup")}",
                        fontSize = 12.sp,
                        color = StoreTextSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isBengali) "মোট প্রদেয়" else "Total Amount",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "৳${order.totalAmount.toInt()}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = StoreGreenPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderStatusTimeline(status: String, isBengali: Boolean) {
    val steps = listOf(
        "pending" to (if (isBengali) "গৃহীত" else "Placed"),
        "processing" to (if (isBengali) "প্যাকিং" else "Processing"),
        "shipped" to (if (isBengali) "ডেলিভারিতে" else "Shipped"),
        "delivered" to (if (isBengali) "পৌঁছেছে" else "Delivered")
    )

    val currentStepIndex = when (status.lowercase()) {
        "pending" -> 0
        "processing" -> 1
        "shipped" -> 2
        "delivered" -> 3
        else -> 0
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        steps.forEachIndexed { index, pair ->
            val isCompleted = index <= currentStepIndex
            val isCurrent = index == currentStepIndex

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCompleted) StoreGreenPrimary else Color(0xFFE0E0E0)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Done",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pair.second,
                    fontSize = 10.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCompleted) StoreGreenPrimary else Color.Gray
                )
            }

            if (index < steps.size - 1) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .background(
                            if (index < currentStepIndex) StoreGreenPrimary else Color(0xFFE0E0E0)
                        )
                )
            }
        }
    }
}
