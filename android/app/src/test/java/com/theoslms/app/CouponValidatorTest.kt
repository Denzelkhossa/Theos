package com.theoslms.app

import com.theoslms.app.core.business.CouponValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CouponValidatorTest {
    @Test fun demoCouponIsValidated() {
        val result = CouponValidator.validate("bereano20")
        assertTrue(result.valid)
        assertEquals(20, result.discountPercent)
    }

    @Test fun storedPercentageCouponHonorsExpiryAndUsage() {
        val now = 1_000L
        val valid = CouponValidator.validateStoredCoupon(true, now + 100, 2, 10, "PERCENTAGE", 15, now)
        assertTrue(valid.valid)
        assertEquals(15, valid.discountPercent)

        val expired = CouponValidator.validateStoredCoupon(true, now - 1, 0, 10, "PERCENTAGE", 15, now)
        assertFalse(expired.valid)
    }

    @Test fun storedFixedCouponReturnsCents() {
        val result = CouponValidator.validateStoredCoupon(true, Long.MAX_VALUE, 0, 10, "FIXED", 5_000, 1L)
        assertTrue(result.valid)
        assertEquals(5_000, result.discountCents)
    }
}
