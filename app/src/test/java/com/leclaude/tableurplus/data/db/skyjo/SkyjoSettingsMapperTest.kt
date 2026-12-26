package com.leclaude.tableurplus.data.db.skyjo

import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.Variants
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SkyjoSettingsMapperTest {

    private fun roundTrip(settings: SkyjoGameSettings) =
        SkyjoSettingsMapper.toDomain(SkyjoSettingsMapper.toColumns(settings))

    @Test
    fun `every setting survives a round trip`() {
        // Chaque variante seule : deux colonnes interverties se verraient.
        val variants = listOf(
            Variants(closingBonus = true),
            Variants(rescue = true),
            Variants(milestoneBonus = -15),
            Variants(survival = true),
            Variants(rescueKit = true),
            Variants(identicalRow = true),
            Variants(straight = true),
            Variants(gambler = true),
            Variants(gamblerOnLastTurn = true),
            Variants(doubleDiscard = true),
        ).map { SkyjoGameSettings(variants = it) }
        val ends = listOf(
            GameEnd.PointLimit(150),
            GameEnd.PointLimit(100, maxRounds = 15),
            GameEnd.RoundCount(5),
        ).map { SkyjoGameSettings(end = it) }
        (variants + ends + GameMode.entries.map { it.settings }).forEach { assertEquals(it, roundTrip(it)) }
    }

    @Test
    fun `settings without any end are rejected`() {
        val columns = SkyjoSettingsMapper.toColumns(SkyjoGameSettings()).copy(pointLimit = null, maxRounds = null)
        assertFailsWith<IllegalStateException> { SkyjoSettingsMapper.toDomain(columns) }
    }
}
