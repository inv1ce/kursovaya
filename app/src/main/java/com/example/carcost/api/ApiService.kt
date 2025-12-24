package com.example.carcost.api

import retrofit2.Call
import retrofit2.http.*

interface ApiService {
    // Аутентификация (без изменений)
    @POST("auth/register")
    fun register(@Body request: RegisterRequest): Call<RegisterResponse>

    @POST("auth/login")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    // РАСШИРЕННАЯ АВТОРИЗАЦИЯ (без изменений)
    @POST("auth/forgot-password")
    fun forgotPassword(@Body request: ForgotPasswordRequest): Call<BaseResponse>

    @POST("auth/reset-password")
    fun resetPassword(@Body request: ResetPasswordRequest): Call<BaseResponse>

    @POST("auth/change-password")
    fun changePassword(@Body request: ChangePasswordRequest): Call<BaseResponse>

    @POST("auth/verify-email")
    fun verifyEmail(@Body request: VerifyEmailRequest): Call<BaseResponse>

    @POST("auth/logout")
    fun logout(@Body request: LogoutRequest): Call<BaseResponse>

    @GET("users/profile")
    fun getCurrentUserProfile(): Call<UserProfileResponse>
}