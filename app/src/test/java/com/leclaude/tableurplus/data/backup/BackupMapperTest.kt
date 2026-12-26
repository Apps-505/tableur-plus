package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BackupMapperTest {

    private val papayoo = SampleGames.game(
        listOf(SampleGames.round(60, 50, 50, 40, 50, papayoo = 0, bets = mapOf(1 to 50))),
    ).let { game ->
        val setup = game.setup.copy(players = SampleGames.ids.drop(1), firstDealer = SampleGames.ids[3])
        game.copy(
            draft = PapayooRoundDraft(PapayooSuit.entries.first(), mapOf(SampleGames.ids[2] to 30)),
            changes = listOf(PapayooSetupChange(beforeRound = 2, setup, previousTarget = 350, target = 400)),
            target = 400,
        )
    }

    private val skyjo = SkyjoGames.skyjobar().copy(id = 2, lastActivityAt = 1_766_300_000_000, usedKits = setOf(ids[0]))

    private val copy = SkyjoGames.skyjobar().let { source ->
        val setup = SkyjoGameSetup(listOf(ids[4], ids[0], ids[1]), SkyjoGameSettings(SkyjoGameEnd.RoundCount(8)))
        source.copy(
            id = 3,
            sourceGameId = 2,
            finish = SkyjoFinishState(1_766_300_000_001, manual = true),
            records = source.records.map { it.copy(inherited = true) },
            changes = listOf(SkyjoSetupChange(beforeRound = 5, setup = setup, arrivals = mapOf(ids[4] to 40))),
        )
    }

    private val text = BackupMapper.encode(SampleGames.players, listOf(papayoo), listOf(skyjo, copy), exportedAt = 3)

    private fun refusal(text: String) = assertFailsWith<BackupException> { BackupMapper.decode(text) }.error

    @Test
    fun `export then import gives back the same players and games`() {
        val file = BackupMapper.decode(text)
        assertEquals(SampleGames.players.map { it.name to it.icon }, file.players.map { it.name to it.icon })
        assertEquals(listOf(papayoo), file.papayoo.map { PapayooBackupMapper.toDomain(it, ::PlayerId) })
        assertEquals(listOf(skyjo, copy), file.skyjo.map { SkyjoBackupMapper.toDomain(it, ::PlayerId) })
    }

    @Test
    fun `the round being entered is not in the file`() {
        val entered = skyjo.copy(draft = SkyjoRoundDraft(mapOf(ids[0] to 12)))
        assertEquals(text, BackupMapper.encode(SampleGames.players, listOf(papayoo), listOf(entered, copy), 3))
    }

    @Test
    fun `unknown fields are ignored, other files are refused`() {
        assertEquals(1, BackupMapper.decode(text.replaceFirst("{", "{\n  \"comment\": \"ajouté\",")).papayoo.size)
        assertEquals(BackupError.NOT_A_BACKUP, refusal("pas du JSON"))
        assertEquals(BackupError.NOT_A_BACKUP, refusal("{}"))
        // Même fichier, sauf le nom de l'appli : c'est bien le format qui décide.
        assertEquals(BackupError.NOT_A_BACKUP, refusal(text.replace("\"tableur-plus\"", "\"skyjobar\"")))
    }

    @Test
    fun `a newer version is recognised even if its content changed`() {
        assertEquals(BackupError.NEWER_VERSION, refusal("""{"format": "tableur-plus", "version": 99, "tables": []}"""))
    }

    @Test
    fun `a damaged file is refused as a whole`() {
        val damaged = listOf(
            // Papayoo : le total des plis n'y est plus, cible impossible, donneur inconnu.
            text.replaceFirst("\"trickPoints\": 60", "\"trickPoints\": 61"),
            text.replaceFirst("\"target\": 400", "\"target\": 0"),
            text.replaceFirst(Regex("\"firstDealer\": \\d+"), "\"firstDealer\": 77"),
            // Skyjo : score impossible avec 12 cartes, fermeture d'un absent, réglages sans fin de partie.
            text.replaceFirst("\"cards\": 31", "\"cards\": 200"),
            text.replaceFirst(Regex("\"closer\": \\d+"), "\"closer\": 5"),
            text.replaceFirst("\"pointLimit\": 100", "\"pointLimit\": null"),
            // Champ obligatoire absent, deux joueurs de même nom, deux parties de même identifiant.
            text.replaceFirst(Regex("\"createdAt\": \\d+,"), ""),
            text.replaceFirst("\"name\": \"Paul\"", "\"name\": \"camille\""),
            text.replaceFirst("\"id\": 3,\n            \"createdAt\"", "\"id\": 1,\n            \"createdAt\""),
        )
        damaged.forEachIndexed { index, file ->
            assertTrue(file != text, "Le fichier d'essai $index n'a pas été abîmé")
            assertEquals(BackupError.INVALID_CONTENT, refusal(file), "Fichier d'essai $index")
        }
    }

    @Test
    fun `an absent player only cancels the beginning of the round`() {
        val file = BackupMapper.decode(text).papayoo.single()
        val absent = file.copy(draft = PapayooBackupDraft(bets = listOf(PapayooBackupBet(ids[0].value, 30))))
        assertEquals(PapayooRoundDraft.EMPTY, PapayooBackupMapper.toDomain(absent, ::PlayerId).draft)
    }
}
