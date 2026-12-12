package com.arcfuel.fasting.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NutritionInputParserTest {

    @Test
    fun `blank calories are estimated from macros with Atwater factors`() {
        val parsed = NutritionInputParser.parseFood("  Oats ", "", "10", "60", "5")

        assertEquals("Oats", parsed?.name)
        assertEquals(4 * 10.0 + 4 * 60.0 + 9 * 5.0, parsed?.per100g?.calories ?: -1.0, 0.0001)
    }

    @Test
    fun `comma decimals are accepted`() {
        val parsed = NutritionInputParser.parseFood("Milk", "42,5", "3,4", "5", "1,0")

        assertEquals(42.5, parsed?.per100g?.calories ?: -1.0, 0.0001)
        assertEquals(3.4, parsed?.per100g?.protein ?: -1.0, 0.0001)
    }

    @Test
    fun `macros adding to more than 100g are rejected`() {
        assertNull(NutritionInputParser.parseFood("Butter", "", "60", "50", "0"))
    }

    @Test
    fun `blank name and negative macros are rejected`() {
        assertNull(NutritionInputParser.parseFood("   ", "", "1", "1", "1"))
        assertNull(NutritionInputParser.parseFood("Egg", "", "-1", "1", "1"))
    }

    @Test
    fun `grams must be a positive number`() {
        assertEquals(150.0, NutritionInputParser.parseGrams("150"))
        assertNull(NutritionInputParser.parseGrams("0"))
        assertNull(NutritionInputParser.parseGrams("abc"))
    }
}
