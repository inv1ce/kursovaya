package com.example.carcost.supabase

import android.content.Context
import com.example.carcost.api.ApiResponse
import com.example.carcost.api.Expense
import com.example.carcost.api.RetrofitClient
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class ReportsRepository(private val context: Context) {

    private val apiService = RetrofitClient.supabaseApiService
    private val authManager = AuthManager(context)

    // 🔥 ПОЛУЧИТЬ СВОДНЫЕ ДАННЫЕ ДЛЯ ОТЧЕТОВ
    suspend fun getMonthlyReport(month: Int, year: Int): ApiResponse<List<Expense>> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext ApiResponse.Error("Пользователь не авторизован")

            println("📊 [REPORTS] Getting monthly report: $month/$year")

            // Получаем все расходы пользователя
            val response = apiService.getExpenses(userId)

            if (response.isSuccessful) {
                val allExpenses = response.body() ?: emptyList()

                // Фильтруем по месяцу и году
                val filteredExpenses = allExpenses.filter { expense ->
                    try {
                        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val expenseDate = dateFormat.parse(expense.date)
                        val calendar = Calendar.getInstance().apply { time = expenseDate }
                        calendar.get(Calendar.MONTH) + 1 == month &&
                                calendar.get(Calendar.YEAR) == year
                    } catch (e: Exception) {
                        false
                    }
                }

                println("✅ [REPORTS] Monthly report: ${filteredExpenses.size} expenses")
                ApiResponse.Success(filteredExpenses)
            } else {
                ApiResponse.Error("Ошибка: ${response.code()}")
            }
        } catch (e: Exception) {
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ПОЛУЧИТЬ ОТЧЕТ ПО КАТЕГОРИЯМ
    suspend fun getCategoryReport(startDate: String? = null, endDate: String? = null): ApiResponse<Map<String, Double>> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext ApiResponse.Error("Пользователь не авторизован")

            println("📊 [REPORTS] Getting category report: $startDate - $endDate")

            val response = apiService.getExpenses(userId)

            if (response.isSuccessful) {
                val allExpenses = response.body() ?: emptyList()

                // Фильтруем по дате если нужно
                val filteredExpenses = if (startDate != null && endDate != null) {
                    allExpenses.filter { expense ->
                        expense.date >= startDate && expense.date <= endDate
                    }
                } else {
                    allExpenses
                }

                // Группируем по категориям и суммируем
                val categoryTotals = filteredExpenses.groupBy { it.category }
                    .mapValues { (_, expenses) -> expenses.sumOf { it.amount } }

                println("✅ [REPORTS] Category report: ${categoryTotals.size} categories")
                ApiResponse.Success(categoryTotals)
            } else {
                ApiResponse.Error("Ошибка: ${response.code()}")
            }
        } catch (e: Exception) {
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ПОЛУЧИТЬ СТАТИСТИКУ ЗА ПЕРИОД
    suspend fun getPeriodStats(days: Int): ApiResponse<Map<String, Any>> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext ApiResponse.Error("Пользователь не авторизован")

            println("📊 [REPORTS] Getting stats for last $days days")

            val response = apiService.getExpenses(userId)

            if (response.isSuccessful) {
                val allExpenses = response.body() ?: emptyList()

                // Вычисляем дату N дней назад
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DAY_OF_YEAR, -days)
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val startDate = dateFormat.format(calendar.time)

                // Фильтруем расходы
                val recentExpenses = allExpenses.filter { it.date >= startDate }

                val stats = mutableMapOf<String, Any>()
                stats["total_amount"] = recentExpenses.sumOf { it.amount }
                stats["expense_count"] = recentExpenses.size
                stats["average_per_day"] = if (recentExpenses.isNotEmpty()) recentExpenses.sumOf { it.amount } / days else 0.0
                stats["top_category"] = recentExpenses.groupBy { it.category }
                    .maxByOrNull { it.value.size }?.key ?: "Нет данных"

                println("✅ [REPORTS] Period stats: $stats")
                ApiResponse.Success(stats)
            } else {
                ApiResponse.Error("Ошибка: ${response.code()}")
            }
        } catch (e: Exception) {
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ТЕСТ ПОДКЛЮЧЕНИЯ
    suspend fun testConnection(): String = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext "❌ Пользователь не авторизован"

            val response = apiService.getExpenses(userId)
            "✅ Connected to Supabase. Response code: ${response.code()}"
        } catch (e: Exception) {
            "❌ Connection failed: ${e.message}"
        }
    }
}
