package com.leclaude.tableurplus.feature.skyjo.setup

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.testing.oneSettingAtATime
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Le catalogue contient chaque variante : un réglage ajouté sans son entrée échoue ici. */
class SkyjoVariantCatalogTest {

    @Test
    fun `each setting is one variant of the catalog`() {
        // Gambler au dernier tour : option de Gambler, sans effet seule.
        val lastTurnOnly = SkyjoVariants(gamblerOnLastTurn = true)
        val settings = oneSettingAtATime(SkyjoVariants(), mapOf("milestoneBonus" to listOf(-15))) - lastTurnOnly
        assertEquals(
            SkyjoVariant.entries.map { listOf(it) },
            settings.map { SkyjoVariant.active(SkyjoGameSettings(variants = it)) },
        )
        assertEquals(emptyList(), SkyjoVariant.active(SkyjoGameSettings(variants = lastTurnOnly)))
    }

    @Test
    fun `only the variants that matter are recalled`() {
        assertEquals(emptyList(), SkyjoVariant.active(SkyjoGameMode.CLASSIC.settings))
        val survival = SkyjoGameMode.SURVIVAL.settings
        val optional = setOf(SkyjoVariant.DOUBLE_DISCARD, SkyjoVariant.ME_FIRST)
        assertEquals(SkyjoVariant.entries - optional, SkyjoVariant.active(survival))
        // Sans limite de points, Sauvetage et Survie sont sans effet.
        val withoutLimit = SkyjoVariant.active(survival.copy(end = SkyjoGameEnd.RoundCount(5)))
        assertFalse(SkyjoVariant.RESCUE in withoutLimit || SkyjoVariant.SURVIVAL in withoutLimit)
    }
}
