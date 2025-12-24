package com.example.carcost.pdf

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.graphics.*
import android.text.TextPaint
import com.example.carcost.api.Expense
import com.example.carcost.api.Car
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class AndroidPdfGenerator(private val context: Context) {

    companion object {
        private const val MARGIN = 50f
        private const val PAGE_WIDTH = 595 // A4 width in points
        private const val PAGE_HEIGHT = 842 // A4 height in points

        private const val TITLE_SIZE = 24f
        private const val HEADER_SIZE = 16f
        private const val NORMAL_SIZE = 12f
        private const val SMALL_SIZE = 10f

        private val COLOR_PRIMARY = Color.rgb(255, 111, 0)
        private val COLOR_SECONDARY = Color.rgb(33, 150, 243)
        private val COLOR_SUCCESS = Color.rgb(76, 175, 80)
        private val COLOR_WARNING = Color.rgb(255, 152, 0)
        private val COLOR_DANGER = Color.rgb(244, 67, 53)
        private val COLOR_GRAY = Color.rgb(117, 117, 117)
        private val COLOR_WHITE = Color.WHITE
        private val COLOR_BLACK = Color.BLACK
        private val COLOR_LIGHT_GRAY = Color.rgb(240, 240, 240)
    }

    // 🔥 ГЛАВНЫЙ МЕТОД СОЗДАНИЯ PDF
    fun createSimplePdfReport(
        title: String,
        expenses: List<Expense>,
        cars: List<Car> = emptyList()
    ): File? {
        return try {
            println("📄 [Android PDF] Начинаем создание PDF отчета: $title")
            println("📄 [Android PDF] Количество расходов: ${expenses.size}")

            // Создаем имя файла
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "CarCost_$timestamp.pdf"
            println("📄 [Android PDF] Имя файла: $fileName")

            // Создаем файл
            val directory = getReportsDirectory()
            println("📄 [Android PDF] Папка для отчетов: ${directory.absolutePath}")

            if (!directory.exists()) {
                val created = directory.mkdirs()
                println("📄 [Android PDF] Папка создана: $created")
            }

            val file = File(directory, fileName)
            println("📄 [Android PDF] Полный путь к файлу: ${file.absolutePath}")

            // Создаем PDF документ
            val document = PdfDocument()

            // Создаем первую страницу
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

            // Устанавливаем начальную позицию
            var currentY = MARGIN

            // Создаем кисти для текста
            val titlePaint = TextPaint().apply {
                color = COLOR_PRIMARY
                textSize = TITLE_SIZE
                isFakeBoldText = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val headerPaint = TextPaint().apply {
                color = COLOR_BLACK
                textSize = HEADER_SIZE
                isFakeBoldText = true
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val normalPaint = TextPaint().apply {
                color = COLOR_BLACK
                textSize = NORMAL_SIZE
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }

            val smallPaint = TextPaint().apply {
                color = COLOR_GRAY
                textSize = SMALL_SIZE
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }

            val grayPaint = TextPaint().apply {
                color = COLOR_GRAY
                textSize = NORMAL_SIZE
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }

            val whitePaint = TextPaint().apply {
                color = COLOR_WHITE
                textSize = NORMAL_SIZE
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }

            // Функция для создания новой страницы
            fun createNewPage(): Canvas {
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                currentY = MARGIN
                return page.canvas
            }

            // Заголовок (по центру)
            val titleWidth = titlePaint.measureText(title)
            val titleX = (PAGE_WIDTH - titleWidth) / 2
            canvas.drawText(title, titleX, currentY, titlePaint)
            currentY += TITLE_SIZE + 20

            // Дата создания (по центру)
            val currentDate = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
            val dateText = "Создан: $currentDate"
            val dateWidth = grayPaint.measureText(dateText)
            val dateX = (PAGE_WIDTH - dateWidth) / 2
            canvas.drawText(dateText, dateX, currentY, grayPaint)
            currentY += NORMAL_SIZE + 30

            // Линия-разделитель
            canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, Paint().apply {
                color = COLOR_GRAY
                strokeWidth = 1f
            })
            currentY += 20

            // Статистика если есть расходы
            if (expenses.isNotEmpty()) {
                println("📄 [Android PDF] Добавляем статистику")

                // Заголовок статистики
                canvas.drawText("📊 Статистика", MARGIN, currentY, headerPaint.apply {
                    color = COLOR_SECONDARY
                })
                currentY += HEADER_SIZE + 10

                val totalAmount = expenses.sumOf { it.amount }
                val totalCount = expenses.size

                // Общая сумма
                canvas.drawText("Общая сумма:", MARGIN, currentY, normalPaint)
                val amountText = "${formatCurrency(totalAmount)} ₽"
                val amountWidth = normalPaint.measureText(amountText)
                canvas.drawText(amountText, PAGE_WIDTH - MARGIN - amountWidth, currentY, normalPaint.apply {
                    color = COLOR_SUCCESS
                    isFakeBoldText = true
                })
                currentY += NORMAL_SIZE + 10

                // Количество расходов
                canvas.drawText("Количество расходов:", MARGIN, currentY, normalPaint)
                val countText = "$totalCount"
                val countWidth = normalPaint.measureText(countText)
                canvas.drawText(countText, PAGE_WIDTH - MARGIN - countWidth, currentY, normalPaint)
                currentY += NORMAL_SIZE + 20

                // Статистика по категориям
                val categoryStats = expenses.groupBy { it.category }
                    .mapValues { (_, categoryExpenses) -> categoryExpenses.sumOf { it.amount } }

                if (categoryStats.isNotEmpty()) {
                    canvas.drawText("🏷️ По категориям:", MARGIN, currentY, normalPaint.apply {
                        isFakeBoldText = true
                    })
                    currentY += NORMAL_SIZE + 5

                    categoryStats.entries.sortedByDescending { it.value }.forEach { (category, amount) ->
                        val categoryText = "• $category: ${formatCurrency(amount)} ₽"
                        canvas.drawText(categoryText, MARGIN + 20, currentY, normalPaint)
                        currentY += NORMAL_SIZE + 5

                        // Проверяем, не вышли ли за пределы страницы
                        if (currentY > PAGE_HEIGHT - 100) {
                            canvas = createNewPage()
                        }
                    }
                    currentY += 10
                }

                // Линия-разделитель
                canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, Paint().apply {
                    color = COLOR_GRAY
                    strokeWidth = 1f
                })
                currentY += 20
            }

            // Список расходов
            if (expenses.isNotEmpty()) {
                println("📄 [Android PDF] Добавляем таблицу расходов")

                canvas.drawText("📝 Детали расходов", MARGIN, currentY, headerPaint.apply {
                    color = COLOR_PRIMARY
                })
                currentY += HEADER_SIZE + 15

                // Заголовки таблицы
                val columnWidth = (PAGE_WIDTH - 2 * MARGIN) / 4

                // Фон для заголовков
                canvas.drawRect(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + NORMAL_SIZE + 10,
                    Paint().apply {
                        color = COLOR_PRIMARY
                    })

                // Текст заголовков
                canvas.drawText("Дата", MARGIN + 5, currentY + NORMAL_SIZE, whitePaint)
                canvas.drawText("Категория", MARGIN + columnWidth, currentY + NORMAL_SIZE, whitePaint)
                canvas.drawText("Сумма", MARGIN + 2 * columnWidth, currentY + NORMAL_SIZE, whitePaint)
                canvas.drawText("Авто", MARGIN + 3 * columnWidth, currentY + NORMAL_SIZE, whitePaint)

                currentY += NORMAL_SIZE + 15

                // Данные (первые 30 записей)
                val sortedExpenses = expenses.sortedByDescending { it.date }
                val displayExpenses = sortedExpenses.take(30)

                println("📝 [Android PDF] Добавляем ${displayExpenses.size} записей в таблицу")

                displayExpenses.forEachIndexed { index, expense ->
                    // Чередуем цвет фона для строк
                    if (index % 2 == 0) {
                        canvas.drawRect(MARGIN, currentY - 5, PAGE_WIDTH - MARGIN, currentY + NORMAL_SIZE + 5,
                            Paint().apply {
                                color = COLOR_LIGHT_GRAY
                                style = Paint.Style.FILL
                            })
                    }

                    canvas.drawText(formatDate(expense.date), MARGIN + 5, currentY + NORMAL_SIZE, normalPaint)
                    canvas.drawText(expense.category, MARGIN + columnWidth, currentY + NORMAL_SIZE, normalPaint)

                    val amountText = "${formatCurrency(expense.amount)} ₽"
                    val amountWidth = normalPaint.measureText(amountText)
                    canvas.drawText(amountText, MARGIN + 2 * columnWidth + columnWidth/2 - amountWidth/2,
                        currentY + NORMAL_SIZE, normalPaint)

                    canvas.drawText(expense.car?.plate ?: "-", MARGIN + 3 * columnWidth, currentY + NORMAL_SIZE, normalPaint)

                    currentY += NORMAL_SIZE + 15

                    // Проверяем, не вышли ли за пределы страницы
                    if (currentY > PAGE_HEIGHT - 100) {
                        canvas = createNewPage()

                        // Перерисовываем заголовок на новой странице
                        canvas.drawText("📝 Детали расходов (продолжение)", MARGIN, currentY, headerPaint.apply {
                            color = COLOR_PRIMARY
                        })
                        currentY += HEADER_SIZE + 15
                    }
                }

                if (expenses.size > 30) {
                    val moreText = "... и еще ${expenses.size - 30} записей"
                    val moreWidth = smallPaint.measureText(moreText)
                    val moreX = (PAGE_WIDTH - moreWidth) / 2
                    canvas.drawText(moreText, moreX, currentY + 10, smallPaint)
                    currentY += 20
                }

                currentY += 10

                // Линия-разделитель
                canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, Paint().apply {
                    color = COLOR_GRAY
                    strokeWidth = 1f
                })
                currentY += 20
            }

            // Список автомобилей если есть
            if (cars.isNotEmpty()) {
                println("🚗 [Android PDF] Добавляем таблицу автомобилей")

                canvas.drawText("🚗 Автомобили", MARGIN, currentY, headerPaint.apply {
                    color = COLOR_DANGER
                })
                currentY += HEADER_SIZE + 15

                val columnWidth = (PAGE_WIDTH - 2 * MARGIN) / 3

                // Фон для заголовков
                canvas.drawRect(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + NORMAL_SIZE + 10,
                    Paint().apply {
                        color = COLOR_DANGER
                    })

                // Текст заголовков
                canvas.drawText("Гос номер", MARGIN + 5, currentY + NORMAL_SIZE, whitePaint)
                canvas.drawText("Модель", MARGIN + columnWidth, currentY + NORMAL_SIZE, whitePaint)
                canvas.drawText("Год", MARGIN + 2 * columnWidth, currentY + NORMAL_SIZE, whitePaint)

                currentY += NORMAL_SIZE + 15

                cars.forEachIndexed { index, car ->
                    if (index % 2 == 0) {
                        canvas.drawRect(MARGIN, currentY - 5, PAGE_WIDTH - MARGIN, currentY + NORMAL_SIZE + 5,
                            Paint().apply {
                                color = COLOR_LIGHT_GRAY
                            })
                    }

                    canvas.drawText(car.plate, MARGIN + 5, currentY + NORMAL_SIZE, normalPaint)
                    canvas.drawText(car.model ?: "-", MARGIN + columnWidth, currentY + NORMAL_SIZE, normalPaint)
                    canvas.drawText(car.year?.toString() ?: "-", MARGIN + 2 * columnWidth, currentY + NORMAL_SIZE, normalPaint)

                    currentY += NORMAL_SIZE + 15

                    // Проверяем, не вышли ли за пределы страницы
                    if (currentY > PAGE_HEIGHT - 100) {
                        canvas = createNewPage()
                    }
                }

                currentY += 10

                // Линия-разделитель
                canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, Paint().apply {
                    color = COLOR_GRAY
                    strokeWidth = 1f
                })
                currentY += 20
            }

            // Подвал на каждой странице
            fun drawFooter(canvas: Canvas, pageNum: Int) {
                val footerText = "Страница $pageNum | Отчет сгенерирован в приложении CarCost"
                val footerWidth = smallPaint.measureText(footerText)
                val footerX = (PAGE_WIDTH - footerWidth) / 2

                // Линия над подвалом
                canvas.drawLine(MARGIN, PAGE_HEIGHT - 40f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 40f,
                    Paint().apply {
                        color = COLOR_GRAY
                        strokeWidth = 1f
                    })

                canvas.drawText(footerText, footerX, PAGE_HEIGHT - 20f, smallPaint)
            }

            // Рисуем подвал на текущей странице
            drawFooter(canvas, pageNumber)

            // Завершаем последнюю страницу
            document.finishPage(page)

            // Сохраняем в файл
            FileOutputStream(file).use { outputStream ->
                document.writeTo(outputStream)
            }
            document.close()

            println("✅ [Android PDF] Отчет создан: ${file.absolutePath}")
            println("✅ [Android PDF] Размер файла: ${file.length()} байт")

            file

        } catch (e: Exception) {
            println("❌ [Android PDF] Ошибка создания отчета: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    private fun formatCurrency(amount: Double): String {
        return try {
            NumberFormat.getNumberInstance(Locale("ru", "RU")).format(amount)
        } catch (e: Exception) {
            amount.toString()
        }
    }

    private fun formatDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            outputFormat.format(date ?: Date())
        } catch (e: Exception) {
            dateString
        }
    }

    // 🔥 ДОБАВЛЕННЫЕ МЕТОДЫ ДЛЯ СОВМЕСТИМОСТИ С PdfReportsFragment

    fun getSavedReports(): List<File> {
        return try {
            val directory = getReportsDirectory()
            if (!directory.exists()) {
                println("📁 [Android PDF] Папка отчетов не существует: ${directory.absolutePath}")
                return emptyList()
            }

            val files = directory.listFiles { file ->
                file.extension.equals("pdf", ignoreCase = true)
            } ?: emptyArray()

            val sortedFiles = files.sortedByDescending { it.lastModified() }
            println("📁 [Android PDF] Найдено отчетов: ${sortedFiles.size}")
            sortedFiles
        } catch (e: Exception) {
            println("❌ [Android PDF] Ошибка получения списка отчетов: ${e.message}")
            emptyList()
        }
    }

    fun deleteReport(file: File): Boolean {
        return try {
            val deleted = file.delete()
            println("🗑️ [Android PDF] Отчет удален: ${file.name} - успех: $deleted")
            deleted
        } catch (e: Exception) {
            println("❌ [Android PDF] Ошибка удаления отчета: ${e.message}")
            false
        }
    }

    fun calculateStatistics(expenses: List<Expense>): Map<String, Any> {
        return try {
            val totalAmount = expenses.sumOf { it.amount }
            val totalExpenses = expenses.size

            // Рассчитываем среднее за день (если есть расходы за последние 30 дней)
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -30)
            val thirtyDaysAgo = calendar.time

            val recentExpenses = expenses.filter { expense ->
                try {
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val expenseDate = dateFormat.parse(expense.date)
                    expenseDate.after(thirtyDaysAgo)
                } catch (e: Exception) { false }
            }

            val averagePerDay = if (recentExpenses.isNotEmpty()) {
                recentExpenses.sumOf { it.amount } / 30.0
            } else {
                totalAmount / 30.0
            }

            val categoryStats = expenses.groupBy { it.category }
                .mapValues { (_, categoryExpenses) -> categoryExpenses.sumOf { it.amount } }

            mapOf(
                "totalAmount" to totalAmount,
                "totalExpenses" to totalExpenses,
                "averagePerDay" to averagePerDay,
                "categoryStats" to categoryStats
            )
        } catch (e: Exception) {
            println("❌ [Android PDF] Ошибка расчета статистики: ${e.message}")
            emptyMap()
        }
    }

    // 🔥 ПОЛУЧЕНИЕ ПАПКИ ДЛЯ ОТЧЕТОВ (сделал public)
    fun getReportsDirectory(): File {
        return try {
            val directory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Для Android 10+ используем внутреннее хранилище приложения
                File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "CarCost/Reports")
            } else {
                // Для старых версий используем публичные документы
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "CarCost/Reports")
            }

            println("📁 [Android PDF] Путь к папке отчетов: ${directory.absolutePath}")
            println("📁 [Android PDF] Папка существует: ${directory.exists()}")

            if (!directory.exists()) {
                val created = directory.mkdirs()
                println("📁 [Android PDF] Папка создана: $created")
            }

            directory
        } catch (e: Exception) {
            println("❌ [Android PDF] Ошибка получения папки отчетов: ${e.message}")
            // Fallback: используем внутреннее хранилище приложения
            File(context.filesDir, "Reports")
        }
    }
}