package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultGameRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.data.repository.DefaultSkyjoRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.Int
import kotlin.Long
import kotlin.collections.List
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Suppression d'une partie copiée : chaque manche doit rester comptée une seule fois. */
@RunWith(AndroidJUnit4::class)
class GameRepositoryTest {

    private lateinit var database: TableurPlusDatabase
    private lateinit var skyjo: DefaultSkyjoRepository
    private lateinit var games: DefaultGameRepository
    private lateinit var players: List<PlayerId>

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        val time = FakeTimeSource()
        val repository = DefaultPlayerRepository(database.playerDao(), time)
        players = listOf("Camille", "Paul").map { repository.addPlayer(it).getOrThrow().id }
        skyjo = DefaultSkyjoRepository(database, time)
        games = DefaultGameRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** Partie de Skyjo de [rounds] manches. */
    private suspend fun played(rounds: Int): Long {
        val id = skyjo.createGame(SkyjoGameSetup(players, SkyjoGameMode.CLASSIC.settings))
        repeat(rounds) { skyjo.addRound(id, round(3)) }
        return id
    }

    private fun round(score: Int) = SkyjoRoundInput(players.associateWith { score }, players.first())

    private suspend fun game(id: Long) = assertNotNull(skyjo.observeGame(id).first())

    private suspend fun inherited(id: Long) = game(id).records.map { it.inherited }

    @Test
    fun deletingAGameKeepsThePlayers() = runTest {
        val id = played(rounds = 2)
        games.deleteGame(id)
        assertNull(skyjo.observeGame(id).first())
        assertEquals(2, database.playerDao().getAll().size)
        assertFailsWith<IllegalArgumentException> { games.deleteGame(id) }
    }

    @Test
    fun theOldestCopyTakesTheRoundsAndTheOthersBecomeItsCopies() = runTest {
        val original = played(rounds = 2)
        val first = skyjo.duplicateGame(original, null)
        val second = skyjo.duplicateGame(original, null)
        skyjo.addRound(first, round(5))

        games.deleteGame(original)

        assertEquals(listOf(false, false, false), inherited(first))
        assertNull(game(first).sourceGameId)
        assertEquals(listOf(true, true), inherited(second))
        assertEquals(first, game(second).sourceGameId)
    }

    @Test
    fun aRoundTheOldestCopyNoLongerHasGoesToTheNextOne() = runTest {
        val original = played(rounds = 2)
        val first = skyjo.duplicateGame(original, null)
        val second = skyjo.duplicateGame(original, null)
        skyjo.deleteLastRound(first)

        games.deleteGame(original)

        assertEquals(listOf(false), inherited(first))
        assertEquals(listOf(true, false), inherited(second))
    }

    @Test
    fun deletingACopyDoesNotCountTheRoundsOfItsSourceTwice() = runTest {
        val original = played(rounds = 1)
        val copy = skyjo.duplicateGame(original, null)
        skyjo.addRound(copy, round(5))
        val copyOfCopy = skyjo.duplicateGame(copy, null)

        games.deleteGame(copy)

        assertEquals(listOf(false), inherited(original))
        assertEquals(listOf(true, false), inherited(copyOfCopy))
        assertEquals(original, game(copyOfCopy).sourceGameId)
    }
}
