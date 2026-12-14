package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StoreGold
import com.example.ui.theme.StoreGreenDark
import com.example.ui.theme.StoreGreenPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreTopBar(
    title: String,
    isBengali: Boolean,
    onToggleLanguage: () -> Unit,
    isAdminMode: Boolean,
    onToggleAdminMode: () -> Unit,
    hasAdminAccess: Boolean,
    cartItemCount: Int = 0,
    onCartClicked: () -> Unit,
    onSignOutClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StoreGold)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isAdminMode) (if (isBengali) "অ্যাডমিন" else "ADMIN") else (if (isBengali) "কাস্টমার" else "SHOP"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = StoreGreenDark
                        )
                    }
                }
                Text(
                    text = if (isBengali) "সাশ্রয়ী মূল্যে নিত্যপ্রয়োজনীয় বাজার" else "Fresh Groceries at Best Prices (BDT ৳)",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        },
        actions = {
            // Language switch chip
            AssistChip(
                onClick = onToggleLanguage,
                label = {
                    Text(
                        text = if (isBengali) "English" else "বাংলা",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "Language",
                        tint = StoreGold,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = StoreGreenDark.copy(alpha = 0.6f)
                ),
                border = AssistChipDefaults.assistChipBorder(
                    enabled = true,
                    borderColor = StoreGold.copy(alpha = 0.8f)
                ),
                modifier = Modifier.testTag("toggle_language_button")
            )

            // Panel switcher (Customer <-> Admin) if allowed
            if (hasAdminAccess) {
                Button(
                    onClick = onToggleAdminMode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAdminMode) StoreGold else StoreGreenDark,
                        contentColor = if (isAdminMode) StoreGreenDark else StoreGold
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("toggle_admin_panel_button")
                ) {
                    Icon(
                        imageVector = if (isAdminMode) Icons.Default.Storefront else Icons.Default.AdminPanelSettings,
                        contentDescription = if (isAdminMode) "Go to Customer Shop" else "Go to Admin Panel",
                        tint = if (isAdminMode) StoreGreenDark else StoreGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isAdminMode) (if (isBengali) "শপ" else "Shop") else (if (isBengali) "অ্যাডমিন" else "Admin"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Cart icon with badge (only in customer mode)
            if (!isAdminMode) {
                IconButton(
                    onClick = onCartClicked,
                    modifier = Modifier.testTag("top_bar_cart_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (cartItemCount > 0) {
                                Badge(
                                    containerColor = StoreGold,
                                    contentColor = StoreGreenDark
                                ) {
                                    Text(
                                        text = cartItemCount.toString(),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "Cart",
                            tint = Color.White
                        )
                    }
                }
            }

            // Sign out button
            IconButton(
                onClick = onSignOutClicked,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Logout,
                    contentDescription = "Sign Out",
                    tint = Color.White.copy(alpha = 0.9f)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = StoreGreenPrimary,
            titleContentColor = Color.White
        ),
        modifier = modifier
    )
}
