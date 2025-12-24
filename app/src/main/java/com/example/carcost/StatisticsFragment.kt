package com.example.carcost

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.carcost.api.ApiResponse
import com.example.carcost.api.Expense
import com.example.carcost.supabase.ExpensesRepository
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class StatisticsFragment : Fragment() {

    private lateinit var tvTotalSpent: TextView
    private lateinit var tvAveragePerDay: TextView
    private lateinit var tvMostExpensive: TextView
    private lateinit var tvMostFrequentCategory: TextView

    private lateinit var authManager: AuthManager
    private lateinit var expensesRepository: ExpensesRepository

    private var allExpenses = listOf<Expense>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_statistics, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        expensesRepository = ExpensesRepository(requireContext())
        initViews(view)
        loadStatistics()
    }

    private fun initViews(view: View) {
        tvTotalSpent = view.findViewById(R.id.tvTotalSpent)
        tvAveragePerDay = view.findViewById(R.id.tvAveragePerDay)
        tvMostExpensive = view.findViewById(R.id.tvMostExpensive)
        tvMostFrequentCategory = view.findViewById(R.id.tvMostFrequentCategory)
    }

    private fun loadStatistics() {
        if (!authManager.isLoggedIn()) {
            showError("Требуется авторизация")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                println("📊 [STATISTICS] Loading statistics...")
                val result = expensesRepository.getUserExpenses()

                requireActivity().runOnUiThread {
                    when (result) {
                        is ApiResponse.Success -> {
                            allExpenses = result.data
                            println("✅ [STATISTICS] Loaded ${allExpenses.size} expenses")
                            updateStatisticsUI()
                        }
                        is ApiResponse.Error -> {
                            showError("Ошибка загрузки: ${result.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    showError("Ошибка: ${e.message}")
                }
            }
        }
    }

    private fun updateStatisticsUI() {
        if (allExpenses.isEmpty()) {
            showEmptyState()
            return
        }

        // 1. Общая сумма
        val totalAmount = allExpenses.sumOf { it.amount }
        tvTotalSpent.text = "%.2f ₽".format(totalAmount)

        // 2. Средний расход в день
        val averagePerDay = calculateAveragePerDay(allExpenses)
        tvAveragePerDay.text = "%.2f ₽".format(averagePerDay)

        // 3. Самый дорогой расход
        val mostExpensive = allExpenses.maxByOrNull { it.amount }
        tvMostExpensive.text = if (mostExpensive != null) {
            "${mostExpensive.getCategoryEmoji()} ${mostExpensive.amount} ₽"
        } else {
            "Нет данных"
        }

        // 4. Самая частая категория
        val mostFrequentCategory = findMostFrequentCategory(allExpenses)
        tvMostFrequentCategory.text = mostFrequentCategory
    }

    private fun calculateAveragePerDay(expenses: List<Expense>): Double {
        if (expenses.isEmpty()) return 0.0

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        // Находим самую раннюю и самую позднюю дату
        val dates = expenses.mapNotNull {
            try { dateFormat.parse(it.date) } catch (e: Exception) { null }
        }

        if (dates.isEmpty()) return 0.0

        val minDate = dates.minOrNull() ?: return 0.0
        val maxDate = dates.maxOrNull() ?: return 0.0

        // Количество дней между датами
        val diffInDays = (maxDate.time - minDate.time) / (1000 * 60 * 60 * 24)
        val days = if (diffInDays == 0L) 1.0 else diffInDays.toDouble()

        val totalAmount = expenses.sumOf { it.amount }
        return totalAmount / days
    }

    private fun findMostFrequentCategory(expenses: List<Expense>): String {
        if (expenses.isEmpty()) return "Нет данных"

        val categoryCounts = expenses.groupingBy { it.category }.eachCount()
        return categoryCounts.maxByOrNull { it.value }?.key ?: "Нет данных"
    }

    private fun showEmptyState() {
        tvTotalSpent.text = "0 ₽"
        tvAveragePerDay.text = "0 ₽"
        tvMostExpensive.text = "Нет данных"
        tvMostFrequentCategory.text = "Нет данных"
    }

    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    private fun showExpenseDetails(expense: Expense) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("${expense.getCategoryEmoji()} ${expense.category}")
            .setMessage(
                """
                💰 Сумма: ${expense.getFormattedAmount()}
                📅 Дата: ${expense.getFormattedDate()}
                ${if (expense.car != null) "🚗 Авто: ${expense.car.plate}\n" else ""}
                ${if (!expense.description.isNullOrEmpty()) "📝 Описание: ${expense.description}\n" else ""}
                """.trimIndent()
            )
            .setPositiveButton("Закрыть", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (authManager.isLoggedIn()) {
            loadStatistics()
        }
    }
}