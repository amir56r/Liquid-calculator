package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CalculatorRepository(private val calculatorDao: CalculatorDao) {

    val allHistory: Flow<List<CalculationEntity>> = calculatorDao.getAllHistory()

    val settingsFlow: Flow<SettingsEntity> = calculatorDao.getSettingsFlow().map { settings ->
        settings ?: SettingsEntity() // Default settings if none persist yet
    }

    suspend fun insertCalculation(expression: String, result: String) {
        val calculation = CalculationEntity(expression = expression, result = result)
        calculatorDao.insertCalculation(calculation)
    }

    suspend fun deleteCalculation(id: Int) {
        calculatorDao.deleteCalculationById(id)
    }

    suspend fun clearHistory() {
        calculatorDao.clearHistory()
    }

    suspend fun saveSettings(settings: SettingsEntity) {
        calculatorDao.saveSettings(settings)
    }

    suspend fun getSettings(): SettingsEntity {
        return calculatorDao.getSettingsDirect() ?: SettingsEntity()
    }
}
