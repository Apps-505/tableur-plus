package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameActions
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameLogic
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameScreen
import com.leclaude.tableurplus.feature.papayoo.editgame.PapayooEditGameUiState
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameActions
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameScreen
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiMapper
import com.leclaude.tableurplus.feature.papayoo.game.PapayooGameUiState
import com.leclaude.tableurplus.feature.papayoo.game.PapayooProgressCard
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooTargetSection
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Modification d'une partie en cours : écran de modification, ligne du changement dans le tableau. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class PapayooEditScreenshotTest : ScreenshotTest() {

    private val max = Player(PlayerId(6), "Max", "guitar")
    private val players = SampleGames.players + max
    private val ids = SampleGames.ids
    private val records = listOf(
        round(45, 45, 60, 75, 25, payooOne = 0),
        round(20, 30, 48, 40, 112, payooOne = 4),
    )
    private val game = SampleGames.game(records).copy(draft = PapayooRoundDraft(PapayooSuit.HEARTS))

    /** Léa part, Max arrive avec la moyenne, la cible passe à 500, plus de variantes. */
    private val changed = run {
        val seating = listOf(ids[0], ids[1], max.id, ids[2], ids[3])
        val change = PapayooSetupChange(
            beforeRound = 3,
            setup = PapayooGameSetup(seating, PapayooVariants.NONE, firstDealer = ids[3]),
            arrivals = mapOf(max.id to 108),
            previousTarget = 350,
            target = 500,
        )
        val next = PapayooRoundInput(trickPoints = seating.zip(listOf(50, 40, 60, 70, 30)).toMap())
        val base = SampleGames.game(records)
        base.copy(target = 500, changes = listOf(change), records = base.records + PapayooRoundRecord(next, 500))
    }

    @Test
    fun editScreen() = capture("papayoo_edit") {
        val form = PapayooEditGameLogic.initialForm(game).let {
            it.copy(
                seated = it.seated - ids[4] + max.id,
                variantChoice = PapayooVariantChoice(enabled = false, PapayooVariants.NONE),
            )
        }
        PapayooEditGameScreen(
            PapayooEditGameUiState(loading = false, edit = PapayooEditGameLogic.map(form, game, players)),
            PapayooEditGameActions(),
        )
    }

    @Test
    fun targetAlreadyReached() = capture("papayoo_edit_target_reached_dark", darkTheme = true) {
        PapayooTargetSection(target = 250, onTarget = {}, minimum = 301)
    }

    @Test
    fun gameWithChanges() = capture("papayoo_game_with_changes") {
        PapayooGameScreen(
            PapayooGameUiState(loading = false, game = PapayooGameUiMapper.map(changed, players)),
            PapayooGameActions(),
        )
    }

    @Test
    fun progressOfAnArrivingPlayer() = capture("papayoo_game_progress_arrival") {
        PapayooProgressCard(PapayooGameUiMapper.map(changed, players), selected = 5, onSelect = {})
    }
}
