package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.testing.SampleGames.ids

/** Parties d'exemple, avec les joueurs de [SampleGames]. */
object SkullKingSampleGames {
    val allVariants = SkullKingVariants(keptBonus = true, kraken = true, whiteWhale = true, loot = true)

    fun line(bid: Int, tricks: Int, bonus: Int = 0) = SkullKingPlayerRound(bid, tricks, bonus)

    /** Une ligne par joueur, dans l'ordre de la table. */
    fun round(vararg lines: SkullKingPlayerRound) = SkullKingRoundInput(ids.zip(lines).toMap())

    /** Les cinq premières manches de l'exemple de `REGLES.md` : 140, 100 et 60. */
    val fiveRounds = listOf(
        round(line(0, 0), line(1, 1, 10), line(0, 0)),
        round(line(1, 1), line(1, 0), line(0, 1)),
        round(line(2, 2, 30), line(0, 0), line(1, 1)),
        round(line(1, 2), line(2, 1), line(1, 1, 40)),
        round(line(0, 0), line(3, 3), line(1, 2)),
    )

    /** Les cinq manches suivantes : Camille et Julie finissent à 250, Paul à 220. */
    val tenRounds = fiveRounds + listOf(
        round(line(2, 1), line(1, 1, 20), line(4, 4)),
        round(line(3, 3, 10), line(0, 1), line(3, 3)),
        round(line(2, 4), line(2, 2), line(3, 2)),
        round(line(4, 4), line(3, 3, 60), line(0, 2)),
        round(line(3, 4), line(2, 1), line(5, 5, 50)),
    )

    fun game(
        rounds: List<SkullKingRoundInput> = emptyList(),
        variants: SkullKingVariants = SkullKingVariants(),
        playerCount: Int = 3,
        roundCount: Int = SkullKingGameLimits.ROUNDS,
    ) = SkullKingSavedGame(
        id = 1,
        createdAt = 1_766_200_000_000,
        // Julie distribue la sixième manche, comme sur les maquettes.
        setup = SkullKingGameSetup(ids.take(playerCount), firstDealer = ids[0], variants),
        records = rounds.mapIndexed { index, input -> SkullKingRoundRecord(index + 1, input) },
        finish = null,
        roundCount = roundCount,
    )
}
