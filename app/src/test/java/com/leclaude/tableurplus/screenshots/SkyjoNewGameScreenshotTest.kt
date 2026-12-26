package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.Variants
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.feature.skyjo.newgame.NewGameForm
import com.leclaude.tableurplus.feature.skyjo.newgame.NewGamePanel
import com.leclaude.tableurplus.feature.skyjo.newgame.SkyjoNewGameActions
import com.leclaude.tableurplus.feature.skyjo.newgame.SkyjoNewGameScreen
import com.leclaude.tableurplus.feature.skyjo.newgame.SkyjoNewGameUiState
import com.leclaude.tableurplus.feature.skyjo.newgame.SkyjoPanelContent
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.Int

/** Volets capturés par leur contenu, sans la fenêtre. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class SkyjoNewGameScreenshotTest : ScreenshotTest() {

    private fun state(settings: SkyjoGameSettings, count: Int = 4) = SkyjoNewGameUiState(
        loading = false,
        source = SettingsSource.LAST_GAME,
        form = NewGameForm(ids.take(count), settings),
        seats = SampleGames.players.take(count).mapIndexed { index, player -> SeatedPlayer(player, index, index) },
        available = SampleGames.players.drop(count),
    )

    private val custom = SkyjoGameSettings(GameEnd.PointLimit(150, maxRounds = 12), Variants(milestoneBonus = -15))

    @Composable
    private fun Panel(state: SkyjoNewGameUiState, panel: NewGamePanel) = Box(Modifier.padding(top = 20.dp)) {
        SkyjoPanelContent(state, panel, SkyjoNewGameActions())
    }

    @Test
    fun classic() = capture("skyjo_new_classic") {
        SkyjoNewGameScreen(state(GameMode.CLASSIC.settings), SkyjoNewGameActions())
    }

    @Test
    fun survivalDark() = capture("skyjo_new_survival_dark", darkTheme = true) {
        SkyjoNewGameScreen(state(GameMode.SURVIVAL.settings), SkyjoNewGameActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun customEnglish() = capture("skyjo_new_custom_en") {
        SkyjoNewGameScreen(state(custom, count = 1), SkyjoNewGameActions())
    }

    @Test
    fun players() = capture("skyjo_new_panel_players") {
        Panel(state(GameMode.CLASSIC.settings), NewGamePanel.PLAYERS)
    }

    @Test
    fun end() = capture("skyjo_new_panel_end") { Panel(state(custom), NewGamePanel.END) }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w411dp-h1500dp-xhdpi")
    fun variants() = capture("skyjo_new_panel_variants") {
        Panel(state(GameMode.SKYJOBAR.settings), NewGamePanel.VARIANTS)
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h1500dp-xhdpi")
    fun variantsWithoutLimit() = capture("skyjo_new_panel_variants_en_dark", darkTheme = true) {
        Panel(state(GameMode.SKYJOBAR.settings.copy(end = GameEnd.RoundCount(5))), NewGamePanel.VARIANTS)
    }
}
