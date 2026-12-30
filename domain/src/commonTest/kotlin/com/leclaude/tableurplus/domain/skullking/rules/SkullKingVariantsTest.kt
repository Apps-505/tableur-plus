package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.skullking.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.skullking.fixtures.JULIE
import com.leclaude.tableurplus.domain.skullking.fixtures.PAUL
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_GAME
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_SETUP
import com.leclaude.tableurplus.domain.skullking.fixtures.line
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals

/** Exemples de docs/REGLES.md, « Skull King », avec une ou plusieurs variantes. */
class SkullKingVariantsTest {

    private val none = SkullKingVariants()
    private val kept = SkullKingVariants(keptBonus = true)
    private val loot = SkullKingVariants(loot = true)
    private val kraken = SkullKingVariants(kraken = true)
    private val whale = SkullKingVariants(whiteWhale = true)
    private val all = SkullKingVariants(keptBonus = true, kraken = true, whiteWhale = true, loot = true)

    /** Score d'une saisie acceptée, null si son bonus est refusé. */
    private fun score(variants: SkullKingVariants, cards: Int, line: SkullKingPlayerRound): Int? {
        if (line.bonus !in SkullKingRoundScorer.bonusRange(line, variants)) return null
        return SkullKingRoundScorer.score(SkullKingRoundInput(mapOf(CAMILLE to line)), cards).getValue(CAMILLE).score
    }

    private fun check(expected: Map<SkullKingVariants, Int?>, cards: Int, line: SkullKingPlayerRound) =
        expected.forEach { (variants, score) -> assertEquals(score, score(variants, cards, line), "$variants") }

    @Test
    fun example10TheBonusOfAFailedBid() =
        check(mapOf(none to null, loot to null, kept to 10, all to 10), 6, line(2, 1, 20))

    @Test
    fun example11TheBonusOfAFailedZeroBid() =
        check(mapOf(none to null, loot to null, kept to -70, all to -70), 9, line(0, 1, 20))

    @Test
    fun example12AScoreOfZero() = check(mapOf(none to null, kept to 0), 6, line(3, 1, 20))

    @Test
    fun example13TheLootOfASuccessfulZeroBid() =
        check(mapOf(none to null, kept to null, loot to 80, all to 80), 6, line(0, 0, 20))

    @Test
    fun aFailedBidWithoutTrickHasNoBonus() = check(mapOf(kept to null, all to null), 6, line(2, 0, 10))

    @Test
    fun aZeroBidOnlyHasTheLootOfOneOrTwoAlliances() {
        listOf(0 to 60, 20 to 80, 40 to 100).forEach { (bonus, score) ->
            check(mapOf(loot to score, all to score), 6, line(0, 0, bonus))
        }
        listOf(10, 30, 60).forEach { check(mapOf(loot to null, all to null), 6, line(0, 0, it)) }
    }

    @Test
    fun theLootRaisesTheHighestBonusOfASuccessfulBid() {
        check(mapOf(none to 260, loot to 260, kept to 260, all to 260), 6, line(1, 1, 240))
        check(mapOf(none to null, kept to null, loot to 300, all to 300), 6, line(1, 1, 280))
        check(mapOf(loot to null, all to null), 6, line(1, 1, 290))
        check(mapOf(kept to 230, all to 230), 6, line(2, 1, 240))
        check(mapOf(kept to null, all to null), 6, line(2, 1, 250))
    }

    private fun errors(
        variants: SkullKingVariants,
        cards: Int,
        tricks: List<Int>,
        kraken: Boolean = false,
        whale: Boolean = false,
    ): List<SkullKingRoundError> {
        val players = listOf(CAMILLE, PAUL, JULIE).take(tricks.size)
        val lines = players.zip(tricks).toMap().mapValues { (_, count) -> line(count, count) }
        val setup = SkullKingGameSetup(players, CAMILLE, variants)
        return SkullKingRoundScorer.validate(SkullKingRoundInput(lines, kraken, whale), setup, cards)
    }

    private fun wrongTotal(total: Int, expected: Int) =
        listOf<SkullKingRoundError>(SkullKingRoundError.WrongTrickTotal(total, expected))

    @Test
    fun example14ADestroyedTrickIsMissing() {
        val tricks = listOf(1, 0, 4)
        assertEquals(wrongTotal(5, 6), errors(none, 6, tricks))
        assertEquals(wrongTotal(5, 6), errors(kraken, 6, tricks))
        assertEquals(emptyList(), errors(kraken, 6, tricks, kraken = true))
        assertEquals(emptyList(), errors(whale, 6, tricks, whale = true))
        assertEquals(wrongTotal(6, 5), errors(kraken, 6, listOf(1, 1, 4), kraken = true))
    }

    @Test
    fun theKrakenAndTheWhaleCanEachTakeATrick() {
        assertEquals(emptyList(), errors(all, 6, listOf(1, 0, 3), kraken = true, whale = true))
        assertEquals(wrongTotal(3, 4), errors(all, 6, listOf(1, 0, 2), kraken = true, whale = true))
        assertEquals(emptyList(), errors(all, 1, listOf(0, 0, 0), kraken = true))
        assertEquals(wrongTotal(0, -1), errors(all, 1, listOf(0, 0, 0), kraken = true, whale = true))
    }

    @Test
    fun aTrickIsOnlyLostToACardOfTheGame() {
        fun notAllowed(variant: SkullKingVariant) =
            listOf<SkullKingRoundError>(SkullKingRoundError.LostTrickNotAllowed(variant))
        assertEquals(notAllowed(SkullKingVariant.KRAKEN), errors(whale, 6, listOf(1, 0, 4), kraken = true))
        assertEquals(notAllowed(SkullKingVariant.WHITE_WHALE), errors(kraken, 6, listOf(1, 0, 4), whale = true))
    }

    /** Un pli peut toujours manquer, à cause du fantôme : il n'y a rien à signaler. */
    @Test
    fun withTwoPlayersNoLostTrickIsReported() {
        val beasts = SkullKingVariants(kraken = true, whiteWhale = true)
        assertEquals(emptyList(), errors(beasts, 6, listOf(1, 2)))
        assertEquals(
            listOf<SkullKingRoundError>(SkullKingRoundError.LostTrickNotAllowed(SkullKingVariant.KRAKEN)),
            errors(beasts, 6, listOf(1, 2), kraken = true),
        )
    }

    @Test
    fun theLootNeedsThreePlayers() {
        assertEquals(all.copy(loot = false), all.forPlayers(2))
        assertEquals(all, all.forPlayers(3))
        assertRefused("Butin") { SkullKingGameSetup(listOf(CAMILLE, PAUL), CAMILLE, loot) }
        SkullKingGameSetup(listOf(CAMILLE, PAUL), CAMILLE, all.copy(loot = false))
    }

    @Test
    fun theVariantsDoNotChangeAGameThatNeverUsesThem() {
        val base = SkullKingGameEngine.progress(SKULL_KING_SETUP, SKULL_KING_GAME)
        val varied = SkullKingGameEngine.progress(SKULL_KING_SETUP.copy(variants = all), SKULL_KING_GAME)
        assertEquals(base.rounds, varied.rounds)
    }
}
