package com.arcfuel.fasting.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NutritionCalculatorTest {

    private val rice = Macros(calories = 130.0, protein = 2.7, carbs = 28.0, fat = 0.3)

    @Test
    fun `forGrams scales per-100g values to the amount eaten`() {
        val result = NutritionCalculator.forGrams(rice, grams = 150.0)

        assertEquals(195.0, result.calories, 0.0001)
        assertEquals(4.05, result.protein, 0.0001)
        assertEquals(42.0, result.carbs, 0.0001)
        assertEquals(0.45, result.fat, 0.0001)
    }

    @Test
    fun `forGrams returns zero for zero grams`() {
        assertEquals(Macros.ZERO, NutritionCalculator.forGrams(rice, grams = 0.0))
    }

    @Test
    fun `forGrams rejects negative grams`() {
        assertThrows(IllegalArgumentException::class.java) {
            NutritionCalculator.forGrams(rice, grams = -1.0)
        }
    }

    @Test
    fun `atwaterCalories uses 4, 4 and 9 kcal per gram`() {
        assertEquals(4 * 10.0 + 4 * 20.0 + 9 * 5.0, NutritionCalculator.atwaterCalories(10.0, 20.0, 5.0), 0.0001)
    }

    @Test
    fun `total sums every item and is zero for an empty list`() {
        val total = NutritionCalculator.total(listOf(rice, rice))

        assertEquals(260.0, total.calories, 0.0001)
        assertEquals(Macros.ZERO, NutritionCalculator.total(emptyList()))
    }
}
