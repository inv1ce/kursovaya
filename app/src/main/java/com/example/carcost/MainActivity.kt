package com.example.carcost

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.carcost.api.RetrofitClient
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        RetrofitClient.initialize(applicationContext)

        bottomNavigation = findViewById(R.id.bottom_navigation)

        bottomNavigation.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_expenses -> {
                    showFragment(ExpensesFragment())
                    true
                }
                R.id.nav_add -> {
                    showFragment(AddExpenseFragment())
                    true
                }
                R.id.nav_reports -> {
                    showFragment(ReportsFragment())
                    true
                }
                R.id.nav_profile -> {
                    showFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }

        if (savedInstanceState == null) {
            showFragment(ExpensesFragment())
            bottomNavigation.selectedItemId = R.id.nav_expenses
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    // Методы для навигации
    fun navigateToCars() {
        val carsFragment = CarsFragment()
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, carsFragment)
            .addToBackStack("cars")
            .commit()
    }

    fun navigateToProfile() {
        bottomNavigation.selectedItemId = R.id.nav_profile
        showFragment(ProfileFragment())
    }

    fun navigateToExpenses() {
        // Если фрагмент уже в стеке, просто показываем его
        val existingFragment = supportFragmentManager.findFragmentByTag("expenses")
        if (existingFragment != null) {
            supportFragmentManager.popBackStack("expenses", 0)
        } else {
            showFragment(ExpensesFragment())
        }
        bottomNavigation.selectedItemId = R.id.nav_expenses
    }

    fun navigateToAddExpense() {
        bottomNavigation.selectedItemId = R.id.nav_add
        showFragment(AddExpenseFragment())
    }

    fun navigateToReports() {
        bottomNavigation.selectedItemId = R.id.nav_reports
        showFragment(ReportsFragment())
    }

    fun navigateToPdfReports() {
        val pdfReportsFragment = com.example.carcost.pdf.PdfReportsFragment()
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, pdfReportsFragment)
            .addToBackStack("pdf_reports")
            .commit()
    }

    // Метод для показа деталей расхода
    fun showExpenseDetails(expense: com.example.carcost.api.Expense) {
        val expenseDetailFragment = ExpenseDetailFragment().apply {
            arguments = Bundle().apply {
                putInt("expenseId", expense.id ?: -1)
            }
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, expenseDetailFragment)
            .addToBackStack("expense_detail")
            .commit()
    }

    // Метод для редактирования расхода
    fun editExpense(expenseId: Int) {
        val editExpenseFragment = EditExpenseFragment().apply {
            arguments = Bundle().apply {
                putInt("expenseId", expenseId)
            }
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, editExpenseFragment)
            .addToBackStack("edit_expense")
            .commit()
    }

    override fun onBackPressed() {
        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)

        when (currentFragment) {
            is AddExpenseFragment, is ProfileFragment, is EditExpenseFragment, is ExpenseDetailFragment -> {
                navigateToExpenses()
            }
            else -> {
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else {
                    super.onBackPressed()
                }
            }
        }
    }
}