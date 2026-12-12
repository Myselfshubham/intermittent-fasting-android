package com.arcfuel.fasting.data

import com.arcfuel.fasting.domain.Macros
import org.json.JSONArray
import org.json.JSONObject

data class BackupFood(val name: String, val per100g: Macros)

data class BackupDiaryEntry(
    val epochDay: Long,
    val foodName: String,
    val grams: Double,
    val per100g: Macros,
    val loggedAtMillis: Long,
)

data class BackupFast(val startedAtMillis: Long, val endedAtMillis: Long?, val targetHours: Int)

data class ArcBackup(
    val exportedAtMillis: Long,
    val foods: List<BackupFood>,
    val diary: List<BackupDiaryEntry>,
    val fasts: List<BackupFast>,
    val goals: DailyGoals?,
    val selectedFastHours: Int?,
)

/** Reads and writes the single-file JSON backup format. */
object BackupCodec {
    const val FORMAT = "arcfuel-backup"
    const val VERSION = 1

    fun encode(backup: ArcBackup): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("exportedAtMillis", backup.exportedAtMillis)
            .put("foods", JSONArray(backup.foods.map { food ->
                JSONObject().put("name", food.name).putMacros(food.per100g)
            }))
            .put("diary", JSONArray(backup.diary.map { entry ->
                JSONObject()
                    .put("epochDay", entry.epochDay)
                    .put("foodName", entry.foodName)
                    .put("grams", entry.grams)
                    .put("loggedAtMillis", entry.loggedAtMillis)
                    .putMacros(entry.per100g)
            }))
            .put("fasts", JSONArray(backup.fasts.map { fast ->
                JSONObject()
                    .put("startedAtMillis", fast.startedAtMillis)
                    .put("endedAtMillis", fast.endedAtMillis ?: JSONObject.NULL)
                    .put("targetHours", fast.targetHours)
            }))
        backup.goals?.let { goals ->
            root.put(
                "goals",
                JSONObject()
                    .put("calories", goals.calories)
                    .put("protein", goals.protein)
                    .put("carbs", goals.carbs)
                    .put("fat", goals.fat),
            )
        }
        backup.selectedFastHours?.let { root.put("selectedFastHours", it) }
        return root.toString(2)
    }

    /** Throws [IllegalArgumentException] or [org.json.JSONException] when the file is not a valid backup. */
    fun decode(text: String): ArcBackup {
        val root = JSONObject(text)
        require(root.optString("format") == FORMAT) { "This file is not an Arc Fuel backup." }
        val version = root.getInt("version")
        require(version in 1..VERSION) { "Backup version $version is not supported by this app." }

        val goals = root.optJSONObject("goals")?.let { g ->
            DailyGoals(
                calories = g.getDouble("calories"),
                protein = g.getDouble("protein"),
                carbs = g.getDouble("carbs"),
                fat = g.getDouble("fat"),
            )
        }
        return ArcBackup(
            exportedAtMillis = root.optLong("exportedAtMillis"),
            foods = root.objects("foods").map { BackupFood(it.getString("name"), it.readMacros()) },
            diary = root.objects("diary").map {
                BackupDiaryEntry(
                    epochDay = it.getLong("epochDay"),
                    foodName = it.getString("foodName"),
                    grams = it.getDouble("grams"),
                    per100g = it.readMacros(),
                    loggedAtMillis = it.getLong("loggedAtMillis"),
                )
            },
            fasts = root.objects("fasts").map {
                BackupFast(
                    startedAtMillis = it.getLong("startedAtMillis"),
                    endedAtMillis = if (it.isNull("endedAtMillis")) null else it.getLong("endedAtMillis"),
                    targetHours = it.getInt("targetHours"),
                )
            },
            goals = goals,
            selectedFastHours = if (root.has("selectedFastHours")) root.getInt("selectedFastHours") else null,
        )
    }

    private fun JSONObject.putMacros(macros: Macros): JSONObject = this
        .put("caloriesPer100g", macros.calories)
        .put("proteinPer100g", macros.protein)
        .put("carbsPer100g", macros.carbs)
        .put("fatPer100g", macros.fat)

    private fun JSONObject.readMacros(): Macros = Macros(
        calories = getDouble("caloriesPer100g"),
        protein = getDouble("proteinPer100g"),
        carbs = getDouble("carbsPer100g"),
        fat = getDouble("fatPer100g"),
    )

    private fun JSONObject.objects(name: String): List<JSONObject> {
        val array = optJSONArray(name) ?: return emptyList()
        return List(array.length()) { array.getJSONObject(it) }
    }
}
