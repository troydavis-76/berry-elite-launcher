package com.example.bb10launcher

import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.util.Log
import com.example.bb10launcher.data.LauncherPrefs
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

data class HubItem(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val category: String? = null,
    val isOngoing: Boolean = false,
    val contentIntent: PendingIntent? = null,
    val replyAction: Notification.Action? = null,
    /** Action « Marquer comme lu » fournie par l'appli (mail surtout). */
    val readAction: Notification.Action? = null,
    /** Action « Supprimer » (ou « Archiver » à défaut) fournie par l'appli. */
    val deleteAction: Notification.Action? = null,
    /** Tous les messages de la conversation (le plus ancien d'abord), si la notif en contient plusieurs. */
    val messages: List<String> = emptyList()
)

object HubStore {
    private val _items = MutableStateFlow<List<HubItem>>(emptyList())
    val items: StateFlow<List<HubItem>> = _items.asStateFlow()

    private val _readKeys = MutableStateFlow<Set<String>>(emptySet())
    val readKeys: StateFlow<Set<String>> = _readKeys.asStateFlow()

    @Volatile
    private var serviceRef: WeakReference<HubNotificationListenerService>? = null

    internal fun attachService(service: HubNotificationListenerService) {
        serviceRef = WeakReference(service)
    }

    internal fun detachService(service: HubNotificationListenerService) {
        if (serviceRef?.get() === service) {
            serviceRef = null
        }
    }

    /**
     * Mode démo (version de test, pour filmer) : le Hub montre de faux messages.
     * Pendant ce temps, rien n'est effacé côté Android ; à l'arrêt, on relit les vraies notifications.
     */
    @Volatile
    private var demo = false
    private var readBeforeDemo: Set<String> = emptySet()

    /** Mode démo : seules ces applis sont montrées (null = toutes, comme d'habitude). */
    private val _demoApps = MutableStateFlow<Set<String>?>(null)
    val demoApps: StateFlow<Set<String>?> = _demoApps.asStateFlow()

    fun startDemo(fake: List<HubItem>, apps: Set<String>? = null) {
        _demoApps.value = apps
        if (!demo) {
            clearHandler.removeCallbacks(commitClear)
            commitPendingClear()
            readBeforeDemo = _readKeys.value
        }
        demo = true
        _pendingClear.value = emptyList()
        _items.value = fake.sortedByDescending { it.timestamp }
        _readKeys.value = emptySet()
    }

    fun stopDemo() {
        _demoApps.value = null
        if (!demo) return
        clearHandler.removeCallbacks(commitClear)
        demo = false
        _pendingClear.value = emptyList()
        _items.value = emptyList()
        serviceRef?.get()?.reload()
        _readKeys.value = readBeforeDemo.intersect(_items.value.mapTo(mutableSetOf()) { it.key })
    }

    fun upsert(item: HubItem) {
        if (demo) return
        // Un nouveau message arrivé pendant le délai d'annulation ne doit pas être effacé
        forgetPending(item.key)
        val current = _items.value.filterNot { it.key == item.key }
        _items.value = (listOf(item) + current).sortedByDescending { it.timestamp }
        // Une notification mise à jour redevient non lue
        _readKeys.value = _readKeys.value - item.key
    }

    fun remove(key: String) {
        if (demo && !key.startsWith("demo:")) return
        forgetPending(key)
        _items.value = _items.value.filterNot { it.key == key }
        _readKeys.value = _readKeys.value - key
    }

    fun setAll(newItems: List<HubItem>) {
        if (demo) return
        val pendingKeys = _pendingClear.value.mapTo(mutableSetOf()) { it.key }
        _items.value = newItems.filterNot { it.key in pendingKeys }.sortedByDescending { it.timestamp }
        val activeKeys = newItems.mapTo(mutableSetOf()) { it.key }
        _readKeys.value = _readKeys.value.intersect(activeKeys)
    }

    fun markRead(key: String) {
        _readKeys.value = _readKeys.value + key
    }

    fun markAllRead() {
        _readKeys.value = _items.value.mapTo(mutableSetOf()) { it.key }
    }

    private const val UNDO_DELAY_MS = 6_000L
    private val clearHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val commitClear = Runnable { commitPendingClear() }
    private var readBeforeClear: Set<String> = emptySet()

    /** Notifications retirées du Hub par « Tout effacer », encore récupérables avec « Annuler ». */
    private val _pendingClear = MutableStateFlow<List<HubItem>>(emptyList())
    val pendingClear: StateFlow<List<HubItem>> = _pendingClear.asStateFlow()

    /** « Tout effacer » : vide le Hub tout de suite, puis les notifications Android après le délai d'annulation. */
    fun clearAll() {
        clearHandler.removeCallbacks(commitClear)
        commitPendingClear()
        readBeforeClear = _readKeys.value
        _pendingClear.value = _items.value.filterNot { it.isOngoing }
        _items.value = _items.value.filter { it.isOngoing }
        _readKeys.value = _items.value.mapTo(mutableSetOf()) { it.key }
        clearHandler.postDelayed(commitClear, UNDO_DELAY_MS)
    }

    /** Efface seulement ces notifications (glissement sur l'écran de verrouillage), avec le même « Annuler ». */
    fun clearItems(targets: List<HubItem>) {
        clearHandler.removeCallbacks(commitClear)
        commitPendingClear()
        readBeforeClear = _readKeys.value
        // Une notification mise à jour entre-temps n'est plus égale : elle est gardée
        val wanted = targets.toSet()
        val (cleared, kept) = _items.value.partition { !it.isOngoing && it in wanted }
        if (cleared.isEmpty()) return
        _pendingClear.value = cleared
        _items.value = kept
        clearHandler.postDelayed(commitClear, UNDO_DELAY_MS)
    }

    /** « Annuler » : remet tout comme avant, rien n'a encore été supprimé côté Android. */
    fun undoClearAll() {
        clearHandler.removeCallbacks(commitClear)
        val restored = _pendingClear.value
        _pendingClear.value = emptyList()
        val present = _items.value.mapTo(mutableSetOf()) { it.key }
        _items.value = (_items.value + restored.filterNot { it.key in present }).sortedByDescending { it.timestamp }
        _readKeys.value = readBeforeClear.intersect(_items.value.mapTo(mutableSetOf()) { it.key })
    }

    private fun commitPendingClear() {
        val toCancel = _pendingClear.value
        _pendingClear.value = emptyList()
        if (demo) return
        val service = serviceRef?.get() ?: return
        toCancel.forEach { item ->
            try {
                service.cancelNotification(item.key)
            } catch (_: Exception) {
            }
        }
    }

    private fun forgetPending(key: String) {
        _pendingClear.value = _pendingClear.value.filterNot { it.key == key }
    }

    fun dismiss(key: String) {
        remove(key)
        if (demo) return
        try {
            serviceRef?.get()?.cancelNotification(key)
        } catch (_: Exception) {
        }
    }
}

class HubNotificationListenerService : NotificationListenerService() {

    private val nightHandler = android.os.Handler(android.os.Looper.getMainLooper())

    /** Mode nuit : active / coupe le « Ne pas déranger » d'Android aux heures choisies. */
    private val nightTick = object : Runnable {
        override fun run() {
            try {
                val prefs = getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
                val wantDnd = prefs.getBoolean("ui_night_dnd", false)
                val night = com.example.bb10launcher.data.HubExtras.isNight(
                    prefs.getBoolean("ui_night_mode", false),
                    prefs.getInt("ui_night_start", 22),
                    prefs.getInt("ui_night_end", 7)
                )
                val weSetIt = prefs.getBoolean(KEY_NIGHT_DND_SET, false)
                if (wantDnd && night && !weSetIt) {
                    requestInterruptionFilter(INTERRUPTION_FILTER_PRIORITY)
                    prefs.edit().putBoolean(KEY_NIGHT_DND_SET, true).apply()
                } else if ((!night || !wantDnd) && weSetIt) {
                    requestInterruptionFilter(INTERRUPTION_FILTER_ALL)
                    prefs.edit().putBoolean(KEY_NIGHT_DND_SET, false).apply()
                }
            } catch (e: Exception) {
                Log.w("BB10Night", "dnd tick failed: ${e.message}")
            }
            nightHandler.postDelayed(this, 60_000L)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        HubStore.attachService(this)
        nightHandler.removeCallbacks(nightTick)
        nightHandler.post(nightTick)
        val initial = activeNotifications.orEmpty().mapNotNull { it.toHubItem() }
        HubStore.setAll(initial)
    }

    /** Relit toutes les notifications présentes (fin du mode démo). */
    internal fun reload() {
        try {
            HubStore.setAll(activeNotifications.orEmpty().mapNotNull { it.toHubItem() })
        } catch (e: Exception) {
            Log.w("BB10Hub", "reload failed: ${e.message}")
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        nightHandler.removeCallbacks(nightTick)
        HubStore.detachService(this)
    }

    companion object {
        private const val KEY_NIGHT_DND_SET = "night_dnd_set_by_launcher"
    }

    override fun onDestroy() {
        nightHandler.removeCallbacks(nightTick)
        HubStore.detachService(this)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        val item = sbn?.toHubItem() ?: return
        HubStore.upsert(item)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        val key = sbn?.key ?: return
        HubStore.remove(key)
    }

    /** Lit tous les messages d'une notif de conversation (MessagingStyle) ou d'une boîte (InboxStyle). */
    /** Messages bruts (expéditeur, texte) d'une notif MessagingStyle ; expéditeur null = vous. */
    private fun rawMessages(extras: android.os.Bundle): List<Pair<String?, String>> {
        val out = mutableListOf<Pair<String?, String>>()
        try {
            @Suppress("DEPRECATION")
            val raw = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            raw?.forEach { p ->
                val b = p as? android.os.Bundle ?: return@forEach
                val text = b.getCharSequence("text")?.toString()?.trim().orEmpty()
                if (text.isEmpty()) return@forEach
                @Suppress("DEPRECATION")
                val sender = b.getCharSequence("sender")?.toString()
                    ?: (b.getParcelable("sender_person") as? android.app.Person)?.name?.toString()
                out += sender to text
            }
        } catch (_: Exception) {
        }
        return out
    }

    /**
     * Après une réponse, WhatsApp remplace le titre par votre propre nom (« Vous ») :
     * on remet le nom de la conversation ou du contact.
     */
    private fun realTitle(extras: android.os.Bundle, title: String): String {
        val self = extras.getCharSequence(Notification.EXTRA_SELF_DISPLAY_NAME)?.toString()
        if (title.isNotEmpty() && title != self) return title
        extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() }?.let { return it }
        return rawMessages(extras).lastOrNull { (s, _) -> !s.isNullOrBlank() && s != self }?.first ?: title
    }

    private fun extractMessages(extras: android.os.Bundle, title: String): List<String> {
        val result = mutableListOf<String>()
        val self = extras.getCharSequence(Notification.EXTRA_SELF_DISPLAY_NAME)?.toString()
        rawMessages(extras).forEach { (sender, text) ->
            result += when {
                sender.isNullOrBlank() || sender == self -> ownMessage(text)
                sender != title -> if (Lang.code == "fr") "$sender : $text" else "$sender: $text"
                else -> text
            }
        }
        if (result.isEmpty()) {
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { line ->
                val t = line?.toString()?.trim().orEmpty()
                if (t.isNotEmpty()) result += t
            }
        }
        return if (result.size > 1) result.takeLast(12) else emptyList()
    }

    private fun StatusBarNotification.toHubItem(): HubItem? {
        if (packageName == this@HubNotificationListenerService.packageName) return null
        // Ignorer les en-têtes de groupe vides quand Android poste des enfants individuels
        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isGroupSummary) return null

        val extras = notification.extras ?: return null
        val title = realTitle(
            extras,
            extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        )
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val rawText = if (!bigText.isNullOrEmpty()) {
            bigText
        } else {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        }

        if (title.isEmpty() && rawText.isEmpty()) return null

        val appName = try {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName
        }

        val ongoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0

        val messageLines = extractMessages(extras, title)
        val actions = notification.actions.orEmpty().filter { it.actionIntent != null }
        val reply = actions.firstOrNull { action ->
            action.remoteInputs?.any { it.allowFreeFormInput } == true
        }
        val plain = actions.filter { it !== reply }
        fun titleOf(a: Notification.Action) = a.title?.toString()?.lowercase().orEmpty()
        val readAct = plain.firstOrNull { it.semanticAction == Notification.Action.SEMANTIC_ACTION_MARK_AS_READ }
            ?: plain.firstOrNull { a ->
                val t = titleOf(a)
                ("lu" in t.split(" ", "'", "’") || "read" in t || "leíd" in t) &&
                    "unread" !in t && "non lu" !in t && "no leíd" !in t
            }
        val deleteAct = plain.firstOrNull { it.semanticAction == Notification.Action.SEMANTIC_ACTION_DELETE }
            ?: plain.firstOrNull { a ->
                val t = titleOf(a)
                listOf("supprim", "delete", "corbeille", "trash", "effacer", "eliminar", "borrar", "papelera").any { it in t }
            }
            ?: plain.firstOrNull { it.semanticAction == Notification.Action.SEMANTIC_ACTION_ARCHIVE }
            ?: plain.firstOrNull { a -> titleOf(a).let { "archiv" in it } }

        return HubItem(
            messages = messageLines,
            key = key,
            packageName = packageName,
            appLabel = appName,
            title = if (title.isNotEmpty()) title else appName,
            text = rawText,
            timestamp = postTime,
            category = notification.category,
            isOngoing = ongoing,
            contentIntent = notification.contentIntent,
            replyAction = reply,
            readAction = readAct,
            deleteAction = deleteAct
        )
    }
}
