package com.example.carcost

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.carcost.api.Expense
import com.example.carcost.supabase.ExpensesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class EditExpenseFragment : Fragment() {

    private lateinit var spinnerCategory: Spinner
    private lateinit var etAmount: EditText
    private lateinit var etDate: EditText
    private lateinit var spinnerCar: Spinner
    private lateinit var etDescription: EditText
    private lateinit var btnCancel: Button
    private lateinit var btnUpdate: Button

    private lateinit var expensesRepository: ExpensesRepository
    private var expenseId: Int = -1
    private lateinit var expense: Expense

    private var cars = mutableListOf<com.example.carcost.api.Car>()
    private var carNames = mutableListOf<String>()
    private lateinit var carAdapter: ArrayAdapter<String>

    private val categories = listOf(
        "Топливо",
        "Ремонт",
        "Страховка",
        "Мойка",
        "Штрафы",
        "Шины",
        "Масло",
        "ТО",
        "Парковка",
        "Прочее"
    )
    private lateinit var categoryAdapter: ArrayAdapter<String>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_edit_expense, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        expensesRepository = ExpensesRepository(requireContext())
        initViews(view)
        getExpenseIdFromArguments()
        setupDatePicker()
        setupCategorySpinner()
        setupCarSpinner()
        loadCars()
        loadExpenseDetails()
        setupClickListeners()
    }

    private fun initViews(view: View) {
        spinnerCategory = view.findViewById(R.id.spinnerCategory)
        etAmount = view.findViewById(R.id.etAmount)
        etDate = view.findViewById(R.id.etDate)
        spinnerCar = view.findViewById(R.id.spinnerCar)
        etDescription = view.findViewById(R.id.etDescription)
        btnCancel = view.findViewById(R.id.btnCancel)
        btnUpdate = view.findViewById(R.id.btnUpdate)
    }

    private fun getExpenseIdFromArguments() {
        expenseId = arguments?.getInt("expenseId", -1) ?: -1
        if (expenseId == -1) {
            Toast.makeText(requireContext(), "Ошибка: не указан ID расхода", Toast.LENGTH_SHORT).show()
            (activity as? MainActivity)?.navigateToExpenses()
        }
    }

    private fun setupDatePicker() {
        etDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(
                requireContext(),
                { _, selectedYear, selectedMonth, selectedDay ->
                    val selectedDate = Calendar.getInstance().apply {
                        set(selectedYear, selectedMonth, selectedDay)
                    }
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    etDate.setText(dateFormat.format(selectedDate.time))
                },
                year,
                month,
                day
            )
            datePicker.show()
        }
    }

    private fun setupCategorySpinner() {
        categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            categories
        )
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = categoryAdapter
    }

    private fun setupCarSpinner() {
        carNames = mutableListOf("Не выбран")
        carAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            carNames
        )
        carAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCar.adapter = carAdapter
    }

    private fun loadCars() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.getUserCars()
                withContext(Dispatchers.Main) {
                    when (result) {
                        is com.example.carcost.api.ApiResponse.Success -> {
                            cars.clear()
                            carNames.clear()
                            carNames.add("Не выбран")

                            cars.addAll(result.data)
                            result.data.forEach { car ->
                                carNames.add(car.plate)
                            }

                            carAdapter.notifyDataSetChanged()
                        }
                        else -> {
                            // Ошибка загрузки автомобилей
                        }
                    }
                }
            } catch (e: Exception) {
                // Игнорируем ошибку
            }
        }
    }

    private fun loadExpenseDetails() {
        if (expenseId == -1) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.getUserExpenses()

                withContext(Dispatchers.Main) {
                    if (result is com.example.carcost.api.ApiResponse.Success) {
                        val expenses = result.data
                        expense = expenses.find { it.id == expenseId } ?: run {
                            Toast.makeText(requireContext(), "Расход не найден", Toast.LENGTH_SHORT).show()
                            (activity as? MainActivity)?.navigateToExpenses()
                            return@withContext
                        }

                        populateForm()
                    } else {
                        Toast.makeText(requireContext(), "Ошибка загрузки расхода", Toast.LENGTH_SHORT).show()
                        (activity as? MainActivity)?.navigateToExpenses()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun populateForm() {
        // Категория
        val categoryPosition = categories.indexOf(expense.category)
        if (categoryPosition != -1) {
            spinnerCategory.setSelection(categoryPosition)
        }

        // Сумма
        etAmount.setText(expense.amount.toString())

        // Дата
        etDate.setText(expense.date)

        // Автомобиль
        expense.car?.let { car ->
            val carPosition = carNames.indexOf(car.plate)
            if (carPosition != -1) {
                spinnerCar.setSelection(carPosition)
            }
        }

        // Описание
        etDescription.setText(expense.description ?: "")
    }

    private fun setupClickListeners() {
        btnCancel.setOnClickListener {
            (activity as? MainActivity)?.navigateToExpenses()
        }

        btnUpdate.setOnClickListener {
            updateExpense()
        }
    }

    private fun updateExpense() {
        if (!validateForm()) return

        val category = spinnerCategory.selectedItem.toString()
        val amountText = etAmount.text.toString()
        val date = etDate.text.toString()
        val description = etDescription.text.toString().trim()

        val selectedCarName = spinnerCar.selectedItem.toString()
        val selectedCar = if (selectedCarName != "Не выбран") {
            cars.find { it.plate == selectedCarName }
        } else {
            null
        }

        val amount = try {
            amountText.toDouble()
        } catch (e: NumberFormatException) {
            Toast.makeText(requireContext(), "Введите корректную сумму", Toast.LENGTH_SHORT).show()
            return
        }

        if (amount <= 0) {
            Toast.makeText(requireContext(), "Сумма должна быть больше 0", Toast.LENGTH_SHORT).show()
            return
        }

        val updatedExpense = expense.copy(
            category = category,
            amount = amount,
            date = date,
            description = if (description.isNotEmpty()) description else null,
            car = selectedCar,
            car_id = selectedCar?.id
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.updateExpense(expenseId, updatedExpense)

                withContext(Dispatchers.Main) {
                    when (result) {
                        is com.example.carcost.api.ApiResponse.Success -> {
                            Toast.makeText(requireContext(), "✅ Расход обновлен", Toast.LENGTH_SHORT).show()
                            (activity as? MainActivity)?.navigateToExpenses()
                        }
                        is com.example.carcost.api.ApiResponse.Error -> {
                            Toast.makeText(requireContext(), "❌ Ошибка: ${result.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "❌ Ошибка сети: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun validateForm(): Boolean {
        if (spinnerCategory.selectedItem == null) {
            Toast.makeText(requireContext(), "Выберите категорию", Toast.LENGTH_SHORT).show()
            return false
        }

        if (etAmount.text.isNullOrEmpty()) {
            Toast.makeText(requireContext(), "Введите сумму", Toast.LENGTH_SHORT).show()
            return false
        }

        if (etDate.text.isNullOrEmpty()) {
            Toast.makeText(requireContext(), "Выберите дату", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }
}