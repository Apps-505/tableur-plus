package com.leclaude.tableurplus.feature.skyjo.setup

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SkyjoVariantInfoTest {

    @Test
    fun `only the variants that matter are recalled`() {
        assertEquals(emptyList(), SkyjoVariantInfo.active(SkyjoGameMode.CLASSIC.settings))
        val survival = SkyjoGameMode.SURVIVAL.settings
        val optional = setOf(SkyjoVariantInfo.DOUBLE_DISCARD, SkyjoVariantInfo.ME_FIRST)
        assertEquals(SkyjoVariantInfo.entries - optional, SkyjoVariantInfo.active(survival))
        // Sans limite de points, Sauvetage et Survie sont sans effet.
        val withoutLimit = SkyjoVariantInfo.active(survival.copy(end = SkyjoGameEnd.RoundCount(5)))
        assertFalse(SkyjoVariantInfo.RESCUE in withoutLimit || SkyjoVariantInfo.SURVIVAL in withoutLimit)
    }
}
