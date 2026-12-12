package com.arcfuel.fasting.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [FoodEntity::class, FoodLogEntity::class, FastEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun foodLogDao(): FoodLogDao
    abstract fun fastDao(): FastDao
}
