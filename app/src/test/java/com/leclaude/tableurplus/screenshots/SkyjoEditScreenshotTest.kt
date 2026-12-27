package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEditing
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameActions
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameForm
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameLogic
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameScreen
import com.leclaude.tableurplus.feature.skyjo.editgame.SkyjoEditGameUiState
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameActions
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameScreen
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiMapper
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiState
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import kotlinx.coroutines.flow.map
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Modification d'une partie en cours, et ses traces sur l'écran de la partie. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h2400dp-xhdpi")
class SkyjoEditScreenshotTest : ScreenshotTest() {

    private fun state(game: SkyjoSavedGame, change: (SkyjoEditGameForm) -> SkyjoEditGameForm) = SkyjoEditGameUiState(
        loading = false,
        edit = SkyjoEditGameLogic.map(change(SkyjoEditGameLogic.initialForm(game)), game, SampleGames.players),
    )

    /** Sam part, Léa arrive avec la moyenne, la limite passe à 200, moins de variantes, puis une manche. */
    private val changed = SkyjoGames.skyjobar().let { game ->
        val edit = SkyjoGameEdit(
            players = ids - ids[3],
            settings = SkyjoGameSettings(
                SkyjoGameEnd.PointLimit(200),
                SkyjoVariants(milestoneBonus = -15, rescueKit = true),
            ),
            arrivals = mapOf(ids[4] to 41),
        )
        val next = SkyjoRoundInput((ids - ids[3]).zip(listOf(12, 9, 30, 22)).toMap(), closer = ids[1])
        game.copy(
            changes = listOf(requireNotNull(SkyjoGameEditing.change(edit, game))),
            records = game.records + SkyjoRoundRecord(next),
        )
    }

    @Test
    fun edit() = capture("skyjo_edit") {
        SkyjoEditGameScreen(
            state(SkyjoGames.skyjobar().copy(draft = SkyjoRoundDraft(mapOf(ids[3] to 7)))) {
                it.copy(seated = it.seated - ids[3] + ids[4])
            },
            SkyjoEditGameActions(),
        )
    }

    /** Enregistrement impossible : le message, juste au-dessus du bouton. */
    @Test
    fun editSaveFailed() = capture("skyjo_edit_save_failed") {
        SkyjoEditGameScreen(state(SkyjoGames.skyjobar()) { it }.copy(saveFailed = true), SkyjoEditGameActions())
    }

    @Test
    fun editSurvivalErrors() = capture("skyjo_edit_errors_dark", darkTheme = true) {
        val state = state(SkyjoGames.survival()) {
            it.copy(
                seated = it.seated + ids[4],
                arrivals = mapOf(ids[4] to ""),
                settings = it.settings.copy(end = SkyjoGameEnd.PointLimit(100, maxRounds = 3)),
            )
        }
        SkyjoEditGameScreen(state, SkyjoEditGameActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h2400dp-xhdpi")
    fun editTooLowEnglish() = capture("skyjo_edit_limit_en") {
        val state =
            state(SkyjoGames.skyjobar()) { it.copy(settings = it.settings.copy(end = SkyjoGameEnd.PointLimit(30))) }
        SkyjoEditGameScreen(state, SkyjoEditGameActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = "fr-w411dp-h1700dp-xhdpi")
    fun gameWithChanges() = capture("skyjo_game_with_changes") {
        SkyjoGameScreen(
            SkyjoGameUiState(loading = false, game = SkyjoGameUiMapper.map(changed, SampleGames.players)),
            SkyjoGameActions(),
        )
    }
}
