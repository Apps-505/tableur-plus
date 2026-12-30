package com.leclaude.tableurplus.feature.papayoo.round

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakePlayerRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * L'aperçu de la fin de manche (score, et total divisé par le Score exact) est ce qui est enregistré, pour une
 * nouvelle manche puis en la corrigeant, avec toutes les combinaisons de variantes qui touchent au score.
 */
class PapayooPreviewAllVariantsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** Pour chaque Score exact rencontré : en correction ou non. */
    private val exactScores = mutableListOf<Boolean>()

    private val switch = listOf(false, true)

    private val allVariants = switch.flatMap { grandSlam ->
        switch.flatMap { payooOne ->
            switch.flatMap { bet ->
                switch.flatMap { exactScore ->
                    switch.map { revenge ->
                        PapayooVariants(
                            grandSlam = grandSlam,
                            payooOneBonus = payooOne,
                            bet = if (bet) PapayooBetVariant(PapayooBetPenalty.Fixed(30)) else null,
                            exactScore = exactScore,
                            revenge = if (revenge) PapayooRevengeVariant() else null,
                        )
                    }
                }
            }
        }
    }

    /** L'Écart tournant change les cartes données, jamais les scores. */
    @Test
    fun `every variant is tried or has no effect`() {
        val tried = allVariants.flatMap(PapayooVariant::active).toSet()
        assertEquals(PapayooVariant.entries - PapayooVariant.ROTATION, tried.sorted())
    }

    /** Camille a donné le Papayoo à Paul, qui peut le lui rendre. */
    private fun repository(variants: PapayooVariants): FakePapayooRepository {
        val first = round(20, 90, 70, 40, 30, papayoo = 1).copy(papayooGiver = ids[0])
        // Julie, à 70, tombe pile sur 320 quand un autre joueur fait le Grand Chelem.
        val game = SampleGames.game(listOf(first), target = 320)
        val bets = if (variants.bet == null) emptyMap() else mapOf(ids[0] to 60, ids[1] to 250, ids[2] to 0)
        return FakePapayooRepository(
            listOf(game.copy(setup = game.setup.copy(variants = variants), draft = PapayooRoundDraft(bets = bets))),
        )
    }

    private fun enter(viewModel: PapayooRoundEntryViewModel, input: PapayooRoundInput, giver: PlayerId) {
        input.trickPoints.forEach { (player, points) -> viewModel.setTotal(player, points.toString()) }

        fun form() = assertNotNull(viewModel.uiState.value.entry).form
        // Toucher un joueur déjà choisi le retire.
        if (form().papayooHolder != input.papayooHolder) viewModel.setPapayooHolder(checkNotNull(input.papayooHolder))
        if (form().payooOneHolder !=
            input.payooOneHolder
        ) {
            viewModel.setPayooOneHolder(checkNotNull(input.payooOneHolder))
        }
        if (form().papayooGiver != giver) viewModel.setPapayooGiver(giver)
    }

    private fun assertPreviewIsSaved(games: FakePapayooRepository, input: PapayooRoundInput, correction: Boolean) {
        val viewModel = PapayooRoundEntryViewModel(
            SavedStateHandle(mapOf("gameId" to 1L, "correction" to correction)),
            FakePlayerRepository(SampleGames.players),
            games,
            ActionErrors(),
        )
        enter(viewModel, input, giver = ids[1])
        val entry = assertNotNull(viewModel.uiState.value.entry)
        val preview = assertNotNull(entry.evaluation.score)
        viewModel.save()
        val progress = games.games.value.single().progress
        assertEquals(2, progress.rounds.size)
        assertEquals(input.trickPoints, progress.rounds.last().record.input.trickPoints)
        assertEquals(progress.rounds.last().score, preview, "${progress.setup.variants}, correction : $correction")
        assertEquals(progress.rounds.last().halvings, entry.halvings, "${progress.setup.variants}, $correction")
        if (entry.halvings.isNotEmpty()) exactScores += correction
    }

    @Test
    fun `the preview is the saved score with every combination of variants`() {
        allVariants.forEach { variants ->
            val games = repository(variants)
            val slam = round(250, 0, 0, 0, 0, payooOne = 0, papayoo = 0)
            val shared = round(60, 50, 50, 50, 40, payooOne = 2, papayoo = 0)
            assertPreviewIsSaved(games, slam, correction = false)
            assertPreviewIsSaved(games, shared, correction = true)
            assertPreviewIsSaved(games, slam, correction = true)
        }
        assertEquals(setOf(false, true), exactScores.toSet(), "Score exact en saisie et en correction")
    }
}
