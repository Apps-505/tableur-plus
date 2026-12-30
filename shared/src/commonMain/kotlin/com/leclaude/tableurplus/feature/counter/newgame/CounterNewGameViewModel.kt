package com.leclaude.tableurplus.feature.counter.newgame

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.feature.newgame.NewGameSeries
import com.leclaude.tableurplus.feature.newgame.NewGameStart
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.players.saveName
import com.leclaude.tableurplus.feature.series.SeriesOptionUi
import com.leclaude.tableurplus.feature.series.SeriesPicker
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.feature.setup.movedTo
import com.leclaude.tableurplus.feature.setup.shifted
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Préparation d'une partie : compteur, joueurs, fin et séries. Chaque compteur et chaque point de départ garde ses
 * changements quand on passe de l'un à l'autre.
 */
@Suppress("TooManyFunctions") // Une fonction par geste de l'écran.
class CounterNewGameViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val playerRepository: PlayerRepository,
    private val counterRepository: CounterRepository,
    private val seriesRepository: SeriesRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    /** Points de départ d'un compteur ; [source] null : il n'a aucune partie. */
    private data class Preparation(
        val source: SettingsSource? = null,
        val previous: SettingsSource = SettingsSource.LAST_GAME,
        val forms: Map<SettingsSource, CounterNewGameForm> = mapOf(SettingsSource.BLANK to CounterNewGameForm()),
    ) {
        val current: SettingsSource get() = source ?: SettingsSource.BLANK
        val form: CounterNewGameForm get() = forms.getValue(current)
    }

    private data class State(
        val loading: Boolean = true,
        val counterId: Long? = null,
        val preparations: Map<Long, Preparation> = emptyMap(),
        val panel: CounterNewGamePanel? = null,
        val newPlayerDialog: Boolean = false,
        val nameError: NameError? = null,
        val creating: Boolean = false,
        val createdGameId: Long? = null,
    ) {
        val preparation: Preparation get() = preparations[counterId] ?: Preparation()
    }

    /** Partie terminée d'où vient « Rejouer », si c'est celle d'un compteur. */
    private val replayedId: Long? = savedStateHandle.get<Long>(NewGameStart.GAME_ID)
        ?.takeIf { NewGameStart(savedStateHandle).game == PlayableGame.COUNTER }

    private val state = MutableStateFlow(State())

    val uiState: StateFlow<CounterNewGameUiState> =
        combine(
            playerRepository.observePlayers(),
            counterRepository.observeCounters(),
            seriesRepository.observeSeries(),
            state,
        ) { players, counters, series, current -> current.toUi(players, counters.map { it.counter }, series) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, CounterNewGameUiState())

    init {
        viewModelScope.launch {
            firstCounter()?.let { choose(it) }
            state.update { it.copy(loading = false) }
            // Compteur choisi supprimé, ou premier compteur créé : prend le dernier utilisé.
            counterRepository.observeCounters().collect { all ->
                val ids = all.map { it.counter.id }
                if (state.value.counterId !in ids) {
                    state.update { it.copy(counterId = null) }
                    ids.firstOrNull()?.let { choose(it) }
                }
            }
        }
    }

    /** Compteur de la partie qu'on rejoue, de la série dont on joue la « Partie suivante », ou dernier utilisé. */
    private suspend fun firstCounter(): Long? {
        val replayed = replayedId?.let { counterRepository.observeGame(it).first()?.counter?.id }
        val nextOf = savedStateHandle.get<Long>(NewGameSeries.SERIES_ID)
        return replayed
            ?: seriesRepository.observeSeries().first().firstOrNull { it.id == nextOf }?.game?.counter
            ?: counterRepository.observeCounters().first().firstOrNull()?.counter?.id
    }

    /** Choisit un compteur ; la première fois, prépare ses points de départ. */
    private suspend fun choose(counterId: Long) {
        val prepared = state.value.preparations[counterId] ?: prepare(counterId)
        state.update { it.copy(counterId = counterId, preparations = it.preparations + (counterId to prepared)) }
    }

    private suspend fun prepare(counterId: Long): Preparation {
        val allSeries = seriesRepository.observeSeries().first()
        val series =
            NewGameSeries(allSeries, playedGame(counterId), savedStateHandle.get<Long>(NewGameSeries.SERIES_ID))
        val ofCounter = counterRepository.observeGames().first().filter { it.counter.id == counterId }
        // La partie qu'on rejoue ne concerne que son compteur.
        val replayed = ofCounter.firstOrNull { it.id == replayedId }
        val last = replayed ?: ofCounter
            .filter { series.canStartFrom(it.id) }
            .maxWithOrNull(compareBy({ it.lastActivityAt }, { it.createdAt }))
        val blank = SettingsSource.BLANK to CounterNewGameForm(series = series.blank)
        if (last == null) return Preparation(forms = mapOf(blank))
        val source = if (replayed == null) SettingsSource.LAST_GAME else SettingsSource.SAME_GAME
        // « Rejouer » reprend la fin de la partie ; sinon, le compteur propose la sienne (docs/REGLES.md).
        val form = CounterNewGameForm(
            players = last.players,
            end = replayed?.progress?.setup?.end,
            series = series.after(last.id),
        )
        return Preparation(source, previous = source, forms = mapOf(blank, source to form))
    }

    private fun playedGame(counterId: Long) = PlayedGame(GameType.COUNTER, counterId)

    private fun State.toUi(
        players: List<Player>,
        counters: List<Counter>,
        allSeries: List<Series>,
    ): CounterNewGameUiState {
        val byId = players.associateBy { it.id }
        val counter = counters.firstOrNull { it.id == counterId }
        val form = preparation.form
        return CounterNewGameUiState(
            loading = loading,
            counters = counters,
            counter = counter,
            source = preparation.source,
            previous = preparation.previous,
            form = form,
            end = form.end ?: counter?.end,
            seats = form.players.mapIndexedNotNull { index, id ->
                byId[id]?.let { SeatedPlayer(it, index, colorIndex = index) }
            },
            available = players.filter { it.id !in form.players },
            series = counter?.let { SeriesPicker.options(allSeries, playedGame(it.id), form.series) }.orEmpty(),
            panel = panel,
            newPlayerDialog = newPlayerDialog,
            nameError = nameError,
            creating = creating,
            createdGameId = createdGameId,
        )
    }

    fun selectCounter(counterId: Long) {
        viewModelScope.launch { choose(counterId) }
    }

    fun selectSource(source: SettingsSource) =
        updatePreparation { if (it.source != null && source in it.forms) it.copy(source = source) else it }

    fun openPanel(panel: CounterNewGamePanel) = state.update { it.copy(panel = panel) }

    fun closePanel() = state.update { it.copy(panel = null) }

    fun seat(playerId: PlayerId) =
        updateForm { if (playerId in it.players) it else it.copy(players = it.players + playerId) }

    fun unseat(playerId: PlayerId) = updateForm { it.copy(players = it.players - playerId) }

    /** Déplace [playerId] à la place occupée par [targetId] (glisser-déposer). */
    fun moveSeat(playerId: PlayerId, targetId: PlayerId) =
        updateForm { it.copy(players = it.players.movedTo(playerId, targetId)) }

    /** Déplace [playerId] d'une place ([offset] = −1 vers le haut, +1 vers le bas). */
    fun shiftSeat(playerId: PlayerId, offset: Int) =
        updateForm { it.copy(players = it.players.shifted(playerId, offset)) }

    fun setEnd(end: CounterEnd) = updateForm { it.copy(end = end) }

    fun toggleSeries(option: SeriesOptionUi) = updateForm { it.copy(series = SeriesPicker.toggle(it.series, option)) }

    fun createSeries(name: String) {
        val counterId = state.value.counterId ?: return
        viewModelScope.launch {
            val all = seriesRepository.observeSeries().first()
            updateForm { it.copy(series = SeriesPicker.create(it.series, name, all, playedGame(counterId))) }
        }
    }

    fun showNewPlayerDialog(show: Boolean) = state.update { it.copy(newPlayerDialog = show, nameError = null) }

    /** Crée le joueur et le place à la table ; nom refusé : la fenêtre reste ouverte avec le message. */
    fun addNewPlayer(name: String, icon: String) {
        viewModelScope.launch {
            val error = saveName { playerRepository.addPlayer(name, icon).onSuccess { seat(it.id) } }
            state.update { it.copy(newPlayerDialog = error != null, nameError = error) }
        }
    }

    fun start() {
        val ready = uiState.value.takeIf { it.canStart } ?: return
        val form = ready.form
        state.update { it.copy(creating = true) }
        viewModelScope.launch {
            val started = errors.guard {
                val counter = checkNotNull(ready.counter)
                val gameId = counterRepository.createGame(counter.id, form.players, form.end ?: counter.end)
                // La partie existe déjà : un échec ici est signalé, mais ne doit pas la faire créer deux fois.
                if (!form.series.isEmpty) errors.guard { seriesRepository.setSeries(gameId, form.series) }
                state.update { it.copy(creating = false, createdGameId = gameId) }
            }
            if (!started) state.update { it.copy(creating = false) }
        }
    }

    private fun updateForm(change: (CounterNewGameForm) -> CounterNewGameForm) =
        updatePreparation { it.copy(forms = it.forms + (it.current to change(it.form))) }

    private fun updatePreparation(change: (Preparation) -> Preparation) = state.update { current ->
        val counterId = current.counterId ?: return@update current
        current.copy(preparations = current.preparations + (counterId to change(current.preparation)))
    }
}
