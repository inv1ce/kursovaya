package com.example.carcost.api

import java.text.SimpleDateFormat
import java.util.*

data class Expense(
    val id: Int? = null,
    val category: String,
    val amount: Double,
    val date: String, // "yyyy-MM-dd"
    val description: String? = null,
    val receipt_url: String? = null,
    val car_id: Int? = null,
    val user_id: String,
    val created_at: String? = null,
    val car: Car? = null // Для JOIN запросов
) {
    fun getFormattedAmount(): String = "%.2f ₽".format(amount)

    fun getFormattedDate(): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val parsedDate = inputFormat.parse(date)
            outputFormat.format(parsedDate ?: Date())
        } catch (e: Exception) {
            date
        }
    }

    fun getCategoryEmoji(): String {
        return when (category) {
            "Топливо" -> "⛽"
            "Ремонт" -> "🔧"
            "Страховка" -> "🛡️"
            "Мойка" -> "🧼"
            "Штрафы" -> "🚔"
            "Шины" -> "🛞"
            "Масло" -> "🛢️"
            "ТО" -> "📝"
            "Парковка" -> "🚗"
            "Прочее" -> "💡"
            else -> "💡"
        }
    }

    fun getValidCategory(): String {
        val validCategories = listOf(
            "Топливо", "Ремонт", "Страховка", "Мойка",
            "Штрафы", "Шины", "Масло", "ТО",
            "Парковка", "Прочее"
        )

        return if (category in validCategories) {
            category
        } else {
            "Прочее"
        }
    }

    fun toExpenseRequest(): ExpenseRequest {
        return ExpenseRequest(
            category = getValidCategory(),
            amount = amount,
            date = date,
            description = description,
            receipt_url = receipt_url,
            car_id = car_id,
            user_id = user_id
        )
    }
}