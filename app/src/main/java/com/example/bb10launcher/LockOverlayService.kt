package com.example.bb10launcher

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.bb10launcher.data.AppRepository
import com.example.bb10launcher.data.LauncherPrefs
import com.example.bb10launcher.data.UiSettingsStore
import com.example.bb10launcher.ui.screens.openHubItem
import com.example.bb10launcher.ui.theme.Bb10launcherTheme

/**
 * Écran de verrouillage style BB10, dessiné PAR-DESSUS le vrai verrouillage Android sans le remplacer.
 *
 * Une activité « showWhenLocked » masque le verrouillage, et Android coupe alors le capteur d'empreinte
 * écran allumé. Un calque d'accessibilité laisse le verrouillage actif dessous : l'empreinte reste écoutée.
 *
 * Le service ne lit pas le contenu des écrans. Il n'écoute les ouvertures de fenêtres que pendant que le
 * calque est affiché, pour s'effacer devant un appel, un réveil, l'appareil photo ou le menu Marche/Arrêt.
 */
class LockOverlayService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var overlay: ComposeView? = null
    private var owner: OverlayOwner? = null
    private var receiverRegistered = false
    private var pendingGroup: UnreadGroup? = null
    private val wakeTick = mutableIntStateOf(0)
    private val callOverlay = CallOverlay(this)

    /** Filet de sécurité : le vrai verrouillage réapparaît toujours, même si le glissement échouait. */
    private val autoHide = Runnable { hide() }

    private val modeListener = AudioManager.OnModeChangedListener { mode ->
        if (mode != AudioManager.MODE_NORMAL) hide()
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    handler.removeCallbacks(autoHide)
                    pendingGroup = null
                    owner?.moveTo(Lifecycle.State.CREATED)
                    if (isEnabledInOptions() && !isInCall()) show() else hide()
                }
                Intent.ACTION_SCREEN_ON -> {
                    if (overlay == null) return
                    val locked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
                    if (!locked || isInCall()) {
                        hide()
                    } else {
                        wakeTick.intValue++
                        owner?.moveTo(Lifecycle.State.RESUMED)
                        handler.removeCallbacks(autoHide)
                        handler.postDelayed(autoHide, AUTO_HIDE_MS)
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    hide()
                    val prefs = getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
                    if (prefs.getBoolean(UiSettingsStore.KEY_UNLOCK_SOUND, true) && !isInCall()) {
                        LauncherSounds.playUnlock(this@LockOverlayService)
                    }
                    val group = pendingGroup
                    pendingGroup = null
                    val context = this@LockOverlayService
                    when {
                        group == null -> Unit
                        // Un seul non lu : on l'ouvre directement ; plusieurs : on ouvre l'appli
                        group.items.size == 1 ->
                            openHubItem(context, group.items.first()) { pkg -> AppRepository.launchApp(context, pkg) }
                        else -> AppRepository.launchApp(context, group.packageName)
                    }
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        com.example.bb10launcher.data.HubExtras.load(applicationContext)
        listenToWindows(false)
        instance = java.lang.ref.WeakReference(this)
        if (!receiverRegistered) {
            callOverlay.start()
            registerReceiver(
                screenReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_USER_PRESENT)
                }
            )
            getSystemService(AudioManager::class.java)?.addOnModeChangedListener(mainExecutor, modeListener)
            receiverRegistered = true
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (overlay == null || event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString().orEmpty()
        when (pkg) {
            packageName -> Unit
            "com.android.systemui" ->
                if (cls.contains("Dialog") || cls.contains("GlobalActions")) hide()
            else -> hide()
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        release()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    private fun release() {
        hide()
        instance = null
        if (!receiverRegistered) return
        receiverRegistered = false
        callOverlay.stop()
        try {
            unregisterReceiver(screenReceiver)
            getSystemService(AudioManager::class.java)?.removeOnModeChangedListener(modeListener)
        } catch (_: Exception) {
        }
    }

    private fun show() {
        if (overlay != null) return
        Lang.load(applicationContext)
        try {
            val newOwner = OverlayOwner()
            val prefs = getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
            val clockV = prefs.getInt(UiSettingsStore.KEY_LOCK_CLOCK_V, 1)
            val clockH = prefs.getInt(UiSettingsStore.KEY_LOCK_CLOCK_H, 1)
            val swipeClear = prefs.getBoolean(UiSettingsStore.KEY_LOCK_SWIPE_CLEAR, true)
            val bb10 = prefs.getBoolean(UiSettingsStore.KEY_BB10_LOOK, true)
            val purple = prefs.getBoolean(UiSettingsStore.KEY_BB10_PURPLE, true)
            val newMark = prefs.getBoolean(UiSettingsStore.KEY_BB10_NEW_MARK, true)
            val view = ComposeView(this).apply {
                setViewTreeLifecycleOwner(newOwner)
                setViewTreeSavedStateRegistryOwner(newOwner)
                setContent {
                    Bb10launcherTheme {
                        WakeScreen(
                            wakeTick = wakeTick.intValue,
                            clockVertical = clockV,
                            clockHorizontal = clockH,
                            swipeToClear = swipeClear,
                            bb10Look = bb10,
                            purple = purple,
                            newMark = newMark,
                            onUnlock = { hide() },
                            onCamera = { openCamera() },
                            onOpenGroup = { group ->
                                // Ouvert après le vrai déverrouillage (empreinte ou code)
                                pendingGroup = group
                                hide()
                            }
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
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.OPAQUE
            ).apply {
                title = "BerryElite Lock"
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
            getSystemService(WindowManager::class.java).addView(view, params)
            overlay = view
            owner = newOwner
            listenToWindows(true)
        } catch (e: Exception) {
            Log.w(TAG, "overlay failed: ${e.message}", e)
            hide()
        }
    }

    /** Appareil photo en mode verrouillé : Android n'y montre que les photos prises à ce moment-là. */
    private fun openCamera() {
        hide()
        try {
            val intent = Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            // Plusieurs applis photo : la fenêtre de choix d'Android ne s'affiche pas téléphone verrouillé,
            // on prend donc l'appli par défaut, sinon celle du téléphone
            val cameras = packageManager.queryIntentActivities(intent, 0).map { it.activityInfo }
            val default = packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName
            val camera = cameras.firstOrNull { it.packageName == default }
                ?: cameras.firstOrNull { it.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0 }
                ?: cameras.firstOrNull()
            if (camera != null) intent.setClassName(camera.packageName, camera.name)
            startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "camera failed: ${e.message}")
        }
    }

    private fun hide() {
        handler.removeCallbacks(autoHide)
        val view = overlay ?: return
        overlay = null
        try {
            getSystemService(WindowManager::class.java).removeViewImmediate(view)
        } catch (e: Exception) {
            Log.w(TAG, "remove failed: ${e.message}")
        }
        owner?.moveTo(Lifecycle.State.DESTROYED)
        owner = null
        listenToWindows(false)
    }

    private fun listenToWindows(on: Boolean) {
        try {
            serviceInfo = serviceInfo?.apply {
                eventTypes = if (on) AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED else 0
                feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            }
        } catch (e: Exception) {
            Log.w(TAG, "serviceInfo failed: ${e.message}")
        }
    }

    private fun isEnabledInOptions() =
        getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(LauncherPrefs.KEY_WAKE_SCREEN, false)

    private fun isInCall(): Boolean {
        val mode = getSystemService(AudioManager::class.java)?.mode ?: AudioManager.MODE_NORMAL
        return mode != AudioManager.MODE_NORMAL
    }

    internal class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

        init {
            saved.performRestore(null)
            registry.currentState = Lifecycle.State.CREATED
        }

        fun moveTo(state: Lifecycle.State) {
            registry.currentState = state
        }
    }

    companion object {
        private const val TAG = "BB10Lock"
        private const val AUTO_HIDE_MS = 45_000L
        private var instance: java.lang.ref.WeakReference<LockOverlayService>? = null

        /** Montre l'écran d'appel sans appel. Faux si le service n'est pas activé dans Accessibilité. */
        fun previewCall(): Boolean {
            val service = instance?.get() ?: return false
            service.callOverlay.preview()
            return true
        }

        fun isServiceEnabled(context: Context): Boolean {
            val me = ComponentName(context, LockOverlayService::class.java)
            return Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty()
                .split(':')
                .any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
