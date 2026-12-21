package com.example.bb10launcher

import android.content.Context
import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.bb10launcher.data.LauncherPrefs
import com.example.bb10launcher.data.UiSettingsStore
import java.text.SimpleDateFormat
import java.util.Locale

/** Langue du launcher : celle du téléphone, ou celle choisie dans Options. Anglais si elle n'est pas traduite. */
object Lang {
    val supported = listOf("fr", "en", "es")

    /** Lu par [tr] : les écrans affichés se redessinent quand la langue change. */
    var code by mutableStateOf(deviceCode())
        private set

    val locale: Locale get() = Locale.forLanguageTag(code)

    /** [choice] vide = automatique. */
    fun apply(choice: String) {
        code = choice.takeIf { it in supported } ?: deviceCode()
    }

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        apply(prefs.getString(UiSettingsStore.KEY_LANGUAGE, "").orEmpty())
    }

    private fun deviceCode(): String =
        Resources.getSystem().configuration.locales[0].language.takeIf { it in supported } ?: "en"

    /** Format de date écrit à la française, remis dans l'ordre de la langue choisie. */
    fun dateFormat(pattern: String): SimpleDateFormat = SimpleDateFormat(
        when (code) {
            "en" -> ENGLISH_DATES[pattern]
            "es" -> SPANISH_DATES[pattern]
            else -> null
        } ?: pattern,
        locale
    )

    private val ENGLISH_DATES = mapOf(
        "EEE d MMM" to "EEE, MMM d",
        "EEEE d MMMM" to "EEEE, MMMM d",
        "EEEE d MMMM yyyy" to "EEEE, MMMM d, yyyy"
    )
    private val SPANISH_DATES = mapOf(
        "EEEE d MMMM" to "EEEE d 'de' MMMM",
        "EEEE d MMMM yyyy" to "EEEE d 'de' MMMM 'de' yyyy"
    )
}

/**
 * Traduit un texte écrit en français dans le code (voir Translations.kt). Chaque « %s » reçoit un argument, dans l'ordre.
 * « ##… » distingue deux sens d'un même mot français et n'est jamais affiché.
 */
fun tr(french: String, vararg args: Any?): String {
    val entry = TRANSLATIONS[french]
    val template = when (Lang.code) {
        "en" -> entry?.first
        "es" -> entry?.second
        else -> null
    } ?: french.substringBefore("##")
    if (args.isEmpty()) return template
    val parts = template.split("%s")
    return buildString {
        parts.forEachIndexed { i, part ->
            append(part)
            if (i < parts.lastIndex) append(args.getOrNull(i) ?: "")
        }
    }
}

/** Début d'un message envoyé par soi-même, dans la langue du moment. */
internal fun ownMessage(text: String): String = "${ownPrefix()}$text"

private fun ownPrefix(): String = OWN_PREFIXES[Lang.code] ?: OWN_PREFIXES.getValue("en")

/** Reconnu dans toutes les langues : la langue peut changer entre deux notifications. */
internal fun isOwnMessage(line: String): Boolean = OWN_PREFIXES.values.any { line.startsWith(it) }

private val OWN_PREFIXES = mapOf("fr" to "Vous : ", "en" to "You: ", "es" to "Tú: ")
