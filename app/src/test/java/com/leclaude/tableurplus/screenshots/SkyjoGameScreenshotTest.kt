package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.backup.GameBackupLine
import com.leclaude.tableurplus.feature.backup.GameBackupUiState
import com.leclaude.tableurplus.feature.series.SeriesLinks
import com.leclaude.tableurplus.feature.series.SeriesPlaceUi
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndAction
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndDialog
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoEndRequest
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameActions
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameScreen
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiMapper
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoGameUiState
import com.leclaude.tableurplus.feature.skyjo.game.SkyjoRulesDialog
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

    private fun state(game: SkyjoSavedGame) =
        SkyjoGameUiState(loading = false, game = SkyjoGameUiMapper.map(game, SampleGames.players))

    @Test
    fun inProgress() =
        capture("skyjo_game_in_progress") { SkyjoGameScreen(state(SkyjoGames.skyjobar()), SkyjoGameActions()) }

    @Test
    fun survival() = capture("skyjo_game_survival_dark", darkTheme = true) {
        SkyjoGameScreen(state(SkyjoGames.survival()), SkyjoGameActions()) {
            SeriesLinks(listOf(SeriesPlaceUi(1, "Réveillon", 3), SeriesPlaceUi(2, "Vacances", 12)), onOpen = {})
        }
    }

    @Test
    fun finished() = capture("skyjo_game_finished") {
        val rounds =
            SkyjoGames.game(SkyjoGameSettings(SkyjoGameEnd.RoundCount(2)), round(4, 25, 31, 18), round(27, 38, 9, 13))
        SkyjoGameScreen(state(rounds.copy(finish = SkyjoFinishState(at = 1, manual = false))), SkyjoGameActions())
    }

    /** Total négatif : le 0 du graphe n'est plus en bas. */
    @Test
    fun negativeTotal() = capture("skyjo_game_negative") {
        SkyjoGameScreen(
            state(SkyjoGames.game(SkyjoGameSettings(), round(4, -8, 31, 18), round(27, -5, 9, 13))),
            SkyjoGameActions(),
        )
    }

    /** Navigateur sans sauvegarde automatique : proposée sous le gagnant. */
    @Test
    fun finishedWithBackup() = capture("skyjo_game_finished_backup") {
        val game = SkyjoGames.game(SkyjoGameSettings(SkyjoGameEnd.RoundCount(1)), round(4, 25, 31, 18))
        SkyjoGameScreen(
            state(game.copy(finish = SkyjoFinishState(at = 1, manual = false))),
            SkyjoGameActions(),
            backup = { GameBackupLine(GameBackupUiState(now = 0, lastBackupAt = null), onSave = {}) },
        )
    }

    @Test
    fun backupDone() = capture("backup_game_saved") {
        GameBackupLine(GameBackupUiState(now = 0, lastBackupAt = 0, saved = true), onSave = {})
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun noRoundYet() = capture("skyjo_game_new_en") {
        SkyjoGameScreen(state(SkyjoGames.game(SkyjoGameMode.SKYJOBAR.settings)), SkyjoGameActions())
    }

    @Test
    fun meFirst() = capture("skyjo_game_me_first") {
        val settings = SkyjoGameSettings(variants = SkyjoVariants(meFirst = true))
        SkyjoGameScreen(state(SkyjoGames.game(settings)), SkyjoGameActions())
    }

    @Test
    fun rules() = capture("skyjo_game_rules", screen = true) {
        val settings = SkyjoGameMode.SURVIVAL.settings
        SkyjoRulesDialog(settings, SkyjoVariant.active(settings), onDismiss = {})
    }

    @Test
    fun extend() = capture("skyjo_game_extend", screen = true) {
        val settings = SkyjoGameSettings(SkyjoGameEnd.PointLimit(100, maxRounds = 2))
        val game = SkyjoGames.game(settings, round(4, 25, 31, 18), round(27, 80, 9, 13))
        SkyjoEndDialog(checkNotNull(SkyjoEndRequest.of(game, SkyjoEndAction.RESUME)), onConfirm = {}, onDismiss = {})
    }

    /** Titre à côté des boutons, sur un petit téléphone. */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun small() = capture("skyjo_game_small") { SkyjoGameScreen(state(SkyjoGames.skyjobar()), SkyjoGameActions()) }
}
