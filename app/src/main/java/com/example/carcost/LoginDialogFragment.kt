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

class LoginDialogFragment : DialogFragment() {

    private lateinit var authManager: AuthManager
    private var onLoginSuccessListener: (() -> Unit)? = null
    private var dialog: AlertDialog? = null
    private var etLogin: EditText? = null
    private var etPassword: EditText? = null
    private var positiveButton: Button? = null

    override fun onAttach(context: Context) {
        super.onAttach(context)
        authManager = AuthManager(context)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val inflater = LayoutInflater.from(requireContext())
        val view = inflater.inflate(R.layout.dialog_login, null)

        etLogin = view.findViewById<EditText>(R.id.etLogin)
        etPassword = view.findViewById<EditText>(R.id.etPassword)
        val tvSwitchToRegister = view.findViewById<TextView>(R.id.tvSwitchToRegister)
        val tvForgotPassword = view.findViewById<TextView>(R.id.tvForgotPassword)

        // Предзаполняем email если передан
        arguments?.getString("prefilled_email")?.let { email ->
            etLogin?.setText(email)
        }

        val builder = AlertDialog.Builder(requireContext())
            .setView(view)
            .setTitle("Вход в аккаунт")
            .setPositiveButton("Войти", null)
            .setNegativeButton("Отмена") { dialog, which ->
                dialog.dismiss()
            }

        dialog = builder.create()

        dialog?.setOnShowListener { dialogInterface ->
            positiveButton = (dialogInterface as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton?.setOnClickListener {
                val login = etLogin?.text.toString().trim()
                val password = etPassword?.text.toString().trim()

                if (login.isNotEmpty() && password.isNotEmpty()) {
                    if (isValidEmail(login)) {
                        positiveButton?.isEnabled = false
                        positiveButton?.text = "Вход..."
                        performSupabaseLogin(login, password, positiveButton)
                    } else {
                        showToast("Введите корректный email")
                    }
                } else {
                    showToast("Заполните все поля")
                }
            }
        }

        tvSwitchToRegister.setOnClickListener {
            showRegisterDialog()
        }

        tvForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }

        return dialog!!
    }

    fun setOnLoginSuccessListener(listener: () -> Unit) {
        this.onLoginSuccessListener = listener
    }

    private fun performSupabaseLogin(email: String, password: String, button: Button?) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                println("🔐 [LOGIN] Starting Supabase login for: $email")

                val authResult = authManager.supabaseSignIn(email, password)

                if (authResult.success) {
                    println("🔐 [LOGIN] Supabase login successful")
                    showToast("✅ Вход выполнен успешно!")

                    // 🔥 УДАЛЕН ВЫЗОВ syncBonusesWithSupabase (больше нет бонусов)

                    onLoginSuccessListener?.invoke()
                    dialog?.dismiss()
                } else {
                    println("🔐 [LOGIN] Supabase login failed: ${authResult.error}")

                    val errorMessage = when {
                        authResult.error?.contains("Неверный email или пароль") == true ->
                            "Неверный email или пароль"
                        authResult.error?.contains("Email не подтвержден") == true ->
                            "Email не подтвержден. Проверьте вашу почту"
                        authResult.error?.contains("Слишком много попыток") == true ->
                            "Слишком много попыток. Попробуйте позже"
                        else -> authResult.error ?: "Ошибка входа"
                    }

                    showToast(errorMessage)
                    button?.isEnabled = true
                    button?.text = "Войти"
                }
            } catch (e: Exception) {
                println("🔐 [LOGIN] Exception during login: ${e.message}")
                showToast("Ошибка сети: ${e.message}")
                button?.isEnabled = true
                button?.text = "Войти"
            }
        }
    }

    private fun showRegisterDialog() {
        dialog?.dismiss()
        val registerDialog = RegisterDialogFragment()
        registerDialog.setOnRegisterSuccessListener {
            onLoginSuccessListener?.invoke()
        }
        registerDialog.show(parentFragmentManager, "register_dialog")
    }

    private fun showForgotPasswordDialog() {
        if (!isAdded || context == null) return

        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_forgot_password, null)
        val etEmail = dialogView.findViewById<EditText>(R.id.etEmail)

        // Предзаполняем email из поля входа
        val currentEmail = etLogin?.text?.toString()
        currentEmail?.let { etEmail.setText(it) }

        AlertDialog.Builder(requireContext())
            .setTitle("Восстановление пароля")
            .setView(dialogView)
            .setPositiveButton("Отправить инструкции") { dialog, which ->
                val email = etEmail.text.toString()
                if (email.isNotEmpty() && isValidEmail(email)) {
                    performPasswordReset(email)
                } else {
                    showToast("Введите корректный email")
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun performPasswordReset(email: String) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                println("🔐 [PASSWORD RESET] Starting password reset for: $email")

                val success = authManager.resetPassword(email)

                if (success) {
                    showToast("✅ Инструкции по сбросу пароля отправлены на email")
                } else {
                    showToast("❌ Ошибка при отправке инструкций")
                }
            } catch (e: Exception) {
                println("🔐 [PASSWORD RESET] Error: ${e.message}")
                showToast("❌ Ошибка сети при сбросе пароля")
            }
        }
    }

    private fun showLoginDialogAfterRegistration(email: String) {
        dialog?.dismiss()
        val loginDialog = LoginDialogFragment().apply {
            setOnLoginSuccessListener {
                onLoginSuccessListener?.invoke()
            }
            arguments = Bundle().apply {
                putString("prefilled_email", email)
            }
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