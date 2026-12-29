package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameActions
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameForm
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGamePanel
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGamePanelContent
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameScreen
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameUiState
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.testing.SampleGames
import kotlinx.coroutines.flow.map
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.Int

/** Volets capturés par leur contenu, sans la fenêtre. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class NewGameScreenshotTest : ScreenshotTest() {

    private val everyone = listOf("Camille", "Paul", "Julie", "Sam", "Léa", "Hugo", "Inès", "Max")
        .mapIndexed { index, name -> Player(PlayerId(index + 1L), name, SampleGames.icons.getValue(name)) }

    private fun state(count: Int, dealer: Int? = null, source: SettingsSource? = SettingsSource.LAST_GAME) =
        PapayooNewGameUiState(
            loading = false,
            source = source,
            form = PapayooNewGameForm(
                players = everyone.take(count).map { it.id },
                target = 500,
                variants = PapayooVariantChoice(enabled = true, SampleGames.variants),
                rotation = PapayooDealerRotation.CLOCKWISE,
                firstDealer = dealer?.let { everyone[it].id },
            ),
            seats = everyone.take(count).mapIndexed { index, player ->
                SeatedPlayer(player, index, colorIndex = index, isDealer = index == dealer)
            },
            available = everyone.drop(count),
        )

    @Composable
    private fun Panel(state: PapayooNewGameUiState, panel: PapayooNewGamePanel) = Box(Modifier.padding(top = 20.dp)) {
        PapayooNewGamePanelContent(state, panel, PapayooNewGameActions())
    }

    @Test
    fun lastGame() = capture("new_game_last") { PapayooNewGameScreen(state(5), PapayooNewGameActions()) }

    @Test
    fun readyDark() = capture("new_game_ready_dark", darkTheme = true) {
        val state = state(5, dealer = 2, source = SettingsSource.SAME_GAME)
        PapayooNewGameScreen(state.copy(previous = SettingsSource.SAME_GAME), PapayooNewGameActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun eightPlayers() = capture("new_game_eight_players_en") {
        PapayooNewGameScreen(state(8, dealer = 6), PapayooNewGameActions())
    }

    @Test
    fun blank() = capture("new_game_blank") {
        PapayooNewGameScreen(
            PapayooNewGameUiState(loading = false, source = SettingsSource.BLANK),
            PapayooNewGameActions(),
        )
    }

    @Test
    fun players() = capture("new_game_panel_players") { Panel(state(5, dealer = 2), PapayooNewGamePanel.PLAYERS) }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun playersSmallPhone() = capture("new_game_panel_players_small") {
        val state = state(5, dealer = 2)
        val names = listOf("Monique", "Maximilien-Alexandre")
        val seats = state.seats.mapIndexed { index, seat ->
            names.getOrNull(index)?.let { seat.copy(player = seat.player.copy(name = it)) } ?: seat
        }
        Panel(state.copy(seats = seats), PapayooNewGamePanel.PLAYERS)
    }

    @Test
    fun dealing() = capture("new_game_panel_dealing") { Panel(state(5, dealer = 2), PapayooNewGamePanel.DEALING) }

    @Test
    fun target() = capture("new_game_panel_target") { Panel(state(5), PapayooNewGamePanel.TARGET) }

    @Test
    fun variants() = capture("new_game_panel_variants") { Panel(state(5), PapayooNewGamePanel.VARIANTS) }

    /** Écran assez haut pour montrer toutes les variantes, sur un petit téléphone. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1100dp-xhdpi")
    fun revengeVariant() = capture("new_game_panel_variants_revenge") {
        val base = state(4)
        val variants = PapayooVariantChoice(enabled = true, PapayooVariants(revenge = PapayooRevengeVariant()))
        Panel(base.copy(form = base.form.copy(variants = variants)), PapayooNewGamePanel.VARIANTS)
    }

    /** Points refusés : message sous la case, « Terminé » bloqué. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1100dp-xhdpi")
    fun wrongVariantPointsDark() = capture("new_game_panel_variants_wrong_dark", darkTheme = true) {
        val base = state(4)
        val wrong = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed(300)))
        val form = base.form.copy(variants = PapayooVariantChoice(enabled = true, wrong))
        Panel(base.copy(form = form), PapayooNewGamePanel.VARIANTS)
    }

    @Test
    fun otherVariantsDark() = capture("new_game_panel_variants_dark", darkTheme = true) {
        val other = PapayooVariants(
            bet = PapayooBetVariant(PapayooBetPenalty.EqualToBet),
            passRotation = PapayooPassRotation.LeftRight(withNoPassRound = true),
            exactScore = true,
        )
        val base = state(4)
        Panel(
            base.copy(form = base.form.copy(variants = PapayooVariantChoice(enabled = true, other))),
            PapayooNewGamePanel.VARIANTS,
        )
    }
}
