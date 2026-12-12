package com.arcfuel.fasting.domain

/** Parses user-entered text for foods and amounts. Returns null whenever the input is unusable. */
object NutritionInputParser {

    private const val MAX_MACRO_GRAMS_PER_100G = 100.0

    data class ParsedFood(val name: String, val per100g: Macros)

    /**
     * Calories are optional: when left blank they are estimated from the macros
     * using the Atwater factors. Macros are grams per 100g and must sum to at most 100g.
     */
    fun parseFood(
        name: String,
        caloriesText: String,
        proteinText: String,
        carbsText: String,
        fatText: String,
    ): ParsedFood? {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return null

        val protein = parseNonNegative(proteinText) ?: return null
        val carbs = parseNonNegative(carbsText) ?: return null
        val fat = parseNonNegative(fatText) ?: return null
        if (protein + carbs + fat > MAX_MACRO_GRAMS_PER_100G) return null

        val calories = if (caloriesText.isBlank()) {
            NutritionCalculator.atwaterCalories(protein, carbs, fat)
        } else {
            parseNonNegative(caloriesText) ?: return null
        }

        return ParsedFood(trimmedName, Macros(calories, protein, carbs, fat))
    }

    /** Grams must be a positive number. */
    fun parseGrams(text: String): Double? = parseNonNegative(text)?.takeIf { it > 0.0 }

    /** Accepts decimals with either '.' or ','. Returns null for blank, negative, or non-finite values. */
    fun parseNonNegative(text: String): Double? {
        val normalized = text.trim().replace(',', '.')
        if (normalized.isEmpty()) return null
        val value = normalized.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() && it >= 0.0 }
    }
}
