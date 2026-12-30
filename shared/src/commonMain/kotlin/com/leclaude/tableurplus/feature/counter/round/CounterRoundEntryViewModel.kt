package com.leclaude.tableurplus.feature.counter.round

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.trySave
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CounterRoundEntryViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val counterRepository: CounterRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }
    private val correcting: Boolean = savedStateHandle.get<Boolean>(CORRECTION) ?: false

    /** Manche saisie : ses joueurs, dans l'ordre de la table, et leurs totaux avant elle. */
    private data class Target(val number: Int, val players: List<PlayerId>, val totals: Map<PlayerId, Int>)

    private data class SaveState(val saving: Boolean = false, val saved: Boolean = false, val failed: Boolean = false)

    /** Lue une seule fois : la manche saisie ne change pas pendant que l'écran est ouvert. */
    private val target = MutableStateFlow<Target?>(null)
    private val missing = MutableStateFlow(false)
    private val scores = MutableStateFlow<Map<PlayerId, String>>(emptyMap())
    private val saveState = MutableStateFlow(SaveState())

    /** Enregistrement au fil de la saisie d'une nouvelle manche ; null en correction. */
    private var autoSave: Job? = null
    private var savedDraft: CounterRoundDraft = CounterRoundDraft.EMPTY

    val uiState: StateFlow<CounterRoundEntryUiState> =
        combine(target, missing, playerRepository.observePlayers(), scores, saveState) {
                target,
                missing,
                players,
                scores,
                save,
            ->
            if (target == null) return@combine CounterRoundEntryUiState(loading = !missing)
            val names = players.associate { it.id to it.name }
            CounterRoundEntryUiState(
                loading = false,
                entry = CounterRoundEntryUi(
                    roundNumber = target.number,
                    correcting = correcting,
                    seats = target.players.mapIndexed { index, id ->
                        CounterSeatUi(
                            id = id,
                            name = names[id].orEmpty(),
                            colorIndex = index,
                            totalBefore = target.totals.getValue(id),
                            text = scores[id].orEmpty(),
                        )
                    },
                    saving = save.saving,
                    saved = save.saved,
                    saveFailed = save.failed,
                ),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, CounterRoundEntryUiState())

    init {
        viewModelScope.launch {
            val game = counterRepository.observeGame(gameId).first()
            if (game == null || (correcting && game.records.isEmpty())) {
                missing.value = true
                return@launch
            }
            if (correcting) correctLast(game) else enterNext(game)
        }
    }

    private fun correctLast(game: CounterSavedGame) {
        val last = game.progress.rounds.last()
        scores.value = CounterRoundEntryLogic.texts(last.record.scores)
        val before = last.totalsAfter.mapValues { (player, total) -> total - last.record.scores.getValue(player) }
        target.value = Target(last.number, game.players, before)
    }

    private fun enterNext(game: CounterSavedGame) {
        savedDraft = game.draft
        scores.value = CounterRoundEntryLogic.texts(game.draft.scores)
        target.value = Target(game.records.size + 1, game.players, game.progress.totals)
        startAutoSave()
    }

    /**
     * Enregistre la saisie à chaque modification. Une correction n'est pas concernée : la manche enregistrée reste
     * intacte tant qu'elle n'est pas validée.
     */
    private fun startAutoSave() {
        autoSave = viewModelScope.launch {
            scores.collect { current ->
                val draft = CounterRoundDraft(CounterRoundEntryLogic.read(current))
                if (draft == savedDraft) return@collect
                // Quitter l'écran juste après une frappe ne doit pas la perdre.
                val kept = errors.guard { withContext(NonCancellable) { counterRepository.saveDraft(gameId, draft) } }
                if (kept) savedDraft = draft
            }
        }
    }

    fun setScore(player: PlayerId, text: String) = scores.update { it + (player to CounterRoundEntryLogic.clean(text)) }

    fun save() {
        if (uiState.value.entry?.canSave != true || saveState.value.saved) return
        val entered = CounterRoundEntryLogic.read(scores.value)
        saveState.value = SaveState(saving = true)
        viewModelScope.launch {
            // Une saisie enregistrée après la validation reviendrait dans la manche suivante.
            autoSave?.cancelAndJoin()
            val saved = trySave {
                if (correcting) {
                    counterRepository.replaceLastRound(gameId, entered)
                } else {
                    counterRepository.addRound(gameId, entered)
                }
            }
            saveState.value = SaveState(saved = saved, failed = !saved)
            if (!saved && !correcting) startAutoSave()
        }
    }

    /** Supprime la manche en cours de correction, puis ferme l'écran comme après un enregistrement. */
    fun deleteRound() {
        if (!correcting || saveState.value.saving || saveState.value.saved) return
        saveState.value = SaveState(saving = true)
        viewModelScope.launch {
            saveState.value = SaveState(saved = errors.guard { counterRepository.deleteLastRound(gameId) })
        }
    }

    companion object {
        /** Noms des arguments de navigation (propriétés de la destination). */
        const val GAME_ID = "gameId"
        const val CORRECTION = "correction"
    }
}
