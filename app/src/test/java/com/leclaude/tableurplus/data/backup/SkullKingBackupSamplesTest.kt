package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Parties de Skull King de la sauvegarde d'exemple figée ; mêmes règles que [BackupSamplesTest]. */
class SkullKingBackupSamplesTest {

    private fun name(player: PlayerId) = skullKingFile.players.single { it.id == player.value }.name

    private fun line(totals: Map<PlayerId, Int>) = totals.entries.joinToString { "${name(it.key)} ${it.value}" }

    private val skullKingFile =
        BackupMapper.decode(assertNotNull(javaClass.getResource("/backups/skull_king-v4.json")).readText())
    private val skullKing =
        skullKingFile.skullKing.associate { it.id to SkullKingBackupMapper.toDomain(it, ::PlayerId) }

    private fun SkullKingSavedGame.totals() = progress.rounds.map { line(it.totalsAfter) }

    private fun SkullKingSavedGame.places() = progress.ranking.map { "${it.place}. ${name(it.player)} ${it.total}" }

    /** Partie entière de REGLES.md, § 12. */
    @Test
    fun `a Skull King game ends on a tie, which its copy breaks`() {
        val game = skullKing.getValue(501)
        assertEquals(
            listOf(
                "Camille 10, Paul 30, Julie 10",
                "Camille 30, Paul 20, Julie -10",
                "Camille 100, Paul 50, Julie 10",
                "Camille 90, Paul 40, Julie 70",
                "Camille 140, Paul 100, Julie 60",
                "Camille 130, Paul 140, Julie 140",
                "Camille 200, Paul 70, Julie 200",
                "Camille 180, Paul 110, Julie 190",
                "Camille 260, Paul 230, Julie 100",
                "Camille 250, Paul 220, Julie 250",
            ),
            game.totals(),
        )
        assertEquals(listOf("1. Camille 250", "1. Julie 250", "3. Paul 220"), game.places())
        assertEquals("Paul", name(game.setup.firstDealer))
        assertEquals(SkullKingFinishState(at = 1_798_713_600_000, manual = false), game.finish)

        val copy = skullKing.getValue(502)
        assertEquals("Camille 310, Paul 210, Julie 330", copy.totals().last())
        assertEquals(listOf("1. Julie 330", "2. Camille 310", "3. Paul 210"), copy.places())
        assertEquals(501, copy.sourceGameId)
        assertEquals(11, copy.roundCount)
        assertEquals(List(10) { true } + false, copy.records.map { it.inherited })
    }

    @Test
    fun `a Skull King game with every variant, stopped by hand, and one in progress for two players`() {
        val game = skullKing.getValue(503)
        assertEquals(
            listOf(
                // Une carte, un pli détruit par le Kraken : personne ne le remporte.
                "Camille -10, Paul 10, Julie 10, Sam -10",
                // Un pli défaussé par la Baleine. Camille : 20 + 40 de bonus. Julie : 20 + 20 de Butin.
                "Camille 50, Paul 0, Julie 50, Sam 10",
                // Bonus gardés : Camille ratée de 1 (−10 + 20), Julie avec un pli pour une mise à zéro (−30 + 20).
                "Camille 60, Paul 20, Julie 40, Sam 0",
            ),
            game.totals(),
        )
        assertEquals(listOf("1. Camille 60", "2. Julie 40", "3. Paul 20", "4. Sam 0"), game.places())
        assertEquals(SkullKingFinishState(at = 1_798_733_600_000, manual = true), game.finish)
        assertEquals(
            listOf(true to false, false to true, false to false),
            game.records.map {
                it.input.krakenTrick to it.input.whaleTrick
            },
        )

        // À deux, le pli que personne n'a pris est celui du fantôme.
        val running = skullKing.getValue(504)
        assertEquals(listOf("1. Sam 10", "2. Léa -10"), running.places())
        assertEquals(null, running.finish)
        assertEquals(listOf(BackupSeries("skull_king", "Vacances", listOf(501, 503))), skullKingFile.series)
    }
}
