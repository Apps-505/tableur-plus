package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.skullking.fixtures.JULIE
import com.leclaude.tableurplus.domain.skullking.fixtures.PAUL
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_GAME
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_SETUP
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_TIE_BREAK
import com.leclaude.tableurplus.domain.skullking.fixtures.line
import com.leclaude.tableurplus.domain.skullking.fixtures.skullKingRound
import com.leclaude.tableurplus.domain.testing.assertRefused
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SkullKingGameEngineTest {

    private fun places(game: SkullKingGameProgress) = game.ranking.associate { it.player to it.place }

    @Test
    fun theWholeGameOfTheRules() {
        val game = SkullKingGameEngine.progress(SKULL_KING_SETUP, SKULL_KING_GAME)
        val expected = listOf(
            listOf(10, 30, 10),
            listOf(30, 20, -10),
            listOf(100, 50, 10),
            listOf(90, 40, 70),
            listOf(140, 100, 60),
            listOf(130, 140, 140),
            listOf(200, 70, 200),
            listOf(180, 110, 190),
            listOf(260, 230, 100),
            listOf(250, 220, 250),
        )
        assertEquals(
            expected,
            game.rounds.map { round -> listOf(CAMILLE, PAUL, JULIE).map(round.totalsAfter::getValue) },
        )
        assertTrue(game.isOver)
        assertEquals(mapOf(CAMILLE to 1, JULIE to 1, PAUL to 3), places(game))
        assertEquals(setOf(CAMILLE, JULIE), game.winners)
        assertTrue(game.canTieBreak)
    }

    @Test
    fun aTieBreakHasAsManyCardsAsTheLastRound() {
        val tied = SkullKingGameEngine.progress(SKULL_KING_SETUP, SKULL_KING_GAME)
        assertEquals(SkullKingDeal(number = 11, cards = 10, dealer = PAUL, starter = JULIE), tied.nextDeal)
        val game =
            SkullKingGameEngine.progress(SKULL_KING_SETUP, SKULL_KING_GAME + SKULL_KING_TIE_BREAK, roundCount = 11)
        assertEquals(mapOf(CAMILLE to 310, PAUL to 210, JULIE to 330), game.totals)
        assertTrue(game.isOver)
        assertEquals(setOf(JULIE), game.winners)
        assertFalse(game.canTieBreak)
    }

    @Test
    fun theLastRoundCorrectedChangesTheWinner() {
        val corrected = SKULL_KING_GAME.dropLast(1) + skullKingRound(10, line(4, 4), line(2, 1), line(5, 5, 50))
        val game = SkullKingGameEngine.progress(SKULL_KING_SETUP, corrected)
        assertEquals(340, game.totals[CAMILLE])
        assertEquals(setOf(CAMILLE), game.winners)
        assertFalse(game.canTieBreak)
    }

    @Test
    fun aTieBeforeTheLastRoundIsNotBrokenYet() {
        val game = SkullKingGameEngine.progress(SKULL_KING_SETUP, SKULL_KING_GAME.take(7))
        assertEquals(setOf(CAMILLE, JULIE), game.winners)
        assertFalse(game.isOver)
        assertFalse(game.canTieBreak)
        assertFalse(SkullKingGameEngine.progress(SKULL_KING_SETUP, SKULL_KING_GAME.take(9)).isOver)
    }

    @Test
    fun aNewGameStartsAtZeroWithOneCard() {
        val game = SkullKingGameEngine.progress(SKULL_KING_SETUP, emptyList())
        assertEquals(mapOf(CAMILLE to 0, PAUL to 0, JULIE to 0), game.totals)
        assertEquals(SkullKingDeal(number = 1, cards = 1, dealer = CAMILLE, starter = PAUL), game.nextDeal)
    }

    @Test
    fun theCardsFollowTheRoundUpToWhatTheDeckAllows() {
        (2..7).forEach { players ->
            val cards = (1..11).map { SkullKingDealRules.cards(it, players) }
            assertEquals((1..10).toList() + 10, cards, "$players joueurs")
        }
        assertEquals((1..8).toList() + listOf(8, 8, 8), (1..11).map { SkullKingDealRules.cards(it, 8) })
    }

    @Test
    fun theDealTurnsClockwiseAndTheNextPlayerStarts() {
        val setup = SKULL_KING_SETUP.copy(firstDealer = JULIE)
        assertEquals(listOf(JULIE, CAMILLE, PAUL, JULIE), (1..4).map { SkullKingDealRules.dealer(setup, it) })
        assertEquals(listOf(CAMILLE, PAUL, JULIE, CAMILLE), (1..4).map { SkullKingDealRules.starter(setup, it) })
    }

    @Test
    fun anImpossibleRoundIsRefused() {
        val setup = SKULL_KING_SETUP
        val wrongCards = skullKingRound(2, line(1, 1), line(1, 1), line(0, 0))
        assertRefused("nombre de cartes") { SkullKingGameEngine.progress(setup, listOf(wrongCards)) }
        val wrongTotal = skullKingRound(1, line(1, 1), line(1, 1), line(0, 0))
        assertRefused("WrongTrickTotal") { SkullKingGameEngine.progress(setup, listOf(wrongTotal)) }
        val eleven = SKULL_KING_GAME + SKULL_KING_TIE_BREAK
        assertRefused("Plus de manches") { SkullKingGameEngine.progress(setup, eleven) }
        assertRefused("Pas assez de manches") { SkullKingGameEngine.progress(setup, emptyList(), roundCount = 9) }
    }

    @Test
    fun aGameHasTwoToEightDifferentPlayersAndADealer() {
        fun setup(count: Int) = SkullKingGameSetup((1L..count).map(::PlayerId), PlayerId(1))
        assertEquals(2..8, setup(2).players.size..setup(8).players.size)
        assertRefused("Nombre de joueurs") { setup(1) }
        assertRefused("Nombre de joueurs") { setup(9) }
        assertRefused("deux fois") { SkullKingGameSetup(listOf(CAMILLE, CAMILLE), CAMILLE) }
        assertRefused("donneur") { SkullKingGameSetup(listOf(CAMILLE, PAUL), JULIE) }
    }
}
