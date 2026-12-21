package com.example.bb10launcher.ui.components

import com.example.bb10launcher.tr
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bb10launcher.ui.theme.BbGreen
import com.example.bb10launcher.ui.theme.BbHubRed
import com.example.bb10launcher.ui.theme.BbTextSecondary

/** Niveau de batterie discret pour Home (la barre d'état étant cachée). */
@Composable
fun BatteryBadge(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var level by remember { mutableStateOf<Int?>(null) }
    var charging by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        fun read(intent: Intent?) {
            intent ?: return
            val raw = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (raw >= 0 && scale > 0) level = raw * 100 / scale
            charging = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) = read(intent)
        }
        read(context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }
    val value = level ?: return
    val color = when {
        charging -> BbGreen
        value <= 15 -> BbHubRed
        else -> BbTextSecondary
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(text = if (charging) tr("En charge  %s %", value) else "$value %", color = color, fontSize = 12.sp)
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(width = 22.dp, height = 11.dp)
                .border(1.dp, color, RoundedCornerShape(2.dp))
                .padding(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(value.coerceIn(4, 100) / 100f)
                    .background(color)
            )
        }
        Box(modifier = Modifier.width(2.dp).height(5.dp).background(color))
    }
}
