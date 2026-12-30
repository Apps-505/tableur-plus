package com.leclaude.tableurplus.feature.skullking.setup

import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.testing.oneSettingAtATime
import org.junit.Test
import kotlin.test.assertEquals

/** Le catalogue contient chaque variante : un réglage ajouté sans son entrée échoue ici. */
class SkullKingVariantCatalogTest {

    @Test
    fun `each setting is one variant of the catalog`() = assertEquals(
        SkullKingVariant.entries.map { listOf(it) },
        oneSettingAtATime(SkullKingVariants(), emptyMap()).map { SkullKingVariant.active(it) },
    )
}
