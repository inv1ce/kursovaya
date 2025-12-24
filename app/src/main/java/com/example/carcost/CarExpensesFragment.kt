package com.example.carcost

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.carcost.api.ApiResponse
import com.example.carcost.api.Expense
import com.example.carcost.supabase.ExpensesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat

class CarExpensesFragment : Fragment() {

    private lateinit var btnBack: Button
    private lateinit var tvCarTitle: TextView
    private lateinit var tvCarInfo: TextView
    private lateinit var tvTotalExpenses: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvAverageAmount: TextView
    private lateinit var rvExpenses: RecyclerView
    private lateinit var tvNoExpenses: TextView

    private lateinit var expensesRepository: ExpensesRepository
    private lateinit var expensesAdapter: ExpenseAdapter

    private var carId = 0
    private var carPlate = ""
    private var carModel = ""
    private var carYear = 0
    private val expenses = mutableListOf<Expense>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_car_expenses, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        expensesRepository = ExpensesRepository(requireContext())
        initViews(view)
        getCarInfoFromArguments()
        setupRecyclerView()
        setupClickListeners()
        loadCarExpenses()
    }

    private fun initViews(view: View) {
        btnBack = view.findViewById(R.id.btnBack)
        tvCarTitle = view.findViewById(R.id.tvCarTitle)
        tvCarInfo = view.findViewById(R.id.tvCarInfo)
        tvTotalExpenses = view.findViewById(R.id.tvTotalExpenses)
        tvTotalAmount = view.findViewById(R.id.tvTotalAmount)
        tvAverageAmount = view.findViewById(R.id.tvAverageAmount)
        rvExpenses = view.findViewById(R.id.rvExpenses)
        tvNoExpenses = view.findViewById(R.id.tvNoExpenses)
    }

    private fun getCarInfoFromArguments() {
        carId = arguments?.getInt("carId", 0) ?: 0
        carPlate = arguments?.getString("carPlate", "") ?: ""

        // TODO: В будущем можно загрузить полную информацию об авто из базы
        tvCarTitle.text = "🚗 Расходы: $carPlate"
        tvCarInfo.text = "Автомобиль: $carPlate"
    }

    private fun setupRecyclerView() {
        expensesAdapter = ExpenseAdapter(
            expenses,
            onExpenseClick = { expense -> onExpenseClick(expense) }
        )
        rvExpenses.layoutManager = LinearLayoutManager(requireContext())
        rvExpenses.adapter = expensesAdapter
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            requireActivity().supportFragmentManager.popBackStack()
        }
    }

    private fun loadCarExpenses() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.getExpensesByCar(carId)

                requireActivity().runOnUiThread {
                    when (result) {
                        is ApiResponse.Success -> {
                            expenses.clear()
                            expenses.addAll(result.data)
                            expensesAdapter.updateExpenses(expenses)
                            updateStatistics()
                            updateNoExpensesVisibility()
                        }
                        is ApiResponse.Error -> {
                            Toast.makeText(requireContext(), "Ошибка загрузки: ${result.message}", Toast.LENGTH_SHORT).show()
                            updateNoExpensesVisibility()
                        }
                    }
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                    updateNoExpensesVisibility()
                }
            }
        }
    }

    private fun updateStatistics() {
        tvTotalExpenses.text = expenses.size.toString()

        val totalAmount = expenses.sumOf { it.amount }
        tvTotalAmount.text = "${NumberFormat.getNumberInstance().format(totalAmount)} ₽"

        val averageAmount = if (expenses.isNotEmpty()) totalAmount / expenses.size else 0.0
        tvAverageAmount.text = "${NumberFormat.getNumberInstance().format(averageAmount)} ₽"
    }

    private fun updateNoExpensesVisibility() {
        tvNoExpenses.visibility = if (expenses.isEmpty()) View.VISIBLE else View.GONE
        rvExpenses.visibility = if (expenses.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun onExpenseClick(expense: Expense) {
        // Показываем детали расхода (можно использовать тот же диалог, что и в ExpensesFragment)
        (activity as? MainActivity)?.let {
            it.showExpenseDetails(expense)
        }
    }

    override fun onResume() {
        super.onResume()
        loadCarExpenses()
    }
}