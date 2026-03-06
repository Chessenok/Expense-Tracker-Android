package com.example.proiectpooevidentacheltuielilor.ui.viewmodel

import android.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proiectpooevidentacheltuielilor.data.model.Category
import com.example.proiectpooevidentacheltuielilor.data.model.CurrencySettings
import com.example.proiectpooevidentacheltuielilor.data.model.Expense
import com.example.proiectpooevidentacheltuielilor.data.repository.ExpenseRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class ExpenseViewModel(private val repository: ExpenseRepository) : ViewModel() {
    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _currencySettings = MutableStateFlow<CurrencySettings?>(null)
    val currencySettings: StateFlow<CurrencySettings?> = _currencySettings.asStateFlow()

    private val _selectedCategory = MutableStateFlow<Category?>(null)
    val selectedCategory: StateFlow<Category?> = _selectedCategory.asStateFlow()

    private val _startDate = MutableStateFlow<Date?>(null)
    val startDate: StateFlow<Date?> = _startDate.asStateFlow()

    private val _endDate = MutableStateFlow<Date?>(null)
    val endDate: StateFlow<Date?> = _endDate.asStateFlow()

    init {
        loadExpenses()
        loadCategories()
        loadCurrencySettings()
    }

    private fun loadExpenses() {
        viewModelScope.launch {
            repository.getAllExpenses().collect { expenses ->
                _expenses.value = expenses
            }
        }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            repository.getAllCategories().collect { categories ->
                _categories.value = categories
                repository.initCategories()
            }
        }
    }

    private fun loadCurrencySettings() {
        viewModelScope.launch {
            repository.getCurrencySettings().collect { settings ->
                _currencySettings.value = settings
            }
        }
    }

    fun getCurrencySymbol(): StateFlow<String> {
        return _currencySettings.map { settings ->
            settings?.mainCurrencySymbol ?: "$"
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "$"
        )
    }

    fun addExpense(price: Double , categoryId: String, description: String, date: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            val expense = Expense().apply {
                id = UUID.randomUUID().toString()
                this.price = price
                this.category = categoryId
                this.description = description
                this.date = date
            }
            repository.addExpense(expense)
        }
    }

    fun addExpense(expense: Expense) {
        viewModelScope.launch {
            repository.addExpense(expense)
        }
    }
    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            repository.updateExpense(expense)
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            val expense = Expense().apply { id = expenseId }
            repository.deleteExpense(expense)
        }
    }

    fun addCustomCategory(name: String) {
        viewModelScope.launch {
            val category = Category().apply {
                id = UUID.randomUUID().toString()
                this.name = name
                this.isCustom = true
                this.color = getNextDefaultColor()
            }
            repository.addCategory(category)
            repository.initCategories()
        }
    }

    fun deleteCustomCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }



    fun updateCurrencySettings(currency: String, symbol: String) {
        viewModelScope.launch {
            val settings = CurrencySettings().apply {
                mainCurrency = currency
                mainCurrencySymbol = symbol
            }
            repository.updateCurrencySettings(settings)
        }
    }

    fun addCategory(category: Category) {
        viewModelScope.launch {
            repository.addCategory(category)
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            repository.updateCategory(category)
            repository.initCategories()
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            repository.initCategories()
        }
    }

    fun setSelectedCategory(category: Category?) {
        _selectedCategory.value = category
        if (category != null) {
            viewModelScope.launch {
                repository.getExpensesByCategory(category.id).collect { expenses ->
                    _expenses.value = expenses
                }
            }
        } else {
            loadExpenses()
        }
    }

    fun setDateRange(start: Date?, end: Date?) {
        _startDate.value = start
        _endDate.value = end
        if (start != null && end != null) {
            viewModelScope.launch {
                repository.getExpensesByDateRange(start, end).collect { expenses ->
                    _expenses.value = expenses
                }
            }
        } else {
            loadExpenses()
        }
    }

    private fun getNextDefaultColor(): Long {
        val defaultColors = listOf(
            Color.rgb(255, 99, 132).toLong(),
            Color.rgb(54, 162, 235).toLong(),
            Color.rgb(255, 206, 86).toLong(),
            Color.rgb(75, 192, 192).toLong(),
            Color.rgb(153, 102, 255).toLong(),
            Color.rgb(255, 159, 64).toLong(),
            Color.rgb(76, 175, 80).toLong(),
            Color.rgb(233, 30, 99).toLong(),
            Color.rgb(33, 150, 243).toLong(),
            Color.rgb(139, 195, 74).toLong()
        )

        val usedColors = _categories.value.map { it.color }
        return defaultColors.firstOrNull { it !in usedColors } ?: defaultColors[0]
    }

    override fun onCleared() {
        super.onCleared()
        repository.close()
    }
} 