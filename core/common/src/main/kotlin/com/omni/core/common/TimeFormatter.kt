package com.omni.core.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatter {

    private val DATE_TIME_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.ENGLISH)
    private val TIME_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ENGLISH)

    fun formatTimestamp(epochMs: Long): String {
        require(epochMs > 0L) { "epochMs must be positive, was $epochMs" }
        return DATE_TIME_FORMAT.format(
            Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
        )
    }

    fun formatTime(epochMs: Long): String {
        require(epochMs > 0L) { "epochMs must be positive, was $epochMs" }
        return TIME_FORMAT.format(
            Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
        )
    }
}
