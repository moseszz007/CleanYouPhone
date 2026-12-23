package com.gathin.phonehome

import com.gathin.phonehome.ui.dashboard.CalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun basicOperations() {
        assertEquals(7.0, CalculatorEngine.evaluate("3+4"))
        assertEquals(-1.0, CalculatorEngine.evaluate("3-4"))
        assertEquals(12.0, CalculatorEngine.evaluate("3*4"))
        assertEquals(2.5, CalculatorEngine.evaluate("10/4"))
    }

    @Test
    fun precedenceAndDecimals() {
        assertEquals(14.0, CalculatorEngine.evaluate("2+3*4"))
        assertEquals(20.0, CalculatorEngine.evaluate("(2+3)*4"))
        assertEquals(0.5, CalculatorEngine.evaluate("50%"))
        assertEquals(-6.0, CalculatorEngine.evaluate("-2*3"))
        assertEquals(3.75, CalculatorEngine.evaluate("1.5+2.25"))
    }

    @Test
    fun invalidExpressions() {
        assertNull(CalculatorEngine.evaluate(""))
        assertNull(CalculatorEngine.evaluate("2+"))
        assertNull(CalculatorEngine.evaluate("abc"))
        assertNull(CalculatorEngine.evaluate("1/0"))
    }

    @Test
    fun formatting() {
        assertEquals("4", CalculatorEngine.format(4.0))
        assertEquals("0.5", CalculatorEngine.format(0.5))
        assertEquals("0", CalculatorEngine.format(-0.0))
        assertEquals("2.33333333", CalculatorEngine.format(7.0 / 3.0))
    }
}
