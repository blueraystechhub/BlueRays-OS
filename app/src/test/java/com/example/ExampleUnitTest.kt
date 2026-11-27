package com.example

import com.example.domain.CurrencyEngine
import com.example.domain.GradingEngine
import com.example.domain.ReferenceCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun multiCurrencyEngine_supportsMinimumGlobalCurrenciesAndConversions() {
        val codes = CurrencyEngine.supportedCurrencies.map { it.code }.toSet()
        val required = setOf(
            "NGN", "USD", "GBP", "EUR", "CAD", "AUD", "ZAR",
            "GHS", "KES", "AED", "SAR", "CHF", "JPY", "CNY", "INR"
        )
        assertTrue(codes.containsAll(required))

        val ngnToNgn = CurrencyEngine.convert(1000.0, "NGN", "NGN")
        assertEquals(1000.0, ngnToNgn, 0.001)

        val usdToNgn = CurrencyEngine.convert(100.0, "USD", "NGN")
        assertTrue(usdToNgn > 100000.0)
        assertTrue(CurrencyEngine.format(500.0, "USD").startsWith("$"))
        assertTrue(CurrencyEngine.format(500.0, "GBP").startsWith("£"))
    }

    @Test
    fun gradingEngine_evaluatesWaecIgcseAndGpaAccurately() {
        val waecA1 = GradingEngine.evaluate(88.0, "Nigerian WAEC / SSS")
        assertEquals("A1", waecA1.grade)
        assertEquals("Excellent", waecA1.remark)

        val waecFail = GradingEngine.evaluate(32.0, "Nigerian WAEC / SSS")
        assertEquals("F9", waecFail.grade)

        val igcseStar = GradingEngine.evaluate(92.0, "International IGCSE")
        assertEquals("A*", igcseStar.grade)

        val gpa = GradingEngine.evaluate(91.0, "US GPA (4.0 Scale)")
        assertEquals("4.0 (A)", gpa.grade)
    }

    @Test
    fun referenceCatalog_coversNigeria36StatesPlusFct() {
        assertEquals(37, ReferenceCatalog.nigerianStatesWithSampleLgas.size)
        assertTrue(ReferenceCatalog.nigerianStatesWithSampleLgas.containsKey("Lagos"))
        assertTrue(ReferenceCatalog.nigerianStatesWithSampleLgas.containsKey("FCT Abuja"))
    }
}
