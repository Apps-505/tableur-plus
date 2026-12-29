package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput

/**
 * Calcul de référence du Skyjo : docs/REGLES.md, § 6, réécrit ici sans jamais appeler le moteur, pour les comparer.
 * En cas d'écart, relire les règles pour savoir lequel est faux ; ne pas aligner l'un sur l'autre sans cela.
 */
class SkyjoReferenceScores(setup: SkyjoGameSetup) {

    private var settings = setup.settings
    private var roundsPlayed = 0
    private var kits = emptySet<PlayerId>()

    val totals = setup.players.associateWith { 0 }.toMutableMap()

    /** Manche de sortie de chaque éliminé. */
    val out = mutableMapOf<PlayerId, Int>()

    private val limit get() = (settings.end as? SkyjoGameEnd.PointLimit)?.limit
    private val survival get() = settings.variants.survival && limit != null
    private val inGame get() = totals.keys - out.keys

    val isOver: Boolean
        get() {
            val lastRound = when (val end = settings.end) {
                is SkyjoGameEnd.PointLimit -> end.maxRounds
                is SkyjoGameEnd.RoundCount -> end.rounds
            }
            if (lastRound != null && roundsPlayed >= lastRound) return true
            val limit = limit ?: return false
            return if (survival) {
                inGame.size <= 1 || inGame.any { totals.getValue(it) > limit }
            } else {
                totals.values.any { it >= limit }
            }
        }

    /** Kits pour la prochaine manche : aucun s'il n'y en a pas. */
    val kitHolders: Set<PlayerId> get() = if (isOver) emptySet() else kits

    fun change(change: SkyjoSetupChange) {
        val players = change.setup.players.toSet()
        settings = change.setup.settings
        totals.keys.retainAll(players)
        totals += change.arrivals
        out.keys.retainAll { it in players && survival && totals.getValue(it) > checkNotNull(limit) }
        kits = if (settings.variants.rescueKit) kits intersect players else emptySet()
    }

    /** Joue une manche ; donne le score retenu de chaque joueur en jeu. */
    fun play(input: SkyjoRoundInput): Map<PlayerId, Int> {
        roundsPlayed++
        val others = input.scores - input.closer
        val closed = input.scores.getValue(input.closer)
        val success = others.values.all { it > closed }
        val closerScore = when {
            success -> if (settings.variants.closingBonus) closed - 5 else closed
            closed > 0 -> closed * 2
            else -> closed
        }
        val scores = others + (input.closer to closerScore)
        scores.forEach { (player, score) ->
            val total = totals.getValue(player) + score
            totals[player] = total + correction(total, moved = score != 0)
        }
        if (survival) {
            scores.keys.filter { totals.getValue(it) > checkNotNull(limit) }.forEach {
                out[it] = roundsPlayed
            }
        }
        val highest = scores.filterKeys { it in inGame }.values.maxOrNull()
        kits = if (settings.variants.rescueKit) inGame.filter { scores[it] == highest }.toSet() else emptySet()
        return scores
    }

    /** Sauvetage, sinon palier : une seule correction. */
    private fun correction(total: Int, moved: Boolean): Int {
        val limit = limit
        if (settings.variants.rescue && limit != null && total == limit) return -limit / 2
        val milestone = total > 0 && total % 25 == 0 && (limit == null || total < limit)
        return if (moved && milestone) settings.variants.milestoneBonus ?: 0 else 0
    }
}
