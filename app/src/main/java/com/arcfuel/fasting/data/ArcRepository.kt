package com.arcfuel.fasting.data

import com.arcfuel.fasting.domain.FastSession
import com.arcfuel.fasting.domain.Macros
import com.arcfuel.fasting.domain.NutritionCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Food(
    val id: Long,
    val name: String,
    val per100g: Macros,
)

data class DiaryEntry(
    val id: Long,
    val foodName: String,
    val grams: Double,
    val per100g: Macros,
    val loggedAtMillis: Long,
) {
    val macros: Macros get() = NutritionCalculator.forGrams(per100g, grams)
}

class ArcRepository(
    private val foodDao: FoodDao,
    private val foodLogDao: FoodLogDao,
    private val fastDao: FastDao,
    val goalsStore: GoalsStore,
) {

    fun observeFoods(): Flow<List<Food>> =
        foodDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveFood(id: Long?, name: String, per100g: Macros) {
        val entity = FoodEntity(
            id = id ?: 0,
            name = name,
            caloriesPer100g = per100g.calories,
            proteinPer100g = per100g.protein,
            carbsPer100g = per100g.carbs,
            fatPer100g = per100g.fat,
        )
        if (id == null) foodDao.insert(entity) else foodDao.update(entity)
    }

    suspend fun deleteFood(food: Food) {
        foodDao.delete(
            FoodEntity(
                id = food.id,
                name = food.name,
                caloriesPer100g = food.per100g.calories,
                proteinPer100g = food.per100g.protein,
                carbsPer100g = food.per100g.carbs,
                fatPer100g = food.per100g.fat,
            ),
        )
    }

    fun observeDiary(epochDay: Long): Flow<List<DiaryEntry>> =
        foodLogDao.observeDay(epochDay).map { list -> list.map { it.toDomain() } }

    suspend fun logFood(epochDay: Long, food: Food, grams: Double, nowMillis: Long) {
        foodLogDao.insert(
            FoodLogEntity(
                epochDay = epochDay,
                foodName = food.name,
                grams = grams,
                caloriesPer100g = food.per100g.calories,
                proteinPer100g = food.per100g.protein,
                carbsPer100g = food.per100g.carbs,
                fatPer100g = food.per100g.fat,
                loggedAtMillis = nowMillis,
            ),
        )
    }

    suspend fun deleteDiaryEntry(id: Long) = foodLogDao.deleteById(id)

    fun observeFasts(): Flow<List<FastSession>> =
        fastDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeActiveFast(): Flow<FastSession?> =
        fastDao.observeActive().map { it?.toDomain() }

    suspend fun startFast(targetHours: Int, nowMillis: Long) {
        fastDao.insert(FastEntity(startedAtMillis = nowMillis, endedAtMillis = null, targetHours = targetHours))
    }

    suspend fun endFast(sessionId: Long, nowMillis: Long) = fastDao.markEnded(sessionId, nowMillis)

    private fun FoodEntity.toDomain() = Food(
        id = id,
        name = name,
        per100g = Macros(caloriesPer100g, proteinPer100g, carbsPer100g, fatPer100g),
    )

    private fun FoodLogEntity.toDomain() = DiaryEntry(
        id = id,
        foodName = foodName,
        grams = grams,
        per100g = Macros(caloriesPer100g, proteinPer100g, carbsPer100g, fatPer100g),
        loggedAtMillis = loggedAtMillis,
    )

    private fun FastEntity.toDomain() = FastSession(
        id = id,
        startedAtMillis = startedAtMillis,
        endedAtMillis = endedAtMillis,
        targetHours = targetHours,
    )
}
