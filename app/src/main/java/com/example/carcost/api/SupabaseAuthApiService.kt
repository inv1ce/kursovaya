package com.example.carcost.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface SupabaseAuthApiService {

    @POST("auth/v1/signup")
    suspend fun signUp(
        @Body request: SupabaseSignUpRequest // 🔥 Используем вашу модель
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(
        @Body request: SupabaseSignInRequest // 🔥 Используем вашу модель
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/logout")
    suspend fun signOut(
        @Header("Authorization") token: String
    ): Response<Unit>

    @GET("auth/v1/user")
    suspend fun getCurrentUser(
        @Header("Authorization") token: String
    ): Response<SupabaseUser>

    @POST("auth/v1/recover")
    suspend fun resetPassword(
        @Body request: SupabaseResetPasswordRequest // 🔥 Используем вашу модель
    ): Response<Unit>
}