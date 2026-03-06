package com.example.proiectpooevidentacheltuielilor.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proiectpooevidentacheltuielilor.models.Expense
import com.example.proiectpooevidentacheltuielilor.models.ExpenseCategory
import com.example.proiectpooevidentacheltuielilor.services.ChatGPTService
import com.example.proiectpooevidentacheltuielilor.services.ExpenseService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.*

data class ReceiptAnalysisUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val expenses: List<ExpenseItem> = emptyList(),
    val isEditing: Boolean = false,
    val categories: List<ExpenseCategory> = emptyList()
)

data class ExpenseItem(
    val id: String,
    val name: String,
    val amount: Double,
    val category: String,
    val description: String = "",
    val isSelected: Boolean = false
)

class ReceiptAnalysisViewModel(
    private val chatGPTService: ChatGPTService,
    private val expenseService: ExpenseService
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReceiptAnalysisUiState())
    val uiState: StateFlow<ReceiptAnalysisUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            try {
                val categories = expenseService.getCategories()
                _uiState.update { it.copy(categories = categories) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Eroare la încărcarea categoriilor: ${e.message}") }
            }
        }
    }

    fun analyzeReceipt(receiptText: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val result = chatGPTService.analyzeReceipt(receiptText)

            _uiState.update { currentState ->
                if (result.success) {
                    currentState.copy(
                        isLoading = false,
                        expenses = result.expenses?.map { expense ->
                            ExpenseItem(
                                id = UUID.randomUUID().toString(),
                                name = expense.name,
                                amount = expense.amount,
                                category = expense.category,
                                description = expense.description
                            )
                        } ?: emptyList()
                    )
                } else {
                    currentState.copy(
                        isLoading = false,
                        error = result.error
                    )
                }
            }
        }
    }

    fun toggleEditMode() {
        _uiState.update { it.copy(isEditing = !it.isEditing) }
    }

    fun toggleExpenseSelection(expenseId: String) {
        _uiState.update { currentState ->
            currentState.copy(
                expenses = currentState.expenses.map { expense ->
                    if (expense.id == expenseId) {
                        expense.copy(isSelected = !expense.isSelected)
                    } else {
                        expense
                    }
                }
            )
        }
    }

    fun updateExpense(
        expenseId: String,
        name: String? = null,
        amount: Double? = null,
        category: String? = null,
        description: String? = null
    ) {
        _uiState.update { currentState ->
            currentState.copy(
                expenses = currentState.expenses.map { expense ->
                    if (expense.id == expenseId) {
                        expense.copy(
                            name = name ?: expense.name,
                            amount = amount ?: expense.amount,
                            category = category ?: expense.category,
                            description = description ?: expense.description
                        )
                    } else {
                        expense
                    }
                }
            )
        }
    }

    fun saveExpenses() {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true) }
                val selectedExpenses = uiState.value.expenses.filter { it.isSelected }
                if (selectedExpenses.isEmpty()) {
                    _uiState.update { it.copy(error = "Selectați cel puțin o cheltuială") }
                    return@launch
                }

                val expenses = selectedExpenses.map { expenseItem ->
                    Expense().apply {
                        id = UUID.randomUUID().toString()
                        name = expenseItem.name
                        amount = expenseItem.amount
                        category = _uiState.value.categories.find { it.name == expenseItem.category }
                            ?: ExpenseCategory().apply {
                                id = UUID.randomUUID().toString()
                                name = expenseItem.category
                            }
                        description = expenseItem.description
                        date = LocalDate.now()
                    }
                }

                expenseService.saveExpenses(expenses)
                _uiState.update { it.copy(expenses = emptyList(), isEditing = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Eroare la salvarea cheltuielilor: ${e.message}") }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun getSelectedExpenses(): List<ExpenseItem> {
        return _uiState.value.expenses.filter { it.isSelected }
    }

    override fun onCleared() {
        super.onCleared()
        expenseService.close()
    }
}