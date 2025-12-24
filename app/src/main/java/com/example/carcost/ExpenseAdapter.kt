package com.example.carcost

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.carcost.api.Expense

class ExpenseAdapter(
    private var expenses: List<Expense>,
    private val onExpenseClick: (Expense) -> Unit
) : RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder>() {

    class ExpenseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCategoryEmoji: TextView? = itemView.findViewById(R.id.tvCategoryEmoji)
        val tvCategory: TextView? = itemView.findViewById(R.id.tvCategory)
        val tvAmount: TextView? = itemView.findViewById(R.id.tvAmount)
        val tvDate: TextView? = itemView.findViewById(R.id.tvDate)
        val tvDescription: TextView? = itemView.findViewById(R.id.tvDescription)
        val tvCar: TextView? = itemView.findViewById(R.id.tvCar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_expense_card, parent, false)
        return ExpenseViewHolder(view)
    }

    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        val expense = expenses[position]

        // Безопасная установка значений для всех TextView
        holder.tvCategoryEmoji?.text = expense.getCategoryEmoji()
        holder.tvCategory?.text = expense.category
        holder.tvAmount?.text = expense.getFormattedAmount()
        holder.tvDate?.text = expense.getFormattedDate()

        // Автомобиль (если есть)
        expense.car?.let { car ->
            holder.tvCar?.text = "🚗 ${car.plate}"
            holder.tvCar?.visibility = View.VISIBLE
        } ?: run {
            holder.tvCar?.visibility = View.GONE
        }

        // Описание (если есть)
        if (!expense.description.isNullOrEmpty()) {
            holder.tvDescription?.text = expense.description
            holder.tvDescription?.visibility = View.VISIBLE
        } else {
            holder.tvDescription?.visibility = View.GONE
        }

        // Обработчик клика
        holder.itemView.setOnClickListener {
            onExpenseClick(expense)
        }
    }

    override fun getItemCount(): Int = expenses.size

    fun updateExpenses(newExpenses: List<Expense>) {
        expenses = newExpenses
        notifyDataSetChanged()
    }
}