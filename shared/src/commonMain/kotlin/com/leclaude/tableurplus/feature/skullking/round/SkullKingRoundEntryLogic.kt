package com.leclaude.tableurplus.feature.skullking.round

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingBonusRange
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundResult
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundScorer

/** Saisie d'une manche, telle qu'elle est tapée : texte de la case de chaque joueur. */
data class SkullKingEntryForm(
    val bids: Map<PlayerId, String> = emptyMap(),
    val bidsConfirmed: Boolean = false,
    val tricks: Map<PlayerId, String> = emptyMap(),
    val bonuses: Map<PlayerId, String> = emptyMap(),
    val krakenTrick: Boolean = false,
    val whaleTrick: Boolean = false,
) {
    val lostTricks: Int get() = listOf(krakenTrick, whaleTrick).count { it }
}

/** Manche saisie : ses règles, ses cartes et les totaux d'avant. */
data class SkullKingEntryRound(
    val number: Int,
    val setup: SkullKingGameSetup,
    val cards: Int,
    val dealer: PlayerId,
    val starter: PlayerId,
    val totals: Map<PlayerId, Int>,
)

/**
 * Lecture des cases d'un joueur ; une valeur illisible ou hors limites est null.
 *
 * @property range bonus permis, une fois la mise et les plis connus.
 * @property bonus null si le bonus tapé est impossible ; une case vide ou absente compte pour 0.
 */
data class SkullKingSeatEvaluation(
    val bid: Int?,
    val tricks: Int?,
    val range: SkullKingBonusRange = SkullKingBonusRange.NONE,
    val bonus: Int? = 0,
    val result: SkullKingRoundResult? = null,
    val totalAfter: Int? = null,
) {
    val canHaveBonus: Boolean get() = range.max > 0

    /** Plis en trop ou en moins ; null si la mise est réussie ou pas encore comparable. */
    val gap: Int? get() = if (bid == null || tricks == null ||
        bid == tricks
    ) {
        null
    } else {
        maxOf(bid - tricks, tricks - bid)
    }
}

/**
 * @property expectedTricks plis à répartir, sans ceux détruits ou défaussés.
 * @property input manche prête à enregistrer ; null si elle est incomplète ou impossible.
 */
data class SkullKingEntryEvaluation(
    val seats: Map<PlayerId, SkullKingSeatEvaluation>,
    val missingBids: Set<PlayerId>,
    val impossibleBids: Set<PlayerId>,
    val missingTricks: Set<PlayerId>,
    val impossibleTricks: Set<PlayerId>,
    val expectedTricks: Int,
    val wrongTotal: Boolean,
    val ghostTricks: Int,
    val input: SkullKingRoundInput?,
) {
    val bidsReady: Boolean get() = missingBids.isEmpty() && impossibleBids.isEmpty()

    val totalBids: Int get() = seats.values.sumOf { it.bid ?: 0 }

    val totalTricks: Int get() = seats.values.sumOf { it.tricks ?: 0 }

    val wrongBonuses: Set<PlayerId> get() = seats.filterValues { it.bonus == null }.keys
}

/** Lecture et contrôle d'une saisie ; les règles viennent de [SkullKingRoundScorer]. */
object SkullKingRoundEntryLogic {

    fun evaluate(form: SkullKingEntryForm, round: SkullKingEntryRound): SkullKingEntryEvaluation {
        val players = round.setup.players
        val seats = players.associateWith { evaluateSeat(it, form, round) }
        val expected = round.cards - form.lostTricks
        val total = seats.values.sumOf { it.tricks ?: 0 }
        val allTricks = seats.values.all { it.tricks != null }
        val ghost = SkullKingRoundScorer.hasGhost(round.setup)
        return SkullKingEntryEvaluation(
            seats = seats,
            missingBids = form.bids.emptyFor(players),
            impossibleBids = seats.filterValues { it.bid == null }.keys - form.bids.emptyFor(players),
            missingTricks = form.tricks.emptyFor(players),
            impossibleTricks = seats.filterValues { it.tricks == null }.keys - form.tricks.emptyFor(players),
            expectedTricks = expected,
            wrongTotal = total > expected || (allTricks && total < expected && !ghost),
            ghostTricks = if (ghost && allTricks) (expected - total).coerceAtLeast(0) else 0,
            input = input(form, seats)?.takeIf {
                SkullKingRoundScorer.validate(it, round.setup, round.cards).isEmpty()
            },
        )
    }

    /** Saisie à garder ; une valeur impossible n'y figure pas. */
    fun draft(form: SkullKingEntryForm, cards: Int) = SkullKingRoundDraft(
        bids = form.bids.numbers(0..cards),
        bidsConfirmed = form.bidsConfirmed,
        tricks = form.tricks.numbers(0..cards),
        bonuses = form.bonuses.numbers(0..Int.MAX_VALUE),
        krakenTrick = form.krakenTrick,
        whaleTrick = form.whaleTrick,
    )

    fun form(draft: SkullKingRoundDraft) = SkullKingEntryForm(
        bids = draft.bids.texts(),
        bidsConfirmed = draft.bidsConfirmed,
        tricks = draft.tricks.texts(),
        bonuses = draft.bonuses.texts(),
        krakenTrick = draft.krakenTrick,
        whaleTrick = draft.whaleTrick,
    )

    /** Manche à corriger, ouverte sur les plis. */
    fun form(record: SkullKingRoundRecord) = SkullKingEntryForm(
        bids = record.input.players.mapValues { it.value.bid }.texts(),
        bidsConfirmed = true,
        tricks = record.input.players.mapValues { it.value.tricks }.texts(),
        bonuses = record.input.players.mapValues { it.value.bonus }.filterValues { it != 0 }.texts(),
        krakenTrick = record.input.krakenTrick,
        whaleTrick = record.input.whaleTrick,
    )

    private fun evaluateSeat(
        player: PlayerId,
        form: SkullKingEntryForm,
        round: SkullKingEntryRound,
    ): SkullKingSeatEvaluation {
        val bid = form.bids[player]?.toIntOrNull()?.takeIf { it in 0..round.cards }
        val tricks = form.tricks[player]?.toIntOrNull()?.takeIf { it in 0..round.cards }
        if (bid == null || tricks == null) return SkullKingSeatEvaluation(bid, tricks)
        val range = SkullKingRoundScorer.bonusRange(SkullKingPlayerRound(bid, tricks), round.setup.variants)
        // Case cachée : un bonus tapé avant de corriger les plis ne compte pas, mais revient avec elle.
        val typed = if (range.max == 0) 0 else form.bonuses[player]?.toIntOrNull() ?: 0
        val bonus = typed.takeIf { it in range }
        val result = bonus?.let {
            val line = SkullKingRoundInput(mapOf(player to SkullKingPlayerRound(bid, tricks, it)))
            SkullKingRoundScorer.score(line, round.cards).getValue(player)
        }
        return SkullKingSeatEvaluation(
            bid = bid,
            tricks = tricks,
            range = range,
            bonus = bonus,
            result = result,
            totalAfter = result?.let { round.totals.getValue(player) + it.score },
        )
    }

    private fun input(form: SkullKingEntryForm, seats: Map<PlayerId, SkullKingSeatEvaluation>): SkullKingRoundInput? {
        val lines = seats.mapNotNull { (player, seat) ->
            if (seat.bid == null || seat.tricks == null || seat.bonus == null) {
                null
            } else {
                player to SkullKingPlayerRound(seat.bid, seat.tricks, seat.bonus)
            }
        }.toMap()
        return SkullKingRoundInput(lines, form.krakenTrick, form.whaleTrick).takeIf { lines.size == seats.size }
    }

    private fun Map<PlayerId, String>.emptyFor(players: List<PlayerId>): Set<PlayerId> =
        players.filter { this[it].isNullOrEmpty() }.toSet()

    private fun Map<PlayerId, String>.numbers(range: IntRange): Map<PlayerId, Int> =
        mapNotNull { (player, text) -> text.toIntOrNull()?.takeIf { it in range }?.let { player to it } }.toMap()

    private fun Map<PlayerId, Int>.texts(): Map<PlayerId, String> = mapValues { it.value.toString() }
}
