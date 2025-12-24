package com.example.carcost

import android.content.Context
import android.content.SharedPreferences
import com.example.carcost.api.Expense
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ReportsManager(private val context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("reports_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private fun getUserIdKey(): String {
        return "user_reports"
    }

    // 🔥 СОХРАНИТЬ ОТЧЕТ В ЛОКАЛЬНОЕ ХРАНИЛИЩЕ
    fun saveReport(reportName: String, data: Map<String, Any>) {
        val reports = getSavedReports().toMutableMap()
        reports[reportName] = data
        saveReportsToStorage(reports)
        println("💾 [REPORTS] Report saved: $reportName")
    }

    // 🔥 ПОЛУЧИТЬ СОХРАНЕННЫЕ ОТЧЕТЫ
    fun getSavedReports(): Map<String, Map<String, Any>> {
        val reportsJson = sharedPreferences.getString(getUserIdKey(), "{}") ?: "{}"
        val type = object : TypeToken<Map<String, Map<String, Any>>>() {}.type
        return gson.fromJson(reportsJson, type) ?: emptyMap()
    }

    // 🔥 ПОЛУЧИТЬ КОНКРЕТНЫЙ ОТЧЕТ
    fun getReport(reportName: String): Map<String, Any>? {
        return getSavedReports()[reportName]
    }

    // 🔥 УДАЛИТЬ ОТЧЕТ
    fun deleteReport(reportName: String): Boolean {
        val reports = getSavedReports().toMutableMap()
        val removed = reports.remove(reportName) != null
        if (removed) {
            saveReportsToStorage(reports)
            println("🗑️ [REPORTS] Report deleted: $reportName")
        }
        return removed
    }

    // 🔥 ГЕНЕРИРОВАТЬ МЕСЯЧНЫЙ ОТЧЕТ ИЗ ДАННЫХ
    fun generateMonthlyReport(expenses: List<Expense>, month: Int, year: Int): Map<String, Any> {
        val monthlyExpenses = expenses.filter { expense ->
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

        val report = mutableMapOf<String, Any>()
        report["report_name"] = "Отчет за ${month}.${year}"
        report["period"] = "$month.$year"
        report["total_expenses"] = monthlyExpenses.size
        report["total_amount"] = monthlyExpenses.sumOf { it.amount }
        report["average_per_day"] = if (monthlyExpenses.isNotEmpty()) {
            monthlyExpenses.sumOf { it.amount } / 30.0 // упрощенный расчет
        } else 0.0

        // Статистика по категориям
        val categoryStats = monthlyExpenses.groupBy { it.category }
            .mapValues { (_, categoryExpenses) ->
                mapOf(
                    "count" to categoryExpenses.size,
                    "total" to categoryExpenses.sumOf { it.amount },
                    "average" to if (categoryExpenses.isNotEmpty()) categoryExpenses.sumOf { it.amount } / categoryExpenses.size else 0.0
                )
            }
        report["category_stats"] = categoryStats

        // Топ-5 самых больших расходов
        val topExpenses = monthlyExpenses.sortedByDescending { it.amount }.take(5)
            .map { expense ->
                mapOf(
                    "date" to expense.date,
                    "category" to expense.category,
                    "amount" to expense.amount,
                    "description" to (expense.description ?: "") // Исправил здесь
                )
            }
        report["top_expenses"] = topExpenses

        return report
    }

    // 🔥 ГЕНЕРИРОВАТЬ ОТЧЕТ ПО КАТЕГОРИЯМ
    fun generateCategoryReport(expenses: List<Expense>, startDate: String, endDate: String): Map<String, Any> {
        val filteredExpenses = expenses.filter { it.date in startDate..endDate }

        val report = mutableMapOf<String, Any>()
        report["report_name"] = "Отчет по категориям ($startDate - $endDate)"
        report["period"] = "$startDate - $endDate"

        // Группировка по категориям
        val categoryData = filteredExpenses.groupBy { it.category }
            .mapValues { (_, categoryExpenses) ->
                mapOf(
                    "count" to categoryExpenses.size,
                    "total" to categoryExpenses.sumOf { it.amount },
                    "percentage" to if (filteredExpenses.isNotEmpty()) {
                        (categoryExpenses.sumOf { it.amount } / filteredExpenses.sumOf { it.amount }) * 100
                    } else 0.0
                )
            }
            .toList()
            .sortedByDescending { (_, data) -> (data["total"] as Double) }
            .toMap()

        report["category_data"] = categoryData
        report["total_for_period"] = filteredExpenses.sumOf { it.amount }

        return report
    }

    // 🔥 ЭКСПОРТ ОТЧЕТА В ТЕКСТОВЫЙ ФОРМАТ
    fun exportReportToText(report: Map<String, Any>): String {
        val builder = StringBuilder()

        builder.appendln("=".repeat(50))
        builder.appendln(report["report_name"] ?: "Отчет")
        builder.appendln("=".repeat(50))
        builder.appendln()

        // Основная информация
        builder.appendln("ОСНОВНАЯ ИНФОРМАЦИЯ:")
        builder.appendln("Период: ${report["period"]}")
        builder.appendln("Всего расходов: ${report["total_expenses"] ?: 0}")
        builder.appendln("Общая сумма: ${report["total_amount"] ?: 0} ₽")

        // Статистика по категориям
        if (report.containsKey("category_stats")) {
            val categoryStats = report["category_stats"] as? Map<String, Map<String, Any>>
            if (categoryStats != null && categoryStats.isNotEmpty()) {
                builder.appendln()
                builder.appendln("СТАТИСТИКА ПО КАТЕГОРИЯМ:")
                categoryStats.forEach { (category, stats) ->
                    builder.appendln("  $category:")
                    builder.appendln("    Количество: ${stats["count"]}")
                    builder.appendln("    Сумма: ${stats["total"]} ₽")
                    builder.appendln("    Среднее: ${stats["average"]} ₽")
                }
            }
        }

        // Топ расходов
        if (report.containsKey("top_expenses")) {
            val topExpenses = report["top_expenses"] as? List<Map<String, Any>>
            if (topExpenses != null && topExpenses.isNotEmpty()) {
                builder.appendln()
                builder.appendln("САМЫЕ КРУПНЫЕ РАСХОДЫ:")
                topExpenses.forEachIndexed { index, expense ->
                    builder.appendln("  ${index + 1}. ${expense["date"]} - ${expense["category"]}")
                    builder.appendln("     Сумма: ${expense["amount"]} ₽")
                    val description = expense["description"] as? String
                    if (!description.isNullOrEmpty()) {
                        builder.appendln("     Описание: $description")
                    }
                }
            }
        }

        builder.appendln()
        builder.appendln("Сгенерировано: ${SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())}")

        return builder.toString()
    }

    private fun saveReportsToStorage(reports: Map<String, Map<String, Any>>) {
        val reportsJson = gson.toJson(reports)
        sharedPreferences.edit().putString(getUserIdKey(), reportsJson).apply()
    }

    // 🔥 ОЧИСТИТЬ ВСЕ ОТЧЕТЫ
    fun clearAllReports() {
        sharedPreferences.edit().remove(getUserIdKey()).apply()
        println("🧹 [REPORTS] All reports cleared")
    }
}