package com.leclaude.tableurplus.feature.achievements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.achievements_more
import com.leclaude.tableurplus.resources.achievements_of_game
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Icônes des succès de [player] sous son nom dans le classement : deux au plus, puis « +1 ». La carte les nomme. */
@Composable
internal fun AchievementBadges(earned: List<EarnedAchievementUi>, player: PlayerId) {
    val mine = earned.filter { it.player == player }
    if (mine.isEmpty()) return
    Row(
        modifier = Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        mine.take(MAX_BADGES).forEach { AchievementMedal(it.achievement, it.step, size = 30.dp) }
        if (mine.size > MAX_BADGES) {
            Text(
                text = stringResource(Res.string.achievements_more, mine.size - MAX_BADGES),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Succès que la partie a fait obtenir, avec leur condition et leur joueur. */
@Composable
internal fun GameAchievementsCard(earned: List<EarnedAchievementUi>) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = pluralStringResource(Res.plurals.achievements_of_game, earned.size, earned.size),
                style = MaterialTheme.typography.titleMedium,
            )
            earned.forEach { EarnedLine(it) }
        }
    }
}

@Composable
private fun EarnedLine(earned: EarnedAchievementUi) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        AchievementMedal(earned.achievement, earned.step, size = 42.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(earned.achievement.label), style = MaterialTheme.typography.titleSmall)
            Text(
                text = earned.achievement.rule(earned.step),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
            PlayerAvatar(earned.name, earned.colorIndex, size = 28.dp)
            Text(
                text = earned.name,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val MAX_BADGES = 2
