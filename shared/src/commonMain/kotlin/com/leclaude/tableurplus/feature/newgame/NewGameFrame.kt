package com.leclaude.tableurplus.feature.newgame

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.setup.SeatAvatars
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.counter_missing
import com.leclaude.tableurplus.resources.home_new_game
import com.leclaude.tableurplus.resources.new_game_blank
import com.leclaude.tableurplus.resources.new_game_choose_dealer
import com.leclaude.tableurplus.resources.new_game_choose_players
import com.leclaude.tableurplus.resources.new_game_dealer_tap
import com.leclaude.tableurplus.resources.new_game_last
import com.leclaude.tableurplus.resources.new_game_players
import com.leclaude.tableurplus.resources.new_game_players_edit
import com.leclaude.tableurplus.resources.new_game_same
import com.leclaude.tableurplus.resources.new_game_start
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.DealerQuestion
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PenButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

/**
 * Nouvelle partie : jeu, [underGame] (compteur à choisir), point de départ, puis [content] (joueurs et réglages du jeu)
 * et le bouton.
 */
@Composable
internal fun NewGameFrame(
    state: NewGameFrameState,
    onBack: () -> Unit,
    onGame: (PlayableGame) -> Unit,
    onSource: (SettingsSource) -> Unit,
    onMissing: (MissingChoice) -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
    underGame: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") { ScreenHeader(stringResource(Res.string.home_new_game), onBack) }
            item(key = "games") { GameChoice(state.game, onGame) }
            if (state.loading) return@LazyColumn
            underGame?.let { item(key = "underGame") { it() } }
            state.source?.let { source -> item(key = "source") { SourceChoice(source, state.previous, onSource) } }
            content()
        }
        val buttonModifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
        val missing = state.missing.takeUnless { state.loading }
        if (missing == null) {
            MainButton(
                label = stringResource(Res.string.new_game_start),
                onClick = onStart,
                enabled = state.canStart,
                modifier = buttonModifier,
            )
        } else {
            MissingButton(missing, onClick = { onMissing(missing) }, buttonModifier)
        }
    }
}

/** À la place de « Commencer la partie », de même taille : dit ce qui manque et mène au choix. */
@Composable
private fun MissingButton(missing: MissingChoice, onClick: () -> Unit, modifier: Modifier) = ActionButton(
    label = stringResource(
        when (missing) {
            MissingChoice.COUNTER -> Res.string.counter_missing
            MissingChoice.PLAYERS -> Res.string.new_game_choose_players
            MissingChoice.DEALER -> Res.string.new_game_choose_dealer
        },
    ),
    onClick = onClick,
    modifier = modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp),
)

@Composable
private fun GameChoice(selected: PlayableGame, onGame: (PlayableGame) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PlayableGame.entries.forEach { game ->
            val isSelected = game == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onGame(game) }),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) colors.primaryContainer else colors.surfaceContainerHighest,
                border = BorderStroke(2.dp, if (isSelected) colors.primary else Color.Transparent),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GameIcon(game, described = false)
                    Text(
                        text = stringResource(game.label),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        // Petit téléphone ou grands caractères : le nom rétrécit au lieu d'être coupé.
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 10.sp,
                            maxFontSize = MaterialTheme.typography.titleMedium.fontSize,
                            stepSize = 0.5.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceChoice(selected: SettingsSource, previous: SettingsSource, onSource: (SettingsSource) -> Unit) {
    ChoiceRow(
        options = listOf(
            previous to stringResource(
                if (previous == SettingsSource.SAME_GAME) Res.string.new_game_same else Res.string.new_game_last,
            ),
            SettingsSource.BLANK to stringResource(Res.string.new_game_blank),
        ),
        selected = selected,
        onSelect = onSource,
    )
}

/**
 * Joueurs à table.
 *
 * @param missing texte affiché tant qu'aucun joueur n'est choisi.
 * @param onDealer toucher une pastille choisit le premier donneur ; null pour un jeu sans donneur.
 * @param info ligne sous les pastilles.
 */
@Composable
internal fun PlayersCard(
    seats: List<SeatedPlayer>,
    missing: String,
    onEdit: () -> Unit,
    onDealer: ((PlayerId) -> Unit)?,
    info: @Composable () -> Unit,
) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.new_game_players),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                PenButton(description = stringResource(Res.string.new_game_players_edit), onClick = onEdit)
            }
            if (seats.isEmpty()) {
                Text(
                    text = missing,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (onDealer != null && seats.none { it.isDealer }) {
                    DealerQuestion(stringResource(Res.string.new_game_dealer_tap))
                }
                SeatAvatars(seats, onDealer)
                info()
            }
        }
    }
}
