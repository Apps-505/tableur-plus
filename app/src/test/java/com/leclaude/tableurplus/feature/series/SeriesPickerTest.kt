package com.leclaude.tableurplus.feature.series

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.series.SeriesChoice
import org.junit.Test
import kotlin.test.assertEquals

class SeriesPickerTest {

    private val papayoo = Series(1, PlayedGame(GameType.PAPAYOO), "Réveillon", setOf(10))
    private val skyjo = Series(2, PlayedGame(GameType.SKYJO), "Réveillon", setOf(20))

    private fun create(name: String, vararg series: Series) =
        SeriesPicker.create(SeriesChoice(), name, series.toList(), PlayedGame(GameType.SKYJO))

    @Test
    fun `a name already used by the same game checks that series`() {
        assertEquals(SeriesChoice(existing = setOf(2)), create(" réveillon ", papayoo, skyjo))
    }

    @Test
    fun `the same name in another game does not prevent a new series`() {
        assertEquals(SeriesChoice(created = listOf("Réveillon")), create("Réveillon", papayoo))
    }
}
