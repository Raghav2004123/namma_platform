package com.namma.platform.utils

import android.content.Context
import android.content.SharedPreferences

class UserPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("namma_platform_users", Context.MODE_PRIVATE)

    private val sessionPrefs: SharedPreferences =
        context.getSharedPreferences("namma_platform_session", Context.MODE_PRIVATE)

    // ── Registration ──────────────────────────────────────────────

    fun registerUser(name: String, phone: String, password: String): Boolean {
        if (userExists(phone)) return false
        prefs.edit()
            .putString("user_${phone}_name", name)
            .putString("user_${phone}_phone", phone)
            .putString("user_${phone}_password", password)
            .apply()
        return true
    }

    fun userExists(phone: String): Boolean =
        prefs.contains("user_${phone}_phone")

    // ── Login ─────────────────────────────────────────────────────

    fun validateLogin(phone: String, password: String): Boolean {
        val stored = prefs.getString("user_${phone}_password", null) ?: return false
        return stored == password
    }

    fun getUserName(phone: String): String =
        prefs.getString("user_${phone}_name", "ಪ್ರಯಾಣಿಕರು") ?: "ಪ್ರಯಾಣಿಕರು"

    // ── Session ───────────────────────────────────────────────────

    fun saveSession(phone: String) {
        sessionPrefs.edit()
            .putBoolean("is_logged_in", true)
            .putString("logged_in_phone", phone)
            .apply()
    }

    fun isLoggedIn(): Boolean =
        sessionPrefs.getBoolean("is_logged_in", false)

    fun getLoggedInPhone(): String? =
        sessionPrefs.getString("logged_in_phone", null)

    fun getLoggedInName(): String {
        val phone = getLoggedInPhone() ?: return "ಪ್ರಯಾಣಿಕರು"
        return getUserName(phone)
    }

    fun logout() {
        sessionPrefs.edit().clear().apply()
    }
}
