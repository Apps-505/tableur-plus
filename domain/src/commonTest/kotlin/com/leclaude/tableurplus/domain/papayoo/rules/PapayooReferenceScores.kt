package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants

/**
 * Calcul de référence du Papayoo : docs/REGLES.md, § 5, réécrit ici sans jamais appeler le moteur, pour les comparer.
 * En cas d'écart, relire les règles pour savoir lequel est faux ; ne pas aligner l'un sur l'autre sans cela.
 */
class PapayooReferenceScores(setup: PapayooGameSetup) {

    private var players = setup.players
    private var variants = setup.variants

    /** Manches jouées depuis le début du cycle de l'écart. */
    private var passesDone = 0

    val totals = players.associateWith { 0 }.toMutableMap()

    /** Papayoos à rendre : (qui l'a reçu, qui l'a donné) vers leur nombre. */
    val owed = mutableMapOf<Pair<PlayerId, PlayerId>, Int>()

    fun change(change: PapayooSetupChange) {
        val next = change.setup
        if (next.variants.passRotation != variants.passRotation || next.players.size != players.size) passesDone = 0
        totals.keys.retainAll(next.players.toSet())
        totals += change.arrivals
        owed.keys.removeAll { (receiver, giver) ->
            next.variants.revenge == null || receiver !in next.players || giver !in next.players
        }
        players = next.players
        variants = next.variants
    }

    /** Joue une manche ; donne les joueurs dont le score est divisé par deux. */
    fun play(input: PapayooRoundInput, target: Int): Set<PlayerId> {
        val points = input.trickPoints.toMutableMap()

        fun add(player: PlayerId, extra: Int) {
            points[player] = points.getValue(player) + extra
        }
        val slam = players.singleOrNull { input.trickPoints[it] == 250 }
        if (variants.grandSlam && slam != null) players.forEach { points[it] = if (it == slam) 0 else 250 }
        if (variants.payooOneBonus) add(checkNotNull(input.payooOneHolder), -10)
        input.bets.forEach { (player, bet) ->
            add(player, if (bet == input.trickPoints[player]) -bet else missed(bet))
        }
        takeRevenge(input)?.let { (player, extra) -> add(player, extra) }
        points.forEach { (player, score) -> totals[player] = totals.getValue(player) + score }
        passesDone++
        if (!variants.exactScore) return emptySet()
        // Une division entière arrondit vers zéro, et une cible est toujours positive.
        return players.filter { totals[it] == target }.onEach { totals[it] = target / 2 }.toSet()
    }

    private fun missed(bet: Int): Int = when (val penalty = checkNotNull(variants.bet).missPenalty) {
        PapayooBetPenalty.EqualToBet -> bet
        is PapayooBetPenalty.Fixed -> penalty.points
    }

    /** Joueur qui subit une vengeance et points qu'il prend ; sinon, un Papayoo donné reste à rendre. */
    private fun takeRevenge(input: PapayooRoundInput): Pair<PlayerId, Int>? {
        val revenge = variants.revenge ?: return null
        val giver = checkNotNull(input.papayooGiver)
        val holder = checkNotNull(input.papayooHolder)
        val papayoos = owed.remove(giver to holder)
        if (papayoos == null && giver != holder) owed[holder to giver] = (owed[holder to giver] ?: 0) + 1
        return papayoos?.let { holder to it * revenge.points }
    }

    /** À qui chacun donne son écart à la prochaine manche ; vide s'il n'y en a pas. */
    fun nextPasses(): Set<Pair<PlayerId, PlayerId>> {
        // Le voisin de gauche est le joueur suivant de la liste, celui de droite le précédent.
        val left = 1
        val right = players.size - 1
        val cycle: List<Int?> = when (variants.passRotation) {
            null -> listOf(left)
            PapayooPassRotation.LeftRight(withNoPassRound = false) -> listOf(left, right)
            PapayooPassRotation.LeftRight(withNoPassRound = true) -> listOf(left, right, null)
            else -> (left..right).toList() + null
        }
        val step = cycle[passesDone % cycle.size] ?: return emptySet()
        return players.mapIndexed { seat, player -> player to players[(seat + step) % players.size] }.toSet()
    }
}
