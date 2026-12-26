package com.leclaude.tableurplus.feature.newgame

import com.leclaude.tableurplus.testing.FakePapayooRepository
import com.leclaude.tableurplus.testing.FakeSkyjoRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.junit.Rule
import org.junit.Test
import kotlin.Long
import kotlin.test.assertEquals

class GameChoiceViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val papayoo = SampleGames.game(emptyList())
    private val skyjo = SkyjoGames.skyjobar()

    private fun game(papayooAt: Long?, skyjoAt: Long?) = GameChoiceViewModel(
        FakePapayooRepository(listOfNotNull(papayooAt?.let { papayoo.copy(lastActivityAt = it) })),
        FakeSkyjoRepository(listOfNotNull(skyjoAt?.let { skyjo.copy(lastActivityAt = it) })),
    )

    @Test
    fun `the game played last is proposed, Papayoo when nothing was played`() {
        assertEquals(PlayableGame.PAPAYOO, game(null, null).game.value)
        assertEquals(PlayableGame.SKYJO, game(null, 5).game.value)
        assertEquals(PlayableGame.SKYJO, game(5, 6).game.value)
        assertEquals(PlayableGame.PAPAYOO, game(6, 5).game.value)
    }

    @Test
    fun `another game can be chosen`() {
        val viewModel = game(6, 5)
        viewModel.select(PlayableGame.SKYJO)
        assertEquals(PlayableGame.SKYJO, viewModel.game.value)
    }
}
