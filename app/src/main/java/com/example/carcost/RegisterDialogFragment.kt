package com.example.carcost

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RegisterDialogFragment : DialogFragment() {

    private lateinit var authManager: AuthManager
    private var onRegisterSuccessListener: (() -> Unit)? = null
    private var dialog: AlertDialog? = null

    override fun onAttach(context: Context) {
        super.onAttach(context)
        authManager = AuthManager(context)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val inflater = LayoutInflater.from(requireContext())
        val view = inflater.inflate(R.layout.dialog_register, null)

        val etFullName = view.findViewById<EditText>(R.id.etFullName)
        val etEmail = view.findViewById<EditText>(R.id.etEmail)
        val etPhone = view.findViewById<EditText>(R.id.etPhone)
        val etPassword = view.findViewById<EditText>(R.id.etPassword)
        val etConfirmPassword = view.findViewById<EditText>(R.id.etConfirmPassword)
        val tvSwitchToLogin = view.findViewById<TextView>(R.id.tvSwitchToLogin)

        val builder = AlertDialog.Builder(requireContext())
            .setView(view)
            .setTitle("Регистрация")
            .setPositiveButton("Зарегистрироваться", null)
            .setNegativeButton("Отмена") { dialog, which ->
                dialog.dismiss()
            }

        dialog = builder.create()

        dialog?.setOnShowListener { dialogInterface ->
            val positiveButton = (dialogInterface as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val fullName = etFullName.text.toString().trim()
                val email = etEmail.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val password = etPassword.text.toString().trim()
                val confirmPassword = etConfirmPassword.text.toString().trim()

                if (validateInput(fullName, email, phone, password, confirmPassword)) {
                    positiveButton.isEnabled = false
                    positiveButton.text = "Регистрация..."
                    performSupabaseRegistration(fullName, email, phone, password, positiveButton)
                }
            }
        }

        tvSwitchToLogin.setOnClickListener {
            showLoginDialog()
        }

        return dialog!!
    }

    fun setOnRegisterSuccessListener(listener: () -> Unit) {
        this.onRegisterSuccessListener = listener
    }

    private fun validateInput(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String
    ): Boolean {
        return when {
            fullName.isEmpty() -> {
                showToast("Введите полное имя")
                false
            }
            email.isEmpty() || !isValidEmail(email) -> {
                showToast("Введите корректный email")
                false
            }
            phone.isEmpty() -> {
                showToast("Введите номер телефона")
                false
            }
            password.length < 6 -> {
                showToast("Пароль должен содержать минимум 6 символов")
                false
            }
            password != confirmPassword -> {
                showToast("Пароли не совпадают")
                false
            }
            else -> true
        }
    }

    private fun performSupabaseRegistration(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        button: Button
    ) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                println("🔐 [REGISTER] Starting REAL Supabase registration for: $email")

                val authResult = authManager.supabaseSignUp(email, password, fullName, phone)

                if (authResult.success) {
                    println("🔐 [REGISTER] REAL Supabase registration successful")
                    showToast("✅ Регистрация успешна! Добро пожаловать!")
                    onRegisterSuccessListener?.invoke()
                    dialog?.dismiss()
                } else {
                    println("🔐 [REGISTER] Supabase registration failed: ${authResult.error}")

                    val errorMessage = when {
                        authResult.error?.contains("уже существует") == true ->
                            "Пользователь с таким email уже зарегистрирован"
                        authResult.error?.contains("password") == true ->
                            "Пароль слишком слабый"
                        authResult.error?.contains("email") == true ->
                            "Некорректный email адрес"
                        authResult.error?.contains("Регистрация успешна") == true -> {
                            // Регистрация успешна, но нужен вход
                            "Регистрация успешна! Пожалуйста, войдите в систему"
                        }
                        else -> authResult.error ?: "Ошибка регистрации"
                    }

                    showToast(errorMessage)
                    button.isEnabled = true
                    button.text = "Зарегистрироваться"
                }
            } catch (e: Exception) {
                println("🔐 [REGISTER] Exception during registration: ${e.message}")
                showToast("Ошибка сети: ${e.message}")
                button.isEnabled = true
                button.text = "Зарегистрироваться"
            }
        }
    }

    private fun showLoginDialog() {
        dialog?.dismiss()
        val loginDialog = LoginDialogFragment()
        loginDialog.setOnLoginSuccessListener {
            onRegisterSuccessListener?.invoke()
        }
        loginDialog.show(parentFragmentManager, "login_dialog")
    }

    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun showToast(message: String) {
        if (isAdded && context != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }
}