package com.kikebodi.cyclemonitor.presentation.components

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kikebodi.cyclemonitor.R
import com.kikebodi.cyclemonitor.domain.cycle.CycleLength
import com.kikebodi.cyclemonitor.domain.cycle.CycleLengthSource
import com.kikebodi.cyclemonitor.domain.cycle.CyclePhase
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.ZoneOffset
import java.util.Formatter
import java.util.Locale

/** Locale-aware date text, e.g. "14 Dec" or "Dec 14" depending on the device language. */
object DateText {
    private fun format(date: LocalDate, skeleton: String): String {
        val locale = Locale.getDefault()
        return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
            .format(date)
    }

    fun short(date: LocalDate) = format(date, "dMMM")
    fun long(date: LocalDate) = format(date, "EEEdMMMyyyy")
    fun headline(date: LocalDate) = format(date, "EEEEdMMMM")

    /** Compact localized range such as "Dec 11 – 16". Formatted in UTC so the days cannot shift. */
    @Composable
    fun range(start: LocalDate, end: LocalDate): String {
        val context = LocalContext.current
        val locale = LocalConfiguration.current.locales[0]
        fun noonUtc(d: LocalDate) = d.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        return DateUtils.formatDateRange(
            context,
            Formatter(StringBuilder(), locale),
            noonUtc(start),
            noonUtc(end),
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_YEAR or DateUtils.FORMAT_ABBREV_MONTH,
            "UTC",
        ).toString()
    }
}

@Composable
fun relativeDays(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date).toInt()
    return when {
        days == 0 -> stringResource(R.string.relative_today)
        days == 1 -> stringResource(R.string.relative_tomorrow)
        days == -1 -> stringResource(R.string.relative_yesterday)
        days > 0 -> pluralStringResource(R.plurals.in_days, days, days)
        else -> pluralStringResource(R.plurals.days_ago, -days, -days)
    }
}

@StringRes
fun CyclePhase.labelRes(): Int = when (this) {
    CyclePhase.MENSTRUATION -> R.string.phase_menstruation
    CyclePhase.FOLLICULAR -> R.string.phase_follicular
    CyclePhase.FERTILE -> R.string.phase_fertile
    CyclePhase.OVULATION -> R.string.phase_ovulation
    CyclePhase.LUTEAL -> R.string.phase_luteal
}

@Composable
fun cycleLengthSourceText(length: CycleLength): String = when (length.source) {
    CycleLengthSource.DEFAULT -> stringResource(R.string.length_default)
    CycleLengthSource.MEASURED -> stringResource(R.string.length_measured)
    CycleLengthSource.AVERAGE ->
        pluralStringResource(R.plurals.length_average, length.measuredCycles, length.measuredCycles)
}

/** Lower-case and strip accents so "maria" finds "María". */
fun String.searchKey(): String =
    java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
        .trim()
