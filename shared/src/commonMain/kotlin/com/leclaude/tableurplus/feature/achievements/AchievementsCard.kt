package com.leclaude.tableurplus.feature.achievements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.achievements_count
import com.leclaude.tableurplus.resources.achievements_none
import com.leclaude.tableurplus.resources.achievements_title
import com.leclaude.tableurplus.resources.ic_expand
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Succès dans les statistiques d'un joueur : leur nombre et les derniers obtenus. Ouvre la page des succès. */
@Composable
internal fun AchievementsCard(achievements: AchievementsUi, onOpen: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Card(onClick = onOpen, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.achievements_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.achievements_count, achievements.earned, achievements.total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
                Icon(
                    painter = painterResource(Res.drawable.ic_expand),
                    contentDescription = null,
                    modifier = Modifier.rotate(TO_THE_RIGHT),
                )
            }
            if (achievements.latest.isEmpty()) {
                Text(
                    text = stringResource(Res.string.achievements_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    achievements.latest.forEach { AchievementMedal(it.achievement, it.step, size = 46.dp) }
                }
            }
        }
    }
}

private const val TO_THE_RIGHT = -90f
