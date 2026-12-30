package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.feature.skullking.round.SkullKingEntryForm
import com.leclaude.tableurplus.feature.skullking.round.SkullKingEntryRound
import com.leclaude.tableurplus.feature.skullking.round.SkullKingRoundEntryActions
import com.leclaude.tableurplus.feature.skullking.round.SkullKingRoundEntryScreen
import com.leclaude.tableurplus.feature.skullking.round.SkullKingRoundEntryUi
import com.leclaude.tableurplus.feature.skullking.round.SkullKingRoundEntryUiState
import com.leclaude.tableurplus.feature.skullking.round.SkullKingSeatUi
import com.leclaude.tableurplus.feature.skullking.setup.SkullKingVariantsSection
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Sixième manche des maquettes : Julie distribue, Camille commence. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = SMALL_PHONE)
class SkullKingRoundEntryScreenshotTest : ScreenshotTest() {

    private val names = listOf("Camille", "Paul", "Julie", "Sam", "Léa", "Hugo", "Inès", "Maximilien-Alexandre")

    private fun state(
        bids: List<String>,
        tricks: List<String>? = null,
        bonuses: List<String> = emptyList(),
        variants: SkullKingVariants = SkullKingVariants(),
        correcting: Boolean = false,
        krakenTrick: Boolean = false,
    ): SkullKingRoundEntryUiState {
        val players = bids.indices.map { PlayerId(it + 1L) }

        fun texts(values: List<String>) = players.zip(values).toMap()
        val totals = listOf(140, 100, 60, -1290, 45, 0, 310, -90)
        return SkullKingRoundEntryUiState(
            loading = false,
            entry = SkullKingRoundEntryUi(
                round = SkullKingEntryRound(
                    number = 6,
                    setup = SkullKingGameSetup(players, players[0], variants),
                    cards = 6,
                    dealer = players[2 % players.size],
                    starter = players[0],
                    totals = players.zip(totals).toMap(),
                ),
                correcting = correcting,
                seats = players.mapIndexed { index, id -> SkullKingSeatUi(id, names[index], index) },
                form = SkullKingEntryForm(
                    bids = texts(bids),
                    bidsConfirmed = tricks != null,
                    tricks = texts(tricks.orEmpty()),
                    bonuses = texts(bonuses),
                    krakenTrick = krakenTrick,
                ),
            ),
        )
    }

    private fun capture(name: String, state: SkullKingRoundEntryUiState, darkTheme: Boolean = false) =
        capture(name, darkTheme) { SkullKingRoundEntryScreen(state, SkullKingRoundEntryActions()) }

    @Test
    fun bids() = capture("skull_king_bids_small", state(listOf("2", "1", "4")))

    /** Huit joueurs : cases vides, mise impossible et nom long. */
    @Test
    fun bidsOfEight() =
        capture("skull_king_bids_eight_dark", state(listOf("2", "0", "7", "", "1", "3", "", "")), darkTheme = true)

    @Test
    fun tricks() =
        capture("skull_king_tricks_small", state(listOf("2", "1", "4"), listOf("1", "1", "4"), listOf("", "20", "")))

    /** Toutes les variantes : pli détruit, Butin d'une mise à zéro, bonus d'une mise ratée. */
    @Test
    fun allVariants() = capture(
        "skull_king_tricks_variants_dark",
        state(
            bids = listOf("2", "0", "4"),
            tricks = listOf("1", "0", "4"),
            bonuses = listOf("10", "20", "20"),
            variants = SkullKingSampleGames.allVariants,
            krakenTrick = true,
        ),
        darkTheme = true,
    )

    /** Nom long, total impossible et bonus impossible. */
    @Test
    fun wrongTricksOfEight() = capture(
        "skull_king_tricks_eight",
        state(
            bids = listOf("2", "1", "0", "6", "1", "0", "0", "1"),
            tricks = listOf("2", "1", "1", "0", "", "0", "9", "1"),
            bonuses = listOf("240", "15"),
        ),
    )

    @Test
    fun correction() =
        capture("skull_king_tricks_correction", state(listOf("2", "1"), listOf("2", "1"), correcting = true))

    @Test
    fun variants() = capture("skull_king_variants") {
        SkullKingVariantsSection(
            SkullKingVariants(kraken = true, loot = true),
            playerCount = 3,
            onVariants = {},
            modifier = Modifier.padding(16.dp),
        )
    }

    @Test
    fun variantsForTwo() = capture("skull_king_variants_two_dark", darkTheme = true) {
        SkullKingVariantsSection(
            SkullKingVariants(kraken = true, loot = true),
            playerCount = 2,
            onVariants = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
