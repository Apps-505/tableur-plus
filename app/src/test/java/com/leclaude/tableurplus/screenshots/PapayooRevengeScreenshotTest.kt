package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRevenge
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameActions
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameScreen
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiMapper
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiState
import com.leclaude.tableurplus.feature.papayoo.game.PapayooRulesDialog
import com.leclaude.tableurplus.feature.papayoo.game.PapayooRulesUi
import com.leclaude.tableurplus.feature.papayoo.round.PapayooEntryMode
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryActions
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryForm
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryLogic
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryScreen
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUi
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooSeatUi
import com.leclaude.tableurplus.testing.SampleGames
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Variante « Vengeance » du Papayoo : saisie du Papayoo, vengeances possibles et prises. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w360dp-h1300dp-xhdpi")
class PapayooRevengeScreenshotTest : ScreenshotTest() {

    private val names = listOf("Camille", "Paul", "Julie", "Sam", "Léa", "Maximilien-Alexandre", "Hugo", "Inès")

    /** Saisie de la manche 3, où Sam (4) peut se venger de deux Papayoos de Camille (1). */
    @Composable
    private fun Entry(count: Int, form: PapayooRoundEntryForm, payooOneBonus: Boolean = false) {
        val seats = names.take(count).mapIndexed { index, name -> PapayooSeatUi(PlayerId(index + 1L), name, index) }
        val variants = PapayooVariants(payooOneBonus = payooOneBonus, revenge = PapayooRevengeVariant())
        val entry = PapayooRoundEntryUi(
            roundNumber = 3,
            editing = false,
            seats = seats,
            variants = variants,
            papayooSuit = PapayooSuit.HEARTS,
            form = form,
            evaluation = PapayooRoundEntryLogic.evaluate(
                form,
                seats.map { it.id },
                variants,
                PapayooSuit.HEARTS,
                emptyMap(),
                listOf(PapayooRevenge(PlayerId(4), PlayerId(1), papayoos = 2)),
            ),
        )
        PapayooRoundEntryScreen(PapayooRoundEntryUiState(loading = false, entry = entry), PapayooRoundEntryActions())
    }

    private fun totals(vararg points: Int) =
        points.withIndex().associate { (index, value) -> PlayerId(index + 1L) to value.toString() }

    @Test
    fun entry() = capture("papayoo_round_entry_revenge") {
        Entry(
            count = 5,
            PapayooRoundEntryForm(
                totals = totals(60, 30, 70, 40, 50),
                papayooGiver = PlayerId(4),
                papayooHolder = PlayerId(1),
            ),
        )
    }

    /** Huit joueurs, un nom long, Papayoo pas encore renseigné, Payoo 1 bonus. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1700dp-xhdpi")
    fun entryWithEightPlayers() = capture("papayoo_round_entry_revenge_eight_dark", darkTheme = true) {
        Entry(count = 8, PapayooRoundEntryForm(totals = totals(60, 30, 70, 40, 50, 0, 0, 0)), payooOneBonus = true)
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h1300dp-xhdpi")
    fun detailEntry() = capture("papayoo_round_entry_revenge_detail_en") {
        Entry(
            count = 5,
            PapayooRoundEntryForm(
                mode = PapayooEntryMode.DETAIL,
                payoos = mapOf(PlayerId(1) to setOf(20, 3)),
                detailPapayooHolder = PlayerId(1),
                detailPlayer = PlayerId(1),
                papayooGiver = PlayerId(4),
            ),
        )
    }

    private val game = PapayooGameUiMapper.map(
        SampleGames.revengeGame(0 to 3, 3 to 0, 1 to 2, 1 to 2, 4 to 0),
        SampleGames.players,
    )

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h2000dp-xhdpi")
    fun game() = capture("papayoo_game_revenge") {
        PapayooGameScreen(PapayooGameUiState(loading = false, game = game), PapayooGameActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h1900dp-xhdpi")
    fun gameDark() = capture("papayoo_game_revenge_dark_en", darkTheme = true) {
        PapayooGameScreen(PapayooGameUiState(loading = false, game = game), PapayooGameActions())
    }

    @Test
    fun rules() = capture("papayoo_game_rules_revenge", screen = true) {
        PapayooRulesDialog(PapayooRulesUi.of(SampleGames.revengeGame(0 to 3)), onDismiss = {})
    }
}
