package com.example.carcost.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.carcost.api.SupabaseUser
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

class AuthManager(private val context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_PHONE = "user_phone"
        private const val KEY_USER_FULL_NAME = "user_full_name"
        private const val KEY_SUPABASE_USER_ID = "supabase_user_id"
        private const val KEY_SUPABASE_USER_DATA = "supabase_user_data"
        private const val KEY_SUPABASE_TOKEN = "supabase_token"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_LAST_LOGIN = "last_login"
        private const val KEY_LOGIN_COUNT = "login_count"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_THEME = "theme"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_LAST_SYNC = "last_sync"
        private const val KEY_DEVICE_TOKEN = "device_token"
        private const val KEY_APP_VERSION = "app_version"
        private const val KEY_FIRST_LAUNCH = "first_launch"
        private const val KEY_TUTORIAL_COMPLETED = "tutorial_completed"
        private const val KEY_CURRENT_CAR_PLATE = "current_car_plate"
        private const val KEY_DEFAULT_CURRENCY = "default_currency"
        private const val KEY_DISTANCE_UNIT = "distance_unit"
        private const val KEY_FUEL_UNIT = "fuel_unit"
        private const val KEY_BACKUP_ENABLED = "backup_enabled"
        private const val KEY_BACKUP_FREQUENCY = "backup_frequency"
        private const val KEY_LAST_BACKUP = "last_backup"
        private const val KEY_SYNC_WIFI_ONLY = "sync_wifi_only"
        private const val KEY_AUTO_SYNC = "auto_sync"
        private const val KEY_SHOW_STATISTICS = "show_statistics"
        private const val KEY_SHOW_AVERAGES = "show_averages"
        private const val KEY_SHOW_CATEGORIES = "show_categories"
        private const val KEY_SHOW_CHARTS = "show_charts"
    }

    // МЕТОДЫ ДЛЯ ТОКЕНА SUPABASE
    fun saveSupabaseToken(token: String) {
        sharedPreferences.edit().putString(KEY_SUPABASE_TOKEN, token).apply()
        setLoggedIn(true)
    }

    fun getSupabaseToken(): String? {
        return sharedPreferences.getString(KEY_SUPABASE_TOKEN, null)
    }

    fun clearSupabaseToken() {
        sharedPreferences.edit().remove(KEY_SUPABASE_TOKEN).apply()
        setLoggedIn(false)
    }

    // МЕТОДЫ ДЛЯ ДАННЫХ ПОЛЬЗОВАТЕЛЯ
    fun saveUserProfile(fullName: String, phone: String, email: String) {
        val editor = sharedPreferences.edit()
        editor.putString(KEY_USER_FULL_NAME, fullName)
        editor.putString(KEY_USER_PHONE, phone)
        editor.putString(KEY_USER_EMAIL, email)
        editor.apply()
    }

    fun saveUserData(userId: Int, userName: String, email: String) {
        val editor = sharedPreferences.edit()
        editor.putInt(KEY_USER_ID, userId)
        editor.putString(KEY_USER_NAME, userName)
        editor.putString(KEY_USER_EMAIL, email)
        editor.apply()
    }

    fun saveSupabaseUser(supabaseUser: SupabaseUser) {
        val editor = sharedPreferences.edit()
        editor.putString(KEY_SUPABASE_USER_ID, supabaseUser.id.toString())
        editor.putString(KEY_SUPABASE_USER_DATA, gson.toJson(supabaseUser))
        editor.apply()
    }

    fun getSupabaseUserId(): String? {
        return sharedPreferences.getString(KEY_SUPABASE_USER_ID, null)
    }

    fun getSupabaseCurrentUser(): SupabaseUser? {
        val userJson = sharedPreferences.getString(KEY_SUPABASE_USER_DATA, null)
        return if (userJson != null) {
            gson.fromJson(userJson, SupabaseUser::class.java)
        } else {
            null
        }
    }

    fun getUserFullName(): String? {
        return sharedPreferences.getString(KEY_USER_FULL_NAME, null)
    }

    fun getUserName(): String? {
        return sharedPreferences.getString(KEY_USER_NAME, null)
    }

    fun getUserEmail(): String? {
        return sharedPreferences.getString(KEY_USER_EMAIL, null)
    }

    fun getUserPhone(): String? {
        return sharedPreferences.getString(KEY_USER_PHONE, null)
    }

    fun getUserId(): String {
        val supabaseUserId = getSupabaseUserId()
        return if (!supabaseUserId.isNullOrEmpty()) {
            supabaseUserId
        } else {
            val localUserId = sharedPreferences.getInt(KEY_USER_ID, 0)
            if (localUserId > 0) localUserId.toString() else ""
        }
    }

    // МЕТОДЫ АВТОРИЗАЦИИ
    fun setLoggedIn(isLoggedIn: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply()
        if (isLoggedIn) {
            val currentTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            sharedPreferences.edit().putString(KEY_LAST_LOGIN, currentTime).apply()

            val loginCount = sharedPreferences.getInt(KEY_LOGIN_COUNT, 0)
            sharedPreferences.edit().putInt(KEY_LOGIN_COUNT, loginCount + 1).apply()
        }
    }

    fun isLoggedIn(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false) ||
                getSupabaseToken() != null ||
                !getUserId().isEmpty()
    }

    fun logoutWithClear() {
        val editor = sharedPreferences.edit()
        editor.remove(KEY_USER_ID)
        editor.remove(KEY_USER_EMAIL)
        editor.remove(KEY_USER_NAME)
        editor.remove(KEY_USER_PHONE)
        editor.remove(KEY_USER_FULL_NAME)
        editor.remove(KEY_SUPABASE_USER_ID)
        editor.remove(KEY_SUPABASE_USER_DATA)
        editor.remove(KEY_SUPABASE_TOKEN)
        editor.remove(KEY_IS_LOGGED_IN)
        editor.remove(KEY_LAST_LOGIN)
        editor.apply()
    }

    // SUPABASE АВТОРИЗАЦИЯ (интеграция с AuthRepository)
    suspend fun supabaseSignUp(
        email: String,
        password: String,
        fullName: String,
        phone: String
    ): com.example.carcost.api.AuthResponse {
        val authRepo = com.example.carcost.supabase.AuthRepository(context)
        return authRepo.signUp(email, password, fullName, phone)
    }

    suspend fun supabaseSignIn(email: String, password: String): com.example.carcost.api.AuthResponse {
        val authRepo = com.example.carcost.supabase.AuthRepository(context)
        return authRepo.signIn(email, password)
    }

    suspend fun supabaseSignOut(): Boolean {
        val authRepo = com.example.carcost.supabase.AuthRepository(context)
        val result = authRepo.signOut()
        clearSupabaseToken()
        return result
    }

    suspend fun resetPassword(email: String): Boolean {
        val authRepo = com.example.carcost.supabase.AuthRepository(context)
        return authRepo.resetPassword(email)
    }

    // ПРОВЕРКА АВТОРИЗАЦИИ ДЛЯ ФРАГМЕНТОВ
    fun requireAuthForExpense(): Boolean {
        return isLoggedIn() && !getUserId().isEmpty()
    }

    fun getAuthUserIdForExpense(): String {
        if (!requireAuthForExpense()) {
            throw IllegalStateException("Пользователь не авторизован")
        }
        return getUserId()
    }

    // ДОПОЛНИТЕЛЬНЫЕ МЕТОДЫ
    fun setRememberMe(remember: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_REMEMBER_ME, remember).apply()
    }

    fun getRememberMe(): Boolean {
        return sharedPreferences.getBoolean(KEY_REMEMBER_ME, false)
    }

    fun getLastLogin(): String? {
        return sharedPreferences.getString(KEY_LAST_LOGIN, null)
    }

    fun getLoginCount(): Int {
        return sharedPreferences.getInt(KEY_LOGIN_COUNT, 0)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun isBiometricEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun areNotificationsEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
    }

    fun setTheme(theme: String) {
        sharedPreferences.edit().putString(KEY_THEME, theme).apply()
    }

    fun getTheme(): String {
        return sharedPreferences.getString(KEY_THEME, "system") ?: "system"
    }

    fun setLanguage(language: String) {
        sharedPreferences.edit().putString(KEY_LANGUAGE, language).apply()
    }

    fun getLanguage(): String {
        return sharedPreferences.getString(KEY_LANGUAGE, "ru") ?: "ru"
    }

    fun setLastSync(timestamp: String) {
        sharedPreferences.edit().putString(KEY_LAST_SYNC, timestamp).apply()
    }

    fun getLastSync(): String? {
        return sharedPreferences.getString(KEY_LAST_SYNC, null)
    }

    fun setDeviceToken(token: String) {
        sharedPreferences.edit().putString(KEY_DEVICE_TOKEN, token).apply()
    }

    fun getDeviceToken(): String? {
        return sharedPreferences.getString(KEY_DEVICE_TOKEN, null)
    }

    fun setAppVersion(version: String) {
        sharedPreferences.edit().putString(KEY_APP_VERSION, version).apply()
    }

    fun getAppVersion(): String? {
        return sharedPreferences.getString(KEY_APP_VERSION, null)
    }

    fun isFirstLaunch(): Boolean {
        return sharedPreferences.getBoolean(KEY_FIRST_LAUNCH, true)
    }

    fun setFirstLaunch(isFirst: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_FIRST_LAUNCH, isFirst).apply()
    }

    fun isTutorialCompleted(): Boolean {
        return sharedPreferences.getBoolean(KEY_TUTORIAL_COMPLETED, false)
    }

    fun setTutorialCompleted(completed: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_TUTORIAL_COMPLETED, completed).apply()
    }

    fun setCurrentCarPlate(plate: String) {
        sharedPreferences.edit().putString(KEY_CURRENT_CAR_PLATE, plate).apply()
    }

    fun getCurrentCarPlate(): String? {
        return sharedPreferences.getString(KEY_CURRENT_CAR_PLATE, null)
    }

    fun setDefaultCurrency(currency: String) {
        sharedPreferences.edit().putString(KEY_DEFAULT_CURRENCY, currency).apply()
    }

    fun getDefaultCurrency(): String {
        return sharedPreferences.getString(KEY_DEFAULT_CURRENCY, "RUB") ?: "RUB"
    }

    fun setDistanceUnit(unit: String) {
        sharedPreferences.edit().putString(KEY_DISTANCE_UNIT, unit).apply()
    }

    fun getDistanceUnit(): String {
        return sharedPreferences.getString(KEY_DISTANCE_UNIT, "km") ?: "km"
    }

    fun setFuelUnit(unit: String) {
        sharedPreferences.edit().putString(KEY_FUEL_UNIT, unit).apply()
    }

    fun getFuelUnit(): String {
        return sharedPreferences.getString(KEY_FUEL_UNIT, "liter") ?: "liter"
    }

    fun setBackupEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_BACKUP_ENABLED, enabled).apply()
    }

    fun isBackupEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_BACKUP_ENABLED, false)
    }

    fun setBackupFrequency(frequency: String) {
        sharedPreferences.edit().putString(KEY_BACKUP_FREQUENCY, frequency).apply()
    }

    fun getBackupFrequency(): String {
        return sharedPreferences.getString(KEY_BACKUP_FREQUENCY, "weekly") ?: "weekly"
    }

    fun setLastBackup(timestamp: String) {
        sharedPreferences.edit().putString(KEY_LAST_BACKUP, timestamp).apply()
    }

    fun getLastBackup(): String? {
        return sharedPreferences.getString(KEY_LAST_BACKUP, null)
    }

    fun setSyncWifiOnly(wifiOnly: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_SYNC_WIFI_ONLY, wifiOnly).apply()
    }

    fun isSyncWifiOnly(): Boolean {
        return sharedPreferences.getBoolean(KEY_SYNC_WIFI_ONLY, true)
    }

    fun setAutoSync(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
    }

    fun isAutoSync(): Boolean {
        return sharedPreferences.getBoolean(KEY_AUTO_SYNC, true)
    }

    fun setShowStatistics(show: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_SHOW_STATISTICS, show).apply()
    }

    fun shouldShowStatistics(): Boolean {
        return sharedPreferences.getBoolean(KEY_SHOW_STATISTICS, true)
    }

    fun setShowAverages(show: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_SHOW_AVERAGES, show).apply()
    }

    fun shouldShowAverages(): Boolean {
        return sharedPreferences.getBoolean(KEY_SHOW_AVERAGES, true)
    }

    fun setShowCategories(show: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_SHOW_CATEGORIES, show).apply()
    }

    fun shouldShowCategories(): Boolean {
        return sharedPreferences.getBoolean(KEY_SHOW_CATEGORIES, true)
    }

    fun setShowCharts(show: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_SHOW_CHARTS, show).apply()
    }

    fun shouldShowCharts(): Boolean {
        return sharedPreferences.getBoolean(KEY_SHOW_CHARTS, true)
    }

    // УНИВЕРСАЛЬНЫЕ МЕТОДЫ
    fun putString(key: String, value: String) {
        sharedPreferences.edit().putString(key, value).apply()
    }

    fun getString(key: String, defaultValue: String = ""): String {
        return sharedPreferences.getString(key, defaultValue) ?: defaultValue
    }

    fun putInt(key: String, value: Int) {
        sharedPreferences.edit().putInt(key, value).apply()
    }

    fun getInt(key: String, defaultValue: Int = 0): Int {
        return sharedPreferences.getInt(key, defaultValue)
    }

    fun putBoolean(key: String, value: Boolean) {
        sharedPreferences.edit().putBoolean(key, value).apply()
    }

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        return sharedPreferences.getBoolean(key, defaultValue)
    }

    fun putLong(key: String, value: Long) {
        sharedPreferences.edit().putLong(key, value).apply()
    }

    fun getLong(key: String, defaultValue: Long = 0): Long {
        return sharedPreferences.getLong(key, defaultValue)
    }

    fun putFloat(key: String, value: Float) {
        sharedPreferences.edit().putFloat(key, value).apply()
    }

    fun getFloat(key: String, defaultValue: Float = 0f): Float {
        return sharedPreferences.getFloat(key, defaultValue)
    }

    fun remove(key: String) {
        sharedPreferences.edit().remove(key).apply()
    }

    fun clearAll() {
        sharedPreferences.edit().clear().apply()
    }

    fun contains(key: String): Boolean {
        return sharedPreferences.contains(key)
    }

    fun getAll(): Map<String, *> {
        return sharedPreferences.all
    }
}