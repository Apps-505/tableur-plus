package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.achievements.EarnedAchievementUi
import com.leclaude.tableurplus.feature.achievements.GameAchievementsCard
import com.leclaude.tableurplus.feature.achievements.GameAchievementsViewModel
import com.leclaude.tableurplus.feature.backup.GameBackup
import com.leclaude.tableurplus.feature.game.ChartLimitTexts
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.feature.game.DeleteGameButton
import com.leclaude.tableurplus.feature.game.DepartedCard
import com.leclaude.tableurplus.feature.game.FinishDialog
import com.leclaude.tableurplus.feature.game.FinishedBanner
import com.leclaude.tableurplus.feature.game.FinishedGameActions
import com.leclaude.tableurplus.feature.game.FinishedGameButtons
import com.leclaude.tableurplus.feature.game.GameHeader
import com.leclaude.tableurplus.feature.game.RulesButton
import com.leclaude.tableurplus.feature.game.ScoreProgressCard
import com.leclaude.tableurplus.feature.game.ShowWinnerOnFinish
import com.leclaude.tableurplus.feature.game.UndoDialog
import com.leclaude.tableurplus.feature.series.GameSeriesLinks
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoEndLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_chart_limit_above
import com.leclaude.tableurplus.resources.game_chart_zoom_limit
import com.leclaude.tableurplus.resources.game_enter_round
import com.leclaude.tableurplus.resources.game_finish
import com.leclaude.tableurplus.resources.game_who_is_second
import com.leclaude.tableurplus.resources.game_who_starts
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Int
import kotlin.Long
import kotlin.Unit

@Composable
fun SkyjoGameRoute(
    onBack: () -> Unit,
    onEnterRound: () -> Unit,
    onCorrectLastRound: () -> Unit,
    onEditGame: () -> Unit,
    onOpenCopy: (Long) -> Unit,
    onOpenSeries: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onHome: () -> Unit = {},
    onReplay: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    viewModel: SkyjoGameViewModel = koinViewModel(),
    achievementsViewModel: GameAchievementsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val earned by achievementsViewModel.earned.collectAsStateWithLifecycle()
    val openCopy by viewModel.openCopy.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    CloseWhenDeleted(deleted, onBack)
    LaunchedEffect(openCopy) {
        openCopy?.let {
            viewModel.onNavigated()
            onOpenCopy(it)
        }
    }
    SkyjoGameScreen(
        state = state,
        actions = SkyjoGameActions(
            onBack = onBack,
            onEnterRound = onEnterRound,
            onCorrectLastRound = onCorrectLastRound,
            onEditGame = onEditGame,
            onKitUsed = viewModel::setKitUsed,
            onFinish = viewModel::finishGame,
            onDuplicate = viewModel::duplicate,
            onDelete = viewModel::deleteGame,
            onDeleteLastRound = viewModel::deleteLastRound,
            finished = FinishedGameActions(
                onHome = onHome,
                onReplay = onReplay,
                onStats = onOpenStats,
                onResume = viewModel::resume,
                onDuplicate = viewModel::duplicate,
            ),
            onConfirmEnd = viewModel::confirmEnd,
            onDismissEnd = viewModel::dismissEnd,
        ),
        modifier = modifier,
        earned = earned,
        series = { GameSeriesLinks(onOpenSeries) },
        backup = { GameBackup() },
    )
}

private enum class OpenDialog { RULES, FINISH, UNDO }

/**
 * Partie : [series] sous le titre, [backup] sous le gagnant, succès [earned] dans le classement et sous les boutons,
 * manche suivante, classement, progression, manches et fin de partie.
 */
@Composable
fun SkyjoGameScreen(
    state: SkyjoGameUiState,
    actions: SkyjoGameActions,
    modifier: Modifier = Modifier,
    earned: List<EarnedAchievementUi> = emptyList(),
    backup: @Composable () -> Unit = {},
    series: @Composable () -> Unit = {},
) {
    var dialog by rememberSaveable { mutableStateOf<OpenDialog?>(null) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val game = state.game
    val listState = rememberLazyListState()
    if (game != null) ShowWinnerOnFinish(game.finished, listState)
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        if (game == null) return@Scaffold
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                Header(game, actions, onDialog = { dialog = it })
                series()
            }
            if (game.finished) {
                item(key = "finished") {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        FinishedBanner(game.winners)
                        backup()
                    }
                }
            } else {
                item(key = "next") { NextRound(game, actions.onEnterRound) }
            }
            item(key = "ranking") { SkyjoRankingCard(game, actions.onKitUsed, earned) }
            if (game.departed.isNotEmpty()) item(key = "departed") { DepartedCard(game.departed) }
            if (game.finished) item(key = "replay") { FinishedGameButtons(actions.finished) }
            if (earned.isNotEmpty()) item(key = "achievements") { GameAchievementsCard(earned) }
            if (game.rounds.isNotEmpty()) {
                item(key = "chart") { ProgressCard(game, selected, onSelect = { selected = it }) }
                item(key = "rounds") { SkyjoRoundsCard(game, actions.onCorrectLastRound) }
            }
            if (!game.finished && game.rounds.isNotEmpty()) {
                item(key = "actions") { OtherActions({ dialog = OpenDialog.FINISH }, actions.onDuplicate) }
            }
            item(key = "delete") { DeleteGameButton(actions.onDelete) }
        }
    }
    state.endRequest?.let { SkyjoEndDialog(it, onConfirm = actions.onConfirmEnd, onDismiss = actions.onDismissEnd) }
    if (game != null) {
        val close = { dialog = null }
        when (dialog) {
            OpenDialog.RULES -> SkyjoRulesDialog(game.settings, onDismiss = close)
            OpenDialog.FINISH -> FinishDialog(actions.onFinish, onDismiss = close)
            OpenDialog.UNDO -> UndoDialog(game.rounds.size, actions.onDeleteLastRound, onDismiss = close)
            null -> Unit
        }
    }
}

@Composable
private fun Header(game: SkyjoGameUi, actions: SkyjoGameActions, onDialog: (OpenDialog) -> Unit) {
    GameHeader(
        game = PlayableGame.SKYJO,
        createdAt = game.createdAt,
        rounds = game.rounds.size,
        end = skyjoEndLabel(game.settings.end),
        finished = game.finished,
        onBack = actions.onBack,
        onUndo = { onDialog(OpenDialog.UNDO) },
        onEdit = actions.onEditGame,
        extraAction = { RulesButton(onClick = { onDialog(OpenDialog.RULES) }) },
    )
}

/** Action principale, en haut : visible dès l'ouverture de la partie. */
@Composable
private fun NextRound(game: SkyjoGameUi, onEnterRound: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MainButton(stringResource(Res.string.game_enter_round, game.nextRound), onClick = onEnterRound)
        Text(
            text = listOfNotNull(
                stringResource(Res.string.game_who_starts),
                stringResource(Res.string.game_who_is_second).takeIf { game.settings.variants.meFirst },
            ).joinToString(" "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun OtherActions(onFinish: () -> Unit, onDuplicate: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryButton(stringResource(Res.string.game_finish), onFinish, Modifier.fillMaxWidth())
        SecondaryButton(stringResource(Res.string.history_duplicate), onDuplicate, Modifier.fillMaxWidth())
    }
}

/** Progression des scores vers la limite, s'il y en a une. */
@Composable
private fun ProgressCard(game: SkyjoGameUi, selected: Int?, onSelect: (Int?) -> Unit) {
    val limit = game.settings.pointLimit
    ScoreProgressCard(
        gameId = game.gameId,
        allSeries = game.series,
        limit = limit,
        limitTexts = ChartLimitTexts(
            above = limit?.let { stringResource(Res.string.game_chart_limit_above, it) }.orEmpty(),
            show = stringResource(Res.string.game_chart_zoom_limit),
        ),
        selected = selected,
        onSelect = onSelect,
    )
}
