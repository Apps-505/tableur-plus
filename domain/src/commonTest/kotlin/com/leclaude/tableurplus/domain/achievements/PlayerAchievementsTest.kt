package com.leclaude.tableurplus.domain.achievements

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.FOUR_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.A
import com.leclaude.tableurplus.domain.skyjo.rules.B
import com.leclaude.tableurplus.domain.skyjo.rules.C
import com.leclaude.tableurplus.domain.skyjo.rules.CLASSIC
import com.leclaude.tableurplus.domain.skyjo.rules.D
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import com.leclaude.tableurplus.domain.skyjo.rules.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Succès de A, au fil de parties de Skyjo entre A, B et C, datées par leur numéro. */
class PlayerAchievementsTest {

    private val won = round(B to 10, A to 1, C to 30)
    private val second = round(B to 10, A to 20, C to 30)
    private val last = round(B to 10, A to 40, C to 30)

    private fun game(
        at: Long,
        vararg rounds: SkyjoRoundRecord,
        copyOf: Long? = null,
        finished: Boolean = true,
        changes: List<SkyjoSetupChange> = emptyList(),
    ) = SavedGame.Skyjo(
        SkyjoSavedGame(
            id = at,
            createdAt = at,
            setup = SkyjoGameSetup(listOf(A, B, C), CLASSIC),
            records = rounds.toList(),
            finish = SkyjoFinishState(at, manual = true).takeIf { finished },
            sourceGameId = copyOf,
            changes = changes,
        ),
    )

    private fun papayoo(at: Long) = SavedGame.Papayoo(
        PapayooSavedGame(
            id = at,
            createdAt = at,
            setup = PapayooGameSetup(FOUR_PLAYERS, PapayooVariants.NONE),
            records = listOf(
                PapayooRoundRecord(PapayooRoundInput(FOUR_PLAYERS.zip(listOf(10, 80, 80, 80)).toMap()), 350),
            ),
            target = 350,
            finish = PapayooFinishState(at, manual = true),
        ),
    )

    /** Parties où chaque palier a été obtenu. */
    private fun games(achievement: Achievement, vararg games: SavedGame) =
        PlayerAchievements.of(A, games.toList()).of(achievement).map { it.gameId }

    private fun wins(numbers: IntRange) = numbers.map { game(it.toLong(), won) }.toTypedArray()

    @Test
    fun eachStepIsUnlockedOnceAndDatedFromItsGame() {
        val result = PlayerAchievements.of(A, wins(1..11).toList())
        assertEquals(
            listOf(
                AchievementUnlock(Achievement.CROWNS, 1, gameId = 1, at = 1),
                AchievementUnlock(Achievement.CROWNS, 2, gameId = 10, at = 10),
            ),
            result.of(Achievement.CROWNS),
        )
        assertEquals(listOf(10L), result.of(Achievement.REGULAR).map { it.gameId })
        assertEquals(11, result.counts[Achievement.CROWNS])
        assertEquals(11, result.counts[Achievement.REGULAR])
    }

    @Test
    fun gamesAreReadInTheOrderTheyEnded() {
        assertEquals(listOf(1L), games(Achievement.CROWNS, game(2, won), game(1, won)))
    }

    @Test
    fun aLaterCorrectionDoesNotMoveTheDate() {
        val corrected = SavedGame.Skyjo(game(1, won).game.copy(lastActivityAt = 9))
        assertEquals(
            AchievementUnlock(Achievement.CROWNS, 1, gameId = 1, at = 1),
            PlayerAchievements.of(A, listOf(game(2, won), corrected)).of(Achievement.CROWNS).single(),
        )
    }

    @Test
    fun gamesInProgressOrWithoutARoundAreIgnored() {
        val games = listOf(game(1, won, finished = false), game(2))
        assertEquals(PlayerAchievements(emptyList(), emptyMap()), PlayerAchievements.of(A, games))
        assertTrue(PlayerAchievements.of(D, wins(1..3).toList()).unlocks.isEmpty())
    }

    @Test
    fun aHatTrickNeedsThreeWinsInARow() {
        assertEquals(listOf(3L), games(Achievement.HAT_TRICK, *wins(1..4)))
        assertEquals(
            emptyList(),
            games(Achievement.HAT_TRICK, game(1, won), game(2, won), game(3, second), game(4, won), game(5, won)),
        )
        // La meilleure série reste affichée après une défaite.
        val counts = PlayerAchievements.of(A, listOf(game(1, won), game(2, won), game(3, second))).counts
        assertEquals(2, counts[Achievement.HAT_TRICK])
    }

    @Test
    fun aSharedFirstPlaceIsAWinButNotByAHair() {
        val shared = round(C to 2, B to 1, A to 1)
        assertEquals(listOf(1L), games(Achievement.CROWNS, game(1, shared)))
        assertEquals(emptyList(), games(Achievement.BUZZER_BEATER, game(1, shared)))
    }

    @Test
    fun buzzerBeaterIsExactlyOnePointAhead() {
        assertEquals(listOf(1L), games(Achievement.BUZZER_BEATER, game(1, round(A to 1, B to 2, C to 30))))
        assertEquals(emptyList(), games(Achievement.BUZZER_BEATER, game(1, round(A to 1, B to 3, C to 30))))
        assertEquals(emptyList(), games(Achievement.BUZZER_BEATER, game(1, round(B to 1, A to 2, C to 30))))
    }

    @Test
    fun allRounderNeedsAWinAtTwoGames() {
        assertEquals(listOf(3L), games(Achievement.VERSATILE, game(1, won), game(2, won), papayoo(3)))
        assertEquals(emptyList(), games(Achievement.VERSATILE, game(1, second), papayoo(3)))
    }

    @Test
    fun aComebackEndsWithAWin() {
        val back = round(B to 40, A to 0, C to 30)
        assertEquals(listOf(1L), games(Achievement.COMEBACK, game(1, last, second, back, back)))
        assertEquals(emptyList(), games(Achievement.COMEBACK, game(1, last, second, second, second)))
        assertEquals(emptyList(), games(Achievement.COMEBACK, game(1, won, won, won, won)))
    }

    @Test
    fun guessWhoIsBackRightAfterALastPlace() {
        assertEquals(listOf(2L), games(Achievement.GUESS_WHO, game(1, last), game(2, won)))
        assertEquals(emptyList(), games(Achievement.GUESS_WHO, game(1, last), game(2, second), game(3, won)))
        assertEquals(emptyList(), games(Achievement.GUESS_WHO, game(1, last), game(2, last)))
        // Une dernière place partagée compte.
        assertEquals(
            listOf(2L),
            games(Achievement.GUESS_WHO, game(1, round(B to 10, A to 30, C to 30)), game(2, won)),
        )
    }

    @Test
    fun aCopyMovesTheCountsButUnlocksNothing() {
        // Troisième victoire dans une copie : obtenue à la partie suivante, même perdue.
        assertEquals(emptyList(), games(Achievement.HAT_TRICK, *wins(1..2), game(3, won, copyOf = 1)))
        assertEquals(
            listOf(4L),
            games(Achievement.HAT_TRICK, *wins(1..2), game(3, won, copyOf = 1), game(4, second)),
        )
        assertEquals(listOf(11L), games(Achievement.REGULAR, *wins(1..9), game(10, won, copyOf = 1), game(11, last)))
        assertEquals(1, PlayerAchievements.of(A, listOf(game(3, won, copyOf = 1))).counts[Achievement.CROWNS])
        // Une dernière place dans une copie est bien la partie d'avant.
        assertEquals(listOf(2L), games(Achievement.GUESS_WHO, game(1, last, copyOf = 9), game(2, won)))
    }

    @Test
    fun severalStepsReachedByCopiesAreUnlockedTogether() {
        val copies = (1L..10L).map { game(it, won, copyOf = 99) }.toTypedArray()
        assertEquals(listOf(11L, 11L), games(Achievement.CROWNS, *copies, game(11, last)))
    }

    @Test
    fun theResultOfACopyGivesNothingLater() {
        val hair = round(A to 1, B to 2, C to 30)
        assertEquals(emptyList(), games(Achievement.BUZZER_BEATER, game(1, hair, copyOf = 9), game(2, won)))
        assertEquals(emptyList(), games(Achievement.GUESS_WHO, game(1, last), game(2, won, copyOf = 1), game(3, won)))
    }

    @Test
    fun aRoundPlayedInACopyUnlocksItsAchievement() {
        val cold = round(B to 10, A to -1, C to 30)
        assertEquals(listOf(1L), games(Achievement.COLD_BLOOD, game(1, won.copy(inherited = true), cold, copyOf = 9)))
        assertEquals(
            emptyList(),
            games(Achievement.COLD_BLOOD, game(1, cold.copy(inherited = true), won, copyOf = 9)),
        )
    }

    /** A joue la première manche, puis laisse sa place à D. */
    private fun leftBy(at: Long, first: SkyjoRoundRecord) = game(
        at,
        first,
        round(B to 1, C to 2, D to 3),
        changes = listOf(SkyjoSetupChange(2, SkyjoGameSetup(listOf(B, C, D), CLASSIC), mapOf(D to 0))),
    )

    @Test
    fun whoeverLeftKeepsOnlyTheAchievementsOfTheirRounds() {
        val left = PlayerAchievements.of(A, listOf(leftBy(1, round(B to 10, A to -1, C to 30))))
        assertEquals(listOf(AchievementUnlock(Achievement.COLD_BLOOD, 1, 1, 1)), left.unlocks)
        assertEquals(mapOf(Achievement.COLD_BLOOD to 1), left.counts)
        // Partie ignorée : elle ne coupe ni une série, ni « juste après ».
        assertEquals(listOf(4L), games(Achievement.HAT_TRICK, *wins(1..2), leftBy(3, last), game(4, won)))
        assertEquals(listOf(3L), games(Achievement.GUESS_WHO, game(1, last), leftBy(2, won), game(3, won)))
        // Elle ne donne pas non plus un palier atteint par une copie.
        assertEquals(
            listOf(5L),
            games(Achievement.HAT_TRICK, *wins(1..2), game(3, won, copyOf = 1), leftBy(4, won), game(5, last)),
        )
    }

    @Test
    fun aFallIsDatedFromTheEndOfTheGame() {
        val five = PapayooSavedGame(
            id = 1,
            createdAt = 1,
            setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE),
            records = listOf(listOf(10, 60, 60, 60, 60), listOf(250, 0, 0, 0, 0)).map {
                val points = FIVE_PLAYERS.zip(it).toMap()
                PapayooRoundRecord(PapayooRoundInput(points), 350)
            },
            target = 350,
            finish = PapayooFinishState(7, manual = true),
        )
        val unlocks = PlayerAchievements.of(A, listOf(SavedGame.Papayoo(five))).unlocks
        assertEquals(
            listOf(
                AchievementUnlock(Achievement.FREE_FALL, 1, 1, 7),
                AchievementUnlock(Achievement.SWEEP, 1, 1, 7),
            ),
            unlocks,
        )
    }
}
