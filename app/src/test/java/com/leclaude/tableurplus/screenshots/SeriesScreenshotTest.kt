package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.feature.gamelist.GameSummaries
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.series.SeriesActions
import com.leclaude.tableurplus.feature.series.SeriesGamePicker
import com.leclaude.tableurplus.feature.series.SeriesNameForm
import com.leclaude.tableurplus.feature.series.SeriesOptionUi
import com.leclaude.tableurplus.feature.series.SeriesPanel
import com.leclaude.tableurplus.feature.series.SeriesPanelActions
import com.leclaude.tableurplus.feature.series.SeriesScreen
import com.leclaude.tableurplus.feature.series.SeriesUiMapper
import com.leclaude.tableurplus.feature.series.SeriesUiState
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.savedGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/** Écran d'une série : cumul, parties, ajout de parties et choix des séries. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class SeriesScreenshotTest : ScreenshotTest() {

    private val start =
        LocalDateTime.parse("2026-12-26T14:00").atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun game(index: Int, vararg scores: Int) = SkyjoGames.game(
        SkyjoGameMode.CLASSIC.settings,
        SkyjoRoundInput(ids.zip(scores.toList()).toMap(), ids[scores.indices.minBy { scores[it] }]),
        playerCount = scores.size,
    ).copy(
        id = index + 1L,
        createdAt = start + index,
        lastActivityAt = start + index * HOUR / 2,
        finish = SkyjoFinishState(at = 1, manual = true),
    )

    /** Léa ne joue que trois parties. */
    private val games = listOf(
        game(0, 73, 70, 56, 76, 90),
        game(1, 52, 35, 88, 104),
        game(2, 21, 66, 41, 47, 102),
        game(3, 64, 58, 72, 31),
        game(4, 80, 41, 35, 88),
        game(5, 33, 90, 77, 52, 78),
        game(6, 47, 62, 95, 70),
    )

    private fun state(
        count: Int = games.size,
        running: Boolean = false,
        names: List<Player> = SampleGames.players,
    ): SeriesUiState {
        val shown = if (running) games.dropLast(1) + games.last().copy(finish = null) else games
        val series = Series(1, PlayedGame(GameType.SKYJO), "Réveillon", shown.take(count).map { it.id }.toSet())
        return SeriesUiState(
            loading = false,
            now = start + 4 * HOUR,
            series = SeriesUiMapper.map(series, GameSummaries.of(savedGames(skyjo = shown)), names),
        )
    }

    @Test
    fun manyGames() = capture("series_many") { SeriesScreen(state(), SeriesActions()) }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun averages() = capture("series_averages", prepare = { onNodeWithText("Moyenne").performClick() }) {
        SeriesScreen(state(), SeriesActions())
    }

    @Test
    fun openGameDark() = capture("series_open_dark", darkTheme = true) {
        SeriesScreen(state(count = 2), SeriesActions(), initiallyOpen = 2)
    }

    /** « Détails » et « Retirer » côte à côte, sur un petit téléphone. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1000dp-xhdpi")
    fun openGameSmallPhone() = capture("series_open_small") {
        SeriesScreen(state(count = 2), SeriesActions(), initiallyOpen = 2)
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun smallPhone() = capture("series_small") {
        val names = SampleGames.players.mapIndexed { index, player ->
            if (index == 1) player.copy(name = "Maximilien-Alexandre") else player
        }
        SeriesScreen(state(running = true, names = names), SeriesActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun english() = capture("series_en") { SeriesScreen(state(count = 3), SeriesActions()) }

    @Test
    fun addGames() = capture("series_add_games") {
        val state = state(count = 3)
        Box(Modifier.padding(top = 20.dp)) {
            SeriesGamePicker(checkNotNull(state.series).others, picked = setOf(6, 4), state.now, SeriesActions())
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun chooseSeries() = capture("series_choice") {
        val options = listOf(
            SeriesOptionUi(1, "Réveillon", 3, checked = true),
            SeriesOptionUi(2, "Vacances d’été", 7, checked = false),
            SeriesOptionUi(null, "Noël chez Paul", 0, checked = true),
        )
        Box(Modifier.padding(20.dp)) { SeriesPanel(PlayableGame.SKYJO, options, SeriesPanelActions()) }
    }

    @Test
    fun newSeries() = capture("series_new") {
        SeriesNameForm(
            title = "Nouvelle série",
            confirm = "Ajouter",
            name = "",
            error = NameError.Blank,
            onName = {},
            onConfirm = {},
            onDismiss = {},
        )
    }

    @Test
    fun deleteSeries() = capture(
        "series_delete",
        screen = true,
        prepare = { onNodeWithText("Supprimer la série").performClick() },
    ) { SeriesScreen(state(count = 1), SeriesActions()) }

    private companion object {
        const val HOUR = 3_600_000L
    }
}
