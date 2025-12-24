package com.example.carcost.api

data class ExpenseCategory(
    val id: Int,
    val name: String,
    val emoji: String,
    var isSelected: Boolean = false
) {
    companion object {
        fun getCarExpenseCategories(): List<ExpenseCategory> {
            return listOf(
                ExpenseCategory(1, "Топливо", "⛽", true),
                ExpenseCategory(2, "Ремонт", "🔧", false),
                ExpenseCategory(3, "Страховка", "🛡️", false),
                ExpenseCategory(4, "Мойка", "🧼", false),
                ExpenseCategory(5, "Штрафы", "🚔", false),
                ExpenseCategory(6, "Шины", "🛞", false),
                ExpenseCategory(7, "Масло", "🛢️", false),
                ExpenseCategory(8, "ТО", "📝", false),
                ExpenseCategory(9, "Парковка", "🚗", false),
                ExpenseCategory(10, "Прочее", "💡", false)
            )
        }

        // Проверка, что категория валидна
        fun isValidCategory(category: String): Boolean {
            val validCategories = listOf(
                "Топливо", "Ремонт", "Страховка", "Мойка",
                "Штрафы", "Шины", "Масло", "ТО",
                "Парковка", "Прочее"
            )
            return category in validCategories
        }

        // Получение emoji по названию категории
        fun getEmojiForCategory(category: String): String {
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
    }
}