package com.example.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.StoreRepository
import com.example.model.*
import com.example.ui.admin.*
import com.example.ui.components.StoreTopBar
import com.example.ui.components.signOutUser
import com.example.ui.customer.*
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun MainApp(
    repository: StoreRepository,
    onSignOutSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isBengali by remember { mutableStateOf(true) } // Default Bengali UI as requested
    var isAdminMode by remember { mutableStateOf(false) }
    var hasAdminAccess by remember { mutableStateOf(repository.isSuperAdmin) }

    // Reactively listen to auth state changes to reliably detect owner/admin
    DisposableEffect(repository) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            if (user != null && StoreRepository.isOwnerEmail(user.email)) {
                hasAdminAccess = true
            } else if (user != null) {
                coroutineScope.launch {
                    hasAdminAccess = repository.checkIsAdmin()
                    if (!hasAdminAccess && isAdminMode) {
                        isAdminMode = false
                    }
                }
            } else {
                hasAdminAccess = false
                isAdminMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    // Check admin role from Firestore / SuperAdmin email
    LaunchedEffect(Unit) {
        val isOwner = repository.isSuperAdmin
        hasAdminAccess = if (isOwner) true else repository.checkIsAdmin()
        if (!hasAdminAccess && isAdminMode) {
            isAdminMode = false
        }
        repository.ensureUserProfile()
    }

    // Realtime data observations
    val categories by repository.observeCategories().collectAsState(initial = emptyList())
    val products by repository.observeProducts().collectAsState(initial = emptyList())
    val customerOrders by repository.observeCustomerOrders().collectAsState(initial = emptyList())
    val allOrders by if (hasAdminAccess) repository.observeAllOrders().collectAsState(initial = emptyList()) else remember { mutableStateOf(emptyList()) }
    val suppliers by if (hasAdminAccess) repository.observeSuppliers().collectAsState(initial = emptyList()) else remember { mutableStateOf(emptyList()) }
    val purchaseLogs by if (hasAdminAccess) repository.observePurchaseLogs().collectAsState(initial = emptyList()) else remember { mutableStateOf(emptyList()) }
    val expenses by if (hasAdminAccess) repository.observeExpenses().collectAsState(initial = emptyList()) else remember { mutableStateOf(emptyList()) }

    // Customer Cart State: Map of ProductId -> CartItem
    val cart = remember { mutableStateMapOf<String, CartItem>() }
    val cartCount = remember(cart.values.toList()) { cart.values.sumOf { it.quantity } }

    // Navigation Tabs
    var customerTab by remember { mutableStateOf(0) } // 0: Home, 1: Cart, 2: Orders
    var adminTab by remember { mutableStateOf(0) }    // 0: Dash, 1: Products, 2: Orders, 3: Stock/Suppliers, 4: Expenses, 5: Reports

    var isSubmittingOrder by remember { mutableStateOf(false) }

    // Handle Android system back button
    BackHandler(enabled = customerTab != 0 || (isAdminMode && adminTab != 0)) {
        if (isAdminMode) {
            if (adminTab != 0) adminTab = 0 else isAdminMode = false
        } else {
            customerTab = 0
        }
    }

    Scaffold(
        topBar = {
            StoreTopBar(
                title = if (isBengali) "ডিসকাউন্ট স্টোর" else "Discount Store",
                isBengali = isBengali,
                onToggleLanguage = { isBengali = !isBengali },
                isAdminMode = isAdminMode,
                onToggleAdminMode = {
                    if (hasAdminAccess) {
                        isAdminMode = !isAdminMode
                    } else {
                        Toast.makeText(context, if (isBengali) "অ্যাডমিন অ্যাক্সেস নেই" else "Admin access restricted", Toast.LENGTH_SHORT).show()
                    }
                },
                hasAdminAccess = hasAdminAccess,
                cartItemCount = cartCount,
                onCartClicked = {
                    customerTab = 1
                    isAdminMode = false
                },
                onSignOutClicked = {
                    isAdminMode = false
                    hasAdminAccess = false
                    signOutUser(
                        context = context,
                        credentialManager = CredentialManager.create(context),
                        onSignOutComplete = onSignOutSuccess,
                        scope = coroutineScope
                    )
                }
            )
        },
        bottomBar = {
            if (isAdminMode) {
                // Admin navigation bar
                NavigationBar(
                    containerColor = StoreGreenDark,
                    contentColor = Color.White
                ) {
                    NavigationBarItem(
                        selected = adminTab == 0,
                        onClick = { adminTab = 0 },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                        label = { Text(if (isBengali) "ড্যাশবোর্ড" else "Dashboard", fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGold,
                            selectedTextColor = StoreGold,
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f)
                        )
                    )
                    NavigationBarItem(
                        selected = adminTab == 1,
                        onClick = { adminTab = 1 },
                        icon = { Icon(Icons.Default.Inventory, contentDescription = "Products") },
                        label = { Text(if (isBengali) "পণ্য" else "Products", fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGold,
                            selectedTextColor = StoreGold,
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f)
                        )
                    )
                    NavigationBarItem(
                        selected = adminTab == 2,
                        onClick = { adminTab = 2 },
                        icon = { Icon(Icons.Default.ListAlt, contentDescription = "Orders") },
                        label = { Text(if (isBengali) "অর্ডার" else "Orders", fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGold,
                            selectedTextColor = StoreGold,
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f)
                        )
                    )
                    NavigationBarItem(
                        selected = adminTab == 3,
                        onClick = { adminTab = 3 },
                        icon = { Icon(Icons.Default.Warehouse, contentDescription = "Stock") },
                        label = { Text(if (isBengali) "স্টক" else "Stock", fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGold,
                            selectedTextColor = StoreGold,
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f)
                        )
                    )
                    NavigationBarItem(
                        selected = adminTab == 4,
                        onClick = { adminTab = 4 },
                        icon = { Icon(Icons.Default.AccountBalance, contentDescription = "Expenses") },
                        label = { Text(if (isBengali) "খরচ" else "Expenses", fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGold,
                            selectedTextColor = StoreGold,
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f)
                        )
                    )
                    NavigationBarItem(
                        selected = adminTab == 5,
                        onClick = { adminTab = 5 },
                        icon = { Icon(Icons.Default.PictureAsPdf, contentDescription = "Reports") },
                        label = { Text(if (isBengali) "রিপোর্ট" else "Report", fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGold,
                            selectedTextColor = StoreGold,
                            unselectedIconColor = Color.White.copy(alpha = 0.7f),
                            unselectedTextColor = Color.White.copy(alpha = 0.7f)
                        )
                    )
                }
            } else {
                // Customer navigation bar
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = customerTab == 0,
                        onClick = { customerTab = 0 },
                        icon = { Icon(Icons.Default.Storefront, contentDescription = "Home") },
                        label = { Text(if (isBengali) "বাজার" else "Shop", fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGreenContainer,
                            selectedTextColor = StoreGreenPrimary
                        )
                    )
                    NavigationBarItem(
                        selected = customerTab == 1,
                        onClick = { customerTab = 1 },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge(containerColor = StoreGold, contentColor = StoreGreenDark) {
                                            Text(cartCount.toString(), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
                            }
                        },
                        label = { Text(if (isBengali) "ব্যাগ / চেকআউট" else "Cart", fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGreenContainer,
                            selectedTextColor = StoreGreenPrimary
                        )
                    )
                    NavigationBarItem(
                        selected = customerTab == 2,
                        onClick = { customerTab = 2 },
                        icon = {
                            BadgedBox(
                                badge = {
                                    val activeOrders = customerOrders.count { it.orderStatus in listOf("pending", "processing", "shipped") }
                                    if (activeOrders > 0) {
                                        Badge(containerColor = StoreGreenPrimary, contentColor = Color.White) {
                                            Text(activeOrders.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = "Orders")
                            }
                        },
                        label = { Text(if (isBengali) "অর্ডার ট্র্যাকিং" else "Orders", fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StoreGreenDark,
                            indicatorColor = StoreGreenContainer,
                            selectedTextColor = StoreGreenPrimary
                        )
                    )
                }
            }
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isAdminMode) {
                // Admin Panels
                when (adminTab) {
                    0 -> AdminDashboardScreen(
                        orders = allOrders,
                        products = products,
                        expenses = expenses,
                        isBengali = isBengali,
                        onNavigateToTab = { adminTab = it },
                        onSeedCatalog = {
                            coroutineScope.launch {
                                repository.seedSampleCatalog()
                            }
                        }
                    )
                    1 -> AdminProductsScreen(
                        products = products,
                        categories = categories,
                        isBengali = isBengali,
                        onSaveProduct = { prod ->
                            coroutineScope.launch {
                                repository.saveProduct(prod)
                            }
                        },
                        onDeleteProduct = { pid ->
                            coroutineScope.launch {
                                repository.deleteProduct(pid)
                            }
                        }
                    )
                    2 -> AdminOrdersScreen(
                        orders = allOrders,
                        isBengali = isBengali,
                        onUpdateOrderStatus = { oid, status, paymentStatus ->
                            coroutineScope.launch {
                                repository.updateOrderStatus(oid, status, paymentStatus)
                            }
                        }
                    )
                    3 -> AdminStockAndSuppliersScreen(
                        products = products,
                        suppliers = suppliers,
                        purchaseLogs = purchaseLogs,
                        isBengali = isBengali,
                        onRecordIncomingStock = { supId, supName, prodId, prodName, qty, cost, inv, notes ->
                            coroutineScope.launch {
                                repository.recordIncomingStock(supId, supName, prodId, prodName, qty, cost, inv, notes)
                            }
                        },
                        onSaveSupplier = { sup ->
                            coroutineScope.launch {
                                repository.saveSupplier(sup)
                            }
                        }
                    )
                    4 -> AdminExpensesScreen(
                        expenses = expenses,
                        isBengali = isBengali,
                        onAddExpense = { exp ->
                            coroutineScope.launch {
                                repository.saveExpense(exp)
                            }
                        }
                    )
                    5 -> AdminReportsScreen(
                        orders = allOrders,
                        products = products,
                        expenses = expenses,
                        isBengali = isBengali
                    )
                }
            } else {
                // Customer Panels
                when (customerTab) {
                    0 -> CustomerHomeScreen(
                        products = products,
                        categories = categories,
                        cart = cart,
                        isBengali = isBengali,
                        hasAdminAccess = hasAdminAccess,
                        onOpenAdminPanel = {
                            if (hasAdminAccess) {
                                isAdminMode = true
                            }
                        },
                        onAddToCart = { prod ->
                            val current = cart[prod.id]?.quantity ?: 0
                            cart[prod.id] = CartItem(product = prod, quantity = current + 1)
                        },
                        onRemoveFromCart = { prod ->
                            val current = cart[prod.id]?.quantity ?: 0
                            if (current <= 1) {
                                cart.remove(prod.id)
                            } else {
                                cart[prod.id] = CartItem(product = prod, quantity = current - 1)
                            }
                        },
                        onViewCart = { customerTab = 1 }
                    )

                    1 -> CartAndCheckoutScreen(
                        cart = cart,
                        isBengali = isBengali,
                        onAddToCart = { prod ->
                            val current = cart[prod.id]?.quantity ?: 0
                            cart[prod.id] = CartItem(product = prod, quantity = current + 1)
                        },
                        onRemoveFromCart = { prod ->
                            val current = cart[prod.id]?.quantity ?: 0
                            if (current <= 1) {
                                cart.remove(prod.id)
                            } else {
                                cart[prod.id] = CartItem(product = prod, quantity = current - 1)
                            }
                        },
                        onClearCart = { cart.clear() },
                        onBackToShopping = { customerTab = 0 },
                        onPlaceOrder = { delType, addr, div, dist, name, phone, pMethod, trxId, notes ->
                            isSubmittingOrder = true
                            coroutineScope.launch {
                                val result = repository.createOrder(
                                    cartItems = cart.values.toList(),
                                    deliveryType = delType,
                                    shippingAddress = addr,
                                    division = div,
                                    district = dist,
                                    customerName = name,
                                    customerPhone = phone,
                                    paymentMethod = pMethod,
                                    transactionId = trxId,
                                    notes = notes
                                )
                                isSubmittingOrder = false
                                if (result.isSuccess) {
                                    val orderNo = result.getOrThrow()
                                    cart.clear()
                                    Toast.makeText(
                                        context,
                                        if (isBengali) "অর্ডার #${orderNo} সফলভাবে গৃহীত হয়েছে!" else "Order #${orderNo} placed successfully!",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    customerTab = 2 // Move to order tracking tab
                                } else {
                                    val err = result.exceptionOrNull()?.localizedMessage ?: "Failed to place order"
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        isSubmitting = isSubmittingOrder
                    )

                    2 -> OrderTrackingScreen(
                        orders = customerOrders,
                        isBengali = isBengali,
                        onUpdateTrxId = { orderId, trxId ->
                            coroutineScope.launch {
                                repository.updateCustomerTransactionId(orderId, trxId)
                                Toast.makeText(context, if (isBengali) "TrxID আপডেট হয়েছে" else "TrxID updated", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onBackToShopping = { customerTab = 0 }
                    )
                }
            }
        }
    }
}
