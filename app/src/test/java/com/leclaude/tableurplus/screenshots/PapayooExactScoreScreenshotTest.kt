package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameActions
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameScreen
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiMapper
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooEntryMode
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryActions
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryForm
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryLogic
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryScreen
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUi
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooSeatUi
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SampleGames.round
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Variante « Score exact » du Papayoo : le total divisé par deux est expliqué dans la saisie et dans le tableau. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w360dp-h1300dp-xhdpi")
class PapayooExactScoreScreenshotTest : ScreenshotTest() {

    private val variants = PapayooVariants(exactScore = true, revenge = PapayooRevengeVariant())

    /** Sam a donné le Papayoo à Camille, puis Camille le lui rend : 90 + 90 + 20 = 200, et Julie 100 + 100 = 200. */
    private val first = round(60, 0, 100, 90, 0, papayoo = 0).copy(papayooGiver = ids[3], payooOneHolder = null)
    private val second = round(40, 20, 100, 90, 0, papayoo = 3).copy(papayooGiver = ids[0], payooOneHolder = null)

    private fun game(vararg rounds: PapayooRoundInput): PapayooSavedGame =
        SampleGames.game(rounds.toList(), target = 200).let { it.copy(setup = it.setup.copy(variants = variants)) }

    private val totals = PapayooRoundEntryForm(
        totals = second.trickPoints.mapValues { it.value.toString() },
        papayooHolder = second.papayooHolder,
        papayooGiver = second.papayooGiver,
    )

    /** Les mêmes points, carte par carte. */
    private val cards = PapayooRoundEntryForm(
        mode = PapayooEntryMode.DETAIL,
        payoos = mapOf(
            ids[0] to setOf(1, 19, 20),
            ids[1] to setOf(2, 18),
            ids[2] to setOf(3, 10, 12, 13, 14, 15, 16, 17),
            ids[3] to setOf(4, 5, 6, 7, 8, 9, 11),
        ),
        detailPapayooHolder = second.papayooHolder,
        detailPlayer = ids[0],
        papayooGiver = second.papayooGiver,
    )

    @Composable
    private fun Entry(form: PapayooRoundEntryForm = totals) {
        val game = game(first)
        val rules = game.progress.nextRound
        val entry = PapayooRoundEntryUi(
            roundNumber = 2,
            editing = false,
            seats = SampleGames.players.mapIndexed { index, player -> PapayooSeatUi(player.id, player.name, index) },
            variants = variants,
            papayooSuit = null,
            form = form,
            evaluation = PapayooRoundEntryLogic.evaluate(form, ids, variants, null, emptyMap(), rules.revenges),
            halvings = PapayooGameLifecycle.preview(game, second, correction = false).halvings,
        )
        PapayooRoundEntryScreen(PapayooRoundEntryUiState(loading = false, entry = entry), PapayooRoundEntryActions())
    }

    @Composable
    private fun Game() = PapayooGameScreen(
        PapayooGameUiState(loading = false, game = PapayooGameUiMapper.map(game(first, second), SampleGames.players)),
        PapayooGameActions(),
    )

    private fun count(text: String) = composeRule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    @Test
    fun entry() {
        capture("papayoo_round_entry_exact_score") { Entry() }
        assertEquals(2, count("Score exact\u00A0: 200\u00A0→\u00A0100"))
    }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h2000dp-xhdpi")
    fun detailEntry() {
        composeRule.setContent { TableurPlusTheme { Entry(cards) } }
        assertEquals(2, count("Score exact\u00A0: 200\u00A0→\u00A0100"))
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h1300dp-xhdpi")
    fun entryDark() = capture("papayoo_round_entry_exact_score_dark_en", darkTheme = true) { Entry() }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h2000dp-xhdpi")
    fun game() {
        capture("papayoo_game_exact_score") { Game() }
        assertEquals(1, count("Julie\u00A0: Score exact, 200\u00A0→\u00A0100"))
        assertEquals(1, count("Sam\u00A0: Score exact, 200\u00A0→\u00A0100"))
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h1900dp-xhdpi")
    fun gameDark() = capture("papayoo_game_exact_score_dark_en", darkTheme = true) { Game() }
}
