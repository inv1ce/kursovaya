package com.example.carcost.api

import java.util.UUID

// Модели для Supabase Auth
data class SupabaseUser(
    val id: UUID,
    val email: String?,
    val phone: String?,
    val user_metadata: Map<String, Any>?,
    val created_at: String
) {
    fun getDisplayName(): String {
        return user_metadata?.get("full_name")?.toString() ?: email ?: "Пользователь"
    }

    fun getDisplayPhone(): String {
        return user_metadata?.get("phone")?.toString() ?: phone ?: "Не указан"
    }
}

data class AuthResponse(
    val success: Boolean,
    val user: SupabaseUser? = null,
    val error: String? = null
)

// Запросы для Supabase Auth
data class SupabaseSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>
)

data class SupabaseSignInRequest(
    val email: String,
    val password: String
)

data class SupabaseResetPasswordRequest(
    val email: String
)

// 🔥 ИСПРАВЛЕННАЯ МОДЕЛЬ ОТВЕТА
data class SupabaseAuthResponse(
    val access_token: String? = null,
    val token_type: String? = null,
    val expires_in: Int? = null,
    val refresh_token: String? = null,
    val user: SupabaseUser? = null
) {
    // 🔥 ВЫЧИСЛЯЕМОЕ СВОЙСТВО ДЛЯ СОВМЕСТИМОСТИ
    val session: SupabaseSession?
        get() = access_token?.let {
            SupabaseSession(
                access_token = it,
                refresh_token = refresh_token ?: "",
                expires_in = expires_in ?: 3600
            )
        }
}

data class SupabaseSession(
    val access_token: String,
    val refresh_token: String,
    val expires_in: Int
)

// Расширение для преобразования данных пользователя
fun SupabaseUser.toLocalUserData(): Map<String, String> {
    return mapOf(
        "id" to id.toString(),
        "email" to (email ?: ""),
        "full_name" to getDisplayName(),
        "phone" to getDisplayPhone(),
        "created_at" to created_at
    )
}