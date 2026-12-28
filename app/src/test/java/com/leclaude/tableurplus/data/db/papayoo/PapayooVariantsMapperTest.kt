package com.leclaude.tableurplus.data.db.papayoo

import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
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
            PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.EqualToBet)),
            PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed(points = 35))),
            PapayooVariants(passRotation = PapayooPassRotation.LeftRight()),
            PapayooVariants(passRotation = PapayooPassRotation.LeftRight(withNoPassRound = true)),
            PapayooVariants(passRotation = PapayooPassRotation.Progressive),
            PapayooVariants(revenge = PapayooRevengeVariant(points = 35)),
        )
        samples.forEach { assertEquals(it, roundTrip(it)) }
    }

    @Test
    fun `codes are stored as stable text`() {
        val columns = PapayooVariantsMapper.toColumns(
            PapayooVariants(
                bet = PapayooBetVariant(PapayooBetPenalty.Fixed(points = 20)),
                passRotation = PapayooPassRotation.Progressive,
            ),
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
