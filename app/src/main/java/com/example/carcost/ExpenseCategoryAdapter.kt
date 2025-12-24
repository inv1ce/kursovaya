package com.example.carcost

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.carcost.api.ExpenseCategory

class ExpenseCategoryAdapter(
    private var categories: List<ExpenseCategory>,
    private val onCategoryClick: (ExpenseCategory) -> Unit
) : RecyclerView.Adapter<ExpenseCategoryAdapter.CategoryViewHolder>() {

    private val items = mutableListOf<ExpenseCategory>()
    private var selectedPosition = 0

    init {
        // Создаем бесконечный список для горизонтального скролла
        items.addAll(categories)
        items.addAll(categories)
        items.addAll(categories)

        // Выбираем первую категорию по умолчанию
        if (categories.isNotEmpty()) {
            categories[0].isSelected = true
        }
    }

    class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCategoryIcon: TextView = itemView.findViewById(R.id.tvCategoryIcon)
        val tvCategoryName: TextView = itemView.findViewById(R.id.tvCategoryName)
        val categoryLayout: View = itemView.findViewById(R.id.categoryItemLayout)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_category, parent, false)
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val actualPosition = position % categories.size
        val category = categories[actualPosition]

        holder.tvCategoryIcon.text = category.emoji
        holder.tvCategoryName.text = category.name

        // Подсветка выбранной категории
        if (category.isSelected) {
            holder.categoryLayout.setBackgroundResource(R.drawable.category_selected_background)
        } else {
            holder.categoryLayout.setBackgroundResource(R.drawable.category_item_background)
        }

        holder.itemView.setOnClickListener {
            selectCategory(actualPosition)
            onCategoryClick(category)
        }
    }

    override fun getItemCount(): Int = Integer.MAX_VALUE

    fun selectCategory(position: Int) {
        // Снимаем выделение со всех категорий
        categories.forEach { it.isSelected = false }
        // Выделяем выбранную категорию
        categories[position].isSelected = true
        selectedPosition = position
        notifyDataSetChanged()
    }

    fun getSelectedCategory(): ExpenseCategory? {
        return categories.find { it.isSelected }
    }

    fun updateCategories(newCategories: List<ExpenseCategory>) {
        categories = newCategories
        notifyDataSetChanged()
    }
}