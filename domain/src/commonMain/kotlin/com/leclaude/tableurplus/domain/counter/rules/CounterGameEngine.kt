package com.leclaude.tableurplus.domain.counter.rules

import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterLimits
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder

/**
 * Joueurs d'une partie, dans l'ordre autour de la table, et ses règles.
 *
 * @property order sens du score du compteur.
 */
data class CounterGameSetup(val players: List<PlayerId>, val order: ScoreOrder, val end: CounterEnd) {
    init {
        require(players.size in CounterLimits.PLAYERS) { "Nombre de joueurs invalide : ${players.size}" }
        require(players.distinct().size == players.size) { "Un joueur figure deux fois" }
    }
}

/**
 * Une manche enregistrée : les points de chaque joueur.
 *
 * @property inherited vrai pour une manche copiée depuis une autre partie (partie dupliquée) : elle compte dans les
 * scores mais pas dans les statistiques.
 */
data class CounterRoundRecord(val scores: Map<PlayerId, Int>, val inherited: Boolean = false)

/** Une manche calculée. */
data class CounterProgressRound(val number: Int, val record: CounterRoundRecord, val totalsAfter: Map<PlayerId, Int>)

/**
 * État d'une partie après ses manches.
 *
 * @property setup règles en vigueur pour la prochaine manche.
 */
data class CounterGameProgress(
    val setup: CounterGameSetup,
    val rounds: List<CounterProgressRound>,
    val totals: Map<PlayerId, Int>,
) {
    /** Vrai si la règle de fin est remplie. */
    val isOver: Boolean get() = !canContinue(setup.end)

    val ranking: List<CounterRankedPlayer> get() = CounterRanking.of(totals, setup.order)

    val winners: Set<PlayerId> get() = ranking.filter { it.place == 1 }.map { it.player }.toSet()

    /** Vrai si, avec la fin [end], il reste au moins une manche à jouer. */
    fun canContinue(end: CounterEnd): Boolean = when (end) {
        is CounterEnd.Target -> totals.values.all { it < end.score }
        is CounterEnd.RoundCount -> rounds.size < end.rounds
        CounterEnd.Manual -> true
    }
}

/** Additionne les manches d'une partie. Sans état. */
object CounterGameEngine {

    /** [changes] : changements de fin ; le dernier est en vigueur. */
    fun progress(
        setup: CounterGameSetup,
        records: List<CounterRoundRecord>,
        changes: List<CounterEndChange> = emptyList(),
    ): CounterGameProgress {
        require(changes.distinctBy { it.beforeRound }.size == changes.size) { "Deux changements avant la même manche" }
        require(changes.all { it.beforeRound <= records.size + 1 }) { "Changement placé après la prochaine manche" }
        var totals = setup.players.associateWith { 0 }
        val rounds = records.mapIndexed { index, record ->
            validate(setup, record.scores)
            totals = totals.mapValues { (player, total) -> total + record.scores.getValue(player) }
            CounterProgressRound(index + 1, record, totals)
        }
        val end = changes.maxByOrNull { it.beforeRound }?.end ?: setup.end
        return CounterGameProgress(setup.copy(end = end), rounds, totals)
    }

    /** Refuse une manche où il manque un score, même 0, ou dont un score est hors limites. */
    fun validate(setup: CounterGameSetup, scores: Map<PlayerId, Int>) {
        require(scores.keys == setup.players.toSet()) { "Score manquant ou en trop : ${scores.keys}" }
        require(scores.values.all { it in CounterLimits.ROUND_SCORE }) { "Score hors limites : ${scores.values}" }
    }
}
