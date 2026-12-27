package com.leclaude.tableurplus.feature.papayoo.game

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.feature.papayoo.round.PapayooPassDirection
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals

class PapayooRulesUiTest {

    private val finish = PapayooFinishState(at = 1, manual = true)

    private fun game(rounds: Int, players: Int = 5, variants: PapayooVariants = PapayooVariants.NONE) =
        SampleGames.game(List(rounds) { round(45, 45, 60, 75, 25) })
            .copy(setup = PapayooGameSetup((1L..players).map { PlayerId(it) }, variants))

    private fun rotating(rounds: Int, rotation: PapayooPassRotation) =
        game(rounds, variants = PapayooVariants(passRotation = rotation))

    private fun PapayooSavedGame.pass() =
        PapayooRulesUi.of(this).let { Triple(it.nextRound, it.cardsToPass, it.direction) }

    @Test
    fun `without rotation, the pass always goes to the left`() {
        assertEquals(Triple(1, 4, PapayooPassDirection.Left), game(0).pass())
        assertEquals(Triple(4, 4, PapayooPassDirection.Left), game(3).pass())
    }

    @Test
    fun `with a rotation, the pass is the one of the next round`() {
        val leftRight = PapayooPassRotation.LeftRight(withNoPassRound = true)
        assertEquals(Triple(2, 4, PapayooPassDirection.Right), rotating(1, leftRight).pass())
        assertEquals(Triple(3, 4, PapayooPassDirection.None), rotating(2, leftRight).pass())
        assertEquals(
            Triple(4, 4, PapayooPassDirection.LeftPlus(3)),
            rotating(3, PapayooPassRotation.Progressive).pass(),
        )
    }

    @Test
    fun `a finished game has no next round, and no direction if the pass was rotating`() {
        assertEquals(Triple(null, 4, PapayooPassDirection.Left), game(3).copy(finish = finish).pass())
        val rotating = rotating(3, PapayooPassRotation.Progressive).copy(finish = finish)
        assertEquals(Triple(null, 4, null), rotating.pass())
        // Prochaine manche du cycle sans écart : le nombre de cartes reste rappelé.
        val noPass = rotating(4, PapayooPassRotation.Progressive).copy(finish = finish)
        assertEquals(Triple(null, 4, null), noPass.pass())
    }

    @Test
    fun `the ones of the suits are removed from seven players`() {
        assertEquals(listOf(false, true, true), listOf(6, 7, 8).map { PapayooRulesUi.of(game(0, it)).suitOnesRemoved })
    }

    @Test
    fun `an edited game shows the target, players and variants of its next round`() {
        val variants = PapayooVariants(exactScore = true)
        val change = PapayooSetupChange(
            beforeRound = 2,
            setup = PapayooGameSetup(SampleGames.ids.take(3), variants),
            previousTarget = 350,
            target = 500,
        )
        val before = game(1, variants = PapayooVariants(grandSlam = true))
        val rules = PapayooRulesUi.of(before.copy(target = 500, changes = listOf(change)))
        assertEquals(500, rules.target)
        assertEquals(5, rules.cardsToPass)
        assertEquals(variants, rules.variants)
    }
}
