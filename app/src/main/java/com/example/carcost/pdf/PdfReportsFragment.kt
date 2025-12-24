package com.example.carcost.pdf

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.carcost.R
import com.example.carcost.api.Expense
import com.example.carcost.api.Car
import com.example.carcost.supabase.ExpensesRepository
import com.example.carcost.supabase.CarsRepository
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class PdfReportsFragment : Fragment() {

    private lateinit var btnBack: Button
    private lateinit var btnGenerateReport: Button
    private lateinit var btnOpenReportsFolder: Button
    private lateinit var tvReportsCount: TextView
    private lateinit var rvReports: RecyclerView
    private lateinit var tvNoReports: TextView

    private lateinit var authManager: AuthManager
    private lateinit var expensesRepository: ExpensesRepository
    private lateinit var carsRepository: CarsRepository
    private lateinit var pdfGenerator: PdfGenerator
    private lateinit var reportsAdapter: ReportsAdapter

    private var expenses = emptyList<Expense>()
    private var cars = emptyList<Car>()
    private var reports = mutableListOf<File>()

    // 🔥 РЕГИСТРАЦИЯ ДЛЯ ЗАПРОСА РАЗРЕШЕНИЙ
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            showReportOptionsDialog()
        } else {
            Toast.makeText(requireContext(), "Разрешения необходимы для создания отчетов", Toast.LENGTH_SHORT).show()
            requestStoragePermission()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_pdf_reports, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        expensesRepository = ExpensesRepository(requireContext())
        carsRepository = CarsRepository(requireContext())
        pdfGenerator = PdfGenerator(requireContext())

        initViews(view)
        setupRecyclerView()
        setupClickListeners()

        loadExpenses()
        loadCars()
        loadSavedReports()
    }

    private fun initViews(view: View) {
        btnBack = view.findViewById(R.id.btnBack)
        btnGenerateReport = view.findViewById(R.id.btnGenerateReport)
        btnOpenReportsFolder = view.findViewById(R.id.btnOpenReportsFolder)
        tvReportsCount = view.findViewById(R.id.tvReportsCount)
        rvReports = view.findViewById(R.id.rvReports)
        tvNoReports = view.findViewById(R.id.tvNoReports)
    }

    private fun setupRecyclerView() {
        reportsAdapter = ReportsAdapter(reports) { reportFile ->
            showReportActionsDialog(reportFile)
        }
        rvReports.layoutManager = LinearLayoutManager(requireContext())
        rvReports.adapter = reportsAdapter
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            requireActivity().supportFragmentManager.popBackStack()
        }

        btnGenerateReport.setOnClickListener {
            if (expenses.isEmpty()) {
                Toast.makeText(requireContext(), "Нет данных для создания отчета", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (checkStoragePermission()) {
                showReportOptionsDialog()
            } else {
                requestStoragePermission()
            }
        }

        btnOpenReportsFolder.setOnClickListener {
            openReportsFolder()
        }
    }

    private fun loadExpenses() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = expensesRepository.getUserExpenses()

                requireActivity().runOnUiThread {
                    when (result) {
                        is com.example.carcost.api.ApiResponse.Success -> {
                            expenses = result.data
                            btnGenerateReport.isEnabled = expenses.isNotEmpty()

                            if (expenses.isEmpty()) {
                                btnGenerateReport.text = "Нет данных"
                                btnGenerateReport.isEnabled = false
                            }
                        }
                        is com.example.carcost.api.ApiResponse.Error -> {
                            Toast.makeText(requireContext(), "Ошибка загрузки данных", Toast.LENGTH_SHORT).show()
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

    private fun loadCars() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val result = carsRepository.getUserCars()

                requireActivity().runOnUiThread {
                    when (result) {
                        is com.example.carcost.api.ApiResponse.Success -> {
                            cars = result.data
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

    private fun loadSavedReports() {
        reports.clear()
        reports.addAll(pdfGenerator.getSavedReports())
        reportsAdapter.updateReports(reports)
        updateReportsCount()
        updateNoReportsVisibility()
    }

    private fun updateReportsCount() {
        tvReportsCount.text = "Сохранено отчетов: ${reports.size}"
    }

    private fun updateNoReportsVisibility() {
        tvNoReports.visibility = if (reports.isEmpty()) View.VISIBLE else View.GONE
        rvReports.visibility = if (reports.isEmpty()) View.GONE else View.VISIBLE
    }

    // 🔥 ПРОВЕРКА РАЗРЕШЕНИЙ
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
            // Для Android 11+ нужен специальный intent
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

    // 🔥 ДИАЛОГ ВЫБОРА ТИПА ОТЧЕТА
    private fun showReportOptionsDialog() {
        val options = arrayOf(
            "📊 Полный отчет (со статистикой)",
            "📝 Только список расходов",
            "🏷️ Отчет по категориям",
            "🚗 Отчет с автомобилями"
        )

        AlertDialog.Builder(requireContext())
            .setTitle("Выберите тип отчета")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> generateFullReport()
                    1 -> generateExpensesOnlyReport()
                    2 -> generateCategoryReport()
                    3 -> generateCarsReport()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun generateFullReport() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создание..."
                    btnGenerateReport.isEnabled = false
                }

                // Создаем заголовок отчета
                val currentDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                val title = "Полный отчет по расходам на автомобиль\n$currentDate"

                // Генерируем PDF
                val pdfFile = pdfGenerator.createSimplePdfReport(title, expenses, cars)

                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создать отчет"
                    btnGenerateReport.isEnabled = true

                    if (pdfFile != null) {
                        showReportCreatedDialog(pdfFile)
                        loadSavedReports() // Обновляем список
                    } else {
                        Toast.makeText(requireContext(), "Ошибка создания отчета", Toast.LENGTH_SHORT).show()
                    }
                }

            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создать отчет"
                    btnGenerateReport.isEnabled = true
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun generateExpensesOnlyReport() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создание..."
                    btnGenerateReport.isEnabled = false
                }

                val currentDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                val title = "Список расходов\n$currentDate"

                val pdfFile = pdfGenerator.createSimplePdfReport(title, expenses)

                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создать отчет"
                    btnGenerateReport.isEnabled = true

                    if (pdfFile != null) {
                        showReportCreatedDialog(pdfFile)
                        loadSavedReports()
                    } else {
                        Toast.makeText(requireContext(), "Ошибка создания отчета", Toast.LENGTH_SHORT).show()
                    }
                }

            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создать отчет"
                    btnGenerateReport.isEnabled = true
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun generateCategoryReport() {
        // Группируем расходы по категориям
        val groupedExpenses = expenses.groupBy { it.category }
        val allExpenses = mutableListOf<Expense>()

        groupedExpenses.forEach { (category, categoryExpenses) ->
            allExpenses.addAll(categoryExpenses)
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создание..."
                    btnGenerateReport.isEnabled = false
                }

                val currentDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                val title = "Отчет по категориям расходов\n$currentDate"

                val pdfFile = pdfGenerator.createSimplePdfReport(title, allExpenses)

                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создать отчет"
                    btnGenerateReport.isEnabled = true

                    if (pdfFile != null) {
                        showReportCreatedDialog(pdfFile)
                        loadSavedReports()
                    } else {
                        Toast.makeText(requireContext(), "Ошибка создания отчета", Toast.LENGTH_SHORT).show()
                    }
                }

            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создать отчет"
                    btnGenerateReport.isEnabled = true
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun generateCarsReport() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создание..."
                    btnGenerateReport.isEnabled = false
                }

                val currentDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                val title = "Отчет по автомобилям\n$currentDate"

                val pdfFile = pdfGenerator.createSimplePdfReport(title, expenses, cars)

                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создать отчет"
                    btnGenerateReport.isEnabled = true

                    if (pdfFile != null) {
                        showReportCreatedDialog(pdfFile)
                        loadSavedReports()
                    } else {
                        Toast.makeText(requireContext(), "Ошибка создания отчета", Toast.LENGTH_SHORT).show()
                    }
                }

            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    btnGenerateReport.text = "Создать отчет"
                    btnGenerateReport.isEnabled = true
                    Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // 🔥 ДИАЛОГ ПОСЛЕ СОЗДАНИЯ ОТЧЕТА
    private fun showReportCreatedDialog(reportFile: File) {
        AlertDialog.Builder(requireContext())
            .setTitle("✅ Отчет создан!")
            .setMessage("Файл сохранен в:\n${reportFile.name}")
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

    // 🔥 ДИАЛОГ ДЕЙСТВИЙ С ОТЧЕТОМ
    private fun showReportActionsDialog(reportFile: File) {
        val options = arrayOf("📄 Открыть", "📤 Поделиться", "🗑️ Удалить")

        AlertDialog.Builder(requireContext())
            .setTitle(reportFile.name)
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> openPdfFile(reportFile)
                    1 -> sharePdfFile(reportFile)
                    2 -> deleteReport(reportFile)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // 🔥 ОТКРЫТИЕ PDF ФАЙЛА
    private fun openPdfFile(file: File) {
        try {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                FileProvider.getUriForFile(
                    requireContext(),
                    "${requireContext().packageName}.provider",
                    file
                )
            } else {
                Uri.fromFile(file)
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
            }

            // Проверяем есть ли приложение для просмотра PDF
            val packageManager = requireContext().packageManager
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                // Предлагаем установить приложение
                Toast.makeText(requireContext(), "Установите приложение для просмотра PDF", Toast.LENGTH_SHORT).show()
                val marketIntent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("market://details?id=com.adobe.reader")
                }
                startActivity(marketIntent)
            }
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Ошибка открытия файла", Toast.LENGTH_SHORT).show()
        }
    }

    // 🔥 ПОДЕЛИТЬСЯ PDF ФАЙЛОМ
    private fun sharePdfFile(file: File) {
        try {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                FileProvider.getUriForFile(
                    requireContext(),
                    "${requireContext().packageName}.provider",
                    file
                )
            } else {
                Uri.fromFile(file)
            }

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

    // 🔥 УДАЛЕНИЕ ОТЧЕТА
    private fun deleteReport(file: File) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удалить отчет?")
            .setMessage("Вы уверены, что хотите удалить отчет ${file.name}?")
            .setPositiveButton("Удалить") { dialog, _ ->
                if (pdfGenerator.deleteReport(file)) {
                    Toast.makeText(requireContext(), "Отчет удален", Toast.LENGTH_SHORT).show()
                    loadSavedReports()
                } else {
                    Toast.makeText(requireContext(), "Ошибка удаления", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // 🔥 ОТКРЫТИЕ ПАПКИ С ОТЧЕТАМИ
    private fun openReportsFolder() {
        val directory = pdfGenerator.getReportsDirectory()

        if (directory.exists() && directory.listFiles()?.isNotEmpty() == true) {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(directory.absolutePath)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            try {
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Не удалось открыть папку", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(requireContext(), "Папка с отчетами пуста", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        loadSavedReports()
    }
}

// 🔥 АДАПТЕР ДЛЯ СПИСКА ОТЧЕТОВ
class ReportsAdapter(
    private var reports: List<File>,
    private val onReportClick: (File) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<ReportsAdapter.ReportViewHolder>() {

    class ReportViewHolder(itemView: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {
        val tvReportName: TextView = itemView.findViewById(R.id.tvReportName)
        val tvReportDate: TextView = itemView.findViewById(R.id.tvReportDate)
        val tvReportSize: TextView = itemView.findViewById(R.id.tvReportSize)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_report, parent, false)
        return ReportViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
        val reportFile = reports[position]

        holder.tvReportName.text = reportFile.name
        holder.tvReportDate.text = formatDate(reportFile.lastModified())
        holder.tvReportSize.text = formatFileSize(reportFile.length())

        holder.itemView.setOnClickListener {
            onReportClick(reportFile)
        }
    }

    override fun getItemCount(): Int = reports.size

    fun updateReports(newReports: List<File>) {
        reports = newReports
        notifyDataSetChanged()
    }

    private fun formatDate(timestamp: Long): String {
        val date = Date(timestamp)
        val format = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        return format.format(date)
    }

    private fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> "$size Б"
            size < 1024 * 1024 -> "${size / 1024} КБ"
            else -> "${size / (1024 * 1024)} МБ"
        }
    }
}