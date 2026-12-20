package com.example.bb10launcher

import android.content.ContentValues
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RawRes

/** Sons originaux du launcher (synthèse maison, aucun échantillon repris d'ailleurs). */
internal object LauncherSounds {
    enum class Notif(val label: String, val fileName: String, @param:RawRes val res: Int) {
        PERLE("Perle", "Berry Elite Perle", R.raw.berry_perle),
        GOUTTE("Goutte", "Berry Elite Goutte", R.raw.berry_goutte),
        DUO("Duo", "Berry Elite Duo", R.raw.berry_duo)
    }

    /** Faux si le téléphone est en silencieux ou en vibreur : rien n'est joué. */
    fun canPlay(context: Context): Boolean =
        context.getSystemService(AudioManager::class.java)?.ringerMode == AudioManager.RINGER_MODE_NORMAL

    fun playUnlock(context: Context) = play(context, R.raw.berry_unlock, AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)

    fun preview(context: Context, sound: Notif) = play(context, sound.res, AudioAttributes.USAGE_NOTIFICATION)

    private fun play(context: Context, @RawRes res: Int, usage: Int): Boolean {
        if (!canPlay(context)) return false
        return try {
            val attributes = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val player = MediaPlayer.create(context, res, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE) ?: return false
            player.setOnCompletionListener { it.release() }
            player.setOnErrorListener { p, _, _ -> p.release(); true }
            player.start()
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Copie les sons dans la liste de sonneries d'Android (sans permission, une seule fois). À appeler hors du fil principal. */
    fun addToPhone(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            Notif.entries.all { addOne(context, it) }
        } catch (_: Exception) {
            false
        }
    }

    private fun addOne(context: Context, sound: Notif): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val exists = resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
            arrayOf("${sound.fileName}.wav"),
            null
        )?.use { it.count > 0 } == true
        if (exists) return true
        val uri = resolver.insert(collection, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "${sound.fileName}.wav")
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/x-wav")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_NOTIFICATIONS)
            put(MediaStore.MediaColumns.TITLE, sound.fileName)
            put(MediaStore.Audio.AudioColumns.IS_NOTIFICATION, 1)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }) ?: return false
        try {
            val target = resolver.openOutputStream(uri) ?: throw java.io.IOException("openOutputStream")
            target.use { out -> context.resources.openRawResource(sound.res).use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            return true
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }
}
