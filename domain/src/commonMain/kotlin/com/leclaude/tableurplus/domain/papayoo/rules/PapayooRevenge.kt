package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput

/**
 * Vengeance possible (variante « Vengeance ») : [avenger] a ramassé [papayoos] Papayoos joués par [culprit], sans les
 * lui avoir encore rendus.
 */
data class PapayooRevenge(val avenger: PlayerId, val culprit: PlayerId, val papayoos: Int = 1)

/** Vengeance prise pendant une manche : [points] de plus pour celui qui la subit, pour tous ses Papayoos d'un coup. */
data class PapayooRevengeTaken(val revenge: PapayooRevenge, val points: Int)

/**
 * Suivi des vengeances d'une manche à l'autre (docs/REGLES.md, § Vengeance). Donner le Papayoo, c'est le jouer dans un
 * pli ramassé par un autre ; le garder n'ouvre ni ne prend aucune vengeance.
 */
object PapayooRevengeRules {

    /** Vengeance prise si [giver] joue le Papayoo et que [holder] le ramasse, parmi celles en attente. */
    fun taken(pending: List<PapayooRevenge>, giver: PlayerId?, holder: PlayerId?): PapayooRevenge? =
        pending.firstOrNull { it.avenger == giver && it.culprit == holder }

    /** Vengeance ouverte par la manche [input], ou null si le Papayoo est gardé ou s'il est lui-même une vengeance. */
    fun opened(pending: List<PapayooRevenge>, input: PapayooRoundInput): PapayooRevenge? {
        val giver = input.papayooGiver
        val holder = input.papayooHolder
        return when {
            giver == null || holder == null -> null
            giver == holder -> null
            taken(pending, giver, holder) != null -> null
            else -> PapayooRevenge(avenger = holder, culprit = giver)
        }
    }

    /** Vengeances en attente après la manche [input]. */
    fun after(pending: List<PapayooRevenge>, input: PapayooRoundInput): List<PapayooRevenge> {
        val opened = opened(pending, input)
            ?: return pending - setOfNotNull(taken(pending, input.papayooGiver, input.papayooHolder))
        val same = taken(pending, giver = opened.avenger, holder = opened.culprit)
        return if (same == null) {
            pending + opened
        } else {
            pending.map { if (it == same) it.copy(papayoos = it.papayoos + 1) else it }
        }
    }
}
