package com.example.carcost.supabase

import android.content.Context
import com.example.carcost.api.*
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

class CarsRepository(private val context: Context) {

    private val apiService = RetrofitClient.supabaseApiService
    private val authManager = AuthManager(context)

    // 🔥 ПОЛУЧИТЬ ВСЕ АВТОМОБИЛИ ПОЛЬЗОВАТЕЛЯ - ИСПРАВЛЕННАЯ ВЕРСИЯ
    suspend fun getUserCars(): ApiResponse<List<Car>> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getSupabaseUserId() ?: authManager.getUserId()
            if (userId.isEmpty()) return@withContext ApiResponse.Error("Пользователь не авторизован")

            println("🚗 [CARS] Getting cars for user: $userId")

            // 🔥 ИСПРАВЛЕНИЕ: Используем правильный синтаксис для фильтрации по UUID
            // Для PostgREST UUID должен быть в кавычках или использовать eq. префикс
            val response: Response<List<Car>> = try {
                // Способ 1: Используем правильный формат фильтра
                apiService.getCars(userId = "eq.$userId")
            } catch (e: Exception) {
                // Способ 2: Пробуем альтернативный подход
                println("❌ [CARS] First method failed, trying alternative: ${e.message}")
                try {
                    // Используем прямой HTTP запрос через OkHttp
                    getCarsDirectly(userId)
                } catch (e2: Exception) {
                    return@withContext ApiResponse.Error("Ошибка получения автомобилей: ${e2.message}")
                }
            }

            if (response.isSuccessful) {
                val cars = response.body() ?: emptyList()
                println("✅ [CARS] Retrieved ${cars.size} cars")
                ApiResponse.Success(cars)
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("❌ [CARS] Failed: $errorCode - $errorBody")

                val errorMsg = when (errorCode) {
                    400 -> "Ошибка запроса. Проверьте синтаксис фильтра."
                    401 -> "Ошибка авторизации"
                    403 -> "Нет доступа к данным"
                    404 -> "Данные не найдены"
                    500 -> "Внутренняя ошибка сервера"
                    else -> "Ошибка: $errorCode"
                }

                ApiResponse.Error("$errorMsg: $errorBody")
            }
        } catch (e: Exception) {
            println("❌ [CARS] Exception: ${e.message}")
            e.printStackTrace()
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 АЛЬТЕРНАТИВНЫЙ МЕТОД: Прямой запрос через OkHttp
    private suspend fun getCarsDirectly(userId: String): Response<List<Car>> {
        return withContext(Dispatchers.IO) {
            try {
                println("🚗 [CARS] Using direct HTTP request for user: $userId")

                val token = authManager.getSupabaseToken()
                val client = RetrofitClient.createSupabaseClient()
                    .create(SupabaseApiService::class.java)

                // Пробуем разные форматы фильтра
                val response1 = client.getCars(userId = "eq.$userId")
                if (response1.isSuccessful) {
                    return@withContext response1
                }

                // Если не сработало, пробуем с кавычками
                val response2 = client.getCars(userId = "eq.\"$userId\"")
                if (response2.isSuccessful) {
                    return@withContext response2
                }

                // Последняя попытка: без фильтра (получаем все автомобили и фильтруем локально)
                val allCarsResponse = client.getCars()
                if (allCarsResponse.isSuccessful) {
                    val allCars = allCarsResponse.body() ?: emptyList()
                    val userCars = allCars.filter { it.user_id == userId }

                    // Создаем моковый Response с отфильтрованными данными
                    return@withContext Response.success(userCars)
                }

                throw Exception("All methods failed")
            } catch (e: Exception) {
                throw e
            }
        }
    }

    // 🔥 СОЗДАТЬ АВТОМОБИЛЬ
    suspend fun createCar(car: Car): ApiResponse<Car> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getSupabaseUserId() ?: authManager.getUserId()
            if (userId.isEmpty()) return@withContext ApiResponse.Error("Пользователь не авторизован")

            println("🚗 [CARS] Creating car: $car")

            val carRequest = CarRequest(
                user_id = userId,
                plate = car.plate,
                model = car.model,
                year = car.year
            )

            val response = apiService.createCar(carRequest)

            if (response.isSuccessful) {
                val createdCar = response.body()?.firstOrNull()
                println("✅ [CARS] Car created successfully: $createdCar")
                ApiResponse.Success(createdCar ?: car)
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("❌ [CARS] Failed to create car: $errorCode - $errorBody")
                ApiResponse.Error("Ошибка создания: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [CARS] Exception creating car: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ОБНОВИТЬ АВТОМОБИЛЬ
    suspend fun updateCar(carId: Int, car: Car): ApiResponse<Car> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getSupabaseUserId() ?: authManager.getUserId()
            println("🚗 [CARS] Updating car $carId: $car")

            val carRequest = CarRequest(
                user_id = userId,
                plate = car.plate,
                model = car.model,
                year = car.year
            )

            val response = apiService.updateCar("eq.$carId", carRequest)

            if (response.isSuccessful) {
                val updatedCar = response.body()?.firstOrNull()
                println("✅ [CARS] Car updated successfully")
                ApiResponse.Success(updatedCar ?: car)
            } else {
                val errorCode = response.code()
                println("❌ [CARS] Failed to update car: $errorCode")
                ApiResponse.Error("Ошибка обновления: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [CARS] Exception updating car: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 УДАЛИТЬ АВТОМОБИЛЬ
    suspend fun deleteCar(carId: Int): ApiResponse<Boolean> = withContext(Dispatchers.IO) {
        try {
            println("🚗 [CARS] Deleting car: $carId")

            val response = apiService.deleteCar("eq.$carId")

            if (response.isSuccessful) {
                println("✅ [CARS] Car deleted successfully")
                ApiResponse.Success(true)
            } else {
                val errorCode = response.code()
                println("❌ [CARS] Failed to delete car: $errorCode")
                ApiResponse.Error("Ошибка удаления: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [CARS] Exception deleting car: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ПОЛУЧИТЬ СТАТИСТИКУ ПО АВТОМОБИЛЮ
    data class CarStatistics(
        val totalExpenses: Double,
        val expenseCount: Int,
        val lastExpenseDate: String?,
        val firstExpenseDate: String?,
        val topCategory: String?
    )

    suspend fun getCarStatistics(carId: Int): ApiResponse<CarStatistics> = withContext(Dispatchers.IO) {
        try {
            println("🚗 [CARS] Getting statistics for car: $carId")

            // Получаем все расходы для автомобиля
            val response = apiService.getExpensesByCar(carId)

            if (response.isSuccessful) {
                val expenses = response.body() ?: emptyList()

                val statistics = CarStatistics(
                    totalExpenses = expenses.sumOf { it.amount },
                    expenseCount = expenses.size,
                    lastExpenseDate = expenses.maxByOrNull { it.date }?.date,
                    firstExpenseDate = expenses.minByOrNull { it.date }?.date,
                    topCategory = expenses.groupBy { it.category }
                        .maxByOrNull { it.value.size }?.key
                )

                println("✅ [CARS] Retrieved statistics for car: $carId")
                ApiResponse.Success(statistics)
            } else {
                val errorCode = response.code()
                println("❌ [CARS] Failed to get car statistics: $errorCode")
                ApiResponse.Error("Ошибка: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [CARS] Exception getting car statistics: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ТЕСТ ПОДКЛЮЧЕНИЯ
    suspend fun testConnection(): String = withContext(Dispatchers.IO) {
        try {
            // Простой тест запроса без фильтров
            val response = apiService.getCars()
            "✅ Connected to Supabase. Response code: ${response.code()}"
        } catch (e: Exception) {
            "❌ Connection failed: ${e.message}"
        }
    }
}