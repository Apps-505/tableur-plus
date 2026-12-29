package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_player_choice
import org.jetbrains.compose.resources.stringResource

/** Joueur à désigner ; [detail] : facultatif, sous son nom. */
data class PlayerTile(val id: PlayerId, val name: String, val colorIndex: Int, val detail: String? = null)

/** Un joueur à désigner parmi [players], par son icône et son nom. [question] est lue avec chaque nom. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerTiles(
    question: String,
    players: List<PlayerTile>,
    selected: PlayerId?,
    onSelect: (PlayerId) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        players.forEach { player ->
            Tile(question, player, player.id == selected, onSelect = { onSelect(player.id) })
        }
    }
}

@Composable
private fun Tile(question: String, player: PlayerTile, selected: Boolean, onSelect: () -> Unit) {
    val description = stringResource(
        Res.string.entry_player_choice,
        question,
        listOfNotNull(player.name, player.detail).joinToString(),
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ChoiceColors.container(selected),
        border = ChoiceColors.border(selected),
        modifier = Modifier
            .width(TILE_WIDTH.dp)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onSelect() })
            .semantics { contentDescription = description },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            // Nom déjà lu avec la question.
            modifier = Modifier
                .padding(horizontal = 2.dp, vertical = 6.dp)
                .clearAndSetSemantics {},
        ) {
            PlayerAvatar(player.name, player.colorIndex, size = 28.dp)
            Text(
                text = player.name,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            player.detail?.let { Text(text = it, style = MaterialTheme.typography.titleSmall, maxLines = 1) }
        }
    }
}

private const val TILE_WIDTH = 52
