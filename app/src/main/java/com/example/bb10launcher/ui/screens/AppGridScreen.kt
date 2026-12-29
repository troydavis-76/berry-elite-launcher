package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.tr
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.Brush
import com.example.bb10launcher.ui.components.bbPressEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bb10launcher.data.AppItem
import kotlinx.coroutines.launch
import com.example.bb10launcher.data.AppRepository
import com.example.bb10launcher.ui.components.BbKeyboardIcon
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbBorder
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbSurfaceElevated
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary

@Composable
fun AppGridScreen(
    apps: List<AppItem>,
    pinnedPackages: List<String>,
    shortcutsByPackage: Map<String, Char>,
    unreadByPackage: Map<String, Int>,
    onLaunch: (String) -> Unit,
    onTogglePinFrame: (String) -> Unit,
    onAssignShortcutForApp: (AppItem) -> Unit,
    onHideApp: (String) -> Unit,
    onOpenKeyboardSettings: () -> Unit,
    onFilterFocusChanged: (Boolean) -> Unit = {},
    columns: Int = 4,
    tileDp: Int = 52,
    foldersEnabled: Boolean = false,
    folders: Map<String, List<String>> = emptyMap(),
    onMoveToFolder: (String, String) -> Unit = { _, _ -> },
    onRemoveFromFolder: (String) -> Unit = {},
    /** Style BB10 : pages de 4 rangées ; reçoit la page, le nombre de pages et l'action pour changer de page. */
    pagedDock: (@Composable (page: Int, count: Int, goTo: (Int) -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    var openFolder by remember { mutableStateOf<String?>(null) }
    var folderPickerFor by remember { mutableStateOf<AppItem?>(null) }
    val appsByPkg = remember(apps) { apps.associateBy { it.packageName } }
    val folderOf = remember(folders) {
        folders.flatMap { (name, pkgs) -> pkgs.map { it to name } }.toMap()
    }
    val showFolders = foldersEnabled && folders.isNotEmpty()
    var query by remember { mutableStateOf("") }
    var selectedAppForMenu by remember { mutableStateOf<AppItem?>(null) }

    val filteredApps = remember(query, apps) {
        if (query.isBlank()) {
            apps
        } else {
            apps.filter { it.label.contains(query, ignoreCase = true) }
        }
    }

    if (pagedDock != null) {
        val shownFolders = if (showFolders) {
            folders.mapNotNull { (name, pkgs) ->
                pkgs.mapNotNull { appsByPkg[it] }.takeIf { it.isNotEmpty() }?.let { name to it }
            }
        } else {
            emptyList()
        }
        val cells: List<Any> = shownFolders + if (showFolders) apps.filterNot { it.packageName in folderOf } else apps
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Écran large (tablette, pliable ouvert, paysage) : plus de colonnes que le réglage, tuiles d'environ 96 dp.
        val pageColumns = maxOf(columns, ((maxWidth - 28.dp) / 96.dp).toInt())
        // Écran presque carré (Titan) : 4 rangées. Écran allongé : autant de rangées que la hauteur permet,
        // pour garder des tuiles à peu près carrées au lieu de les étirer. Paysage : 2 rangées minimum.
        val pageRows = remember(maxWidth, maxHeight, pageColumns) {
            val tileWidth = (maxWidth - 28.dp - 8.dp * (pageColumns - 1)) / pageColumns
            val gridHeight = maxHeight - Bb10TilePagerReserve
            val minRows = if (maxHeight >= maxWidth * 0.8f) PAGE_ROWS else 2
            ((gridHeight + 8.dp) / (tileWidth * 1.15f + 8.dp)).toInt().coerceIn(minRows, PAGE_ROWS_MAX)
        }
        val pages = cells.chunked(pageColumns * pageRows)
        val pagerState = androidx.compose.foundation.pager.rememberPagerState { pages.size.coerceAtLeast(1) }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        Column(modifier = Modifier.fillMaxSize()) {
            androidx.compose.foundation.pager.HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val rows = pages.getOrNull(page).orEmpty().chunked(pageColumns)
                    repeat(pageRows) { r ->
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(pageColumns) { c ->
                                Box(modifier = Modifier.weight(1f)) {
                                    when (val cell = rows.getOrNull(r)?.getOrNull(c)) {
                                        is AppItem -> Bb10Tile(
                                            label = cell.label,
                                            icons = listOf(cell),
                                            shortcutKey = shortcutsByPackage[cell.packageName],
                                            unread = unreadByPackage[cell.packageName] ?: 0,
                                            onClick = { onLaunch(cell.packageName) },
                                            onLongClick = { selectedAppForMenu = cell }
                                        )
                                        is Pair<*, *> -> {
                                            val name = cell.first as String
                                            val inside = folders[name].orEmpty().mapNotNull { appsByPkg[it] }
                                            Bb10Tile(
                                                label = name,
                                                icons = inside,
                                                shortcutKey = null,
                                                unread = inside.sumOf { unreadByPackage[it.packageName] ?: 0 },
                                                isFolder = true,
                                                onClick = { openFolder = name },
                                                onLongClick = null
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            pagedDock(pagerState.currentPage, pages.size.coerceAtLeast(1)) { target ->
                scope.launch { pagerState.animateScrollToPage(target) }
            }
        }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = tr("Filtrer (%s apps)...", apps.size),
                            color = BbTextSecondary,
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(3.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BbBlue,
                        unfocusedBorderColor = BbBorder,
                        focusedTextColor = BbTextPrimary,
                        unfocusedTextColor = BbTextPrimary,
                        focusedContainerColor = BbSurface,
                        unfocusedContainerColor = BbSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onFilterFocusChanged(it.isFocused) }
                )

                Surface(
                    color = BbSurfaceElevated,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .border(1.dp, BbBorder, RoundedCornerShape(3.dp))
                        .clickable(onClick = onOpenKeyboardSettings)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BbKeyboardIcon(color = BbBlue, size = 20.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "QWERTY",
                            color = BbTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (showFolders && query.isBlank()) {
                    folders.forEach { (name, pkgs) ->
                        val folderApps = pkgs.mapNotNull { appsByPkg[it] }
                        if (folderApps.isNotEmpty()) {
                            item(key = "folder_$name") {
                                FolderCell(
                                    name = name,
                                    apps = folderApps,
                                    unread = folderApps.sumOf { unreadByPackage[it.packageName] ?: 0 },
                                    tileDp = tileDp,
                                    onClick = { openFolder = name }
                                )
                            }
                        }
                    }
                }
                val gridApps = if (showFolders && query.isBlank()) {
                    filteredApps.filterNot { it.packageName in folderOf }
                } else {
                    filteredApps
                }
                items(gridApps, key = { it.packageName }) { app ->
                    val shortcutKey = shortcutsByPackage[app.packageName]
                    val unreadCount = unreadByPackage[app.packageName] ?: 0
                    AppGridCell(
                        app = app,
                        shortcutKey = shortcutKey,
                        unreadCount = unreadCount,
                        onClick = { onLaunch(app.packageName) },
                        onLongClick = { selectedAppForMenu = app },
                        tileDp = tileDp
                    )
                }
            }
        }
    }

    selectedAppForMenu?.let { app ->
        val isPinned = pinnedPackages.contains(app.packageName)
        val assignedKey = shortcutsByPackage[app.packageName]
        AlertDialog(
            onDismissRequest = { selectedAppForMenu = null },
            containerColor = BbSurfaceElevated,
            titleContentColor = BbTextPrimary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        bitmap = app.iconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = app.label,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MenuActionRow(tr("Ouvrir")) {
                        selectedAppForMenu = null
                        onLaunch(app.packageName)
                    }
                    MenuActionRow(
                        if (isPinned) tr("Retirer des favoris") else tr("Ajouter aux favoris")
                    ) {
                        selectedAppForMenu = null
                        onTogglePinFrame(app.packageName)
                    }
                    // Les raccourcis par lettre ne servent qu'avec un clavier physique
                    if (com.example.bb10launcher.ui.components.hasHardwareKeyboard()) {
                        MenuActionRow(
                            if (assignedKey != null) {
                                tr("Raccourci QWERTY (actuel : [%s])", assignedKey)
                            } else {
                                tr("Assigner une touche QWERTY")
                            }
                        ) {
                            selectedAppForMenu = null
                            onAssignShortcutForApp(app)
                        }
                    }
                    if (foldersEnabled) {
                        val current = folderOf[app.packageName]
                        MenuActionRow(
                            if (current != null) tr("Changer de dossier (actuel : %s)", current) else tr("Mettre dans un dossier…")
                        ) {
                            selectedAppForMenu = null
                            folderPickerFor = app
                        }
                        if (current != null) {
                            MenuActionRow(tr("Sortir du dossier")) {
                                selectedAppForMenu = null
                                onRemoveFromFolder(app.packageName)
                            }
                        }
                    }
                    MenuActionRow(tr("Masquer de la grille")) {
                        selectedAppForMenu = null
                        onHideApp(app.packageName)
                    }
                    MenuActionRow(tr("Informations sur l'application")) {
                        selectedAppForMenu = null
                        AppRepository.openAppInfo(context, app.packageName)
                    }
                    MenuActionRow(tr("Désinstaller"), textColor = BbHubRed) {
                        selectedAppForMenu = null
                        AppRepository.uninstallApp(context, app.packageName)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAppForMenu = null }) {
                    Text(tr("Fermer"), color = BbBlue)
                }
            }
        )
    }

    openFolder?.let { name ->
        val folderApps = folders[name].orEmpty().mapNotNull { appsByPkg[it] }
        if (folderApps.isEmpty()) {
            openFolder = null
        } else {
            AlertDialog(
                onDismissRequest = { openFolder = null },
                containerColor = BbSurfaceElevated,
                title = { Text(text = name, color = BbTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Light) },
                text = {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = 380.dp)
                    ) {
                        items(folderApps, key = { it.packageName }) { app ->
                            AppGridCell(
                                app = app,
                                shortcutKey = shortcutsByPackage[app.packageName],
                                unreadCount = unreadByPackage[app.packageName] ?: 0,
                                onClick = {
                                    openFolder = null
                                    onLaunch(app.packageName)
                                },
                                onLongClick = {
                                    openFolder = null
                                    selectedAppForMenu = app
                                },
                                tileDp = tileDp
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { openFolder = null }) { Text(tr("Fermer"), color = BbBlue) }
                }
            )
        }
    }

    folderPickerFor?.let { app ->
        var newName by remember(app.packageName) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { folderPickerFor = null },
            containerColor = BbSurfaceElevated,
            title = { Text(text = tr("Dossier pour %s", app.label), color = BbTextPrimary, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    folders.keys.forEach { name ->
                        MenuActionRow(name) {
                            folderPickerFor = null
                            onMoveToFolder(app.packageName, name)
                        }
                    }
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(24) },
                        placeholder = { Text(tr("Nouveau dossier (ex. Jeux)"), color = BbTextSecondary, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(3.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BbBlue,
                            unfocusedBorderColor = BbBorder,
                            focusedTextColor = BbTextPrimary,
                            unfocusedTextColor = BbTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onMoveToFolder(app.packageName, newName.trim())
                            folderPickerFor = null
                        }
                    }
                ) { Text(tr("Créer"), color = BbBlue) }
            },
            dismissButton = {
                TextButton(onClick = { folderPickerFor = null }) { Text(tr("Annuler##dialogue"), color = BbTextSecondary) }
            }
        )
    }
}

private const val PAGE_ROWS = 4

/** Plafond de rangées sur un écran très allongé. */
private const val PAGE_ROWS_MAX = 7

/** Hauteur prise sous la grille (dock des pages) et marges verticales de la page. */
private val Bb10TilePagerReserve = com.example.bb10launcher.ui.components.Bb10DockHeight + 12.dp

/** Tuile translucide : icône et nom dedans. Un dossier montre ses 4 premières applis. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bb10Tile(
    label: String,
    icons: List<AppItem>,
    shortcutKey: Char?,
    unread: Int,
    isFolder: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .bbPressEffect(interaction)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = if (isFolder) 0.22f else 0.13f))
            .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            if (isFolder) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    icons.take(4).chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            row.forEach { Image(it.iconBitmap, contentDescription = null, modifier = Modifier.size(27.dp)) }
                        }
                    }
                }
            } else {
                // 58 dp, réduit seulement si la tuile est trop étroite (petit écran, beaucoup de colonnes)
                androidx.compose.foundation.layout.BoxWithConstraints(contentAlignment = Alignment.Center) {
                    val iconSize = minOf(58.dp, maxWidth - 8.dp)
                    icons.firstOrNull()?.let { Image(it.iconBitmap, contentDescription = null, modifier = Modifier.size(iconSize)) }
                }
            }
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 5f)
                )
            )
        }
        if (shortcutKey != null) {
            Text(
                text = "$shortcutKey",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 7.dp, top = 2.dp)
            )
        }
        if (unread > 0) {
            Text(
                text = if (unread > 99) "99+" else "$unread",
                color = Color.White,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(BbHubRed)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderCell(
    name: String,
    apps: List<AppItem>,
    unread: Int,
    tileDp: Int,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .bbPressEffect(interaction)
            .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(tileDp.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Brush.verticalGradient(listOf(BbSurfaceElevated, BbSurface)))
                .border(0.5.dp, BbBlue.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                .padding(4.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                apps.take(4).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        row.forEach { app ->
                            Image(
                                bitmap = app.iconBitmap,
                                contentDescription = app.label,
                                modifier = Modifier.size(((tileDp - 10) / 2).dp)
                            )
                        }
                    }
                }
            }
            if (unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(BbHubRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unread > 9) "+" else unread.toString(),
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            color = BbBlue,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridCell(
    app: AppItem,
    shortcutKey: Char?,
    unreadCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    tileDp: Int = 52
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .bbPressEffect(interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 2.dp)
    ) {
        // Tuile sombre carrée qui porte l'icône
        Box(
            modifier = Modifier
                .size(tileDp.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(listOf(BbSurfaceElevated, BbSurface))
                )
                .border(0.5.dp, BbBorder, RoundedCornerShape(3.dp))
        ) {
            Image(
                bitmap = app.iconBitmap,
                contentDescription = app.label,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .align(Alignment.Center)
            )

            if (shortcutKey != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(BbBlack.copy(alpha = 0.85f))
                        .border(0.5.dp, BbBlue.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = shortcutKey.toString(),
                        color = BbBlue,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(BbHubRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unreadCount > 9) "+" else unreadCount.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = app.label,
            color = BbTextSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MenuActionRow(
    label: String,
    textColor: Color = BbTextPrimary,
    onClick: () -> Unit
) {
    Surface(
        color = BbSurface,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
