package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.feature.skullking.newgame.SkullKingNewGameActions
import com.leclaude.tableurplus.feature.skullking.newgame.SkullKingNewGameForm
import com.leclaude.tableurplus.feature.skullking.newgame.SkullKingNewGamePanel
import com.leclaude.tableurplus.feature.skullking.newgame.SkullKingNewGamePanelContent
import com.leclaude.tableurplus.feature.skullking.newgame.SkullKingNewGameScreen
import com.leclaude.tableurplus.feature.skullking.newgame.SkullKingNewGameUiState
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Nouvelle partie de Skull King ; volet capturé par son contenu, sans la fenêtre. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class SkullKingNewGameScreenshotTest : ScreenshotTest() {

    private fun state(count: Int, dealer: Int?, variants: SkullKingVariants = SkullKingVariants()) =
        SkullKingNewGameUiState(
            loading = false,
            source = SettingsSource.LAST_GAME,
            form = SkullKingNewGameForm(
                players = SampleGames.ids.take(count),
                variants = variants,
                firstDealer = dealer?.let { SampleGames.ids[it] },
            ),
            seats = SampleGames.players.take(count).mapIndexed { index, player ->
                SeatedPlayer(player, index, colorIndex = index, isDealer = index == dealer)
            },
            available = SampleGames.players.drop(count),
        )

    @Composable
    private fun Dealing() = Box(Modifier.padding(top = 20.dp)) {
        SkullKingNewGamePanelContent(
            state(count = 5, dealer = 2),
            SkullKingNewGamePanel.DEALING,
            SkullKingNewGameActions(),
        )
    }

    @Test
    fun ready() = capture("skull_king_new_ready") {
        SkullKingNewGameScreen(state(count = 4, dealer = 1), SkullKingNewGameActions())
    }

    /** Quatre jeux côte à côte sur un petit téléphone, et le donneur à choisir. */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun dealerMissingSmallPhone() = capture("skull_king_new_dealer_small") {
        SkullKingNewGameScreen(
            state(count = 5, dealer = null, SkullKingSampleGames.allVariants),
            SkullKingNewGameActions(),
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun dealingEnglishDark() = capture("skull_king_new_panel_dealing_en_dark", darkTheme = true) { Dealing() }
}
