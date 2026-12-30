package com.leclaude.tableurplus.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.feature.ranking.RankingChoice
import com.leclaude.tableurplus.feature.ranking.RankingPeriod
import com.leclaude.tableurplus.feature.ranking.RankingScreen
import com.leclaude.tableurplus.feature.ranking.RankingUiState
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.RankingSamples
import com.leclaude.tableurplus.ui.games.ShownCounter
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Classement des joueurs, sur un téléphone étroit. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w360dp-h960dp-xhdpi")
class RankingScreenshotTest : ScreenshotTest() {

    @Composable
    private fun Ranking(state: RankingUiState) = RankingScreen(
        state = state,
        onBack = {},
        onSelectGame = {},
        onSelectPeriod = {},
        onSelectSort = {},
        onOpenPlayer = {},
    )

    @Test
    fun byShare() = capture("ranking") { Ranking(RankingSamples.state()) }

    /** Glissé n'importe où sur le tableau, il montre la place moyenne au lieu des parties. */
    @Test
    fun byWinsSlidDark() = capture(
        name = "ranking_wins_slid_dark",
        darkTheme = true,
        prepare = {
            onNodeWithContentDescription("Léa, rang 4", substring = true).performTouchInput { swipeLeft() }
        },
    ) { Ranking(RankingSamples.state(RankingSort.WINS)) }

    /** Classement d'un compteur : son bouton passe sur une deuxième ligne. */
    @Test
    fun counter() = capture("ranking_counter") {
        val counters = listOf(CounterGames.belote, CounterGames.golf).map(ShownCounter::of)
        val state = RankingSamples.state()
        Ranking(state.copy(games = state.games + counters, choice = RankingChoice(game = counters.first())))
    }

    @Test
    fun tiedLeaders() = capture("ranking_tied") { Ranking(RankingSamples.tied()) }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun twoRankedPlayers() = capture("ranking_two_players") {
        val state = RankingSamples.state()
        Ranking(state.copy(ranked = state.ranked.take(2)))
    }

    @Test
    @Config(sdk = [35], qualifiers = SMALL_PHONE)
    fun nobodyRankedThisYear() = capture("ranking_nobody") {
        val choice = RankingChoice(period = RankingPeriod.THIS_YEAR)
        Ranking(RankingSamples.state().copy(ranked = emptyList(), choice = choice))
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h960dp-xhdpi")
    fun english() = capture("ranking_en") { Ranking(RankingSamples.state(RankingSort.WINS)) }
}
