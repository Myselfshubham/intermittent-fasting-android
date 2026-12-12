package com.arcfuel.fasting

import android.app.Application
import androidx.room.Room
import com.arcfuel.fasting.data.AppDatabase
import com.arcfuel.fasting.data.ArcRepository
import com.arcfuel.fasting.data.GoalsStore

class ArcFuelApplication : Application() {

    val repository: ArcRepository by lazy {
        val db = Room.databaseBuilder(this, AppDatabase::class.java, "arc_fuel.db").build()
        ArcRepository(
            foodDao = db.foodDao(),
            foodLogDao = db.foodLogDao(),
            fastDao = db.fastDao(),
            goalsStore = GoalsStore(this),
        )
    }
}
