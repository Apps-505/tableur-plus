package com.leclaude.tableurplus.ui.format

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.home_leaders
import com.leclaude.tableurplus.resources.home_winners
import com.leclaude.tableurplus.resources.names_and
import com.leclaude.tableurplus.resources.series_leaders
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** « Inès », « Inès et Sam », « Inès, Paul et Sam ». */
@Composable
private fun enumeration(names: List<String>): String = if (names.size < 2) {
    names.joinToString()
} else {
    stringResource(Res.string.names_and, names.dropLast(1).joinToString(", "), names.last())
}

/** « Paul a gagné », « Inès et Sam ont gagné ». */
@Composable
fun winnersText(names: List<String>): String =
    pluralStringResource(Res.plurals.home_winners, names.size, enumeration(names))

/** « Camille en tête du cumul ». */
@Composable
fun seriesLeadersText(names: List<String>): String = stringResource(Res.string.series_leaders, enumeration(names))

/** « Camille en tête », « Inès et Sam en tête ». */
@Composable
fun leadersText(names: List<String>): String =
    pluralStringResource(Res.plurals.home_leaders, names.size, enumeration(names))
