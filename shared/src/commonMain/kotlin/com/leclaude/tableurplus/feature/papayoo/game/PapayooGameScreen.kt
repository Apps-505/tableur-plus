package com.leclaude.tableurplus.feature.papayoo.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.achievements.AchievementBadges
import com.leclaude.tableurplus.feature.achievements.EarnedAchievementUi
import com.leclaude.tableurplus.feature.achievements.GameAchievementsCard
import com.leclaude.tableurplus.feature.achievements.GameAchievementsViewModel
import com.leclaude.tableurplus.feature.backup.GameBackup
import com.leclaude.tableurplus.feature.game.ChangeLine
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import com.leclaude.tableurplus.feature.game.DeleteGameButton
import com.leclaude.tableurplus.feature.game.DepartedCard
import com.leclaude.tableurplus.feature.game.FinishDialog
import com.leclaude.tableurplus.feature.game.FinishedBanner
import com.leclaude.tableurplus.feature.game.FinishedGameActions
import com.leclaude.tableurplus.feature.game.FinishedGameButtons
import com.leclaude.tableurplus.feature.game.GameHeader
import com.leclaude.tableurplus.feature.game.RankingLine
import com.leclaude.tableurplus.feature.game.ResultCell
import com.leclaude.tableurplus.feature.game.RoundsTable
import com.leclaude.tableurplus.feature.game.RulesButton
import com.leclaude.tableurplus.feature.game.ShowWinnerOnFinish
import com.leclaude.tableurplus.feature.game.UndoDialog
import com.leclaude.tableurplus.feature.series.GameSeriesLinks
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_finish_now
import com.leclaude.tableurplus.resources.game_next_round
import com.leclaude.tableurplus.resources.game_target
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.points_remaining
import com.leclaude.tableurplus.ui.components.DealerLine
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.Unit
import kotlin.collections.List

@Composable
fun PapayooGameRoute(
    onBack: () -> Unit,
    onNextRound: () -> Unit,
    onEditLastRound: () -> Unit,
    modifier: Modifier = Modifier,
    onEditGame: () -> Unit = {},
    onOpenCopy: (Long) -> Unit = {},
    onOpenSeries: (Long) -> Unit = {},
    onHome: () -> Unit = {},
    onReplay: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    viewModel: PapayooGameViewModel = koinViewModel(),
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
    PapayooGameScreen(
        state = state,
        actions = PapayooGameActions(
            onBack = onBack,
            onNextRound = onNextRound,
            onEditLastRound = onEditLastRound,
            onEditGame = onEditGame,
            onFinish = viewModel::finishGame,
            onDelete = viewModel::deleteGame,
            onDeleteLastRound = viewModel::deleteLastRound,
            finished = FinishedGameActions(
                onHome = onHome,
                onReplay = onReplay,
                onStats = onOpenStats,
                onResume = viewModel::resume,
                onDuplicate = viewModel::duplicate,
            ),
            onDuplicate = viewModel::duplicate,
            onConfirmTarget = viewModel::confirmTarget,
            onDismissTarget = viewModel::dismissTarget,
        ),
        modifier = modifier,
        earned = earned,
        series = { GameSeriesLinks(onOpenSeries) },
        backup = { GameBackup() },
    )
}

/**
 * Partie : [series] sous le titre, [backup] sous le gagnant, succès [earned] dans le classement et sous les boutons,
 * manche suivante, vengeances possibles, classement, progression, manches et autres actions.
 */
@Composable
fun PapayooGameScreen(
    state: PapayooGameUiState,
    actions: PapayooGameActions,
    modifier: Modifier = Modifier,
    earned: List<EarnedAchievementUi> = emptyList(),
    backup: @Composable () -> Unit = {},
    series: @Composable () -> Unit = {},
) {
    var confirmFinish by rememberSaveable { mutableStateOf(false) }
    var confirmUndo by rememberSaveable { mutableStateOf(false) }
    var showRules by rememberSaveable { mutableStateOf(false) }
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
                GameHeader(
                    game = PlayableGame.PAPAYOO,
                    createdAt = game.createdAt,
                    rounds = game.rounds.size,
                    end = stringResource(Res.string.game_target, game.target),
                    finished = game.finished,
                    onBack = actions.onBack,
                    onUndo = { confirmUndo = true },
                    onEdit = actions.onEditGame,
                    extraAction = { RulesButton(onClick = { showRules = true }) },
                )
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
                item(key = "next") { NextRound(game, actions.onNextRound) }
            }
            if (game.revenges.isNotEmpty()) {
                item(key = "revenges") { PapayooRevengesCard(game.revenges, game.players) }
            }
            item(key = "ranking") { RankingCard(game, earned) }
            if (game.finished) {
                item(key = "replay") {
                    FinishedGameButtons(actions.finished)
                }
            }
            if (earned.isNotEmpty()) item(key = "achievements") { GameAchievementsCard(earned) }
            if (game.rounds.isNotEmpty()) {
                item(key = "chart") {
                    PapayooProgressCard(game, selected = selected, onSelect = { selected = it })
                }
                item(key = "rounds") { RoundsCard(game, onEditLastRound = actions.onEditLastRound) }
            }
            if (!game.finished && game.rounds.isNotEmpty()) {
                item(key = "actions") { OtherActions({ confirmFinish = true }, actions.onDuplicate) }
            }
            item(key = "delete") { DeleteGameButton(actions.onDelete) }
        }
    }
    state.targetRequest?.let { request ->
        PapayooTargetDialog(request, onConfirm = actions.onConfirmTarget, onDismiss = actions.onDismissTarget)
    }
    if (showRules && game != null) PapayooRulesDialog(game.rules, onDismiss = { showRules = false })
    if (confirmFinish) FinishDialog(actions.onFinish, onDismiss = { confirmFinish = false })
    if (confirmUndo && game != null) {
        UndoDialog(game.rounds.size, actions.onDeleteLastRound, onDismiss = { confirmUndo = false })
    }
}

@Composable
private fun RankingCard(game: PapayooGameUi, earned: List<EarnedAchievementUi>) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                game.ranking.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider()
                    RankingLine(
                        place = row.place,
                        name = row.name,
                        colorIndex = row.colorIndex,
                        lastRound = row.lastRound,
                        total = row.total,
                        winner = game.finished && row.place == 1,
                        badges = { AchievementBadges(earned, row.playerId) },
                    ) {
                        if (row.remaining > 0) {
                            Text(
                                text = pluralStringResource(
                                    Res.plurals.points_remaining,
                                    row.remaining,
                                    row.remaining,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        // Joueurs partis en cours de partie : hors classement.
        if (game.departed.isNotEmpty()) DepartedCard(game.departed)
    }
}

@Composable
private fun RoundsCard(game: PapayooGameUi, onEditLastRound: () -> Unit) {
    RoundsTable(
        players = game.players,
        rounds = game.rounds.size,
        onCorrect = onEditLastRound,
        before = { round ->
            game.changes.firstOrNull { it.beforeRound == round }?.let { change ->
                ChangeLine(round, change.items.map { papayooChangeText(it) })
            }
        },
        after = { round -> game.rounds[round - 1].revenge?.let { PapayooRevengeLine(it, game.players) } },
    ) { round, player -> ResultCell(game.rounds[round - 1].results[player]) }
}

/** Action principale, en haut : visible dès l'ouverture de la partie. */
@Composable
private fun NextRound(game: PapayooGameUi, onNextRound: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MainButton(stringResource(Res.string.game_next_round, game.nextRound), onClick = onNextRound)
        DealerLine(game.nextDealer, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun OtherActions(onFinish: () -> Unit, onDuplicate: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryButton(stringResource(Res.string.game_finish_now), onFinish, Modifier.fillMaxWidth())
        SecondaryButton(stringResource(Res.string.history_duplicate), onDuplicate, Modifier.fillMaxWidth())
    }
}
