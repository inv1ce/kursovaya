package com.example.carcost

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.carcost.api.Car
import com.example.carcost.api.Expense
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class CarsAdapter(
    private var cars: List<Car>,
    private var carExpenses: Map<Int, List<Expense>>,
    private val onViewExpenses: (Car) -> Unit,
    private val onEditCar: (Car) -> Unit,
    private val onDeleteCar: (Car) -> Unit
) : RecyclerView.Adapter<CarsAdapter.CarViewHolder>() {

    class CarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCarPlate: TextView = itemView.findViewById(R.id.tvCarPlate)
        val tvCarInfo: TextView = itemView.findViewById(R.id.tvCarInfo)
        val tvExpensesCount: TextView = itemView.findViewById(R.id.tvExpensesCount)
        val tvTotalSpent: TextView = itemView.findViewById(R.id.tvTotalSpent)
        val tvLastExpense: TextView = itemView.findViewById(R.id.item_tvLastExpense)
        val btnEditCar: Button = itemView.findViewById(R.id.item_btnEditCar)
        val btnDeleteCar: Button = itemView.findViewById(R.id.item_btnDeleteCar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_car, parent, false)
        return CarViewHolder(view)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        val car = cars[position]
        val expenses = carExpenses[car.id] ?: emptyList()

        holder.tvCarPlate.text = car.plate

        // Формируем информацию об авто
        val carInfo = mutableListOf<String>()
        car.model?.let { carInfo.add(it) }
        car.year?.let { carInfo.add(it.toString()) }
        holder.tvCarInfo.text = carInfo.joinToString(" • ")

        // Количество расходов
        holder.tvExpensesCount.text = "${expenses.size} ${getExpenseWord(expenses.size)}"

        // Общая сумма расходов
        val totalAmount = expenses.sumOf { it.amount }
        holder.tvTotalSpent.text = "Всего: ${NumberFormat.getNumberInstance().format(totalAmount)} ₽"

        // Последний расход
        val lastExpense = expenses.maxByOrNull { it.date }
        holder.tvLastExpense.text = if (lastExpense != null) {
            "Последний: ${formatDate(lastExpense.date)}"
        } else {
            "Нет расходов"
        }

        // Обработчики кликов
        // При клике на всю карточку - показываем расходы
        holder.itemView.setOnClickListener {
            onViewExpenses(car)
        }

        holder.btnEditCar.setOnClickListener {
            onEditCar(car)
        }

        holder.btnDeleteCar.setOnClickListener {
            onDeleteCar(car)
        }
    }

    override fun getItemCount(): Int = cars.size

    fun updateCars(newCars: List<Car>) {
        cars = newCars
        notifyDataSetChanged()
    }

    fun updateCarExpenses(newCarExpenses: Map<Int, List<Expense>>) {
        carExpenses = newCarExpenses
        notifyDataSetChanged()
    }

    private fun getExpenseWord(count: Int): String {
        return when {
            count % 10 == 1 && count % 100 != 11 -> "расход"
            count % 10 in 2..4 && count % 100 !in 12..14 -> "расхода"
            else -> "расходов"
        }
    }

    private fun formatDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd.MM", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            outputFormat.format(date ?: Date())
        } catch (e: Exception) {
            dateString
        }
    }
}