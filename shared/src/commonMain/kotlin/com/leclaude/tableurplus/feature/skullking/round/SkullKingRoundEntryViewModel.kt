package com.leclaude.tableurplus.feature.skullking.round

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.core.trySave
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingDeal
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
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

@Suppress("TooManyFunctions") // Une fonction par geste de l'écran.
class SkullKingRoundEntryViewModel(
    savedStateHandle: SavedStateHandle,
    playerRepository: PlayerRepository,
    private val skullKingRepository: SkullKingRepository,
    private val errors: ActionErrors,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GAME_ID)) { "gameId manquant" }
    private val correcting: Boolean = savedStateHandle.get<Boolean>(CORRECTION) ?: false

    private data class SaveState(val saving: Boolean = false, val saved: Boolean = false, val failed: Boolean = false)

    /** Lue une seule fois : la manche saisie ne change pas pendant que l'écran est ouvert. */
    private val target = MutableStateFlow<SkullKingEntryRound?>(null)
    private val missing = MutableStateFlow(false)
    private val form = MutableStateFlow(SkullKingEntryForm())
    private val saveState = MutableStateFlow(SaveState())

    /** Enregistrement au fil de la saisie d'une nouvelle manche ; null en correction. */
    private var autoSave: Job? = null
    private var savedDraft: SkullKingRoundDraft = SkullKingRoundDraft.EMPTY

    val uiState: StateFlow<SkullKingRoundEntryUiState> =
        combine(target, missing, playerRepository.observePlayers(), form, saveState) {
                target,
                missing,
                players,
                form,
                save,
            ->
            if (target == null) return@combine SkullKingRoundEntryUiState(loading = !missing)
            val names = players.associate { it.id to it.name }
            SkullKingRoundEntryUiState(
                loading = false,
                entry = SkullKingRoundEntryUi(
                    round = target,
                    correcting = correcting,
                    seats = target.setup.players.mapIndexed { index, id ->
                        SkullKingSeatUi(id, names[id].orEmpty(), colorIndex = index)
                    },
                    form = form,
                    saving = save.saving,
                    saved = save.saved,
                    saveFailed = save.failed,
                ),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, SkullKingRoundEntryUiState())

    init {
        viewModelScope.launch {
            val game = skullKingRepository.observeGame(gameId).first()
            if (game == null || (correcting && game.records.isEmpty())) {
                missing.value = true
                return@launch
            }
            if (correcting) correctLast(game) else enterNext(game)
        }
    }

    private fun correctLast(game: SkullKingSavedGame) {
        val last = game.progress.rounds.last()
        form.value = SkullKingRoundEntryLogic.form(last.record)
        val before = last.totalsAfter.mapValues { (player, total) -> total - last.results.getValue(player).score }
        target.value = round(game, last.deal, before)
    }

    private fun enterNext(game: SkullKingSavedGame) {
        savedDraft = game.draft
        form.value = SkullKingRoundEntryLogic.form(game.draft)
        val round = round(game, game.progress.nextDeal, game.progress.totals)
        target.value = round
        startAutoSave(round)
    }

    private fun round(game: SkullKingSavedGame, deal: SkullKingDeal, totals: Map<PlayerId, Int>) =
        SkullKingEntryRound(deal.number, game.setup, deal.cards, deal.dealer, deal.starter, totals)

    /**
     * Enregistre la saisie à chaque modification. Une correction n'est pas concernée : la manche enregistrée reste
     * intacte tant qu'elle n'est pas validée.
     */
    private fun startAutoSave(round: SkullKingEntryRound) {
        autoSave = viewModelScope.launch {
            form.collect { current ->
                val draft = SkullKingRoundEntryLogic.draft(current, round.cards)
                if (draft == savedDraft) return@collect
                // Quitter l'écran juste après une frappe ne doit pas la perdre.
                val kept = errors.guard { withContext(NonCancellable) { skullKingRepository.saveDraft(gameId, draft) } }
                if (kept) savedDraft = draft
            }
        }
    }

    fun setBid(player: PlayerId, text: String) = form.update { it.copy(bids = it.bids + (player to text)) }

    fun setTricks(player: PlayerId, text: String) = form.update { it.copy(tricks = it.tricks + (player to text)) }

    fun setBonus(player: PlayerId, text: String) = form.update { it.copy(bonuses = it.bonuses + (player to text)) }

    /** Passe aux plis une fois toutes les mises faites, ou revient aux mises. */
    fun confirmBids(confirmed: Boolean) {
        if (confirmed && uiState.value.entry?.evaluation?.bidsReady != true) return
        form.update { it.copy(bidsConfirmed = confirmed) }
    }

    fun setLostTrick(variant: SkullKingVariant, lost: Boolean) = form.update {
        when (variant) {
            SkullKingVariant.KRAKEN -> it.copy(krakenTrick = lost)
            SkullKingVariant.WHITE_WHALE -> it.copy(whaleTrick = lost)
            SkullKingVariant.KEPT_BONUS, SkullKingVariant.LOOT -> it
        }
    }

    fun save() {
        val entry = uiState.value.entry?.takeIf { it.canSave } ?: return
        val input = entry.evaluation.input
        if (input == null || saveState.value.saved) return
        saveState.value = SaveState(saving = true)
        viewModelScope.launch {
            // Une saisie enregistrée après la validation reviendrait dans la manche suivante.
            autoSave?.cancelAndJoin()
            val saved = trySave {
                if (correcting) {
                    skullKingRepository.replaceLastRound(gameId, input)
                } else {
                    skullKingRepository.addRound(gameId, input)
                }
            }
            saveState.value = SaveState(saved = saved, failed = !saved)
            if (!saved && !correcting) startAutoSave(entry.round)
        }
    }

    /** Supprime la manche en cours de correction, puis ferme l'écran comme après un enregistrement. */
    fun deleteRound() {
        if (!correcting || saveState.value.saving || saveState.value.saved) return
        saveState.value = SaveState(saving = true)
        viewModelScope.launch {
            saveState.value = SaveState(saved = errors.guard { skullKingRepository.deleteLastRound(gameId) })
        }
    }

    companion object {
        /** Noms des arguments de navigation (propriétés de la destination). */
        const val GAME_ID = "gameId"
        const val CORRECTION = "correction"
    }
}
