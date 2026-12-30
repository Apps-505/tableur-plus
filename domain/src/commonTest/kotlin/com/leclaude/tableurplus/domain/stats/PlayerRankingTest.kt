package com.leclaude.tableurplus.domain.stats

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayerRankingTest {
    private val a = PlayerId(1)
    private val b = PlayerId(2)
    private val c = PlayerId(3)
    private val d = PlayerId(4)

    /** Une manche, scores dans l'ordre des places voulues ; fermée par le dernier, qui le reste même doublé. */
    private fun game(vararg scores: Pair<PlayerId, Int>, finishedAt: Long? = 1): SavedGame {
        val round = SkyjoRoundInput(mapOf(*scores), scores.maxBy { it.second }.first)
        return SavedGame.Skyjo(
            SkyjoSavedGame(
                id = 1,
                createdAt = 0,
                setup = SkyjoGameSetup(scores.map { it.first }, SkyjoGameMode.CLASSIC.settings),
                records = listOf(SkyjoRoundRecord(round)),
                finish = finishedAt?.let { SkyjoFinishState(it, manual = true) },
            ),
        )
    }

    /** Partie dont les joueurs finissent dans cet ordre. */
    private fun order(players: List<PlayerId>, finishedAt: Long? = 1) = game(
        *players.mapIndexed { index, player -> player to 10 * (index + 1) }.toTypedArray(),
        finishedAt = finishedAt,
    )

    private fun times(count: Int, game: SavedGame) = List(count) { game }

    private fun ranks(games: List<SavedGame>, sort: RankingSort = RankingSort.SHARE) =
        PlayerRanking.of(games, sort).ranked.associate { it.record.player to it.place }

    @Test
    fun fiveFinishedGamesAreNeededToBeRanked() {
        val ranking = PlayerRanking.of(times(4, order(listOf(a, b))) + order(listOf(a, c)), RankingSort.SHARE)
        assertEquals(listOf(RankedRecord(1, PlayerRecord(a, games = 5, wins = 5, averagePlace = 1.0))), ranking.ranked)
        assertEquals(mapOf(b to 4, c to 1), ranking.unranked.associate { it.player to it.games })
        assertEquals(setOf(a), ranking.leaders)
    }

    @Test
    fun gamesInProgressDoNotCount() {
        val running = order(listOf(a, b), finishedAt = null)
        val ranking = PlayerRanking.of(times(4, order(listOf(a, b))) + running, RankingSort.SHARE)
        assertTrue(ranking.ranked.isEmpty())
        assertTrue(ranking.leaders.isEmpty())
        assertEquals(listOf(4, 4), ranking.unranked.map { it.games })
        assertTrue(PlayerRanking.of(listOf(running), RankingSort.SHARE).unranked.isEmpty())
    }

    @Test
    fun aTiedFirstPlaceIsAWin() {
        val ranking = PlayerRanking.of(times(5, game(a to 1, b to 1, c to 9)), RankingSort.SHARE)
        assertEquals(mapOf(a to 5, b to 5, c to 0), ranking.ranked.associate { it.record.player to it.record.wins })
        assertEquals(setOf(a, b), ranking.leaders)
    }

    @Test
    fun theSortChoosesBetweenShareAndNumberOfWins() {
        // A : 3 victoires sur 5 ; B : 5 sur 10.
        val games = times(3, order(listOf(a, c))) + times(2, order(listOf(c, a))) +
            times(5, order(listOf(b, d))) + times(5, order(listOf(d, b)))
        assertEquals(1, ranks(games, RankingSort.SHARE)[a])
        assertEquals(2, ranks(games, RankingSort.SHARE)[b])
        assertEquals(1, ranks(games, RankingSort.WINS)[b])
        assertEquals(3, ranks(games, RankingSort.WINS)[a])
    }

    @Test
    fun equalWinsAreSeparatedByShareThenByAveragePlace() {
        // A et B : 3 victoires, sur 5 et sur 6 ; la place moyenne de B est pourtant meilleure.
        val games = times(3, order(listOf(a, c))) + times(2, order(listOf(c, d, PlayerId(5), PlayerId(6), a))) +
            times(3, order(listOf(b, d))) + times(3, order(listOf(d, b)))
        val records = PlayerRanking.of(games, RankingSort.WINS).ranked.associate { it.record.player to it }
        assertTrue(records.getValue(b).record.averagePlace < records.getValue(a).record.averagePlace)
        assertTrue(records.getValue(a).place < records.getValue(b).place)
    }

    @Test
    fun theAveragePlaceSeparatesEqualShares() {
        // Aucune victoire : B est toujours deuxième, C toujours troisième.
        val games = times(5, order(listOf(a, b, c)))
        RankingSort.entries.forEach { assertEquals(mapOf(a to 1, b to 2, c to 3), ranks(games, it)) }
    }

    @Test
    fun playersTiedOnEverythingShareTheirRankAndTheNextOneIsSkipped() {
        val games = times(5, game(a to 1, b to 5, c to 5, d to 9))
        RankingSort.entries.forEach { assertEquals(mapOf(a to 1, b to 2, c to 2, d to 4), ranks(games, it)) }
        assertEquals(listOf(1, 2, 2, 4), PlayerRanking.of(games, RankingSort.SHARE).ranked.map { it.place })
    }

    @Test
    fun equalSharesOverDifferentNumbersOfGamesAreTied() {
        // 2 sur 6 et 4 sur 12, place moyenne 5/3.
        val games = times(2, order(listOf(a, c))) + times(4, order(listOf(c, a))) +
            times(4, order(listOf(b, d))) + times(8, order(listOf(d, b)))
        val places = ranks(games)
        assertEquals(places[a], places[b])
        assertEquals(ranks(games, RankingSort.WINS).getValue(b) + 1, ranks(games, RankingSort.WINS)[a])
    }

    @Test
    fun thePeriodStartsAtItsDateAndTheMinimumAppliesToIt() {
        val games = times(4, order(listOf(a, b), finishedAt = 100)) + order(listOf(a, b), finishedAt = 99)
        val all = PlayerRanking.of(games, RankingSort.SHARE)
        assertEquals(2, all.ranked.size)
        val recent = PlayerRanking.of(games, RankingSort.SHARE, since = 100)
        assertTrue(recent.ranked.isEmpty())
        assertEquals(listOf(4, 4), recent.unranked.map { it.games })
        assertEquals(PlayerRanking(emptyList(), emptyList()), PlayerRanking.of(games, RankingSort.SHARE, since = 101))
    }

    @Test
    fun oneGameCountsOnlyItsOwnGames() {
        // Camille (joueur 1) gagne au Papayoo.
        val papayoo = SavedGame.Papayoo(
            PapayooSavedGame(
                id = 1,
                createdAt = 0,
                setup = PapayooGameSetup(FIVE_PLAYERS, PapayooVariants.NONE),
                records = listOf(PapayooRoundRecord(round5(0, 50, 50, 50, 100), target = 300)),
                target = 300,
                finish = PapayooFinishState(1, manual = true),
            ),
        )
        val games = times(4, order(listOf(b, a))) + papayoo
        assertEquals(PlayerRecord(a, 5, 1, 1.8), PlayerRanking.of(games, RankingSort.SHARE).ranked.last().record)
        val skyjo = PlayerRanking.of(games, RankingSort.SHARE, PlayedGame(GameType.SKYJO))
        assertTrue(skyjo.ranked.isEmpty())
        assertEquals(mapOf(a to 4, b to 4), skyjo.unranked.associate { it.player to it.games })
        assertEquals(5, PlayerRanking.of(games, RankingSort.SHARE, PlayedGame(GameType.PAPAYOO)).unranked.size)
    }

    @Test
    fun aPlayerWhoLeftBeforeTheEndIsNotCounted() {
        val settings = SkyjoGameMode.CLASSIC.settings
        val left = SavedGame.Skyjo(
            SkyjoSavedGame(
                id = 1,
                createdAt = 0,
                setup = SkyjoGameSetup(listOf(a, b, c), settings),
                records = listOf(
                    SkyjoRoundRecord(SkyjoRoundInput(mapOf(a to 1, b to 2, c to 3), a)),
                    SkyjoRoundRecord(SkyjoRoundInput(mapOf(a to 1, b to 2), a)),
                ),
                changes = listOf(SkyjoSetupChange(2, SkyjoGameSetup(listOf(a, b), settings), arrivals = emptyMap())),
                finish = SkyjoFinishState(1, manual = true),
            ),
        )
        assertEquals(setOf(a, b), PlayerRanking.of(listOf(left), RankingSort.SHARE).unranked.map { it.player }.toSet())
    }
}
