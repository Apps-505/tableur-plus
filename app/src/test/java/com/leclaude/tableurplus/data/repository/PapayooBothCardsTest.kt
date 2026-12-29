package com.leclaude.tableurplus.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.data.backup.BackupMapper
import com.leclaude.tableurplus.data.backup.PapayooBackupMapper
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.testing.FreshAppRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.savedGames
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Un joueur à 40 points désigné pour le Papayoo et le Payoo 1 : refusé à la saisie, gardé s'il est déjà enregistré. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PapayooBothCardsTest : KoinComponent {

    @get:Rule
    val freshApp = FreshAppRule()

    private val variants = PapayooVariants(payooOneBonus = true)

    @Test
    fun `the round is refused, new or corrected`() = runBlocking {
        val games = get<PapayooRepository>()
        val seats = SampleGames.players.map { get<PlayerRepository>().addPlayer(it.name, it.icon).getOrThrow().id }
        val id = games.createGame(PapayooGameSetup(seats, variants), target = 350)

        fun round(points: Int) = SampleGames.round(points, 50, 50, 50, 100 - points, payooOne = 0, papayoo = 0)
            .let { round -> round.copy(trickPoints = seats.zip(round.trickPoints.values).toMap()) }
            .copy(payooOneHolder = seats[0], papayooHolder = seats[0])

        suspend fun assertBothCardsRefused(action: suspend () -> Unit) {
            val refusal = assertFailsWith<IllegalArgumentException> { action() }
            assertTrue("BothCardsWithoutPoints" in refusal.message.orEmpty(), refusal.message)
        }
        assertBothCardsRefused { games.addRound(id, round(40)) }
        games.addRound(id, round(41))
        assertBothCardsRefused { games.replaceLastRound(id, round(40)) }
        assertEquals(31, assertNotNull(games.observeGame(id).first()).progress.totals.getValue(seats[0]))
    }

    @Test
    fun `a backup made before the check is still read`() {
        val old = SampleGames.game(listOf(SampleGames.round(40, 50, 50, 50, 60, payooOne = 0, papayoo = 0)))
            .let { it.copy(setup = it.setup.copy(variants = variants)) }
        val file =
            BackupMapper.decode(BackupMapper.encode(SampleGames.players, savedGames(listOf(old)), exportedAt = 3))
        val read = PapayooBackupMapper.toDomain(file.papayoo.single(), ::PlayerId)
        assertEquals(old, read)
        assertEquals(30, read.progress.totals.getValue(SampleGames.ids[0]))
    }
}
