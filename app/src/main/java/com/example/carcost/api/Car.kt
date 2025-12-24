package com.example.carcost.api

data class Car(
    val id: Int? = null,
    val user_id: String,
    val plate: String,
    val model: String? = null,
    val year: Int? = null,
    val created_at: String? = null,
    val updated_at: String? = null
)

data class CarRequest(
    val user_id: String,
    val plate: String,
    val model: String? = null,
    val year: Int? = null
)