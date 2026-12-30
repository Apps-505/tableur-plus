package com.leclaude.tableurplus.data.repository

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

class AllGamesRepositoryTest {
    private val papayoo = SampleGames.game(emptyList(), id = 1)
    private val skyjo = SkyjoGames.skyjobar().copy(id = 2)
    private val counter = CounterGames.game().copy(id = 4)
    private val skullKing = SkullKingSampleGames.game().copy(id = 5)
    private val papayooRepository = FakePapayooRepository(listOf(papayoo))
    private val skyjoRepository = FakeSkyjoRepository(listOf(skyjo))
    private val counterRepository = FakeCounterRepository(initialGames = listOf(counter))
    private val skullKingRepository = FakeSkullKingRepository(listOf(skullKing))
    private val repository =
        DefaultAllGamesRepository(papayooRepository, skyjoRepository, counterRepository, skullKingRepository)

    @Test
    fun `the games of every kind are read, each under its own game`() = runTest {
        val games = repository.observeGames().first()
        assertEquals(
            listOf(
                SavedGame.Papayoo(papayoo),
                SavedGame.Skyjo(skyjo),
                SavedGame.Counter(counter),
                SavedGame.SkullKing(skullKing),
            ),
            games,
        )
        assertEquals(GameType.entries, games.map { it.type })
    }

    @Test
    fun `a change in any game is seen`() = runTest {
        papayooRepository.games.value = emptyList()
        assertEquals(listOf(2L, 4L, 5L), repository.observeGames().first().map { it.id })
        skyjoRepository.games.value += skyjo.copy(id = 3)
        assertEquals(listOf(2L, 3L, 4L, 5L), repository.observeGames().first().map { it.id })
        counterRepository.games.value = emptyList()
        assertEquals(listOf(2L, 3L, 5L), repository.observeGames().first().map { it.id })
        skullKingRepository.games.value = emptyList()
        assertEquals(listOf(2L, 3L), repository.observeGames().first().map { it.id })
    }
}
