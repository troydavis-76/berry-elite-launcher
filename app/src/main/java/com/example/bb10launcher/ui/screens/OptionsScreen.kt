package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.CallOverlay
import com.example.bb10launcher.Lang
import com.example.bb10launcher.LockOverlayService
import com.example.bb10launcher.tr
import com.example.bb10launcher.ui.components.cutoutSafe
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.bb10launcher.BbWallpaper
import com.example.bb10launcher.data.UiSettings
import com.example.bb10launcher.ui.theme.BbBackground
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbBorder
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary

/** Rubriques du menu Options. */
private enum class OptionsPage(private val frenchTitle: String, private val frenchSummary: String) {
    NAVIGATION("Navigation et Home", "Onglets, gestes, Peek, batterie"),
    RECENTS("Récentes et Favoris", "Colonnes, nombre d'applis, affichage"),
    APPS("Toutes les applis", "Tuiles, dossiers, applis masquées"),
    HUB("Titan Elite Hub", "Notifications système, agenda, sourdine, accès"),
    NIGHT("Mode nuit", "Heures, conversations épinglées, Ne pas déranger"),
    LOOK("Apparence", "Style BB10, fonds d'écran, animations"),
    SOUNDS("Sons", "Sonnerie d'appel, notifications, déverrouillage"),
    WAKE("Clavier et verrouillage", "Raccourcis QWERTY, écran de verrouillage"),
    CALL("Écran d'appel", "Appel entrant façon BB10, messages rapides"),
    LANGUAGE("Langue", "Français, English, Español"),
    BACKUP("Sauvegarde", "Enregistrer, restaurer, tout remettre par défaut"),
    HELP("Aide", "Revoir le guide des gestes");

    val title: String get() = tr(frenchTitle)
    val summary: String get() = tr(frenchSummary)
}

@Composable
fun OptionsScreen(
    settings: UiSettings,
    onUpdate: ((UiSettings) -> UiSettings) -> Unit,
    showOngoingInHub: Boolean,
    onToggleShowOngoing: (Boolean) -> Unit,
    wakeScreenEnabled: Boolean,
    onToggleWakeScreen: (Boolean) -> Unit,
    onOpenKeyboardShortcuts: () -> Unit,
    onResetWallpaper: () -> Unit,
    hiddenApps: List<Pair<String, String>> = emptyList(),
    onUnhideApp: (String) -> Unit = {},
    onResetAll: () -> Unit,
    onOpenGuide: () -> Unit,
    onClose: () -> Unit
) {
    var page by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<OptionsPage?>(null) }
    androidx.activity.compose.BackHandler(enabled = page != null) { page = null }
    val scroll = androidx.compose.runtime.key(page) { rememberScrollState() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BbBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .cutoutSafe()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Berry Elite Launcher",
                    color = BbTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = page?.title?.uppercase(Lang.locale) ?: tr("OPTIONS"),
                    color = BbTextSecondary,
                    fontSize = 10.sp,
                    letterSpacing = 3.sp
                )
            }
            Text(
                text = if (page != null) tr("RETOUR") else tr("FERMER"),
                color = BbBlue,
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .clickable { if (page != null) page = null else onClose() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = 14.dp)
                .padding(bottom = 24.dp)
        ) {
            when (page) {
                null -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    OptionsPage.entries.forEach { p ->
                        MenuRow(p.title, p.summary) { if (p == OptionsPage.HELP) onOpenGuide() else page = p }
                    }
                }
                OptionsPage.NAVIGATION -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    ChoiceRow(
                        label = tr("Ordre des onglets"),
                        options = listOf(tr("Récentes · Home · Favoris"), tr("Home · Récentes · Favoris"), tr("Favoris · Home · Récentes")),
                        selected = settings.tabOrder,
                        stacked = true,
                        onSelect = { i -> onUpdate { it.copy(tabOrder = i) } }
                    )
                    SwitchRow(tr("Onglet HUB dans la barre du bas"), settings.hubAsTab) { v -> onUpdate { it.copy(hubAsTab = v) } }
                    SwitchRow(tr("Ligne rouge des non lus sur Home"), settings.showHubLine) { v -> onUpdate { it.copy(showHubLine = v) } }
                    SwitchRow(tr("Glisser vers le bas ouvre le Hub"), settings.swipeDownHub) { v -> onUpdate { it.copy(swipeDownHub = v) } }
                    SwitchRow(tr("Cacher la barre d'état (plein écran)"), settings.hideStatusBar) { v -> onUpdate { it.copy(hideStatusBar = v) } }
                    Hint(tr("Le volet Android reste accessible en glissant tout en haut de l'écran."))
                    SwitchRow(tr("Peek : appui long sur HOME"), settings.peekFromBar) { v -> onUpdate { it.copy(peekFromBar = v) } }
                    Hint(tr("Gardez le doigt sur HOME en bas : les non lus s'affichent sans changer d'écran."))
                    SwitchRow(tr("Batterie en haut de Home"), settings.homeBattery) { v -> onUpdate { it.copy(homeBattery = v) } }
                }
                OptionsPage.RECENTS -> {
                    Section(tr("RÉCENTES"))
                    ChoiceRow(
                        label = tr("Colonnes"),
                        options = listOf("3", "4", "5"),
                        selected = settings.recentsColumns - 3,
                        onSelect = { i -> onUpdate { it.copy(recentsColumns = i + 3) } }
                    )
                    ChoiceRow(
                        label = tr("Nombre d'applis"),
                        options = listOf("12", "20", "30"),
                        selected = listOf(12, 20, 30).indexOf(settings.recentsMax).coerceAtLeast(0),
                        onSelect = { i -> onUpdate { it.copy(recentsMax = listOf(12, 20, 30)[i]) } }
                    )
                    Section(tr("FAVORIS"))
                    ChoiceRow(
                        label = tr("Affichage"),
                        options = listOf(tr("Grands cadres"), tr("Petites tuiles")),
                        selected = if (settings.favoritesCompact) 1 else 0,
                        onSelect = { i -> onUpdate { it.copy(favoritesCompact = i == 1) } }
                    )
                    Hint(tr("Pour ajouter une appli ou un widget : bouton « + AJOUTER » en haut de Favoris."))
                }
                OptionsPage.APPS -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    ChoiceRow(
                        label = tr("Colonnes"),
                        options = listOf("4", "5"),
                        selected = if (settings.appsColumns == 5) 1 else 0,
                        onSelect = { i -> onUpdate { it.copy(appsColumns = if (i == 1) 5 else 4) } }
                    )
                    ChoiceRow(
                        label = tr("Taille des tuiles"),
                        options = listOf(tr("Petite"), tr("Moyenne"), tr("Grande")),
                        selected = listOf(44, 52, 60).indexOf(settings.appsTileDp).coerceAtLeast(1),
                        onSelect = { i -> onUpdate { it.copy(appsTileDp = listOf(44, 52, 60)[i]) } }
                    )
                    SwitchRow(tr("Dossiers"), settings.drawerFolders) { v -> onUpdate { it.copy(drawerFolders = v) } }
                    Hint(tr("Appui long sur une appli puis « Mettre dans un dossier… »."))
                    HiddenAppsRow(hiddenApps, onUnhideApp)
                }
                OptionsPage.HUB -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    SwitchRow(tr("Afficher les notifications système"), showOngoingInHub, onToggleShowOngoing)
                    ChoiceRow(
                        label = tr("Filtre au départ"),
                        options = listOf(tr("Tous"), tr("Non lus")),
                        selected = if (settings.hubDefaultUnread) 1 else 0,
                        onSelect = { i -> onUpdate { it.copy(hubDefaultUnread = i == 1) } }
                    )
                    SwitchRow(tr("Agenda du jour en haut du Hub"), settings.hubAgenda) { v -> onUpdate { it.copy(hubAgenda = v) } }
                    SwitchRow(tr("Appui long : épingler / sourdine"), settings.hubLongPress) { v -> onUpdate { it.copy(hubLongPress = v) } }
                    SwitchRow(tr("Aperçu en glissant sur les comptes"), settings.hubDrawerPeek) { v -> onUpdate { it.copy(hubDrawerPeek = v) } }
                    Hint(tr("Dans la colonne noire des comptes, glissez le doigt de haut en bas : les derniers messages du compte sous le doigt s'affichent, sans rien ouvrir ni marquer comme lu."))
                    MutedRow()
                    NotificationAccessRow()
                }
                OptionsPage.NIGHT -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    SwitchRow(tr("Mode nuit programmé"), settings.nightMode) { v -> onUpdate { it.copy(nightMode = v) } }
                    Hint(tr("La nuit, le Hub ne montre que les conversations épinglées (bouton « Voir tout » pour tout afficher)."))
                    if (settings.nightMode) {
                        ChoiceRow(
                            label = tr("Début"),
                            options = listOf("21h", "22h", "23h", "0h"),
                            selected = listOf(21, 22, 23, 0).indexOf(settings.nightStart).coerceAtLeast(0),
                            onSelect = { i -> onUpdate { it.copy(nightStart = listOf(21, 22, 23, 0)[i]) } }
                        )
                        ChoiceRow(
                            label = tr("Fin"),
                            options = listOf("6h", "7h", "8h", "9h"),
                            selected = listOf(6, 7, 8, 9).indexOf(settings.nightEnd).coerceAtLeast(0),
                            onSelect = { i -> onUpdate { it.copy(nightEnd = listOf(6, 7, 8, 9)[i]) } }
                        )
                        SwitchRow(tr("Activer aussi « Ne pas déranger » d'Android"), settings.nightDnd) { v -> onUpdate { it.copy(nightDnd = v) } }
                        Hint(tr("Pendant ces heures, le téléphone ne sonne plus sauf pour vos exceptions Android (favoris, alarmes)."))
                    }
                }
                OptionsPage.LOOK -> {
                    Section(tr("STYLE"))
                    SwitchRow(tr("Style BB10"), settings.bb10Look) { v -> onUpdate { it.copy(bb10Look = v) } }
                    Hint(tr("Hub clair avec les comptes, cadres 2x2, applis en pages 4x4, compteurs sur l'écran de verrouillage. Désactivé : l'ancienne présentation."))
                    if (settings.bb10Look) {
                        SwitchRow(tr("Fond violet"), settings.bb10Purple) { v -> onUpdate { it.copy(bb10Purple = v) } }
                        Hint(tr("Désactivé : le fond d'écran choisi ci-dessous."))
                        SwitchRow(tr("Astérisque rouge des nouveautés"), settings.bb10NewMark) { v -> onUpdate { it.copy(bb10NewMark = v) } }
                    }
                    Section(tr("FONDS D'ÉCRAN"))
                    WallpaperSection()
                    Section(tr("ANIMATIONS"))
                    SwitchRow(tr("Effet de profondeur au glissement"), settings.depthEffect) { v -> onUpdate { it.copy(depthEffect = v) } }
                    SwitchRow(tr("Rebond à l'appui"), settings.pressBounce) { v -> onUpdate { it.copy(pressBounce = v) } }
                }
                OptionsPage.SOUNDS -> {
                    Section(tr("DÉVERROUILLAGE"))
                    SwitchRow(tr("Son au déverrouillage"), settings.unlockSound) { v -> onUpdate { it.copy(unlockSound = v) } }
                    Hint(tr("Demande l'écran de verrouillage du launcher. Rien n'est joué en silencieux ou en vibreur."))
                    Section(tr("NOTIFICATIONS"))
                    SoundRows(ringtones = false)
                    Section(tr("SONNERIE D'APPEL"))
                    SoundRows(ringtones = true)
                }
                OptionsPage.WAKE -> {
                    Section(tr("CLAVIER"))
                    ActionRow(tr("Raccourcis QWERTY et lancement direct"), onOpenKeyboardShortcuts)
                    Section(tr("ÉCRAN DE VERROUILLAGE"))
                    LockScreenRows(wakeScreenEnabled, onToggleWakeScreen)
                    if (wakeScreenEnabled) {
                        ChoiceRow(
                            label = tr("Hauteur de l'heure"),
                            options = listOf(tr("Haut"), tr("Milieu"), tr("Bas")),
                            selected = settings.lockClockVertical,
                            onSelect = { i -> onUpdate { it.copy(lockClockVertical = i) } }
                        )
                        ChoiceRow(
                            label = tr("Côté de l'heure"),
                            options = listOf(tr("Gauche"), tr("Centre"), tr("Droite")),
                            selected = settings.lockClockHorizontal,
                            onSelect = { i -> onUpdate { it.copy(lockClockHorizontal = i) } }
                        )
                        SwitchRow(tr("Glisser une appli pour effacer"), settings.lockSwipeClear) { v -> onUpdate { it.copy(lockSwipeClear = v) } }
                        Hint(tr("Glissez une ligne à gauche ou à droite. « Annuler » reste affiché 6 secondes."))
                    }
                }
                OptionsPage.CALL -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    CallScreenRows(settings.callScreen) { v -> onUpdate { it.copy(callScreen = v) } }
                }
                OptionsPage.LANGUAGE -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    val codes = listOf("") + Lang.supported
                    ChoiceRow(
                        label = tr("Langue"),
                        options = listOf(tr("Automatique"), "Français", "English", "Español"),
                        selected = codes.indexOf(settings.language).coerceAtLeast(0),
                        onSelect = { i -> onUpdate { it.copy(language = codes[i]) } }
                    )
                    Hint(tr("Automatique : la langue du téléphone, ou l'anglais si elle n'est pas disponible."))
                }
                OptionsPage.BACKUP -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    BackupRows()

                    Spacer(modifier = Modifier.height(18.dp))
                    ActionRow(tr("Remettre tout par défaut"), onResetAll, danger = true)
                }
                OptionsPage.HELP -> Unit
            }
            Text(
                text = "Berry Elite Launcher · version 1.0",
                color = BbTextMuted,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun WallpaperSection() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var target by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(BbWallpaper.TARGET_BOTH) }
    var selected by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(BbWallpaper.selectedTheme(context)) }
    var status by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    ChoiceRow(
        label = tr("Appliquer sur"),
        options = listOf(tr("Accueil"), tr("Verrouillage"), tr("Les deux")),
        selected = target,
        onSelect = { target = it }
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = tr("Coloris (touchez pour appliquer)"), color = BbTextPrimary, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = tr("Sombres puis clairs"), color = BbTextMuted, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(6.dp))
        BbWallpaper.themes.chunked(4).forEachIndexed { row, chunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                chunk.forEachIndexed { col, theme ->
                    val index = row * 4 + col
                    val isSel = index == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                status = tr("Application…")
                                BbWallpaper.applyTheme(context, index, target) { ok ->
                                    if (ok) selected = index
                                    status = if (ok) tr("« %s » appliqué ✓", theme.name) else tr("Échec de l'application")
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(
                                            androidx.compose.ui.graphics.Color(theme.top),
                                            androidx.compose.ui.graphics.Color(theme.mid),
                                            androidx.compose.ui.graphics.Color(theme.bottom)
                                        )
                                    )
                                )
                                .background(
                                    androidx.compose.ui.graphics.Brush.radialGradient(
                                        listOf(
                                            androidx.compose.ui.graphics.Color(0x55000000 or theme.glow),
                                            androidx.compose.ui.graphics.Color.Transparent
                                        )
                                    )
                                )
                                .border(
                                    if (isSel) 2.dp else 0.5.dp,
                                    if (isSel) BbBlue else BbBorder,
                                    RoundedCornerShape(2.dp)
                                )
                        )
                        Text(
                            text = tr(theme.name),
                            color = if (isSel) BbBlue else BbTextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 3.dp, bottom = 6.dp)
                        )
                    }
                }
                repeat(4 - chunk.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
        status?.let { Text(text = it, color = BbTextSecondary, fontSize = 11.sp) }
    }
    ActionRow(tr("Choisir une photo dans la galerie"), {
        try {
            BbWallpaper.markCustomWallpaper(context)
            context.startActivity(
                android.content.Intent.createChooser(
                    android.content.Intent(android.content.Intent.ACTION_SET_WALLPAPER),
                    tr("Choisir un fond d'écran")
                )
            )
        } catch (_: Exception) {
        }
    })
}

/** Écouter les sons, puis les choisir dans les réglages Android : c'est Android qui sonne, donc jamais deux sons à la fois. */
@Composable
private fun SoundRows(ringtones: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun toast(text: String) = android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_LONG).show()
    if (ringtones) {
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { com.example.bb10launcher.LauncherSounds.stop() } }
    }
    com.example.bb10launcher.LauncherSounds.Tone.entries.filter { it.isRingtone == ringtones }.forEach { sound ->
        ActionRow(tr("Écouter « %s »", sound.label), {
            if (!com.example.bb10launcher.LauncherSounds.canPlay(context)) {
                toast(tr("Téléphone en silencieux : remettez le son pour écouter."))
            } else {
                com.example.bb10launcher.LauncherSounds.preview(context, sound)
            }
        })
    }
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        ActionRow(if (ringtones) tr("Choisir comme sonnerie d'appel") else tr("Choisir comme son de notification"), {
            com.example.bb10launcher.LauncherSounds.stop()
            scope.launch {
                val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.bb10launcher.LauncherSounds.addToPhone(context)
                }
                if (!ok) {
                    toast(tr("Impossible d'ajouter les sons."))
                    return@launch
                }
                toast(
                    if (ringtones) tr("Touchez « Sonnerie », puis « Berry Elite Appel… »")
                    else tr("Touchez « Son par défaut des notifications », puis « Berry Elite… »")
                )
                try {
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SOUND_SETTINGS))
                } catch (_: Exception) {
                    toast(tr("Ouvrez Réglages > Son."))
                }
            }
        })
        Hint(
            if (ringtones) tr("Ajoute les sonneries à la liste d'Android et ouvre ses réglages. Un contact qui a sa propre sonnerie la garde.")
            else tr("Ajoute les sons à la liste d'Android et ouvre ses réglages. Les applis qui ont leur propre son (Telegram, WhatsApp…) le gardent.")
        )
    }
}

@Composable
private fun HiddenAppsRow(hiddenApps: List<Pair<String, String>>, onUnhide: (String) -> Unit) {
    var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    ActionRow(
        if (hiddenApps.isEmpty()) tr("Applis masquées : aucune") else tr("Applis masquées (%s)", hiddenApps.size),
        { if (hiddenApps.isNotEmpty()) expanded = !expanded }
    )
    if (expanded) {
        hiddenApps.sortedBy { it.second.lowercase() }.forEach { (pkg, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BbSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = label, color = BbTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(
                    text = tr("RÉAFFICHER"),
                    color = BbBlue,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier.clickable { onUnhide(pkg) }
                )
            }
        }
    }
}

@Composable
private fun MutedRow() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val muted = com.example.bb10launcher.data.HubExtras.muted.value
    val pinned = com.example.bb10launcher.data.HubExtras.pinned.value
    Hint(tr("Épinglées : %s · En sourdine : %s", pinned.size, muted.size))
    if (muted.isNotEmpty()) {
        ActionRow(tr("Réactiver les %s conversations en sourdine", muted.size), {
            com.example.bb10launcher.data.HubExtras.unmuteAll(context)
        })
    }
}

@Composable
private fun BackupRows() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var status by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            status = if (com.example.bb10launcher.data.HubExtras.exportTo(context, uri)) {
                tr("Réglages enregistrés ✓")
            } else {
                tr("Échec de l'enregistrement")
            }
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !com.example.bb10launcher.data.HubExtras.importFrom(context, uri)) {
            status = tr("Fichier illisible : rien n'a été changé")
        }
    }
    ActionRow(tr("Enregistrer les réglages dans un fichier"), {
        exportLauncher.launch("berryelite-reglages.json")
    })
    ActionRow(tr("Restaurer des réglages depuis un fichier"), {
        importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
    })
    Hint(status ?: tr("Pratique avant une réinstallation. Les widgets des favoris sont à reposer après."))
}

/** Ligne du menu principal des Options : titre + ce qu'on y trouve. */
@Composable
private fun MenuRow(title: String, summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = BbTextPrimary, fontSize = 14.sp)
            Text(text = summary, color = BbTextSecondary, fontSize = 11.sp, maxLines = 1)
        }
        Text(text = "›", color = BbTextSecondary, fontSize = 18.sp)
    }
}

/** Écran de verrouillage façon BB10 : l'interrupteur, puis l'autorisation Android s'il la faut. */
@Composable
private fun LockScreenRows(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var allowed by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(com.example.bb10launcher.LockOverlayService.isServiceEnabled(context))
    }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        allowed = com.example.bb10launcher.LockOverlayService.isServiceEnabled(context)
        onPauseOrDispose { }
    }
    SwitchRow(tr("Écran de verrouillage façon BB10"), enabled, onToggle)
    if (enabled && !allowed) {
        AccessibilityRow()
        Hint(tr("Dans la liste, ouvrez « %s » et activez-le.", context.getString(com.example.bb10launcher.R.string.lock_service_label)))
    } else {
        Hint(tr("Heure, date et non lus par-dessus le verrouillage Android, qui reste actif dessous."))
    }
}

/**
 * « Autoriser dans Accessibilité », précédé de l'explication que Google Play exige :
 * à quoi sert le service, et ce qu'il ne fait pas.
 */
@Composable
private fun AccessibilityRow() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var explain by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    ActionRow(tr("Autoriser dans Accessibilité"), { explain = true }, danger = true)
    if (!explain) return
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { explain = false },
        containerColor = com.example.bb10launcher.ui.theme.BbSurfaceElevated,
        titleContentColor = com.example.bb10launcher.ui.theme.BbTextPrimary,
        textContentColor = com.example.bb10launcher.ui.theme.BbTextSecondary,
        title = { Text(tr("Service d'accessibilité")) },
        text = {
            Text(
                tr("Berry Elite Launcher utilise le service d'accessibilité d'Android uniquement pour afficher son écran de verrouillage et son écran d'appel par-dessus les autres applis. Il ne lit pas le contenu de l'écran, n'agit pas dans les autres applis et n'envoie aucune donnée. Vous pouvez le désactiver à tout moment dans les réglages d'Accessibilité.")
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                explain = false
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }) { Text(tr("Continuer"), color = com.example.bb10launcher.ui.theme.BbBlue) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { explain = false }) {
                Text(tr("Annuler"), color = com.example.bb10launcher.ui.theme.BbTextSecondary)
            }
        }
    )
}

/** Écran d'appel : l'interrupteur, les autorisations Android, un aperçu et les messages rapides. */
@Composable
private fun CallScreenRows(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var service by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(LockOverlayService.isServiceEnabled(context))
    }
    var allowed by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(CallOverlay.hasAll(context))
    }
    var refused by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        service = LockOverlayService.isServiceEnabled(context)
        allowed = CallOverlay.hasAll(context)
        onPauseOrDispose { }
    }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) {
        allowed = CallOverlay.hasAll(context)
        refused = !allowed
    }
    SwitchRow(tr("Écran d'appel façon BB10"), enabled) { v ->
        onToggle(v)
        if (v && !allowed) ask.launch(CallOverlay.permissions(context))
    }
    Hint(tr("S'affiche quand le téléphone sonne. Glissez le rond à gauche pour décrocher, à droite pour refuser. Votre appli Téléphone continue de gérer l'appel."))
    if (!enabled) return
    if (!service) {
        AccessibilityRow()
        Hint(tr("Dans la liste, ouvrez « %s » et activez-le.", context.getString(com.example.bb10launcher.R.string.lock_service_label)))
    }
    if (!allowed) {
        ActionRow(tr("Autoriser téléphone, contacts et SMS"), {
            if (refused) {
                // Après deux refus, Android n'affiche plus la demande : il reste la fiche de l'appli
                context.startActivity(
                    android.content.Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", context.packageName, null)
                    )
                )
            } else {
                ask.launch(CallOverlay.permissions(context))
            }
        }, danger = true)
        Hint(tr("Téléphone : décrocher et refuser. Journal d'appels : connaître le numéro. Contacts : nom et photo. SMS : messages rapides. Rien ne quitte le téléphone, sauf le message que vous choisissez."))
    }
    if (service) ActionRow(tr("Voir un aperçu"), { LockOverlayService.previewCall() })
    Section(tr("MESSAGES RAPIDES"))
    val prefs = androidx.compose.runtime.remember {
        context.getSharedPreferences(com.example.bb10launcher.data.LauncherPrefs.PREFS_NAME, android.content.Context.MODE_PRIVATE)
    }
    CallOverlay.replyKeys.zip(CallOverlay.defaultReplies()).forEach { (key, default) ->
        var text by androidx.compose.runtime.remember(key) {
            androidx.compose.runtime.mutableStateOf(prefs.getString(key, null).orEmpty())
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(BbSurface)
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            if (text.isEmpty()) Text(text = default, color = BbTextSecondary, fontSize = 13.sp)
            androidx.compose.foundation.text.BasicTextField(
                value = text,
                onValueChange = {
                    text = it.take(300)
                    prefs.edit().putString(key, text).apply()
                },
                textStyle = androidx.compose.ui.text.TextStyle(color = BbTextPrimary, fontSize = 13.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(BbBlue),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    Hint(tr("Touchez un message pour écrire le vôtre. Vide : le message proposé. L'appel est refusé et le message part en SMS normal, selon votre forfait."))
}

/** État de l'accès aux notifications (avant : « Accès OK » dans l'en-tête du Hub). */
@Composable
private fun NotificationAccessRow() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val enabled = context.packageName in androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context)
    ActionRow(
        if (enabled) tr("Accès aux notifications : activé") else tr("Accès aux notifications : à activer"),
        {
            context.startActivity(
                android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        },
        danger = !enabled
    )
}

@Composable
private fun Section(title: String) {
    Text(
        text = title,
        color = BbBlue,
        fontSize = 10.sp,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp, start = 2.dp)
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        color = BbTextMuted,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .clickable { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = BbTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BbBlack,
                checkedTrackColor = BbBlue,
                uncheckedThumbColor = BbTextSecondary,
                uncheckedTrackColor = BbBorder,
                uncheckedBorderColor = BbTextSecondary
            )
        )
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit, danger: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (danger) BbHubRed else BbTextPrimary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Text(text = "›", color = BbTextSecondary, fontSize = 18.sp)
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    stacked: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = label, color = BbTextPrimary, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(8.dp))
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { i, opt -> ChoiceChip(opt, i == selected, Modifier.fillMaxWidth()) { onSelect(i) } }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { i, opt -> ChoiceChip(opt, i == selected, Modifier.weight(1f)) { onSelect(i) } }
            }
        }
    }
}

@Composable
private fun ChoiceChip(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (selected) BbBlue else BbBlack.copy(alpha = 0.4f))
            .border(0.5.dp, if (selected) BbBlue else BbBorder, RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) BbBlack else BbTextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
