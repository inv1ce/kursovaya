package com.example.carcost.api

data class ExpenseRequest(
    val category: String,
    val amount: Double,
    val date: String,
    val description: String? = null,
    val receipt_url: String? = null,
    val car_id: Int? = null,
    val user_id: String
)