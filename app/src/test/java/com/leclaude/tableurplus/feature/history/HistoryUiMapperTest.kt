package com.leclaude.tableurplus.feature.history

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.savedGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HistoryUiMapperTest {

    private val players = SampleGames.players.map { if (it.name == "Léa") it.copy(name = "Léa Marie") else it }
    private val rounds = listOf(SampleGames.round(10, 10, 10, 210, 10))

    private fun at(date: String) = LocalDateTime.parse(date).toInstant(ZoneOffset.UTC).toEpochMilli()

    private val papayoo = SampleGames.game(rounds, id = 1).copy(
        lastActivityAt = at("2026-12-20T20:00"),
        finish = PapayooFinishState(at = 1, manual = true),
    )
    private val skyjo = SkyjoGames.skyjobar().copy(id = 2, lastActivityAt = at("2026-11-30T23:30"))
    private val old = SampleGames.game(emptyList(), id = 3).copy(lastActivityAt = at("2025-12-31T12:00"))

    private fun map(filter: HistoryFilter = HistoryFilter(), series: List<Series> = emptyList()) = HistoryUiMapper.map(
        games = GameSummaries.of(savedGames(listOf(old, papayoo), listOf(skyjo))),
        players = players,
        filter = filter,
        now = at("2026-12-26T18:00"),
        series = series,
        zone = TimeZone.UTC,
    )

    private fun ids(filter: HistoryFilter) =
        map(filter).flatMap { month -> month.entries.flatMap { it.games }.map { it.item.gameId } }

    @Test
    fun `games are grouped by month, the year is shown only for another year`() {
        val months = map()
        assertEquals(listOf(2026 to 12, 2026 to 11, 2025 to 12), months.map { it.year to it.month })
        assertEquals(listOf(false, false, true), months.map { it.showYear })
        assertEquals(listOf(1L, 2L, 3L), months.map { it.entries.single().games.single().item.gameId })
    }

    @Test
    fun `games are filtered by type and status`() {
        assertEquals(listOf(1L, 3L), ids(HistoryFilter(game = PlayableGame.PAPAYOO)))
        assertEquals(listOf(2L, 3L), ids(HistoryFilter(status = HistoryStatus.IN_PROGRESS)))
        assertEquals(listOf(1L), ids(HistoryFilter(status = HistoryStatus.FINISHED)))
        assertTrue(ids(HistoryFilter(game = PlayableGame.SKYJO, status = HistoryStatus.FINISHED)).isEmpty())
    }

    @Test
    fun `the search ignores accents and capitals and needs every word`() {
        // La partie de Skyjo se joue sans Léa.
        assertEquals(listOf(1L, 3L), ids(HistoryFilter(query = " LEA ")))
        assertEquals(listOf(1L, 2L, 3L), ids(HistoryFilter(query = "cam pau")))
        assertTrue(ids(HistoryFilter(query = "cam zoé")).isEmpty())
    }

    @Test
    fun `details list the ranking, with a crown only in a finished game`() {
        val (finished, running) = map().map { it.entries.single().games.single().players }
        assertEquals(1, finished.indexOfFirst { !it.winner })
        assertEquals("Sam", finished.last().name)
        assertEquals(3, finished.last().colorIndex)
        assertTrue(running.none { it.winner })
        assertTrue((finished + running).all { checkNotNull(it.progress) in 0f..1f })
        assertEquals(running.sortedBy { it.total }, running)
    }

    @Test
    fun `a series gathers its games at the date of the last one, and is found by its name`() {
        val series = listOf(
            Series(7, PlayedGame(GameType.PAPAYOO), "Réveillon", setOf(1, 3)),
            Series(8, PlayedGame(GameType.PAPAYOO), "Vacances", setOf(3)),
        )
        val months = map(series = series)
        assertEquals(listOf(12, 11, 12), months.map { it.month })
        val evening = months.first().entries.single() as HistoryEntryUi.OfSeries
        assertEquals(listOf(1L, 3L), evening.games.map { it.item.gameId })
        // La partie 3, en cours, ne compte pas encore : le gagnant de la partie 1 est en tête.
        assertEquals(listOf("Camille"), evening.leaders)

        val found = map(HistoryFilter(query = "reveil cam"), series).flatMap { it.entries }
        assertEquals(listOf("Réveillon"), found.map { (it as HistoryEntryUi.OfSeries).name })
        val running = map(HistoryFilter(status = HistoryStatus.IN_PROGRESS), series).flatMap { it.entries }
            .filterIsInstance<HistoryEntryUi.OfSeries>()
        assertEquals(listOf(2, 1), running.sortedBy { it.id }.map { it.gameCount })
        assertTrue(running.all { entry -> entry.games.single().item.gameId == 3L })
    }
}
