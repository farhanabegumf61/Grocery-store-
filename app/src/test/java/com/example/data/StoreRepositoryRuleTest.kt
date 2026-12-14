package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.example.model.CartItem
import com.example.model.Product
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun observeProducts_authenticatedUser_succeeds() = runBlocking {
        signInTestUser(TEST_USER_EMAIL)
        val repository = StoreRepository(firestore)

        val products = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.observeProducts().first()
        }
        assertNotNull(products)
    }

    @Test
    fun createOrder_authenticatedUser_createsOrderDocument() = runBlocking {
        signInTestUser(TEST_USER_EMAIL)
        val repository = StoreRepository(firestore)

        val testProduct = Product(
            id = "test_item_1",
            nameEn = "Rice",
            nameBn = "চাল",
            sellingPrice = 70.0,
            unit = "kg",
            stockQuantity = 50.0
        )
        val cartItems = listOf(CartItem(product = testProduct, quantity = 2))

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.createOrder(
                cartItems = cartItems,
                deliveryType = "home_delivery",
                shippingAddress = "House 12, Road 4, Mirpur 10",
                division = "Dhaka",
                district = "Dhaka",
                customerName = "Habib Customer",
                customerPhone = "01700000000",
                paymentMethod = "cod",
                transactionId = "",
                notes = "Handle with care"
            )
        }
        assertTrue(result.isSuccess)
        val orderNumber = result.getOrThrow()
        assertTrue(orderNumber.startsWith("DS-"))
    }

    @Test
    fun observeCustomerOrders_unauthenticated_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repository = StoreRepository(firestore)

        var failed = false
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                repository.observeCustomerOrders().first()
            }
        } catch (e: Exception) {
            val firestoreException = e.unwrapFirestoreException()
            if (e is IllegalStateException || firestoreException?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                failed = true
            }
        }
        assertTrue("Expected failure when unauthenticated", failed)
    }

    @Test
    fun adminLogin_ownerEmail_hasAdminAccessAndCanSaveProduct() = runBlocking {
        signInTestUser(StoreRepository.OWNER_EMAIL)
        val repository = StoreRepository(firestore)

        assertTrue("Owner email must be detected as super admin", repository.isSuperAdmin)
        val isAdmin = withTimeout(DEFAULT_TIMEOUT_MS) { repository.checkIsAdmin() }
        assertTrue("checkIsAdmin() must return true for owner", isAdmin)

        val testProduct = Product(
            id = "prod_owner_test",
            nameEn = "Owner Test Rice",
            nameBn = "মালিক টেস্ট চাল",
            sellingPrice = 80.0,
            purchasePrice = 65.0,
            unit = "kg",
            stockQuantity = 100.0
        )
        val saveResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveProduct(testProduct) }
        assertTrue("Authorized admin owner must be able to save product", saveResult.isSuccess)
    }

    @Test
    fun adminLogin_ownerEmail_canSaveSupplierAndExpense() = runBlocking {
        signInTestUser(StoreRepository.OWNER_EMAIL)
        val repository = StoreRepository(firestore)

        val supplierResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveSupplier(
                com.example.model.Supplier(
                    id = "sup_test_owner",
                    name = "Test Wholesale",
                    phone = "01800000000",
                    company = "Owner Supplier Ltd"
                )
            )
        }
        assertTrue("Authorized owner can save supplier", supplierResult.isSuccess)

        val expenseResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveExpense(
                com.example.model.StoreExpense(
                    id = "exp_test_owner",
                    title = "Shop Electricity Bill",
                    category = "utility",
                    amount = 1200.0
                )
            )
        }
        assertTrue("Authorized owner can record expenses", expenseResult.isSuccess)
    }

    @Test
    fun customerLogin_regularEmail_lacksAdminAccessAndCannotSaveProduct() = runBlocking {
        signInTestUser(TEST_USER_EMAIL)
        val repository = StoreRepository(firestore)

        assertFalse("Regular customer email must not be super admin", repository.isSuperAdmin)
        val isAdmin = withTimeout(DEFAULT_TIMEOUT_MS) { repository.checkIsAdmin() }
        assertFalse("checkIsAdmin() must return false for regular customer", isAdmin)

        val testProduct = Product(
            id = "prod_unauthorized_test",
            nameEn = "Hacked Item",
            sellingPrice = 1.0,
            stockQuantity = 999.0
        )
        val saveResult = withTimeout(DEFAULT_TIMEOUT_MS) { repository.saveProduct(testProduct) }
        assertFalse("Regular customer must be rejected when attempting to save product", saveResult.isSuccess)

        val expenseResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveExpense(
                com.example.model.StoreExpense(
                    id = "exp_unauthorized",
                    title = "Customer Fake Expense",
                    amount = 500.0
                )
            )
        }
        assertFalse("Regular customer must be rejected from writing expenses", expenseResult.isSuccess)
    }

    @Test
    fun signedOutUser_lacksAdminAccessAndCannotWriteAdminData() = runBlocking {
        auth.signOut()
        val repository = StoreRepository(firestore)

        assertFalse("Signed-out user must not have super admin access", repository.isSuperAdmin)
        val isAdmin = repository.checkIsAdmin()
        assertFalse("checkIsAdmin() must return false for signed-out user", isAdmin)

        val testProduct = Product(
            id = "prod_unauthenticated_test",
            nameEn = "Anonymous Item",
            sellingPrice = 10.0
        )
        val saveResult = repository.saveProduct(testProduct)
        assertFalse("Signed-out user must not be able to save product", saveResult.isSuccess)

        val expenseResult = repository.saveExpense(
            com.example.model.StoreExpense(
                id = "exp_anon",
                title = "Anon Expense",
                amount = 100.0
            )
        )
        assertFalse("Signed-out user must not be able to save expense", expenseResult.isSuccess)
    }

    private companion object {
        const val TEST_USER_EMAIL = "customer@discountstore.com"
        const val DEFAULT_TIMEOUT_MS = 6000L
    }
}
