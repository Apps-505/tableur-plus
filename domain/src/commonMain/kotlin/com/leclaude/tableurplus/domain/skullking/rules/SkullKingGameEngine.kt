package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants

/**
 * Paramètres d'une partie, fixés à sa création.
 *
 * @property players joueurs dans le sens horaire autour de la table.
 * @property firstDealer joueur qui distribue la première manche.
 */
data class SkullKingGameSetup(
    val players: List<PlayerId>,
    val firstDealer: PlayerId,
    val variants: SkullKingVariants = SkullKingVariants(),
) {
    init {
        require(players.size in SkullKingGameLimits.PLAYERS) { "Nombre de joueurs invalide : ${players.size}" }
        require(players.distinct().size == players.size) { "Un joueur figure deux fois" }
        require(firstDealer in players) { "Le donneur n'est pas dans la partie" }
        require(variants == variants.forPlayers(players.size)) { "Butin impossible à ${players.size} joueurs" }
    }
}

/**
 * Une manche enregistrée.
 *
 * @property cards cartes distribuées à chaque joueur.
 * @property inherited vrai pour une manche copiée depuis une autre partie (partie dupliquée) : elle compte dans les
 * scores mais pas dans les statistiques.
 */
data class SkullKingRoundRecord(val cards: Int, val input: SkullKingRoundInput, val inherited: Boolean = false)

/** Ce qu'il faut annoncer avant une manche. */
data class SkullKingDeal(val number: Int, val cards: Int, val dealer: PlayerId, val starter: PlayerId)

/** Une manche calculée. */
data class SkullKingProgressRound(
    val deal: SkullKingDeal,
    val record: SkullKingRoundRecord,
    val results: Map<PlayerId, SkullKingRoundResult>,
    val totalsAfter: Map<PlayerId, Int>,
)

/**
 * État d'une partie après ses manches.
 *
 * @property roundCount manches prévues, départages compris.
 * @property nextDeal prochaine manche, même si la partie est finie : c'est alors celle d'un départage.
 */
data class SkullKingGameProgress(
    val setup: SkullKingGameSetup,
    val roundCount: Int,
    val rounds: List<SkullKingProgressRound>,
    val totals: Map<PlayerId, Int>,
    val nextDeal: SkullKingDeal,
) {
    /** Vrai si toutes les manches prévues sont jouées. */
    val isOver: Boolean get() = rounds.size >= roundCount

    val ranking: List<SkullKingRankedPlayer> get() = SkullKingRanking.of(totals)

    val winners: Set<PlayerId> get() = ranking.filter { it.place == 1 }.map { it.player }.toSet()

    /** Vrai si la partie finie a plusieurs gagnants : une manche de départage peut être jouée. */
    val canTieBreak: Boolean get() = isOver && winners.size > 1
}

/** Additionne les manches d'une partie. Sans état. */
object SkullKingGameEngine {

    /** Refuse une manche impossible, ou plus de manches que [roundCount]. */
    fun progress(
        setup: SkullKingGameSetup,
        records: List<SkullKingRoundRecord>,
        roundCount: Int = SkullKingGameLimits.ROUNDS,
    ): SkullKingGameProgress {
        require(roundCount >= SkullKingGameLimits.ROUNDS) { "Pas assez de manches prévues : $roundCount" }
        require(records.size <= roundCount) { "Plus de manches que prévu : ${records.size}" }
        var totals = setup.players.associateWith { 0 }
        val rounds = records.mapIndexed { index, record ->
            val deal = deal(setup, index + 1)
            require(record.cards == deal.cards) { "Manche ${deal.number} : nombre de cartes invalide, ${record.cards}" }
            val errors = SkullKingRoundScorer.validate(record.input, setup, record.cards)
            require(errors.isEmpty()) { "Manche ${deal.number} : $errors" }
            val results = SkullKingRoundScorer.score(record.input, record.cards)
            totals = totals.mapValues { (player, total) -> total + results.getValue(player).score }
            SkullKingProgressRound(deal, record, results, totals)
        }
        return SkullKingGameProgress(setup, roundCount, rounds, totals, deal(setup, records.size + 1))
    }

    private fun deal(setup: SkullKingGameSetup, round: Int) = SkullKingDeal(
        number = round,
        cards = SkullKingDealRules.cards(round, setup.players.size),
        dealer = SkullKingDealRules.dealer(setup, round),
        starter = SkullKingDealRules.starter(setup, round),
    )
}
