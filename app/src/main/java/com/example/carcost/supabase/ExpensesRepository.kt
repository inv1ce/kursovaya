package com.example.carcost.supabase

import android.content.Context
import com.example.carcost.api.*
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ExpensesRepository(private val context: Context) {

    private val apiService = RetrofitClient.supabaseApiService
    private val authManager = AuthManager(context)

    // 🔥 ПОЛУЧИТЬ ВСЕ РАСХОДЫ ПОЛЬЗОВАТЕЛЯ (с информацией об автомобилях)
    suspend fun getUserExpenses(): ApiResponse<List<Expense>> = withContext(Dispatchers.IO) {
        try {
            println("📥 [EXPENSES] Getting expenses for current user")

            val response = apiService.getExpenses()

            if (response.isSuccessful) {
                val expenses = response.body() ?: emptyList()
                println("✅ [EXPENSES] Retrieved ${expenses.size} expenses")
                ApiResponse.Success(expenses)
            } else {
                val errorMsg = "Ошибка: ${response.code()}"
                println("❌ [EXPENSES] Failed: $errorMsg")
                ApiResponse.Error(errorMsg)
            }
        } catch (e: Exception) {
            println("❌ [EXPENSES] Exception: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ПОЛУЧИТЬ РАСХОДЫ ПО КАТЕГОРИИ
    suspend fun getExpensesByCategory(category: String): ApiResponse<List<Expense>> = withContext(Dispatchers.IO) {
        try {
            println("📥 [EXPENSES] Getting expenses for category: $category")

            // Проверяем валидность категории
            if (!ExpenseCategory.isValidCategory(category)) {
                return@withContext ApiResponse.Error("Недопустимая категория: $category")
            }

            val response = apiService.getExpensesByCategory(category)

            if (response.isSuccessful) {
                val expenses = response.body() ?: emptyList()
                println("✅ [EXPENSES] Retrieved ${expenses.size} expenses for category: $category")
                ApiResponse.Success(expenses)
            } else {
                ApiResponse.Error("Ошибка: ${response.code()}")
            }
        } catch (e: Exception) {
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 СОЗДАТЬ НОВЫЙ РАСХОД
    suspend fun createExpense(expense: Expense): ApiResponse<Expense> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getSupabaseUserId() ?: authManager.getUserId()
            if (userId.isEmpty()) return@withContext ApiResponse.Error("Пользователь не авторизован")

            println("➕ [EXPENSES] Creating expense: $expense")

            // 🔥 Проверяем категорию перед отправкой
            val validCategories = listOf(
                "Топливо", "Ремонт", "Страховка", "Мойка",
                "Штрафы", "Шины", "Масло", "ТО",
                "Парковка", "Прочее"
            )

            if (expense.category !in validCategories) {
                println("❌ [EXPENSES] Invalid category: ${expense.category}")
                return@withContext ApiResponse.Error("Недопустимая категория: ${expense.category}. Используйте одну из: ${validCategories.joinToString(", ")}")
            }

            // 🔥 СОЗДАЕМ ExpenseRequest
            val expenseRequest = ExpenseRequest(
                category = expense.category,
                amount = expense.amount,
                date = expense.date,
                description = expense.description,
                receipt_url = expense.receipt_url,
                car_id = expense.car_id,
                user_id = userId
            )

            println("📤 [EXPENSES] Sending ExpenseRequest: $expenseRequest")
            val response = apiService.createExpense(expenseRequest)

            if (response.isSuccessful) {
                val createdExpense = response.body()?.firstOrNull()
                println("✅ [EXPENSES] Expense created successfully: $createdExpense")
                ApiResponse.Success(createdExpense ?: expense)
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("❌ [EXPENSES] Failed to create expense: $errorCode - $errorBody")

                // 🔥 РАСШИФРОВКА ОШИБОК SUPABASE
                val errorMessage = when (errorCode) {
                    400 -> {
                        when {
                            errorBody.contains("expenses_category_check") ||
                                    errorBody.contains("category_check") ->
                                "Ошибка: Недопустимая категория расхода. Используйте одну из: Топливо, Ремонт, Страховка, Мойка, Штрафы, Шины, Масло, ТО, Парковка, Прочее"
                            errorBody.contains("invalid input syntax") -> "Неверный формат данных"
                            errorBody.contains("violates check constraint") -> "Ошибка проверки данных (например, сумма ≤ 0)"
                            errorBody.contains("23514") -> "Ошибка проверки данных категории"
                            else -> "Ошибка валидации данных. Проверьте поля."
                        }
                    }
                    401 -> "Ошибка авторизации. Войдите снова."
                    403 -> "Нет прав на создание записи (проверьте RLS политики)."
                    404 -> "Таблица или эндпоинт не найден."
                    409 -> "Конфликт данных."
                    422 -> "Неверный формат JSON данных."
                    500 -> "Внутренняя ошибка сервера Supabase."
                    503 -> "Сервис временно недоступен."
                    else -> "Ошибка сервера: $errorCode"
                }

                ApiResponse.Error(errorMessage)
            }
        } catch (e: Exception) {
            println("❌ [EXPENSES] Exception creating expense: ${e.message}")
            e.printStackTrace()
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ОБНОВИТЬ РАСХОД
    suspend fun updateExpense(expenseId: Int, expense: Expense): ApiResponse<Expense> = withContext(Dispatchers.IO) {
        try {
            println("✏️ [EXPENSES] Updating expense $expenseId: $expense")

            // 🔥 Проверяем категорию перед отправкой
            val validCategories = listOf(
                "Топливо", "Ремонт", "Страховка", "Мойка",
                "Штрафы", "Шины", "Масло", "ТО",
                "Парковка", "Прочее"
            )

            if (expense.category !in validCategories) {
                println("❌ [EXPENSES] Invalid category for update: ${expense.category}")
                return@withContext ApiResponse.Error("Недопустимая категория: ${expense.category}")
            }

            // 🔥 СОЗДАЕМ ExpenseRequest для обновления
            val expenseRequest = ExpenseRequest(
                category = expense.category,
                amount = expense.amount,
                date = expense.date,
                description = expense.description,
                receipt_url = expense.receipt_url,
                car_id = expense.car_id,
                user_id = expense.user_id
            )

            val response = apiService.updateExpense("eq.$expenseId", expenseRequest)

            if (response.isSuccessful) {
                val updatedExpense = response.body()?.firstOrNull()
                println("✅ [EXPENSES] Expense updated successfully")
                ApiResponse.Success(updatedExpense ?: expense)
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("❌ [EXPENSES] Failed to update expense: $errorCode - $errorBody")
                ApiResponse.Error("Ошибка обновления: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [EXPENSES] Exception updating expense: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 УДАЛИТЬ РАСХОД
    suspend fun deleteExpense(expenseId: Int): ApiResponse<Boolean> = withContext(Dispatchers.IO) {
        try {
            println("🗑️ [EXPENSES] Deleting expense: $expenseId")

            val response = apiService.deleteExpense("eq.$expenseId")

            if (response.isSuccessful) {
                println("✅ [EXPENSES] Expense deleted successfully")
                ApiResponse.Success(true)
            } else {
                val errorCode = response.code()
                println("❌ [EXPENSES] Failed to delete expense: $errorCode")
                ApiResponse.Error("Ошибка удаления: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [EXPENSES] Exception deleting expense: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ПОИСК РАСХОДОВ
    suspend fun searchExpenses(category: String? = null, date: String? = null, carId: Int? = null): ApiResponse<List<Expense>> = withContext(Dispatchers.IO) {
        try {
            println("🔍 [EXPENSES] Searching expenses - category: $category, date: $date, carId: $carId")

            // Проверяем категорию если указана
            if (category != null && !ExpenseCategory.isValidCategory(category)) {
                return@withContext ApiResponse.Error("Недопустимая категория для поиска: $category")
            }

            val response = apiService.searchExpenses(category, date, carId)

            if (response.isSuccessful) {
                val expenses = response.body() ?: emptyList()
                println("✅ [EXPENSES] Found ${expenses.size} expenses")
                ApiResponse.Success(expenses)
            } else {
                val errorCode = response.code()
                println("❌ [EXPENSES] Search failed: $errorCode")
                ApiResponse.Error("Ошибка поиска: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [EXPENSES] Exception searching expenses: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 АВТОМОБИЛИ - ИСПРАВЛЕННАЯ ВЕРСИЯ
    suspend fun getUserCars(): ApiResponse<List<Car>> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getSupabaseUserId() ?: authManager.getUserId()
            if (userId.isEmpty()) return@withContext ApiResponse.Error("Пользователь не авторизован")

            println("🚗 [CARS] Getting cars for user: $userId")

            // 🔥 ИСПРАВЛЕНИЕ: Правильный формат для UUID
            val response = apiService.getCars(userId = "eq.$userId")

            if (response.isSuccessful) {
                val cars = response.body() ?: emptyList()
                println("✅ [CARS] Retrieved ${cars.size} cars")
                ApiResponse.Success(cars)
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("❌ [CARS] Failed: $errorCode - $errorBody")

                // Если ошибка 400, пробуем альтернативный метод
                if (errorCode == 400) {
                    return@withContext tryAlternativeCarRequest(userId)
                }

                ApiResponse.Error("Ошибка: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [CARS] Exception: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 АЛЬТЕРНАТИВНЫЙ МЕТОД ДЛЯ ЗАПРОСА АВТОМОБИЛЕЙ
    private suspend fun tryAlternativeCarRequest(userId: String): ApiResponse<List<Car>> {
        return withContext(Dispatchers.IO) {
            try {
                println("🚗 [CARS] Trying alternative method for user: $userId")

                // Пробуем разные форматы фильтра
                val formats = listOf(
                    "eq.$userId",
                    "eq.\"$userId\"",
                    "eq.{$userId}",
                    userId  // Без фильтра, будем фильтровать локально
                )

                for (format in formats) {
                    try {
                        val response = apiService.getCars(userId = format)
                        if (response.isSuccessful) {
                            val allCars = response.body() ?: emptyList()

                            // Если использовали фильтр, возвращаем результат
                            if (format != userId) {
                                println("✅ [CARS] Alternative method worked with format: $format")
                                return@withContext ApiResponse.Success(allCars)
                            }

                            // Если нет фильтра, фильтруем локально
                            val userCars = allCars.filter { it.user_id == userId }
                            println("✅ [CARS] Filtered ${userCars.size} cars locally from ${allCars.size} total")
                            return@withContext ApiResponse.Success(userCars)
                        }
                    } catch (e: Exception) {
                        println("❌ [CARS] Format $format failed: ${e.message}")
                    }
                }

                ApiResponse.Error("Все методы запроса автомобилей не сработали")
            } catch (e: Exception) {
                ApiResponse.Error("Альтернативный метод тоже не сработал: ${e.message}")
            }
        }
    }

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

    // 🔥 ПОЛУЧИТЬ РАСХОДЫ ПО АВТОМОБИЛЮ
    suspend fun getExpensesByCar(carId: Int): ApiResponse<List<Expense>> = withContext(Dispatchers.IO) {
        try {
            println("🚗 [EXPENSES] Getting expenses for car: $carId")

            val response = apiService.getExpensesByCar(carId)

            if (response.isSuccessful) {
                val expenses = response.body() ?: emptyList()
                println("✅ [EXPENSES] Retrieved ${expenses.size} expenses for car: $carId")
                ApiResponse.Success(expenses)
            } else {
                val errorCode = response.code()
                println("❌ [EXPENSES] Failed to get car expenses: $errorCode")
                ApiResponse.Error("Ошибка: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [EXPENSES] Exception getting car expenses: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ТЕСТ ПОДКЛЮЧЕНИЯ
    suspend fun testConnection(): String = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getExpenses()
            "✅ Connected to Supabase. Response code: ${response.code()}"
        } catch (e: Exception) {
            "❌ Connection failed: ${e.message}"
        }
    }

    // 🔥 ДОПОЛНИТЕЛЬНЫЙ МЕТОД: Получить расходы по пользователю
    suspend fun getExpensesByUser(userId: String): ApiResponse<List<Expense>> = withContext(Dispatchers.IO) {
        try {
            println("📥 [EXPENSES] Getting expenses for user: $userId")

            val response = apiService.getExpensesByUser(userId)

            if (response.isSuccessful) {
                val expenses = response.body() ?: emptyList()
                println("✅ [EXPENSES] Retrieved ${expenses.size} expenses for user: $userId")
                ApiResponse.Success(expenses)
            } else {
                val errorCode = response.code()
                println("❌ [EXPENSES] Failed to get user expenses: $errorCode")
                ApiResponse.Error("Ошибка: $errorCode")
            }
        } catch (e: Exception) {
            println("❌ [EXPENSES] Exception getting user expenses: ${e.message}")
            ApiResponse.Error("Сетевая ошибка: ${e.message}")
        }
    }
}