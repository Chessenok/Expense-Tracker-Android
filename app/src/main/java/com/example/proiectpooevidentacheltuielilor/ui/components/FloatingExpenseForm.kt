package com.example.proiectpooevidentacheltuielilor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.proiectpooevidentacheltuielilor.data.model.Category
import com.example.proiectpooevidentacheltuielilor.ui.viewmodel.ExpenseViewModel
//deprecated
@Composable
fun FloatingExpenseForm(
    amount: Double,
    location: String,
    viewModel: ExpenseViewModel,
    onSave: (String, String) -> Unit,
    onCancel: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var description by remember { mutableStateOf(location) }
    val categories by viewModel.categories.collectAsState()

    Dialog(onDismissRequest = onCancel) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Добавить расход",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(16.dp))
                

                Text(
                    text = "Suma: $amount",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descriere") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))


                CategoryDropdown(
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onCategorySelected = { selectedCategory = it }
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Anulează")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { 
                            selectedCategory?.id?.let { categoryId ->
                                onSave(categoryId, description) 
                            }
                        },
                        enabled = selectedCategory != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Salvează")
                    }
                }
            }
        }
    }
} 