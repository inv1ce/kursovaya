package com.example.carcost

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.carcost.utils.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import java.text.SimpleDateFormat
import java.util.*

class EditProfileFragment : Fragment() {

    private lateinit var authManager: AuthManager

    // Навигация
    private lateinit var btnEditBack: Button

    // Поля формы
    private lateinit var etEditLastName: EditText
    private lateinit var etEditFirstName: EditText
    private lateinit var etEditMiddleName: EditText
    private lateinit var tvNoMiddleName: TextView
    private lateinit var btnEditMale: Button
    private lateinit var btnEditFemale: Button
    private lateinit var etEditBirthDate: EditText
    private lateinit var etEditPhone: EditText
    private lateinit var etEditEmail: EditText
    private lateinit var btnEditCancel: Button
    private lateinit var btnEditSave: Button

    private val calendar = Calendar.getInstance()
    private var hasMiddleName = true
    private var selectedGender = "M"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_edit_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        initializeViews(view)
        setupClickListeners()
        setupKeyboardClosing(view)
        loadUserData()
    }

    private fun initializeViews(view: View) {
        // Навигация
        btnEditBack = view.findViewById(R.id.btnEditBack)

        // Поля формы
        etEditLastName = view.findViewById(R.id.etEditLastName)
        etEditFirstName = view.findViewById(R.id.etEditFirstName)
        etEditMiddleName = view.findViewById(R.id.etEditMiddleName)
        tvNoMiddleName = view.findViewById(R.id.tvNoMiddleName)
        btnEditMale = view.findViewById(R.id.btnEditMale)
        btnEditFemale = view.findViewById(R.id.btnEditFemale)
        etEditBirthDate = view.findViewById(R.id.etEditBirthDate)
        etEditPhone = view.findViewById(R.id.etEditPhone)
        etEditEmail = view.findViewById(R.id.etEditEmail)
        btnEditCancel = view.findViewById(R.id.btnEditCancel)
        btnEditSave = view.findViewById(R.id.btnEditSave)
    }

    private fun setupKeyboardClosing(rootView: View) {
        val mainContainer = rootView.findViewById<ViewGroup>(R.id.editProfileContainer)
        if (mainContainer != null) {
            mainContainer.setOnClickListener {
                hideKeyboard()
            }
        } else {
            rootView.setOnClickListener {
                hideKeyboard()
            }
        }

        setupDoneButton(etEditLastName)
        setupDoneButton(etEditFirstName)
        setupDoneButton(etEditMiddleName)
        setupDoneButton(etEditPhone)
        setupDoneButton(etEditEmail)

        val editTexts = listOf(etEditLastName, etEditFirstName, etEditMiddleName, etEditPhone, etEditEmail)
        editTexts.forEach { editText ->
            editText.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) {
                    // Дополнительная логика при потере фокуса
                }
            }
        }
    }

    private fun setupDoneButton(editText: EditText) {
        editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                hideKeyboard()
                true
            } else {
                false
            }
        }
    }

    private fun hideKeyboard() {
        val view = requireActivity().currentFocus
        view?.let {
            val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(it.windowToken, 0)
        }
    }

    private fun setupClickListeners() {
        btnEditBack.setOnClickListener {
            requireActivity().supportFragmentManager.popBackStack()
        }

        tvNoMiddleName.setOnClickListener {
            toggleMiddleName()
        }

        btnEditMale.setOnClickListener {
            setGender("M")
        }

        btnEditFemale.setOnClickListener {
            setGender("F")
        }

        etEditBirthDate.setOnClickListener {
            showDatePicker()
        }

        etEditBirthDate.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                showDatePicker()
            }
        }

        btnEditCancel.setOnClickListener {
            hideKeyboard()
            requireActivity().supportFragmentManager.popBackStack()
        }

        btnEditSave.setOnClickListener {
            saveProfile()
        }
    }

    private fun toggleMiddleName() {
        hasMiddleName = !hasMiddleName

        if (hasMiddleName) {
            etEditMiddleName.visibility = View.VISIBLE
            tvNoMiddleName.text = "Нет отчества"
            etEditMiddleName.isEnabled = true
        } else {
            etEditMiddleName.visibility = View.GONE
            tvNoMiddleName.text = "Добавить отчество"
            etEditMiddleName.setText("")
            etEditMiddleName.isEnabled = false
        }
    }

    private fun setGender(gender: String) {
        selectedGender = gender
        updateGenderButtons()
    }

    private fun updateGenderButtons() {
        if (selectedGender == "M") {
            btnEditMale.setBackgroundResource(R.drawable.button_tab_selected)
            btnEditFemale.setBackgroundResource(R.drawable.button_tab_unselected)
        } else {
            btnEditMale.setBackgroundResource(R.drawable.button_tab_unselected)
            btnEditFemale.setBackgroundResource(R.drawable.button_tab_selected)
        }
    }

    private fun showDatePicker() {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
            calendar.set(selectedYear, selectedMonth, selectedDay)
            val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            etEditBirthDate.setText(dateFormat.format(calendar.time))
        }, year, month, day)

        datePicker.show()
    }

    private fun loadUserData() {
        if (authManager.isLoggedIn()) {
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    val supabaseUser = authManager.getSupabaseCurrentUser()
                    if (supabaseUser != null) {
                        populateFormWithSupabaseData(supabaseUser)
                    } else {
                        populateFormWithLocalData()
                    }
                } catch (e: Exception) {
                    populateFormWithLocalData()
                }
            }
        } else {
            populateFormWithLocalData()
        }
    }

    private fun populateFormWithSupabaseData(supabaseUser: com.example.carcost.api.SupabaseUser) {
        val fullName = supabaseUser.getDisplayName()
        val phone = supabaseUser.getDisplayPhone()
        val email = supabaseUser.email ?: ""

        val nameParts = fullName.split(" ").toMutableList()

        etEditLastName.setText(nameParts.getOrNull(0) ?: "")
        etEditFirstName.setText(nameParts.getOrNull(1) ?: "")

        val middleName = nameParts.getOrNull(2)
        if (middleName.isNullOrEmpty()) {
            hasMiddleName = false
            toggleMiddleName()
        } else {
            etEditMiddleName.setText(middleName)
            hasMiddleName = true
            toggleMiddleName()
        }

        etEditPhone.setText(phone)
        etEditEmail.setText(email)

        setGender("M")
    }

    private fun populateFormWithLocalData() {
        val userName = authManager.getUserFullName() ?: authManager.getUserName() ?: "Пользователь"
        val userPhone = authManager.getUserPhone() ?: ""
        val userEmail = authManager.getUserEmail() ?: ""

        val nameParts = userName.split(" ").toMutableList()

        etEditLastName.setText(nameParts.getOrNull(0) ?: "")
        etEditFirstName.setText(nameParts.getOrNull(1) ?: "")

        val middleName = nameParts.getOrNull(2)
        if (middleName.isNullOrEmpty()) {
            hasMiddleName = false
            toggleMiddleName()
        } else {
            etEditMiddleName.setText(middleName)
            hasMiddleName = true
            toggleMiddleName()
        }

        etEditPhone.setText(userPhone)
        etEditEmail.setText(userEmail)

        setGender("M")
    }

    // 🔥 ИСПРАВЛЕННЫЙ МЕТОД СОХРАНЕНИЯ
    private fun saveProfile() {
        val lastName = etEditLastName.text.toString().trim()
        val firstName = etEditFirstName.text.toString().trim()
        val middleName = if (hasMiddleName) etEditMiddleName.text.toString().trim() else ""
        val birthDate = etEditBirthDate.text.toString().trim()
        val phone = etEditPhone.text.toString().trim()
        val email = etEditEmail.text.toString().trim()

        // Базовая валидация
        if (lastName.isEmpty() || firstName.isEmpty()) {
            Toast.makeText(requireContext(), "Заполните обязательные поля (Фамилия и Имя)", Toast.LENGTH_SHORT).show()
            return
        }

        if (phone.isEmpty()) {
            Toast.makeText(requireContext(), "Введите номер телефона", Toast.LENGTH_SHORT).show()
            return
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(requireContext(), "Введите корректный email", Toast.LENGTH_SHORT).show()
            return
        }

        // Формируем полное имя
        val fullName = buildString {
            append(lastName)
            append(" ")
            append(firstName)
            if (middleName.isNotEmpty()) {
                append(" ")
                append(middleName)
            }
        }

        // Показываем индикатор сохранения
        showSavingProgress(true)

        // 🔥 ИСПОЛЬЗУЕМ НОВЫЙ УПРОЩЕННЫЙ МЕТОД
        CoroutineScope(Dispatchers.Main).launch {
            try {
                // Сохраняем локально
                authManager.saveUserProfile(fullName, phone, email)

                // Пытаемся синхронизировать с Supabase
                val supabaseUserId = authManager.getSupabaseUserId()
                var syncSuccess = false

                if (!supabaseUserId.isNullOrEmpty()) {
                    syncSuccess = syncProfileWithSupabase(supabaseUserId, fullName, phone, email)
                }

                if (syncSuccess) {
                    Toast.makeText(requireContext(), "✅ Профиль обновлен и синхронизирован", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "✅ Профиль обновлен локально", Toast.LENGTH_SHORT).show()
                }

                hideKeyboard()
                requireActivity().supportFragmentManager.popBackStack()

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "❌ Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                showSavingProgress(false)
            }
        }
    }

    // 🔥 УПРОЩЕННЫЙ МЕТОД СИНХРОНИЗАЦИИ
    private suspend fun syncProfileWithSupabase(userId: String, fullName: String, phone: String, email: String): Boolean {
        return try {
            println("🔐 [SYNC] Syncing profile with Supabase for user: eq.$userId")

            val client = OkHttpClient()

            val url = "https://seyvpqtptdpmbwbxbmcz.supabase.co/rest/v1/profiles?id=eq.$userId"

            val json = """
                {
                    "full_name": "$fullName",
                    "phone": "$phone",
                    "email": "$email"
                }
            """.trimIndent()

            val request = Request.Builder()
                .url(url)
                .patch(RequestBody.create("application/json".toMediaType(), json))
                .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InNleXZwcXRwdGRwbWJ3YnhibWN6Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjU0NDUwMjIsImV4cCI6MjA4MTAyMTAyMn0.l9vUkXt709T8UrbgqimciZgiDlHI1k3eV8HnL3uJAaw")
                .addHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InNleXZwcXRwdGRwbWJ3YnhibWN6Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjU0NDUwMjIsImV4cCI6MjA4MTAyMTAyMn0.l9vUkXt709T8UrbgqimciZgiDlHI1k3eV8HnL3uJAaw")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=representation")
                .build()

            val response = client.newCall(request).execute()
            val success = response.isSuccessful

            println("📊 [SYNC] Profile sync response code: ${response.code}")
            success
        } catch (e: Exception) {
            println("❌ [SYNC] Exception syncing profile: ${e.message}")
            false
        }
    }

    private fun showSavingProgress(show: Boolean) {
        if (show) {
            btnEditSave.text = "Сохранение..."
            btnEditSave.isEnabled = false
            btnEditCancel.isEnabled = false
        } else {
            btnEditSave.text = "Сохранить"
            btnEditSave.isEnabled = true
            btnEditCancel.isEnabled = true
        }
    }
}