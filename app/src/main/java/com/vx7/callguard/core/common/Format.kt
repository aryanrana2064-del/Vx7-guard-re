package com.vx7.callguard.core.common

import java.text.DateFormat
import java.util.Date
import java.util.Locale

object Format {
    fun dateTime(millis: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))

    fun time(millis: Long): String = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(millis))

    fun duration(millis: Long): String {
        val s = millis / 1000
        return if (s >= 3600) String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
        else String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
    }

    fun label(value: String): String = value.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}
