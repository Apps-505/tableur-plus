package com.leclaude.tableurplus.feature.skullking.round

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames.line
import com.leclaude.tableurplus.testing.SkullKingSampleGames.round
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** L'aperçu d'une manche, nouvelle ou corrigée, est le résultat enregistré, avec toutes les variantes combinées. */
class SkullKingPreviewAllVariantsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val switch = listOf(false, true)

    private val allVariants = switch.flatMap { keptBonus ->
        switch.flatMap { kraken ->
            switch.flatMap { whale -> switch.map { loot -> SkullKingVariants(keptBonus, kraken, whale, loot) } }
        }
    }

    @Test
    fun `every variant is tried`() =
        assertEquals(SkullKingVariant.entries, allVariants.flatMap { SkullKingVariant.active(it) }.toSet().sorted())

    private fun assertPreviewIsSaved(games: FakeSkullKingRepository, correction: Boolean, input: SkullKingRoundInput) {
        val viewModel = SkullKingRoundEntryViewModel(
            SavedStateHandle(mapOf("gameId" to 1L, "correction" to correction)),
            FakePlayerRepository(SampleGames.players),
            games,
            ActionErrors(),
        )
        input.players.forEach { (player, line) ->
            viewModel.setBid(player, line.bid.toString())
            viewModel.setTricks(player, line.tricks.toString())
            viewModel.setBonus(player, line.bonus.toString())
        }
        viewModel.confirmBids(true)
        viewModel.setLostTrick(SkullKingVariant.KRAKEN, input.krakenTrick)
        viewModel.setLostTrick(SkullKingVariant.WHITE_WHALE, input.whaleTrick)
        val seats = assertNotNull(viewModel.uiState.value.entry).evaluation.seats
        viewModel.save()
        val where = "${games.games.value.single().setup.variants}, correction : $correction, $input"
        assertTrue(assertNotNull(viewModel.uiState.value.entry).saved, where)
        val last = games.games.value.single().progress.rounds.last()
        assertEquals(input, last.record.input, where)
        assertEquals(last.results, seats.mapValues { it.value.result }, where)
        assertEquals(last.totalsAfter, seats.mapValues { it.value.totalAfter }, where)
    }

    @Test
    fun `the preview is the saved result with every combination of variants`() = allVariants.forEach { variants ->
        val games =
            FakeSkullKingRepository(listOf(SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds, variants)))
        val missedBonus = if (variants.keptBonus) 20 else 0
        val loot = if (variants.loot) 20 else 0
        val lost = listOf(variants.kraken, variants.whiteWhale).count { it }
        val input = round(line(2, 1, missedBonus), line(0, 0, loot), line(5 - lost, 5 - lost, 240 + loot))
            .copy(krakenTrick = variants.kraken, whaleTrick = variants.whiteWhale)
        assertPreviewIsSaved(games, correction = false, input)
        assertPreviewIsSaved(games, correction = true, round(line(0, 1, missedBonus), line(2, 2, 10), line(4, 3)))
    }
}
