package com.example.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val role: String = "customer", // "customer" or "admin"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ProductCategory(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val icon: String = "store",
    val sortOrder: Int = 0,
    val isActive: Boolean = true
)

@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val discountPrice: Double = 0.0,
    val unit: String = "kg", // "kg", "liter", "pack", "pcs", "gm"
    val stockQuantity: Double = 0.0,
    val minStockAlert: Double = 5.0,
    val imageUrl: String = "",
    val description: String = "",
    val isAvailable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    // Effective price customer pays
    val effectivePrice: Double
        get() = if (discountPrice > 0.0 && discountPrice < sellingPrice) discountPrice else sellingPrice

    val discountAmount: Double
        get() = if (discountPrice > 0.0 && discountPrice < sellingPrice) (sellingPrice - discountPrice) else 0.0

    val discountPercent: Int
        get() = if (sellingPrice > 0 && discountPrice > 0.0 && discountPrice < sellingPrice) {
            (((sellingPrice - discountPrice) / sellingPrice) * 100).toInt()
        } else 0
}

@IgnoreExtraProperties
data class CartItem(
    val product: Product = Product(),
    val quantity: Int = 1
) {
    val totalCost: Double
        get() = product.effectivePrice * quantity
}

@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val productNameEn: String = "",
    val productNameBn: String = "",
    val quantity: Int = 1,
    val unit: String = "kg",
    val unitPrice: Double = 0.0,
    val purchasePrice: Double = 0.0,
    val total: Double = 0.0
)

@IgnoreExtraProperties
data class CustomerOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val deliveryType: String = "home_delivery", // "home_delivery" or "store_pickup"
    val shippingAddress: String = "",
    val division: String = "Dhaka",
    val district: String = "Dhaka",
    val paymentMethod: String = "cod", // "cod", "bkash_manual", "nagad_manual", "online_gateway"
    val paymentStatus: String = "pending", // "pending", "verified", "failed"
    val transactionId: String = "",
    val orderStatus: String = "pending", // "pending", "processing", "shipped", "delivered", "cancelled"
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val company: String = "",
    val address: String = "",
    val email: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PurchaseLog(
    @DocumentId val id: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val productId: String = "",
    val productName: String = "",
    val quantity: Double = 0.0,
    val unitCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val invoiceNumber: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StoreExpense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "utilities", // "rent", "utilities", "salary", "transport", "packaging", "other"
    val amount: Double = 0.0,
    val notes: String = "",
    val date: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StoreSettings(
    @DocumentId val id: String = "general",
    val storeName: String = "Discount Store",
    val phone: String = "01712-345678",
    val address: String = "Mirpur-10, Dhaka-1216, Bangladesh",
    val currency: String = "BDT",
    val isGatewayEnabled: Boolean = false,
    val deliveryFeeHome: Double = 50.0,
    val minOrderAmount: Double = 200.0,
    val bKashMerchantNumber: String = "01712-345678",
    val nagadMerchantNumber: String = "01912-345678",
    val noticeBn: String = "অননুমোদিত মার্চেন্ট ক্রেডেনশিয়াল কনফিগার না হওয়া পর্যন্ত স্বয়ংক্রিয় গেটওয়ে নিষ্ক্রিয় রয়েছে। অনুগ্রহ করে ক্যাশ অন ডেলিভারি অথবা বিকাশ/নগদ ম্যানুয়াল ব্যবহার করুন।",
    val noticeEn: String = "Automatic payment gateway is disabled until authorized merchant credentials are configured. Please use Cash on Delivery or Manual bKash/Nagad."
)
