package com.leclaude.tableurplus.feature.skyjo.round

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * L'aperçu d'une manche est le résultat enregistré, pour une nouvelle manche puis en la corrigeant, avec toutes les
 * combinaisons de variantes comptées par l'appli.
 */
class SkyjoPreviewAllVariantsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val switch = listOf(false, true)

    private val allVariants = switch.flatMap { closingBonus ->
        switch.flatMap { rescue ->
            switch.flatMap { milestones ->
                switch.flatMap { survival ->
                    switch.map { rescueKit ->
                        SkyjoVariants(
                            closingBonus = closingBonus,
                            rescue = rescue,
                            milestoneBonus = if (milestones) -15 else null,
                            survival = survival,
                            rescueKit = rescueKit,
                        )
                    }
                }
            }
        }
    }

    /** Seulement rappelées aux joueurs : sans effet sur le résultat d'une manche. */
    private val withoutEffect = setOf(
        SkyjoVariant.IDENTICAL_ROW,
        SkyjoVariant.STRAIGHT,
        SkyjoVariant.GAMBLER,
        SkyjoVariant.DOUBLE_DISCARD,
        SkyjoVariant.ME_FIRST,
    )

    @Test
    fun `every variant is tried or has no effect`() {
        val tried = allVariants.flatMap { SkyjoVariant.active(SkyjoGameSettings(variants = it)) }.toSet()
        assertEquals(SkyjoVariant.entries - withoutEffect, tried.sorted())
    }

    private fun assertPreviewIsSaved(games: FakeSkyjoRepository, correction: Boolean, scores: List<Int>, closer: Int) {
        val viewModel = SkyjoRoundEntryViewModel(
            SavedStateHandle(mapOf("gameId" to 1L, "correction" to correction)),
            FakePlayerRepository(SampleGames.players),
            games,
            ActionErrors(),
        )
        ids.zip(scores).forEach { (player, score) -> viewModel.setScore(player, score.toString()) }
        viewModel.setCloser(ids[closer])
        val previews = assertNotNull(viewModel.uiState.value.entry).evaluation.previews
        viewModel.save()
        val progress = games.games.value.single().progress
        val where = "${progress.setup.settings.variants}, correction : $correction, $scores"
        assertEquals(2, progress.rounds.size)
        assertEquals(progress.rounds.last().results, previews.mapValues { it.value.result }, where)
        // Partie terminée : le moteur ne donne plus de kit, il n'y a pas de manche suivante.
        if (!progress.isOver) assertEquals(progress.kitHolders, previews.filterValues { it.getsKit }.keys, where)
    }

    @Test
    fun `the preview is the saved result with every combination of variants`() = allVariants.forEach { variants ->
        val settings = SkyjoGameSettings(variants = variants)
        val games =
            FakeSkyjoRepository(listOf(SkyjoGames.game(settings, round(60, 40, 80, 20, closer = 3), playerCount = 4)))
        // Pile la limite et au-delà, puis fermeture ratée pile sur la limite, puis Coup double jusqu'à un palier.
        assertPreviewIsSaved(games, correction = false, scores = listOf(40, 15, 25, 5), closer = 3)
        assertPreviewIsSaved(games, correction = true, scores = listOf(20, 35, 15, 30), closer = 0)
        assertPreviewIsSaved(games, correction = true, scores = listOf(20, 35, 25, 15), closer = 3)
    }
}
