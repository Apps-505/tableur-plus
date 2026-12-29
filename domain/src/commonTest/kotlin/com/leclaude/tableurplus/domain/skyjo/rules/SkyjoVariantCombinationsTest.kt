package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import kotlin.test.Test
import kotlin.test.assertEquals

/** Variantes actives ensemble, limite 100 : scores calculés à la main d'après docs/REGLES.md, § 6. */
class SkyjoVariantCombinationsTest {

    private fun played(variants: SkyjoVariants, vararg rounds: SkyjoRoundRecord): SkyjoGameProgress {
        val setup = SkyjoGameSetup(listOf(A, B, C), SkyjoGameSettings(variants = variants))
        return SkyjoGameEngine.progress(setup, rounds.toList())
    }

    /** A arrive à 60, puis ferme avec 45, strictement le plus petit score : 45 − 5 = 40, soit 100. */
    private val toTheLimit = arrayOf(round(B to 10, A to 60, C to 20), round(A to 45, B to 50, C to 50))

    @Test
    fun aMilestoneIsCheckedAfterTheClosingBonus() {
        val variants = SkyjoVariants(closingBonus = true, milestoneBonus = -10)
        // 30 − 5 = 25, palier : 15. 25 − 5 = 20 : pas de palier.
        assertEquals(mapOf(A to 15, B to 40, C to 60), played(variants, round(A to 30, B to 40, C to 60)).totals)
        assertEquals(mapOf(A to 20, B to 40, C to 60), played(variants, round(A to 25, B to 40, C to 60)).totals)
    }

    @Test
    fun theRescueIsCheckedAfterTheClosingBonus() {
        val progress = played(SkyjoVariants(closingBonus = true, rescue = true), *toTheLimit)
        assertEquals(mapOf(A to 50, B to 55, C to 70), progress.totals)
    }

    @Test
    fun survivalIsCheckedAfterTheClosingBonus() {
        val progress = played(SkyjoVariants(closingBonus = true, survival = true), *toTheLimit)
        assertEquals(mapOf(A to 100, B to 55, C to 70), progress.totals)
        assertEquals(emptyMap(), progress.eliminations)
    }

    @Test
    fun theKitGoesToTheHighestScoreWhateverTheMilestone() {
        val progress = played(SkyjoVariants(rescueKit = true, milestoneBonus = -10), round(A to 1, B to 50, C to 45))
        // Avec le palier, B ne prend que 40 points, mais sa manche reste la plus haute.
        assertEquals(mapOf(A to 1, B to 40, C to 45), progress.totals)
        assertEquals(setOf(B), progress.kitHolders)
    }

    @Test
    fun aRescuedPlayerStillReceivesTheKit() {
        val progress = played(SkyjoVariants(rescueKit = true, rescue = true), round(A to 1, B to 100, C to 60))
        assertEquals(mapOf(A to 1, B to 50, C to 60), progress.totals)
        assertEquals(setOf(B), progress.kitHolders)
    }
}
