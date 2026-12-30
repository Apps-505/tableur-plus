package com.leclaude.tableurplus.data.interrupted

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.GameRepository
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.component.get
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class CounterInterruptedWriteTest : InterruptedWriteTest() {

    private val counters by lazy { get<CounterRepository>() }
    private val table get() = seats.take(3)

    private fun round(vararg points: Int) = table.zip(points.toList()).toMap()

    private suspend fun counter() = counters.createCounter(
        Counter(0, "Belote", "four_leaf_clover", ScoreOrder.HIGHEST_WINS, CounterEnd.Target(1000)),
    ).getOrThrow()

    private suspend fun played(vararg points: IntArray): Long {
        val id = counters.createGame(counter(), table, CounterEnd.Target(1000))
        points.forEach { counters.addRound(id, round(*it)) }
        return id
    }

    @Test
    fun `a new game`() = runBlocking<Unit> {
        val counter = counter()
        failures.atEveryRow("Création") { counters.createGame(counter, table, CounterEnd.Manual) }
    }

    @Test
    fun `the entry of a round, then the round that ends the game`() = runBlocking {
        val id = played(intArrayOf(950, 980, 400))
        failures.atEveryRow("Saisie") { counters.saveDraft(id, CounterRoundDraft(round(60, 60))) }
        failures.atEveryRow("Dernière manche") { counters.addRound(id, round(60, 60, 100)) }
    }

    @Test
    fun `a corrected round, then deleted with the change that followed it`() = runBlocking {
        val id = played(intArrayOf(5, 30, 12), intArrayOf(4, 8, 15))
        failures.atEveryRow("Manche corrigée") { counters.replaceLastRound(id, round(4, 9, 15)) }
        failures.atEveryRow("Fin changée") { counters.changeEnd(id, CounterEnd.Target(1500)) }
        failures.atEveryRow("Fin remplacée") { counters.changeEnd(id, CounterEnd.Manual) }
        failures.atEveryRow("Manche supprimée") { counters.deleteLastRound(id) }
    }

    @Test
    fun `a game resumed or copied, then deleted`() = runBlocking<Unit> {
        val id = played(intArrayOf(950, 980, 400), intArrayOf(60, 60, 100))
        failures.atEveryRow("Copie") { counters.duplicateGame(id, CounterEnd.Target(1500)) }
        failures.atEveryRow("Reprise") { counters.resumeGame(id, CounterEnd.Target(1500)) }
        failures.atEveryRow("Suppression") { get<GameRepository>().deleteGame(id) }
    }
}
