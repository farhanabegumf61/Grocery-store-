package com.example.data

import android.content.Context
import com.example.R
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import kotlin.coroutines.cancellation.CancellationException

class StoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    fun getCurrentUserId(): String? = auth.currentUser?.uid
    fun getCurrentUserEmail(): String? = auth.currentUser?.email
    fun getCurrentUserName(): String? = auth.currentUser?.displayName

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    companion object {
        const val OWNER_EMAIL = "mahosanhabib894@gmail.com"

        fun isOwnerEmail(email: String?): Boolean {
            return email != null && email.trim().equals(OWNER_EMAIL, ignoreCase = true)
        }
    }

    val isSuperAdmin: Boolean
        get() = isOwnerEmail(auth.currentUser?.email)

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (isOwnerEmail(user.email)) return true
        val uid = user.uid
        return try {
            val doc = db.collection("admins").document(uid).get().await()
            doc.exists()
        } catch (e: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(): UserProfile {
        val uid = requireUserId()
        val email = auth.currentUser?.email.orEmpty()
        val name = auth.currentUser?.displayName.orEmpty()
        val userDocRef = db.collection("users").document(uid)

        try {
            val snapshot = userDocRef.get().await()
            if (snapshot.exists()) {
                val profile = snapshot.toObject(UserProfile::class.java)
                if (profile != null) return profile
            }

            // Create new customer profile
            val initialRole = if (isSuperAdmin) "admin" else "customer"
            val newProfile = UserProfile(
                userId = uid,
                email = email,
                displayName = name,
                role = initialRole
            )

            val payload = mapOf(
                "userId" to uid,
                "email" to email,
                "displayName" to name,
                "phone" to "",
                "role" to "customer", // Rules enforce role == 'customer' on client creation
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDocRef.set(payload).await()
            return newProfile
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocRef.path)
            return UserProfile(userId = uid, email = email, displayName = name)
        }
    }

    // Categories
    fun observeCategories(): Flow<List<ProductCategory>> {
        return db.collection("categories")
            .snapshots()
            .map { snap -> snap.toObjects(ProductCategory::class.java).sortedBy { it.sortOrder } }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, "categories")
                emit(emptyList())
            }
    }

    // Products
    fun observeProducts(): Flow<List<Product>> {
        return db.collection("products")
            .snapshots()
            .map { snap -> snap.toObjects(Product::class.java) }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, "products")
                emit(emptyList())
            }
    }

    suspend fun saveProduct(product: Product): Result<String> {
        val path = "products"
        return try {
            val docRef = if (product.id.isNotBlank()) {
                db.collection(path).document(product.id)
            } else {
                db.collection(path).document()
            }

            val data = mutableMapOf<String, Any>(
                "nameEn" to product.nameEn,
                "nameBn" to product.nameBn,
                "categoryId" to product.categoryId,
                "categoryName" to product.categoryName,
                "purchasePrice" to product.purchasePrice,
                "sellingPrice" to product.sellingPrice,
                "discountPrice" to product.discountPrice,
                "unit" to product.unit,
                "stockQuantity" to product.stockQuantity,
                "minStockAlert" to product.minStockAlert,
                "imageUrl" to product.imageUrl,
                "description" to product.description,
                "isAvailable" to product.isAvailable,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (product.id.isBlank()) {
                data["createdAt"] = FieldValue.serverTimestamp()
            }

            docRef.set(data).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Orders
    fun observeCustomerOrders(): Flow<List<CustomerOrder>> {
        val uid = requireUserId()
        return db.collection("orders")
            .whereEqualTo("customerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CustomerOrder::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, "orders")
                emit(emptyList())
            }
    }

    fun observeAllOrders(): Flow<List<CustomerOrder>> {
        return db.collection("orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(CustomerOrder::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, "orders")
                emit(emptyList())
            }
    }

    suspend fun createOrder(
        cartItems: List<CartItem>,
        deliveryType: String,
        shippingAddress: String,
        division: String,
        district: String,
        customerName: String,
        customerPhone: String,
        paymentMethod: String,
        transactionId: String,
        notes: String
    ): Result<String> {
        val uid = requireUserId()
        val orderDocRef = db.collection("orders").document()

        val subtotal = cartItems.sumOf { it.totalCost }
        val deliveryFee = if (deliveryType == "home_delivery") 50.0 else 0.0
        val totalAmount = subtotal + deliveryFee
        val randomNum = (1000..9999).random()
        val orderNumber = "DS-${SimpleDateFormat("yyMMdd", Locale.US).format(Date())}-$randomNum"

        val itemsPayload = cartItems.map { item ->
            mapOf(
                "productId" to item.product.id,
                "productNameEn" to item.product.nameEn,
                "productNameBn" to item.product.nameBn,
                "quantity" to item.quantity,
                "unit" to item.product.unit,
                "unitPrice" to item.product.effectivePrice,
                "purchasePrice" to item.product.purchasePrice,
                "total" to item.totalCost
            )
        }

        val payload = mapOf(
            "orderNumber" to orderNumber,
            "customerId" to uid,
            "customerName" to customerName.ifBlank { auth.currentUser?.displayName.orEmpty() },
            "customerPhone" to customerPhone,
            "items" to itemsPayload,
            "subtotal" to subtotal,
            "deliveryFee" to deliveryFee,
            "discount" to 0.0,
            "totalAmount" to totalAmount,
            "deliveryType" to deliveryType,
            "shippingAddress" to shippingAddress,
            "division" to division,
            "district" to district,
            "paymentMethod" to paymentMethod,
            "paymentStatus" to if (paymentMethod == "cod") "pending" else if (transactionId.isNotBlank()) "pending" else "pending",
            "transactionId" to transactionId,
            "orderStatus" to "pending",
            "notes" to notes,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            orderDocRef.set(payload).await()
            // Stock decrement in catalog (if allowed by rules/admin)
            try {
                for (item in cartItems) {
                    if (item.product.id.isNotBlank()) {
                        val pRef = db.collection("products").document(item.product.id)
                        pRef.update("stockQuantity", FieldValue.increment(-item.quantity.toDouble())).await()
                    }
                }
            } catch (stockEx: Exception) {
                // Non-admin customers cannot write directly to products collection
            }
            Result.success(orderNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders/${orderDocRef.id}")
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: String, paymentStatus: String? = null): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val updates = mutableMapOf<String, Any>(
                "orderStatus" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (paymentStatus != null) {
                updates["paymentStatus"] = paymentStatus
            }
            db.collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomerTransactionId(orderId: String, transactionId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            db.collection("orders").document(orderId).update(
                mapOf(
                    "transactionId" to transactionId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Suppliers
    fun observeSuppliers(): Flow<List<Supplier>> {
        return db.collection("suppliers")
            .snapshots()
            .map { snap -> snap.toObjects(Supplier::class.java) }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, "suppliers")
                emit(emptyList())
            }
    }

    suspend fun saveSupplier(supplier: Supplier): Result<Unit> {
        return try {
            val docRef = if (supplier.id.isNotBlank()) db.collection("suppliers").document(supplier.id) else db.collection("suppliers").document()
            val data = mapOf(
                "name" to supplier.name,
                "phone" to supplier.phone,
                "company" to supplier.company,
                "address" to supplier.address,
                "email" to supplier.email,
                "notes" to supplier.notes,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "suppliers")
            Result.failure(e)
        }
    }

    // Purchase Logs / Incoming Stock
    fun observePurchaseLogs(): Flow<List<PurchaseLog>> {
        return db.collection("purchase_logs")
            .snapshots()
            .map { snap -> snap.toObjects(PurchaseLog::class.java).sortedByDescending { it.createdAt?.seconds ?: 0L } }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, "purchase_logs")
                emit(emptyList())
            }
    }

    suspend fun recordIncomingStock(
        supplierId: String,
        supplierName: String,
        productId: String,
        productName: String,
        quantity: Double,
        unitCost: Double,
        invoiceNumber: String,
        notes: String
    ): Result<Unit> {
        return try {
            val totalCost = quantity * unitCost
            val logRef = db.collection("purchase_logs").document()
            val data = mapOf(
                "supplierId" to supplierId,
                "supplierName" to supplierName,
                "productId" to productId,
                "productName" to productName,
                "quantity" to quantity,
                "unitCost" to unitCost,
                "totalCost" to totalCost,
                "invoiceNumber" to invoiceNumber,
                "notes" to notes,
                "createdAt" to FieldValue.serverTimestamp()
            )
            logRef.set(data).await()

            // Update product stock and purchase price in catalog
            if (productId.isNotBlank()) {
                val prodRef = db.collection("products").document(productId)
                prodRef.update(
                    mapOf(
                        "stockQuantity" to FieldValue.increment(quantity),
                        "purchasePrice" to unitCost,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "purchase_logs")
            Result.failure(e)
        }
    }

    // Expenses
    fun observeExpenses(): Flow<List<StoreExpense>> {
        return db.collection("expenses")
            .snapshots()
            .map { snap -> snap.toObjects(StoreExpense::class.java).sortedByDescending { it.createdAt?.seconds ?: 0L } }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.LIST, "expenses")
                emit(emptyList())
            }
    }

    suspend fun saveExpense(expense: StoreExpense): Result<Unit> {
        return try {
            val docRef = if (expense.id.isNotBlank()) db.collection("expenses").document(expense.id) else db.collection("expenses").document()
            val data = mapOf(
                "title" to expense.title,
                "category" to expense.category,
                "amount" to expense.amount,
                "notes" to expense.notes,
                "date" to expense.date.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) },
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "expenses")
            Result.failure(e)
        }
    }

    // Store Settings
    fun observeStoreSettings(): Flow<StoreSettings> {
        return db.collection("store_settings").document("general")
            .snapshots()
            .map { snap -> snap.toObject(StoreSettings::class.java) ?: StoreSettings() }
            .catch { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.GET, "store_settings/general")
                emit(StoreSettings())
            }
    }

    suspend fun seedSampleCatalog(): Result<Unit> {
        return try {
            // Seed Categories
            val categories = listOf(
                ProductCategory(id = "cat_staples", nameEn = "Rice, Dal & Flour", nameBn = "চাল, ডাল ও আটা", icon = "rice", sortOrder = 1),
                ProductCategory(id = "cat_oil", nameEn = "Oil & Ghee", nameBn = "তেল ও ঘি", icon = "oil", sortOrder = 2),
                ProductCategory(id = "cat_spices", nameEn = "Spices & Cooking", nameBn = "মশলা ও রান্নার উপাদান", icon = "spice", sortOrder = 3),
                ProductCategory(id = "cat_dairy", nameEn = "Dairy & Eggs", nameBn = "দুধ ও ডিম", icon = "dairy", sortOrder = 4),
                ProductCategory(id = "cat_veggies", nameEn = "Fresh Vegetables", nameBn = "তাজা শাকসবজি", icon = "veggie", sortOrder = 5),
                ProductCategory(id = "cat_beverages", nameEn = "Tea & Beverages", nameBn = "চা ও পানীয়", icon = "tea", sortOrder = 6),
                ProductCategory(id = "cat_cleaning", nameEn = "Cleaning & Household", nameBn = "ঘর পরিষ্কারের সামগ্রী", icon = "clean", sortOrder = 7)
            )

            for (cat in categories) {
                db.collection("categories").document(cat.id).set(cat).await()
            }

            // Seed Sample Grocery Products in BDT with realistic prices and discounts
            val sampleProducts = listOf(
                Product(
                    id = "prod_miniket_rice",
                    nameEn = "Miniket Rice Premium",
                    nameBn = "মিনিকেট চাল প্রিমিয়াম",
                    categoryId = "cat_staples",
                    categoryName = "Rice, Dal & Flour",
                    purchasePrice = 72.0,
                    sellingPrice = 85.0,
                    discountPrice = 79.0,
                    unit = "kg",
                    stockQuantity = 250.0,
                    minStockAlert = 20.0,
                    imageUrl = "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=500&q=80",
                    description = "Freshly milled premium quality Miniket rice. High grain purity."
                ),
                Product(
                    id = "prod_rupchanda_oil",
                    nameEn = "Rupchanda Fortified Soybean Oil",
                    nameBn = "রূপচাঁদা সয়াবিন তেল",
                    categoryId = "cat_oil",
                    categoryName = "Oil & Ghee",
                    purchasePrice = 780.0,
                    sellingPrice = 875.0,
                    discountPrice = 840.0,
                    unit = "5 liter",
                    stockQuantity = 40.0,
                    minStockAlert = 5.0,
                    imageUrl = "https://images.unsplash.com/photo-1474979266404-7eaacbcd87c5?w=500&q=80",
                    description = "Vitamin A enriched premium soybean cooking oil."
                ),
                Product(
                    id = "prod_masoor_dal",
                    nameEn = "Deshi Masoor Dal (Red Lentil)",
                    nameBn = "দেশি মসুর ডাল",
                    categoryId = "cat_staples",
                    categoryName = "Rice, Dal & Flour",
                    purchasePrice = 115.0,
                    sellingPrice = 145.0,
                    discountPrice = 135.0,
                    unit = "kg",
                    stockQuantity = 120.0,
                    minStockAlert = 15.0,
                    imageUrl = "https://images.unsplash.com/photo-1515543237350-b3eea1ec8082?w=500&q=80",
                    description = "Pure deshi red lentils, clean and high in protein."
                ),
                Product(
                    id = "prod_potato_deshi",
                    nameEn = "Fresh Deshi Potatoes",
                    nameBn = "গোল আলু (দেশি)",
                    categoryId = "cat_veggies",
                    categoryName = "Fresh Vegetables",
                    purchasePrice = 30.0,
                    sellingPrice = 45.0,
                    discountPrice = 38.0,
                    unit = "kg",
                    stockQuantity = 300.0,
                    minStockAlert = 30.0,
                    imageUrl = "https://images.unsplash.com/photo-1518977676601-b53f82aba655?w=500&q=80",
                    description = "Fresh farm potatoes, medium size, pesticide-free."
                ),
                Product(
                    id = "prod_onion_local",
                    nameEn = "Deshi Red Onions",
                    nameBn = "দেশি পেঁয়াজ",
                    categoryId = "cat_veggies",
                    categoryName = "Fresh Vegetables",
                    purchasePrice = 85.0,
                    sellingPrice = 110.0,
                    discountPrice = 98.0,
                    unit = "kg",
                    stockQuantity = 180.0,
                    minStockAlert = 20.0,
                    imageUrl = "https://images.unsplash.com/photo-1618512496248-a07fe83aa8cb?w=500&q=80",
                    description = "Handpicked spicy deshi red onions from Pabna."
                ),
                Product(
                    id = "prod_aarong_milk",
                    nameEn = "Aarong Dairy Liquid Milk",
                    nameBn = "আড়ং ডেইরি তরল দুধ",
                    categoryId = "cat_dairy",
                    categoryName = "Dairy & Eggs",
                    purchasePrice = 80.0,
                    sellingPrice = 95.0,
                    discountPrice = 90.0,
                    unit = "1 liter",
                    stockQuantity = 60.0,
                    minStockAlert = 10.0,
                    imageUrl = "https://images.unsplash.com/photo-1550583724-b2692b85b150?w=500&q=80",
                    description = "Pasteurized full cream liquid cow milk."
                ),
                Product(
                    id = "prod_farm_eggs",
                    nameEn = "Farm Fresh Brown Eggs (Dozen)",
                    nameBn = "ফার্মের লাল ডিম (১ ডজন)",
                    categoryId = "cat_dairy",
                    categoryName = "Dairy & Eggs",
                    purchasePrice = 135.0,
                    sellingPrice = 160.0,
                    discountPrice = 150.0,
                    unit = "12 pcs",
                    stockQuantity = 80.0,
                    minStockAlert = 12.0,
                    imageUrl = "https://images.unsplash.com/photo-1506976785307-8732e854ad03?w=500&q=80",
                    description = "Fresh grade-A chicken eggs packed with protein."
                ),
                Product(
                    id = "prod_ispahani_tea",
                    nameEn = "Ispahani Mirzapore Best Leaf Tea",
                    nameBn = "ইস্পাহানি মির্জাপুর চা",
                    categoryId = "cat_beverages",
                    categoryName = "Tea & Beverages",
                    purchasePrice = 210.0,
                    sellingPrice = 245.0,
                    discountPrice = 230.0,
                    unit = "400 gm",
                    stockQuantity = 50.0,
                    minStockAlert = 8.0,
                    imageUrl = "https://images.unsplash.com/photo-1576092768241-dec231879fc3?w=500&q=80",
                    description = "Renowned blend of fresh tea leaves from Sylhet gardens."
                ),
                Product(
                    id = "prod_sugar_deshi",
                    nameEn = "Fresh Deshi Refined White Sugar",
                    nameBn = "তাজা সাদা চিনি",
                    categoryId = "cat_staples",
                    categoryName = "Rice, Dal & Flour",
                    purchasePrice = 125.0,
                    sellingPrice = 145.0,
                    discountPrice = 138.0,
                    unit = "kg",
                    stockQuantity = 100.0,
                    minStockAlert = 15.0,
                    imageUrl = "https://images.unsplash.com/photo-1581441363689-1f3c3c414635?w=500&q=80",
                    description = "Pure crystal white cane sugar for tea and confectionery."
                ),
                Product(
                    id = "prod_aci_salt",
                    nameEn = "ACI Pure Vacuum Evaporated Iodized Salt",
                    nameBn = "এসিআই পিওর আয়োডিনযুক্ত লবণ",
                    categoryId = "cat_spices",
                    categoryName = "Spices & Cooking",
                    purchasePrice = 32.0,
                    sellingPrice = 42.0,
                    discountPrice = 38.0,
                    unit = "kg",
                    stockQuantity = 150.0,
                    minStockAlert = 20.0,
                    imageUrl = "https://images.unsplash.com/photo-1518110903419-75f80d5084a9?w=500&q=80",
                    description = "Crystal white vacuum evaporated iodized table salt."
                )
            )

            for (p in sampleProducts) {
                val data = mapOf(
                    "nameEn" to p.nameEn,
                    "nameBn" to p.nameBn,
                    "categoryId" to p.categoryId,
                    "categoryName" to p.categoryName,
                    "purchasePrice" to p.purchasePrice,
                    "sellingPrice" to p.sellingPrice,
                    "discountPrice" to p.discountPrice,
                    "unit" to p.unit,
                    "stockQuantity" to p.stockQuantity,
                    "minStockAlert" to p.minStockAlert,
                    "imageUrl" to p.imageUrl,
                    "description" to p.description,
                    "isAvailable" to p.isAvailable,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("products").document(p.id).set(data).await()
            }

            // Seed sample supplier
            val supplier = Supplier(
                id = "sup_dhaka_agro",
                name = "Kazi Aminul Islam",
                phone = "01819-223344",
                company = "Dhaka Agro Wholesale",
                address = "Karwan Bazar, Dhaka",
                email = "aminul@dhakaagro.com",
                notes = "Primary distributor for Rice, Dal & Edible Oil"
            )
            val supData = mapOf(
                "name" to supplier.name,
                "phone" to supplier.phone,
                "company" to supplier.company,
                "address" to supplier.address,
                "email" to supplier.email,
                "notes" to supplier.notes,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("suppliers").document(supplier.id).set(supData).await()

            // Initialize store settings
            val settings = StoreSettings()
            db.collection("store_settings").document("general").set(settings).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products/seed")
            Result.failure(e)
        }
    }
}
