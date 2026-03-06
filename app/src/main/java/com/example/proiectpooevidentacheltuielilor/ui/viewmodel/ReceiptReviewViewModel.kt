package com.example.proiectpooevidentacheltuielilor.ui.viewmodel

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proiectpooevidentacheltuielilor.data.model.Expense
import com.example.proiectpooevidentacheltuielilor.data.repository.ExpenseRepository
import com.example.proiectpooevidentacheltuielilor.ui.state.ReceiptScanUiState
import com.example.proiectpooevidentacheltuielilor.utils.OpenAIClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray

class ReceiptReviewViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<ReceiptScanUiState>(ReceiptScanUiState.Idle)
    val uiState: StateFlow<ReceiptScanUiState> = _uiState

    var expenses = mutableStateListOf<Expense>()
        private set

    fun clear() {
        expenses.clear()
        _uiState.value = ReceiptScanUiState.Idle
    }

    fun loadExpenses(newExpenses: List<Expense>) {
        expenses.clear()
        expenses.addAll(newExpenses)
    }

    fun updateExpense(index: Int, updated: Expense) {
        expenses[index] = updated
    }
    fun processReceiptFromImage(
        bitmap: Bitmap,
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.value = ReceiptScanUiState.Loading
            try {
                val categoriesString = ExpenseRepository.getAllCategoriesString()
                val client = OpenAIClient(apiKey = "sk-proj-not-so-simple")


                val imageUrl = client.postImage(bitmap)

                val jsonString = client.sendReceiptImageForParsing(imageUrl, categoriesString)

                val jsonArray = JSONArray(jsonString)
                val parsedExpenses = mutableListOf<Expense>()
                for (i in 0 until jsonArray.length()) {
                    val json = jsonArray.getJSONObject(i)
                    parsedExpenses.add(ExpenseRepository.GetExpenseFromJson(json))
                }

                expenses.clear()
                expenses.addAll(parsedExpenses)

                _uiState.value = ReceiptScanUiState.Success(expenses)
                onSuccess()

            } catch (e: Exception) {
                _uiState.value = ReceiptScanUiState.Error(e.message ?: "Unknown error")
                onError(e)
            }
        }
    }
    fun processReceiptText(receiptText: String) {
        viewModelScope.launch {
            _uiState.value = ReceiptScanUiState.Loading
            try {
                val categoriesString = ExpenseRepository.getAllCategoriesString()
                val client = OpenAIClient(apiKey = "sk-proj-not-so-simple-bro")//not at his proper place but ok acceptable

                val jsonString = client.sendReceiptForParsing(receiptText, categoriesString)
                val jsonArray = JSONArray(jsonString)

                val parsedExpenses = mutableListOf<Expense>()
                for (i in 0 until jsonArray.length()) {
                    val json = jsonArray.getJSONObject(i)
                    parsedExpenses.add(ExpenseRepository.GetExpenseFromJson(json))
                }

                expenses.clear()
                expenses.addAll(parsedExpenses)

                _uiState.value = ReceiptScanUiState.Success(expenses)
            } catch (e: Exception) {
                _uiState.value = ReceiptScanUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}