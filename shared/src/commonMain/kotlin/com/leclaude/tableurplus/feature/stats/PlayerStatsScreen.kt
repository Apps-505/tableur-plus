package com.leclaude.tableurplus.feature.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.achievements.AchievementsCard
import com.leclaude.tableurplus.feature.players.PlayerEditor
import com.leclaude.tableurplus.feature.players.PlayerEditorWindow
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.feature.players.PlayersViewModel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.icon_crown
import com.leclaude.tableurplus.resources.players_edit
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.resources.stats_empty
import com.leclaude.tableurplus.resources.stats_empty_title
import com.leclaude.tableurplus.ui.components.EmptyPage
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.HeaderPenButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.games.ShownGame
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Int
import kotlin.Unit

@Composable
fun PlayerStatsRoute(
    onBack: () -> Unit,
    onOpenAchievements: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerStatsViewModel = koinViewModel(),
    playersViewModel: PlayersViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by playersViewModel.uiState.collectAsStateWithLifecycle()
    val deleted = !state.loading && state.player == null
    LaunchedEffect(deleted) { if (deleted) onBack() }
    PlayerStatsScreen(
        state = state,
        onBack = onBack,
        onEdit = { state.player?.let { playersViewModel.openEditor(PlayerEditor.Edit(it)) } },
        onSelect = viewModel::select,
        onOpenAchievements = onOpenAchievements,
        onNewGame = onNewGame,
        modifier = modifier,
    )
    PlayerEditorWindow(editor, playersViewModel)
}

/** Statistiques d'un joueur : victoires, dernières places, succès, puis une par jeu. [initiallyOpen] : jeu déplié. */
@Composable
fun PlayerStatsScreen(
    state: PlayerStatsUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSelect: (ShownGame?) -> Unit,
    onOpenAchievements: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
    initiallyOpen: ShownGame? = null,
) {
    var open by rememberSaveable { mutableStateOf(initiallyOpen?.key) }
    val player = state.player ?: return
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") { Header(player, state.roundsPlayed, onBack, onEdit) }
        item(key = "games") { StatsGameChoice(state.choices, state.selected, onSelect) }
        if (state.games.isEmpty()) {
            item(key = "empty") {
                EmptyPage(
                    picture = Res.drawable.icon_crown,
                    title = stringResource(Res.string.stats_empty_title),
                    text = stringResource(Res.string.stats_empty),
                    onNewGame = onNewGame,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            item(key = "achievements") { AchievementsCard(state.achievements, onOpenAchievements) }
            return@LazyColumn
        }
        item(key = "wins") { WinsCard(state.summary) }
        if (state.summary.places.isNotEmpty()) {
            item(key = "places") { RecentPlacesCard(state.summary.recent, showGames = state.selected == null) }
        }
        item(key = "achievements") { AchievementsCard(state.achievements, onOpenAchievements) }
        items(state.games, key = { it.game.key }) { stats ->
            GameStatsCard(
                stats = stats,
                now = state.now,
                // Un seul jeu : ses victoires et sa place moyenne sont déjà au-dessus, et son détail est toujours là.
                alone = state.selected != null,
                open = open == stats.game.key,
                onToggle = { open = stats.game.key.takeIf { open != it } },
            )
        }
    }
}

@Composable
private fun Header(player: PlayerRowUi, rounds: Int, onBack: () -> Unit, onEdit: () -> Unit) {
    ScreenHeader(
        title = player.name,
        onBack = onBack,
        icon = {
            PlayerAvatar(
                player.name,
                player.colorIndex,
                Modifier.padding(end = 12.dp),
                size = 52.dp,
                icon = player.icon,
            )
        },
        actions = { HeaderPenButton(stringResource(Res.string.players_edit, player.name), onClick = onEdit) },
        subtitle = {
            HeaderInfo(
                pluralStringResource(Res.plurals.games_count, player.gamesPlayed, player.gamesPlayed) +
                    " · " + pluralStringResource(Res.plurals.rounds_count, rounds, rounds),
            )
        },
    )
}
