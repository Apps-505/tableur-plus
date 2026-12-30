package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.skullking.fixtures.JULIE
import com.leclaude.tableurplus.domain.skullking.fixtures.PAUL
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_SETUP
import com.leclaude.tableurplus.domain.skullking.fixtures.line
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import kotlin.test.Test
import kotlin.test.assertEquals

/** Exemples de docs/REGLES.md, « Skull King ». */
class SkullKingRoundScorerTest {

    private fun score(cards: Int, line: SkullKingPlayerRound): Int =
        SkullKingRoundScorer.score(SkullKingRoundInput(mapOf(CAMILLE to line)), cards).getValue(CAMILLE).score

    @Test
    fun example1EveryTrickOfASuccessfulBidIsWorth20() = assertEquals(60, score(3, line(3, 3)))

    @Test
    fun example2TwoTricksTooMany() = assertEquals(-20, score(5, line(2, 4)))

    @Test
    fun example3TwoTricksMissing() = assertEquals(-20, score(5, line(4, 2)))

    @Test
    fun example4ASuccessfulZeroBidIsWorth10ForEachCard() = assertEquals(70, score(7, line(0, 0)))

    @Test
    fun example5AFailedZeroBidLoses10ForEachCard() = assertEquals(-90, score(9, line(0, 2)))

    @Test
    fun example6AFailedZeroBidDoesNotDependOnTheTricks() = assertEquals(-90, score(9, line(0, 1)))

    @Test
    fun example7TheBonusIsAdded() {
        val input = SkullKingRoundInput(mapOf(CAMILLE to line(1, 1, 50)))
        val result = SkullKingRoundScorer.score(input, 6).getValue(CAMILLE)
        assertEquals(SkullKingRoundResult(bidScore = 20, bonus = 50), result)
        assertEquals(70, result.score)
    }

    @Test
    fun example8OneTrickMissing() = assertEquals(-10, score(6, line(2, 1)))

    @Test
    fun example9AZeroBidAtTheLastRoundWithEightPlayers() =
        assertEquals(80, score(SkullKingDealRules.cards(10, playerCount = 8), line(0, 0)))

    private fun errors(cards: Int, vararg lines: SkullKingPlayerRound): List<SkullKingRoundError> {
        val players = listOf(CAMILLE, PAUL, JULIE).take(lines.size)
        val setup = SkullKingGameSetup(players, CAMILLE)
        return SkullKingRoundScorer.validate(SkullKingRoundInput(players.zip(lines).toMap()), setup, cards)
    }

    @Test
    fun theTricksAddUpToTheCards() {
        assertEquals(emptyList(), errors(6, line(1, 1), line(1, 1), line(4, 4)))
        assertEquals(
            listOf<SkullKingRoundError>(SkullKingRoundError.WrongTrickTotal(total = 5, expected = 6)),
            errors(6, line(1, 1), line(1, 1), line(3, 3)),
        )
        assertEquals(
            listOf<SkullKingRoundError>(SkullKingRoundError.WrongTrickTotal(total = 7, expected = 6)),
            errors(6, line(1, 1), line(1, 1), line(5, 5)),
        )
    }

    @Test
    fun withTwoPlayersTheMissingTricksAreTheGhosts() {
        assertEquals(emptyList(), errors(6, line(0, 0), line(0, 0)))
        assertEquals(emptyList(), errors(6, line(2, 2), line(4, 4)))
        assertEquals(
            listOf<SkullKingRoundError>(SkullKingRoundError.WrongTrickTotal(total = 7, expected = 6)),
            errors(6, line(3, 3), line(4, 4)),
        )
    }

    @Test
    fun aBidGoesFromZeroToTheCardsWhateverTheirTotal() {
        assertEquals(emptyList(), errors(3, line(3, 3), line(3, 0), line(3, 0)))
        assertEquals(
            listOf<SkullKingRoundError>(SkullKingRoundError.InvalidBid(PAUL), SkullKingRoundError.InvalidBid(JULIE)),
            errors(3, line(3, 3), line(-1, 0), line(4, 0)),
        )
    }

    @Test
    fun theTricksOfAPlayerGoFromZeroToTheCards() = assertEquals(
        listOf<SkullKingRoundError>(
            SkullKingRoundError.InvalidTricks(CAMILLE),
            SkullKingRoundError.InvalidTricks(PAUL),
        ),
        errors(3, line(1, -1), line(1, 4), line(0, 0)),
    )

    @Test
    fun aBonusIsAMultipleOf10UpTo240() {
        fun withBonus(bonus: Int) = errors(1, line(1, 1, bonus), line(0, 0), line(0, 0))
        listOf(0, 10, 230, 240).forEach { assertEquals(emptyList(), withBonus(it), "$it") }
        listOf(-10, 5, 250).forEach {
            assertEquals(listOf<SkullKingRoundError>(SkullKingRoundError.InvalidBonus(CAMILLE)), withBonus(it), "$it")
        }
    }

    @Test
    fun aBonusNeedsASuccessfulBidOfOneTrickOrMore() = assertEquals(
        listOf<SkullKingRoundError>(SkullKingRoundError.InvalidBonus(CAMILLE), SkullKingRoundError.InvalidBonus(PAUL)),
        errors(2, line(1, 2, 10), line(0, 0, 10), line(0, 0)),
    )

    @Test
    fun everyPlayerIsNeededAndNobodyElse() {
        val mismatch = listOf<SkullKingRoundError>(SkullKingRoundError.PlayersMismatch)
        val input = SkullKingRoundInput(mapOf(CAMILLE to line(1, 1), PAUL to line(0, 0)))
        assertEquals(mismatch, SkullKingRoundScorer.validate(input, SKULL_KING_SETUP, 1))
        assertEquals(
            mismatch,
            SkullKingRoundScorer.validate(input, SkullKingGameSetup(listOf(CAMILLE, PlayerId(9)), CAMILLE), 1),
        )
    }
}
