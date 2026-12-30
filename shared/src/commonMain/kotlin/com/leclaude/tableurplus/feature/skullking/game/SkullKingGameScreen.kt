package com.leclaude.tableurplus.feature.skullking.game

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
import com.leclaude.tableurplus.resources.game_finish
import com.leclaude.tableurplus.resources.game_next_round
import com.leclaude.tableurplus.resources.history_duplicate
import com.leclaude.tableurplus.resources.ic_duplicate
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.resources.skull_king_next_deal
import com.leclaude.tableurplus.resources.skull_king_rounds_out_of
import com.leclaude.tableurplus.resources.skull_king_tie_break
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SkullKingGameRoute(
    onBack: () -> Unit,
    onEnterRound: () -> Unit,
    onCorrectLastRound: () -> Unit,
    onOpenCopy: (Long) -> Unit,
    onOpenSeries: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onHome: () -> Unit = {},
    onReplay: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    viewModel: SkullKingGameViewModel = koinViewModel(),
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
    SkullKingGameScreen(
        state = state,
        actions = SkullKingGameActions(
            onBack = onBack,
            onEnterRound = onEnterRound,
            onCorrectLastRound = onCorrectLastRound,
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
        ),
        modifier = modifier,
        earned = earned,
        series = { GameSeriesLinks(onOpenSeries) },
        backup = { GameBackup() },
    )
}

private enum class OpenDialog { RULES, FINISH }

/**
 * Partie : [series] sous le titre, [backup] sous le gagnant, succès [earned] dans le classement et sous les
 * boutons, manche suivante, classement, progression, manches et fin de partie.
 */
@Composable
fun SkullKingGameScreen(
    state: SkullKingGameUiState,
    actions: SkullKingGameActions,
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
                GameHeader(
                    game = PlayableGame.SKULL_KING,
                    createdAt = game.createdAt,
                    info = progressText(game),
                    onBack = actions.onBack,
                    onRules = { dialog = OpenDialog.RULES },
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
                item(key = "next") { NextRound(game, actions) }
            }
            item(key = "ranking") { SkullKingRankingCard(game, earned) }
            if (game.finished) item(key = "replay") { AfterGame(game, actions) }
            if (earned.isNotEmpty()) item(key = "achievements") { GameAchievementsCard(earned) }
            if (game.rounds.isNotEmpty()) {
                item(key = "chart") {
                    // Aucun score à atteindre : pas de limite sur le graphe.
                    ScoreProgressCard(
                        gameId = game.gameId,
                        allSeries = game.series,
                        limit = null,
                        limitTexts = ChartLimitTexts(above = "", show = ""),
                        selected = selected,
                        onSelect = { selected = it },
                    )
                }
                item(key = "rounds") { SkullKingRoundsCard(game, actions.onCorrectLastRound) }
            }
            if (!game.finished && game.rounds.isNotEmpty()) {
                item(key = "actions") { OtherActions({ dialog = OpenDialog.FINISH }, actions.onDuplicate) }
            }
            item(key = "delete") { DeleteGameButton(actions.onDelete) }
        }
    }
    if (game != null) {
        val close = { dialog = null }
        when (dialog) {
            OpenDialog.RULES -> SkullKingRulesDialog(game.variants, game.players.size, onDismiss = close)
            OpenDialog.FINISH -> FinishDialog(actions.onFinish, onDismiss = close)
            null -> Unit
        }
    }
}

/** « 5 manches sur 10 » ; « 5 manches » une fois la partie terminée. */
@Composable
private fun progressText(game: SkullKingGameUi): String {
    val played = game.rounds.size
    return if (game.finished) {
        pluralStringResource(Res.plurals.rounds_count, played, played)
    } else {
        pluralStringResource(Res.plurals.skull_king_rounds_out_of, played, played, game.roundCount)
    }
}

/** Action principale, en haut, avec ce qu'il faut annoncer : cartes, donneur et premier joueur. */
@Composable
private fun NextRound(game: SkullKingGameUi, actions: SkullKingGameActions) {
    val next = game.next
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RoundButtons(
            label = stringResource(Res.string.game_next_round, next.number),
            onNext = actions.onEnterRound,
            played = game.rounds.size,
            onCorrect = actions.onCorrectLastRound,
        )
        Text(
            text = pluralStringResource(
                Res.plurals.skull_king_next_deal,
                next.cards,
                next.cards,
                next.dealer,
                next.starter,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Suite d'une partie terminée ; à égalité en tête, le départage remplace « Reprendre », qui ferait la même chose. */
@Composable
private fun AfterGame(game: SkullKingGameUi, actions: SkullKingGameActions) {
    if (!game.canTieBreak) return FinishedGameButtons(actions.finished)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FinishedGameButtons(actions.finished, resumable = false)
        SecondaryButton(
            label = stringResource(Res.string.skull_king_tie_break),
            onClick = actions.finished.onResume,
            modifier = Modifier.fillMaxWidth(),
        )
    }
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
