package com.example.carcost.api

data class UserProfile(
    val userId: Int,
    val fullName: String,
    val email: String,
    val phone: String,
    val avatarUrl: String? = null,
    val registrationDate: String,
    val ticketsCount: Int = 0,
    val favoriteCategories: List<String> = emptyList(),
    val totalSpent: Double = 0.0
)

data class UserSettings(
    val notificationsEnabled: Boolean = true,
    val reminderIntervals: List<Int> = listOf(24, 12, 6, 3, 1), // часы до события
    val theme: String = "system", // "light", "dark", "system"
    val language: String = "ru",
    val biometricAuth: Boolean = false
)

data class PurchaseHistory(
    val ticketId: Int,
    val eventTitle: String,
    val eventDate: String,
    val seats: List<String>,
    val totalPrice: Double,
    val purchaseDate: String,
    val status: String // "active", "used", "cancelled"
)
