package com.leclaude.tableurplus.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.TimeSource
import com.leclaude.tableurplus.core.launchAction
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameLifecycle
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.series.SeriesChoice
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.feature.counter.game.CounterEndAction
import com.leclaude.tableurplus.feature.counter.game.CounterEndRequest
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetAction
import com.leclaude.tableurplus.feature.papayoo.game.PapayooTargetRequest
import com.leclaude.tableurplus.feature.series.SeriesOptionUi
import com.leclaude.tableurplus.feature.series.SeriesPicker
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndAction
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndRequest
import com.leclaude.tableurplus.ui.games.PlayableGame
import com.leclaude.tableurplus.ui.games.ShownGame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Une fonction par geste de l'écran.
// Paramètres : toutes les parties, le dépôt de chaque jeu pour copier une partie, les joueurs, les séries, les échecs.
@Suppress("TooManyFunctions", "LongParameterList") // Voir ci-dessus.
class HistoryViewModel(
    allGamesRepository: AllGamesRepository,
    private val papayooRepository: PapayooRepository,
    private val skyjoRepository: SkyjoRepository,
    private val counterRepository: CounterRepository,
    private val skullKingRepository: SkullKingRepository,
    playerRepository: PlayerRepository,
    private val seriesRepository: SeriesRepository,
    private val errors: ActionErrors,
    timeSource: TimeSource,
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter())
    private val copyRequest = MutableStateFlow(CopyRequest())
    private val seriesRequest = MutableStateFlow<SeriesRequest?>(null)

    /** Copie à ouvrir après une duplication ; remise à null par [onNavigated]. */
    private val _openCopy = MutableStateFlow<Pair<PlayableGame, Long>?>(null)
    val openCopy: StateFlow<Pair<PlayableGame, Long>?> = _openCopy.asStateFlow()

    val uiState: StateFlow<HistoryUiState> =
        combine(
            allGamesRepository.observeGames().map(GameSummaries::of),
            playerRepository.observePlayers(),
            seriesRepository.observeSeries(),
            filter,
            combine(copyRequest, seriesRequest, ::Pair),
        ) { games, players, series, filter, (request, picking) ->
            val now = timeSource.now()
            HistoryUiState(
                loading = false,
                now = now,
                filter = filter,
                hasGames = games.isNotEmpty(),
                months = HistoryUiMapper.map(games, players, filter, now, series),
                targetRequest = request.target,
                endRequest = request.end,
                counterEndRequest = request.counterEnd?.second,
                seriesPicker = picking?.let {
                    HistorySeriesPickerUi(it.game, SeriesPicker.options(series, it.game.played, it.choice))
                },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HistoryUiState())

    fun setQuery(query: String) = filter.update { it.copy(query = query) }

    /** Ne montre que [game] ; touché de nouveau, tous les jeux. */
    fun toggleGame(game: PlayableGame) = filter.update { it.copy(game = game.takeIf { _ -> it.game != game }) }

    fun setStatus(status: HistoryStatus) = filter.update { it.copy(status = status) }

    /**
     * Papayoo : la cible de la copie est toujours demandée. Skyjo et compteurs : seulement si la fin est
     * déjà atteinte. Skull King : rien à demander, une manche s'ajoute au besoin.
     */
    fun duplicate(game: PlayableGame, gameId: Long) {
        launchAction(errors) {
            when (game) {
                PlayableGame.PAPAYOO -> papayooRepository.observeGame(gameId).first()?.let {
                    val minimum = PapayooGameLifecycle.minimumTarget(it.progress)
                    val request = PapayooTargetRequest(gameId, PapayooTargetAction.DUPLICATE, it.target, minimum)
                    copyRequest.value = CopyRequest(target = request)
                }

                PlayableGame.SKYJO -> skyjoRepository.observeGame(gameId).first()?.let {
                    val request = SkyjoEndRequest.of(it, SkyjoEndAction.DUPLICATE)
                    if (request ==
                        null
                    ) {
                        copySkyjo(gameId, end = null)
                    } else {
                        copyRequest.value = CopyRequest(end = request)
                    }
                }

                PlayableGame.COUNTER -> counterRepository.observeGame(gameId).first()?.let {
                    val request = CounterEndRequest.of(it, CounterEndAction.DUPLICATE)
                    if (request == null) {
                        copyCounter(gameId, end = null)
                    } else {
                        copyRequest.value = CopyRequest(counterEnd = gameId to request)
                    }
                }

                PlayableGame.SKULL_KING ->
                    _openCopy.value = PlayableGame.SKULL_KING to skullKingRepository.duplicateGame(gameId)
            }
        }
    }

    fun confirmTarget(target: Int) {
        val request = copyRequest.value.target ?: return
        dismissCopy()
        launchAction(errors) {
            _openCopy.value = PlayableGame.PAPAYOO to papayooRepository.duplicateGame(request.gameId, target)
        }
    }

    fun confirmEnd(end: SkyjoGameEnd) {
        val request = copyRequest.value.end ?: return
        dismissCopy()
        launchAction(errors) { copySkyjo(request.gameId, end) }
    }

    fun confirmCounterEnd(end: CounterEnd) {
        val (gameId, _) = copyRequest.value.counterEnd ?: return
        dismissCopy()
        launchAction(errors) { copyCounter(gameId, end) }
    }

    fun dismissCopy() {
        copyRequest.value = CopyRequest()
    }

    /** Ouvre le choix des séries d'une partie, avec les siennes cochées. */
    fun editSeries(game: ShownGame, gameId: Long) {
        launchAction(errors) {
            val current = SeriesPicker.current(seriesRepository.observeSeries().first(), gameId)
            seriesRequest.value = SeriesRequest(game, gameId, current)
        }
    }

    fun toggleSeries(option: SeriesOptionUi) =
        seriesRequest.update { it?.copy(choice = SeriesPicker.toggle(it.choice, option)) }

    fun createSeries(name: String) {
        launchAction(errors) {
            val series = seriesRepository.observeSeries().first()
            seriesRequest.update { it?.copy(choice = SeriesPicker.create(it.choice, name, series, it.game.played)) }
        }
    }

    /** Ferme le choix des séries et l'enregistre. */
    fun closeSeries() {
        val request = seriesRequest.value ?: return
        seriesRequest.value = null
        launchAction(errors) { seriesRepository.setSeries(request.gameId, request.choice) }
    }

    fun onNavigated() {
        _openCopy.value = null
    }

    private suspend fun copySkyjo(gameId: Long, end: SkyjoGameEnd?) {
        _openCopy.value = PlayableGame.SKYJO to skyjoRepository.duplicateGame(gameId, end)
    }

    private suspend fun copyCounter(gameId: Long, end: CounterEnd?) {
        _openCopy.value = PlayableGame.COUNTER to counterRepository.duplicateGame(gameId, end)
    }

    /** Question à poser avant de copier une partie, selon le jeu ; [counterEnd] : la partie, puis la question. */
    private data class CopyRequest(
        val target: PapayooTargetRequest? = null,
        val end: SkyjoEndRequest? = null,
        val counterEnd: Pair<Long, CounterEndRequest>? = null,
    )

    private data class SeriesRequest(val game: ShownGame, val gameId: Long, val choice: SeriesChoice)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
