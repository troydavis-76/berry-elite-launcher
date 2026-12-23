package com.example.bb10launcher

import com.example.bb10launcher.ui.components.cutoutSafe
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.data.AppRepository
import com.example.bb10launcher.data.LauncherPrefs
import com.example.bb10launcher.ui.components.BbCameraIcon
import com.example.bb10launcher.ui.components.BbKeyboardIcon
import com.example.bb10launcher.ui.components.BbPhoneIcon
import com.example.bb10launcher.ui.components.BbSearchIcon
import com.example.bb10launcher.ui.screens.AppGridScreen
import com.example.bb10launcher.ui.screens.HomeScreen
import com.example.bb10launcher.ui.screens.HubScreen
import com.example.bb10launcher.ui.screens.HubPeekOverlay
import com.example.bb10launcher.ui.screens.KeyboardShortcutsDialog
import com.example.bb10launcher.ui.screens.UniversalSearchOverlay
import com.example.bb10launcher.ui.theme.Bb10launcherTheme
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbBorder
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbSurfaceElevated
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary
import kotlinx.coroutines.launch
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.bb10launcher.data.BbUiFlags
import com.example.bb10launcher.data.UiSettingsStore
import com.example.bb10launcher.ui.components.BbSettingsIcon
import com.example.bb10launcher.ui.screens.AddFavoriteDialog
import com.example.bb10launcher.ui.screens.AppPickerDialog
import com.example.bb10launcher.ui.screens.BbWidgetHost
import com.example.bb10launcher.ui.screens.OptionsScreen
import com.example.bb10launcher.ui.screens.WidgetPickerDialog
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.bb10launcher.data.RecentAppsRepository
import com.example.bb10launcher.ui.screens.FramesScreen
import com.example.bb10launcher.ui.screens.Bb10FramesScreen
import com.example.bb10launcher.ui.screens.Bb10HubScreen
import com.example.bb10launcher.ui.components.Bb10Dock
import com.example.bb10launcher.ui.components.Bb10TopBar
import com.example.bb10launcher.ui.components.DockMark
import com.example.bb10launcher.ui.components.Glyph
import com.example.bb10launcher.ui.components.bb10Backdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import com.example.bb10launcher.ui.theme.BbBackground
import com.example.bb10launcher.ui.theme.BbBackgroundTop
import com.example.bb10launcher.ui.theme.BbTextMuted
import kotlin.math.absoluteValue

class MainActivity : ComponentActivity() {

    override fun onStart() {
        super.onStart()
        try {
            BbWidgetHost.get(this).startListening()
        } catch (_: Exception) {
        }
    }

    override fun onStop() {
        super.onStop()
        try {
            BbWidgetHost.get(this).stopListening()
        } catch (_: Exception) {
        }
    }

    @Deprecated("Résultat de l'écran de configuration d'un widget")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            pendingWidgetConfig?.invoke(resultCode == RESULT_OK)
            pendingWidgetConfig = null
        }
    }

    companion object {
        const val REQUEST_CONFIGURE_WIDGET = 0xB10
        var pendingWidgetConfig: ((Boolean) -> Unit)? = null

        /** Incrémenté à chaque « retour accueil » d'Android. */
        val homePresses = mutableIntStateOf(0)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homePresses.intValue++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        Lang.load(applicationContext)
        BbWallpaper.init(applicationContext)
        com.example.bb10launcher.data.HubExtras.load(applicationContext)
        BbWallpaper.applyOnce(applicationContext)
        setContent {
            Bb10launcherTheme {
                BB10LauncherScreen()
            }
        }
    }
}

@Composable
fun BB10LauncherScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { LauncherPrefs(context) }
    val settingsStore = remember { UiSettingsStore(context) }
    val ui by settingsStore.settings.collectAsStateWithLifecycle()
    LaunchedEffect(ui.pressBounce) { BbUiFlags.pressBounce = ui.pressBounce }
    // Ordre des volets : le Hub toujours tout à gauche, puis l'ordre choisi dans Options
    val pageOrder = remember(ui.tabOrder) {
        listOf(PAGE_HUB) + when (ui.tabOrder) {
            1 -> listOf(PAGE_HOME, PAGE_RECENTS, PAGE_FAVORITES)
            2 -> listOf(PAGE_FAVORITES, PAGE_HOME, PAGE_RECENTS)
            else -> listOf(PAGE_RECENTS, PAGE_HOME, PAGE_FAVORITES)
        }
    }
    val homeIndex = pageOrder.indexOf(PAGE_HOME)
    var optionsOpen by remember { mutableStateOf(false) }
    var addFavoriteOpen by remember { mutableStateOf(false) }
    var appPickerOpen by remember { mutableStateOf(false) }
    var widgetPickerOpen by remember { mutableStateOf(false) }

    // 0 = Hub, 1 = Récentes, 2 = Home, 3 = Favoris (on démarre sur Home)
    val pagerState = rememberPagerState(initialPage = homeIndex, pageCount = { 4 })
    LaunchedEffect(homeIndex) {
        if (pagerState.currentPage != homeIndex) pagerState.scrollToPage(homeIndex)
    }
    var drawerOpen by remember { mutableStateOf(false) }
    var peekOpen by remember { mutableStateOf(false) }
    // Guide des gestes : une seule fois au premier lancement, puis depuis Options > Aide
    val guidePrefs = remember { context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE) }
    var guideOpen by remember { mutableStateOf(!guidePrefs.getBoolean("guide_seen", false)) }
    val closeGuide = {
        guideOpen = false
        guidePrefs.edit().putBoolean("guide_seen", true).apply()
    }
    // Horloge à la minute pour le mode nuit programmé
    var minuteTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            minuteTick++
        }
    }
    val rootFocusRequester = remember { FocusRequester() }

    var allApps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadTrigger) {
        allApps = AppRepository.loadInstalledApps(context)
    }

    // Surveiller les installations/désinstallations d'applications
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                reloadTrigger++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        context.registerReceiver(receiver, filter)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    val pinnedPackages by prefs.pinnedFrames.collectAsStateWithLifecycle()
    val shortcuts by prefs.qwertyShortcuts.collectAsStateWithLifecycle()
    val directShortcutOnShortPress by prefs.directShortcutOnShortPress.collectAsStateWithLifecycle()
    val showOngoingInHub by prefs.showOngoingInHub.collectAsStateWithLifecycle()
    val hiddenPackages by prefs.hiddenPackages.collectAsStateWithLifecycle()
    val wakeScreenEnabled by prefs.wakeScreenEnabled.collectAsStateWithLifecycle()

    val hubItems by HubStore.items.collectAsStateWithLifecycle()
    val readKeys by HubStore.readKeys.collectAsStateWithLifecycle()

    val demoApps by HubStore.demoApps.collectAsStateWithLifecycle()
    val visibleApps = remember(allApps, hiddenPackages, demoApps) {
        allApps.filterNot { it.packageName in hiddenPackages }
            .filter { app -> demoApps?.contains(app.packageName) ?: true }
    }
    val appsByPackage = remember(allApps) {
        allApps.associateBy { it.packageName }
    }
    val shortcutsByPackage = remember(shortcuts) {
        shortcuts.entries.associate { (k, v) -> v to k }
    }

    val nightActive = remember(ui.nightMode, ui.nightStart, ui.nightEnd, minuteTick) {
        com.example.bb10launcher.data.HubExtras.isNightNow(ui)
    }
    LaunchedEffect(nightActive) {
        if (!nightActive) com.example.bb10launcher.data.HubExtras.nightOverride.value = false
    }
    val hubPinned = com.example.bb10launcher.data.HubExtras.pinned.value
    val hubMuted = com.example.bb10launcher.data.HubExtras.muted.value
    val hubNightFilter = nightActive && !com.example.bb10launcher.data.HubExtras.nightOverride.value
    val visibleHubItems = remember(hubItems, showOngoingInHub, hubPinned, hubMuted, hubNightFilter) {
        com.example.bb10launcher.data.HubExtras.filterForHub(
            if (showOngoingInHub) hubItems else hubItems.filterNot { it.isOngoing },
            hubNightFilter
        )
    }
    val unreadHubItems = remember(visibleHubItems, readKeys) {
        visibleHubItems.filter { it.key !in readKeys }
    }
    val unreadByPackage = remember(unreadHubItems) {
        unreadHubItems.groupingBy { it.packageName }.eachCount()
    }

    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var keyboardDialogOpen by remember { mutableStateOf(false) }
    var appToBindShortcut by remember { mutableStateOf<AppItem?>(null) }
    var gridFilterFocused by remember { mutableStateOf(false) }
    var hubReplyFocused by remember { mutableStateOf(false) }

    // Suivi appui long sur touche physique QWERTY
    var longPressHandledKeyCode by remember { mutableIntStateOf(-1) }

    val launchAndRecord: (String) -> Unit = { pkg ->
        AppRepository.launchApp(context, pkg) { launchedPkg ->
            prefs.recordAppLaunch(launchedPkg)
        }
    }

    // Applis récentes d'Android (accès aux données d'utilisation)
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var hasUsageAccess by remember { mutableStateOf(RecentAppsRepository.hasUsageAccess(context)) }
    var recentApps by remember { mutableStateOf<List<Pair<String, Long>>>(emptyList()) }
    val dismissedRecents = remember { mutableStateMapOf<String, Long>() }
    // Barre d'état cachée sur le launcher (glisser tout en haut la fait réapparaître un instant)
    LaunchedEffect(ui.hideStatusBar, resumeTick) {
        val activity = context as? android.app.Activity ?: return@LaunchedEffect
        val controller = androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        if (ui.hideStatusBar) {
            controller.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        }
    }

    LaunchedEffect(resumeTick, allApps, pagerState.currentPage) {
        hasUsageAccess = RecentAppsRepository.hasUsageAccess(context)
        if (hasUsageAccess && allApps.isNotEmpty()) {
            val launchable = allApps.mapTo(HashSet()) { it.packageName }
            recentApps = withContext(Dispatchers.Default) {
                RecentAppsRepository.loadRecent(context, launchable, limit = 40)
            }
        }
    }
    val recentPackages = remember(recentApps, dismissedRecents.toMap(), demoApps) {
        recentApps
            .filter { (pkg, ts) -> (dismissedRecents[pkg] ?: 0L) < ts }
            .filter { (pkg, _) -> demoApps?.contains(pkg) ?: true }
            .map { it.first }
            .take(ui.recentsMax)
    }
    val recentTimes = remember(recentApps) { recentApps.toMap() }

    LaunchedEffect(searchOpen, keyboardDialogOpen, pagerState.currentPage, drawerOpen) {
        if (!searchOpen && !keyboardDialogOpen && !gridFilterFocused && !hubReplyFocused) {
            try {
                rootFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    // Geste / touche accueil d'Android : on ferme tout et on revient sur HOME
    val homePresses = MainActivity.homePresses.intValue
    var handledHomePresses by remember { mutableIntStateOf(homePresses) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(homePresses) {
        if (homePresses == handledHomePresses) return@LaunchedEffect
        handledHomePresses = homePresses
        peekOpen = false
        searchOpen = false
        searchQuery = ""
        keyboardDialogOpen = false
        appToBindShortcut = null
        optionsOpen = false
        drawerOpen = false
        if (guideOpen) closeGuide()
        addFavoriteOpen = false
        appPickerOpen = false
        widgetPickerOpen = false
        gridFilterFocused = false
        hubReplyFocused = false
        focusManager.clearFocus()
        try {
            rootFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
        if (pagerState.currentPage != homeIndex) pagerState.animateScrollToPage(homeIndex)
    }

    val favoriteWidgets by prefs.favoriteWidgets.collectAsStateWithLifecycle()
    var pendingBindWidget by remember { mutableStateOf<Pair<Int, AppWidgetProviderInfo>?>(null) }
    val finishWidgetSetup: (Int, AppWidgetProviderInfo) -> Unit = { id, info ->
        pendingBindWidget = null
        val activity = context as? ComponentActivity
        if (info.configure != null && activity != null) {
            // Le widget a un écran de réglage : on l'ouvre, et on ne garde le widget que s'il est validé
            MainActivity.pendingWidgetConfig = { ok ->
                if (ok) {
                    prefs.addFavoriteWidget(id)
                } else {
                    BbWidgetHost.get(context).deleteAppWidgetId(id)
                }
            }
            try {
                BbWidgetHost.get(context).startAppWidgetConfigureActivityForResult(
                    activity, id, 0, MainActivity.REQUEST_CONFIGURE_WIDGET, null
                )
            } catch (_: Exception) {
                MainActivity.pendingWidgetConfig = null
                prefs.addFavoriteWidget(id)
            }
        } else {
            prefs.addFavoriteWidget(id)
        }
    }
    val bindWidgetLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingBindWidget
        if (pending != null) {
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                finishWidgetSetup(pending.first, pending.second)
            } else {
                BbWidgetHost.get(context).deleteAppWidgetId(pending.first)
                pendingBindWidget = null
            }
        }
    }

    BackHandler(
        enabled = guideOpen || peekOpen || searchOpen || keyboardDialogOpen || drawerOpen || optionsOpen || pagerState.currentPage != homeIndex
    ) {
        when {
            guideOpen -> closeGuide()
            peekOpen -> peekOpen = false
            keyboardDialogOpen -> {
                keyboardDialogOpen = false
                appToBindShortcut = null
            }
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            optionsOpen -> optionsOpen = false
            drawerOpen -> drawerOpen = false
            pagerState.currentPage != homeIndex -> scope.launch { pagerState.animateScrollToPage(homeIndex) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (ui.bb10Look && ui.bb10Purple) Modifier.bb10Backdrop() else Modifier)
            .background(
                // Le fond d'écran choisi se voit derrière ; voile sombre pour garder les textes lisibles
                if (ui.bb10Look && ui.bb10Purple) {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                } else if (BbWallpaper.lightWallpaper.value) {
                    Brush.verticalGradient(
                        0f to BbBlack.copy(alpha = 0.30f),
                        0.5f to BbBlack.copy(alpha = 0.42f),
                        1f to BbBlack.copy(alpha = 0.65f)
                    )
                } else {
                    Brush.verticalGradient(
                        0f to BbBlack.copy(alpha = 0.05f),
                        0.5f to BbBlack.copy(alpha = 0.20f),
                        1f to BbBlack.copy(alpha = 0.50f)
                    )
                }
            )
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                val keyCode = native.keyCode

                if (keyCode == AndroidKeyEvent.KEYCODE_ESCAPE && keyEvent.type == KeyEventType.KeyUp) {
                    when {
                        keyboardDialogOpen -> {
                            keyboardDialogOpen = false
                            appToBindShortcut = null
                            return@onPreviewKeyEvent true
                        }
                        searchOpen -> {
                            searchOpen = false
                            searchQuery = ""
                            return@onPreviewKeyEvent true
                        }
                    }
                }

                // Ne pas intercepter la frappe si un champ de texte / dialogue est ouvert
                if (searchOpen || keyboardDialogOpen || gridFilterFocused || hubReplyFocused || optionsOpen || guideOpen) {
                    return@onPreviewKeyEvent false
                }

                if (keyCode == AndroidKeyEvent.KEYCODE_SEARCH || keyCode == AndroidKeyEvent.KEYCODE_SLASH) {
                    if (keyEvent.type == KeyEventType.KeyUp) {
                        searchQuery = ""
                        searchOpen = true
                    }
                    return@onPreviewKeyEvent true
                }

                val letter = keyCodeToUpperLetter(keyCode)
                if (letter != null) {
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        if (native.repeatCount >= 3 && longPressHandledKeyCode != keyCode) {
                            val targetPkg = shortcuts[letter]
                            if (targetPkg != null) {
                                longPressHandledKeyCode = keyCode
                                launchAndRecord(targetPkg)
                                return@onPreviewKeyEvent true
                            }
                        }
                        return@onPreviewKeyEvent true
                    } else if (keyEvent.type == KeyEventType.KeyUp) {
                        if (longPressHandledKeyCode == keyCode) {
                            longPressHandledKeyCode = -1
                            return@onPreviewKeyEvent true
                        }
                        val targetPkg = shortcuts[letter]
                        if (directShortcutOnShortPress && targetPkg != null) {
                            launchAndRecord(targetPkg)
                        } else {
                            searchQuery = letter.lowercase()
                            searchOpen = true
                        }
                        return@onPreviewKeyEvent true
                    }
                }

                val digit = keyCodeToDigit(keyCode)
                if (digit != null) {
                    if (keyEvent.type == KeyEventType.KeyUp) {
                        searchQuery = digit.toString()
                        searchOpen = true
                    }
                    return@onPreviewKeyEvent true
                }

                false
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Contenu principal à 3 volets : HUB <-> ACCUEIL (épuré) <-> APPS
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val pageKind = pageOrder[page]
                val pullDownToHub = remember(pageKind, ui.swipeDownHub, pageOrder) {
                    object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                        var pulled = 0f
                        var fired = false
                        override fun onPostScroll(
                            consumed: androidx.compose.ui.geometry.Offset,
                            available: androidx.compose.ui.geometry.Offset,
                            source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
                        ): androidx.compose.ui.geometry.Offset {
                            if (!ui.swipeDownHub || pageKind == PAGE_HUB || pageKind == PAGE_HOME) return androidx.compose.ui.geometry.Offset.Zero
                            if (source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput && available.y > 0f) {
                                pulled += available.y
                                if (pulled > 220f && !fired) {
                                    fired = true
                                    scope.launch { pagerState.animateScrollToPage(pageOrder.indexOf(PAGE_HUB)) }
                                }
                            } else if (available.y < 0f || consumed.y != 0f) {
                                pulled = 0f
                            }
                            return androidx.compose.ui.geometry.Offset.Zero
                        }

                        override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                            pulled = 0f
                            fired = false
                            return androidx.compose.ui.unit.Velocity.Zero
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(pullDownToHub)
                        .graphicsLayer {
                            if (!ui.depthEffect) return@graphicsLayer
                            // Effet de profondeur : le volet qui part recule et s'assombrit
                            val offset = ((pagerState.currentPage - page) +
                                pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                            val scale = 1f - 0.08f * offset
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - 0.55f * offset
                        }
                ) {
                // Style BB10 : chaque volet porte sa barre du bas (le Hub a la sienne)
                val dock: @Composable () -> Unit = {
                    Bb10Dock(
                        marks = pageOrder.mapIndexed { index, kind ->
                            DockMark(
                                description = when (kind) {
                                    PAGE_HUB -> "Hub"
                                    PAGE_RECENTS -> tr("Applis récentes")
                                    PAGE_HOME -> "Home"
                                    else -> tr("Favoris")
                                },
                                selected = index == page,
                                glyph = when (kind) {
                                    PAGE_HUB -> Glyph.MENU
                                    PAGE_RECENTS -> Glyph.GRID
                                    PAGE_HOME -> Glyph.HOME
                                    else -> Glyph.STAR
                                },
                                onLongClick = if (kind == PAGE_HOME && ui.peekFromBar) ({ peekOpen = true }) else null,
                                onClick = { scope.launch { pagerState.animateScrollToPage(index) } }
                            )
                        },
                        onDialer = { AppRepository.launchDialer(context) },
                        onSearch = {
                            searchQuery = ""
                            searchOpen = true
                        },
                        onOptions = { optionsOpen = true },
                        onCamera = { AppRepository.launchCamera(context) }
                    )
                }
                if (ui.bb10Look && pageKind == PAGE_HUB) {
                    Bb10HubScreen(
                        appsByPackage = appsByPackage,
                        showOngoing = showOngoingInHub,
                        defaultUnreadOnly = ui.hubDefaultUnread,
                        showAgenda = ui.hubAgenda,
                        longPressEnabled = ui.hubLongPress,
                        nightActive = nightActive,
                        nightEndHour = ui.nightEnd,
                        newMark = ui.bb10NewMark,
                        drawerPeek = ui.hubDrawerPeek,
                        onLaunchApp = launchAndRecord,
                        onReplyFocusChanged = { hubReplyFocused = it },
                        onOpenSearch = {
                            searchQuery = ""
                            searchOpen = true
                        },
                        onOpenOptions = { optionsOpen = true }
                    )
                } else Column {
                Box(modifier = Modifier.weight(1f)) {
                if (ui.bb10Look && pageKind == PAGE_RECENTS) {
                    Bb10FramesScreen(
                        packages = recentPackages,
                        appsByPackage = appsByPackage,
                        hubItems = visibleHubItems,
                        readKeys = readKeys,
                        subtitleFor = { pkg -> recentTimes[pkg]?.let { formatAgo(it) } },
                        hasUsageAccess = hasUsageAccess,
                        onGrantAccess = {
                            context.startActivity(
                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        },
                        onLaunch = launchAndRecord,
                        onClose = { pkg -> dismissedRecents[pkg] = System.currentTimeMillis() },
                        onOpenHub = { scope.launch { pagerState.animateScrollToPage(pageOrder.indexOf(PAGE_HUB)) } }
                    )
                } else when (pageOrder[page]) {
                    PAGE_HUB -> HubScreen(
                        defaultUnreadOnly = ui.hubDefaultUnread,
                        appsByPackage = appsByPackage,
                        showOngoing = showOngoingInHub,
                        onLaunchApp = launchAndRecord,
                        onReplyFocusChanged = { hubReplyFocused = it },
                        showAgenda = ui.hubAgenda,
                        longPressEnabled = ui.hubLongPress,
                        nightActive = nightActive,
                        nightEndHour = ui.nightEnd
                    )
                    PAGE_HOME -> HomeScreen(
                        hubUnreadCount = if (ui.showHubLine) unreadHubItems.size else 0,
                        onOpenDrawer = { drawerOpen = true },
                        onOpenHub = { scope.launch { pagerState.animateScrollToPage(pageOrder.indexOf(PAGE_HUB)) } },
                        onSwipeDown = if (ui.swipeDownHub) {
                            { scope.launch { pagerState.animateScrollToPage(pageOrder.indexOf(PAGE_HUB)) } }
                        } else {
                            null
                        },
                        showBattery = ui.homeBattery,
                        hubLineColor = if (ui.bb10Look && ui.bb10Purple) Color(0xFFFF8A80) else BbHubRed.copy(alpha = 0.9f),
                        onOpenSearch = {
                            searchQuery = ""
                            searchOpen = true
                        }
                    )
                    PAGE_RECENTS -> FramesScreen(
                        compact = true,
                        columns = ui.recentsColumns,
                        title = tr("APPLIS RÉCENTES"),
                        packages = if (hasUsageAccess) recentPackages else emptyList(),
                        appsByPackage = appsByPackage,
                        hubItems = visibleHubItems,
                        readKeys = readKeys,
                        subtitleFor = { pkg -> recentTimes[pkg]?.let { formatAgo(it) } },
                        emptyText = if (hasUsageAccess) {
                            tr("Aucune appli utilisée récemment.")
                        } else {
                            tr("Pour voir tes applis récentes, autorise « Accès aux données d'utilisation » pour Berry Elite Launcher.")
                        },
                        emptyActionLabel = if (hasUsageAccess) null else tr("AUTORISER"),
                        onEmptyAction = {
                            context.startActivity(
                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        },
                        onLaunch = launchAndRecord,
                        onLongPress = { pkg -> dismissedRecents[pkg] = System.currentTimeMillis() }
                    )
                    PAGE_FAVORITES -> FramesScreen(
                        title = tr("FAVORIS"),
                        packages = pinnedPackages,
                        appsByPackage = appsByPackage,
                        hubItems = visibleHubItems,
                        readKeys = readKeys,
                        subtitleFor = { null },
                        emptyText = tr("Aucun favori.\nTouche « + AJOUTER » pour poser une application ou un widget."),
                        onLaunch = launchAndRecord,
                        onLongPress = { pkg -> prefs.togglePinFrame(pkg) },
                        compact = ui.favoritesCompact,
                        columns = if (ui.favoritesCompact) ui.recentsColumns else 2,
                        widgetIds = favoriteWidgets,
                        onRemoveWidget = { id ->
                            try {
                                BbWidgetHost.get(context).deleteAppWidgetId(id)
                            } catch (_: Exception) {
                            }
                            prefs.removeFavoriteWidget(id)
                        },
                        onAdd = { addFavoriteOpen = true }
                    )
                }
                }
                if (ui.bb10Look) dock()
                }
                }
            }

            // Barre du bas : HOME / RÉCENTES / FAVORIS (le Hub est à gauche de Home)
            if (!ui.bb10Look) Bb10BottomNavigationBar(
                pageOrder = pageOrder,
                showHubTab = ui.hubAsTab,
                hubUnread = unreadHubItems.size,
                currentPage = pagerState.targetPage,
                onSelectPage = { page ->
                    scope.launch { pagerState.animateScrollToPage(page) }
                },
                onOpenOptions = { optionsOpen = true },
                onLongPressHome = if (ui.peekFromBar) {
                    { peekOpen = true }
                } else {
                    null
                }
            )
        }

        // Peek : appui long sur HOME pour jeter un œil aux non lus
        if (peekOpen) {
            HubPeekOverlay(
                unreadItems = unreadHubItems,
                appsByPackage = appsByPackage,
                onLaunchApp = launchAndRecord,
                onOpenFullHub = { scope.launch { pagerState.animateScrollToPage(pageOrder.indexOf(PAGE_HUB)) } },
                onDismiss = { peekOpen = false }
            )
        }

        // Tiroir de toutes les applis : glisser vers le haut depuis Home
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (ui.bb10Look && ui.bb10Purple) Modifier.bb10Backdrop() else Modifier.background(BbBackground))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                var closeDrag by remember { mutableFloatStateOf(0f) }
                if (ui.bb10Look) {
                    // L'heure et la batterie ; les applis commencent sous la caméra
                    Bb10TopBar(modifier = Modifier.padding(bottom = 36.dp))
                } else Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { closeDrag = 0f },
                                onDragEnd = {
                                    if (closeDrag > 80f) drawerOpen = false
                                    closeDrag = 0f
                                },
                                onVerticalDrag = { change, amount ->
                                    change.consume()
                                    closeDrag += amount
                                }
                            )
                        }
                        .clickable { drawerOpen = false }
                        .cutoutSafe()
                        .padding(top = 6.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "﹀", color = BbTextSecondary, fontSize = 14.sp)
                    Text(
                        text = tr("TOUTES LES APPLIS"),
                        color = BbTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 2.5.sp
                    )
                }
                var gridDrag by remember { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            // Style BB10 : glisser vers le bas referme les applis
                            if (!ui.bb10Look) Modifier else Modifier.pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { gridDrag = 0f },
                                    onDragEnd = { if (gridDrag > 120f) drawerOpen = false },
                                    onVerticalDrag = { change, amount ->
                                        change.consume()
                                        gridDrag += amount
                                    }
                                )
                            }
                        )
                ) {
                    AppGridScreen(
                        apps = visibleApps,
                        pinnedPackages = pinnedPackages,
                        shortcutsByPackage = shortcutsByPackage,
                        unreadByPackage = unreadByPackage,
                        onLaunch = { pkg ->
                            launchAndRecord(pkg)
                            drawerOpen = false
                        },
                        onTogglePinFrame = { prefs.togglePinFrame(it) },
                        onAssignShortcutForApp = { app ->
                            appToBindShortcut = app
                            keyboardDialogOpen = true
                        },
                        onHideApp = { prefs.hidePackage(it) },
                        onOpenKeyboardSettings = {
                            appToBindShortcut = null
                            keyboardDialogOpen = true
                        },
                        onFilterFocusChanged = { gridFilterFocused = it },
                        columns = ui.appsColumns,
                        tileDp = ui.appsTileDp,
                        foldersEnabled = ui.drawerFolders,
                        folders = com.example.bb10launcher.data.HubExtras.folders.value,
                        onMoveToFolder = { pkg, name -> com.example.bb10launcher.data.HubExtras.addToFolder(context, pkg, name) },
                        onRemoveFromFolder = { com.example.bb10launcher.data.HubExtras.removeFromFolder(context, it) },
                        pagedDock = if (!ui.bb10Look) null else { page, count, goTo ->
                            Bb10Dock(
                                marks = listOf(DockMark("Home", false, Glyph.HOME) { drawerOpen = false }) +
                                    (0 until count).map { i ->
                                        DockMark(tr("Page %s", i + 1), i == page, number = i + 1) { goTo(i) }
                                    },
                                onDialer = { AppRepository.launchDialer(context) },
                                onSearch = {
                                    searchQuery = ""
                                    searchOpen = true
                                },
                                onOptions = {
                                    drawerOpen = false
                                    optionsOpen = true
                                },
                                onCamera = { AppRepository.launchCamera(context) }
                            )
                        }
                    )
                }
                if (!ui.bb10Look) Bb10BottomDock(
                    onDialer = { AppRepository.launchDialer(context) },
                    onSearch = {
                        searchQuery = ""
                        searchOpen = true
                    },
                    onCamera = { AppRepository.launchCamera(context) }
                )
            }
        }

        // Écran Options : tous les choix de l'interface
        AnimatedVisibility(
            visible = optionsOpen,
            enter = slideInVertically(tween(240)) { it / 3 } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(200)) { it / 3 } + fadeOut(tween(160))
        ) {
            OptionsScreen(
                settings = ui,
                onUpdate = { settingsStore.update(it) },
                showOngoingInHub = showOngoingInHub,
                onToggleShowOngoing = { prefs.setShowOngoingInHub(it) },
                wakeScreenEnabled = wakeScreenEnabled,
                onToggleWakeScreen = { prefs.setWakeScreenEnabled(it) },
                onOpenKeyboardShortcuts = {
                    appToBindShortcut = null
                    keyboardDialogOpen = true
                },
                onResetWallpaper = { BbWallpaper.applyOnce(context.applicationContext, force = true) },
                hiddenApps = hiddenPackages.map { pkg -> pkg to (allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg) },
                onUnhideApp = { prefs.unhidePackage(it) },
                onResetAll = {
                    settingsStore.reset()
                    prefs.setShowOngoingInHub(false)
                    prefs.setWakeScreenEnabled(false)
                },
                onOpenGuide = { guideOpen = true },
                onClose = { optionsOpen = false }
            )
        }

        if (guideOpen) {
            com.example.bb10launcher.ui.screens.GestureGuide(settings = ui, onClose = closeGuide)
        }

        if (addFavoriteOpen) {
            AddFavoriteDialog(
                onPickApp = {
                    addFavoriteOpen = false
                    appPickerOpen = true
                },
                onPickWidget = {
                    addFavoriteOpen = false
                    widgetPickerOpen = true
                },
                onDismiss = { addFavoriteOpen = false }
            )
        }
        if (appPickerOpen) {
            AppPickerDialog(
                apps = visibleApps,
                alreadyPinned = pinnedPackages,
                onPick = { pkg ->
                    appPickerOpen = false
                    prefs.togglePinFrame(pkg)
                },
                onDismiss = { appPickerOpen = false }
            )
        }
        if (widgetPickerOpen) {
            WidgetPickerDialog(
                appsByPackage = appsByPackage,
                onPick = { info ->
                    widgetPickerOpen = false
                    val host = BbWidgetHost.get(context)
                    val id = host.allocateAppWidgetId()
                    pendingBindWidget = id to info
                    val awm = AppWidgetManager.getInstance(context)
                    if (awm.bindAppWidgetIdIfAllowed(id, info.provider)) {
                        finishWidgetSetup(id, info)
                    } else {
                        bindWidgetLauncher.launch(
                            Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                        )
                    }
                },
                onDismiss = { widgetPickerOpen = false }
            )
        }

        if (searchOpen) {
            UniversalSearchOverlay(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                apps = visibleApps,
                hubItems = visibleHubItems,
                onLaunchApp = launchAndRecord,
                onDismiss = {
                    searchOpen = false
                    searchQuery = ""
                }
            )
        }

        if (keyboardDialogOpen) {
            KeyboardShortcutsDialog(
                apps = visibleApps,
                appsByPackage = appsByPackage,
                shortcuts = shortcuts,
                directShortcutOnShortPress = directShortcutOnShortPress,
                hiddenPackages = hiddenPackages,
                preselectedAppForBinding = appToBindShortcut,
                onSetShortcut = { key, pkg -> prefs.setShortcut(key, pkg) },
                onToggleDirectShortcut = { prefs.setDirectShortcutOnShortPress(it) },
                wakeScreenEnabled = wakeScreenEnabled,
                onToggleWakeScreen = { prefs.setWakeScreenEnabled(it) },
                onUnhidePackage = { prefs.unhidePackage(it) },
                onDismiss = {
                    keyboardDialogOpen = false
                    appToBindShortcut = null
                }
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Bb10BottomNavigationBar(
    pageOrder: List<Int>,
    showHubTab: Boolean,
    hubUnread: Int,
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    onOpenOptions: () -> Unit,
    onLongPressHome: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BbBlack.copy(alpha = 0.6f))
    ) {
        HorizontalDivider(color = BbBorder, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val labels = mapOf(
                PAGE_HUB to "HUB",
                PAGE_RECENTS to tr("RÉCENTES"),
                PAGE_HOME to "HOME",
                PAGE_FAVORITES to tr("FAVORIS")
            )
            pageOrder.forEachIndexed { index, kind ->
                if (kind == PAGE_HUB && !showHubTab) return@forEachIndexed
                val selected = currentPage == index
                val color by animateColorAsState(
                    targetValue = if (selected) BbTextPrimary else BbTextMuted,
                    label = "tabColor"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .combinedClickable(
                            onLongClick = if (kind == PAGE_HOME) onLongPressHome else null,
                            onClick = { onSelectPage(index) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(2.dp)
                            .background(if (selected) BbBlue else Color.Transparent)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = labels.getValue(kind),
                            color = color,
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Light,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                            maxLines = 1
                        )
                        if (kind == PAGE_HUB && hubUnread > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(BbHubRed)
                                    .padding(horizontal = 3.dp)
                            ) {
                                Text(
                                    text = if (hubUnread > 99) "99+" else hubUnread.toString(),
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .clickable(onClick = onOpenOptions),
                contentAlignment = Alignment.Center
            ) {
                BbSettingsIcon(color = BbTextSecondary, size = 18.dp)
            }
        }
    }
}

private fun formatAgo(ts: Long): String {
    val diff = (System.currentTimeMillis() - ts) / 60_000L
    return when {
        diff < 1 -> tr("à l'instant")
        diff < 60 -> "${diff} min"
        diff < 24 * 60 -> "${diff / 60} h"
        else -> tr("%s j", diff / (24 * 60))
    }
}

private const val PAGE_HUB = 0
private const val PAGE_RECENTS = 1
private const val PAGE_HOME = 2
private const val PAGE_FAVORITES = 3


@Composable
private fun Bb10BottomDock(
    onDialer: () -> Unit,
    onSearch: () -> Unit,
    onCamera: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BbSurface.copy(alpha = 0.92f))
    ) {
        HorizontalDivider(color = BbBorder, thickness = 0.8.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockActionButton(
                label = tr("Appel"),
                onClick = onDialer
            ) {
                BbPhoneIcon(color = BbTextPrimary, size = 21.dp)
            }

            DockActionButton(
                label = tr("Recherche"),
                highlighted = true,
                onClick = onSearch
            ) {
                BbSearchIcon(color = BbBlue, size = 21.dp)
            }

            DockActionButton(
                label = tr("Photo"),
                onClick = onCamera
            ) {
                BbCameraIcon(color = BbTextPrimary, size = 21.dp)
            }
        }
    }
}

@Composable
private fun DockActionButton(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (highlighted) BbSurfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (highlighted) BbBlue else BbTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun keyCodeToUpperLetter(keyCode: Int): Char? {
    return if (keyCode in AndroidKeyEvent.KEYCODE_A..AndroidKeyEvent.KEYCODE_Z) {
        ('A'.code + (keyCode - AndroidKeyEvent.KEYCODE_A)).toChar()
    } else {
        null
    }
}

private fun keyCodeToDigit(keyCode: Int): Char? {
    return if (keyCode in AndroidKeyEvent.KEYCODE_0..AndroidKeyEvent.KEYCODE_9) {
        ('0'.code + (keyCode - AndroidKeyEvent.KEYCODE_0)).toChar()
    } else {
        null
    }
}
