package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.counter.newgame.CounterNewGameActions
import com.leclaude.tableurplus.feature.counter.newgame.CounterNewGameForm
import com.leclaude.tableurplus.feature.counter.newgame.CounterNewGamePanel
import com.leclaude.tableurplus.feature.counter.newgame.CounterNewGameScreen
import com.leclaude.tableurplus.feature.counter.newgame.CounterNewGameUiState
import com.leclaude.tableurplus.feature.counter.newgame.CounterPanelContent
import com.leclaude.tableurplus.feature.newgame.SettingsSource
import com.leclaude.tableurplus.feature.setup.SeatedPlayer
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Nouvelle partie d'un compteur ; volets capturés par leur contenu, sans la fenêtre. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class CounterNewGameScreenshotTest : ScreenshotTest() {

    private val counters = listOf(
        CounterGames.belote,
        Counter(2, "Tarot", "crown", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual),
        Counter(3, "Mini-golf", "fox", ScoreOrder.LOWEST_WINS, CounterEnd.RoundCount(18)),
        Counter(4, "Yams", "octopus", ScoreOrder.HIGHEST_WINS, CounterEnd.RoundCount(1)),
    )

    private fun state(counter: Counter, count: Int) = CounterNewGameUiState(
        loading = false,
        counters = counters,
        counter = counter,
        source = SettingsSource.LAST_GAME.takeIf { count > 0 },
        form = CounterNewGameForm(ids.take(count)),
        end = counter.end,
        seats = SampleGames.players.take(count).mapIndexed { index, player -> SeatedPlayer(player, index, index) },
        available = SampleGames.players.drop(count),
    )

    @Test
    fun ready() = capture("counter_new_ready") {
        CounterNewGameScreen(state(counters[0], count = 4), CounterNewGameActions())
    }

    @Test
    fun readyDark() = capture("counter_new_ready_dark", darkTheme = true) {
        CounterNewGameScreen(state(counters[2], count = 4), CounterNewGameActions())
    }

    /** Compteur jamais utilisé : pas de point de départ à choisir, personne à table. */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun neverPlayed() = capture("counter_new_never_played_small") {
        CounterNewGameScreen(state(counters[1], count = 0), CounterNewGameActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h640dp-xhdpi")
    fun noCounterEnglish() = capture("counter_new_none_en") {
        CounterNewGameScreen(CounterNewGameUiState(loading = false), CounterNewGameActions())
    }

    @Test
    fun noCounterDark() = capture("counter_new_none_dark", darkTheme = true) {
        CounterNewGameScreen(CounterNewGameUiState(loading = false), CounterNewGameActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun end() = capture("counter_new_panel_end") {
        Box(Modifier.padding(top = 20.dp)) {
            CounterPanelContent(state(counters[0], 4), CounterNewGamePanel.END, CounterNewGameActions())
        }
    }
}
