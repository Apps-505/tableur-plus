package com.leclaude.tableurplus.feature.counter.game

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.feature.achievements.AchievementBadges
import com.leclaude.tableurplus.feature.achievements.EarnedAchievementUi
import com.leclaude.tableurplus.feature.game.RankingLine
import com.leclaude.tableurplus.ui.components.ScoreBar
import com.leclaude.tableurplus.ui.components.playerColor
import kotlin.collections.List
import kotlin.math.abs

/** Classement, avec les succès [earned] ; une barre vers le score de fin, s'il y en a un. */
@Composable
internal fun CounterRankingCard(game: CounterGameUi, earned: List<EarnedAchievementUi>) {
    // Même longueur sur chaque ligne dès 360 dp, même à côté de « −9999 » et « −29997 ».
    val long = game.ranking.any { abs(it.total) > SHORT_TOTAL }
    val barWidth = if (long) NARROW_BAR_WIDTH.dp else BAR_WIDTH.dp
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
                ) {
                    row.progress?.let {
                        ScoreBar(
                            progress = it,
                            color = playerColor(row.colorIndex),
                            track = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.padding(top = 6.dp).width(barWidth),
                        )
                    }
                }
            }
        }
    }
}

private const val BAR_WIDTH = 112
private const val NARROW_BAR_WIDTH = 80
private const val SHORT_TOTAL = 999
