package com.leclaude.tableurplus.feature.game

import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.flow.toList
import org.junit.Test
import kotlin.Int
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChartScaleTest {

    private fun series(vararg points: Int?) = ScoreSeries("A", 0, points.toList(), emptyList())

    @Test
    fun `the default view stops 10 percent above the highest score of any curve`() {
        val curves = listOf(series(0, 40, 90), series(0, 120, null))
        assertEquals(120, ChartScale.highest(curves))
        assertEquals(132, ChartScale.top(120, 500, wantsLimit = false))
        assertFalse(ChartScale.showsLimit(120, 500, wantsLimit = false))
        assertEquals(500, ChartScale.top(120, 500, wantsLimit = true))
    }

    @Test
    fun `from 80 percent of the limit the limit is always shown and the zoom is hidden`() {
        assertTrue(ChartScale.zoomAvailable(399, 500))
        assertFalse(ChartScale.zoomAvailable(400, 500))
        assertTrue(ChartScale.showsLimit(400, 500, wantsLimit = false))
        // Limite dépassée (partie terminée) : le cadre va jusqu'au plus haut score.
        assertEquals(530, ChartScale.top(530, 500, wantsLimit = false))
    }

    @Test
    fun `without a positive score the view shows the limit`() {
        assertFalse(ChartScale.zoomAvailable(0, 350))
        assertEquals(350, ChartScale.top(0, 350, wantsLimit = false))
    }

    @Test
    fun `a game without limit has nothing to zoom out to`() {
        assertFalse(ChartScale.zoomAvailable(40, limit = null))
        assertFalse(ChartScale.showsLimit(40, limit = null, wantsLimit = true))
        assertEquals(44, ChartScale.top(40, limit = null, wantsLimit = true))
        assertEquals(1, ChartScale.top(0, limit = null, wantsLimit = false))
    }
}
