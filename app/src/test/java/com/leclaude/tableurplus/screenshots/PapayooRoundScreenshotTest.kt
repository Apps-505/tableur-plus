package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.feature.papayoo.round.PapayooEntryMode
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryActions
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryForm
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryLogic
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryScreen
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUi
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundEntryUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartActions
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartScreen
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartUiMapper
import com.leclaude.tableurplus.feature.papayoo.round.PapayooRoundStartUiState
import com.leclaude.tableurplus.feature.papayoo.round.PapayooSeatUi
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class PapayooRoundScreenshotTest : ScreenshotTest() {

    private val bets = mapOf(ids[0] to 15, ids[2] to 0, ids[4] to 8)
    private val seats = SampleGames.players.mapIndexed { index, player -> PapayooSeatUi(player.id, player.name, index) }

    private fun entry(form: PapayooRoundEntryForm) = PapayooRoundEntryUi(
        roundNumber = 2,
        editing = false,
        seats = seats,
        variants = SampleGames.variants,
        papayooSuit = PapayooSuit.HEARTS,
        form = form,
        evaluation = PapayooRoundEntryLogic.evaluate(form, ids, SampleGames.variants, PapayooSuit.HEARTS, bets),
    )

    @Test
    fun roundStart() = capture("papayoo_round_start") {
        val game = SampleGames.game(listOf(round(50, 50, 50, 50, 50)))
            .copy(draft = PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = bets))
        PapayooRoundStartScreen(
            PapayooRoundStartUiState(loading = false, round = PapayooRoundStartUiMapper.map(game, SampleGames.players)),
            PapayooRoundStartActions(),
        )
    }

    /** Pari refusé : message sous la case, bouton bloqué. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1100dp-xhdpi")
    fun wrongBet() = capture("papayoo_round_start_wrong_bet") {
        val game = SampleGames.game(listOf(round(50, 50, 50, 50, 50)))
            .copy(draft = PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = bets + (ids[0] to 300)))
        PapayooRoundStartScreen(
            PapayooRoundStartUiState(loading = false, round = PapayooRoundStartUiMapper.map(game, SampleGames.players)),
            PapayooRoundStartActions(),
        )
    }

    @Test
    fun totalEntryValid() = capture("papayoo_round_entry_total") {
        val form = PapayooRoundEntryForm(
            totals = ids.zip(listOf("15", "52", "6", "169", "8")).toMap(),
            papayooHolder = ids[3],
            payooOneHolder = ids[4],
        )
        PapayooRoundEntryScreen(
            PapayooRoundEntryUiState(loading = false, entry = entry(form)),
            PapayooRoundEntryActions(),
        )
    }

    /** Enregistrement impossible : le message, juste au-dessus du bouton. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w411dp-h1100dp-xhdpi")
    fun saveFailed() = capture("papayoo_round_entry_save_failed_dark", darkTheme = true) {
        val form = PapayooRoundEntryForm(
            totals = ids.zip(listOf("15", "52", "6", "169", "8")).toMap(),
            papayooHolder = ids[3],
            payooOneHolder = ids[4],
        )
        PapayooRoundEntryScreen(
            PapayooRoundEntryUiState(loading = false, entry = entry(form).copy(saveFailed = true)),
            PapayooRoundEntryActions(),
        )
    }

    @Test
    fun totalEntryIncomplete() = capture("papayoo_round_entry_incomplete") {
        val form = PapayooRoundEntryForm(totals = ids.take(3).zip(listOf("15", "52", "6")).toMap())
        PapayooRoundEntryScreen(
            PapayooRoundEntryUiState(loading = false, entry = entry(form)),
            PapayooRoundEntryActions(),
        )
    }

    @Test
    fun totalEntrySuggestion() = capture("papayoo_round_entry_suggestion") {
        // La proposition apparaît en cours de saisie, comme sur un téléphone, et non dès l'ouverture de l'écran.
        var form by remember { mutableStateOf(PapayooRoundEntryForm()) }
        LaunchedEffect(Unit) {
            form = PapayooRoundEntryForm(totals = ids.take(4).zip(listOf("15", "52", "6", "169")).toMap())
        }
        PapayooRoundEntryScreen(
            PapayooRoundEntryUiState(loading = false, entry = entry(form)),
            PapayooRoundEntryActions(),
        )
    }

    @Test
    fun totalEntryExcess() = capture("papayoo_round_entry_excess_dark", darkTheme = true) {
        val form = PapayooRoundEntryForm(totals = ids.take(4).zip(listOf("15", "52", "26", "169")).toMap())
        PapayooRoundEntryScreen(
            PapayooRoundEntryUiState(loading = false, entry = entry(form)),
            PapayooRoundEntryActions(),
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun detailEntry() = capture("papayoo_round_entry_detail_en") {
        val form = PapayooRoundEntryForm(
            mode = PapayooEntryMode.DETAIL,
            payoos = mapOf(
                ids[0] to setOf(15),
                ids[3] to setOf(2, 3, 5, 9, 11, 12, 14, 16, 18, 19, 20),
                ids[4] to setOf(1, 7),
            ),
            detailPapayooHolder = ids[3],
            detailPlayer = ids[3],
        )
        PapayooRoundEntryScreen(
            PapayooRoundEntryUiState(loading = false, entry = entry(form)),
            PapayooRoundEntryActions(),
        )
    }

    @Test
    fun correctionWithBets() = capture("papayoo_round_entry_correction") {
        val form = PapayooRoundEntryForm(
            totals = ids.zip(listOf("15", "52", "6", "169", "8")).toMap(),
            papayooHolder = ids[3],
            payooOneHolder = ids[4],
            bets = mapOf(ids[0] to "15", ids[2] to "10"),
        )
        PapayooRoundEntryScreen(
            PapayooRoundEntryUiState(loading = false, entry = entry(form).copy(editing = true)),
            PapayooRoundEntryActions(),
        )
    }
}
