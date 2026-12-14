package com.example.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CustomerOrder
import com.example.model.Product
import com.example.model.StoreExpense
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AdminDashboardScreen(
    orders: List<CustomerOrder>,
    products: List<Product>,
    expenses: List<StoreExpense>,
    isBengali: Boolean,
    onNavigateToTab: (Int) -> Unit,
    onSeedCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayString = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }
    val thisMonthString = remember { SimpleDateFormat("yyyyMM", Locale.US).format(Date()) }

    // Deduplicated, clean calculations:
    // Only count completed/valid orders (non-cancelled) and group by unique orderNumber to prevent duplicates
    val uniqueOrders = remember(orders) {
        orders.distinctBy { it.id.ifBlank { it.orderNumber } }
    }

    val dailyOrders = remember(uniqueOrders, todayString) {
        uniqueOrders.filter { o ->
            o.orderStatus != "cancelled" && o.createdAt?.let {
                SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(it.seconds * 1000)) == todayString
            } == true
        }
    }

    val monthlyOrders = remember(uniqueOrders, thisMonthString) {
        uniqueOrders.filter { o ->
            o.orderStatus != "cancelled" && o.createdAt?.let {
                SimpleDateFormat("yyyyMM", Locale.US).format(Date(it.seconds * 1000)) == thisMonthString
            } == true
        }
    }

    val todaySales = remember(dailyOrders) { dailyOrders.sumOf { it.totalAmount } }
    val monthlySales = remember(monthlyOrders) { monthlyOrders.sumOf { it.totalAmount } }
    val totalRevenue = remember(uniqueOrders) {
        uniqueOrders.filter { it.orderStatus != "cancelled" }.sumOf { it.totalAmount }
    }

    // Cost of goods sold (COGS) from sold items
    val totalCogs = remember(uniqueOrders) {
        uniqueOrders.filter { it.orderStatus != "cancelled" }.sumOf { order ->
            order.items.sumOf { item ->
                val qty = (item["quantity"] as? Number)?.toDouble() ?: 0.0
                val purchaseCost = (item["purchasePrice"] as? Number)?.toDouble() ?: 0.0
                qty * purchaseCost
            }
        }
    }

    val totalExpensesAmount = remember(expenses) { expenses.sumOf { it.amount } }
    val netProfit = remember(totalRevenue, totalCogs, totalExpensesAmount) {
        totalRevenue - totalCogs - totalExpensesAmount
    }

    val lowStockCount = remember(products) {
        products.count { it.stockQuantity <= it.minStockAlert }
    }

    val pendingOrdersCount = remember(uniqueOrders) {
        uniqueOrders.count { it.orderStatus == "pending" }
    }

    var showSeedSuccessDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Welcome and Quick Action Bar
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StoreGreenDark),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isBengali) "ডিসকাউন্ট স্টোর - অ্যাডমিন কন্ট্রোল" else "Discount Store - Admin Panel",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = if (isBengali) "রিয়েল-টাইম হিসাব, বিক্রয় ও ইনভেন্টরি ট্র্যাকিং" else "Realtime Sales, Stock & Financial Accounting",
                                color = StoreGoldLight,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Admin",
                            tint = StoreGold,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onNavigateToTab(1) }, // Products tab
                            colors = ButtonDefaults.buttonColors(containerColor = StoreGold, contentColor = StoreOnGold),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AddBox, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBengali) "+ নতুন পণ্য" else "+ Product", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { onNavigateToTab(3) }, // Stock restock tab
                            colors = ButtonDefaults.buttonColors(containerColor = StoreGreenLight),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBengali) "+ স্টক গ্রহণ" else "+ Restock", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Financial Overview Grid
        item {
            Text(
                text = if (isBengali) "আর্থিক বিবরণ ও বিক্রয় মেট্রিক্স (BDT ৳)" else "Financial Overview & Sales Metrics (BDT ৳)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = StoreGreenDark
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Today's Sales
                MetricCard(
                    title = if (isBengali) "আজকের বিক্রি" else "Today's Sales",
                    amount = "৳${todaySales.toInt()}",
                    subtitle = "${dailyOrders.size} ${if (isBengali) "টি অর্ডার" else "orders"}",
                    icon = Icons.Default.Today,
                    containerColor = StoreGreenContainer,
                    iconTint = StoreGreenDark,
                    modifier = Modifier.weight(1f)
                )

                // Monthly Sales
                MetricCard(
                    title = if (isBengali) "চলতি মাসের বিক্রি" else "Monthly Sales",
                    amount = "৳${monthlySales.toInt()}",
                    subtitle = "${monthlyOrders.size} ${if (isBengali) "টি অর্ডার" else "orders"}",
                    icon = Icons.Default.CalendarMonth,
                    containerColor = StoreGoldContainer,
                    iconTint = StoreOnGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Total Revenue
                MetricCard(
                    title = if (isBengali) "মোট রাজস্ব (আয়)" else "Total Revenue",
                    amount = "৳${totalRevenue.toInt()}",
                    subtitle = if (isBengali) "ডুপ্লিকেট প্রতিরোধকৃত" else "Deduplicated",
                    icon = Icons.Default.AccountBalanceWallet,
                    containerColor = Color(0xFFE8F5E9),
                    iconTint = StoreGreenPrimary,
                    modifier = Modifier.weight(1f)
                )

                // Net Profit
                MetricCard(
                    title = if (isBengali) "নিট মুনাফা" else "Net Profit",
                    amount = "৳${netProfit.toInt()}",
                    subtitle = "Rev - COGS - Exp",
                    icon = Icons.Default.TrendingUp,
                    containerColor = if (netProfit >= 0) Color(0xFFDCEDC8) else Color(0xFFFFCDD2),
                    iconTint = if (netProfit >= 0) StoreGreenDark else Color(0xFFC62828),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Operating Expenses
                MetricCard(
                    title = if (isBengali) "দোকানের খরচ" else "Store Expenses",
                    amount = "৳${totalExpensesAmount.toInt()}",
                    subtitle = "${expenses.size} ${if (isBengali) "টি এন্ট্রি" else "entries"}",
                    icon = Icons.Default.MoneyOff,
                    containerColor = Color(0xFFFFF3E0),
                    iconTint = Color(0xFFE65100),
                    modifier = Modifier.weight(1f)
                )

                // Inventory & Order Alerts
                MetricCard(
                    title = if (isBengali) "অর্ডার ও স্টক সতর্কবার্তা" else "Orders & Stock Alerts",
                    amount = "$pendingOrdersCount ${if (isBengali) "অপেক্ষমান" else "Pending"}",
                    subtitle = "$lowStockCount ${if (isBengali) "পণ্য স্টক কম" else "Low stock items"}",
                    icon = Icons.Default.WarningAmber,
                    containerColor = if (lowStockCount > 0 || pendingOrdersCount > 0) Color(0xFFFFFDE7) else Color(0xFFF1F8E9),
                    iconTint = if (lowStockCount > 0) Color(0xFFF57F17) else StoreGreenPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Tools & Sample Seeder
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (isBengali) "স্টোর ব্যবস্থাপনা টুলস" else "Management Tools",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StoreGreenDark
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onNavigateToTab(5) }, // PDF Report
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = StoreGreenPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBengali) "PDF রিপোর্ট" else "PDF Report", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                onSeedCatalog()
                                showSeedSuccessDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).testTag("seed_sample_catalog_button")
                        ) {
                            Icon(Icons.Default.CloudSync, contentDescription = null, tint = StoreGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBengali) "স্যাম্পল ক্যাটালগ" else "Seed Products", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showSeedSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSeedSuccessDialog = false },
            title = { Text(if (isBengali) "ক্যাটালগ সিড সম্পন্ন" else "Catalog Seeded") },
            text = {
                Text(
                    if (isBengali)
                        "নিত্যপ্রয়োজনীয় চাল, ডাল, তেল, চিনি, লবণ, আলু, পেঁয়াজ, দুধ ইত্যাদি পণ্য সফলভাবে ডাটাবেজে যুক্ত হয়েছে।"
                    else
                        "Sample Bangladeshi groceries (Miniket Rice, Soybean Oil, Masoor Dal, Salt, Sugar, Milk, etc.) have been loaded into Firestore."
                )
            },
            confirmButton = {
                Button(onClick = { showSeedSuccessDialog = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    amount: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF263238)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = amount,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = StoreGreenDark
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color(0xFF546E7A)
            )
        }
    }
}
