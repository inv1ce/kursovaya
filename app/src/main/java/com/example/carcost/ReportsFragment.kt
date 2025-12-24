package com.example.carcost

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.example.carcost.api.ApiResponse
import com.example.carcost.pdf.PdfGenerator
import com.example.carcost.supabase.CarsRepository
import com.example.carcost.supabase.ExpensesRepository
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import android.content.pm.PackageManager

class ReportsFragment : Fragment() {

    private lateinit var tvTotalExpenses: TextView
    private lateinit var tvMonthlyAverage: TextView
    private lateinit var tvMostExpensiveCategory: TextView
    private lateinit var tvTotalCount: TextView
    private lateinit var btnRefresh: Button
    private lateinit var btnCreatePdf: Button
    private lateinit var btnPdfReports: Button
    private lateinit var tvLoading: TextView

    private lateinit var authManager: AuthManager
    private lateinit var expensesRepository: ExpensesRepository
    private lateinit var carsRepository: CarsRepository
    private lateinit var pdfGenerator: PdfGenerator

    private var allExpenses = listOf<com.example.carcost.api.Expense>()
    private var cars = listOf<com.example.carcost.api.Car>()

    // 🔥 РЕГИСТРАЦИЯ ДЛЯ РАЗРЕШЕНИЙ
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            createPdfReport()
        } else {
            Toast.makeText(requireContext(), "Разрешения необходимы для создания PDF", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_reports, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        expensesRepository = ExpensesRepository(requireContext())
        carsRepository = CarsRepository(requireContext())
        pdfGenerator = PdfGenerator(requireContext())

        initViews(view)
        setupClickListeners()
        loadReports()
        loadCars()
    }

    private fun initViews(view: View) {
        tvTotalExpenses = view.findViewById(R.id.tvTotalExpenses)
        tvMonthlyAverage = view.findViewById(R.id.tvMonthlyAverage)
        tvMostExpensiveCategory = view.findViewById(R.id.tvMostExpensiveCategory)
        tvTotalCount = view.findViewById(R.id.tvTotalCount)
        btnRefresh = view.findViewById(R.id.btnRefresh)
        btnCreatePdf = view.findViewById(R.id.btnCreatePdf)
        btnPdfReports = view.findViewById(R.id.btnPdfReports)
        tvLoading = view.findViewById(R.id.tvLoading)
    }

    private fun setupClickListeners() {
        btnRefresh.setOnClickListener {
            loadReports()
        }

        // 🔥 ОБРАБОТЧИК ДЛЯ СОЗДАНИЯ PDF
        btnCreatePdf.setOnClickListener {
            if (allExpenses.isEmpty()) {
                Toast.makeText(requireContext(), "Нет данных для создания отчета", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (checkStoragePermission()) {
                showPdfOptionsDialog()
            } else {
                requestStoragePermission()
            }
        }

        // 🔥 ОБРАБОТЧИК ДЛЯ ПЕРЕХОДА К PDF ОТЧЕТАМ
        btnPdfReports.setOnClickListener {
            navigateToPdfReports()
        }
    }

    private fun navigateToPdfReports() {
        val pdfReportsFragment = com.example.carcost.pdf.PdfReportsFragment()
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, pdfReportsFragment)
            .addToBackStack("pdf_reports")
            .commit()
    }

    private fun loadReports() {
        if (!authManager.isLoggedIn()) {
            showError("Требуется авторизация")
            return
        }

        showLoading(true)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                println("📊 [REPORTS] Loading reports...")
                val result = expensesRepository.getUserExpenses()

                requireActivity().runOnUiThread {
                    showLoading(false)

                    when (result) {
                        is ApiResponse.Success -> {
                            allExpenses = result.data
                            println("✅ [REPORTS] Loaded ${allExpenses.size} expenses")
                            updateReportsUI()

                            // Активируем кнопку PDF если есть данные
                            btnCreatePdf.isEnabled = allExpenses.isNotEmpty()
                            btnCreatePdf.text = "📄 Создать PDF"
                        }
                        is ApiResponse.Error -> {
                            showError("Ошибка загрузки: ${result.message}")
                            btnCreatePdf.isEnabled = false
                            btnCreatePdf.text = "Нет данных"
                        }
                    }
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    showLoading(false)
                    showError("Ошибка: ${e.message}")
                }
            }
        }
    }

    private fun loadCars() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = carsRepository.getUserCars()
                if (result is ApiResponse.Success) {
                    cars = result.data
                }
            } catch (e: Exception) {
                // Игнорируем ошибку
            }
        }
    }

    private fun updateReportsUI() {
        if (allExpenses.isEmpty()) {
            showEmptyState()
            return
        }

        // 1. Общая статистика
        val totalAmount = allExpenses.sumOf { it.amount }
        tvTotalExpenses.text = "%.2f ₽".format(totalAmount)

        // 2. Количество записей
        tvTotalCount.text = "${allExpenses.size} записей"

        // 3. Среднемесячные расходы
        val monthlyAverage = calculateMonthlyAverage(allExpenses)
        tvMonthlyAverage.text = "%.2f ₽".format(monthlyAverage)

        // 4. Самая частая категория
        val mostFrequentCategory = findMostFrequentCategory(allExpenses)
        tvMostExpensiveCategory.text = mostFrequentCategory
    }

    private fun calculateMonthlyAverage(expenses: List<com.example.carcost.api.Expense>): Double {
        if (expenses.isEmpty()) return 0.0
        // Упрощенный расчет
        val totalAmount = expenses.sumOf { it.amount }

        // Пытаемся вычислить реальное среднее за месяц
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        val monthlyExpenses = expenses.filter { expense ->
            try {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val expenseDate = dateFormat.parse(expense.date)
                val cal = Calendar.getInstance().apply { time = expenseDate }
                cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
            } catch (e: Exception) { false }
        }

        return if (monthlyExpenses.isNotEmpty()) {
            monthlyExpenses.sumOf { it.amount }
        } else {
            totalAmount / 12 // Примерно
        }
    }

    private fun findMostFrequentCategory(expenses: List<com.example.carcost.api.Expense>): String {
        if (expenses.isEmpty()) return "Нет данных"
        val categoryCounts = expenses.groupingBy { it.category }.eachCount()
        return categoryCounts.maxByOrNull { it.value }?.key ?: "Нет данных"
    }

    // 🔥 PDF ФУНКЦИОНАЛЬНОСТЬ
    private fun checkStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Для Android 11+
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:${requireContext().packageName}")
                startActivity(intent)
            } catch (e: Exception) {
                val intent = Intent()
                intent.action = Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                startActivity(intent)
            }
        } else {
            // Для старых версий
            requestPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                )
            )
        }
    }

    private fun showPdfOptionsDialog() {
        val options = arrayOf(
            "📊 Простой отчет",
            "📋 Подробный отчет",
            "🚗 Отчет с автомобилями"
        )

        AlertDialog.Builder(requireContext())
            .setTitle("Тип PDF отчета")
            .setItems(options) { dialog, which ->
                createPdfReport()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun createPdfReport() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                requireActivity().runOnUiThread {
                    btnCreatePdf.text = "Создание..."
                    btnCreatePdf.isEnabled = false
                }

                // Создаем заголовок отчета
                val currentDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                val title = "Отчет по расходам на автомобиль\n$currentDate"

                // Генерируем PDF
                val pdfFile = pdfGenerator.createSimplePdfReport(title, allExpenses, cars)

                requireActivity().runOnUiThread {
                    btnCreatePdf.text = "📄 Создать PDF"
                    btnCreatePdf.isEnabled = true

                    if (pdfFile != null) {
                        showPdfCreatedDialog(pdfFile)
                    } else {
                        Toast.makeText(requireContext(), "Ошибка создания PDF", Toast.LENGTH_SHORT).show()
                    }
                }

            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    btnCreatePdf.text = "📄 Создать PDF"
                    btnCreatePdf.isEnabled = true
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showPdfCreatedDialog(reportFile: File) {
        AlertDialog.Builder(requireContext())
            .setTitle("✅ PDF создан!")
            .setMessage("Файл сохранен:\n${reportFile.name}")
            .setPositiveButton("Открыть") { dialog, _ ->
                openPdfFile(reportFile)
                dialog.dismiss()
            }
            .setNegativeButton("Поделиться") { dialog, _ ->
                sharePdfFile(reportFile)
                dialog.dismiss()
            }
            .setNeutralButton("OK", null)
            .show()
    }

    private fun openPdfFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.provider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
            }

            // Проверяем есть ли приложение для просмотра PDF
            if (intent.resolveActivity(requireContext().packageManager) != null) {
                startActivity(intent)
            } else {
                Toast.makeText(requireContext(), "Установите приложение для просмотра PDF", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Ошибка открытия файла", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sharePdfFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.provider",
                file
            )

            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, uri)
                type = "application/pdf"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(Intent.createChooser(shareIntent, "Поделиться отчетом"))
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Ошибка отправки файла", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showLoading(show: Boolean) {
        tvLoading.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun showEmptyState() {
        tvTotalExpenses.text = "0 ₽"
        tvMonthlyAverage.text = "0 ₽"
        tvMostExpensiveCategory.text = "Нет данных"
        tvTotalCount.text = "0 записей"
    }

    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        if (authManager.isLoggedIn()) {
            loadReports()
        }
    }
}