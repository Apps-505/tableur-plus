package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.domain.skyjo.rules.RoundRules
import com.leclaude.tableurplus.feature.skyjo.round.RoundEntryForm
import com.leclaude.tableurplus.feature.skyjo.round.RoundEntryUi
import com.leclaude.tableurplus.feature.skyjo.round.RoundEntryUiState
import com.leclaude.tableurplus.feature.skyjo.round.SeatUi
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryActions
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryLogic
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryScreen
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.Boolean
import kotlin.Int
import kotlin.String

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class SkyjoRoundEntryScreenshotTest : ScreenshotTest() {

    private val seats = SampleGames.players.take(4).mapIndexed { index, player ->
        SeatUi(player.id, player.name, index)
    }

    private fun state(vararg scores: String, closer: Int? = null, correcting: Boolean = false): RoundEntryUiState {
        val form = RoundEntryForm(ids.zip(scores.toList()).toMap(), closer?.let { ids[it] })
        val rules = RoundRules(3, seats.map { it.id }, GameMode.SURVIVAL.settings)
        val totals = ids.zip(listOf(60, 38, 90, 40)).toMap()
        val evaluation = SkyjoRoundEntryLogic.evaluate(form, rules, totals)
        return RoundEntryUiState(loading = false, entry = RoundEntryUi(3, correcting, seats, form, evaluation))
    }

    @Test
    fun complete() = capture("skyjo_round_entry") {
        SkyjoRoundEntryScreen(state("20", "12", "19", "-3", closer = 0), SkyjoRoundEntryActions())
    }

    @Test
    fun impossible() = capture("skyjo_round_entry_impossible_dark", darkTheme = true) {
        SkyjoRoundEntryScreen(state("5", "150", "12", correcting = true), SkyjoRoundEntryActions())
    }
}
