package com.habitflow.app.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight subtle completion chime using Android system ToneGenerator without bundled audio blobs.
 */
object HabitSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playCompletionChime(context: Context, isCelebration: Boolean = false) {
        scope.launch {
            runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (am?.ringerMode == AudioManager.RINGER_MODE_SILENT) return@runCatching
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 48)
                try {
                    tone.startTone(
                        if (isCelebration) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP,
                        110
                    )
                    delay(140L)
                } finally {
                    tone.release()
                }
            }
        }
    }
}
