package com.example.data.local

import android.content.Context
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val technicianName: String = "Local Operator",
    val shopName: String = "JMAITHA TECH REPAIR",
    val shopPhone: String = "",
    val maskSensitiveIds: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val bridgeBaseUrl: String = "http://127.0.0.1:4720",
    val bridgeSessionToken: String = ""
)

class PreferencesManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "jmaitha_settings",
        Context.MODE_PRIVATE
    )

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val themeStr = prefs.getString(KEY_THEME, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        return AppSettings(
            technicianName = prefs.getString(KEY_TECH_NAME, "Local Operator") ?: "Local Operator",
            shopName = prefs.getString(KEY_SHOP_NAME, "JMAITHA TECH REPAIR") ?: "JMAITHA TECH REPAIR",
            shopPhone = prefs.getString(KEY_SHOP_PHONE, "") ?: "",
            maskSensitiveIds = prefs.getBoolean(KEY_MASK_IDS, true),
            themeMode = themeMode,
            bridgeBaseUrl = prefs.getString(KEY_BRIDGE_URL, "http://127.0.0.1:4720")
                ?: "http://127.0.0.1:4720",
            bridgeSessionToken = prefs.getString(KEY_BRIDGE_TOKEN, "") ?: ""
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putString(KEY_TECH_NAME, next.technicianName.trim())
            .putString(KEY_SHOP_NAME, next.shopName.trim())
            .putString(KEY_SHOP_PHONE, next.shopPhone.trim())
            .putBoolean(KEY_MASK_IDS, next.maskSensitiveIds)
            .putString(KEY_THEME, next.themeMode.name)
            .putString(KEY_BRIDGE_URL, next.bridgeBaseUrl.trim())
            .putString(KEY_BRIDGE_TOKEN, next.bridgeSessionToken.trim())
            .apply()
        _settings.value = next
    }

    companion object {
        private const val KEY_TECH_NAME = "tech_name"
        private const val KEY_SHOP_NAME = "shop_name"
        private const val KEY_SHOP_PHONE = "shop_phone"
        private const val KEY_MASK_IDS = "mask_ids"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_BRIDGE_URL = "bridge_url"
        private const val KEY_BRIDGE_TOKEN = "bridge_token"
    }
}
