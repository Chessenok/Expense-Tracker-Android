package com.example.proiectpooevidentacheltuielilor.data.repository

import android.graphics.Color
import com.example.proiectpooevidentacheltuielilor.data.model.Category
import com.example.proiectpooevidentacheltuielilor.data.model.CurrencySettings
import com.example.proiectpooevidentacheltuielilor.data.model.Expense
import io.realm.kotlin.Realm
import io.realm.kotlin.RealmConfiguration
import io.realm.kotlin.ext.query
import io.realm.kotlin.query.Sort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Date
import org.json.JSONObject
import java.sql.Time
import java.util.UUID

private var list:MutableList<Expense> = mutableListOf()

class ExpenseRepository {
    private val config = RealmConfiguration.create(
        schema = setOf(
            Expense::class,
            Category::class,
            CurrencySettings::class
        )
    )
    private val realm by lazy {Realm.open(config)}

    init {
        if (realm.query<Category>("isCustom == $0", false).count().find() == 0L) {
            val defaultCategories = listOf(
                Category().apply { 
                    name = "Produse"
                    isCustom = false
                    color = Color.rgb(255, 99, 132).toLong()
                },
                Category().apply { 
                    name = "Transport"
                    isCustom = false
                    color = Color.rgb(54, 162, 235).toLong()
                },
                Category().apply { 
                    name = "Utilități"
                    isCustom = false
                    color = Color.rgb(255, 206, 86).toLong()
                },
                Category().apply { 
                    name = "Divertisment"
                    isCustom = false
                    color = Color.rgb(75, 192, 192).toLong()
                },
                Category().apply { 
                    name = "Altele"
                    isCustom = false
                    color = Color.rgb(153, 102, 255).toLong()
                }
            )
            realm.writeBlocking {
                defaultCategories.forEach { category ->
                    copyToRealm(category)
                }
            }


        if (realm.query<CurrencySettings>().count().find() == 0L) {
            realm.writeBlocking {
                copyToRealm(CurrencySettings().apply {
                    mainCurrency = "RON"
                    mainCurrencySymbol = "lei"
                })
            }
        }

    }}

    fun getAllExpenses(): Flow<List<Expense>> {
        return realm.query<Expense>()
            .sort("date", Sort.DESCENDING)
            .asFlow()
            .map { it.list }
    }


    suspend fun initCategories() {
        categoryList = realm.query<Category>()
            .sort("name", Sort.ASCENDING)
            .asFlow()
            .first()
            .list
    }

    fun getAllCategories(): Flow<List<Category>> {
        return realm.query<Category>()
            .sort("name", Sort.ASCENDING)
            .asFlow()
            .map { it.list }
    }

    companion object {

        var categoryList: List<Category> = emptyList()


        fun getAllCategoriesString(): String {
            return categoryList.map{category -> category.name}.joinToString(", ")
        }
        fun GetExpenseFromJson(json: JSONObject): Expense {
            val expense = Expense()
            expense.id = UUID.randomUUID().toString()
            expense.price = json.getDouble("price")
            expense.category = GetCategoryFromString(json.getString("category")).id
            expense.description = json.getString("name")

            return expense
        }
        fun GetCategoryFromString(str: String): Category {
            var ind = categoryList.size - 1

            for (i in categoryList.indices) {
                if (categoryList[i].name == str) {
                     ind = i
            }

        }
            val category = categoryList[ind]
        return category
    }}

    fun addExpense(expense: Expense) {
        realm.writeBlocking {
            copyToRealm(expense)
        }
    }

    fun updateExpense(expense: Expense) {
        realm.writeBlocking {
            query<Expense>("id == $0", expense.id)
                .first()
                .find()
                ?.let { foundExpense ->
                    foundExpense.price = expense.price
                    foundExpense.category = expense.category
                    foundExpense.description = expense.description
                    foundExpense.date = expense.date
                }
        }
    }

    fun deleteExpense(expense: Expense) {
        realm.writeBlocking {
            query<Expense>("id == $0", expense.id)
                .first()
                .find()
                ?.let { delete(it) }
        }
    }

    fun addCategory(category: Category) {
        realm.writeBlocking {
            copyToRealm(category)
        }
    }

    fun updateCategory(category: Category) {
        realm.writeBlocking {
            query<Category>("id == $0", category.id)
                .first()
                .find()
                ?.let { foundCategory ->
                    foundCategory.name = category.name
                    foundCategory.color = category.color
                }
        }
    }

    fun deleteCategory(category: Category) {
        realm.writeBlocking {
            query<Category>("id == $0", category.id)
                .first()
                .find()
                ?.let { delete(it) }
        }
    }

    fun getExpensesByCategory(categoryId: String): Flow<List<Expense>> {
        return realm.query<Expense>("category == $0", categoryId)
            .sort("date", Sort.DESCENDING)
            .asFlow()
            .map { it.list }
    }

    fun getExpensesByDateRange(startDate: Date, endDate: Date): Flow<List<Expense>> {
        return realm.query<Expense>("date >= $0 AND date <= $1", startDate.time, endDate.time)
            .sort("date", Sort.DESCENDING)
            .asFlow()
            .map { it.list }
    }

    fun getCategoryName(categoryId: String): String {
        return realm.query<Category>("id == $0", categoryId)
            .first()
            .find()
            ?.name ?: "Categorie necunoscută"
    }

    fun getCurrencySettings(): Flow<CurrencySettings?> {
        return realm.query<CurrencySettings>()
            .first()
            .asFlow()
            .map { results -> results.obj }
    }

    fun updateCurrencySettings(settings: CurrencySettings) {
        realm.writeBlocking {
            query<CurrencySettings>()
                .first()
                .find()
                ?.let { foundSettings ->
                    foundSettings.mainCurrency = settings.mainCurrency
                    foundSettings.mainCurrencySymbol = settings.mainCurrencySymbol
                }
        }
    }

    fun close() {
        realm.close()
    }
} 