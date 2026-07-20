package com.theoslms.app

import com.theoslms.app.core.business.FinancialCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class FinancialCalculatorTest {
    @Test fun appliesDiscount() {
        assertEquals(8000, FinancialCalculator.applyPercentageDiscount(10000, 20))
    }

    @Test fun calculatesInstallmentWithoutInterest() {
        assertEquals(3334, FinancialCalculator.installmentValue(10000, 3, 0.0))
    }

    @Test fun calculatesPlatformFee() {
        assertEquals(500, FinancialCalculator.platformFee(10000, 5.0))
    }
}
