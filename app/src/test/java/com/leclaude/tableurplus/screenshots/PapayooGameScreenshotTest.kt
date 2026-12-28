package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.feature.game.FinishedGameActions
import com.leclaude.tableurplus.feature.game.FinishedGameButtons
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameActions
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameScreen
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiMapper
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiState
import com.leclaude.tableurplus.feature.papayoo.game.PapayooProgressCard
import com.leclaude.tableurplus.feature.papayoo.game.PapayooRulesDialog
import com.leclaude.tableurplus.feature.papayoo.game.PapayooRulesUi
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class PapayooGameScreenshotTest : ScreenshotTest() {

    private val records = listOf(
        round(45, 45, 60, 75, 25, payooOne = 0),
        round(20, 30, 48, 40, 112, payooOne = 4),
        round(50, 40, 60, 70, 30, payooOne = 1),
        round(48, 52, 30, 60, 60, payooOne = 2),
        round(60, 62, 48, 55, 25, payooOne = 4),
        round(70, 45, 70, 40, 25, payooOne = 3),
    )

    private val game = PapayooGameUiMapper.map(SampleGames.game(records), SampleGames.players)

    @Test
    fun inProgress() = capture("papayoo_game_in_progress") {
        PapayooGameScreen(PapayooGameUiState(loading = false, game = game), PapayooGameActions())
    }

    /** Écran assez haut pour montrer les boutons du bas. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w411dp-h1500dp-xxhdpi")
    fun inProgressWithButtons() = capture("papayoo_game_buttons") {
        PapayooGameScreen(PapayooGameUiState(loading = false, game = game), PapayooGameActions())
    }

    @Test
    fun progressWithSelectedPlayer() = capture("papayoo_game_progress_selected") {
        PapayooProgressCard(game, selected = 2, onSelect = {})
    }

    @Test
    fun finished() = capture("papayoo_game_finished", darkTheme = true) {
        val finished = SampleGames.game(records, target = 250).copy(finish = PapayooFinishState(at = 2, manual = false))
        PapayooGameScreen(
            PapayooGameUiState(loading = false, game = PapayooGameUiMapper.map(finished, SampleGames.players)),
            PapayooGameActions(),
        )
    }

    /** « Accueil » et « Rejouer » côte à côte, sur un petit téléphone. */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun finishedButtons() = capture("game_finished_buttons") { FinishedButtons() }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun finishedButtonsDark() = capture("game_finished_buttons_dark", darkTheme = true) { FinishedButtons() }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h800dp-xhdpi")
    fun finishedButtonsEnglish() = capture("game_finished_buttons_en") { FinishedButtons() }

    @Composable
    private fun FinishedButtons() = Box(Modifier.padding(20.dp)) { FinishedGameButtons(FinishedGameActions()) }

    @Test
    fun noRoundYet() = capture("papayoo_game_new") {
        PapayooGameScreen(
            PapayooGameUiState(
                loading = false,
                game = PapayooGameUiMapper.map(SampleGames.game(emptyList()), SampleGames.players),
            ),
            PapayooGameActions(),
        )
    }

    /** Titre à côté des boutons, sur un petit téléphone. */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun small() = capture("papayoo_game_small") {
        PapayooGameScreen(PapayooGameUiState(loading = false, game = game), PapayooGameActions())
    }

    /** Toutes les variantes : le rappel défile. */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun rules() = capture("papayoo_game_rules_small", screen = true) {
        val variants = SampleGames.variants.copy(exactScore = true)
        val game = SampleGames.game(records.take(3)).let { it.copy(setup = it.setup.copy(variants = variants)) }
        PapayooRulesDialog(PapayooRulesUi.of(game), onDismiss = {})
    }

    @Test
    fun rulesWithoutVariant() = capture("papayoo_game_rules_base", screen = true) {
        val game = SampleGames.game(emptyList()).let { it.copy(setup = it.setup.copy(variants = PapayooVariants.NONE)) }
        PapayooRulesDialog(PapayooRulesUi.of(game), onDismiss = {})
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h1500dp-xhdpi")
    fun rulesInEnglish() = capture("papayoo_game_rules_dark_en", darkTheme = true, screen = true) {
        val rules = PapayooRulesUi.of(SampleGames.game(records))
        PapayooRulesDialog(rules.copy(suitOnesRemoved = true), onDismiss = {})
    }
}
