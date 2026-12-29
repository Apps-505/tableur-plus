package com.leclaude.tableurplus.feature.papayoo.round

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.trySave
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameViewModel
import com.leclaude.tableurplus.ui.components.digitsOnly
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Saisie de fin de manche.
 *
 * @property roundNumber manche saisie ; [editing] vrai pour corriger une manche déjà enregistrée.
 * @property saved vrai une fois la manche enregistrée : l'écran se ferme.
 */
data class PapayooRoundEntryUi(
    val roundNumber: Int,
    val editing: Boolean,
    val seats: List<PapayooSeatUi>,
    val variants: PapayooVariants,
    val papayooSuit: PapayooSuit?,
    val form: PapayooRoundEntryForm,
    val evaluation: PapayooRoundEntryEvaluation,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false,
)

data class PapayooRoundEntryUiState(val loading: Boolean = true, val entry: PapayooRoundEntryUi? = null) {
    /** Partie introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && entry == null
}

class PapayooRoundEntryViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val papayooRepository: PapayooRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private val gameId: Long =
        requireNotNull(savedStateHandle.get<Long>(PapayooGameViewModel.GAME_ID)) { "gameId manquant" }

    /** Vrai pour corriger la dernière manche ; sinon, nouvelle manche. */
    private val correction: Boolean = savedStateHandle.get<Boolean>(CORRECTION) ?: false

    private val form = MutableStateFlow<PapayooRoundEntryForm?>(null)
    private val saveState = MutableStateFlow(SaveState())

    /** Enregistrement au fil de la saisie d'une nouvelle manche ; null en correction. */
    private var autoSave: Job? = null
    private var savedDraft: PapayooEntryDraft? = null

    val uiState: StateFlow<PapayooRoundEntryUiState> =
        combine(papayooRepository.observeGame(gameId), playerRepository.observePlayers(), form, saveState) {
                game,
                players,
                currentForm,
                save,
            ->
            if (game == null || currentForm == null) return@combine PapayooRoundEntryUiState(loading = game != null)
            val names = players.associate { it.id to it.name }
            val rules = rules(game)
            val seats = rules.players.map { id ->
                PapayooSeatUi(id, names[id].orEmpty(), game.progress.allPlayers.indexOf(id))
            }
            val source = sourceRecord(game)
            val suit = source?.input?.papayooSuit ?: game.draft.papayooSuit
            val bets = source?.input?.bets ?: game.draft.bets
            PapayooRoundEntryUiState(
                loading = false,
                entry = PapayooRoundEntryUi(
                    roundNumber = if (correction) game.records.size else game.progress.nextRoundNumber,
                    editing = correction,
                    seats = seats,
                    variants = rules.variants,
                    papayooSuit = suit,
                    form = currentForm,
                    evaluation = PapayooRoundEntryLogic.evaluate(
                        currentForm,
                        rules.players,
                        rules.variants,
                        suit,
                        bets,
                        rules.revenges,
                    ),
                    saving = save.saving,
                    saved = save.saved,
                    saveFailed = save.failed,
                ),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, PapayooRoundEntryUiState())

    init {
        viewModelScope.launch {
            val game = papayooRepository.observeGame(gameId).first() ?: return@launch
            val initial =
                sourceRecord(game)?.let { PapayooRoundEntryForm.from(it) } ?: PapayooRoundEntryForm.from(game.entry)
            val ready = initial.copy(detailPlayer = initial.detailPlayer ?: rules(game).players.first())
            savedDraft = ready.toDraft()
            form.value = ready
            startAutoSave()
        }
    }

    /**
     * Enregistre la saisie à chaque modification. Une correction n'est pas concernée : la manche enregistrée reste
     * intacte tant qu'elle n'est pas validée.
     */
    private fun startAutoSave() {
        if (correction) return
        autoSave = viewModelScope.launch {
            form.filterNotNull().collect { current ->
                val draft = current.toDraft()
                if (draft == savedDraft) return@collect
                // Quitter l'écran juste après une frappe ne doit pas la perdre.
                val kept = errors.guard { withContext(NonCancellable) { papayooRepository.saveEntry(gameId, draft) } }
                if (kept) savedDraft = draft
            }
        }
    }

    /** Règles de la manche saisie : celles de la manche corrigée, ou celles de la prochaine manche. */
    private fun rules(game: PapayooSavedGame): PapayooRoundRules =
        if (correction) game.progress.rounds.last().rules else game.progress.nextRound

    fun setMode(mode: PapayooEntryMode) = updateForm { it.copy(mode = mode) }

    /** Points des plis de [player] (saisie rapide). Chiffres seulement. */
    fun setTotal(player: PlayerId, text: String) =
        updateForm { it.copy(totals = it.totals + (player to digitsOnly(text, PAPAYOO_MAX_POINT_DIGITS))) }

    /** Désigne qui a ramassé le Papayoo (saisie rapide) ; toucher de nouveau le même joueur l'efface. */
    fun setPapayooHolder(player: PlayerId) =
        updateForm { it.copy(papayooHolder = player.takeUnless { p -> p == it.papayooHolder }) }

    /** Désigne qui a joué le Papayoo, dans les deux modes ; toucher de nouveau le même joueur l'efface. */
    fun setPapayooGiver(player: PlayerId) =
        updateForm { it.copy(papayooGiver = player.takeUnless { p -> p == it.papayooGiver }) }

    fun setPayooOneHolder(player: PlayerId) =
        updateForm { it.copy(payooOneHolder = player.takeUnless { p -> p == it.payooOneHolder }) }

    /** Corrige le pari de [player] (correction uniquement) ; vide : pas de pari. Chiffres seulement. */
    fun setBet(player: PlayerId, text: String) = updateForm { current ->
        val bets = current.bets ?: return@updateForm current
        current.copy(bets = bets + (player to digitsOnly(text, PAPAYOO_MAX_POINT_DIGITS)))
    }

    fun selectDetailPlayer(player: PlayerId) = updateForm { it.copy(detailPlayer = player) }

    fun togglePayoo(payoo: Int) = updateForm { current ->
        val player = current.detailPlayer ?: return@updateForm current
        PapayooRoundEntryLogic.togglePayoo(current, player, payoo)
    }

    /** Attribue le Papayoo au joueur affiché (saisie détaillée), ou le retire s'il l'a déjà. */
    fun toggleDetailPapayoo() = updateForm { current ->
        val player = current.detailPlayer ?: return@updateForm current
        current.copy(detailPapayooHolder = player.takeUnless { it == current.detailPapayooHolder })
    }

    fun save() {
        val entry = uiState.value.entry
        val input = entry?.evaluation?.input?.takeIf { entry.evaluation.score != null }
        if (input == null || saveState.value.saving || saveState.value.saved) return
        saveState.value = SaveState(saving = true)
        viewModelScope.launch {
            // Une saisie enregistrée après la validation reviendrait dans la manche suivante.
            autoSave?.cancelAndJoin()
            val saved = trySave {
                if (correction) {
                    papayooRepository.replaceLastRound(gameId, input)
                } else {
                    papayooRepository.addRound(gameId, input)
                }
            }
            saveState.value = SaveState(saved = saved, failed = !saved)
            if (!saved) startAutoSave()
        }
    }

    private fun updateForm(change: (PapayooRoundEntryForm) -> PapayooRoundEntryForm) =
        form.update { current -> current?.let(change) }

    private fun sourceRecord(game: PapayooSavedGame) = if (correction) game.records.lastOrNull() else null

    private data class SaveState(val saving: Boolean = false, val saved: Boolean = false, val failed: Boolean = false)

    companion object {
        /** Nom de l'argument de navigation : corriger la dernière manche au lieu d'en saisir une nouvelle. */
        const val CORRECTION = "correction"
    }
}
