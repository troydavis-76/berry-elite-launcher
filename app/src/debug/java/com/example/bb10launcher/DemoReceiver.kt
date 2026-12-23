package com.example.bb10launcher

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Mode démo (version de test) : le Hub montre de faux messages, pour filmer sans rien de personnel.
 * adb shell am broadcast -a com.example.bb10launcher.DEMO --ez on true|false
 * Les vraies notifications ne sont ni lues ni effacées ; elles reviennent à l'arrêt.
 */
class DemoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // --ez call true : montre l'aperçu de l'écran d'appel (faux appelant)
        if (intent.getBooleanExtra("call", false)) {
            LockOverlayService.previewCall()
            return
        }
        if (!intent.getBooleanExtra("on", false)) return HubStore.stopDemo()
        val pm = context.packageManager
        fun label(pkg: String, fallback: String) = try {
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) {
            fallback
        }
        val now = System.currentTimeMillis()
        val min = 60_000L
        fun item(
            id: String, pkg: String, app: String, title: String, text: String, ago: Long,
            category: String? = null, messages: List<String> = emptyList()
        ) = HubItem("demo:$id", pkg, label(pkg, app), title, text, now - ago * min, category, messages = messages)
        val items = listOf(
            item("1", "com.whatsapp", "WhatsApp", "Sarah", "On se retrouve à 20h devant le cinéma ?", 2,
                Notification.CATEGORY_MESSAGE, listOf("Coucou !", "Tu as vu le film dont je t'ai parlé ?", "On se retrouve à 20h devant le cinéma ?")),
            item("2", "com.google.android.apps.messaging", "Messages", "Karim Martin", "Je suis en bas, tu descends ?", 6,
                Notification.CATEGORY_MESSAGE),
            item("3", "net.thunderbird.android", "Thunderbird", "Agence Voyages Soleil", "Votre réservation pour Lisbonne est confirmée", 25,
                Notification.CATEGORY_EMAIL),
            item("4", "org.telegram.messenger", "Telegram", "Club de foot", "Coach : l'entraînement est décalé à 19h", 41,
                Notification.CATEGORY_MESSAGE, listOf("Coach : salut à tous", "Coach : l'entraînement est décalé à 19h")),
            item("5", "com.google.android.dialer", "Téléphone", "Appel manqué", "Lucas", 55, Notification.CATEGORY_MISSED_CALL),
            item("6", "com.whatsapp", "WhatsApp", "Famille", "Maman : n'oubliez pas le repas de dimanche", 80,
                Notification.CATEGORY_MESSAGE, listOf("Papa : qui apporte le dessert ?", "Maman : n'oubliez pas le repas de dimanche")),
            item("7", "net.thunderbird.android", "Thunderbird", "Lettre d'info Tech", "Les nouveautés de la semaine en photo et vidéo", 140,
                Notification.CATEGORY_EMAIL),
            item("8", "com.snapchat.android", "Snapchat", "Inès", "Inès t'a envoyé un snap", 190, Notification.CATEGORY_SOCIAL)
        )
        // Applis ordinaires seulement dans « Toutes les applis » (rien de personnel à l'image)
        val apps = setOf(
            "com.google.android.calendar", "com.google.android.calculator", "com.android.chrome",
            "com.google.android.contacts", "com.android.deskclock", "com.google.android.apps.messaging",
            "com.google.android.dialer", "com.android.settings", "org.fossify.gallery", "com.whatsapp",
            "org.telegram.messenger", "com.snapchat.android", "com.google.android.apps.maps",
            "net.thunderbird.android", "org.mozilla.firefox", "org.fossify.filemanager",
            "com.google.android.keep", "com.mediatek.camera", "com.android.soundrecorder", "com.android.fmradio"
        )
        HubStore.startDemo(items, apps)
    }
}
