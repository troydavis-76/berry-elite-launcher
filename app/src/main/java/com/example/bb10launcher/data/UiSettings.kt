package com.example.bb10launcher.data

import com.example.bb10launcher.Lang
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tous les choix d'interface réglables dans Options. Les valeurs par défaut = l'interface validée. */
data class UiSettings(
    /** 0 = Récentes / Home / Favoris, 1 = Home / Récentes / Favoris, 2 = Favoris / Home / Récentes */
    val tabOrder: Int = 0,
    val hubAsTab: Boolean = false,
    val showHubLine: Boolean = true,
    val recentsColumns: Int = 4,
    val recentsMax: Int = 20,
    val favoritesCompact: Boolean = false,
    val appsColumns: Int = 4,
    val appsTileDp: Int = 52,
    val hubDefaultUnread: Boolean = false,
    val depthEffect: Boolean = true,
    val pressBounce: Boolean = true,
    /** Glisser vers le bas sur le launcher ouvre le Hub (au lieu du volet Android). */
    val swipeDownHub: Boolean = true,
    /** Cacher la barre d'état sur le launcher (plein écran). */
    val hideStatusBar: Boolean = true,
    /** Agenda du jour en haut du Hub. */
    val hubAgenda: Boolean = true,
    /** Appui long sur un message : épingler / sourdine. */
    val hubLongPress: Boolean = true,
    /** Colonne des comptes du Hub BB10 : aperçu en glissant le doigt. */
    val hubDrawerPeek: Boolean = true,
    /** Appui long sur HOME : aperçu (Peek) des non lus. */
    val peekFromBar: Boolean = true,
    /** Dossiers dans Toutes les applis. */
    val drawerFolders: Boolean = true,
    /** Mode nuit programmé : la nuit, le Hub ne montre que les conversations épinglées. */
    val nightMode: Boolean = false,
    val nightStart: Int = 22,
    val nightEnd: Int = 7,
    /** Active aussi le « Ne pas déranger » d'Android pendant le mode nuit. */
    val nightDnd: Boolean = false,
    /** Niveau de batterie en haut de Home. */
    val homeBattery: Boolean = true,
    /** Écran de verrouillage, hauteur de l'heure : 0 = haut, 1 = milieu, 2 = bas. */
    val lockClockVertical: Int = 1,
    /** Écran de verrouillage, côté de l'heure : 0 = gauche, 1 = centre, 2 = droite. */
    val lockClockHorizontal: Int = 1,
    /** Écran de verrouillage : glisser une appli sur le côté efface ses notifications. */
    val lockSwipeClear: Boolean = true,
    /** Style BB10 : Hub clair avec comptes, cadres 2x2, applis en pages 4x4, verrouillage à compteurs. */
    val bb10Look: Boolean = true,
    /** Fond violet dessiné par le launcher (sinon : le fond d'écran choisi). */
    val bb10Purple: Boolean = true,
    /** Astérisque rouge sur les icônes qui ont du nouveau (Hub et écran de verrouillage). */
    val bb10NewMark: Boolean = true,
    /** Petit son du launcher au déverrouillage (muet si le téléphone est en silencieux). */
    val unlockSound: Boolean = true,
    /** "fr", "en", "es", ou vide pour suivre le téléphone. */
    val language: String = "",
    /** Écran d'appel entrant façon BB10, par-dessus l'appli Téléphone. */
    val callScreen: Boolean = false
)

/** Drapeaux lus directement par les petits composants (rebond à l'appui). */
object BbUiFlags {
    var pressBounce by mutableStateOf(true)
}

class UiSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<UiSettings> = _settings.asStateFlow()

    fun update(transform: (UiSettings) -> UiSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        write(updated)
        Lang.apply(updated.language)
    }

    fun reset() {
        _settings.value = UiSettings()
        write(UiSettings())
        Lang.apply("")
    }

    private fun read(): UiSettings {
        val d = UiSettings()
        return UiSettings(
            tabOrder = prefs.getInt("ui_tab_order", d.tabOrder),
            hubAsTab = prefs.getBoolean("ui_hub_as_tab", d.hubAsTab),
            showHubLine = prefs.getBoolean("ui_show_hub_line", d.showHubLine),
            recentsColumns = prefs.getInt("ui_recents_columns", d.recentsColumns),
            recentsMax = prefs.getInt("ui_recents_max", d.recentsMax),
            favoritesCompact = prefs.getBoolean("ui_favorites_compact", d.favoritesCompact),
            appsColumns = prefs.getInt("ui_apps_columns", d.appsColumns),
            appsTileDp = prefs.getInt("ui_apps_tile_dp", d.appsTileDp),
            hubDefaultUnread = prefs.getBoolean("ui_hub_default_unread", d.hubDefaultUnread),
            depthEffect = prefs.getBoolean("ui_depth_effect", d.depthEffect),
            pressBounce = prefs.getBoolean("ui_press_bounce", d.pressBounce),
            swipeDownHub = prefs.getBoolean("ui_swipe_down_hub", d.swipeDownHub),
            hideStatusBar = prefs.getBoolean("ui_hide_status_bar", d.hideStatusBar),
            hubAgenda = prefs.getBoolean("ui_hub_agenda", d.hubAgenda),
            hubLongPress = prefs.getBoolean("ui_hub_long_press", d.hubLongPress),
            hubDrawerPeek = prefs.getBoolean("ui_hub_drawer_peek", d.hubDrawerPeek),
            peekFromBar = prefs.getBoolean("ui_peek_from_bar", d.peekFromBar),
            drawerFolders = prefs.getBoolean("ui_drawer_folders", d.drawerFolders),
            nightMode = prefs.getBoolean("ui_night_mode", d.nightMode),
            nightStart = prefs.getInt("ui_night_start", d.nightStart),
            nightEnd = prefs.getInt("ui_night_end", d.nightEnd),
            nightDnd = prefs.getBoolean("ui_night_dnd", d.nightDnd),
            homeBattery = prefs.getBoolean("ui_home_battery", d.homeBattery),
            lockClockVertical = prefs.getInt(KEY_LOCK_CLOCK_V, d.lockClockVertical),
            lockClockHorizontal = prefs.getInt(KEY_LOCK_CLOCK_H, d.lockClockHorizontal),
            lockSwipeClear = prefs.getBoolean(KEY_LOCK_SWIPE_CLEAR, d.lockSwipeClear),
            bb10Look = prefs.getBoolean(KEY_BB10_LOOK, d.bb10Look),
            bb10Purple = prefs.getBoolean(KEY_BB10_PURPLE, d.bb10Purple),
            bb10NewMark = prefs.getBoolean(KEY_BB10_NEW_MARK, d.bb10NewMark),
            unlockSound = prefs.getBoolean(KEY_UNLOCK_SOUND, d.unlockSound),
            language = prefs.getString(KEY_LANGUAGE, null) ?: d.language,
            callScreen = prefs.getBoolean(KEY_CALL_SCREEN, d.callScreen)
        )
    }

    private fun write(s: UiSettings) {
        prefs.edit()
            .putInt("ui_tab_order", s.tabOrder)
            .putBoolean("ui_hub_as_tab", s.hubAsTab)
            .putBoolean("ui_show_hub_line", s.showHubLine)
            .putInt("ui_recents_columns", s.recentsColumns)
            .putInt("ui_recents_max", s.recentsMax)
            .putBoolean("ui_favorites_compact", s.favoritesCompact)
            .putInt("ui_apps_columns", s.appsColumns)
            .putInt("ui_apps_tile_dp", s.appsTileDp)
            .putBoolean("ui_hub_default_unread", s.hubDefaultUnread)
            .putBoolean("ui_depth_effect", s.depthEffect)
            .putBoolean("ui_press_bounce", s.pressBounce)
            .putBoolean("ui_swipe_down_hub", s.swipeDownHub)
            .putBoolean("ui_hide_status_bar", s.hideStatusBar)
            .putBoolean("ui_hub_agenda", s.hubAgenda)
            .putBoolean("ui_hub_long_press", s.hubLongPress)
            .putBoolean("ui_hub_drawer_peek", s.hubDrawerPeek)
            .putBoolean("ui_peek_from_bar", s.peekFromBar)
            .putBoolean("ui_drawer_folders", s.drawerFolders)
            .putBoolean("ui_night_mode", s.nightMode)
            .putInt("ui_night_start", s.nightStart)
            .putInt("ui_night_end", s.nightEnd)
            .putBoolean("ui_night_dnd", s.nightDnd)
            .putBoolean("ui_home_battery", s.homeBattery)
            .putInt(KEY_LOCK_CLOCK_V, s.lockClockVertical)
            .putInt(KEY_LOCK_CLOCK_H, s.lockClockHorizontal)
            .putBoolean(KEY_LOCK_SWIPE_CLEAR, s.lockSwipeClear)
            .putBoolean(KEY_BB10_LOOK, s.bb10Look)
            .putBoolean(KEY_BB10_PURPLE, s.bb10Purple)
            .putBoolean(KEY_BB10_NEW_MARK, s.bb10NewMark)
            .putBoolean(KEY_UNLOCK_SOUND, s.unlockSound)
            .putString(KEY_LANGUAGE, s.language)
            .putBoolean(KEY_CALL_SCREEN, s.callScreen)
            .apply()
    }

    companion object {
        const val KEY_LOCK_CLOCK_V = "ui_lock_clock_vertical"
        const val KEY_LOCK_CLOCK_H = "ui_lock_clock_horizontal"
        const val KEY_LOCK_SWIPE_CLEAR = "ui_lock_swipe_clear"
        const val KEY_BB10_LOOK = "ui_bb10_look"
        const val KEY_BB10_PURPLE = "ui_bb10_purple"
        const val KEY_BB10_NEW_MARK = "ui_bb10_new_mark"
        const val KEY_UNLOCK_SOUND = "ui_unlock_sound"
        const val KEY_LANGUAGE = "ui_language"
        const val KEY_CALL_SCREEN = "ui_call_screen"
    }
}
