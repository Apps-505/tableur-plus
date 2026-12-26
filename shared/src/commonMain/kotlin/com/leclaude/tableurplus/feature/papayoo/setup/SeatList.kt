package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.rules.DealRules
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.cards_each
import com.leclaude.tableurplus.resources.ic_add
import com.leclaude.tableurplus.resources.ic_close
import com.leclaude.tableurplus.resources.ic_drag_handle
import com.leclaude.tableurplus.resources.new_game_move_down
import com.leclaude.tableurplus.resources.new_game_move_player
import com.leclaude.tableurplus.resources.new_game_move_up
import com.leclaude.tableurplus.resources.new_game_remove_player
import com.leclaude.tableurplus.resources.new_game_seat_player
import com.leclaude.tableurplus.resources.papayoo_player_count
import com.leclaude.tableurplus.resources.pass_cards
import com.leclaude.tableurplus.resources.players_count
import com.leclaude.tableurplus.resources.players_new
import com.leclaude.tableurplus.ui.components.DealerButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.SeatName
import com.leclaude.tableurplus.ui.components.SecondaryButton
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState

/** Joueur à sa place autour de la table. */
data class SeatedPlayer(val player: Player, val index: Int, val colorIndex: Int, val isDealer: Boolean)

/** Gestes sur les joueurs à table ; [onShift] déplace d'une place, pour les lecteurs d'écran. */
data class SeatActions(
    val onDealer: (PlayerId) -> Unit = {},
    val onUnseat: (PlayerId) -> Unit = {},
    val onShift: (PlayerId, Int) -> Unit = { _, _ -> },
)

/**
 * Joueur réordonnable par glisser-déposer, dans une liste dont la clé est son identifiant.
 *
 * @param dealerDescription texte lu pour l'icône de cartes.
 * @param extra contenu ajouté sous la ligne (score d'arrivée).
 */
@Composable
internal fun LazyItemScope.SeatCard(
    seat: SeatedPlayer,
    reorderState: ReorderableLazyListState,
    dealerDescription: String,
    actions: SeatActions,
    extra: @Composable () -> Unit = {},
) {
    val player = seat.player
    val moveUp = stringResource(Res.string.new_game_move_up)
    val moveDown = stringResource(Res.string.new_game_move_down)
    ReorderableItem(reorderState, key = player.id.value) { isDragging ->
        val colors = MaterialTheme.colorScheme
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = if (isDragging) {
                CardDefaults.cardColors(colors.primaryContainer, colors.onPrimaryContainer)
            } else {
                CardDefaults.cardColors()
            },
            modifier = Modifier.semantics {
                customActions = listOf(moveUp to -1, moveDown to 1).map { (label, offset) ->
                    CustomAccessibilityAction(label) {
                        actions.onShift(player.id, offset)
                        true
                    }
                }
            },
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = (seat.index + 1).toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.width(16.dp),
                )
                PlayerAvatar(name = player.name, colorIndex = seat.colorIndex)
                SeatName(player.name, seat.isDealer, modifier = Modifier.weight(1f))
                DealerButton(
                    selected = seat.isDealer,
                    onClick = { actions.onDealer(player.id) },
                    description = dealerDescription,
                )
                IconButton(onClick = { actions.onUnseat(player.id) }) {
                    Icon(
                        painterResource(Res.drawable.ic_close),
                        contentDescription = stringResource(Res.string.new_game_remove_player, player.name),
                    )
                }
                IconButton(onClick = {}, modifier = Modifier.draggableHandle().clearAndSetSemantics {}) {
                    Icon(
                        painterResource(Res.drawable.ic_drag_handle),
                        contentDescription = stringResource(Res.string.new_game_move_player, player.name),
                    )
                }
            }
            extra()
        }
    }
}

/** « 5 joueurs · 12 cartes chacun · écart de 4 cartes », ou le nombre de joueurs accepté s'il ne convient pas. */
@Composable
internal fun SeatingInfo(playerCount: Int) {
    val valid = DealRules.isValidPlayerCount(playerCount)
    Text(
        text = if (valid) {
            listOf(
                pluralStringResource(Res.plurals.players_count, playerCount, playerCount),
                DealRules.cardsPerPlayer(playerCount).let { pluralStringResource(Res.plurals.cards_each, it, it) },
                DealRules.cardsToPass(playerCount).let { pluralStringResource(Res.plurals.pass_cards, it, it) },
            ).joinToString(" · ")
        } else {
            stringResource(Res.string.papayoo_player_count)
        },
        style = MaterialTheme.typography.labelLarge,
        color = if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
    )
}

/** Joueurs connus à ajouter à la table, puis création d'un joueur. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AvailablePlayers(players: List<Player>, onSeat: (PlayerId) -> Unit, onNewPlayer: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        players.forEach { player ->
            val description = stringResource(Res.string.new_game_seat_player, player.name)
            AssistChip(
                onClick = { onSeat(player.id) },
                label = { Text(player.name) },
                leadingIcon = { Icon(painterResource(Res.drawable.ic_add), contentDescription = null) },
                modifier = Modifier.semantics { contentDescription = description },
            )
        }
        SecondaryButton(stringResource(Res.string.players_new), onClick = onNewPlayer)
    }
}
