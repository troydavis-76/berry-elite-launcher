package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.tr
import com.example.bb10launcher.ui.components.cutoutSafe
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bb10launcher.HubItem
import com.example.bb10launcher.HubStore
import com.example.bb10launcher.data.AppItem
import com.example.bb10launcher.data.AppRepository
import com.example.bb10launcher.ui.components.BbPhoneIcon
import com.example.bb10launcher.ui.components.BbSearchIcon
import com.example.bb10launcher.ui.theme.BbBlack
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbBorder
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbSurfaceElevated
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary

@Composable
fun UniversalSearchOverlay(
    query: String,
    onQueryChange: (String) -> Unit,
    apps: List<AppItem>,
    hubItems: List<HubItem>,
    onLaunchApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val matchingApps = remember(query, apps) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            apps.take(8)
        } else {
            val startsWith = apps.filter { it.label.startsWith(trimmed, ignoreCase = true) }
            val contains = apps.filter {
                !it.label.startsWith(trimmed, ignoreCase = true) &&
                    it.label.contains(trimmed, ignoreCase = true)
            }
            (startsWith + contains).take(12)
        }
    }

    val matchingHub = remember(query, hubItems) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            hubItems.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.text.contains(trimmed, ignoreCase = true) ||
                    it.appLabel.contains(trimmed, ignoreCase = true)
            }.take(6)
        }
    }

    val isPhoneQuery = remember(query) {
        val cleaned = query.trim()
        cleaned.length >= 2 && cleaned.all { it.isDigit() || it in "+#* -()" }
    }

    fun launchBestMatch() {
        val firstApp = matchingApps.firstOrNull()
        if (firstApp != null) {
            onDismiss()
            onLaunchApp(firstApp.packageName)
        } else if (isPhoneQuery) {
            onDismiss()
            AppRepository.launchDialer(context, query.trim())
        } else if (query.isNotBlank()) {
            onDismiss()
            AppRepository.launchWebSearch(context, query.trim())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BbBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().cutoutSafe(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = TextFieldValue(
                        text = query,
                        selection = TextRange(query.length)
                    ),
                    onValueChange = { onQueryChange(it.text) },
                    placeholder = {
                        Text(
                            text = tr("Recherche BB10 (Just Type)..."),
                            color = BbTextSecondary,
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { launchBestMatch() }),
                    shape = RoundedCornerShape(10.dp),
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
                        .focusRequester(focusRequester)
                )
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(onClick = onDismiss) {
                    Text(tr("Annuler##dialogue"), color = BbBlue, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (com.example.bb10launcher.ui.components.hasHardwareKeyboard()) {
                    tr("Entrée = lancer le 1er résultat · Échap = fermer")
                } else {
                    tr("La touche Rechercher du clavier lance le 1er résultat")
                },
                color = BbTextMuted,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (matchingApps.isNotEmpty()) {
                    item(key = "header_apps") {
                        Text(
                            text = tr("APPLICATIONS"),
                            color = BbBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    items(matchingApps, key = { "app_${it.packageName}" }) { app ->
                        val isFirst = app == matchingApps.firstOrNull() && query.isNotBlank()
                        Surface(
                            color = if (isFirst) BbSurfaceElevated else BbSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (isFirst) BbBlue.copy(alpha = 0.6f) else BbBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onDismiss()
                                    onLaunchApp(app.packageName)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    bitmap = app.iconBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = app.label,
                                    color = BbTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isFirst) {
                                    Text(
                                        text = tr("↵ Entrée"),
                                        color = BbBlue,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (matchingHub.isNotEmpty()) {
                    item(key = "header_hub") {
                        Text(
                            text = "TITAN ELITE HUB",
                            color = BbBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(matchingHub, key = { "hub_${it.key}" }) { item ->
                        Surface(
                            color = BbSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BbBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    HubStore.markRead(item.key)
                                    onDismiss()
                                    openHubItem(context, item, onLaunchApp)
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = item.appLabel,
                                    color = BbBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.title,
                                    color = BbTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.text.isNotEmpty()) {
                                    Text(
                                        text = item.text,
                                        color = BbTextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (query.isNotBlank()) {
                    item(key = "header_actions") {
                        Text(
                            text = tr("ACTIONS RAPIDES"),
                            color = BbBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    if (isPhoneQuery) {
                        item(key = "action_dial") {
                            Surface(
                                color = BbSurface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BbBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onDismiss()
                                        AppRepository.launchDialer(context, query.trim())
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BbPhoneIcon(color = BbBlue, size = 18.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = tr("Composer %s", query.trim()),
                                        color = BbTextPrimary,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                    item(key = "action_web") {
                        Surface(
                            color = BbSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BbBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    onDismiss()
                                    AppRepository.launchWebSearch(context, query.trim())
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BbSearchIcon(color = BbBlue, size = 18.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = tr("Rechercher « %s » sur le Web", query.trim()),
                                    color = BbTextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
