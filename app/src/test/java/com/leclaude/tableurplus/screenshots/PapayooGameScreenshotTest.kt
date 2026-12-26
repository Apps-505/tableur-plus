package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.rules.FinishState
import com.leclaude.tableurplus.feature.papayoo.game.GameActions
import com.leclaude.tableurplus.feature.papayoo.game.GameScreen
import com.leclaude.tableurplus.feature.papayoo.game.GameUiMapper
import com.leclaude.tableurplus.feature.papayoo.game.GameUiState
import com.leclaude.tableurplus.feature.papayoo.game.ProgressCard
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

    private val game = GameUiMapper.map(SampleGames.game(records), SampleGames.players)

    @Test
    fun inProgress() = capture("papayoo_game_in_progress") {
        GameScreen(GameUiState(loading = false, game = game), GameActions())
    }

    /** Écran assez haut pour montrer les boutons du bas. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w411dp-h1500dp-xxhdpi")
    fun inProgressWithButtons() = capture("papayoo_game_buttons") {
        GameScreen(GameUiState(loading = false, game = game), GameActions())
    }

    @Test
    fun progressWithSelectedPlayer() = capture("papayoo_game_progress_selected") {
        ProgressCard(game, selected = 2, onSelect = {})
    }

    @Test
    fun finished() = capture("papayoo_game_finished", darkTheme = true) {
        val finished = SampleGames.game(records, target = 250).copy(finish = FinishState(at = 2, manual = false))
        GameScreen(GameUiState(loading = false, game = GameUiMapper.map(finished, SampleGames.players)), GameActions())
    }

    @Test
    fun noRoundYet() = capture("papayoo_game_new") {
        GameScreen(
            GameUiState(loading = false, game = GameUiMapper.map(SampleGames.game(emptyList()), SampleGames.players)),
            GameActions(),
        )
    }
}
