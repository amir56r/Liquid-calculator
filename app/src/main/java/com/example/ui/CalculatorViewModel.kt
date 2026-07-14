package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CalculationEntity
import com.example.data.ExpressionParser
import com.example.data.CalculatorRepository
import com.example.data.SettingsEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

class CalculatorViewModel(
    private val repository: CalculatorRepository
) : ViewModel() {

    private val parser = ExpressionParser()

    private val _expression = MutableStateFlow("")
    val expression: StateFlow<String> = _expression.asStateFlow()

    private val _result = MutableStateFlow("")
    val result: StateFlow<String> = _result.asStateFlow()

    private val _isError = MutableStateFlow(false)
    val isError: StateFlow<Boolean> = _isError.asStateFlow()

    // Observe Room History Flow
    val history: StateFlow<List<CalculationEntity>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Observe Room Settings Flow
    val settings: StateFlow<SettingsEntity> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SettingsEntity()
        )

    fun onKeyPress(key: String) {
        viewModelScope.launch {
            val currentSettings = repository.getSettings()
            when (key) {
                "C" -> {
                    _expression.value = ""
                    _result.value = ""
                    _isError.value = false
                }
                "⌫" -> {
                    smartBackspace()
                }
                "=" -> {
                    evaluateFinal(currentSettings)
                }
                "+/-" -> {
                    toggleSign()
                }
                else -> {
                    // Check if appending key makes sense
                    _expression.value += key
                    _isError.value = false
                    evaluateLivePreview(currentSettings)
                }
            }
        }
    }

    private fun smartBackspace() {
        val expr = _expression.value
        if (expr.isEmpty()) return

        val scientificPrefixes = listOf(
            "asin(", "acos(", "atan(", "sqrt(", "cbrt(", "sin(", "cos(", "tan(", "log(", "ln("
        )
        
        val matchedPrefix = scientificPrefixes.firstOrNull { expr.endsWith(it) }
        if (matchedPrefix != null) {
            _expression.value = expr.substring(0, expr.length - matchedPrefix.length)
        } else {
            _expression.value = expr.dropLast(1)
        }

        _isError.value = false
        
        viewModelScope.launch {
            val currentSettings = repository.getSettings()
            evaluateLivePreview(currentSettings)
        }
    }

    private fun toggleSign() {
        val expr = _expression.value
        if (expr.isEmpty()) {
            _expression.value = "-"
            return
        }
        
        if (expr.startsWith("-")) {
            // If it starts with a single minus and is followed by parentheses, or is just a minus
            if (expr.startsWith("-(") && expr.endsWith(")")) {
                _expression.value = expr.substring(2, expr.length - 1)
            } else {
                _expression.value = expr.substring(1)
            }
        } else {
            if (expr.contains("+") || expr.contains("-") || expr.contains("×") || expr.contains("÷") || expr.contains("^")) {
                _expression.value = "-($expr)"
            } else {
                _expression.value = "-$expr"
            }
        }
        
        viewModelScope.launch {
            val currentSettings = repository.getSettings()
            evaluateLivePreview(currentSettings)
        }
    }

    private fun evaluateLivePreview(currentSettings: SettingsEntity) {
        val expr = _expression.value.trim()
        if (expr.isEmpty()) {
            _result.value = ""
            return
        }

        try {
            // Only show live preview if the expression is mathematically complete (doesn't end with an operator/function)
            val endsWithOperator = expr.endsWith("+") || expr.endsWith("-") || expr.endsWith("×") || 
                                   expr.endsWith("÷") || expr.endsWith("^") || expr.endsWith("(") ||
                                   expr.endsWith("sin") || expr.endsWith("cos") || expr.endsWith("tan") ||
                                   expr.endsWith("log") || expr.endsWith("ln") || expr.endsWith("sqrt")
            
            if (endsWithOperator) return

            val parsedValue = parser.parse(expr, currentSettings.isDegreeMode)
            if (parsedValue.isNaN()) {
                _result.value = ""
            } else if (parsedValue.isInfinite()) {
                _result.value = "∞"
            } else {
                _result.value = formatResult(parsedValue, currentSettings.decimalPrecision)
            }
        } catch (e: Exception) {
            // Silent during preview: do not show "Error" text while user is still typing!
            _result.value = ""
        }
    }

    private fun evaluateFinal(currentSettings: SettingsEntity) {
        val expr = _expression.value.trim()
        if (expr.isEmpty()) return

        try {
            val parsedValue = parser.parse(expr, currentSettings.isDegreeMode)
            if (parsedValue.isNaN()) {
                _result.value = "Error"
                _isError.value = true
            } else if (parsedValue.isInfinite()) {
                _result.value = "∞"
                _isError.value = true
            } else {
                val formatted = formatResult(parsedValue, currentSettings.decimalPrecision)
                _result.value = formatted
                _isError.value = false

                // Save calculation history to Room DB
                viewModelScope.launch {
                    repository.insertCalculation(expression = expr, result = formatted)
                }

                // Push result into input field for subsequent operations
                _expression.value = formatted
            }
        } catch (e: ArithmeticException) {
            _result.value = e.message ?: "Math Error"
            _isError.value = true
        } catch (e: Exception) {
            _result.value = "Syntax Error"
            _isError.value = true
        }
    }

    private fun formatResult(value: Double, precision: Int): String {
        if (abs(value - value.roundToLong()) < 1e-11) {
            return value.roundToLong().toString()
        }
        
        // Dynamic formatting based on precision settings
        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = StringBuilder("0.")
        for (i in 0 until precision) {
            pattern.append("#")
        }
        val df = DecimalFormat(pattern.toString(), symbols)
        df.roundingMode = RoundingMode.HALF_UP
        return df.format(value)
    }

    // Settings adjustments
    fun updateTheme(themeName: String) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(themeName = themeName))
        }
    }

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(soundEnabled = enabled))
        }
    }

    fun toggleVibration(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(vibrationEnabled = enabled))
        }
    }

    fun updatePrecision(precision: Int) {
        viewModelScope.launch {
            val current = repository.getSettings()
            val newSettings = current.copy(decimalPrecision = precision)
            repository.saveSettings(newSettings)
            evaluateLivePreview(newSettings) // re-evaluate current typing with new precision
        }
    }

    fun toggleScientificMode() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(scientificModeEnabled = !current.scientificModeEnabled))
        }
    }

    fun toggleDegreeMode() {
        viewModelScope.launch {
            val current = repository.getSettings()
            val newSettings = current.copy(isDegreeMode = !current.isDegreeMode)
            repository.saveSettings(newSettings)
            evaluateLivePreview(newSettings)
        }
    }

    // History deletion
    fun deleteHistoryItem(id: Int) {
        viewModelScope.launch {
            repository.deleteCalculation(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}

class CalculatorViewModelFactory(
    private val repository: CalculatorRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CalculatorViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CalculatorViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
