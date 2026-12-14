package com.example.ui.admin

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
fun AdminReportsScreen(
    orders: List<CustomerOrder>,
    products: List<Product>,
    expenses: List<StoreExpense>,
    isBengali: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf("monthly") } // "daily", "monthly", "all"

    val todayStr = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }
    val thisMonthStr = remember { SimpleDateFormat("yyyyMM", Locale.US).format(Date()) }

    // Unique non-cancelled orders to prevent duplicate sales
    val filteredOrders = remember(orders, selectedPeriod) {
        val unique = orders.distinctBy { it.id.ifBlank { it.orderNumber } }.filter { it.orderStatus != "cancelled" }
        when (selectedPeriod) {
            "daily" -> unique.filter { o ->
                o.createdAt?.let { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(it.seconds * 1000)) == todayStr } == true
            }
            "monthly" -> unique.filter { o ->
                o.createdAt?.let { SimpleDateFormat("yyyyMM", Locale.US).format(Date(it.seconds * 1000)) == thisMonthStr } == true
            }
            else -> unique
        }
    }

    val totalSales = remember(filteredOrders) { filteredOrders.sumOf { it.totalAmount } }
    val totalCogs = remember(filteredOrders) {
        filteredOrders.sumOf { order ->
            order.items.sumOf { item ->
                val qty = (item["quantity"] as? Number)?.toDouble() ?: 0.0
                val cost = (item["purchasePrice"] as? Number)?.toDouble() ?: 0.0
                qty * cost
            }
        }
    }
    val grossProfit = totalSales - totalCogs
    val totalExpenses = remember(expenses) { expenses.sumOf { it.amount } }
    val netProfit = grossProfit - totalExpenses

    // Top selling items aggregation
    val itemSalesSummary = remember(filteredOrders) {
        val map = mutableMapOf<String, Pair<Int, Double>>() // Name to (Qty, TotalAmount)
        filteredOrders.forEach { order ->
            order.items.forEach { item ->
                val name = item["productNameBn"] as? String ?: item["productNameEn"] as? String ?: "Item"
                val qty = (item["quantity"] as? Number)?.toInt() ?: 1
                val amount = (item["total"] as? Number)?.toDouble() ?: 0.0
                val current = map[name] ?: (0 to 0.0)
                map[name] = (current.first + qty) to (current.second + amount)
            }
        }
        map.toList().sortedByDescending { it.second.second }.take(8)
    }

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
            Column {
                Text(
                    text = if (isBengali) "হিসাব ও বিক্রয় রিপোর্ট (PDF)" else "Financial & Sales Reports (PDF)",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = StoreGreenDark
                )
                Text(
                    text = if (isBengali) "ডুপ্লিকেট মুক্ত স্বয়ংক্রিয় প্রফিট ক্যালকুলেশন" else "Deduplicated Realtime Profit & Loss Statement",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Button(
                onClick = {
                    printStoreReport(
                        context = context,
                        period = selectedPeriod,
                        totalSales = totalSales,
                        totalCogs = totalCogs,
                        grossProfit = grossProfit,
                        totalExpenses = totalExpenses,
                        netProfit = netProfit,
                        orderCount = filteredOrders.size,
                        topItems = itemSalesSummary
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("print_pdf_report_button")
            ) {
                Icon(Icons.Default.Print, contentDescription = null, tint = StoreGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBengali) "প্রিন্ট / PDF" else "Print / PDF", fontSize = 12.sp)
            }
        }

        // Period filter chips
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedPeriod == "daily",
                onClick = { selectedPeriod = "daily" },
                label = { Text(if (isBengali) "আজকের দিন" else "Today (Daily)") }
            )
            FilterChip(
                selected = selectedPeriod == "monthly",
                onClick = { selectedPeriod = "monthly" },
                label = { Text(if (isBengali) "চলতি মাস" else "This Month") }
            )
            FilterChip(
                selected = selectedPeriod == "all",
                onClick = { selectedPeriod = "all" },
                label = { Text(if (isBengali) "সর্বমোট" else "All Time") }
            )
        }

        // Report Preview Sheet Card
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Store Header
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "DISCOUNT STORE (ডিসকাউন্ট স্টোর)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = StoreGreenDark
                            )
                            Text(
                                text = "Grocery & Departmental Supermarket",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = "Mirpur-10, Dhaka-1216, Bangladesh | Phone: 01712-345678",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "স্টেটমেন্ট সময়কাল: ${
                                    when (selectedPeriod) {
                                        "daily" -> "Daily Sales (আজকের তারিখ)"
                                        "monthly" -> "Monthly Sales (চলতি মাস)"
                                        else -> "All-time (সর্বমোট)"
                                    }
                                }",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StoreGreenPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(14.dp))

                        // Accounting Rows
                        AccountingRow(
                            label = if (isBengali) "মোট বিক্রয় আয় (Gross Sales Revenue)" else "Gross Sales Revenue",
                            amount = "৳${totalSales.toInt()}",
                            isBold = true,
                            amountColor = StoreGreenDark
                        )
                        AccountingRow(
                            label = if (isBengali) "(-) বিক্রিত পণ্যের ক্রয়মূল্য (COGS)" else "(-) Cost of Goods Sold (COGS)",
                            amount = "৳${totalCogs.toInt()}",
                            isBold = false,
                            amountColor = Color(0xFF555555)
                        )
                        Divider(modifier = Modifier.padding(vertical = 6.dp))
                        AccountingRow(
                            label = if (isBengali) "গ্রস প্রফিট / মোট ব্যবসায়িক লাভ" else "Gross Profit",
                            amount = "৳${grossProfit.toInt()}",
                            isBold = true,
                            amountColor = StoreSuccessGreen
                        )
                        AccountingRow(
                            label = if (isBengali) "(-) দোকান পরিচালনা ব্যয় (Expenses)" else "(-) Operating Expenses",
                            amount = "৳${totalExpenses.toInt()}",
                            isBold = false,
                            amountColor = Color(0xFFC62828)
                        )
                        Divider(modifier = Modifier.padding(vertical = 6.dp), color = StoreGreenPrimary, thickness = 1.5.dp)
                        AccountingRow(
                            label = if (isBengali) "নিট মুনাফা / নেট লাভ (Net Profit)" else "Net Operating Profit",
                            amount = "৳${netProfit.toInt()}",
                            isBold = true,
                            amountColor = if (netProfit >= 0) StoreGreenDark else Color(0xFFC62828),
                            isHighlight = true
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isBengali) "সর্বাধিক বিক্রীত মুদি পণ্যসমূহ (Top Selling Items):" else "Top Selling Grocery Items:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = StoreGreenDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (itemSalesSummary.isEmpty()) {
                            Text(
                                text = if (isBengali) "এই সময়কালে কোন পণ্য বিক্রি হয়নি" else "No items sold during this period",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        } else {
                            itemSalesSummary.forEachIndexed { idx, (name, stats) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${idx + 1}. $name (${stats.first} ইউনিট)",
                                        fontSize = 12.sp,
                                        color = StoreTextPrimary
                                    )
                                    Text(
                                        text = "৳${stats.second.toInt()}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StoreGreenPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountingRow(
    label: String,
    amount: String,
    isBold: Boolean,
    amountColor: Color,
    isHighlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = if (isHighlight) 14.sp else 13.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = StoreTextPrimary
        )
        Text(
            text = amount,
            fontSize = if (isHighlight) 16.sp else 14.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            color = amountColor
        )
    }
}

// Android PrintManager integration for generating PDF reports
private fun printStoreReport(
    context: Context,
    period: String,
    totalSales: Double,
    totalCogs: Double,
    grossProfit: Double,
    totalExpenses: Double,
    netProfit: Double,
    orderCount: Int,
    topItems: List<Pair<String, Pair<Int, Double>>>
) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return

    val itemsHtml = buildString {
        topItems.forEachIndexed { index, pair ->
            append("<tr><td>${index + 1}</td><td>${pair.first}</td><td>${pair.second.first}</td><td>৳${pair.second.second.toInt()}</td></tr>")
        }
    }

    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <title>Discount Store Financial Report</title>
            <style>
                body { font-family: sans-serif; margin: 30px; color: #1B241C; }
                .header { text-align: center; border-bottom: 2px solid #0F5132; padding-bottom: 15px; margin-bottom: 20px; }
                .store-title { font-size: 24px; font-weight: bold; color: #0F5132; }
                .store-sub { font-size: 13px; color: #555; }
                .period { font-size: 14px; font-weight: bold; margin-top: 8px; color: #D4AF37; }
                table { width: 100%; border-collapse: collapse; margin-top: 15px; }
                th, td { border: 1px solid #ddd; padding: 8px 12px; text-align: left; }
                th { background-color: #F0F4F0; color: #0F5132; }
                .financial-table td:last-child { text-align: right; font-weight: bold; }
                .highlight-row { background-color: #E8F5E9; font-size: 16px; font-weight: bold; color: #0F5132; }
                .footer { margin-top: 30px; text-align: center; font-size: 11px; color: #777; border-top: 1px solid #eee; padding-top: 10px; }
            </style>
        </head>
        <body>
            <div class="header">
                <div class="store-title">DISCOUNT STORE (ডিসকাউন্ট স্টোর)</div>
                <div class="store-sub">Grocery & Supermarket Management | Mirpur-10, Dhaka-1216, Bangladesh</div>
                <div class="period">Financial Statement & Sales Performance (${period.uppercase()})</div>
            </div>

            <h3>Financial Overview (BDT ৳)</h3>
            <table class="financial-table">
                <tr><td>Gross Sales Revenue (Deduplicated)</td><td>৳${totalSales.toInt()}</td></tr>
                <tr><td>Total Orders Completed</td><td>$orderCount</td></tr>
                <tr><td>Cost of Goods Sold (COGS)</td><td>৳${totalCogs.toInt()}</td></tr>
                <tr><td>Gross Profit Margin</td><td>৳${grossProfit.toInt()}</td></tr>
                <tr><td>Total Store Operating Expenses</td><td>৳${totalExpenses.toInt()}</td></tr>
                <tr class="highlight-row"><td>NET OPERATING PROFIT</td><td>৳${netProfit.toInt()}</td></tr>
            </table>

            <h3 style="margin-top: 25px;">Top Selling Products</h3>
            <table>
                <thead>
                    <tr><th>#</th><th>Product Name</th><th>Units Sold</th><th>Total Revenue (BDT)</th></tr>
                </thead>
                <tbody>
                    $itemsHtml
                </tbody>
            </table>

            <div class="footer">
                Report generated via Discount Store Android App • All sales numbers deduplicated
            </div>
        </body>
        </html>
    """.trimIndent()

    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false

        override fun onPageFinished(view: WebView?, url: String?) {
            val printAdapter = webView.createPrintDocumentAdapter("DiscountStore_Report_${System.currentTimeMillis()}")
            val jobName = "Discount Store Report"
            printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, htmlContent, "text/html", "utf-8", null)
}
