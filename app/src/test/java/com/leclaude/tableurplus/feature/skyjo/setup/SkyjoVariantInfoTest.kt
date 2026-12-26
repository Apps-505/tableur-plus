package com.leclaude.tableurplus.feature.skyjo.setup

import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SkyjoVariantInfoTest {

    @Test
    fun `only the variants that matter are recalled`() {
        assertEquals(emptyList(), SkyjoVariantInfo.active(GameMode.CLASSIC.settings))
        val survival = GameMode.SURVIVAL.settings
        assertEquals(SkyjoVariantInfo.entries - SkyjoVariantInfo.DOUBLE_DISCARD, SkyjoVariantInfo.active(survival))
        // Sans limite de points, Sauvetage et Survie sont sans effet.
        val withoutLimit = SkyjoVariantInfo.active(survival.copy(end = GameEnd.RoundCount(5)))
        assertFalse(SkyjoVariantInfo.RESCUE in withoutLimit || SkyjoVariantInfo.SURVIVAL in withoutLimit)
    }
}
