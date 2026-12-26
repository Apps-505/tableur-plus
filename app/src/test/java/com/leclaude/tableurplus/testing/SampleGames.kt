package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.BetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.BetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.model.PassRotation
import com.leclaude.tableurplus.domain.papayoo.rules.GameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.RoundRecord

/** Joueurs et parties d'exemple pour les tests de l'application. */
object SampleGames {
    /** Icônes des joueurs d'exemple (et de Max, qui arrive en cours de partie), par nom. */
    val icons = mapOf(
        "Camille" to "fox",
        "Paul" to "octopus",
        "Julie" to "sunflower",
        "Sam" to "trumpet",
        "Léa" to "butterfly",
        "Max" to "guitar",
        "Hugo" to "penguin",
        "Inès" to "owl",
        "Maximilien-Alexandre" to "owl",
    )

    val players = listOf("Camille", "Paul", "Julie", "Sam", "Léa").mapIndexed { index, name ->
        Player(PlayerId(index + 1L), name, icons.getValue(name))
    }
    val ids = players.map { it.id }

    val variants = PapayooVariants(
        grandSlam = true,
        payooOneBonus = true,
        bet = BetVariant(BetPenalty.Fixed()),
        passRotation = PassRotation.Progressive,
    )

    /** Points des plis dans l'ordre des joueurs. */
    fun round(vararg points: Int, payooOne: Int = 0, papayoo: Int? = null, bets: Map<Int, Int> = emptyMap()) =
        PapayooRoundInput(
            trickPoints = ids.zip(points.toList()).toMap(),
            payooOneHolder = ids[payooOne],
            papayooHolder = papayoo?.let { ids[it] },
            bets = bets.mapKeys { ids[it.key] },
        )

    fun game(records: List<PapayooRoundInput>, target: Int = 350, id: Long = 1) = PapayooSavedGame(
        id = id,
        createdAt = 1_766_200_000_000,
        setup = GameSetup(ids, variants, firstDealer = ids[2]),
        records = records.map { RoundRecord(it, target) },
        target = target,
        finish = null,
    )
}
