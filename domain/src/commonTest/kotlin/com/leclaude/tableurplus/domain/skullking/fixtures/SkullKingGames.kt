package com.leclaude.tableurplus.domain.skullking.fixtures

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord

val CAMILLE = PlayerId(1)
val PAUL = PlayerId(2)
val JULIE = PlayerId(3)

val SKULL_KING_SETUP = SkullKingGameSetup(listOf(CAMILLE, PAUL, JULIE), firstDealer = CAMILLE)

fun line(bid: Int, tricks: Int, bonus: Int = 0) = SkullKingPlayerRound(bid, tricks, bonus)

fun skullKingRound(
    cards: Int,
    camille: SkullKingPlayerRound,
    paul: SkullKingPlayerRound,
    julie: SkullKingPlayerRound,
) = SkullKingRoundRecord(cards, SkullKingRoundInput(mapOf(CAMILLE to camille, PAUL to paul, JULIE to julie)))

/** Partie entière de docs/REGLES.md, « Skull King ». */
val SKULL_KING_GAME = listOf(
    skullKingRound(1, line(0, 0), line(1, 1, 10), line(0, 0)),
    skullKingRound(2, line(1, 1), line(1, 0), line(0, 1)),
    skullKingRound(3, line(2, 2, 30), line(0, 0), line(1, 1)),
    skullKingRound(4, line(1, 2), line(2, 1), line(1, 1, 40)),
    skullKingRound(5, line(0, 0), line(3, 3), line(1, 2)),
    skullKingRound(6, line(2, 1), line(1, 1, 20), line(4, 4)),
    skullKingRound(7, line(3, 3, 10), line(0, 1), line(3, 3)),
    skullKingRound(8, line(2, 4), line(2, 2), line(3, 2)),
    skullKingRound(9, line(4, 4), line(3, 3, 60), line(0, 2)),
    skullKingRound(10, line(3, 4), line(2, 1), line(5, 5, 50)),
)

/** Départage de cette partie, au même nombre de cartes que la dernière manche. */
val SKULL_KING_TIE_BREAK = skullKingRound(10, line(3, 3), line(4, 3), line(4, 4))
