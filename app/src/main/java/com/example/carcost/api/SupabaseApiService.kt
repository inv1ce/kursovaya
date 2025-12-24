package com.example.carcost.api

import retrofit2.Response
import retrofit2.http.*

interface SupabaseApiService {
    // 🔥 РАСХОДЫ - С JOIN для автомобилей
    @GET("expenses")
    suspend fun getExpenses(
        @Query("select") select: String = "*,car:cars(*)",
        @Query("order") order: String = "date.desc,created_at.desc"
    ): Response<List<Expense>>

    @GET("expenses")
    suspend fun getExpensesByCategory(
        @Query("category") category: String,
        @Query("select") select: String = "*,car:cars(*)"
    ): Response<List<Expense>>

    @GET("expenses")
    suspend fun searchExpenses(
        @Query("category") category: String? = null,
        @Query("date") date: String? = null,
        @Query("car_id") carId: Int? = null,
        @Query("select") select: String = "*,car:cars(*)"
    ): Response<List<Expense>>

    @GET("expenses")
    suspend fun getExpensesByUser(
        @Query("user_id") userId: String,
        @Query("select") select: String = "*,car:cars(*)",
        @Query("order") order: String = "date.desc"
    ): Response<List<Expense>>

    // ИСПРАВЛЕНИЕ: Используем ExpenseRequest вместо Map
    @POST("expenses")
    @Headers("Prefer: return=representation")
    suspend fun createExpense(
        @Body expense: ExpenseRequest
    ): Response<List<Expense>>

    @PATCH("expenses")
    @Headers("Prefer: return=representation")
    suspend fun updateExpense(
        @Query("id") id: String,
        @Body expense: ExpenseRequest
    ): Response<List<Expense>>

    @DELETE("expenses")
    suspend fun deleteExpense(
        @Query("id") id: String
    ): Response<Void>

    // 🔥 АВТОМОБИЛИ - ИСПРАВЛЕННАЯ ВЕРСИЯ
    @GET("cars")
    suspend fun getCars(
        @Query("user_id") userId: String = "",
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<Car>>

    @GET("cars")
    suspend fun getCarById(
        @Query("id") id: String,
        @Query("select") select: String = "*"
    ): Response<List<Car>>

    @POST("cars")
    @Headers("Prefer: return=representation")
    suspend fun createCar(
        @Body car: CarRequest
    ): Response<List<Car>>

    @PATCH("cars")
    @Headers("Prefer: return=representation")
    suspend fun updateCar(
        @Query("id") id: String,
        @Body car: CarRequest
    ): Response<List<Car>>

    @DELETE("cars")
    suspend fun deleteCar(
        @Query("id") id: String
    ): Response<Void>

    // 🔥 PROFILES
    @GET("profiles")
    suspend fun getProfile(
        @Query("id") userId: String,
        @Query("select") select: String = "*"
    ): Response<List<UserProfileResponse>>

    @PATCH("profiles")
    @Headers("Prefer: return=representation")
    suspend fun updateProfile(
        @Query("id") userId: String,
        @Body profile: Map<String, Any>
    ): Response<List<UserProfileResponse>>

    @POST("profiles")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun createOrUpdateProfile(
        @Body profile: Map<String, Any>
    ): Response<List<UserProfileResponse>>

    // 🔥 Дополнительные методы для работы с расходами по автомобилю
    @GET("expenses")
    suspend fun getExpensesByCar(
        @Query("car_id") carId: Int,
        @Query("select") select: String = "*,car:cars(*)",
        @Query("order") order: String = "date.desc"
    ): Response<List<Expense>>
}