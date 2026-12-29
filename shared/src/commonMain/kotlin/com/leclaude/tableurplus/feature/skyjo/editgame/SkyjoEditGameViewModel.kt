package com.leclaude.tableurplus.feature.skyjo.editgame

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.trySave
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.players.saveName
import com.leclaude.tableurplus.feature.setup.movedTo
import com.leclaude.tableurplus.feature.setup.shifted
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameViewModel
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryLogic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress

/** Écran « Modifier la partie » : la saisie reste locale jusqu'à l'enregistrement. */
@Suppress("TooManyFunctions") // Une fonction par geste de l'écran.
class SkyjoEditGameViewModel(
    savedStateHandle: SavedStateHandle,
    private val playerRepository: PlayerRepository,
    private val skyjoRepository: SkyjoRepository,
) : ViewModel() {

    private val gameId: Long =
        requireNotNull(savedStateHandle.get<Long>(SkyjoGameViewModel.GAME_ID)) { "gameId manquant" }

    private val form = MutableStateFlow<SkyjoEditGameForm?>(null)
    private val screen = MutableStateFlow(SkyjoEditGameUiState(loading = false))

    /** Lue une seule fois : la partie ne change pas pendant que l'écran est ouvert. */
    private val game = MutableStateFlow<SkyjoSavedGame?>(null)
    private val missing = MutableStateFlow(false)

    val uiState: StateFlow<SkyjoEditGameUiState> =
        combine(game, missing, playerRepository.observePlayers(), form, screen) {
                current,
                missing,
                known,
                form,
                local,
            ->
            if (current == null || form == null) return@combine SkyjoEditGameUiState(loading = !missing)
            local.copy(edit = SkyjoEditGameLogic.map(form, current, known))
        }.stateIn(viewModelScope, SharingStarted.Eagerly, SkyjoEditGameUiState())

    init {
        viewModelScope.launch {
            // Partie terminée : rien à modifier (l'écran de la partie ne propose pas de l'ouvrir).
            val current = skyjoRepository.observeGame(gameId).first()?.takeIf { !it.isFinished }
            if (current == null) {
                missing.value = true
                return@launch
            }
            form.value = SkyjoEditGameLogic.initialForm(current)
            game.value = current
        }
    }

    fun seat(playerId: PlayerId) = updateForm { it.copy(seated = it.seated + playerId) }

    fun unseat(playerId: PlayerId) = updateForm { it.copy(seated = it.seated - playerId) }

    /** Déplace [playerId] d'une place ([offset] = −1 vers le haut, +1 vers le bas). */
    fun shiftSeat(playerId: PlayerId, offset: Int) = updateForm {
        it.copy(seated = it.seated.shifted(playerId, offset))
    }

    fun moveSeat(playerId: PlayerId, targetId: PlayerId) = updateForm {
        it.copy(seated = it.seated.movedTo(playerId, targetId))
    }

    fun setArrival(playerId: PlayerId, text: String) = updateForm {
        it.copy(
            arrivals = it.arrivals + (playerId to SkyjoRoundEntryLogic.clean(text, SkyjoEditGameLogic.ARRIVAL_DIGITS)),
        )
    }

    fun setSettings(settings: SkyjoGameSettings) = updateForm { it.copy(settings = settings) }

    fun showNewPlayerDialog(show: Boolean) = screen.update { it.copy(newPlayerDialog = show, nameError = null) }

    /** Crée le joueur et le fait arriver dans la partie ; en cas d'erreur, la fenêtre reste ouverte. */
    fun addNewPlayer(name: String, icon: String? = null) {
        viewModelScope.launch {
            val error = saveName { playerRepository.addPlayer(name, icon).onSuccess { seat(it.id) } }
            screen.update { it.copy(newPlayerDialog = error != null, nameError = error) }
        }
    }

    /** Enregistre la modification ; l'écran se ferme ensuite, ou garde la saisie et prévient en cas d'échec. */
    fun save() {
        val state = uiState.value
        if (state.saving || state.edit?.canSave != true) return
        val edit = SkyjoEditGameLogic.toEdit(checkNotNull(form.value), checkNotNull(game.value))
        screen.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            val saved = trySave { skyjoRepository.editGame(gameId, edit) }
            screen.update { it.copy(saving = false, saved = saved, saveFailed = !saved) }
        }
    }

    private fun updateForm(change: (SkyjoEditGameForm) -> SkyjoEditGameForm) = form.update { it?.let(change) }
}
