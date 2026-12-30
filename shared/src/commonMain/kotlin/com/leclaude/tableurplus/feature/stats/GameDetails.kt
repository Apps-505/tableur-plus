package com.leclaude.tableurplus.feature.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.domain.papayoo.stats.PapayooPlayerStats
import com.leclaude.tableurplus.domain.skullking.stats.SkullKingPlayerStats
import com.leclaude.tableurplus.domain.skyjo.stats.SkyjoPlayerStats
import com.leclaude.tableurplus.domain.stats.DatedScore
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.stats_average_bonus
import com.leclaude.tableurplus.resources.stats_best
import com.leclaude.tableurplus.resources.stats_bets
import com.leclaude.tableurplus.resources.stats_bids
import com.leclaude.tableurplus.resources.stats_closings
import com.leclaude.tableurplus.resources.stats_deviation
import com.leclaude.tableurplus.resources.stats_eliminations
import com.leclaude.tableurplus.resources.stats_final_score
import com.leclaude.tableurplus.resources.stats_grand_slams
import com.leclaude.tableurplus.resources.stats_kits
import com.leclaude.tableurplus.resources.stats_median
import com.leclaude.tableurplus.resources.stats_milestones
import com.leclaude.tableurplus.resources.stats_papayoo
import com.leclaude.tableurplus.resources.stats_papayoo_given
import com.leclaude.tableurplus.resources.stats_percent
import com.leclaude.tableurplus.resources.stats_rescues
import com.leclaude.tableurplus.resources.stats_revenges
import com.leclaude.tableurplus.resources.stats_worst
import com.leclaude.tableurplus.resources.stats_zero_bids
import com.leclaude.tableurplus.resources.stats_zero_rounds
import com.leclaude.tableurplus.ui.format.decimal
import com.leclaude.tableurplus.ui.format.percent
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.math.roundToInt

/** Détail d'un jeu, une statistique par ligne : manches remarquables, faits propres au jeu, puis régularité. */
@Composable
internal fun GameDetails(stats: GameStatsUi, now: Long) {
    val common = stats.common
    RoundLine(stringResource(Res.string.stats_best), common.bestRound, now)
    RoundLine(stringResource(Res.string.stats_worst), common.worstRound, now)
    when (stats) {
        is GameStatsUi.Papayoo -> PapayooDetails(stats.stats)
        is GameStatsUi.Skyjo -> SkyjoDetails(stats.stats)
        is GameStatsUi.Counter -> Unit
        is GameStatsUi.SkullKing -> SkullKingDetails(stats.stats)
    }
    StatLine(
        label = stringResource(Res.string.stats_final_score),
        value = common.averageFinalScore?.let { score(it.roundToInt()) } ?: NO_VALUE,
    )
    StatLine(stringResource(Res.string.stats_median), average(common.roundScores?.median))
    StatLine(stringResource(Res.string.stats_deviation), average(common.roundScores?.standardDeviation))
}

@Composable
private fun PapayooDetails(stats: PapayooPlayerStats) {
    StatLine(stringResource(Res.string.stats_bets), ratio(stats.betsWon, stats.betsPlaced))
    StatLine(stringResource(Res.string.stats_papayoo), share(stats.papayooTaken, stats.papayooKnownRounds))
    StatLine(
        stringResource(Res.string.stats_papayoo_given),
        share(stats.papayooGiven, stats.papayooGiverKnownRounds),
    )
    StatLine(stringResource(Res.string.stats_revenges), ratio(stats.revengesTaken, stats.revengesOpened))
    StatLine(stringResource(Res.string.stats_grand_slams), stats.grandSlams.toString())
    StatLine(stringResource(Res.string.stats_zero_rounds), stats.roundsWithoutPoints.toString())
}

@Composable
private fun SkyjoDetails(stats: SkyjoPlayerStats) {
    StatLine(stringResource(Res.string.stats_closings), ratio(stats.successfulClosings, stats.closings))
    StatLine(stringResource(Res.string.stats_kits), stats.kitsReceived.toString())
    StatLine(stringResource(Res.string.stats_milestones), stats.milestones.toString())
    StatLine(stringResource(Res.string.stats_rescues), stats.rescues.toString())
    StatLine(stringResource(Res.string.stats_eliminations), stats.eliminations.toString())
}

@Composable
private fun SkullKingDetails(stats: SkullKingPlayerStats) {
    StatLine(stringResource(Res.string.stats_bids), share(stats.bidsMade, stats.common.roundsPlayed))
    StatLine(stringResource(Res.string.stats_zero_bids), ratio(stats.zeroBidsMade, stats.zeroBids))
    StatLine(stringResource(Res.string.stats_average_bonus), average(stats.averageBonus))
}

@Composable
private fun RoundLine(label: String, round: DatedScore?, now: Long) {
    StatLine(label, round?.let { score(it.score) } ?: NO_VALUE, detail = round?.let { relativeDate(it.playedAt, now) })
}

/** Une statistique : son nom, un [detail] facultatif dessous, et sa valeur à droite. */
@Composable
internal fun StatLine(label: String, value: String, detail: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(value, style = ScoreTextStyle.copy(fontSize = 18.sp))
    }
}

/** « 25 % », ou un tiret si rien n'est à compter. */
@Composable
private fun share(part: Int, whole: Int): String =
    if (whole == 0) NO_VALUE else stringResource(Res.string.stats_percent, percent(part, whole))

/** « 5 / 8 », ou un tiret si rien n'est à compter. */
internal fun ratio(part: Int, whole: Int): String = if (whole == 0) NO_VALUE else "$part / $whole"

@Composable
internal fun average(value: Double?): String = value?.let { decimal(it) } ?: NO_VALUE

private const val NO_VALUE = "—"
