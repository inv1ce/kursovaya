package com.example.carcost

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.carcost.api.*
import com.example.carcost.supabase.ExpensesRepository
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AddExpenseFragment : Fragment() {

    private lateinit var spinnerCategory: Spinner
    private lateinit var etAmount: EditText
    private lateinit var etDate: EditText
    private lateinit var etDescription: EditText
    private lateinit var spinnerCar: Spinner
    private lateinit var btnAddCar: Button
    private lateinit var btnSave: Button
    private lateinit var btnCancel: Button

    private lateinit var authManager: AuthManager
    private lateinit var expensesRepository: ExpensesRepository

    private var selectedDate: String = ""
    private var cars = mutableListOf<Car>()
    private lateinit var carAdapter: ArrayAdapter<String>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_add_expense, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        expensesRepository = ExpensesRepository(requireContext())
        initViews(view)
        setupCategorySpinner()
        setupCarSpinner()
        setupDatePicker()
        setupClickListeners()

        checkAuthentication()
        loadCars()
    }

    private fun initViews(view: View) {
        spinnerCategory = view.findViewById(R.id.spinnerCategory)
        etAmount = view.findViewById(R.id.etAmount)
        etDate = view.findViewById(R.id.etDate)
        etDescription = view.findViewById(R.id.etDescription)
        spinnerCar = view.findViewById(R.id.spinnerCar)
        btnAddCar = view.findViewById(R.id.btnAddCar)
        btnSave = view.findViewById(R.id.btnSave)
        btnCancel = view.findViewById(R.id.btnCancel)

        // Устанавливаем текущую дату
        val currentDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
        etDate.setText(currentDate)
        selectedDate = convertToSqlDate(currentDate)
    }

    private fun setupCategorySpinner() {
        val categories = ExpenseCategory.getCarExpenseCategories()
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            categories.map { "${it.emoji} ${it.name}" }
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = adapter
        spinnerCategory.setSelection(0)
    }

    private fun setupCarSpinner() {
        carAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            mutableListOf<String>("Не выбран")
        )
        carAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCar.adapter = carAdapter
    }

    private fun setupDatePicker() {
        etDate.setOnClickListener {
            showDatePicker()
        }

        etDate.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                showDatePicker()
            }
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(
            requireContext(),
            { _, selectedYear, selectedMonth, selectedDay ->
                calendar.set(selectedYear, selectedMonth, selectedDay)

                val displayDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    .format(calendar.time)
                etDate.setText(displayDate)

                selectedDate = convertToSqlDate(displayDate)
            },
            year,
            month,
            day
        )

        datePicker.show()
    }

    private fun setupClickListeners() {
        btnSave.setOnClickListener {
            saveExpense()
        }

        btnCancel.setOnClickListener {
            (activity as? MainActivity)?.navigateToExpenses()
        }

        btnAddCar.setOnClickListener {
            showAddCarDialog()
        }
    }

    private fun checkAuthentication() {
        if (!authManager.requireAuthForExpense()) {
            showErrorAndGoBack("Для добавления расхода необходимо авторизоваться")
            return
        }

        val token = authManager.getSupabaseToken()
        if (token.isNullOrEmpty()) {
            showErrorAndGoBack("Требуется повторная авторизация")
            return
        }
    }

    private fun loadCars() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.getUserCars()

                requireActivity().runOnUiThread {
                    when (result) {
                        is ApiResponse.Success -> {
                            cars.clear()
                            cars.addAll(result.data)
                            updateCarSpinner()
                        }
                        else -> {
                            // Игнорируем ошибку, оставляем пустой список
                        }
                    }
                }
            } catch (e: Exception) {
                // Игнорируем ошибку
            }
        }
    }

    private fun updateCarSpinner() {
        val carNames = mutableListOf<String>()
        carNames.add("Не выбран")
        carNames.addAll(cars.map { it.plate })

        carAdapter.clear()
        carAdapter.addAll(carNames)
        carAdapter.notifyDataSetChanged()
    }

    private fun showAddCarDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_car, null)
        val etCarPlate = dialogView.findViewById<EditText>(R.id.dialog_etCarPlate)
        val etCarModel = dialogView.findViewById<EditText>(R.id.dialog_etCarModel)
        val etCarYear = dialogView.findViewById<EditText>(R.id.dialog_etCarYear)

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setTitle("Добавить автомобиль")
            .setPositiveButton("Добавить") { dialog, _ ->
                val plate = etCarPlate.text.toString().trim()
                val model = etCarModel.text.toString().trim()
                val yearText = etCarYear.text.toString().trim()

                if (plate.isEmpty()) {
                    Toast.makeText(requireContext(), "Введите гос номер", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val year = yearText.toIntOrNull()
                addCar(plate, model, year)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun addCar(plate: String, model: String?, year: Int?) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val userId = authManager.getSupabaseUserId() ?: authManager.getUserId()
                if (userId.isEmpty()) {
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "Пользователь не авторизован", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                val car = Car(
                    user_id = userId,
                    plate = plate,
                    model = model,
                    year = year
                )

                val result = expensesRepository.createCar(car)

                requireActivity().runOnUiThread {
                    when (result) {
                        is ApiResponse.Success -> {
                            Toast.makeText(requireContext(), "✅ Автомобиль добавлен", Toast.LENGTH_SHORT).show()
                            loadCars() // Перезагружаем список
                        }
                        is ApiResponse.Error -> {
                            Toast.makeText(requireContext(), "❌ Ошибка: ${result.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "❌ Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveExpense() {
        if (!authManager.requireAuthForExpense()) {
            showError("Для добавления расхода необходимо авторизоваться")
            return
        }

        val token = authManager.getSupabaseToken()
        if (token.isNullOrEmpty()) {
            showError("Требуется повторная авторизация")
            return
        }

        // Получаем данные
        val categoryText = spinnerCategory.selectedItem.toString()
        val category = if (categoryText.length > 2) {
            categoryText.substring(categoryText.indexOf(' ') + 1)
        } else {
            "Прочее"
        }

        val amountText = etAmount.text.toString().trim()
        val description = etDescription.text.toString().trim()

        // Получаем выбранный автомобиль
        val selectedCarPosition = spinnerCar.selectedItemPosition
        val carId = if (selectedCarPosition > 0) {
            cars[selectedCarPosition - 1].id
        } else {
            null
        }

        // Валидация
        if (amountText.isEmpty()) {
            showError("Введите сумму расхода")
            return
        }

        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            showError("Введите корректную сумму")
            return
        }

        val userId = try {
            authManager.getAuthUserIdForExpense()
        } catch (e: IllegalStateException) {
            showError(e.message ?: "Ошибка авторизации")
            return
        }

        if (userId.isEmpty()) {
            showError("Не удалось определить идентификатор пользователя")
            return
        }

        val validCategories = listOf(
            "Топливо", "Ремонт", "Страховка", "Мойка",
            "Штрафы", "Шины", "Масло", "ТО",
            "Парковка", "Прочее"
        )

        val finalCategory = if (category in validCategories) {
            category
        } else {
            "Прочее"
        }

        // Создаем объект Expense
        val expense = Expense(
            category = finalCategory,
            amount = amount,
            date = selectedDate,
            description = if (description.isNotEmpty()) description else null,
            car_id = carId,
            user_id = userId
        )

        // Показываем индикатор загрузки
        btnSave.text = "Сохранение..."
        btnSave.isEnabled = false

        CoroutineScope(Dispatchers.IO).launch {
            try {
                println("➕ [ADD_EXPENSE] Creating expense: $expense")

                val result = expensesRepository.createExpense(expense)

                requireActivity().runOnUiThread {
                    if (result is ApiResponse.Success) {
                        showSuccess("Расход успешно сохранен!")
                        (activity as? MainActivity)?.navigateToExpenses()
                    } else {
                        val errorMessage = (result as ApiResponse.Error).message
                        println("❌ [ADD_EXPENSE] Error: $errorMessage")

                        val userMessage = if (errorMessage.contains("category") || errorMessage.contains("категори")) {
                            "Ошибка: Недопустимая категория расхода."
                        } else {
                            "Ошибка сохранения: $errorMessage"
                        }

                        showError(userMessage)
                        btnSave.text = "Сохранить"
                        btnSave.isEnabled = true
                    }
                }

            } catch (e: Exception) {
                e.printStackTrace()
                requireActivity().runOnUiThread {
                    showError("Ошибка: ${e.message}")
                    btnSave.text = "Сохранить"
                    btnSave.isEnabled = true
                }
            }
        }
    }

    private fun convertToSqlDate(displayDate: String): String {
        return try {
            val inputFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val outputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = inputFormat.parse(displayDate)
            outputFormat.format(date ?: Date())
        } catch (e: Exception) {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        }
    }

    private fun showError(message: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Ошибка")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showErrorAndGoBack(message: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Ошибка")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
                (activity as? MainActivity)?.navigateToExpenses()
            }
            .setCancelable(false)
            .show()
    }

    private fun showSuccess(message: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Успешно")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
                (activity as? MainActivity)?.navigateToExpenses()
            }
            .show()
    }
}