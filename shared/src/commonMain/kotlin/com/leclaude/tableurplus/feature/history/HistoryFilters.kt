package com.leclaude.tableurplus.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.history_search
import com.leclaude.tableurplus.resources.history_status_all
import com.leclaude.tableurplus.resources.history_status_finished
import com.leclaude.tableurplus.resources.home_in_progress
import com.leclaude.tableurplus.resources.ic_search
import com.leclaude.tableurplus.ui.components.FilterButton
import com.leclaude.tableurplus.ui.components.filterOutline
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.Unit

/** Recherche et jeux sur une ligne, avancement des parties en dessous. */
@Composable
internal fun HistoryFilters(filter: HistoryFilter, actions: HistoryActions) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = actions.onQuery,
                placeholder = {
                    Text(
                        text = stringResource(Res.string.history_search),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // Petit téléphone : le texte rétrécit au lieu d'être coupé.
                        autoSize = TextAutoSize.StepBased(11.sp, LocalTextStyle.current.fontSize, 0.5.sp),
                    )
                },
                leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerHighest,
                    unfocusedContainerColor = colors.surfaceContainerHighest,
                    unfocusedBorderColor = colors.outlineVariant,
                ),
                modifier = Modifier.weight(1f),
            )
            PlayableGame.entries.forEach { game ->
                GameToggle(game, selected = filter.game == game, onClick = { actions.onGame(game) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
            statusLabels.forEach { (status, label) ->
                FilterButton(
                    label = stringResource(label),
                    selected = filter.status == status,
                    onClick = { actions.onStatus(status) },
                )
            }
        }
    }
}

/** Icône d'un jeu : ne montre que lui ; touchée de nouveau, montre tous les jeux. */
@Composable
private fun GameToggle(game: PlayableGame, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 56.dp)
            .filterOutline(selected, RoundedCornerShape(14.dp))
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() }),
        contentAlignment = Alignment.Center,
    ) { GameIcon(game, size = 32.dp) }
}

private val statusLabels = listOf(
    HistoryStatus.ALL to Res.string.history_status_all,
    HistoryStatus.IN_PROGRESS to Res.string.home_in_progress,
    HistoryStatus.FINISHED to Res.string.history_status_finished,
)
