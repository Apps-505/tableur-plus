package com.leclaude.tableurplus.feature.series

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.feature.game.TableHint
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.home_rank
import com.leclaude.tableurplus.resources.series_absent_title
import com.leclaude.tableurplus.resources.series_average
import com.leclaude.tableurplus.resources.series_column_mean
import com.leclaude.tableurplus.resources.series_column_total
import com.leclaude.tableurplus.resources.series_game_short
import com.leclaude.tableurplus.resources.series_games_out_of
import com.leclaude.tableurplus.resources.series_mean
import com.leclaude.tableurplus.resources.series_running_hint
import com.leclaude.tableurplus.resources.series_total
import com.leclaude.tableurplus.resources.series_winner_hint
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.format.decimal
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Cumul : noms et totaux fixes, parties entre les deux, qui glissent en s'ouvrant sur les dernières ; puis les
 * joueurs absents d'une partie, sans rang. Un sélecteur remplace les totaux par les moyennes.
 */
@Composable
internal fun SeriesTable(table: SeriesTableUi) {
    var averages by rememberSaveable { mutableStateOf(false) }
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (table.columns.isNotEmpty()) {
                ChoiceRow(
                    options = listOf(
                        false to stringResource(Res.string.series_column_total),
                        true to stringResource(Res.string.series_mean),
                    ),
                    selected = averages,
                    onSelect = { averages = it },
                )
                if (table.ranking.isNotEmpty()) Grid(table, averages)
                TableHint(stringResource(Res.string.series_winner_hint))
            }
            if (table.running) TableHint(stringResource(Res.string.series_running_hint))
            if (table.columns.isNotEmpty() && table.absent.isNotEmpty()) {
                HorizontalDivider()
                Text(stringResource(Res.string.series_absent_title), style = MaterialTheme.typography.labelLarge)
                table.absent.forEach { AbsentLine(it, table.columns.size, averages) }
            }
        }
    }
}

@Composable
private fun Grid(table: SeriesTableUi, averages: Boolean) {
    // La hauteur suit la taille de texte choisie dans le téléphone : les colonnes restent alignées.
    val rowHeight = with(LocalDensity.current) { RowText.toDp() } + 10.dp
    val scroll = rememberScrollState(Int.MAX_VALUE)
    BoxWithConstraints {
        val room = ((maxWidth - NameWidth - TotalWidth) / CellWidth).toInt()
        val shown = room.coerceIn(1, table.columns.size)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Column(modifier = Modifier.weight(1f)) {
                    Heading(stringResource(Res.string.series_total), Modifier.fillMaxWidth(), TextAlign.Start)
                    table.ranking.forEach { NameCell(it, rowHeight) }
                }
                Row(
                    modifier = Modifier
                        .width(CellWidth * shown)
                        .horizontalScroll(scroll),
                ) {
                    table.columns.forEachIndexed { index, number ->
                        Column(modifier = Modifier.width(CellWidth)) {
                            Heading(stringResource(Res.string.series_game_short, number), Modifier.fillMaxWidth())
                            table.ranking.forEach { ScoreCell(it.cells[index], rowHeight) }
                        }
                    }
                }
                Column(modifier = Modifier.width(TotalWidth)) {
                    val title = if (averages) Res.string.series_column_mean else Res.string.series_column_total
                    Heading(stringResource(title), Modifier.fillMaxWidth())
                    table.ranking.forEach { ResultCell(it, averages, Modifier.height(rowHeight)) }
                }
            }
            if (shown < table.columns.size) ScrollMark(scroll, shown.toFloat() / table.columns.size)
        }
    }
}

@Composable
private fun Heading(text: String, modifier: Modifier, align: TextAlign = TextAlign.End) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
        maxLines = 1,
        modifier = modifier,
    )
}

/** Icône, couronnée pour le premier, et nom ; lus d'un seul tenant avec le total et la moyenne. */
@Composable
private fun NameCell(row: SeriesRowUi, height: Dp) {
    val average = row.average?.let { ", " + stringResource(Res.string.series_average, decimal(it)) }.orEmpty()
    val rank = row.place?.let { ", " + stringResource(Res.string.home_rank, it) }.orEmpty()
    Row(
        modifier = Modifier
            .height(height)
            .clearAndSetSemantics { contentDescription = "${row.name} : ${score(row.total)}$rank$average" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlayerAvatar(row.name, row.colorIndex, size = 30.dp, winner = row.place == 1)
        PlayerName(row.name, MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun ScoreCell(cell: SeriesCellUi, height: Dp) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(
            text = score(cell.score),
            style = MaterialTheme.typography.bodyMedium,
            color = if (cell.winner) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (cell.winner) FontWeight.Bold else null,
            maxLines = 1,
        )
    }
}

/** Total ou moyenne ; un tiret pour un joueur qui n'a encore terminé aucune partie. */
@Composable
private fun ResultCell(row: SeriesRowUi, averages: Boolean, modifier: Modifier = Modifier) {
    val text = if (averages) row.average?.let { decimal(it) } ?: "–" else score(row.total)
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(text, style = ScoreTextStyle.copy(fontSize = 17.sp), maxLines = 1)
    }
}

/** Joueur hors classement : « 3 parties sur 7 ». */
@Composable
private fun AbsentLine(row: SeriesRowUi, games: Int, averages: Boolean) {
    val played = pluralStringResource(Res.plurals.games_count, row.gamesPlayed, row.gamesPlayed)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        PlayerAvatar(row.name, row.colorIndex, size = 30.dp)
        Column(modifier = Modifier.weight(1f)) {
            PlayerName(row.name, MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(Res.string.series_games_out_of, played, games),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ResultCell(row, averages, Modifier.width(TotalWidth))
    }
}

/** Position dans les parties, visible seulement s'il y en a trop pour la largeur. */
@Composable
private fun ScrollMark(scroll: ScrollState, part: Float) {
    val mark = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(MaterialTheme.colorScheme.outlineVariant, CircleShape),
    ) {
        val width = size.width * part
        val progress = if (scroll.maxValue == 0) 0f else scroll.value.toFloat() / scroll.maxValue
        drawRoundRect(
            color = mark,
            topLeft = Offset((size.width - width) * progress.coerceIn(0f, 1f), 0f),
            size = Size(width, size.height),
            cornerRadius = CornerRadius(size.height / 2),
        )
    }
}

private val NameWidth = 124.dp
private val TotalWidth = 52.dp
private val CellWidth = 38.dp
private val RowText = 26.sp
