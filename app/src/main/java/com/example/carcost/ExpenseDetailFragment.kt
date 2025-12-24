package com.example.carcost

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.carcost.api.Expense
import com.example.carcost.supabase.ExpensesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ExpenseDetailFragment : Fragment() {

    private lateinit var tvCategoryEmoji: TextView
    private lateinit var tvCategory: TextView
    private lateinit var tvAmount: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvDescription: TextView
    private lateinit var tvCar: TextView
    private lateinit var btnEdit: Button
    private lateinit var btnDelete: Button
    private lateinit var btnBack: Button

    private lateinit var expensesRepository: ExpensesRepository
    private var expenseId: Int = -1
    private lateinit var expense: Expense

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_expense_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        expensesRepository = ExpensesRepository(requireContext())
        initViews(view)
        getExpenseIdFromArguments()
        setupClickListeners()
        loadExpenseDetails()
    }

    private fun initViews(view: View) {
        tvCategoryEmoji = view.findViewById(R.id.tvCategoryEmoji)
        tvCategory = view.findViewById(R.id.tvCategory)
        tvAmount = view.findViewById(R.id.tvAmount)
        tvDate = view.findViewById(R.id.tvDate)
        tvDescription = view.findViewById(R.id.tvDescription)
        tvCar = view.findViewById(R.id.tvCar)
        btnEdit = view.findViewById(R.id.btnEdit)
        btnDelete = view.findViewById(R.id.btnDelete)
        btnBack = view.findViewById(R.id.btnBack)
    }

    private fun getExpenseIdFromArguments() {
        expenseId = arguments?.getInt("expenseId", -1) ?: -1
        if (expenseId == -1) {
            Toast.makeText(requireContext(), "Ошибка: не указан ID расхода", Toast.LENGTH_SHORT).show()
            (activity as? MainActivity)?.navigateToExpenses()
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            (activity as? MainActivity)?.navigateToExpenses()
        }

        btnEdit.setOnClickListener {
            editExpense()
        }

        btnDelete.setOnClickListener {
            deleteExpense()
        }
    }

    private fun loadExpenseDetails() {
        if (expenseId == -1) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.getUserExpenses()

                requireActivity().runOnUiThread {
                    if (result is com.example.carcost.api.ApiResponse.Success) {
                        val expenses = result.data
                        expense = expenses.find { it.id == expenseId } ?: run {
                            Toast.makeText(requireContext(), "Расход не найден", Toast.LENGTH_SHORT).show()
                            (activity as? MainActivity)?.navigateToExpenses()
                            return@runOnUiThread
                        }

                        updateUI()
                    } else {
                        Toast.makeText(requireContext(), "Ошибка загрузки", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateUI() {
        tvCategoryEmoji.text = expense.getCategoryEmoji()
        tvCategory.text = expense.category
        tvAmount.text = expense.getFormattedAmount()
        tvDate.text = expense.getFormattedDate()

        if (!expense.description.isNullOrEmpty()) {
            tvDescription.text = expense.description
            tvDescription.visibility = View.VISIBLE
        } else {
            tvDescription.visibility = View.GONE
        }

        // Автомобиль (если есть)
        expense.car?.let { car ->
            tvCar.text = car.plate
            tvCar.visibility = View.VISIBLE
        } ?: run {
            tvCar.visibility = View.GONE
        }
    }

    private fun editExpense() {
        // Создаем фрагмент редактирования
        val editExpenseFragment = EditExpenseFragment().apply {
            arguments = Bundle().apply {
                putInt("expenseId", expenseId)
            }
        }

        // Переходим к редактированию
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, editExpenseFragment)
            .addToBackStack("edit_expense")
            .commit()
    }

    private fun deleteExpense() {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Удалить расход?")
            .setMessage("Вы уверены, что хотите удалить этот расход?")
            .setPositiveButton("Удалить") { dialog, _ ->
                confirmDeleteExpense()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun confirmDeleteExpense() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.deleteExpense(expenseId)

                requireActivity().runOnUiThread {
                    if (result is com.example.carcost.api.ApiResponse.Success && result.data) {
                        Toast.makeText(requireContext(), "✅ Расход удален", Toast.LENGTH_SHORT).show()
                        (activity as? MainActivity)?.navigateToExpenses()
                    } else {
                        Toast.makeText(requireContext(), "❌ Ошибка удаления", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "❌ Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}