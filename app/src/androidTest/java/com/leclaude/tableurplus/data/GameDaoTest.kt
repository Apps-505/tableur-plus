package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity
import com.leclaude.tableurplus.data.db.SetupChangePlayerEntity
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.domain.model.GameType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tables communes : un seul historique et une seule liste de joueurs pour tous les jeux. */
@RunWith(AndroidJUnit4::class)
class GameDaoTest {

    private lateinit var database: TableurPlusDatabase
    private val dao get() = database.gameDao()

    @Before
    fun setUp() {
        database = inMemoryDatabase()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun players(vararg names: String): List<Long> {
        val repository = DefaultPlayerRepository(database.playerDao(), FakeTimeSource())
        return names.map { repository.addPlayer(it).getOrThrow().id.value }
    }

    private fun game(type: GameType, at: Long, source: Long? = null) =
        GameEntity(type = type.code, createdAt = at, lastActivityAt = at, sourceGameId = source)

    @Test
    fun gamesOfBothTypesShareTheHistoryAndThePlayers() = runTest {
        val (camille, paul, lea) = players("Camille", "Paul", "Léa")
        dao.createGame(game(GameType.PAPAYOO, at = 1), listOf(camille, paul, lea))
        dao.createGame(game(GameType.SKYJO, at = 2), listOf(lea, camille))

        val history = dao.observeAll().first()
        assertEquals(listOf("skyjo", "papayoo"), history.map { it.game.type })
        assertEquals(listOf(lea, camille), history.first().players.sortedBy { it.seat }.map { it.playerId })
    }

    @Test
    fun aPlayerSitsOnlyOnceAtATable() = runTest {
        val (camille) = players("Camille")
        assertTrue(runCatching { dao.createGame(game(GameType.SKYJO, at = 1), listOf(camille, camille)) }.isFailure)
        // Transaction annulée : aucune partie à moitié créée.
        assertTrue(dao.observeAll().first().isEmpty())
    }

    @Test
    fun deletingAGameKeepsItsCopyAndThePlayers() = runTest {
        val (camille, paul) = players("Camille", "Paul")
        val original = dao.createGame(game(GameType.SKYJO, at = 1), listOf(camille, paul))
        dao.insertRound(RoundEntity(gameId = original, number = 1))
        val change = dao.insertChange(SetupChangeEntity(gameId = original, beforeRound = 2))
        dao.insertChangePlayers(listOf(SetupChangePlayerEntity(change, seat = 0, playerId = camille)))
        dao.createGame(game(GameType.SKYJO, at = 2, source = original), listOf(camille, paul))

        dao.deleteGame(original)

        assertNull(dao.observeAll().first().single().game.sourceGameId)
        assertEquals(2, database.playerDao().getAll().size)
    }
}
