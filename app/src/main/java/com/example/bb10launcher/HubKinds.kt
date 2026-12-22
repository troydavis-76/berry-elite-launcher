package com.example.bb10launcher

import android.app.Notification
import android.content.Context
import android.provider.Telephony
import android.telecom.TelecomManager
import androidx.compose.ui.graphics.Color
import com.example.bb10launcher.ui.components.Glyph

/** Famille d'une notification : sert aux compteurs (cadres, verrouillage) et au volet des comptes du Hub. */
internal enum class HubKind(private val french: String, val glyph: Glyph, val color: Color) {
    CHAT("Discussions", Glyph.CHAT, Color(0xFF3DAA35)),
    MAIL("Mail", Glyph.MAIL, Color(0xFFE3AE00)),
    SMS("Messages texte", Glyph.SMS, Color(0xFF1787C9)),
    CALL("Appels", Glyph.PHONE, Color(0xFF1787C9)),
    OTHER("Notifications", Glyph.BELL, Color(0xFF6E6E6E));

    val label: String get() = tr(french)
}

internal object HubKinds {
    private var smsPackage: String? = null
    private var dialerPackage: String? = null

    /** Appli SMS par défaut ; sa ligne reste dans le volet des comptes même vide. */
    val sms: String? get() = smsPackage

    fun init(context: Context) {
        try {
            smsPackage = Telephony.Sms.getDefaultSmsPackage(context)
            dialerPackage = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        } catch (_: Exception) {
        }
    }

    fun of(item: HubItem): HubKind = when {
        item.packageName == smsPackage -> HubKind.SMS
        item.packageName == dialerPackage ||
            item.category == Notification.CATEGORY_CALL ||
            item.category == Notification.CATEGORY_MISSED_CALL -> HubKind.CALL
        item.isMail() -> HubKind.MAIL
        item.isChat() -> HubKind.CHAT
        else -> HubKind.OTHER
    }
}

internal data class KindGroup(val kind: HubKind, val items: List<HubItem>, val count: Int)

/** Non lus par famille, dans l'ordre fixe de [HubKind]. */
internal fun groupByKind(unread: List<HubItem>): List<KindGroup> {
    val byKind = unread.groupBy { HubKinds.of(it) }
    return HubKind.entries.mapNotNull { kind ->
        val list = byKind[kind] ?: return@mapNotNull null
        val count = list.sumOf { it.unreadCount() }
        if (count == 0) null else KindGroup(kind, list, count)
    }
}
