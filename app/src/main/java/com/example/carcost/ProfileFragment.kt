package com.example.carcost

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private lateinit var authManager: AuthManager

    // Основные контейнеры
    private lateinit var guestContainer: LinearLayout
    private lateinit var profileContainer: LinearLayout

    // Элементы профиля
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfilePhone: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvProfileStatus: TextView
    private lateinit var btnEditProfile: Button
    private lateinit var btnProfileBack: Button
    private lateinit var btnProfileLogout: Button
    private lateinit var btnProfileAuth: Button

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        initializeViews(view)
        setupClickListeners()
        checkAuthStatus()
    }

    private fun initializeViews(view: View) {
        // Контейнеры
        guestContainer = view.findViewById(R.id.guestContainer)
        profileContainer = view.findViewById(R.id.profileContainer)

        // Основные элементы
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfilePhone = view.findViewById(R.id.tvProfilePhone)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvProfileStatus = view.findViewById(R.id.tvProfileStatus)
        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        btnProfileBack = view.findViewById(R.id.btnProfileBack)
        btnProfileLogout = view.findViewById(R.id.btnProfileLogout)
        btnProfileAuth = view.findViewById(R.id.btnProfileAuth)
    }

    private fun setupClickListeners() {
        btnEditProfile.setOnClickListener {
            navigateToEditProfile()
        }

        btnProfileAuth.setOnClickListener {
            showAuthDialog()
        }

        btnProfileLogout.setOnClickListener {
            showLogoutConfirmation()
        }

        btnProfileBack.setOnClickListener {
            // Возвращаемся к расходам
            (activity as? MainActivity)?.navigateToExpenses()
        }
    }

    private fun checkAuthStatus() {
        println("🔐 [PROFILE] Checking auth status...")
        println("🔐 [PROFILE] isLoggedIn: ${authManager.isLoggedIn()}")
        println("🔐 [PROFILE] supabaseUserId: ${authManager.getSupabaseUserId()}")
        println("🔐 [PROFILE] token: ${authManager.getSupabaseToken()?.take(10)}...")
        println("🔐 [PROFILE] User full name from local: ${authManager.getUserFullName()}")
        println("🔐 [PROFILE] User email from local: ${authManager.getUserEmail()}")
        println("🔐 [PROFILE] User phone from local: ${authManager.getUserPhone()}")

        if (authManager.isLoggedIn()) {
            println("🔐 [PROFILE] User is logged in, showing profile")
            showProfile()
            loadUserProfile()
        } else {
            println("🔐 [PROFILE] User is not logged in, showing guest view")
            showGuestView()
        }
    }

    private fun showGuestView() {
        guestContainer.visibility = View.VISIBLE
        profileContainer.visibility = View.GONE
        btnEditProfile.visibility = View.GONE
    }

    private fun showProfile() {
        guestContainer.visibility = View.GONE
        profileContainer.visibility = View.VISIBLE
        btnEditProfile.visibility = View.VISIBLE
    }

    private fun navigateToEditProfile() {
        val editProfileFragment = EditProfileFragment()
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, editProfileFragment)
            .addToBackStack("edit_profile")
            .commit()
    }

    private fun showAuthDialog() {
        try {
            val loginDialog = LoginDialogFragment()
            loginDialog.setOnLoginSuccessListener {
                showProfile()
                loadUserProfile()
                Toast.makeText(requireContext(), "Добро пожаловать!", Toast.LENGTH_SHORT).show()
            }
            loginDialog.show(parentFragmentManager, "login_dialog")
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Ошибка открытия диалога входа", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadUserProfile() {
        if (authManager.isLoggedIn()) {
            // ПЕРВОЕ: Пробуем получить данные из SupabaseUser
            val supabaseUser = authManager.getSupabaseCurrentUser()

            if (supabaseUser != null) {
                println("🔐 [PROFILE] Loading data from SupabaseUser")
                println("🔐 [PROFILE] User email: ${supabaseUser.email}")
                println("🔐 [PROFILE] User display name: ${supabaseUser.getDisplayName()}")
                println("🔐 [PROFILE] User phone: ${supabaseUser.getDisplayPhone()}")

                tvProfileName.text = supabaseUser.getDisplayName()
                tvProfilePhone.text = supabaseUser.getDisplayPhone()
                tvProfileEmail.text = supabaseUser.email ?: "Не указан"
                tvProfileStatus.text = "✅ Аккаунт активен (Supabase)"

                // Сохраняем эти данные локально на будущее
                authManager.saveUserProfile(
                    supabaseUser.getDisplayName(),
                    supabaseUser.getDisplayPhone(),
                    supabaseUser.email ?: ""
                )
            } else {
                // ВТОРОЕ: Пробуем локальные данные
                println("🔐 [PROFILE] SupabaseUser is null, trying local data")

                val userName = authManager.getUserFullName() ?: authManager.getUserName() ?: "Пользователь"
                val userPhone = authManager.getUserPhone() ?: "Не указан"
                val userEmail = authManager.getUserEmail() ?: "Не указан"

                println("🔐 [PROFILE] Local data - Name: $userName, Phone: $userPhone, Email: $userEmail")

                tvProfileName.text = userName
                tvProfilePhone.text = userPhone
                tvProfileEmail.text = userEmail
                tvProfileStatus.text = "✅ Аккаунт активен (локально)"
            }
        } else {
            println("🔐 [PROFILE] User not logged in")
            tvProfileName.text = "Гость"
            tvProfilePhone.text = "Не указан"
            tvProfileEmail.text = "Не указан"
            tvProfileStatus.text = "⚠️ Не авторизован"
        }
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("Выход из аккаунта")
            .setMessage("Вы уверены, что хотите выйти?")
            .setPositiveButton("Выйти") { dialog, _ ->
                logoutUser()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun logoutUser() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                println("🔐 [PROFILE] Starting logout...")
                val success = authManager.supabaseSignOut()

                if (success) {
                    Toast.makeText(requireContext(), "✅ Выход выполнен успешно", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "✅ Выход выполнен", Toast.LENGTH_SHORT).show()
                }

                showGuestView()

            } catch (e: Exception) {
                println("🔐 [PROFILE] Exception during logout: ${e.message}")
                Toast.makeText(requireContext(), "✅ Выход выполнен", Toast.LENGTH_SHORT).show()
                authManager.logoutWithClear()
                showGuestView()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkAuthStatus()
    }
}