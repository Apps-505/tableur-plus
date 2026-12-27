package com.leclaude.tableurplus.data

import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.data.repository.DefaultPapayooRepository
import com.leclaude.tableurplus.data.repository.DefaultPlayerRepository
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import kotlin.test.assertNotNull

/** Base et joueurs des tests de [DefaultPapayooRepository], avec les tables communes. */
abstract class PapayooRepositoryTestBase {
    protected lateinit var database: TableurPlusDatabase
    protected lateinit var games: DefaultPapayooRepository
    protected lateinit var seating: List<PlayerId>
    protected lateinit var players: DefaultPlayerRepository

    protected val variants = PapayooVariants(
        grandSlam = true,
        bet = PapayooBetVariant(PapayooBetPenalty.Fixed(points = 20)),
        passRotation = PapayooPassRotation.LeftRight(withNoPassRound = true),
    )

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        val time = FakeTimeSource()
        players = DefaultPlayerRepository(database.playerDao(), time)
        seating = listOf("Camille", "Paul", "Julie").map { players.addPlayer(it).getOrThrow().id }
        games = DefaultPapayooRepository(database, time)
    }

    @After
    fun tearDown() {
        database.close()
    }

    protected fun round(a: Int, b: Int, c: Int, bets: Map<PlayerId, Int> = emptyMap()) = PapayooRoundInput(
        trickPoints = mapOf(seating[0] to a, seating[1] to b, seating[2] to c),
        papayooSuit = PapayooSuit.CLUBS,
        bets = bets,
    )

    protected suspend fun game(id: Long): PapayooSavedGame = assertNotNull(games.observeGame(id).first())
}
