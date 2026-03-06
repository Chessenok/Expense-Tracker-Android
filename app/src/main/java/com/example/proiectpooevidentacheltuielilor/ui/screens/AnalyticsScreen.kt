package com.example.proiectpooevidentacheltuielilor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.proiectpooevidentacheltuielilor.data.model.Category
import com.example.proiectpooevidentacheltuielilor.data.model.Expense
import com.example.proiectpooevidentacheltuielilor.ui.viewmodel.ExpenseViewModel
import java.text.SimpleDateFormat
import java.util.*

private data class ChartData(
    val label: String,
    val value: Double,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: ExpenseViewModel,
    onNavigateBack: () -> Unit
) {
    var selectedTimeRange by remember { mutableStateOf(TimeRange.WEEK) }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    
    val expenses by viewModel.expenses.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val currencySymbol by viewModel.getCurrencySymbol().collectAsState(initial = "$")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analiză") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Înapoi")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TimeRange.values().forEach { range ->
                    FilterChip(
                        selected = selectedTimeRange == range,
                        onClick = { selectedTimeRange = range },
                        label = { Text(range.title) }
                    )
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Statistică generală",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    categories.forEach { category ->
                        val categoryExpenses = expenses.filter { it.category == category.id }
                        val totalAmount = String.format( "%.2f",categoryExpenses.sumOf { it.price.toDouble() })
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { selectedCategory = category }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(Color(category.color))
                                        .padding(2.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(category.name)
                            }
                            Text("$currencySymbol$totalAmount")
                        }
                    }
                }
            }

            if (selectedCategory != null) {
                CategoryExpensesChart(
                    expenses = expenses.filter { it.category == selectedCategory!!.id },
                    timeRange = selectedTimeRange,
                    currencySymbol = currencySymbol
                )
            } else {
                GeneralExpensesChart(
                    expenses = expenses,
                    categories = categories,
                    timeRange = selectedTimeRange,
                    currencySymbol = currencySymbol
                )
            }
        }
    }
}
@Composable
private fun CategoryExpensesChart(
    expenses: List<Expense>,
    timeRange: TimeRange,
    currencySymbol: String
) {
    val filteredExpenses = getExpensesByTimeRange(expenses, timeRange)

    val expensesByDay = filteredExpenses.groupBy {
        SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(it.date))
    }

    val daySums = expensesByDay.mapValues { entry ->
        entry.value.sumOf { it.price }
    }

    val maxAmount = daySums.values.maxOrNull() ?: 0.0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Cheltuieli pe perioadă",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                daySums.forEach { (dateLabel, amount) ->
                    val height = if (maxAmount > 0) (amount / maxAmount * 200).dp else 0.dp

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(height)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = dateLabel)
                    }
                }
            }
        }
    }
}
@Composable
private fun GeneralExpensesChart(
    expenses: List<Expense>,
    categories: List<Category>,
    timeRange: TimeRange,
    currencySymbol: String
) {
    val filteredExpenses = getExpensesByTimeRange(expenses, timeRange)

    val expensesByDay = filteredExpenses.groupBy { expense ->
        val sdf = SimpleDateFormat("dd.MM", Locale.getDefault())
        sdf.format(Date(expense.date))
    }

    // Map of day -> list of (categoryId, amount)
    val dayCategoryAmounts = expensesByDay.mapValues { (_, dayExpenses) ->
        dayExpenses.groupBy { it.category }
            .mapValues { it.value.sumOf { exp -> exp.price.toDouble() } }
    }

    // Calculate max total per day for scaling
    val maxAmount = dayCategoryAmounts.values.maxOfOrNull { it.values.sum() } ?: 0.0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Cheltuieli pe zile (categorii multiple)",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                dayCategoryAmounts.forEach { (dateLabel, categoryAmounts) ->
                    val totalAmount = categoryAmounts.values.sum()
                    val stackHeights = categoryAmounts.mapValues { (_, amount) ->
                        if (maxAmount > 0) (amount / maxAmount * 200).dp else 0.dp
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(
                            modifier = Modifier
                                .width(24.dp)
                                .height(200.dp),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            categoryAmounts.entries.sortedByDescending { it.value }.forEach { (categoryId, _) ->
                                val height = stackHeights[categoryId] ?: 0.dp
                                val color = categories.find { it.id == categoryId }?.color?.let { Color(it) } ?: Color.Gray

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(height)
                                        .background(color)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = dateLabel)
                    }
                }
            }
        }
    }
}
private fun getDayName(day: Int): String {
    return when (day) {
        Calendar.MONDAY -> "L"
        Calendar.TUESDAY -> "M"
        Calendar.WEDNESDAY -> "M"
        Calendar.THURSDAY -> "J"
        Calendar.FRIDAY -> "V"
        Calendar.SATURDAY -> "S"
        Calendar.SUNDAY -> "D"
        else -> ""
    }
}

enum class TimeRange(val title: String) {
    WEEK("Săptămâna"),
    TWO_WEEKS("Două săptămâni"),
    MONTH("Luna")
}

private fun getExpensesByTimeRange(
    expenses: List<Expense>,
    timeRange: TimeRange
): List<Expense> {
    val calendar = Calendar.getInstance()
    val endDate = calendar.timeInMillis
    calendar.add(when (timeRange) {
        TimeRange.WEEK -> Calendar.WEEK_OF_YEAR
        TimeRange.TWO_WEEKS -> Calendar.WEEK_OF_YEAR
        TimeRange.MONTH -> Calendar.MONTH
    }, when (timeRange) {
        TimeRange.WEEK -> -1
        TimeRange.TWO_WEEKS -> -2
        TimeRange.MONTH -> -1
    })
    val startDate = calendar.timeInMillis
    return expenses.filter { it.date in startDate..endDate }
        .sortedBy { it.date }
}

private fun generateCategoryExpensesChart(
    expenses: List<Expense>,
    categories: List<Category>,
    selectedCategories: Set<String>,
    timeRange: TimeRange
): List<ChartData> {
    val filteredExpenses = getExpensesByTimeRange(expenses, timeRange)
        .filter { it.category in selectedCategories }

    // Группируем расходы по категориям
    val expensesByCategory = filteredExpenses.groupBy { it.category }

    return categories
        .filter { it.id in selectedCategories }
        .map { category ->
            val categoryExpenses = expensesByCategory[category.id] ?: emptyList()
            ChartData(
                label = category.name,
                value = categoryExpenses.sumOf { it.price },
                color = Color(category.color.toInt())
            )
        }
        .sortedByDescending { it.value }
}

private fun generateGeneralExpensesChart(
    expenses: List<Expense>,
    categories: List<Category>,
    selectedCategories: Set<String>,
    timeRange: TimeRange
): List<ChartData> {
    val filteredExpenses = getExpensesByTimeRange(expenses, timeRange)
        .filter { it.category in selectedCategories }

    val calendar = Calendar.getInstance()
    val expensesByDay = filteredExpenses.groupBy { expense ->
        calendar.timeInMillis = expense.date
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        calendar.timeInMillis
    }

    val sortedDays = expensesByDay.keys.sorted()

    return sortedDays.map { day ->
        val dayExpenses = expensesByDay[day] ?: emptyList()
        val categoryExpenses = dayExpenses.groupBy { it.category }
        
        val maxCategory = categoryExpenses.maxByOrNull { (_, expenses) ->
            expenses.sumOf { it.price.toDouble() }
        }?.key

        val categoryColor = categories.find { it.id == maxCategory }?.color?.toInt() ?: 0

        ChartData(
            label = SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(day)),
            value = dayExpenses.sumOf { it.price.toDouble() },
            color = Color(categoryColor)
        )
    }
} 