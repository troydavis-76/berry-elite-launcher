package com.example.bb10launcher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.bb10launcher.data.LauncherPrefs
import com.example.bb10launcher.data.UiSettingsStore
import com.example.bb10launcher.ui.theme.Bb10launcherTheme
import java.util.Locale
import kotlin.concurrent.thread

/** Ce qui est affiché pendant qu'un appel sonne. */
class CallInfo(val dialer: String?, val preview: Boolean = false) {
    var number by mutableStateOf("")
    var name by mutableStateOf("")
    var photo by mutableStateOf<Bitmap?>(null)
    var silenced by mutableStateOf(false)

    /** Décroché ou refusé : on attend la réponse d'Android. */
    var busy by mutableStateOf(false)
}

/**
 * Écran d'appel entrant façon BB10, posé PAR-DESSUS l'appli Téléphone sans la remplacer.
 *
 * L'appli Téléphone gère toujours l'appel : au moindre doute (appel décroché, échec, délai dépassé),
 * ce calque s'enlève et son écran reste utilisable dessous.
 */
class CallOverlay(private val service: LockOverlayService) {

    private val handler = Handler(Looper.getMainLooper())
    private var view: ComposeView? = null
    private var owner: LockOverlayService.OverlayOwner? = null
    private var info: CallInfo? = null
    private var lastState = TelephonyManager.EXTRA_STATE_IDLE
    private var shownForThisCall = false

    private val telecom get() = service.getSystemService(TelecomManager::class.java)
    private val audio get() = service.getSystemService(AudioManager::class.java)
    private val prefs get() = service.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)

    /** Une annonce Android en retard ou perdue ne doit jamais laisser le calque sur un appel terminé. */
    private val watch = object : Runnable {
        override fun run() {
            if (info?.preview != false) return
            if (!isRinging()) return hide()
            info?.let { if (it.number.isEmpty()) numberFromDialer(it) }
            handler.postDelayed(this, WATCH_MS)
        }
    }
    private val autoHide = Runnable { hide() }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val state = intent?.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
            @Suppress("DEPRECATION")
            val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER).orEmpty()
            if (state == TelephonyManager.EXTRA_STATE_RINGING) {
                // Double appel : l'écran de l'appli Téléphone sait proposer de mettre en attente, pas nous
                if (lastState == TelephonyManager.EXTRA_STATE_OFFHOOK) return
                lastState = state
                onRinging(number)
            } else {
                lastState = state
                shownForThisCall = false
                if (info?.preview == false) hide()
                restoreRinger()
            }
        }
    }

    fun start() {
        // Le launcher a pu être relancé pendant un appel coupé
        if (!isRinging()) restoreRinger()
        service.registerReceiver(receiver, IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED))
    }

    fun stop() {
        hide()
        try {
            service.unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
    }

    private fun onRinging(number: String) {
        if (!prefs.getBoolean(UiSettingsStore.KEY_CALL_SCREEN, false) || !hasRequired(service)) return
        if (info?.preview == true) hide()
        if (!isRinging()) return
        // Android envoie deux annonces, la première sans le numéro : « Masquer » entre les deux reste respecté
        if (view == null && !shownForThisCall) show(CallInfo(dialerPackage()))
        val call = info ?: return
        if (number.isNotEmpty() && call.number != number) {
            call.number = number
            lookUp(call, number)
        }
    }

    private fun dialerPackage(): String? = try {
        telecom.defaultDialerPackage
    } catch (_: Exception) {
        null
    }

    fun preview() {
        if (view != null) return
        show(CallInfo(null, preview = true).apply {
            name = "Berry Elite"
            number = "06 00 00 00 00"
        })
        handler.postDelayed(autoHide, PREVIEW_MS)
    }

    private fun show(call: CallInfo) {
        Lang.load(service.applicationContext)
        try {
            val newOwner = LockOverlayService.OverlayOwner()
            val replies = quickReplies(service)
            // Sans envoi direct (version Play Store), la réponse ouvre l'appli de messages, texte déjà écrit
            val canSendSms = true
            val newView = ComposeView(service).apply {
                setViewTreeLifecycleOwner(newOwner)
                setViewTreeSavedStateRegistryOwner(newOwner)
                setContent {
                    Bb10launcherTheme {
                        CallScreen(
                            info = call,
                            replies = replies,
                            canSendSms = canSendSms,
                            onAnswer = { answer(call) },
                            onDecline = { decline(call) },
                            onSilence = { silence(call) },
                            onReply = { reply(call, it) },
                            onCustomReply = { customReply(call) },
                            onHide = { hide() }
                        )
                    }
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.OPAQUE
            ).apply {
                title = "BerryElite Call"
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
            service.getSystemService(WindowManager::class.java).addView(newView, params)
            info = call
            view = newView
            owner = newOwner
            newOwner.moveTo(Lifecycle.State.RESUMED)
            if (!call.preview) {
                shownForThisCall = true
                handler.postDelayed(watch, WATCH_MS)
                handler.postDelayed(autoHide, MAX_RING_MS)
            }
        } catch (e: Exception) {
            Log.w(TAG, "call overlay failed: ${e.message}", e)
        }
    }

    fun hide() {
        handler.removeCallbacks(watch)
        handler.removeCallbacks(autoHide)
        info = null
        lastDialerTitle = ""
        val old = view ?: return
        view = null
        try {
            service.getSystemService(WindowManager::class.java).removeViewImmediate(old)
        } catch (e: Exception) {
            Log.w(TAG, "remove failed: ${e.message}")
        }
        owner?.moveTo(Lifecycle.State.DESTROYED)
        owner = null
    }

    @SuppressLint("MissingPermission")
    private fun isRinging(): Boolean = try {
        @Suppress("DEPRECATION")
        service.getSystemService(TelephonyManager::class.java).callState == TelephonyManager.CALL_STATE_RINGING
    } catch (_: SecurityException) {
        false
    }

    // Seule l'appli Téléphone par défaut a mieux (InCallService) ; ces deux commandes restent permises aux autres
    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun answer(call: CallInfo) {
        if (call.busy) return
        call.busy = true
        if (call.preview) return hide()
        try {
            telecom.acceptRingingCall()
        } catch (e: Exception) {
            Log.w(TAG, "answer failed: ${e.message}")
            return hide()
        }
        // Téléphone déverrouillé, l'appli Téléphone n'affiche qu'une bannière : on ouvre son écran
        handler.postDelayed({
            try {
                telecom.showInCallScreen(false)
            } catch (_: Exception) {
            }
        }, 500)
        // Toujours en train de sonner : on rend la main à l'écran de l'appli Téléphone
        handler.postDelayed({ if (info === call) hide() }, GIVE_UP_MS)
    }

    /** Vrai si Android a accepté de refuser l'appel. */
    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun decline(call: CallInfo): Boolean {
        if (call.busy) return false
        call.busy = true
        if (call.preview) {
            hide()
            return true
        }
        // Décroché entre-temps (oreillette) : endCall couperait la conversation
        val ok = isRinging() && try {
            telecom.endCall()
        } catch (e: Exception) {
            Log.w(TAG, "decline failed: ${e.message}")
            false
        }
        if (ok) handler.postDelayed({ if (info === call) hide() }, GIVE_UP_MS) else hide()
        return ok
    }

    private fun silence(call: CallInfo) {
        if (call.silenced) return
        call.silenced = call.preview || muteRinger()
        if (!call.silenced) toast(tr("Touchez une touche de volume pour couper la sonnerie."))
    }

    /**
     * Seule l'appli Téléphone peut arrêter une sonnerie en cours : on passe donc le téléphone en vibreur
     * le temps de l'appel. C'est noté dans les préférences pour toujours remettre le son après.
     */
    private fun muteRinger(): Boolean = try {
        if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            prefs.edit().putBoolean(KEY_RINGER_MUTED, true).commit()
            audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE
        }
        audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
    } catch (e: Exception) {
        Log.w(TAG, "mute failed: ${e.message}")
        false
    }

    private fun restoreRinger() {
        if (!prefs.getBoolean(KEY_RINGER_MUTED, false)) return
        try {
            if (audio.ringerMode == AudioManager.RINGER_MODE_VIBRATE) audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
            prefs.edit().remove(KEY_RINGER_MUTED).apply()
        } catch (e: Exception) {
            Log.w(TAG, "ringer restore failed: ${e.message}")
        }
    }

    private fun reply(call: CallInfo, text: String) {
        val number = call.number
        if (!decline(call) || call.preview || number.isEmpty()) return
        if (granted(service, Manifest.permission.SEND_SMS)) sendSms(number, text) else openSms(number, text)
    }

    private fun sendSms(number: String, text: String) {
        val action = "${service.packageName}.CALL_REPLY_SENT"
        try {
            val id = SubscriptionManager.getDefaultSmsSubscriptionId()
            // Deux SIM sans carte par défaut pour les SMS : l'appli de messages demandera laquelle
            if (id == SubscriptionManager.INVALID_SUBSCRIPTION_ID) return openSms(number, text)
            val sms = if (android.os.Build.VERSION.SDK_INT >= 31) {
                service.getSystemService(SmsManager::class.java).createForSubscriptionId(id)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getSmsManagerForSubscriptionId(id)
            }
            ContextCompat.registerReceiver(service, object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    val sent = resultCode == Activity.RESULT_OK
                    toast(if (sent) tr("Message envoyé ✓") else tr("Le message n'est pas parti."))
                    try {
                        service.unregisterReceiver(this)
                    } catch (_: Exception) {
                    }
                }
            }, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
            val sent = PendingIntent.getBroadcast(
                service, 0, Intent(action).setPackage(service.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val parts = sms.divideMessage(text)
            // Un seul accusé, sur la dernière partie
            val receipts = ArrayList<PendingIntent?>(parts.indices.map { if (it == parts.lastIndex) sent else null })
            sms.sendMultipartTextMessage(number, null, parts, receipts, null)
        } catch (e: Exception) {
            Log.w(TAG, "sms failed: ${e.message}")
            toast(tr("Le message n'est pas parti."))
        }
    }

    private fun customReply(call: CallInfo) {
        val number = call.number
        if (!decline(call) || call.preview || number.isEmpty()) return
        openSms(number, "")
    }

    /** L'appli de messages ; téléphone verrouillé, Android demande d'abord l'empreinte ou le code. */
    private fun openSms(number: String, text: String) {
        try {
            service.startActivity(
                Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))
                    .putExtra("sms_body", text)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            toast(tr("Aucune application pour ça"))
        }
    }

    /**
     * Sans le journal d'appels (version Play Store), Android ne donne pas le numéro :
     * on le prend dans la notification de l'appli Téléphone (le numéro lui-même, ou le nom d'un contact).
     */
    private fun numberFromDialer(call: CallInfo) {
        val title = HubStore.items.value
            .firstOrNull { it.packageName == call.dialer && it.category == android.app.Notification.CATEGORY_CALL }
            ?.title?.trim().orEmpty()
        if (title.isEmpty() || title == lastDialerTitle) return
        lastDialerTitle = title
        val digits = title.filter { it.isDigit() || it == '+' }
        if (digits.count { it.isDigit() } >= 6 && title.all { it.isDigit() || it in "+ -().\u00A0" }) {
            call.number = digits
            lookUp(call, digits)
            return
        }
        if (!granted(service, Manifest.permission.READ_CONTACTS)) return
        thread(name = "call-name") {
            try {
                val found = service.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} = ?",
                    arrayOf(title), null
                )?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: return@thread
                handler.post { if (call.number.isEmpty()) { call.number = found; lookUp(call, found) } }
            } catch (e: Exception) {
                Log.w(TAG, "name lookup failed: ${e.message}")
            }
        }
    }
    private var lastDialerTitle = ""

    /** Nom et photo du contact, cherchés hors du fil d'affichage : l'écran n'attend pas. */
    private fun lookUp(call: CallInfo, number: String) {
        if (!granted(service, Manifest.permission.READ_CONTACTS)) return
        thread(name = "call-contact") {
            try {
                val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
                val columns = arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME, ContactsContract.PhoneLookup.PHOTO_URI)
                val (name, photoUri) = service.contentResolver.query(uri, columns, null, null, null)?.use {
                    if (it.moveToFirst()) it.getString(0).orEmpty() to it.getString(1) else null
                } ?: return@thread
                handler.post { call.name = name }
                val photo = photoUri?.let { p ->
                    service.contentResolver.openInputStream(Uri.parse(p))?.use { BitmapFactory.decodeStream(it) }
                }
                if (photo != null) handler.post { call.photo = photo }
            } catch (e: Exception) {
                Log.w(TAG, "contact failed: ${e.message}")
            }
        }
    }

    private fun toast(text: String) = Toast.makeText(service, text, Toast.LENGTH_LONG).show()

    companion object {
        private const val TAG = "BB10Call"
        private const val KEY_RINGER_MUTED = "call_ringer_muted"
        private const val PREVIEW_MS = 20_000L
        private const val MAX_RING_MS = 120_000L
        private const val WATCH_MS = 700L
        private const val GIVE_UP_MS = 2_500L

        /** Sans elles, l'écran d'appel ne s'affiche pas. */
        private val required = listOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.ANSWER_PHONE_CALLS)

        private val wanted = required + listOf(
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.SEND_SMS
        )

        /** Seulement celles que cette version déclare (la version Play Store n'a ni journal d'appels ni SMS). */
        fun permissions(context: Context): Array<String> {
            val declared = try {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                    .requestedPermissions.orEmpty().toSet()
            } catch (_: Exception) {
                wanted.toSet()
            }
            return wanted.filter { it in declared }.toTypedArray()
        }

        fun granted(context: Context, permission: String) =
            context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

        fun hasRequired(context: Context) = required.all { granted(context, it) }

        fun hasAll(context: Context) = permissions(context).all { granted(context, it) }

        val replyKeys = listOf("call_reply_1", "call_reply_2", "call_reply_3")

        fun defaultReplies() = listOf(
            tr("Je suis occupé, je te rappelle plus tard."),
            tr("Je te rappelle dans un instant."),
            tr("J'arrive.")
        )

        fun quickReplies(context: Context): List<String> {
            val prefs = context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
            return replyKeys.zip(defaultReplies()) { key, default ->
                prefs.getString(key, null)?.takeIf { it.isNotBlank() } ?: default
            }
        }

        fun displayNumber(number: String): String =
            PhoneNumberUtils.formatNumber(number, Locale.getDefault().country) ?: number
    }
}
