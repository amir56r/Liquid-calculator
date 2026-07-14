package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculator_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val themeName: String = "Sleek Interface", // Options: "Sleek Interface", "Liquid Glass", "Liquid Neon", "Liquid Emerald", "Liquid Sunset"
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val decimalPrecision: Int = 6, // number of decimal places
    val scientificModeEnabled: Boolean = false,
    val isDegreeMode: Boolean = true
)
