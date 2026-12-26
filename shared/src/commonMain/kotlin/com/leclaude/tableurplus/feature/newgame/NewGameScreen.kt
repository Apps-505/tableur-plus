package com.leclaude.tableurplus.feature.newgame

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.papayoo.model.DealerRotation
import com.leclaude.tableurplus.feature.papayoo.setup.SeatActions
import com.leclaude.tableurplus.feature.papayoo.setup.SeatAvatars
import com.leclaude.tableurplus.feature.papayoo.setup.SeatingInfo
import com.leclaude.tableurplus.feature.papayoo.setup.VariantTag
import com.leclaude.tableurplus.feature.papayoo.setup.variantLabel
import com.leclaude.tableurplus.feature.players.NewPlayerDialog
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.home_new_game
import com.leclaude.tableurplus.resources.new_game_blank
import com.leclaude.tableurplus.resources.new_game_dealer_edit
import com.leclaude.tableurplus.resources.new_game_dealer_tap
import com.leclaude.tableurplus.resources.new_game_dealer_title
import com.leclaude.tableurplus.resources.new_game_dealing_first
import com.leclaude.tableurplus.resources.new_game_dealing_missing
import com.leclaude.tableurplus.resources.new_game_last
import com.leclaude.tableurplus.resources.new_game_players
import com.leclaude.tableurplus.resources.new_game_players_edit
import com.leclaude.tableurplus.resources.new_game_players_missing
import com.leclaude.tableurplus.resources.new_game_start
import com.leclaude.tableurplus.resources.new_game_target
import com.leclaude.tableurplus.resources.new_game_target_edit
import com.leclaude.tableurplus.resources.new_game_target_value
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.new_game_variants_edit
import com.leclaude.tableurplus.resources.new_game_variants_none
import com.leclaude.tableurplus.resources.rotation_clockwise_short
import com.leclaude.tableurplus.resources.rotation_counterclockwise_short
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.DealerHint
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PenButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NewGameRoute(
    onBack: () -> Unit,
    onGameCreated: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NewGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.createdGameId) { state.createdGameId?.let(onGameCreated) }
    val actions = NewGameActions(
        onBack = onBack,
        onSource = viewModel::selectSource,
        onOpenPanel = viewModel::openPanel,
        onClosePanel = viewModel::closePanel,
        onSeat = viewModel::seat,
        onMoveSeat = viewModel::moveSeat,
        seats = SeatActions(viewModel::setFirstDealer, viewModel::unseat, viewModel::shiftSeat),
        onRotation = viewModel::setRotation,
        onTarget = viewModel::setTarget,
        onVariantsEnabled = viewModel::setVariantsEnabled,
        onVariants = viewModel::setVariants,
        onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
        onAddNewPlayer = viewModel::addNewPlayer,
        onStart = viewModel::start,
    )
    NewGameScreen(state, actions, modifier)
    state.panel?.let { NewGameSheet(state, it, actions) }
    if (state.newPlayerDialog) {
        NewPlayerDialog(
            error = state.nameError,
            onConfirm = actions.onAddNewPlayer,
            onDismiss = { actions.onShowNewPlayerDialog(false) },
        )
    }
}

/** Nouvelle partie : jeu, point de départ, puis un résumé des réglages, chacun modifiable dans un volet. */
@Composable
fun NewGameScreen(state: NewGameUiState, actions: NewGameActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") { ScreenHeader(stringResource(Res.string.home_new_game), actions.onBack) }
            item(key = "games") { GameChoice(state.game) }
            if (state.loading) return@LazyColumn
            state.source?.let { source -> item(key = "source") { SourceChoice(source, actions.onSource) } }
            item(key = "players") { PlayersCard(state, actions) }
            item(key = "settings") { SettingsCard(state, actions.onOpenPanel) }
        }
        MainButton(
            label = stringResource(Res.string.new_game_start),
            onClick = actions.onStart,
            enabled = state.canStart,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        )
    }
}

/** Jeux proposés. Un seul pour l'instant : le choix prendra une action à l'arrivée du Skyjo. */
@Composable
private fun GameChoice(selected: PlayableGame) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PlayableGame.entries.forEach { game ->
            val isSelected = game == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = {}),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) colors.primaryContainer else colors.surfaceContainerHighest,
                border = BorderStroke(2.dp, if (isSelected) colors.primary else Color.Transparent),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GameIcon(game, described = false)
                    Text(stringResource(game.label), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun SourceChoice(selected: SettingsSource, onSource: (SettingsSource) -> Unit) {
    ChoiceRow(
        options = listOf(
            SettingsSource.LAST_GAME to stringResource(Res.string.new_game_last),
            SettingsSource.BLANK to stringResource(Res.string.new_game_blank),
        ),
        selected = selected,
        onSelect = onSource,
    )
}

/** Joueurs à table. Toucher une pastille choisit le premier donneur, sans ouvrir de volet. */
@Composable
private fun PlayersCard(state: NewGameUiState, actions: NewGameActions) {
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
                PenButton(
                    description = stringResource(Res.string.new_game_players_edit),
                    onClick = { actions.onOpenPanel(NewGamePanel.PLAYERS) },
                )
            }
            if (state.seats.isEmpty()) {
                Text(
                    text = stringResource(Res.string.new_game_players_missing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                SeatAvatars(state.seats, actions.seats.onDealer)
                if (state.dealer == null) DealerHint(stringResource(Res.string.new_game_dealer_tap))
                SeatingInfo(state.seats.size)
            }
        }
    }
}

@Composable
private fun SettingsCard(state: NewGameUiState, onOpenPanel: (NewGamePanel) -> Unit) {
    Card(shape = RoundedCornerShape(16.dp)) {
        SettingRow(
            title = stringResource(Res.string.new_game_dealer_title),
            summary = dealingSummary(state.dealer?.name, state.form.rotation),
            edit = stringResource(Res.string.new_game_dealer_edit),
            onEdit = { onOpenPanel(NewGamePanel.DEALING) },
        )
        HorizontalDivider()
        SettingRow(
            title = stringResource(Res.string.new_game_target),
            summary = state.form.target.let { pluralStringResource(Res.plurals.new_game_target_value, it, it) },
            edit = stringResource(Res.string.new_game_target_edit),
            onEdit = { onOpenPanel(NewGamePanel.TARGET) },
        )
        HorizontalDivider()
        val variants = VariantTag.of(state.form.variants.effective)
        SettingRow(
            title = stringResource(Res.string.new_game_variants),
            summary = if (variants.isEmpty()) {
                stringResource(Res.string.new_game_variants_none)
            } else {
                variants.map { variantLabel(it) }.joinToString(", ")
            },
            edit = stringResource(Res.string.new_game_variants_edit),
            onEdit = { onOpenPanel(NewGamePanel.VARIANTS) },
        )
    }
}

@Composable
private fun dealingSummary(dealer: String?, rotation: DealerRotation): String {
    val direction = stringResource(
        when (rotation) {
            DealerRotation.CLOCKWISE -> Res.string.rotation_clockwise_short
            DealerRotation.COUNTERCLOCKWISE -> Res.string.rotation_counterclockwise_short
        },
    )
    return if (dealer == null) {
        stringResource(Res.string.new_game_dealing_missing, direction)
    } else {
        stringResource(Res.string.new_game_dealing_first, dealer, direction)
    }
}

@Composable
private fun SettingRow(title: String, summary: String, edit: String, onEdit: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PenButton(edit, onClick = onEdit)
    }
}
