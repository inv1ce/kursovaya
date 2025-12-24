package com.example.carcost

import android.content.Context
import android.content.SharedPreferences
import com.example.carcost.api.Expense
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*

class ExpenseManager(private val context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("expenses_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private fun getUserIdKey(): String {
        // Временно используем фиксированный ID для тестирования
        return "user_expenses"
    }

    // 🔥 ДОБАВИТЬ РАСХОД В ЛОКАЛЬНОЕ ХРАНИЛИЩЕ (кеш)
    fun addExpenseToCache(expense: Expense) {
        val expenses = getExpensesFromCache().toMutableList()
        expenses.add(expense)
        saveExpensesToCache(expenses)
        println("💾 [CACHE] Expense added to cache: ${expense.category} - ${expense.amount}")
    }

    // 🔥 ПОЛУЧИТЬ РАСХОДЫ ИЗ ЛОКАЛЬНОГО КЕША
    fun getExpensesFromCache(): List<Expense> {
        val expensesJson = sharedPreferences.getString(getUserIdKey(), "[]") ?: "[]"
        val type = object : TypeToken<List<Expense>>() {}.type
        return gson.fromJson(expensesJson, type) ?: emptyList()
    }

    // 🔥 УДАЛИТЬ РАСХОД ИЗ КЕША
    fun removeExpenseFromCache(expenseId: Int): Boolean {
        val expenses = getExpensesFromCache().toMutableList()
        val removed = expenses.removeAll { it.id == expenseId }
        if (removed) {
            saveExpensesToCache(expenses)
            println("🗑️ [CACHE] Expense removed from cache: $expenseId")
        }
        return removed
    }

    // 🔥 ОБНОВИТЬ РАСХОД В КЕШЕ
    fun updateExpenseInCache(expense: Expense): Boolean {
        val expenses = getExpensesFromCache().toMutableList()
        val index = expenses.indexOfFirst { it.id == expense.id }
        if (index != -1) {
            expenses[index] = expense
            saveExpensesToCache(expenses)
            println("✏️ [CACHE] Expense updated in cache: ${expense.id}")
            return true
        }
        return false
    }

    // 🔥 ПОЛУЧИТЬ РАСХОДЫ ПО КАТЕГОРИИ ИЗ КЕША
    fun getExpensesByCategoryFromCache(category: String): List<Expense> {
        val expenses = getExpensesFromCache()
        return if (category == "Все категории") {
            expenses
        } else {
            expenses.filter { it.category == category }
        }
    }

    // 🔥 ПОЛУЧИТЬ РАСХОДЫ ЗА МЕСЯЦ ИЗ КЕША
    fun getMonthlyExpensesFromCache(month: Int, year: Int): List<Expense> {
        val expenses = getExpensesFromCache()
        return expenses.filter { expense ->
            try {
                val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val expenseDate = dateFormat.parse(expense.date)
                val calendar = Calendar.getInstance().apply { time = expenseDate }
                calendar.get(Calendar.MONTH) + 1 == month &&
                        calendar.get(Calendar.YEAR) == year
            } catch (e: Exception) {
                false
            }
        }
    }

    // 🔥 ПОЛУЧИТЬ СТАТИСТИКУ ИЗ КЕША
    fun getStatsFromCache(): Map<String, Any> {
        val expenses = getExpensesFromCache()

        val stats = mutableMapOf<String, Any>()
        stats["total_expenses"] = expenses.size
        stats["total_amount"] = expenses.sumOf { it.amount }
        stats["average_per_expense"] = if (expenses.isNotEmpty()) expenses.sumOf { it.amount } / expenses.size else 0.0

        // Категории
        val categoryCounts = expenses.groupBy { it.category }.mapValues { it.value.size }
        stats["top_category"] = categoryCounts.maxByOrNull { it.value }?.key ?: "Нет данных"

        // Последний месяц
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        val monthlyExpenses = getMonthlyExpensesFromCache(currentMonth, currentYear)
        stats["monthly_total"] = monthlyExpenses.sumOf { it.amount }
        stats["monthly_count"] = monthlyExpenses.size

        return stats
    }

    // 🔥 ОЧИСТИТЬ ВЕСЬ КЕШ
    fun clearCache() {
        sharedPreferences.edit().remove(getUserIdKey()).apply()
        println("🧹 [CACHE] All expenses cleared from cache")
    }

    // 🔥 СИНХРОНИЗИРОВАТЬ КЕШ С СЕРВЕРОМ
    suspend fun syncWithServer(expensesRepository: com.example.carcost.supabase.ExpensesRepository) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                println("🔄 [CACHE] Starting sync with server...")

                // Получаем данные с сервера
                val result = expensesRepository.getUserExpenses()

                if (result is com.example.carcost.api.ApiResponse.Success) {
                    val serverExpenses = result.data

                    // Сохраняем в кеш
                    saveExpensesToCache(serverExpenses)

                    println("✅ [CACHE] Sync completed: ${serverExpenses.size} expenses")
                } else {
                    println("❌ [CACHE] Sync failed: ${(result as com.example.carcost.api.ApiResponse.Error).message}")
                }
            } catch (e: Exception) {
                println("❌ [CACHE] Sync exception: ${e.message}")
            }
        }
    }

    private fun saveExpensesToCache(expenses: List<Expense>) {
        val expensesJson = gson.toJson(expenses)
        sharedPreferences.edit().putString(getUserIdKey(), expensesJson).apply()
    }
}
