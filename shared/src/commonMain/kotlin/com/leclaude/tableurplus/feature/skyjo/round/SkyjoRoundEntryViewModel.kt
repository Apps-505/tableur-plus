package com.leclaude.tableurplus.feature.skyjo.round

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.trySave
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRules
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Un joueur en jeu. */
data class SkyjoSeatUi(val id: PlayerId, val name: String, val colorIndex: Int)

/**
 * Saisie d'une manche.
 *
 * @property correcting vrai pour corriger la dernière manche enregistrée.
 * @property saved vrai une fois la manche enregistrée : l'écran se ferme.
 */
data class SkyjoRoundEntryUi(
    val roundNumber: Int,
    val correcting: Boolean,
    val seats: List<SkyjoSeatUi>,
    val form: SkyjoRoundEntryForm,
    val evaluation: SkyjoRoundEvaluation,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false,
)

data class SkyjoRoundEntryUiState(val loading: Boolean = true, val entry: SkyjoRoundEntryUi? = null) {
    /** Partie introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && entry == null
}

class SkyjoRoundEntryViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val skyjoRepository: SkyjoRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private val gameId: Long =
        requireNotNull(savedStateHandle.get<Long>(SkyjoGameViewModel.GAME_ID)) { "gameId manquant" }
    private val correcting: Boolean = savedStateHandle.get<Boolean>(CORRECTION) ?: false

    /** Manche saisie : ses règles et les totaux qui la précèdent. */
    private data class Target(val rules: SkyjoRoundRules, val totals: Map<PlayerId, Int>, val colors: List<PlayerId>)

    private data class SaveState(val saving: Boolean = false, val saved: Boolean = false, val failed: Boolean = false)

    /** Lue une seule fois : la manche saisie ne change pas pendant que l'écran est ouvert. */
    private val target = MutableStateFlow<Target?>(null)
    private val missing = MutableStateFlow(false)
    private val form = MutableStateFlow(SkyjoRoundEntryForm())
    private val saveState = MutableStateFlow(SaveState())

    /** Enregistrement au fil de la saisie d'une nouvelle manche ; null en correction. */
    private var autoSave: Job? = null
    private var savedDraft: SkyjoRoundDraft = SkyjoRoundDraft.EMPTY

    val uiState: StateFlow<SkyjoRoundEntryUiState> =
        combine(target, missing, playerRepository.observePlayers(), form, saveState) {
                target,
                missing,
                players,
                form,
                save,
            ->
            if (target == null) return@combine SkyjoRoundEntryUiState(loading = !missing)
            val names = players.associate { it.id to it.name }
            SkyjoRoundEntryUiState(
                loading = false,
                entry = SkyjoRoundEntryUi(
                    roundNumber = target.rules.number,
                    correcting = correcting,
                    seats = target.rules.players.map { id ->
                        SkyjoSeatUi(id, names[id].orEmpty(), target.colors.indexOf(id))
                    },
                    form = form,
                    evaluation = SkyjoRoundEntryLogic.evaluate(form, target.rules, target.totals),
                    saving = save.saving,
                    saved = save.saved,
                    saveFailed = save.failed,
                ),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, SkyjoRoundEntryUiState())

    init {
        viewModelScope.launch {
            val game = skyjoRepository.observeGame(gameId).first()
            if (game == null || (correcting && game.records.isEmpty())) {
                missing.value = true
                return@launch
            }
            val progress = game.progress
            val last = progress.rounds.lastOrNull()
            if (correcting && last != null) {
                form.value = SkyjoRoundEntryForm.from(last.record.input)
                target.value = Target(last.rules, last.results.mapValues { it.value.totalBefore }, progress.allPlayers)
            } else {
                val rules = progress.nextRound
                savedDraft = game.validDraft
                form.value = SkyjoRoundEntryForm.from(savedDraft)
                target.value = Target(rules, progress.totals.filterKeys { it in rules.players }, progress.allPlayers)
                startAutoSave()
            }
        }
    }

    /**
     * Enregistre la saisie à chaque modification. Une correction n'est pas concernée : la manche enregistrée reste
     * intacte tant qu'elle n'est pas validée.
     */
    private fun startAutoSave() {
        autoSave = viewModelScope.launch {
            form.collect { current ->
                val draft = current.toDraft()
                if (draft == savedDraft) return@collect
                // Quitter l'écran juste après une frappe ne doit pas la perdre.
                val kept = errors.guard { withContext(NonCancellable) { skyjoRepository.saveDraft(gameId, draft) } }
                if (kept) savedDraft = draft
            }
        }
    }

    fun setScore(player: PlayerId, text: String) =
        form.update { it.copy(scores = it.scores + (player to SkyjoRoundEntryLogic.clean(text))) }

    fun step(player: PlayerId, delta: Int) = form.update {
        it.copy(scores = it.scores + (player to SkyjoRoundEntryLogic.step(it.scores[player].orEmpty(), delta)))
    }

    fun setCloser(player: PlayerId) = form.update { it.copy(closer = player) }

    fun save() {
        val input = uiState.value.entry?.evaluation?.input
        if (input == null || saveState.value.saving || saveState.value.saved) return
        saveState.value = SaveState(saving = true)
        viewModelScope.launch {
            // Une saisie enregistrée après la validation reviendrait dans la manche suivante.
            autoSave?.cancelAndJoin()
            val saved = trySave {
                if (correcting) {
                    skyjoRepository.replaceLastRound(gameId, input)
                } else {
                    skyjoRepository.addRound(gameId, input)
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
            saveState.value = SaveState(saved = errors.guard { skyjoRepository.deleteLastRound(gameId) })
        }
    }

    companion object {
        /** Nom de l'argument de navigation (propriété de la destination). */
        const val CORRECTION = "correction"
    }
}
