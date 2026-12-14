package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GoogleSignInButton
import com.example.ui.theme.*

@Composable
fun AuthScreen(
    isBengali: Boolean,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(StoreGreenDark, StoreGreenPrimary, StoreBackground)
                )
            )
    ) {
        // Language switcher in top right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 40.dp, end = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            AssistChip(
                onClick = onToggleLanguage,
                label = {
                    Text(
                        text = if (isBengali) "English" else "বাংলা",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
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
                )
            )
        }

        // Center card with login
        Card(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.9f)
                .testTag("auth_screen_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Store Icon
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(StoreGreenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBasket,
                        contentDescription = "Store",
                        tint = StoreGreenPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Discount Store",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = StoreGreenDark
                )

                Text(
                    text = if (isBengali) "ডিসকাউন্ট স্টোর" else "Grocery & Supermarket",
                    fontSize = 14.sp,
                    color = StoreGold,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isBengali)
                        "সাশ্রয়ী মূল্যে নিত্যপ্রয়োজনীয় বাজার, সরাসরি হোম ডেলিভারি ও দ্রুত অর্ডার ট্র্যাকিং"
                    else
                        "Fresh groceries in BDT with genuine discounts, cash on delivery, and bKash/Nagad verification",
                    fontSize = 12.sp,
                    color = StoreTextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Error message banner if any
                errorMessage?.let { error ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Interactive Google Sign-In Button
                GoogleSignInButton(
                    isBengali = isBengali,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = { errorMsg -> errorMessage = errorMsg }
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Security notice
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Secure",
                        tint = StoreGreenPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBengali) "নিরাপদ ক্লাউড ফায়ারবেস অথেন্টিকেশন" else "Secured by Firebase Authentication",
                        fontSize = 11.sp,
                        color = StoreTextSecondary
                    )
                }
            }
        }
    }
}
