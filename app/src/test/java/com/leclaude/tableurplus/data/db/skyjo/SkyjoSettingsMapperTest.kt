package com.leclaude.tableurplus.data.db.skyjo

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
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
            SkyjoVariants(closingBonus = true),
            SkyjoVariants(rescue = true),
            SkyjoVariants(milestoneBonus = -15),
            SkyjoVariants(survival = true),
            SkyjoVariants(rescueKit = true),
            SkyjoVariants(identicalRow = true),
            SkyjoVariants(straight = true),
            SkyjoVariants(gambler = true),
            SkyjoVariants(gamblerOnLastTurn = true),
            SkyjoVariants(doubleDiscard = true),
            SkyjoVariants(meFirst = true),
        ).map { SkyjoGameSettings(variants = it) }
        val ends = listOf(
            SkyjoGameEnd.PointLimit(150),
            SkyjoGameEnd.PointLimit(100, maxRounds = 15),
            SkyjoGameEnd.RoundCount(5),
        ).map { SkyjoGameSettings(end = it) }
        (variants + ends + SkyjoGameMode.entries.map { it.settings }).forEach { assertEquals(it, roundTrip(it)) }
    }

    @Test
    fun `settings without any end are rejected`() {
        val columns = SkyjoSettingsMapper.toColumns(SkyjoGameSettings()).copy(pointLimit = null, maxRounds = null)
        assertFailsWith<IllegalStateException> { SkyjoSettingsMapper.toDomain(columns) }
    }
}
