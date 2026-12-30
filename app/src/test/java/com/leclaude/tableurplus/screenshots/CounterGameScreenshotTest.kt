package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterEndChange
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.counter.editgame.CounterEditGameScreen
import com.leclaude.tableurplus.feature.counter.editgame.CounterEditGameUi
import com.leclaude.tableurplus.feature.counter.editgame.CounterEditGameUiState
import com.leclaude.tableurplus.feature.counter.game.CounterEndAction
import com.leclaude.tableurplus.feature.counter.game.CounterEndDialog
import com.leclaude.tableurplus.feature.counter.game.CounterEndRequest
import com.leclaude.tableurplus.feature.counter.game.CounterGameActions
import com.leclaude.tableurplus.feature.counter.game.CounterGameScreen
import com.leclaude.tableurplus.feature.counter.game.CounterGameUiMapper
import com.leclaude.tableurplus.feature.counter.game.CounterGameUiState
import com.leclaude.tableurplus.feature.counter.game.CounterRulesDialog
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.CounterGames.round
import com.leclaude.tableurplus.testing.SampleGames
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.collections.List

/** Écran d'une partie avec un compteur, rappel des règles, nouvelle fin et modification. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h1500dp-xhdpi")
class CounterGameScreenshotTest : ScreenshotTest() {

    private val belote = CounterGames.game(
        round(82, 162, 0, 90),
        round(110, 52, 162, 40),
        round(250, 0, 71, 91),
        round(162, 90, 72, 130),
        playerCount = 4,
    )
    private val tarot = Counter(2, "Tarot", "crown", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual)

    private fun state(game: CounterSavedGame) =
        CounterGameUiState(loading = false, game = CounterGameUiMapper.map(game, SampleGames.players))

    @Test
    fun inProgress() = capture("counter_game_in_progress") { CounterGameScreen(state(belote), CounterGameActions()) }

    /** Fin changée avant la troisième manche, puis avant la prochaine. */
    @Test
    fun changedEnd() = capture("counter_game_changed_dark", darkTheme = true) {
        val changes = listOf(CounterEndChange(3, CounterEnd.RoundCount(10)), CounterEndChange(5, CounterEnd.Manual))
        CounterGameScreen(state(belote.copy(changes = changes)), CounterGameActions())
    }

    @Test
    fun finished() = capture("counter_game_finished") {
        val game = CounterGames.game(
            round(78, -26, -26, -26),
            round(-31, 93, -31, -31),
            round(-52, -52, 156, -52),
            counter = tarot,
            playerCount = 4,
        )
        CounterGameScreen(state(game.copy(finish = CounterFinishState(at = 1, manual = true))), CounterGameActions())
    }

    /** Huit joueurs et les plus longs scores, sur un petit téléphone. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1700dp-xhdpi")
    fun longScores() = capture("counter_game_long_scores") {
        val players = SampleGames.ids.take(4) + (11L..14L).map(::PlayerId)
        val names = SampleGames.players + players.drop(4).mapIndexed { index, id ->
            Player(id, listOf("Hugo", "Inès", "Maximilien-Alexandre", "Zoé")[index], "fox")
        }
        val scores = listOf(9_999, -9_999, 1_250, -1_250, 0, 45, -9_998, 120)
        val game = CounterGames.game(counter = tarot).copy(
            players = players,
            records = List(3) { CounterRoundRecord(players.zip(scores).toMap()) },
            end = CounterEnd.Target(99_999),
        )
        val ui = CounterGameUiMapper.map(game, names)
        CounterGameScreen(CounterGameUiState(loading = false, game = ui), CounterGameActions())
    }

    @Test
    fun rules() = capture("counter_game_rules", screen = true) {
        CounterRulesDialog(CounterGames.belote, CounterEnd.Target(1000), onDismiss = {})
    }

    @Test
    fun newEnd() = capture("counter_game_new_end", screen = true) {
        val game = CounterGames.game(round(950, 980, 400), round(60, 60, 100))
        CounterEndDialog(checkNotNull(CounterEndRequest.of(game, CounterEndAction.RESUME)), {}, onDismiss = {})
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun edit() = capture("counter_edit") { Edit(CounterEnd.RoundCount(10)) }

    /** Limite déjà atteinte, manche commencée, enregistrement impossible. */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun editRefused() = capture("counter_edit_refused_dark", darkTheme = true) { Edit(CounterEnd.Target(500)) }

    @Composable
    private fun Edit(end: CounterEnd) {
        val game = belote.copy(draft = CounterRoundDraft(round(12)))
        val state = CounterEditGameUiState(loading = false, edit = CounterEditGameUi.of(game, end))
        CounterEditGameScreen(state, onBack = {}, onEnd = {}, onSave = {})
    }
}
