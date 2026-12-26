package com.leclaude.tableurplus.feature.skyjo.game

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEditing
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.SkyjoGames.round
import kotlinx.coroutines.flow.map
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SkyjoGameChangesMapperTest {

    private val house = SkyjoGameMode.SKYJOBAR.settings
    private val game = SkyjoGames.game(house, round(10, 20, 30), playerCount = 3)
    private val names = SampleGames.players.associate { it.id to it.name }

    private fun items(edit: SkyjoGameEdit) = SkyjoGameChangesMapper.map(
        game.copy(changes = listOf(assertNotNull(SkyjoGameEditing.change(edit, game)))),
        names,
    )
        .single().items

    @Test
    fun `every kind of change is described`() {
        val settings = house.copy(end = SkyjoGameEnd.PointLimit(200), variants = SkyjoVariants())
        val items = items(SkyjoGameEdit(listOf(ids[1], ids[0], ids[3]), settings, mapOf(ids[3] to 20)))
        assertEquals(
            listOf(
                SkyjoChangeItem.End(SkyjoGameEnd.PointLimit(100), SkyjoGameEnd.PointLimit(200)),
                SkyjoChangeItem.Arrival("Sam", 20),
                SkyjoChangeItem.Departure("Julie"),
                SkyjoChangeItem.Seating,
                SkyjoChangeItem.NewVariants(settings),
            ),
            items,
        )
    }

    @Test
    fun `an arrival alone does not count as a new seating`() {
        val edit = SkyjoGameEdit(listOf(ids[0], ids[3], ids[1], ids[2]), house, mapOf(ids[3] to 20))
        assertEquals(listOf<SkyjoChangeItem>(SkyjoChangeItem.Arrival("Sam", 20)), items(edit))
    }
}
