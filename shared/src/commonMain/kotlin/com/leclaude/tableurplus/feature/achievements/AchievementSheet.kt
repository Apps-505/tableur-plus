package com.leclaude.tableurplus.feature.achievements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.achievements_earned_on
import com.leclaude.tableurplus.resources.achievements_locked
import com.leclaude.tableurplus.resources.achievements_progress
import com.leclaude.tableurplus.ui.format.relativeDate
import com.leclaude.tableurplus.ui.format.relativeDateInSentence
import org.jetbrains.compose.resources.stringResource

/** Contenu du volet d'un succès : sa condition et sa date, ou une ligne par palier. */
@Composable
fun AchievementSheet(shown: AchievementUi, now: Long, modifier: Modifier = Modifier) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val single = shown.achievement.steps.size == 1
    Column(
        modifier = modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            AchievementMedal(shown.achievement, shown.step, size = 64.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(shown.achievement.label),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                if (single) {
                    Text(shown.achievement.rule(step = 1), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = shown.dates.firstOrNull()
                            ?.let { stringResource(Res.string.achievements_earned_on, relativeDateInSentence(it, now)) }
                            ?: stringResource(Res.string.achievements_locked),
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted,
                    )
                }
            }
        }
        if (!single) Steps(shown, now)
    }
}

/** Un palier par ligne : sa date, ou l'avancement. */
@Composable
private fun Steps(shown: AchievementUi, now: Long) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        shown.achievement.steps.forEachIndexed { index, needed ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 14.dp))
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                val date = shown.dates.getOrNull(index)
                Column(modifier = Modifier.weight(1f)) {
                    Text(shown.achievement.rule(step = index + 1), style = MaterialTheme.typography.bodyLarge)
                    date?.let {
                        Text(relativeDate(it, now), style = MaterialTheme.typography.bodyMedium, color = muted)
                    }
                }
                if (date == null) {
                    Text(
                        text = stringResource(Res.string.achievements_progress, minOf(shown.count, needed), needed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted,
                    )
                }
            }
        }
    }
}
