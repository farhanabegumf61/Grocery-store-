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
import com.example.model.StoreExpense
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminExpensesScreen(
    expenses: List<StoreExpense>,
    isBengali: Boolean,
    onAddExpense: (StoreExpense) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val totalExpenseAmount = remember(expenses) { expenses.sumOf { it.amount } }

    val categoryMap = mapOf(
        "rent" to (if (isBengali) "দোকান ভাড়া" else "Shop Rent"),
        "utilities" to (if (isBengali) "বিদ্যুৎ ও ইউটিলিটি" else "Electricity & Utilities"),
        "salary" to (if (isBengali) "কর্মচারী বেতন" else "Staff Salary"),
        "transport" to (if (isBengali) "মালামাল পরিবহন" else "Transport"),
        "packaging" to (if (isBengali) "প্যাকেজিং ব্যাগ ও ফিতা" else "Packaging & Bags"),
        "other" to (if (isBengali) "অন্যান্য বিবিধ খরচ" else "Other Expenses")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isBengali) "দোকানের পরিচালনা ব্যয়" else "Operational Expenses",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = StoreGreenDark
                )
                Text(
                    text = "${if (isBengali) "মোট ব্যয়:" else "Total Expenses:"} ৳${totalExpenseAmount.toInt()}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFC62828)
                )
            }

            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("admin_add_expense_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = StoreGold)
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBengali) "+ খরচ লিখুন" else "+ Add Expense")
            }
        }

        if (expenses.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isBengali) "এখনো কোন খরচের রেকর্ড নেই" else "No expense records yet",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(expenses, key = { it.id }) { expense ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = expense.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = StoreTextPrimary
                                )
                                Text(
                                    text = "ক্যাটাগরি: ${categoryMap[expense.category] ?: expense.category} • তারিখ: ${expense.date}",
                                    fontSize = 11.sp,
                                    color = StoreTextSecondary
                                )
                                if (expense.notes.isNotBlank()) {
                                    Text(
                                        text = expense.notes,
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }

                            Text(
                                text = "৳${expense.amount.toInt()}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFFC62828)
                            )
                        }
                    }
                }
            }
        }
    }

    // Add Expense Dialog
    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("utilities") }
        var notes by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (isBengali) "নতুন ব্যয়ের এন্ট্রি" else "Add Expense") },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("খরচের বিবরণ (যেমন: বিদ্যুৎ বিল, ভ্যান ভাড়া)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("টাকার পরিমাণ (BDT ৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("খাত / ক্যাটাগরি:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    var catExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                        OutlinedTextField(
                            value = categoryMap[category] ?: category,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                            categoryMap.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        category = key
                                        catExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("তারিখ (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("নোট / রসিদ নং (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = amountStr.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amount > 0) {
                            onAddExpense(
                                StoreExpense(
                                    title = title,
                                    amount = amount,
                                    category = category,
                                    date = date,
                                    notes = notes
                                )
                            )
                        }
                        showAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StoreGreenPrimary)
                ) {
                    Text(if (isBengali) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(if (isBengali) "বাতিল" else "Cancel")
                }
            }
        )
    }
}
