package com.example.proiectpooevidentacheltuielilor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.proiectpooevidentacheltuielilor.data.repository.ExpenseRepository
import com.example.proiectpooevidentacheltuielilor.ui.screens.*
import com.example.proiectpooevidentacheltuielilor.ui.theme.ExpenseTrackerTheme
import com.example.proiectpooevidentacheltuielilor.ui.viewmodel.ExpenseViewModel
import com.example.proiectpooevidentacheltuielilor.ui.viewmodel.ReceiptReviewViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ExpenseTrackerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ExpenseTrackerApp()
                }
            }
        }
    }
}

@Composable
fun ExpenseTrackerApp() {
    val repository = remember { ExpenseRepository() }
    val expenseViewModel = remember { ExpenseViewModel(repository) }
    val RRVM = remember { ReceiptReviewViewModel() }
    val navController = rememberNavController()

    MainContent(navController, expenseViewModel, RRVM)
}

@Composable
fun MainContent(navController: NavHostController, expenseViewModel: ExpenseViewModel, receiptReviewViewModel: ReceiptReviewViewModel) {
    NavHost(navController = navController, startDestination = "home") {

        composable("home") {
            HomeScreen(
                viewModel = expenseViewModel,
                onNavigateToAddExpense = { navController.navigate("add_expense") },
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToAnalytics = { navController.navigate("analytics") },
                onNavigateToScanReceipt = { navController.navigate("scan_receipt") }
            )
        }

        composable("add_expense") {
            ExpenseFormScreen(
                viewModel = expenseViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable("settings") {
            SettingsScreen(
                viewModel = expenseViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable("analytics") {
            AnalyticsScreen(
                viewModel = expenseViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable("scan_receipt") {
            ReceiptScanScreen(
                onScanComplete = { scannedBitmap ->
                    receiptReviewViewModel.processReceiptFromImage(scannedBitmap)
                    navController.navigate("receipt_review")
                }
            )
        }
        composable("receipt_review") {
            ReceiptReviewScreen(
                receiptReviewViewModel = receiptReviewViewModel,
                expenseViewModel = expenseViewModel,
                onDone = { navController.popBackStack("home", inclusive = false) }
            )
        }
    }

}