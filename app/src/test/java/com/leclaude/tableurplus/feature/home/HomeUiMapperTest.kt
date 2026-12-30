package com.leclaude.tableurplus.feature.home

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.feature.gamelist.GameSettingsUi
import com.leclaude.tableurplus.feature.gamelist.LeaderUi
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.savedGames
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeUiMapperTest {

    private val players = listOf("Paul", "Élodie", "Fanny", "Camille").mapIndexed { index, name ->
        Player(PlayerId(index + 1L), name, "fox")
    }

    /** Partie des [points].size premiers joueurs, avec une manche de ces points (aucune si [played] est faux). */
    private fun game(
        vararg points: Int,
        id: Long = 1,
        played: Boolean = true,
        finished: Boolean = false,
    ): PapayooSavedGame {
        val ids = players.take(points.size).map { it.id }
        val round = PapayooRoundRecord(PapayooRoundInput(ids.zip(points.toList()).toMap()), TARGET)
        return PapayooSavedGame(
            id = id,
            createdAt = id,
            setup = PapayooGameSetup(ids, PapayooVariants.NONE),
            records = if (played) listOf(round) else emptyList(),
            target = TARGET,
            finish = if (finished) PapayooFinishState(at = id, manual = true) else null,
        )
    }

    private fun map(vararg games: PapayooSavedGame) =
        HomeUiMapper.map(savedGames(papayoo = games.toList()), players, now = 99)

    @Test
    fun `players are in alphabetical order with their table colour, score and progress`() {
        val shown = map(game(100, 50, 40, 60)).currentGame!!.players
        assertEquals(listOf("Camille", "Élodie", "Fanny", "Paul"), shown.map { it.name })
        assertEquals(listOf(3, 1, 2, 0), shown.map { it.colorIndex })
        assertEquals(listOf(60, 50, 40, 100), shown.map { it.total })
        assertEquals(0.5f, shown.last().progress)
    }

    @Test
    fun `the three first ranks are shown, ties share one and skip the next`() {
        assertEquals(listOf(3, 2, 1, null), map(game(100, 50, 40, 60)).currentGame!!.players.map { it.badge })
        assertEquals(listOf(1, 1, 3, null), map(game(120, 30, 70, 30)).currentGame!!.players.map { it.badge })
    }

    @Test
    fun `only the first rank is shown for three players, none before the first round`() {
        assertEquals(listOf(null, 1, null), map(game(100, 90, 60)).currentGame!!.players.map { it.badge })
        val notPlayed = map(game(0, 0, 0, 0, played = false)).currentGame!!.players
        assertTrue(notPlayed.all { it.badge == null })
    }

    @Test
    fun `the game used last is on top while in progress, others are listed by last use`() {
        val state = map(
            game(50, 100, 100, id = 1).copy(lastActivityAt = 80),
            game(50, 100, 100, id = 2).copy(lastActivityAt = 10),
            game(50, 50, 150, id = 3, finished = true).copy(lastActivityAt = 50),
        )
        assertEquals(1L, state.currentGame?.gameId)
        assertEquals(80L, state.currentGame?.savedAt)
        assertNull(state.finishedGame)
        assertEquals(listOf(3L, 2L), state.recentGames.map { it.gameId })
        assertEquals(99L, state.now)
    }

    @Test
    fun `the game used last is on top once finished, an older one in progress is listed`() {
        val series = listOf(Series(1, PlayedGame(GameType.PAPAYOO), "Réveillon", setOf(1, 3)))
        val games = listOf(
            game(50, 100, 100, id = 1).copy(lastActivityAt = 50),
            game(50, 50, 150, id = 3, finished = true).copy(lastActivityAt = 80),
        )
        val state = HomeUiMapper.map(savedGames(papayoo = games), players, now = 99, series)
        assertNull(state.currentGame)
        val finished = state.finishedGame!!
        assertEquals(3L, finished.item.gameId)
        assertEquals(listOf("Élodie", "Paul"), finished.item.leaders.map { it.name })
        assertEquals(80L, finished.item.savedAt)
        assertEquals(GameSettingsUi.Papayoo(TARGET, emptyList()), finished.settings)
        assertEquals(listOf("Réveillon" to 2), finished.series.map { it.name to it.number })
        assertEquals(listOf(1L), state.recentGames.map { it.gameId })
    }

    @Test
    fun `under a finished game, the last game in progress is always listed`() {
        val finished = (4L..8L).map { game(50, 100, 100, id = it, finished = true) }
        val state = map(*finished.toTypedArray(), game(50, 100, 100, id = 1), game(50, 100, 100, id = 2))
        assertEquals(8L, state.finishedGame?.item?.gameId)
        assertEquals(listOf(7L, 6L, 2L), state.recentGames.map { it.gameId })
        assertEquals(listOf(7L, 2L), state.recentGames(2).map { it.gameId })
        assertEquals(listOf(2L), state.recentGames(1).map { it.gameId })
        assertTrue(state.recentGames(0).isEmpty())
    }

    @Test
    fun `under a finished game, the last games are listed in order when they include the one in progress`() {
        val state = map(*(1L..5L).map { game(50, 100, 100, id = it, finished = it == 5L || it == 3L) }.toTypedArray())
        assertEquals(listOf(4L, 3L, 2L), state.recentGames.map { it.gameId })
        assertEquals(listOf(4L), state.recentGames(1).map { it.gameId })
    }

    @Test
    fun `under a game in progress, the last games are listed without exception`() {
        val finished = (2L..5L).map { game(50, 100, 100, id = it, finished = true) }
        val state = map(*finished.toTypedArray(), game(50, 100, 100, id = 1), game(50, 100, 100, id = 6))
        assertEquals(6L, state.currentGame?.gameId)
        assertEquals(listOf(5L, 4L, 3L), state.recentGames.map { it.gameId })
    }

    @Test
    fun `the current game gives its place in its series`() {
        val games = listOf(3L, 1L, 2L).map { game(50, 100, 100, id = it, finished = it != 3L) }
        val series = listOf(
            Series(1, PlayedGame(GameType.PAPAYOO), "Vacances", setOf(3)),
            Series(2, PlayedGame(GameType.PAPAYOO), "Réveillon", setOf(1, 3)),
            Series(3, PlayedGame(GameType.PAPAYOO), "Autre", setOf(2)),
        )
        val current = HomeUiMapper.map(savedGames(papayoo = games), players, now = 99, series).currentGame!!
        assertEquals(listOf("Réveillon" to 2, "Vacances" to 1), current.series.map { it.name to it.number })
    }

    @Test
    fun `only three other games are listed`() {
        val state = map(*(1L..5L).map { game(50, 100, 100, id = it) }.toTypedArray())
        assertEquals(5L, state.currentGame?.gameId)
        assertEquals(listOf(4L, 3L, 2L), state.recentGames.map { it.gameId })
    }

    @Test
    fun `listed games name every leader or winner, or nobody before the first round`() {
        val state = map(
            game(50, 50, 150, id = 1, finished = true),
            game(0, 0, 0, id = 2, played = false, finished = true),
            game(50, 100, 100, id = 3),
        )
        val (notPlayed, won) = state.recentGames
        assertTrue(notPlayed.leaders.isEmpty())
        assertEquals(listOf(LeaderUi("Élodie", 1), LeaderUi("Paul", 0)), won.leaders)
        assertEquals(listOf(3, 1), listOf(won.playerCount, won.roundsPlayed))
        assertTrue(won.finished)
    }

    @Test
    fun `Skyjo games are mixed with the others and have a bar only with a point limit`() {
        val papayoo = game(50, 100, 100, id = 1).copy(lastActivityAt = 50)
        val skyjo = SkyjoGames.skyjobar().copy(id = 1, lastActivityAt = 60)
        val state = HomeUiMapper.map(savedGames(listOf(papayoo), listOf(skyjo)), SampleGames.players, now = 99)
        val current = state.currentGame!!
        assertEquals(PlayableGame.SKYJO, current.game)
        assertEquals(GameSettingsUi.Skyjo(skyjo.progress.setup.settings), current.settings)
        val camille = current.players.first()
        assertEquals(camille.total / 100f, camille.progress)
        assertEquals(listOf(PlayableGame.PAPAYOO), state.recentGames.map { it.game })

        val rounds = SkyjoGames.game(SkyjoGameSettings(SkyjoGameEnd.RoundCount(5)), SkyjoGames.round(4, 30, 30, -2))
        val withoutLimit = HomeUiMapper.map(savedGames(skyjo = listOf(rounds)), SampleGames.players, now = 99)
        assertTrue(withoutLimit.currentGame!!.players.all { it.progress == null })
    }

    private companion object {
        const val TARGET = 200
    }
}
