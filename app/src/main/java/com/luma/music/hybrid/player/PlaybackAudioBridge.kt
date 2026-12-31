package com.luma.music.hybrid.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

/**
 * Shared singleton bridge so LumaPlaybackService attaches native Equalizer & BassBoost
 * to its single ExoPlayer audio session, while PlayerViewModel drives changes live.
 */
object PlaybackAudioBridge {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var pendingBandsDb: List<Int> = listOf(0, 0, 0, 0, 0)
    private var pendingBassPercent: Int = 0
    private var attachedSessionId: Int = 0

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
            bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
            applyBandsDb(pendingBandsDb)
            applyBassStrength(pendingBassPercent)
        }
    }

    fun applyBandsDb(bandsDb: List<Int>) {
        pendingBandsDb = bandsDb
        val eq = equalizer ?: return
        runCatching {
            val count = eq.numberOfBands.toInt()
            val minMb = eq.bandLevelRange[0].toInt()
            val maxMb = eq.bandLevelRange[1].toInt()
            for (i in 0 until minOf(count, bandsDb.size)) {
                val targetMb = (bandsDb[i] * 100).coerceIn(minMb, maxMb)
                eq.setBandLevel(i.toShort(), targetMb.toShort())
            }
        }
    }

    fun applyBassStrength(percent: Int) {
        pendingBassPercent = percent.coerceIn(0, 100)
        val bb = bassBoost ?: return
        runCatching {
            bb.setStrength((pendingBassPercent * 10).toShort())
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        attachedSessionId = 0
    }
}
