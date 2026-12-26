package com.leclaude.tableurplus.domain.papayoo.model

import kotlin.test.Test
import kotlin.test.assertEquals

class PapayooVariantChoiceTest {

    private val settings = PapayooVariants(grandSlam = true, exactScore = true)

    @Test
    fun disabled_switch_creates_a_game_with_base_rules_but_keeps_the_settings() {
        val choice = PapayooVariantChoice(enabled = false, variants = settings)
        assertEquals(PapayooVariants.NONE, choice.effective)
        assertEquals(settings, choice.variants)
    }

    @Test
    fun enabled_switch_uses_the_settings() {
        assertEquals(settings, PapayooVariantChoice(enabled = true, variants = settings).effective)
    }

    @Test
    fun default_choice_has_no_variants() {
        assertEquals(PapayooVariants.NONE, PapayooVariantChoice.DEFAULT.effective)
    }
}
