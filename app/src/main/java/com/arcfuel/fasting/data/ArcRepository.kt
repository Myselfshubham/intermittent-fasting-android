package com.arcfuel.fasting.data

import com.arcfuel.fasting.domain.FastSession
import com.arcfuel.fasting.domain.Macros
import com.arcfuel.fasting.domain.NutritionCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class ImportSummary(val foods: Int, val diary: Int, val fasts: Int) {
    val total: Int get() = foods + diary + fasts
}

data class Food(
    val id: Long,
    val name: String,
    val per100g: Macros,
)

data class DiaryEntry(
    val id: Long,
    val epochDay: Long,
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

    fun observeAllDiary(): Flow<List<DiaryEntry>> =
        foodLogDao.observeAll().map { list -> list.map { it.toDomain() } }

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

    suspend fun startFast(targetHours: Int, startedAtMillis: Long): Long =
        fastDao.insert(FastEntity(startedAtMillis = startedAtMillis, endedAtMillis = null, targetHours = targetHours))

    suspend fun endFast(sessionId: Long, endedAtMillis: Long) = fastDao.markEnded(sessionId, endedAtMillis)

    suspend fun updateFastTimes(sessionId: Long, startedAtMillis: Long, endedAtMillis: Long?) =
        fastDao.updateTimes(sessionId, startedAtMillis, endedAtMillis)

    suspend fun exportBackup(nowMillis: Long): ArcBackup = ArcBackup(
        exportedAtMillis = nowMillis,
        foods = foodDao.getAll().map {
            BackupFood(it.name, Macros(it.caloriesPer100g, it.proteinPer100g, it.carbsPer100g, it.fatPer100g))
        },
        diary = foodLogDao.getAll().map {
            BackupDiaryEntry(
                epochDay = it.epochDay,
                foodName = it.foodName,
                grams = it.grams,
                per100g = Macros(it.caloriesPer100g, it.proteinPer100g, it.carbsPer100g, it.fatPer100g),
                loggedAtMillis = it.loggedAtMillis,
            )
        },
        fasts = fastDao.getAll().map {
            BackupFast(it.startedAtMillis, it.endedAtMillis, it.targetHours)
        },
        goals = goalsStore.goals.first(),
        selectedFastHours = goalsStore.selectedFastHours.first(),
    )

    /**
     * Merges a backup into the local data. Records already present are skipped, so importing
     * the same file twice does not duplicate anything.
     */
    suspend fun importBackup(backup: ArcBackup): ImportSummary {
        val existingFoods = foodDao.getAll()
        val knownFoodNames = existingFoods.map { normalizeName(it.name) }.toMutableSet()
        var foodsAdded = 0
        backup.foods.forEach { food ->
            if (knownFoodNames.add(normalizeName(food.name))) {
                foodDao.insert(
                    FoodEntity(
                        name = food.name.trim(),
                        caloriesPer100g = food.per100g.calories,
                        proteinPer100g = food.per100g.protein,
                        carbsPer100g = food.per100g.carbs,
                        fatPer100g = food.per100g.fat,
                    ),
                )
                foodsAdded++
            }
        }

        val knownLogKeys = foodLogDao.getAll()
            .map { DiaryKey(it.epochDay, it.foodName, it.grams, it.loggedAtMillis) }
            .toMutableSet()
        var diaryAdded = 0
        backup.diary.forEach { entry ->
            if (knownLogKeys.add(DiaryKey(entry.epochDay, entry.foodName, entry.grams, entry.loggedAtMillis))) {
                foodLogDao.insert(
                    FoodLogEntity(
                        epochDay = entry.epochDay,
                        foodName = entry.foodName,
                        grams = entry.grams,
                        caloriesPer100g = entry.per100g.calories,
                        proteinPer100g = entry.per100g.protein,
                        carbsPer100g = entry.per100g.carbs,
                        fatPer100g = entry.per100g.fat,
                        loggedAtMillis = entry.loggedAtMillis,
                    ),
                )
                diaryAdded++
            }
        }

        val localFasts = fastDao.getAll()
        val knownStarts = localFasts.map { it.startedAtMillis }.toMutableSet()
        var hasActiveFast = localFasts.any { it.endedAtMillis == null }
        var fastsAdded = 0
        backup.fasts.forEach { fast ->
            // Only one fast can run at a time, so an unfinished imported fast is dropped if one is already running.
            val conflictsWithActive = fast.endedAtMillis == null && hasActiveFast
            if (!conflictsWithActive && knownStarts.add(fast.startedAtMillis)) {
                fastDao.insert(FastEntity(startedAtMillis = fast.startedAtMillis, endedAtMillis = fast.endedAtMillis, targetHours = fast.targetHours))
                if (fast.endedAtMillis == null) hasActiveFast = true
                fastsAdded++
            }
        }

        backup.goals?.let { goalsStore.saveGoals(it) }
        backup.selectedFastHours?.let { goalsStore.saveSelectedFastHours(it) }

        return ImportSummary(foods = foodsAdded, diary = diaryAdded, fasts = fastsAdded)
    }

    private fun normalizeName(name: String): String = name.trim().lowercase()

    private data class DiaryKey(val epochDay: Long, val foodName: String, val grams: Double, val loggedAtMillis: Long)

    private fun FoodEntity.toDomain() = Food(
        id = id,
        name = name,
        per100g = Macros(caloriesPer100g, proteinPer100g, carbsPer100g, fatPer100g),
    )

    private fun FoodLogEntity.toDomain() = DiaryEntry(
        id = id,
        epochDay = epochDay,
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
