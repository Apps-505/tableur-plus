package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.domain.backup.BackupError
import com.leclaude.tableurplus.domain.backup.BackupException
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Parties de Skull King impossibles : le fichier est refusé en entier. */
class SkullKingBackupMapperTest {

    private val sample = assertNotNull(javaClass.getResource("/backups/skull_king-v4.json")).readText()

    /** Le fichier où [old], cherché à partir de la partie [game], devient [new]. */
    private fun damaged(game: Int, old: String, new: String): String {
        val start = sample.indexOf("\"id\": $game")
        return sample.take(start) + sample.drop(start).replaceFirst(old, new)
    }

    @Test
    fun `the sample itself is accepted`() = assertEquals(4, BackupMapper.decode(sample).skullKing.size)

    @Test
    fun `an impossible game refuses the whole file`() {
        listOf(
            // Donneur absent, joueur en double, cartes, mise, plis et bonus impossibles.
            damaged(501, "\"firstDealer\": 12", "\"firstDealer\": 14"),
            damaged(501, "\"player\": 12", "\"player\": 11"),
            damaged(501, "\"cards\": 1,", "\"cards\": 2,"),
            damaged(501, "\"bid\": 1", "\"bid\": 2"),
            damaged(501, "\"tricks\": 1", "\"tricks\": 0"),
            damaged(501, "\"bonus\": 10", "\"bonus\": 15"),
            // Moins de 10 manches prévues, ou bien plus que les manches jouées et une de départage.
            damaged(501, "\"roundCount\": 10", "\"roundCount\": 9"),
            damaged(501, "\"roundCount\": 10", "\"roundCount\": 12"),
            // Variante absente : pli détruit, pli défaussé, Butin, bonus d'une mise ratée.
            damaged(503, "\"kraken\": true", "\"kraken\": false"),
            damaged(503, "\"whiteWhale\": true", "\"whiteWhale\": false"),
            damaged(503, "\"loot\": true", "\"loot\": false"),
            damaged(503, "\"keptBonus\": true", "\"keptBonus\": false"),
            // À deux : pas de Butin.
            damaged(504, "\"loot\": false", "\"loot\": true"),
        ).forEachIndexed { index, text ->
            assertTrue(text != sample, "Le fichier d'essai $index n'a pas été abîmé")
            val error = assertFailsWith<BackupException>("Fichier d'essai $index") { BackupMapper.decode(text) }.error
            assertEquals(BackupError.INVALID_CONTENT, error, "Fichier d'essai $index")
        }
    }

    /** Une partie reprise après sa dixième manche en prévoit une de plus, pas encore jouée. */
    @Test
    fun `a tie-break not played yet is accepted`() {
        val resumed = damaged(501, "\"roundCount\": 10", "\"roundCount\": 11")
            .replaceFirst("\"finishedAt\": 1798713600000", "\"finishedAt\": null")
        assertEquals(11, BackupMapper.decode(resumed).skullKing.first().roundCount)
    }
}
