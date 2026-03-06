package com.example.proiectpooevidentacheltuielilor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proiectpooevidentacheltuielilor.data.model.Category
import com.example.proiectpooevidentacheltuielilor.data.model.Expense
import com.example.proiectpooevidentacheltuielilor.ui.viewmodel.ExpenseViewModel
import com.example.proiectpooevidentacheltuielilor.ui.viewmodel.ReceiptReviewViewModel
import com.example.proiectpooevidentacheltuielilor.ui.state.ReceiptScanUiState
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ReceiptReviewScreen(
    receiptReviewViewModel: ReceiptReviewViewModel,
    expenseViewModel: ExpenseViewModel,
    onDone: () -> Unit
) {
    val uiState by receiptReviewViewModel.uiState.collectAsState()

    when (uiState) {
        is ReceiptScanUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is ReceiptScanUiState.Idle -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Ready to scan")
            }
        }
        is ReceiptScanUiState.Error -> {
            val message = (uiState as ReceiptScanUiState.Error).message
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Error: $message")
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { receiptReviewViewModel.clear() }) {
                    Text("Try Again")
                }
            }
        }

        is ReceiptScanUiState.Success -> {
            val expenses = (uiState as ReceiptScanUiState.Success).expenses

            EditableExpensesScreen(
                expenses = expenses,
                onExpenseChange = { index, updated ->
                    receiptReviewViewModel.updateExpense(index, updated)
                },
                onSaveAll = {
                    expenses.forEach { expenseViewModel.addExpense(it) }
                    onDone()
                },
                categories = expenseViewModel.categories.collectAsState().value
            )
        }
    }
}

@Composable
fun EditableExpensesScreen(
    expenses: List<Expense>,
    onExpenseChange: (Int, Expense) -> Unit,
    onSaveAll: () -> Unit,
    categories: List<Category>
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Review Scanned Expenses") }) },
        bottomBar = {
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                onClick = onSaveAll,
                enabled = !expenses.isEmpty()
            ) {
                Text("Save All")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            itemsIndexed(expenses) { index, expense ->
                EditableExpenseItem(
                    expense = expense,
                    onExpenseChange = { updated -> onExpenseChange(index, updated) },
                    categories = categories
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditableExpenseItem(
    expense: Expense,
    onExpenseChange: (Expense) -> Unit,
    categories: List<Category>
) {
    var amount by remember { mutableStateOf(expense.price.toString()) }
    var description by remember { mutableStateOf(expense.description) }
    var selectedCategoryId by remember { mutableStateOf(expense.category) }
    var selectedDate by remember { mutableStateOf(expense.date) }
    var showDatePicker by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)

    LaunchedEffect(amount, description, selectedCategoryId, selectedDate) {
        val priceDouble = amount.toDoubleOrNull() ?: 0.0
        onExpenseChange(
            expense.apply {
                price = priceDouble
                this.description = description
                category = selectedCategoryId
             //   date = selectedDate
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Sumă") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descriere") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(8.dp))

            Text("Categorie")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategoryId == category.id,
                        onClick = { selectedCategoryId = category.id },
                        label = { Text(category.name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(Color(category.color.toInt()))
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = dateFormat.format(Date(selectedDate)),
                onValueChange = { },
                label = { Text("Data") },
                modifier = Modifier.fillMaxWidth(),
                readOnly = true,
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.DateRange, contentDescription = "Selectează data")
                    }
                }
            )

            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            datePickerState.selectedDateMillis?.let {
                                selectedDate = it
                            }
                            showDatePicker = false
                        }) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("Anulează")
                        }
                    }
                ) {
                    DatePicker(state = datePickerState, showModeToggle = false)
                }
            }
        }
    }
}