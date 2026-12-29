package com.leclaude.tableurplus.feature.papayoo.setup

import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.testing.oneSettingAtATime
import org.junit.Test
import kotlin.test.assertEquals

/** Le catalogue contient chaque variante : un réglage ajouté sans son entrée échoue ici. */
class PapayooVariantCatalogTest {

    @Test
    fun `each setting is one variant of the catalog`() {
        val settings = oneSettingAtATime(
            PapayooVariants.NONE,
            mapOf(
                "bet" to listOf(PapayooBetVariant(PapayooBetPenalty.EqualToBet)),
                "passRotation" to listOf(PapayooPassRotation.Progressive),
                "revenge" to listOf(PapayooRevengeVariant()),
            ),
        )
        assertEquals(PapayooVariant.entries.map { listOf(it) }, settings.map(PapayooVariant::active))
        assertEquals(emptyList(), PapayooVariant.active(PapayooVariants.NONE))
    }
}
