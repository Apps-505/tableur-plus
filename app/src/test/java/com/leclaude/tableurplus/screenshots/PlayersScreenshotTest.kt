package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.players.EditPlayerForm
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.players.NewPlayerForm
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.feature.players.PlayersScreen
import com.leclaude.tableurplus.feature.players.PlayersUiState
import com.leclaude.tableurplus.ui.navigation.BottomBar
import com.leclaude.tableurplus.ui.navigation.TopLevel
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Fenêtres capturées par leur contenu : Robolectric se bloque sur la saisie dans une vraie fenêtre. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class PlayersScreenshotTest : ScreenshotTest() {

    private val players = listOf(
        Triple("Camille", "fox", 12),
        Triple("Inès", "owl", 1),
        Triple("Léa", "sunflower", 0),
        Triple("Maximilien-Alexandre de la Tour", "penguin", 3),
    ).mapIndexed { index, (name, icon, games) ->
        PlayerRowUi(PlayerId(index + 1L), name, icon, index, games, wins = games / 3)
    }

    @Composable
    private fun Players(state: PlayersUiState) = Column {
        Box(Modifier.weight(1f)) { PlayersScreen(state, {}, onOpenStats = {}, onOpenRanking = {}) }
        BottomBar(TopLevel.PLAYERS, onSelect = {})
    }

    @Composable
    private fun NewPlayer(error: NameError?) = Box(Modifier.padding(24.dp)) {
        NewPlayerForm("Paul", "octopus", error, onName = {}, onIcon = {}, onConfirm = {}, onDismiss = {})
    }

    @Composable
    private fun EditPlayer(player: PlayerRowUi) = Box(Modifier.padding(top = 20.dp)) {
        EditPlayerForm(
            player,
            player.name,
            player.icon,
            error = null,
            onName = {},
            onIcon = {},
            onSave = {},
            onDelete = {},
            onDismiss = {},
        )
    }

    @Test
    fun players() = capture("players") {
        Players(PlayersUiState(loading = false, players, rankingLeaders = listOf("Camille")))
    }

    @Test
    fun playersDark() = capture("players_dark", darkTheme = true) {
        Players(PlayersUiState(loading = false, players, rankingLeaders = listOf("Camille", "Inès")))
    }

    /** Des parties terminées, mais personne n'en a encore cinq. */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun playersNobodyRankedSmallPhone() = capture("players_nobody_ranked") {
        Players(PlayersUiState(loading = false, players, rankingLeaders = emptyList()))
    }

    @Test
    fun playersEmpty() = capture("players_empty") { Players(PlayersUiState(loading = false)) }

    @Test
    fun newPlayer() = capture("player_new") { NewPlayer(error = null) }

    @Test
    fun newPlayerNameTakenDark() = capture("player_new_taken_dark", darkTheme = true) {
        NewPlayer(NameError.Taken("Paul"))
    }

    @Test
    fun editPlayer() = capture("player_edit") { EditPlayer(players[1]) }

    @Test
    fun editPlayerWithoutGameDark() = capture("player_edit_no_game_dark", darkTheme = true) { EditPlayer(players[2]) }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun editPlayerEnglish() = capture("player_edit_en") { EditPlayer(players[2]) }
}
