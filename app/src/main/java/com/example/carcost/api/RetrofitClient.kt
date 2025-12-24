package com.example.carcost.api

import android.content.Context
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val SUPABASE_URL = "https://lbeykqjcdlxyjqvljpns.supabase.co"
    private const val SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImxiZXlrcWpjZGx4eWpxdmxqcG5zIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjU5NzU4MjcsImV4cCI6MjA4MTU1MTgyN30.hY7bfrJqgGlMMkZEBI9MvAFJu5JdMtQ-enXU_Eix2DY"

    private var authManager: com.example.carcost.utils.AuthManager? = null

    // ИНИЦИАЛИЗАЦИЯ С КОНТЕКСТОМ
    fun initialize(context: Context) {
        authManager = com.example.carcost.utils.AuthManager(context)
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // ИНТЕРЦЕПТОР С ДИНАМИЧЕСКИМ ТОКОНОМ
    private val supabaseInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()

        // Получаем токен из AuthManager
        val token = authManager?.getSupabaseToken() ?: SUPABASE_KEY

        // Создаем новый запрос с заголовками
        val requestBuilder = originalRequest.newBuilder()
            .addHeader("apikey", SUPABASE_KEY)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .addHeader("Accept", "application/json")
            .addHeader("Cache-Control", "no-cache")
            .addHeader("User-Agent", "CarCostApp/1.0")

        val newRequest = requestBuilder.build()

        // Логируем запрос
        println("🌐 [NETWORK] Sending request to: ${newRequest.url}")

        try {
            val response = chain.proceed(newRequest)

            // Логируем ответ
            println("🌐 [NETWORK] Response code: ${response.code}")

            // Проверяем на ошибку авторизации
            if (response.code == 401) {
                println("🔐 [AUTH] Unauthorized response - token may be invalid")
                authManager?.clearSupabaseToken()
            }

            response
        } catch (e: IOException) {
            println("🌐 [NETWORK] IOException: ${e.message}")
            throw e
        } catch (e: Exception) {
            println("🌐 [NETWORK] Exception: ${e.message}")
            throw e
        }
    }

    // ДОПОЛНИТЕЛЬНЫЙ ИНТЕРЦЕПТОР ДЛЯ ПОВТОРНЫХ ЗАПРОСОВ
    private val retryInterceptor = Interceptor { chain ->
        var request = chain.request()
        var response: Response? = null
        var retryCount = 0
        val maxRetries = 3

        while (retryCount < maxRetries) {
            try {
                response = chain.proceed(request)
                if (response.isSuccessful || retryCount == maxRetries - 1) {
                    return@Interceptor response
                }
            } catch (e: Exception) {
                if (retryCount == maxRetries - 1) {
                    throw e
                }
            }

            retryCount++
            println("🔄 [RETRY] Retrying request ($retryCount/$maxRetries)")

            // Ждем перед повторной попыткой
            Thread.sleep(1000 * retryCount.toLong())

            // Повторяем тот же запрос
            response?.close()
        }

        response ?: throw IOException("Failed after $maxRetries retries")
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(supabaseInterceptor)
        .addInterceptor(retryInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // СЕРВИС ДЛЯ SUPABASE REST API
    val supabaseApiService: SupabaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl("$SUPABASE_URL/rest/v1/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }

    // СЕРВИС ДЛЯ SUPABASE AUTH API
    val supabaseAuthService: SupabaseAuthApiService by lazy {
        Retrofit.Builder()
            .baseUrl("$SUPABASE_URL/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseAuthApiService::class.java)
    }

    // СТАРЫЙ СЕРВИС (оставляем для совместимости)
    private const val BASE_URL = "http://192.168.0.111:4200/api/"

    private val oldOkHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(oldOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    // МЕТОДЫ ДЛЯ УПРАВЛЕНИЯ КЛИЕНТОМ
    fun updateAuthToken(token: String) {
        authManager?.saveSupabaseToken(token)
        println("🔐 [RETROFIT] Auth token updated")
    }

    fun clearAuthToken() {
        authManager?.clearSupabaseToken()
        println("🔐 [RETROFIT] Auth token cleared")
    }

    fun getCurrentAuthToken(): String? {
        return authManager?.getSupabaseToken()
    }

    fun isAuthenticated(): Boolean {
        return authManager?.isLoggedIn() ?: false
    }

    // СТАТИЧЕСКИЕ МЕТОДЫ ДЛЯ СОЗДАНИЯ КЛИЕНТОВ
    fun createSupabaseClient(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("$SUPABASE_URL/rest/v1/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    fun createAuthClient(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("$SUPABASE_URL/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    fun createOldApiClient(): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(oldOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}