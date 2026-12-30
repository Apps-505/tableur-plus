package com.leclaude.tableurplus.domain.skullking.achievements

import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.achievements.PlayerAchievements
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.skullking.fixtures.JULIE
import com.leclaude.tableurplus.domain.skullking.fixtures.PAUL
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_GAME
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_SETUP
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_TIE_BREAK
import com.leclaude.tableurplus.domain.skullking.fixtures.line
import com.leclaude.tableurplus.domain.skullking.fixtures.skullKingRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import kotlin.test.Test
import kotlin.test.assertEquals

class SkullKingAchievementsTest {

    private fun game(records: List<SkullKingRoundRecord>, variants: SkullKingVariants = SkullKingVariants()) =
        SkullKingSavedGame(
            id = 1,
            createdAt = 1,
            setup = SKULL_KING_SETUP.copy(variants = variants),
            records = records,
            finish = SkullKingFinishState(at = 1, manual = true),
            roundCount = maxOf(10, records.size),
        )

    /** Camille joue [lines], une par manche ; Paul remporte les autres plis, et Julie rate toujours sa mise. */
    private fun rounds(vararg lines: SkullKingPlayerRound) = lines.mapIndexed { index, mine ->
        val cards = index + 1
        skullKingRound(cards, mine, line(cards - mine.tricks, cards - mine.tricks), line(1, 0))
    }

    private fun earned(
        records: List<SkullKingRoundRecord>,
        player: PlayerId = CAMILLE,
        variants: SkullKingVariants = SkullKingVariants(),
    ) = SkullKingAchievements.of(player, game(records, variants))

    private val missed = line(1, 0)
    private val made = line(0, 0)

    @Test
    fun aStowawayMakesAZeroBidWithEightCardsOrMore() {
        assertEquals(emptySet(), earned(rounds(*Array(6) { missed }, made)))
        assertEquals(setOf(Achievement.STOWAWAY), earned(rounds(*Array(7) { missed }, made)))
        assertEquals(setOf(Achievement.STOWAWAY), earned(rounds(*Array(8) { missed }, made)))
        // Mise à zéro ratée, ou autre mise réussie.
        assertEquals(setOf(Achievement.SHIPWRECK), earned(rounds(*Array(7) { missed }, line(0, 1))))
        assertEquals(emptySet(), earned(rounds(*Array(7) { missed }, line(1, 1))))
    }

    @Test
    fun aMetronomeMakesFiveBidsInARow() {
        assertEquals(emptySet(), earned(rounds(made, made, made, made)))
        assertEquals(setOf(Achievement.METRONOME), earned(rounds(made, line(1, 1), made, made, made)))
        // Cinq réussies, mais pas de suite.
        assertEquals(emptySet(), earned(rounds(made, made, made, made, missed, made)))
        assertEquals(setOf(Achievement.METRONOME), earned(rounds(missed, made, made, made, made, made)))
    }

    @Test
    fun aJackpotIsABonusOfSixtyOrMore() {
        assertEquals(emptySet(), earned(rounds(line(1, 1, 50))))
        assertEquals(setOf(Achievement.JACKPOT), earned(rounds(line(1, 1, 60))))
        // Bonus gardé d'une mise ratée.
        val kept = SkullKingVariants(keptBonus = true)
        assertEquals(setOf(Achievement.JACKPOT), earned(rounds(line(0, 1, 60)), variants = kept))
    }

    @Test
    fun aShipwreckLosesEightyPointsOrMoreInARound() {
        assertEquals(emptySet(), earned(rounds(*Array(6) { missed }, line(0, 1))))
        assertEquals(setOf(Achievement.SHIPWRECK), earned(rounds(*Array(7) { missed }, line(0, 1))))
        // Points de la manche, bonus gardé compris : −80 + 20.
        val kept = SkullKingVariants(keptBonus = true)
        assertEquals(emptySet(), earned(rounds(*Array(7) { missed }, line(0, 1, 20)), variants = kept))
    }

    @Test
    fun theReferenceGameGivesOneToPaulAndOneToJulie() {
        assertEquals(emptySet(), earned(SKULL_KING_GAME))
        assertEquals(setOf(Achievement.JACKPOT), earned(SKULL_KING_GAME, PAUL))
        assertEquals(setOf(Achievement.SHIPWRECK), earned(SKULL_KING_GAME, JULIE))
    }

    @Test
    fun roundsTakenFromAnotherGameAreIgnored() {
        val copied = SKULL_KING_GAME.map { it.copy(inherited = true) }
        assertEquals(emptySet(), earned(copied, PAUL))
        assertEquals(emptySet(), earned(copied, JULIE))
        // Quatre mises réussies dans la copie, une seule avant.
        val five = rounds(made, made, made, made, made)
        assertEquals(emptySet(), earned(five.mapIndexed { index, round -> round.copy(inherited = index == 0) }))
    }

    /** Les scores sont des multiples de 10 : dix points d'avance sont le plus petit écart. */
    @Test
    fun buzzerBeaterIsTenPointsAhead() {
        fun buzzer(records: List<SkullKingRoundRecord>, player: PlayerId) =
            PlayerAchievements.of(player, listOf(SavedGame.SkullKing(game(records)))).of(Achievement.BUZZER_BEATER).size

        // Manche 1 : 20 pour Paul, 10 pour les deux autres.
        val close = listOf(skullKingRound(1, line(0, 0), line(1, 1), line(0, 0)))
        assertEquals(1, buzzer(close, PAUL))
        assertEquals(0, buzzer(close, CAMILLE))
        // 30 contre 10 ; puis 250 à égalité ; puis 330 contre 310.
        assertEquals(0, buzzer(listOf(skullKingRound(1, line(0, 0), line(1, 1, 10), line(0, 0))), PAUL))
        assertEquals(0, buzzer(SKULL_KING_GAME, JULIE))
        assertEquals(0, buzzer(SKULL_KING_GAME + SKULL_KING_TIE_BREAK, JULIE))
    }

    @Test
    fun theCourseFollowsTheRankingOfEachRound() {
        val course = SkullKingAchievements.course(game(SKULL_KING_GAME))
        assertEquals(10, course.rounds.size)
        assertEquals(mapOf(CAMILLE to 2, PAUL to 1, JULIE to 2), course.rounds.first().places)
        assertEquals(mapOf(CAMILLE to 1, PAUL to 3, JULIE to 1), course.rounds.last().places)
        assertEquals(mapOf(CAMILLE to 250, PAUL to 220, JULIE to 250), course.totals)
    }
}
