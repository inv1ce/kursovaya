package com.example.carcost

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.carcost.api.*
import com.example.carcost.supabase.ExpensesRepository
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class ExpensesFragment : Fragment() {

    private lateinit var scrollView: ScrollView
    private lateinit var fixedHeader: LinearLayout
    private lateinit var categoriesContainer: LinearLayout
    private lateinit var tvCategoriesTitle: TextView
    private lateinit var rvCategories: RecyclerView
    private lateinit var rvRecentExpenses: RecyclerView
    private lateinit var searchResultsContainer: LinearLayout
    private lateinit var rvSearchResults: RecyclerView
    private lateinit var tvSearchTitle: TextView
    private lateinit var tvNoSearchResults: TextView
    private lateinit var sectionRecent: LinearLayout
    private lateinit var btnResultsFilters: Button
    private lateinit var activeFiltersContainer: LinearLayout
    private lateinit var tvActiveFilters: TextView
    private lateinit var normalSectionsContainer: LinearLayout
    private lateinit var btnCars: Button

    // Статистика
    private lateinit var tvTotalMonth: TextView
    private lateinit var tvTotalWeek: TextView
    private lateinit var tvTopCategory: TextView

    private lateinit var categoryAdapter: ExpenseCategoryAdapter
    private lateinit var recentExpensesAdapter: ExpenseAdapter
    private lateinit var searchAdapter: ExpenseAdapter
    private lateinit var authManager: AuthManager
    private lateinit var expensesRepository: ExpensesRepository

    private val allExpenses = mutableListOf<Expense>()
    private var categories = mutableListOf<ExpenseCategory>()

    private var currentSearchQuery = ""
    private var isSearchMode = false

    private var selectedDate: String? = null
    private var selectedCategoryFilter: String? = null
    private var selectedCarFilter: String? = null
    private var cars = mutableListOf<Car>()

    private val coroutineScope = CoroutineScope(Dispatchers.Main)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_expenses, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        println("🔍 [DEBUG] ExpensesFragment onViewCreated started")

        authManager = AuthManager(requireContext())
        expensesRepository = ExpensesRepository(requireContext())
        initViews(view)
        setupCategories()
        setupExpenseSections()
        setupSearchResults()
        setupFilters()

        // Загружаем расходы
        loadExpensesFromSupabase()
        // Загружаем автомобили для фильтра
        loadCars()
    }

    private fun initViews(view: View) {
        scrollView = view.findViewById(R.id.scrollView)
        fixedHeader = view.findViewById(R.id.fixedHeader)
        categoriesContainer = view.findViewById(R.id.categoriesContainer)
        tvCategoriesTitle = view.findViewById(R.id.tvCategoriesTitle)
        rvCategories = view.findViewById(R.id.rvCategories)
        rvRecentExpenses = view.findViewById(R.id.rvRecentExpenses)
        searchResultsContainer = view.findViewById(R.id.searchResultsContainer)
        rvSearchResults = view.findViewById(R.id.rvSearchResults)
        tvSearchTitle = view.findViewById(R.id.tvSearchTitle)
        tvNoSearchResults = view.findViewById(R.id.tvNoSearchResults)
        sectionRecent = view.findViewById(R.id.sectionRecent)
        btnResultsFilters = view.findViewById(R.id.btnResultsFilters)
        activeFiltersContainer = view.findViewById(R.id.activeFiltersContainer)
        tvActiveFilters = view.findViewById(R.id.tvActiveFilters)
        normalSectionsContainer = view.findViewById(R.id.normalSectionsContainer)
        btnCars = view.findViewById(R.id.btnCars)

        // Статистика
        tvTotalMonth = view.findViewById(R.id.tvTotalMonth)
        tvTotalWeek = view.findViewById(R.id.tvTotalWeek)
        tvTopCategory = view.findViewById(R.id.tvTopCategory)
    }

    private fun loadExpensesFromSupabase() {
        println("🔍 [DEBUG] loadExpensesFromSupabase called")

        coroutineScope.launch {
            try {
                showLoading(true)
                println("🔍 [DEBUG] Fetching expenses from Supabase...")

                val result = expensesRepository.getUserExpenses()

                when (result) {
                    is ApiResponse.Success -> {
                        println("🔍 [DEBUG] Repository result - Data count: ${result.data.size}")
                        allExpenses.clear()
                        allExpenses.addAll(result.data)
                        println("🔍 [DEBUG] Loaded ${allExpenses.size} expenses into UI")

                        if (isAdded) {
                            updateStatistics()
                            filterExpensesBySelectedCategory()
                            showLoading(false)

                            if (allExpenses.isEmpty()) {
                                println("🔍 [DEBUG] No expenses found")
                                showNoExpensesMessage()
                            } else {
                                println("🔍 [DEBUG] Successfully loaded ${allExpenses.size} expenses")
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(requireContext(), "Загружено расходов: ${allExpenses.size}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                    is ApiResponse.Error -> {
                        showLoading(false)
                        println("🔍 [DEBUG] Error loading expenses: ${result.message}")
                        showError("Ошибка загрузки: ${result.message}")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showLoading(false)
                println("🔍 [DEBUG] Exception in loadExpensesFromSupabase: ${e.message}")
                showError("Исключение: ${e.message}")
            }
        }
    }

    private fun loadCars() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.getUserCars()
                withContext(Dispatchers.Main) {
                    when (result) {
                        is ApiResponse.Success -> {
                            cars.clear()
                            cars.addAll(result.data)
                        }
                        else -> {
                            // Игнорируем ошибку
                        }
                    }
                }
            } catch (e: Exception) {
                // Игнорируем ошибку
            }
        }
    }

    private fun updateStatistics() {
        if (allExpenses.isEmpty()) {
            tvTotalMonth.text = "0 ₽"
            tvTotalWeek.text = "0 ₽"
            tvTopCategory.text = "Нет данных"
            return
        }

        val now = Calendar.getInstance()
        val currentMonth = now.get(Calendar.MONTH)
        val currentYear = now.get(Calendar.YEAR)

        // Расходы за месяц
        val monthlyExpenses = allExpenses.filter { expense ->
            try {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val expenseDate = dateFormat.parse(expense.date)
                val cal = Calendar.getInstance().apply { time = expenseDate }
                cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
            } catch (e: Exception) { false }
        }

        val monthlyTotal = monthlyExpenses.sumOf { it.amount }
        tvTotalMonth.text = "%.2f ₽".format(monthlyTotal)

        // Расходы за неделю
        val weekAgo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }
        val weeklyExpenses = allExpenses.filter { expense ->
            try {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val expenseDate = dateFormat.parse(expense.date)
                expenseDate.after(weekAgo.time) || expenseDate == weekAgo.time
            } catch (e: Exception) { false }
        }

        val weeklyTotal = weeklyExpenses.sumOf { it.amount }
        tvTotalWeek.text = "%.2f ₽".format(weeklyTotal)

        // Самая частая категория
        val topCategory = allExpenses.groupBy { it.category }
            .maxByOrNull { it.value.size }
            ?.key ?: "Нет данных"
        tvTopCategory.text = topCategory
    }

    private fun showLoading(show: Boolean) {
        println("🔍 [DEBUG] showLoading: $show")
        if (!isAdded) return

        requireActivity().runOnUiThread {
            if (show) {
                Toast.makeText(requireContext(), "Загрузка расходов...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showError(message: String) {
        println("🔍 [DEBUG] showError: $message")
        if (!isAdded) return

        requireActivity().runOnUiThread {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
            recentExpensesAdapter.updateExpenses(emptyList())
            searchAdapter.updateExpenses(emptyList())
            sectionRecent.visibility = View.GONE
        }
    }

    private fun showNoExpensesMessage() {
        println("🔍 [DEBUG] showNoExpensesMessage")
        if (!isAdded) return

        requireActivity().runOnUiThread {
            Toast.makeText(requireContext(), "Нет данных о расходах", Toast.LENGTH_LONG).show()
        }
    }

    private fun searchExpensesFromSupabase() {
        println("🔍 [DEBUG] searchExpensesFromSupabase called")

        coroutineScope.launch {
            try {
                val selectedCategory = categoryAdapter.getSelectedCategory()
                val categoryName = if (selectedCategory?.name == "Все категории") null else selectedCategory?.name

                // Определяем car_id для фильтрации
                var carId: Int? = null
                if (selectedCarFilter != null && selectedCarFilter != "Все автомобили") {
                    val car = cars.find { it.plate == selectedCarFilter }
                    carId = car?.id
                }

                println("🔍 [DEBUG] Search params - category: '$categoryName', date: '$selectedDate', carId: '$carId'")

                val result = expensesRepository.searchExpenses(
                    category = categoryName,
                    date = selectedDate,
                    carId = carId
                )

                when (result) {
                    is ApiResponse.Success -> {
                        println("🔍 [DEBUG] Search result - Found: ${result.data.size}")
                        showSearchResults(result.data)
                    }
                    is ApiResponse.Error -> {
                        println("❌ [DEBUG] Search error: ${result.message}")
                        showSearchResults(emptyList())
                        if (isAdded) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(requireContext(), "Ошибка фильтрации: ${result.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showSearchResults(emptyList())
                if (isAdded) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(requireContext(), "Ошибка сети при фильтрации: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun showSearchResults(expenses: List<Expense>) {
        println("🔍 [DEBUG] showSearchResults: ${expenses.size} expenses")

        if (!isAdded) return

        requireActivity().runOnUiThread {
            normalSectionsContainer.visibility = View.GONE
            searchResultsContainer.visibility = View.VISIBLE

            val categoryText = if (categoryAdapter.getSelectedCategory()?.name != "Все категории")
                " в категории \"${categoryAdapter.getSelectedCategory()?.name}\"" else ""
            val carText = if (selectedCarFilter != null && selectedCarFilter != "Все автомобили")
                " для авто \"$selectedCarFilter\"" else ""

            tvSearchTitle.text = "Результаты фильтрации$categoryText$carText"

            if (expenses.isNotEmpty()) {
                rvSearchResults.visibility = View.VISIBLE
                tvNoSearchResults.visibility = View.GONE
                searchAdapter.updateExpenses(expenses)
                println("🔍 [DEBUG] Showing ${expenses.size} search results")
            } else {
                rvSearchResults.visibility = View.GONE
                tvNoSearchResults.visibility = View.VISIBLE
                tvNoSearchResults.text = "Ничего не найдено$categoryText$carText"
                println("🔍 [DEBUG] No search results found")
            }

            scrollView.post {
                scrollView.smoothScrollTo(0, searchResultsContainer.top)
            }
        }
    }

    private fun setupCategories() {
        categories = mutableListOf(
            ExpenseCategory(1, "Все категории", "📊", true),
            ExpenseCategory(2, "Топливо", "⛽", false),
            ExpenseCategory(3, "Ремонт", "🔧", false),
            ExpenseCategory(4, "Страховка", "🛡️", false),
            ExpenseCategory(5, "Мойка", "🧼", false),
            ExpenseCategory(6, "Штрафы", "🚔", false),
            ExpenseCategory(7, "Шины", "🛞", false),
            ExpenseCategory(8, "Масло", "🛢️", false),
            ExpenseCategory(9, "ТО", "📝", false),
            ExpenseCategory(10, "Парковка", "🚗", false),
            ExpenseCategory(11, "Прочее", "💡", false)
        )

        val layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvCategories.layoutManager = layoutManager

        categoryAdapter = ExpenseCategoryAdapter(categories) { category ->
            onCategorySelected(category)
        }
        rvCategories.adapter = categoryAdapter
    }

    private fun setupFilters() {
        btnResultsFilters.setOnClickListener {
            showFiltersDialog()
        }

        // Кнопка для перехода к автомобилям
        btnCars.setOnClickListener {
            (activity as? MainActivity)?.navigateToCars()
        }
    }

    private fun showFiltersDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_filters_expenses, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        val spinnerCategoryFilter = dialogView.findViewById<Spinner>(R.id.spinnerCategoryFilter)
        val btnApply = dialogView.findViewById<Button>(R.id.btnApplyDialogFilters)
        val btnClear = dialogView.findViewById<Button>(R.id.btnClearDialogFilters)

        // Настройка спиннера категорий
        val categoryNames = categories.map { it.name }.toMutableList()
        val categoryAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categoryNames)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategoryFilter.adapter = categoryAdapter

        val selectedCategoryPosition = categoryNames.indexOf(selectedCategoryFilter ?: "Все категории")
        if (selectedCategoryPosition != -1) {
            spinnerCategoryFilter.setSelection(selectedCategoryPosition)
        }

        btnApply.setOnClickListener {
            selectedCategoryFilter = if (spinnerCategoryFilter.selectedItemPosition == 0) {
                null
            } else {
                spinnerCategoryFilter.selectedItem as String
            }

            dialog.dismiss()
            applyFilters()
        }

        btnClear.setOnClickListener {
            selectedDate = null
            selectedCategoryFilter = null
            selectedCarFilter = null
            dialog.dismiss()
            clearFilters()
        }

        dialog.show()
    }

    private fun applyFilters() {
        updateActiveFiltersDisplay()
        searchExpensesFromSupabase()
    }

    private fun clearFilters() {
        selectedDate = null
        selectedCategoryFilter = null
        selectedCarFilter = null
        updateActiveFiltersDisplay()
        showRegularSections()
    }

    private fun updateActiveFiltersDisplay() {
        val activeFilters = mutableListOf<String>()

        if (selectedDate != null) {
            activeFilters.add("дата: ${selectedDate}")
        }

        if (selectedCategoryFilter != null) {
            activeFilters.add("категория: $selectedCategoryFilter")
        }

        if (selectedCarFilter != null) {
            activeFilters.add("авто: $selectedCarFilter")
        }

        if (activeFilters.isNotEmpty()) {
            activeFiltersContainer.visibility = View.VISIBLE
            tvActiveFilters.text = activeFilters.joinToString(", ")
        } else {
            activeFiltersContainer.visibility = View.GONE
        }
    }

    private fun setupExpenseSections() {
        recentExpensesAdapter = ExpenseAdapter(
            emptyList(),
            { expense -> onExpenseClick(expense) }
        )
        rvRecentExpenses.layoutManager = LinearLayoutManager(requireContext())
        rvRecentExpenses.adapter = recentExpensesAdapter
    }

    private fun setupSearchResults() {
        searchAdapter = ExpenseAdapter(
            emptyList(),
            { expense -> onExpenseClick(expense) }
        )
        rvSearchResults.layoutManager = LinearLayoutManager(requireContext())
        rvSearchResults.adapter = searchAdapter
    }

    private fun onCategorySelected(category: ExpenseCategory) {
        val position = categories.indexOfFirst { it.name == category.name }
        if (position != -1) {
            categoryAdapter.selectCategory(position)
        }

        filterExpensesBySelectedCategory()

        if (isSearchMode) {
            searchExpensesFromSupabase()
        }
    }

    private fun filterExpensesBySelectedCategory() {
        val selectedCategory = categoryAdapter.getSelectedCategory()
        val categoryName = selectedCategory?.name ?: "Все категории"

        val filteredExpenses = if (categoryName == "Все категории") {
            allExpenses
        } else {
            allExpenses.filter { it.category == categoryName }
        }

        // Показываем последние 10 расходов
        val recentExpenses = filteredExpenses.take(10)
        recentExpensesAdapter.updateExpenses(recentExpenses)

        updateSectionVisibility(sectionRecent, recentExpenses, "Последние расходы 📋")
    }

    private fun updateSectionVisibility(section: LinearLayout, expenses: List<Expense>, sectionName: String) {
        if (isAdded) {
            requireActivity().runOnUiThread {
                section.visibility = if (expenses.isEmpty()) View.GONE else View.VISIBLE
                val titleView = section.getChildAt(0) as? TextView
                titleView?.text = sectionName
            }
        }
    }

    private fun hasActiveFilters(): Boolean {
        return selectedDate != null || selectedCategoryFilter != null || selectedCarFilter != null
    }

    private fun showRegularSections() {
        if (isAdded) {
            requireActivity().runOnUiThread {
                normalSectionsContainer.visibility = View.VISIBLE
                searchResultsContainer.visibility = View.GONE
                filterExpensesBySelectedCategory()
                scrollView.post {
                    scrollView.smoothScrollTo(0, 0)
                }
            }
        }
    }

    private fun onExpenseClick(expense: Expense) {
        // Используем навигацию через MainActivity
        (activity as? MainActivity)?.showExpenseDetails(expense)
    }

    override fun onResume() {
        super.onResume()
        println("🔍 [DEBUG] ExpensesFragment onResume - reloading data")
        loadExpensesFromSupabase()
        loadCars()
    }
}