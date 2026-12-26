package com.leclaude.tableurplus.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.history_search
import com.leclaude.tableurplus.resources.history_status_all
import com.leclaude.tableurplus.resources.history_status_finished
import com.leclaude.tableurplus.resources.home_in_progress
import com.leclaude.tableurplus.resources.ic_search
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.String
import kotlin.Unit

/** Recherche et jeux sur une ligne, avancement des parties en dessous. */
@Composable
internal fun HistoryFilters(filter: HistoryFilter, actions: HistoryActions) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = actions.onQuery,
                placeholder = {
                    Text(stringResource(Res.string.history_search), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                StatusChip(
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
            .size(56.dp)
            .filterShape(selected, RoundedCornerShape(14.dp))
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() }),
        contentAlignment = Alignment.Center,
    ) { GameIcon(game, size = 32.dp) }
}

@Composable
private fun StatusChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .filterShape(selected, RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}

/** Fond et contour d'un filtre, plus marqués quand il est choisi. */
@Composable
private fun Modifier.filterShape(selected: Boolean, shape: Shape): Modifier {
    val colors = MaterialTheme.colorScheme
    return this
        .clip(shape)
        .background(if (selected) colors.primaryContainer else colors.surfaceContainerHighest)
        .border(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant, shape)
}

private val statusLabels = listOf(
    HistoryStatus.ALL to Res.string.history_status_all,
    HistoryStatus.IN_PROGRESS to Res.string.home_in_progress,
    HistoryStatus.FINISHED to Res.string.history_status_finished,
)
