package com.example.bb10launcher.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LauncherPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("bb10_launcher_prefs", Context.MODE_PRIVATE)

    private val _pinnedFrames = MutableStateFlow(readStringList(KEY_PINNED_FRAMES))
    val pinnedFrames: StateFlow<List<String>> = _pinnedFrames.asStateFlow()

    private val _recentApps = MutableStateFlow(readStringList(KEY_RECENT_APPS))
    val recentApps: StateFlow<List<String>> = _recentApps.asStateFlow()

    private val _qwertyShortcuts = MutableStateFlow(readShortcuts())
    val qwertyShortcuts: StateFlow<Map<Char, String>> = _qwertyShortcuts.asStateFlow()

    private val _directShortcutOnShortPress = MutableStateFlow(
        prefs.getBoolean(KEY_DIRECT_SHORTCUT, false)
    )
    val directShortcutOnShortPress: StateFlow<Boolean> = _directShortcutOnShortPress.asStateFlow()

    private val _showOngoingInHub = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_ONGOING, false)
    )
    val showOngoingInHub: StateFlow<Boolean> = _showOngoingInHub.asStateFlow()

    private val _hiddenPackages = MutableStateFlow(
        prefs.getStringSet(KEY_HIDDEN_PACKAGES, emptySet())?.toSet().orEmpty()
    )
    val hiddenPackages: StateFlow<Set<String>> = _hiddenPackages.asStateFlow()

    private val _wakeScreenEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_WAKE_SCREEN, false)
    )
    val wakeScreenEnabled: StateFlow<Boolean> = _wakeScreenEnabled.asStateFlow()

    fun setWakeScreenEnabled(enabled: Boolean) {
        _wakeScreenEnabled.value = enabled
        prefs.edit().putBoolean(KEY_WAKE_SCREEN, enabled).apply()
    }

    private val _favoriteWidgets = MutableStateFlow(
        readStringList(KEY_FAVORITE_WIDGETS).mapNotNull { it.toIntOrNull() }
    )
    val favoriteWidgets: StateFlow<List<Int>> = _favoriteWidgets.asStateFlow()

    fun addFavoriteWidget(id: Int) {
        val updated = _favoriteWidgets.value.filterNot { it == id } + id
        _favoriteWidgets.value = updated
        writeStringList(KEY_FAVORITE_WIDGETS, updated.map { it.toString() })
    }

    fun removeFavoriteWidget(id: Int) {
        val updated = _favoriteWidgets.value.filterNot { it == id }
        _favoriteWidgets.value = updated
        writeStringList(KEY_FAVORITE_WIDGETS, updated.map { it.toString() })
    }

    fun togglePinFrame(packageName: String) {
        val current = _pinnedFrames.value.toMutableList()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(0, packageName)
        }
        val updated = current.take(MAX_FRAMES)
        _pinnedFrames.value = updated
        writeStringList(KEY_PINNED_FRAMES, updated)
    }

    fun removeFromFrames(packageName: String) {
        if (_pinnedFrames.value.contains(packageName)) {
            val updatedPinned = _pinnedFrames.value - packageName
            _pinnedFrames.value = updatedPinned
            writeStringList(KEY_PINNED_FRAMES, updatedPinned)
        }
        if (_recentApps.value.contains(packageName)) {
            val updatedRecent = _recentApps.value - packageName
            _recentApps.value = updatedRecent
            writeStringList(KEY_RECENT_APPS, updatedRecent)
        }
    }

    fun recordAppLaunch(packageName: String) {
        val updated = (listOf(packageName) + _recentApps.value.filterNot { it == packageName })
            .take(MAX_RECENTS)
        _recentApps.value = updated
        writeStringList(KEY_RECENT_APPS, updated)
    }

    fun setShortcut(key: Char, packageName: String?) {
        val upper = key.uppercaseChar()
        if (upper !in 'A'..'Z') return
        val updated = _qwertyShortcuts.value.toMutableMap()
        if (packageName.isNullOrBlank()) {
            updated.remove(upper)
        } else {
            updated[upper] = packageName
        }
        _qwertyShortcuts.value = updated
        prefs.edit()
            .putString(
                KEY_SHORTCUTS,
                updated.entries.joinToString(";") { "${it.key}=${it.value}" }
            )
            .apply()
    }

    fun setDirectShortcutOnShortPress(enabled: Boolean) {
        _directShortcutOnShortPress.value = enabled
        prefs.edit().putBoolean(KEY_DIRECT_SHORTCUT, enabled).apply()
    }

    fun setShowOngoingInHub(show: Boolean) {
        _showOngoingInHub.value = show
        prefs.edit().putBoolean(KEY_SHOW_ONGOING, show).apply()
    }

    fun hidePackage(packageName: String) {
        val updated = _hiddenPackages.value + packageName
        _hiddenPackages.value = updated
        prefs.edit().putStringSet(KEY_HIDDEN_PACKAGES, updated).apply()
    }

    fun unhidePackage(packageName: String) {
        val updated = _hiddenPackages.value - packageName
        _hiddenPackages.value = updated
        prefs.edit().putStringSet(KEY_HIDDEN_PACKAGES, updated).apply()
    }

    private fun readStringList(key: String): List<String> {
        val raw = prefs.getString(key, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").filter { it.isNotBlank() }
    }

    private fun writeStringList(key: String, list: List<String>) {
        prefs.edit().putString(key, list.joinToString(",")).apply()
    }

    private fun readShortcuts(): Map<Char, String> {
        val raw = prefs.getString(KEY_SHORTCUTS, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<Char, String>()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx == 1 && entry.length > 2) {
                val ch = entry[0].uppercaseChar()
                val pkg = entry.substring(2)
                if (ch in 'A'..'Z' && pkg.isNotBlank()) {
                    result[ch] = pkg
                }
            }
        }
        return result
    }

    companion object {
        private const val KEY_PINNED_FRAMES = "pinned_frames"
        private const val KEY_RECENT_APPS = "recent_apps"
        private const val KEY_SHORTCUTS = "qwerty_shortcuts"
        private const val KEY_DIRECT_SHORTCUT = "direct_shortcut_short_press"
        private const val KEY_SHOW_ONGOING = "show_ongoing_hub"
        private const val KEY_HIDDEN_PACKAGES = "hidden_packages"
        const val KEY_WAKE_SCREEN = "wake_screen_enabled_v2"
        const val KEY_WALLPAPER_APPLIED = "bb_wallpaper_applied_v1"
        const val PREFS_NAME = "bb10_launcher_prefs"
        private const val KEY_FAVORITE_WIDGETS = "favorite_widgets"
        const val MAX_FRAMES = 12
        private const val MAX_RECENTS = 8
    }
}
