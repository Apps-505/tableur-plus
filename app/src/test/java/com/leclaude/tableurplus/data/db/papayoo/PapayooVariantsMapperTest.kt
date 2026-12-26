package com.leclaude.tableurplus.data.db.papayoo

import com.leclaude.tableurplus.domain.papayoo.model.BetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.BetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.model.PassRotation
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PapayooVariantsMapperTest {

    private fun roundTrip(variants: PapayooVariants) =
        PapayooVariantsMapper.toDomain(PapayooVariantsMapper.toColumns(variants))

    @Test
    fun `every combination survives a round trip`() {
        val samples = listOf(
            PapayooVariants.NONE,
            PapayooVariants(grandSlam = true, payooOneBonus = true, exactScore = true),
            PapayooVariants(bet = BetVariant(BetPenalty.EqualToBet)),
            PapayooVariants(bet = BetVariant(BetPenalty.Fixed(points = 35))),
            PapayooVariants(passRotation = PassRotation.LeftRight()),
            PapayooVariants(passRotation = PassRotation.LeftRight(withNoPassRound = true)),
            PapayooVariants(passRotation = PassRotation.Progressive),
        )
        samples.forEach { assertEquals(it, roundTrip(it)) }
    }

    @Test
    fun `codes are stored as stable text`() {
        val columns = PapayooVariantsMapper.toColumns(
            PapayooVariants(bet = BetVariant(BetPenalty.Fixed(points = 20)), passRotation = PassRotation.Progressive),
        )
        assertEquals("FIXED", columns.betPenalty)
        assertEquals(20, columns.betPenaltyPoints)
        assertEquals("PROGRESSIVE", columns.passRotation)
    }

    @Test
    fun `unknown codes are rejected`() {
        val columns = PapayooVariantsMapper.toColumns(PapayooVariants.NONE)
        assertFailsWith<IllegalStateException> { PapayooVariantsMapper.toDomain(columns.copy(betPenalty = "WHAT")) }
        assertFailsWith<IllegalStateException> { PapayooVariantsMapper.toDomain(columns.copy(passRotation = "WHAT")) }
    }
}
