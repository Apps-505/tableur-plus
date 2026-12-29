package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRules
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryActions
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryForm
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryLogic
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryScreen
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryUi
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoRoundEntryUiState
import com.leclaude.tableurplus.feature.skyjo.round.SkyjoSeatUi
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
        SkyjoSeatUi(player.id, player.name, index)
    }

    private fun state(vararg scores: String, closer: Int? = null, correcting: Boolean = false): SkyjoRoundEntryUiState {
        val form = SkyjoRoundEntryForm(ids.zip(scores.toList()).toMap(), closer?.let { ids[it] })
        val rules = SkyjoRoundRules(3, seats.map { it.id }, SkyjoGameMode.SURVIVAL.settings)
        val totals = ids.zip(listOf(60, 38, 90, 40)).toMap()
        val evaluation = SkyjoRoundEntryLogic.evaluate(form, rules, totals)
        return SkyjoRoundEntryUiState(
            loading = false,
            entry = SkyjoRoundEntryUi(3, correcting, seats, form, evaluation),
        )
    }

    @Test
    fun complete() = capture("skyjo_round_entry") {
        SkyjoRoundEntryScreen(state("20", "12", "19", "-3", closer = 0), SkyjoRoundEntryActions())
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun smallPhone() = capture("skyjo_round_entry_small") {
        SkyjoRoundEntryScreen(state("20", "12", "19", "-3", closer = 0), SkyjoRoundEntryActions())
    }

    /** Correction : « Supprimer la manche » en rouge, sous « Valider la manche ». */
    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun correction() = capture("skyjo_round_entry_correction_small") {
        SkyjoRoundEntryScreen(state("20", "12", "19", "-3", closer = 0, correcting = true), SkyjoRoundEntryActions())
    }

    @Test
    fun impossible() = capture("skyjo_round_entry_impossible_dark", darkTheme = true) {
        SkyjoRoundEntryScreen(state("5", "150", "12", correcting = true), SkyjoRoundEntryActions())
    }
}
