package com.leclaude.tableurplus.data.interrupted

import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.testing.FreshAppRule
import com.leclaude.tableurplus.testing.WriteFailures
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * Commun aux essais d'enregistrement interrompu : une action qui échoue au milieu ne laisse rien d'écrit
 * (docs/ARCHITECTURE.md, « Base de données »).
 */
abstract class InterruptedWriteTest : KoinComponent {

    @get:Rule
    val freshApp = FreshAppRule()

    protected lateinit var failures: WriteFailures
    protected lateinit var seats: List<PlayerId>

    @Before
    fun prepare() = runBlocking {
        val players = get<PlayerRepository>()
        seats = listOf("Camille", "Paul", "Julie", "Léa").map { players.addPlayer(it, "fox").getOrThrow().id }
        failures = WriteFailures(get<TableurPlusDatabase>())
        failures.install()
    }
}
