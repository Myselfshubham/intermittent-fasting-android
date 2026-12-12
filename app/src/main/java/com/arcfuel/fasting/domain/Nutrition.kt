package com.arcfuel.fasting.domain

data class Macros(
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
) {
    operator fun plus(other: Macros): Macros = Macros(
        calories = calories + other.calories,
        protein = protein + other.protein,
        carbs = carbs + other.carbs,
        fat = fat + other.fat,
    )

    companion object {
        val ZERO = Macros(0.0, 0.0, 0.0, 0.0)
    }
}

object NutritionCalculator {

    private const val KCAL_PER_GRAM_PROTEIN = 4.0
    private const val KCAL_PER_GRAM_CARBS = 4.0
    private const val KCAL_PER_GRAM_FAT = 9.0

    /** Scales a per-100g nutrition profile to the amount eaten. */
    fun forGrams(per100g: Macros, grams: Double): Macros {
        require(grams >= 0) { "Grams must not be negative" }
        val factor = grams / 100.0
        return Macros(
            calories = per100g.calories * factor,
            protein = per100g.protein * factor,
            carbs = per100g.carbs * factor,
            fat = per100g.fat * factor,
        )
    }

    /** Estimates calories from macros using the Atwater factors (4/4/9 kcal per gram). */
    fun atwaterCalories(protein: Double, carbs: Double, fat: Double): Double =
        protein * KCAL_PER_GRAM_PROTEIN + carbs * KCAL_PER_GRAM_CARBS + fat * KCAL_PER_GRAM_FAT

    fun total(items: Collection<Macros>): Macros = items.fold(Macros.ZERO) { acc, item -> acc + item }
}
