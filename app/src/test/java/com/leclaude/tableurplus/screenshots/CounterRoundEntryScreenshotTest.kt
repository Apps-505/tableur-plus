package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.counter.round.CounterRoundEntryActions
import com.leclaude.tableurplus.feature.counter.round.CounterRoundEntryScreen
import com.leclaude.tableurplus.feature.counter.round.CounterRoundEntryUi
import com.leclaude.tableurplus.feature.counter.round.CounterRoundEntryUiState
import com.leclaude.tableurplus.feature.counter.round.CounterSeatUi
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = SMALL_PHONE)
class CounterRoundEntryScreenshotTest : ScreenshotTest() {

    private fun state(vararg texts: String, correcting: Boolean = false): CounterRoundEntryUiState {
        val names = listOf("Camille", "Paul", "Julie", "Sam", "Léa", "Hugo", "Inès", "Maximilien-Alexandre")
        val totals = listOf(-5, 15, 9900, -10_500, 120, 45, 0, -310)
        val seats = texts.mapIndexed { index, text ->
            CounterSeatUi(PlayerId(index + 1L), names[index], index, totals[index], text)
        }
        return CounterRoundEntryUiState(loading = false, entry = CounterRoundEntryUi(4, correcting, seats))
    }

    /** Totaux longs : celui d'avant disparaît pour Sam. */
    @Test
    fun complete() = capture("counter_round_entry_small") {
        CounterRoundEntryScreen(state("-26", "78", "-1250", "-9999"), CounterRoundEntryActions())
    }

    /** Huit joueurs, cases vides et signe moins seul. */
    @Test
    fun eightPlayers() = capture("counter_round_entry_eight_dark", darkTheme = true) {
        CounterRoundEntryScreen(state("-26", "78", "-1250", "-9999", "-", "", "", ""), CounterRoundEntryActions())
    }

    @Test
    fun correction() = capture("counter_round_entry_correction") {
        CounterRoundEntryScreen(state("0", "78", correcting = true), CounterRoundEntryActions())
    }
}
