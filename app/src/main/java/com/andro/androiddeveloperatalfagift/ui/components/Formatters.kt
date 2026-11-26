package com.andro.androiddeveloperatalfagift.ui.components

import java.text.NumberFormat
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    /** Null when TMDB has no votes yet (it reports 0.0), so the UI can say so instead of showing "0.0". */
    fun rating(value: Double): String? = if (value <= 0.0) null else String.format(Locale.US, "%.1f", value)

    fun runtime(minutes: Int?): String? = minutes?.let {
        val h = it / 60
        val m = it % 60
        if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    fun count(value: Int): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

    fun reviewDate(iso: String?): String? = iso?.let {
        runCatching { OffsetDateTime.parse(it).format(dayMonthYear) }.getOrNull()
    }

    fun releaseDate(iso: String?): String? = iso?.let {
        runCatching { LocalDate.parse(it).format(dayMonthYear) }.getOrNull()
    }
}
