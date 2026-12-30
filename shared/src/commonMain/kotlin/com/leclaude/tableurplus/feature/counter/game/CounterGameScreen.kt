package com.leclaude.tableurplus.feature.counter.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.achievements.EarnedAchievementUi
import com.leclaude.tableurplus.feature.achievements.GameAchievementsCard
import com.leclaude.tableurplus.feature.achievements.GameAchievementsViewModel
import com.leclaude.tableurplus.feature.backup.GameBackup
import com.leclaude.tableurplus.feature.counter.form.CounterIcon
import com.leclaude.tableurplus.feature.counter.setup.counterEndLabel
import com.leclaude.tableurplus.feature.game.ChartLimitTexts
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.feature.game.DeleteGameButton
import com.leclaude.tableurplus.feature.game.FinishDialog
import com.leclaude.tableurplus.feature.game.FinishedBanner
import com.leclaude.tableurplus.feature.game.FinishedGameActions
import com.leclaude.tableurplus.feature.game.FinishedGameButtons
import com.leclaude.tableurplus.feature.game.GameHeader
import com.leclaude.tableurplus.feature.game.RoundButtons
import com.leclaude.tableurplus.feature.game.ScoreProgressCard
import com.leclaude.tableurplus.feature.game.ShowWinnerOnFinish
import com.leclaude.tableurplus.feature.series.GameSeriesLinks
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_chart_limit_above
import com.leclaude.tableurplus.resources.game_chart_target_above
import com.leclaude.tableurplus.resources.game_chart_zoom_limit
import com.leclaude.tableurplus.resources.game_chart_zoom_target
import com.leclaude.tableurplus.resources.game_enter_round
import com.leclaude.tableurplus.resources.game_finish
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.ic_duplicate
import com.leclaude.tableurplus.ui.components.SecondaryButton
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Long
import kotlin.Unit
import kotlin.collections.List

@Composable
fun CounterGameRoute(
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
    viewModel: CounterGameViewModel = koinViewModel(),
    achievementsViewModel: GameAchievementsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val earned by achievementsViewModel.earned.collectAsStateWithLifecycle()
    val openCopy by viewModel.openCopy.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    LaunchedEffect(openCopy) {
        openCopy?.let {
            viewModel.onNavigated()
            onOpenCopy(it)
        }
    }
    CounterGameScreen(
        state = state,
        actions = CounterGameActions(
            onBack = onBack,
            onEnterRound = onEnterRound,
            onCorrectLastRound = onCorrectLastRound,
            onEditGame = onEditGame,
            onFinish = viewModel::finishGame,
            onDuplicate = viewModel::duplicate,
            onDelete = viewModel::deleteGame,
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

private enum class OpenDialog { RULES, FINISH }

/**
 * Partie : [series] sous le titre, [backup] sous le gagnant, succès [earned] dans le classement et sous les boutons,
 * manche suivante, classement, progression, manches et fin de partie.
 */
@Composable
fun CounterGameScreen(
    state: CounterGameUiState,
    actions: CounterGameActions,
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
                item(key = "next") {
                    RoundButtons(
                        label = stringResource(Res.string.game_enter_round, game.rounds.size + 1),
                        onNext = actions.onEnterRound,
                        played = game.rounds.size,
                        onCorrect = actions.onCorrectLastRound,
                    )
                }
            }
            item(key = "ranking") { CounterRankingCard(game, earned) }
            if (game.finished) item(key = "replay") { FinishedGameButtons(actions.finished) }
            if (earned.isNotEmpty()) item(key = "achievements") { GameAchievementsCard(earned) }
            if (game.rounds.isNotEmpty()) {
                item(key = "chart") { ProgressCard(game, selected, onSelect = { selected = it }) }
                item(key = "rounds") { CounterRoundsCard(game, actions.onCorrectLastRound) }
            }
            if (!game.finished && game.rounds.isNotEmpty()) {
                item(key = "actions") { OtherActions({ dialog = OpenDialog.FINISH }, actions.onDuplicate) }
            }
            item(key = "delete") { DeleteGameButton(actions.onDelete) }
        }
    }
    state.endRequest?.let { CounterEndDialog(it, onConfirm = actions.onConfirmEnd, onDismiss = actions.onDismissEnd) }
    if (game != null) {
        val close = { dialog = null }
        when (dialog) {
            OpenDialog.RULES -> CounterRulesDialog(game.counter, game.end, onDismiss = close)
            OpenDialog.FINISH -> FinishDialog(actions.onFinish, onDismiss = close)
            null -> Unit
        }
    }
}

@Composable
private fun Header(game: CounterGameUi, actions: CounterGameActions, onDialog: (OpenDialog) -> Unit) {
    GameHeader(
        icon = { modifier, size -> CounterIcon(game.counter.icon, modifier, size, name = game.counter.name) },
        createdAt = game.createdAt,
        rounds = game.rounds.size,
        end = counterEndLabel(game.end, game.counter.order),
        finished = game.finished,
        onBack = actions.onBack,
        onRules = { onDialog(OpenDialog.RULES) },
        onEdit = actions.onEditGame,
    )
}

@Composable
private fun OtherActions(onFinish: () -> Unit, onDuplicate: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryButton(stringResource(Res.string.game_finish), onFinish, Modifier.fillMaxWidth())
        SecondaryButton(
            label = stringResource(Res.string.history_duplicate),
            onClick = onDuplicate,
            modifier = Modifier.fillMaxWidth(),
            icon = Res.drawable.ic_duplicate,
        )
    }
}

/** Progression des scores vers la cible ou la limite, s'il y en a une. */
@Composable
private fun ProgressCard(game: CounterGameUi, selected: Int?, onSelect: (Int?) -> Unit) {
    val target = game.target
    val highest = game.counter.order == ScoreOrder.HIGHEST_WINS
    val above = if (highest) Res.string.game_chart_target_above else Res.string.game_chart_limit_above
    ScoreProgressCard(
        gameId = game.gameId,
        allSeries = game.series,
        limit = target,
        limitTexts = ChartLimitTexts(
            above = target?.let { stringResource(above, it) }.orEmpty(),
            show = stringResource(if (highest) Res.string.game_chart_zoom_target else Res.string.game_chart_zoom_limit),
        ),
        selected = selected,
        onSelect = onSelect,
    )
}
