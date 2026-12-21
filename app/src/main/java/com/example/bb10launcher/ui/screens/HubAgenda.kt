package com.example.bb10launcher.ui.screens

import com.example.bb10launcher.Lang
import com.example.bb10launcher.tr
import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.bb10launcher.ui.theme.BbBlue
import com.example.bb10launcher.ui.theme.BbSurface
import com.example.bb10launcher.ui.theme.BbTextMuted
import com.example.bb10launcher.ui.theme.BbTextPrimary
import com.example.bb10launcher.ui.theme.BbTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

internal data class AgendaEvent(val id: Long, val title: String, val begin: Long, val allDay: Boolean)

/** Bandeau « AUJOURD'HUI » en haut du Hub : les rendez-vous du jour (agenda Android). */
@Composable
fun HubAgendaStrip(accent: androidx.compose.ui.graphics.Color = BbBlue) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(hasCalendarPermission(context)) }
    var tick by remember { mutableIntStateOf(0) }
    var events by remember { mutableStateOf<List<AgendaEvent>>(emptyList()) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        tick++
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = hasCalendarPermission(context)
                tick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(granted, tick) {
        if (granted) events = withContext(Dispatchers.IO) { loadToday(context) }
    }

    // Rien de prévu : pas de bandeau vide
    if (granted && events.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(BbSurface)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(text = tr("AUJOURD'HUI"), color = accent, fontSize = 9.sp, letterSpacing = 1.5.sp)
        Spacer(modifier = Modifier.height(3.dp))
        when {
            !granted -> Text(
                text = tr("Touchez pour afficher votre agenda du jour"),
                color = BbTextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.clickable { askPermission.launch(Manifest.permission.READ_CALENDAR) }
            )
            else -> {
                val fmt = remember { Lang.dateFormat("HH:mm") }
                events.take(3).forEach { ev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openEvent(context, ev.id) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(62.dp)) {
                            Text(
                                text = if (ev.allDay) tr("Journée") else fmt.format(ev.begin),
                                color = BbTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = ev.title,
                            color = BbTextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (events.size > 3) {
                    Text(text = tr("+ %s autres", events.size - 3), color = BbTextMuted, fontSize = 10.sp)
                }
            }
        }
    }
}

internal fun hasCalendarPermission(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

internal fun loadToday(context: Context): List<AgendaEvent> = try {
    val start = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
        ContentUris.appendId(it, start.timeInMillis)
        ContentUris.appendId(it, end.timeInMillis)
    }.build()
    val out = mutableListOf<AgendaEvent>()
    context.contentResolver.query(
        uri,
        arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY
        ),
        "${CalendarContract.Instances.VISIBLE} = 1",
        null,
        "${CalendarContract.Instances.ALL_DAY} DESC, ${CalendarContract.Instances.BEGIN} ASC"
    )?.use { c ->
        while (c.moveToNext()) {
            out += AgendaEvent(
                id = c.getLong(0),
                title = c.getString(1)?.takeIf { it.isNotBlank() } ?: tr("(sans titre)"),
                begin = c.getLong(2),
                allDay = c.getInt(3) == 1
            )
        }
    }
    // Les rendez-vous déjà passés depuis plus d'une heure ne sont plus utiles
    val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
    out.filter { it.allDay || it.begin >= cutoff }
} catch (_: Exception) {
    emptyList()
}

private fun openEvent(context: Context, id: Long) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
    }
}
