package com.example.carcost.pdf

import com.example.carcost.api.Car
import com.example.carcost.api.Expense
import java.text.SimpleDateFormat
import java.util.*

data class PdfReport(
    val title: String,
    val period: String,
    val totalAmount: Double,
    val totalExpenses: Int,
    val averagePerDay: Double,
    val expenses: List<Expense>,
    val cars: List<Car> = emptyList(),
    val categoryStats: Map<String, Double> = emptyMap(),
    val generatedDate: String = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
)

data class ReportOptions(
    val includeExpenses: Boolean = true,
    val includeStatistics: Boolean = true,
    val includeCars: Boolean = false,
    val groupByCategory: Boolean = false,
    val startDate: String? = null,
    val endDate: String? = null,
    val selectedCategories: List<String> = emptyList(),
    val selectedCars: List<Int> = emptyList()
)