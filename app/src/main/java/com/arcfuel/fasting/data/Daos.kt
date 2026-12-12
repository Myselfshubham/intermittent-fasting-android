package com.arcfuel.fasting.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods")
    suspend fun getAll(): List<FoodEntity>

    @Insert
    suspend fun insert(food: FoodEntity): Long

    @Update
    suspend fun update(food: FoodEntity)

    @Delete
    suspend fun delete(food: FoodEntity)
}

@Dao
interface FoodLogDao {
    @Query("SELECT * FROM food_log WHERE epochDay = :epochDay ORDER BY loggedAtMillis ASC")
    fun observeDay(epochDay: Long): Flow<List<FoodLogEntity>>

    @Query("SELECT * FROM food_log")
    fun observeAll(): Flow<List<FoodLogEntity>>

    @Query("SELECT * FROM food_log")
    suspend fun getAll(): List<FoodLogEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: FoodLogEntity): Long

    @Query("DELETE FROM food_log WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FastDao {
    @Query("SELECT * FROM fasts ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<FastEntity>>

    @Query("SELECT * FROM fasts")
    suspend fun getAll(): List<FastEntity>

    @Query("SELECT * FROM fasts WHERE endedAtMillis IS NULL ORDER BY startedAtMillis DESC LIMIT 1")
    fun observeActive(): Flow<FastEntity?>

    @Insert
    suspend fun insert(fast: FastEntity): Long

    @Query("UPDATE fasts SET endedAtMillis = :endedAtMillis WHERE id = :id")
    suspend fun markEnded(id: Long, endedAtMillis: Long)

    @Query("UPDATE fasts SET startedAtMillis = :startedAtMillis, endedAtMillis = :endedAtMillis WHERE id = :id")
    suspend fun updateTimes(id: Long, startedAtMillis: Long, endedAtMillis: Long?)
}
