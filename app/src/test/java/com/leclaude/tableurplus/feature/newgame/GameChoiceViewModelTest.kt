package com.leclaude.tableurplus.feature.newgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.tableurplus.data.repository.DefaultAllGamesRepository
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakeSeriesRepository
import com.leclaude.tableurplus.testing.FakeSkullKingRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.junit.Rule
import org.junit.Test
import kotlin.Long
import kotlin.String
import kotlin.test.assertEquals

class GameChoiceViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val papayoo = SampleGames.game(emptyList())
    private val skyjo = SkyjoGames.skyjobar()

    private fun game(papayooAt: Long?, skyjoAt: Long?, nextOf: Long = 0, from: String = NewGameStart.NO_GAME) =
        GameChoiceViewModel(
            SavedStateHandle(mapOf(NewGameSeries.SERIES_ID to nextOf, NewGameStart.GAME to from)),
            DefaultAllGamesRepository(
                FakePapayooRepository(listOfNotNull(papayooAt?.let { papayoo.copy(lastActivityAt = it) })),
                FakeSkyjoRepository(listOfNotNull(skyjoAt?.let { skyjo.copy(lastActivityAt = it) })),
                FakeCounterRepository(),
                FakeSkullKingRepository(),
            ),
            FakeSeriesRepository(listOf(Series(3, PlayedGame(GameType.SKYJO), "Réveillon", setOf(1)))),
        )

    @Test
    fun `the game played last is proposed, Papayoo when nothing was played`() {
        assertEquals(PlayableGame.PAPAYOO, game(null, null).game.value)
        assertEquals(PlayableGame.SKYJO, game(null, 5).game.value)
        assertEquals(PlayableGame.SKYJO, game(5, 6).game.value)
        assertEquals(PlayableGame.PAPAYOO, game(6, 5).game.value)
        assertEquals(PlayableGame.PAPAYOO, game(5, 5).game.value)
        assertEquals(PlayableGame.SKYJO, game(6, 5, nextOf = 3).game.value)
    }

    @Test
    fun `after a finished game, its game is proposed`() {
        assertEquals(PlayableGame.PAPAYOO, game(5, 6, from = PlayableGame.PAPAYOO.name).game.value)
    }

    @Test
    fun `another game can be chosen`() {
        val viewModel = game(6, 5)
        viewModel.select(PlayableGame.SKYJO)
        assertEquals(PlayableGame.SKYJO, viewModel.game.value)
    }
}
