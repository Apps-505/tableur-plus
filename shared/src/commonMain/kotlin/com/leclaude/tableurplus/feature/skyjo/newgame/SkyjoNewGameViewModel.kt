package com.leclaude.tableurplus.feature.skyjo.newgame

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoNewGameSettings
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

/** Préparation d'une partie. Chaque point de départ garde ses changements quand on passe de l'un à l'autre. */
@Suppress("TooManyFunctions") // Une fonction par geste de l'écran.
class SkyjoNewGameViewModel(
    savedStateHandle: SavedStateHandle,
    private val playerRepository: PlayerRepository,
    private val skyjoRepository: SkyjoRepository,
    private val seriesRepository: SeriesRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private data class State(
        val loading: Boolean = true,
        val source: SettingsSource? = null,
        val previous: SettingsSource = SettingsSource.LAST_GAME,
        val forms: Map<SettingsSource, SkyjoNewGameForm> = mapOf(SettingsSource.BLANK to SkyjoNewGameForm.BLANK),
        val panel: SkyjoNewGamePanel? = null,
        val newPlayerDialog: Boolean = false,
        val nameError: NameError? = null,
        val creating: Boolean = false,
        val createdGameId: Long? = null,
    ) {
        val current: SettingsSource get() = source ?: SettingsSource.BLANK
        val form: SkyjoNewGameForm get() = forms.getValue(current)
    }

    private val state = MutableStateFlow(State())

    val uiState: StateFlow<SkyjoNewGameUiState> =
        combine(
            playerRepository.observePlayers(),
            seriesRepository.observeSeries(),
            state,
        ) { players, series, current -> current.toUi(players, series) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, SkyjoNewGameUiState())

    init {
        viewModelScope.launch {
            val start = NewGameStart(savedStateHandle)
            val source = start.sourceFor(PlayableGame.SKYJO)
            val series = NewGameSeries(
                all = seriesRepository.observeSeries().first(),
                game = GameType.SKYJO,
                nextOf = savedStateHandle.get<Long>(NewGameSeries.SERIES_ID),
            )
            val games = skyjoRepository.observeGames().first().filter {
                series.canStartFrom(it.id) && start.accepts(PlayableGame.SKYJO, it.id)
            }
            val last = SkyjoNewGameSettings.fromLast(games)?.let(SkyjoNewGameForm::of)
                ?.copy(series = SkyjoNewGameSettings.last(games)?.let { series.after(it.id) } ?: series.blank)
            updateForm { it.copy(series = series.blank) }
            state.update { current ->
                if (last == null) {
                    current.copy(loading = false)
                } else {
                    current.copy(
                        loading = false,
                        source = source,
                        previous = source,
                        forms = current.forms + (source to last),
                    )
                }
            }
        }
    }

    private fun State.toUi(players: List<Player>, allSeries: List<Series>): SkyjoNewGameUiState {
        val byId = players.associateBy { it.id }
        return SkyjoNewGameUiState(
            loading = loading,
            source = source,
            previous = previous,
            form = form,
            seats = form.players.mapIndexedNotNull { index, id ->
                byId[id]?.let { SeatedPlayer(it, index, colorIndex = index) }
            },
            available = players.filter { it.id !in form.players },
            series = SeriesPicker.options(allSeries, GameType.SKYJO, form.series),
            panel = panel,
            newPlayerDialog = newPlayerDialog,
            nameError = nameError,
            creating = creating,
            createdGameId = createdGameId,
        )
    }

    fun selectSource(source: SettingsSource) =
        state.update { if (it.source != null && source in it.forms) it.copy(source = source) else it }

    fun openPanel(panel: SkyjoNewGamePanel) = state.update { it.copy(panel = panel) }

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

    fun setSettings(settings: SkyjoGameSettings) = updateForm { it.copy(settings = settings) }

    fun toggleSeries(option: SeriesOptionUi) = updateForm { it.copy(series = SeriesPicker.toggle(it.series, option)) }

    fun createSeries(name: String) {
        viewModelScope.launch {
            val all = seriesRepository.observeSeries().first()
            updateForm { it.copy(series = SeriesPicker.create(it.series, name, all, GameType.SKYJO)) }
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
        if (!uiState.value.canStart) return
        val form = state.value.form
        val setup = form.setup ?: return
        state.update { it.copy(creating = true) }
        viewModelScope.launch {
            val started = errors.guard {
                val gameId = skyjoRepository.createGame(setup)
                // La partie existe déjà : un échec ici est signalé, mais ne doit pas la faire créer deux fois.
                if (!form.series.isEmpty) errors.guard { seriesRepository.setSeries(gameId, form.series) }
                state.update { it.copy(creating = false, createdGameId = gameId) }
            }
            if (!started) state.update { it.copy(creating = false) }
        }
    }

    private fun updateForm(change: (SkyjoNewGameForm) -> SkyjoNewGameForm) =
        state.update { it.copy(forms = it.forms + (it.current to change(it.form))) }
}
