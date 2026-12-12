package com.arcfuel.fasting.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arcfuel.fasting.ArcFuelApplication
import com.arcfuel.fasting.data.Food
import com.arcfuel.fasting.domain.Macros
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FoodsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as ArcFuelApplication).repository

    val foods: StateFlow<List<Food>> = repository.observeFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveFood(id: Long?, name: String, per100g: Macros) {
        viewModelScope.launch { repository.saveFood(id, name, per100g) }
    }

    fun deleteFood(food: Food) {
        viewModelScope.launch { repository.deleteFood(food) }
    }
}
