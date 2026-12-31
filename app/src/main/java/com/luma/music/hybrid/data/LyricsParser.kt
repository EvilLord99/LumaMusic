package com.luma.music.hybrid.data

import com.luma.music.hybrid.model.LyricLine
import com.luma.music.hybrid.model.LyricWord

/**
 * Lightweight parser supporting word-level enhanced LRC (`[00:12.50]<00:12.50>word ...`)
 * and plain synced LRC lines (`[00:12.50]Line of lyrics`).
 */
object LyricsParser {
    private val lineTimestampRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
    private val wordTimestampRegex = Regex("""<(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?>\s*([^<]+)""")

    fun parseLrc(raw: String, fallbackDurationMs: Long = 220_000L): List<LyricLine> {
        val rawLines = raw.lines()
            .mapNotNull { line ->
                val match = lineTimestampRegex.matchEntire(line.trim()) ?: return@mapNotNull null
                val ms = toMs(match.groupValues[1], match.groupValues[2], match.groupValues[3])
                ms to match.groupValues[4].trim()
            }
            .sortedBy { it.first }

        if (rawLines.isEmpty()) return emptyList()

        return rawLines.mapIndexed { index, (startMs, body) ->
            val endMs = rawLines.getOrNull(index + 1)?.first ?: fallbackDurationMs
            val wordMatches = wordTimestampRegex.findAll(body).toList()
            val words = if (wordMatches.isNotEmpty()) {
                wordMatches.mapIndexed { wIdx, m ->
                    val wStart = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3])
                    val nextStart = wordMatches.getOrNull(wIdx + 1)?.let {
                        toMs(it.groupValues[1], it.groupValues[2], it.groupValues[3])
                    } ?: endMs
                    LyricWord(
                        text = m.groupValues[4].trim(),
                        startMs = wStart,
                        endMs = nextStart.coerceAtLeast(wStart + 120L)
                    )
                }.filter { it.text.isNotEmpty() }
            } else {
                distributeWordsEvenly(body, startMs, endMs)
            }
            LyricLine(startMs = startMs, endMs = endMs, words = words)
        }
    }

    fun distributeWordsEvenly(
        sentence: String,
        startMs: Long,
        endMs: Long
    ): List<LyricWord> {
        val tokens = sentence.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val span = (endMs - startMs).coerceAtLeast(tokens.size * 250L)
        val step = span / tokens.size
        return tokens.mapIndexed { i, token ->
            val wStart = startMs + i * step
            val wEnd = if (i == tokens.lastIndex) endMs else wStart + step
            LyricWord(token, wStart, wEnd)
        }
    }

    private fun toMs(min: String, sec: String, frac: String): Long {
        val m = min.toLongOrNull() ?: 0L
        val s = sec.toLongOrNull() ?: 0L
        val f = when (frac.length) {
            0 -> 0L
            1 -> (frac.toLongOrNull() ?: 0L) * 100L
            2 -> (frac.toLongOrNull() ?: 0L) * 10L
            else -> frac.take(3).toLongOrNull() ?: 0L
        }
        return (m * 60_000L) + (s * 1_000L) + f
    }
}
