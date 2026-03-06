package com.example.proiectpooevidentacheltuielilor.ui.state

import com.example.proiectpooevidentacheltuielilor.data.model.Expense

sealed class ReceiptScanUiState {
    object Idle : ReceiptScanUiState()
    object Loading : ReceiptScanUiState()
    data class Success(val expenses: List<Expense>) : ReceiptScanUiState()
    data class Error(val message: String) : ReceiptScanUiState()
}