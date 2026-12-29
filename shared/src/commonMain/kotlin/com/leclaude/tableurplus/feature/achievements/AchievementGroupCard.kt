package com.leclaude.tableurplus.feature.achievements

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.achievements_all_games
import com.leclaude.tableurplus.resources.achievements_count
import com.leclaude.tableurplus.resources.achievements_earned
import com.leclaude.tableurplus.resources.achievements_locked
import com.leclaude.tableurplus.ui.games.GameIcon
import org.jetbrains.compose.resources.stringResource

/** Succès communs ou d'un jeu, en grille. */
@Composable
internal fun AchievementGroupCard(group: AchievementGroupUi, onOpen: (Achievement) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                group.game?.let { GameIcon(it, size = 24.dp, described = false) }
                Text(
                    text = stringResource(group.game?.label ?: Res.string.achievements_all_games),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.achievements_count, group.earned, group.achievements.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            group.achievements.chunked(COLUMNS).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    line.forEach { Cell(it, onOpen, Modifier.weight(1f)) }
                    repeat(COLUMNS - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Cell(shown: AchievementUi, onOpen: (Achievement) -> Unit, modifier: Modifier = Modifier) {
    val state = stringResource(if (shown.earned) Res.string.achievements_earned else Res.string.achievements_locked)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) { onOpen(shown.achievement) }
            .semantics { stateDescription = state }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AchievementMedal(shown.achievement, shown.step, size = 52.dp)
        Text(
            text = stringResource(shown.achievement.label),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = with(MaterialTheme.colorScheme) { if (shown.earned) onSurface else onSurfaceVariant },
        )
    }
}

private const val COLUMNS = 3
