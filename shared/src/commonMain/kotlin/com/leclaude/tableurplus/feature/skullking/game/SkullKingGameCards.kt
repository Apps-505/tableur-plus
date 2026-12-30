package com.leclaude.tableurplus.feature.skullking.game

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.feature.achievements.AchievementBadges
import com.leclaude.tableurplus.feature.achievements.EarnedAchievementUi
import com.leclaude.tableurplus.feature.game.RankingLine
import com.leclaude.tableurplus.feature.game.RoundsTable
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_last_round_hint
import com.leclaude.tableurplus.resources.skull_king_rounds_hint
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource

/** Classement, avec les succès [earned]. */
@Composable
internal fun SkullKingRankingCard(game: SkullKingGameUi, earned: List<EarnedAchievementUi>) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            game.ranking.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider()
                RankingLine(
                    place = row.place,
                    name = row.name,
                    colorIndex = row.colorIndex,
                    lastRound = row.lastRound,
                    total = row.total,
                    winner = game.finished && row.place == 1,
                    badges = { AchievementBadges(earned, row.playerId) },
                    details = {},
                )
            }
        }
    }
}

/** Tableau des manches : le score, et dessous la mise et les plis ; seule la dernière se touche. */
@Composable
internal fun SkullKingRoundsCard(game: SkullKingGameUi, onCorrect: () -> Unit) {
    RoundsTable(
        players = game.players,
        rounds = game.rounds.size,
        onCorrect = onCorrect,
        hint = stringResource(Res.string.skull_king_rounds_hint) + " " +
            stringResource(Res.string.game_last_round_hint),
    ) { round, player -> Cell(game.rounds[round - 1].cells[player]) }
}

/** À huit joueurs, « −100 » rétrécit pour tenir dans sa colonne. */
@Composable
private fun Cell(cell: SkullKingRoundCell) {
    Text(
        text = score(cell.score),
        style = ScoreTextStyle,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 14.sp, stepSize = 0.5.sp),
        modifier = Modifier.padding(start = 3.dp),
    )
    Text(
        text = "${cell.bid}/${cell.tricks}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}
