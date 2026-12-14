package com.example.ui

import com.example.data.StoreRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreOwnerAccessLogicTest {

    @Test
    fun ownerEmail_isCorrectlyConfigured() {
        assertEquals("mahosanhabib894@gmail.com", StoreRepository.OWNER_EMAIL)
    }

    @Test
    fun isOwnerEmail_matchesExactAuthorizedOwnerEmail() {
        assertTrue(StoreRepository.isOwnerEmail("mahosanhabib894@gmail.com"))
    }

    @Test
    fun isOwnerEmail_isCaseInsensitiveAndHandlesWhitespace() {
        assertTrue(StoreRepository.isOwnerEmail("MAHOSANHABIB894@GMAIL.COM"))
        assertTrue(StoreRepository.isOwnerEmail("  mahosanhabib894@gmail.com  "))
        assertTrue(StoreRepository.isOwnerEmail("MahosanHabib894@gmail.com"))
    }

    @Test
    fun isOwnerEmail_rejectsRegularCustomersAndNull() {
        assertFalse(StoreRepository.isOwnerEmail("customer@discountstore.com"))
        assertFalse(StoreRepository.isOwnerEmail("admin@discountstore.com"))
        assertFalse(StoreRepository.isOwnerEmail("other@gmail.com"))
        assertFalse(StoreRepository.isOwnerEmail(null))
        assertFalse(StoreRepository.isOwnerEmail(""))
        assertFalse(StoreRepository.isOwnerEmail("   "))
    }
}
