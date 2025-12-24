package com.example.carcost

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.carcost.api.ApiResponse
import com.example.carcost.api.Car
import com.example.carcost.api.Expense
import com.example.carcost.supabase.ExpensesRepository
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class CarsFragment : Fragment() {

    private lateinit var btnBack: Button
    private lateinit var btnAddCar: Button
    private lateinit var rvCars: RecyclerView
    private lateinit var tvNoCars: TextView

    private lateinit var authManager: AuthManager
    private lateinit var expensesRepository: ExpensesRepository
    private lateinit var carsAdapter: CarsAdapter

    private var cars = mutableListOf<Car>()
    private var carExpenses = mutableMapOf<Int, List<Expense>>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_cars, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        expensesRepository = ExpensesRepository(requireContext())
        initViews(view)
        setupRecyclerView()
        setupClickListeners()
        loadCars()
    }

    private fun initViews(view: View) {
        btnBack = view.findViewById(R.id.btnBack)
        btnAddCar = view.findViewById(R.id.btnAddCar)
        rvCars = view.findViewById(R.id.rvCars)
        tvNoCars = view.findViewById(R.id.tvNoCars)
    }

    private fun setupRecyclerView() {
        carsAdapter = CarsAdapter(
            cars,
            carExpenses,
            onViewExpenses = { car -> viewCarExpenses(car) },
            onEditCar = { car -> editCar(car) },
            onDeleteCar = { car -> deleteCar(car) }
        )
        rvCars.layoutManager = LinearLayoutManager(requireContext())
        rvCars.adapter = carsAdapter
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            (activity as? MainActivity)?.navigateToExpenses()
        }

        btnAddCar.setOnClickListener {
            showAddCarDialog()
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
                            carsAdapter.updateCars(cars)

                            // Загружаем расходы для каждой машины
                            loadExpensesForCars()
                        }
                        is ApiResponse.Error -> {
                            Toast.makeText(requireContext(), "Ошибка загрузки: ${result.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadExpensesForCars() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.getUserExpenses()

                requireActivity().runOnUiThread {
                    when (result) {
                        is ApiResponse.Success -> {
                            val allExpenses = result.data
                            carExpenses.clear()

                            // Группируем расходы по car_id
                            cars.forEach { car ->
                                val expensesForCar = allExpenses.filter { it.car_id == car.id }
                                carExpenses[car.id ?: 0] = expensesForCar
                            }

                            carsAdapter.updateCarExpenses(carExpenses)
                            updateNoCarsVisibility()
                        }
                        else -> {
                            updateNoCarsVisibility()
                        }
                    }
                }
            } catch (e: Exception) {
                updateNoCarsVisibility()
            }
        }
    }

    private fun updateNoCarsVisibility() {
        if (isAdded) {
            requireActivity().runOnUiThread {
                tvNoCars.visibility = if (cars.isEmpty()) View.VISIBLE else View.GONE
                rvCars.visibility = if (cars.isEmpty()) View.GONE else View.VISIBLE
            }
        }
    }

    private fun showAddCarDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_car, null)
        val etCarPlate = dialogView.findViewById<EditText>(R.id.dialog_etCarPlate)
        val etCarModel = dialogView.findViewById<EditText>(R.id.dialog_etCarModel)
        val etCarYear = dialogView.findViewById<EditText>(R.id.dialog_etCarYear)

        AlertDialog.Builder(requireContext())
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

    private fun viewCarExpenses(car: Car) {
        // Открываем фрагмент с расходами для этой машины
        val carExpensesFragment = CarExpensesFragment().apply {
            arguments = Bundle().apply {
                putInt("carId", car.id ?: 0)
                putString("carPlate", car.plate)
            }
        }

        (activity as? MainActivity)?.let {
            it.supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, carExpensesFragment)
                .addToBackStack("car_expenses")
                .commit()
        }
    }

    private fun editCar(car: Car) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_car, null)
        val etCarPlate = dialogView.findViewById<EditText>(R.id.dialog_etCarPlate)
        val etCarModel = dialogView.findViewById<EditText>(R.id.dialog_etCarModel)
        val etCarYear = dialogView.findViewById<EditText>(R.id.dialog_etCarYear)

        etCarPlate.setText(car.plate)
        etCarModel.setText(car.model ?: "")
        etCarYear.setText(car.year?.toString() ?: "")

        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setTitle("Редактировать автомобиль")
            .setPositiveButton("Сохранить") { dialog, _ ->
                val plate = etCarPlate.text.toString().trim()
                val model = etCarModel.text.toString().trim()
                val yearText = etCarYear.text.toString().trim()

                if (plate.isEmpty()) {
                    Toast.makeText(requireContext(), "Введите гос номер", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val year = yearText.toIntOrNull()
                updateCar(car.id ?: 0, plate, model, year)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun updateCar(carId: Int, plate: String, model: String?, year: Int?) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val userId = authManager.getSupabaseUserId() ?: authManager.getUserId()
                val car = Car(
                    id = carId,
                    user_id = userId,
                    plate = plate,
                    model = model,
                    year = year
                )

                val result = expensesRepository.updateCar(carId, car)

                requireActivity().runOnUiThread {
                    when (result) {
                        is ApiResponse.Success -> {
                            Toast.makeText(requireContext(), "✅ Автомобиль обновлен", Toast.LENGTH_SHORT).show()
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

    private fun deleteCar(car: Car) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удалить автомобиль?")
            .setMessage("Вы уверены, что хотите удалить автомобиль ${car.plate}? Все связанные расходы останутся, но будут без привязки к авто.")
            .setPositiveButton("Удалить") { dialog, _ ->
                confirmDeleteCar(car)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun confirmDeleteCar(car: Car) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.deleteCar(car.id ?: 0)

                requireActivity().runOnUiThread {
                    when (result) {
                        is ApiResponse.Success -> {
                            Toast.makeText(requireContext(), "✅ Автомобиль удален", Toast.LENGTH_SHORT).show()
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

    override fun onResume() {
        super.onResume()
        loadCars()
    }
}