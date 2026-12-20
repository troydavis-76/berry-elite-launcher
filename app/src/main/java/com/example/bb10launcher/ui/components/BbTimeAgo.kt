package com.example.bb10launcher.ui.components

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** « À l'instant », « Il y a 5 min »… qui se met à jour tout seul tant que le texte est affiché. */
@Composable
fun rememberTimeAgo(timestamp: Long): String {
    var now by remember(timestamp) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timestamp) {
        while (true) {
            delay(30_000L)
            now = System.currentTimeMillis()
        }
    }
    return remember(timestamp, now) {
        if (now - timestamp < DateUtils.MINUTE_IN_MILLIS) {
            "À l'instant"
        } else {
            DateUtils.getRelativeTimeSpanString(
                timestamp,
                now,
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            ).toString()
        }
    }
}
