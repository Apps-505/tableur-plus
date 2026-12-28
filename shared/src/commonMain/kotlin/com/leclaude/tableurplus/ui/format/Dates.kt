package com.leclaude.tableurplus.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.date_day
import com.leclaude.tableurplus.resources.date_day_year
import com.leclaude.tableurplus.resources.date_time
import com.leclaude.tableurplus.resources.date_today
import com.leclaude.tableurplus.resources.date_weekday
import com.leclaude.tableurplus.resources.date_yesterday
import com.leclaude.tableurplus.resources.months
import com.leclaude.tableurplus.resources.months_short
import com.leclaude.tableurplus.resources.weekdays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Précision d'une date selon son ancienneté (docs/REGLES.md, § 3 « Dates »). */
enum class DateStyle { TODAY, YESTERDAY, WEEKDAY, DAY, DAY_AND_YEAR }

object Dates {
    @OptIn(ExperimentalTime::class)
    fun local(millis: Long, zone: TimeZone = TimeZoneContext.System.currentTimeZone()): LocalDateTime =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone)

    fun style(date: LocalDateTime, now: LocalDateTime): DateStyle = when (date.date.daysUntil(now.date)) {
        0 -> DateStyle.TODAY
        1 -> DateStyle.YESTERDAY
        in 2 until WEEK -> DateStyle.WEEKDAY
        else -> if (date.year == now.year) DateStyle.DAY else DateStyle.DAY_AND_YEAR
    }

    /** Le 1er janvier à 0 h de l'année de [now], à l'heure du téléphone. */
    @OptIn(ExperimentalTime::class)
    fun startOfYear(now: Long, zone: TimeZone = TimeZoneContext.System.currentTimeZone()): Long =
        LocalDate(local(now, zone).year, 1, 1).atStartOfDayIn(zone).toEpochMilliseconds()

    private const val WEEK = 7
}

/** « Aujourd'hui à 14 h 05 », « Mardi à 21 h 15 », « Samedi 12 décembre »… : date de [millis] vue à l'heure [now]. */
@Composable
fun relativeDate(millis: Long, now: Long): String {
    val date = Dates.local(millis)
    val time = stringResource(Res.string.date_time, date.hour, date.minute.toString().padStart(2, '0'))
    val weekday = nameAt(Res.array.weekdays, date.dayOfWeek.ordinal)
    val month = nameAt(Res.array.months, date.month.ordinal)
    return when (Dates.style(date, Dates.local(now))) {
        DateStyle.TODAY -> stringResource(Res.string.date_today, time)
        DateStyle.YESTERDAY -> stringResource(Res.string.date_yesterday, time)
        DateStyle.WEEKDAY -> stringResource(Res.string.date_weekday, weekday, time)
        DateStyle.DAY -> stringResource(Res.string.date_day, weekday, date.day, month)
        DateStyle.DAY_AND_YEAR -> stringResource(Res.string.date_day_year, weekday, date.day, month, date.year)
    }
}

/** Même date au milieu d'une phrase : sans majuscule en français (« hier à 22 h 40 »), avec en anglais (« Monday »). */
@Composable
fun relativeDateInSentence(millis: Long, now: Long): String {
    val date = relativeDate(millis, now)
    return if (LocalLocale.current.language == "fr") date.replaceFirstChar(Char::lowercase) else date
}

/** Date courte : « 6 déc. ». */
@Composable
fun shortDate(millis: Long): String {
    val date = Dates.local(millis)
    return "${date.day} ${nameAt(Res.array.months_short, date.month.ordinal)}"
}

/** Nom d'un mois, de 1 à 12 : « décembre ». */
@Composable
fun monthName(month: Int): String = nameAt(Res.array.months, month - 1)

/** Vide tant que la liste n'est pas chargée : sur le web, les ressources arrivent après le premier affichage. */
@Composable
private fun nameAt(names: StringArrayResource, index: Int): String =
    stringArrayResource(names).getOrNull(index).orEmpty()
