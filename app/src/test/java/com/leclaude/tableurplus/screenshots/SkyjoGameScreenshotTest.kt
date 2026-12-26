package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.domain.skyjo.model.GameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.FinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SavedGame
import com.leclaude.tableurplus.feature.skyjo.game.EndAction
import com.leclaude.tableurplus.feature.skyjo.game.EndDialog
import com.leclaude.tableurplus.feature.skyjo.game.EndRequest
import com.leclaude.tableurplus.feature.skyjo.game.GameActions
import com.leclaude.tableurplus.feature.skyjo.game.GameUiMapper
import com.leclaude.tableurplus.feature.skyjo.game.GameUiState
import com.leclaude.tableurplus.feature.skyjo.game.RulesDialog
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameScreen
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
import kotlinx.coroutines.flow.map
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Écran d'une partie de Skyjo, rappel des règles et fin à repousser. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h1500dp-xhdpi")
class SkyjoGameScreenshotTest : ScreenshotTest() {

    private fun state(game: SavedGame) =
        GameUiState(loading = false, game = GameUiMapper.map(game, SampleGames.players))

    @Test
    fun inProgress() =
        capture("skyjo_game_in_progress") { SkyjoGameScreen(state(SkyjoGames.skyjobar()), GameActions()) }

    @Test
    fun survival() = capture("skyjo_game_survival_dark", darkTheme = true) {
        SkyjoGameScreen(state(SkyjoGames.survival()), GameActions())
    }

    @Test
    fun finished() = capture("skyjo_game_finished") {
        val rounds = SkyjoGames.game(GameSettings(GameEnd.RoundCount(2)), round(4, 25, 31, 18), round(27, 38, 9, 13))
        SkyjoGameScreen(state(rounds.copy(finish = FinishState(at = 1, manual = false))), GameActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun noRoundYet() = capture("skyjo_game_new_en") {
        SkyjoGameScreen(state(SkyjoGames.game(GameMode.SKYJOBAR.settings)), GameActions())
    }

    @Test
    fun rules() = capture("skyjo_game_rules", screen = true) { RulesDialog(GameMode.SURVIVAL.settings, onDismiss = {}) }

    @Test
    fun extend() = capture("skyjo_game_extend", screen = true) {
        val settings = GameSettings(GameEnd.PointLimit(100, maxRounds = 2))
        val game = SkyjoGames.game(settings, round(4, 25, 31, 18), round(27, 80, 9, 13))
        EndDialog(checkNotNull(EndRequest.of(game, EndAction.RESUME)), onConfirm = {}, onDismiss = {})
    }
}
