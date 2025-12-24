package com.example.carcost

import android.os.Bundle
import androidx.navigation.NavController

class NavigationManager(private var navController: NavController? = null) {

    fun setNavController(navController: NavController) {
        this.navController = navController
    }

    fun navigateToExpenses() {
        navController?.navigate(R.id.expensesFragment)
    }

    fun navigateToAddExpense() {
        navController?.navigate(R.id.addExpenseFragment)
    }

    fun navigateToReports() {
        navController?.navigate(R.id.reportsFragment)
    }

    fun navigateToProfile() {
        navController?.navigate(R.id.profileFragment)
    }

    fun navigateBack() {
        navController?.popBackStack()
    }

    fun clearNavController() {
        navController = null
    }

    fun navigateToFragment(fragmentId: Int) {
        navController?.navigate(fragmentId)
    }

    fun navigateToFragmentWithArgs(fragmentId: Int, args: Bundle?) {
        navController?.navigate(fragmentId, args)
    }
}