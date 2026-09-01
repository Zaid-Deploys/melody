package com.aura.core.common

import com.aura.domain.model.LrcLine

object LrcParser {

    private val lrcPattern = Regex("""\[(\d{2}):(\d{2})(?:\.(\d{2,3}))?](.*)""")

    fun parse(rawLrc: String): List<LrcLine> {
        if (rawLrc.isBlank()) return emptyList()

        val lines = mutableListOf<LrcLine>()

        rawLrc.lines().forEach { line ->
            val match = lrcPattern.find(line.trim())
            if (match != null) {
                val (minutes, seconds, millisStr, text) = match.destructured

                val minsMs = minutes.toLongOrNull()?.times(60_000L) ?: 0L
                val secsMs = seconds.toLongOrNull()?.times(1_000L) ?: 0L

                val millis = when {
                    millisStr.isEmpty() -> 0L
                    millisStr.length == 2 -> millisStr.toLongOrNull()?.times(10L) ?: 0L
                    else -> millisStr.toLongOrNull() ?: 0L
                }

                val timestamp = minsMs + secsMs + millis
                val content = text.trim()

                if (content.isNotEmpty()) {
                    lines.add(LrcLine(timestampMs = timestamp, text = content))
                }
            }
        }

        return lines.sortedBy { it.timestampMs }
    }
}
