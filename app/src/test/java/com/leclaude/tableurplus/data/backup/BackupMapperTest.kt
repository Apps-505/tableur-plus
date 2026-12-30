package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.domain.backup.BackupError
import com.leclaude.tableurplus.domain.backup.BackupException
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SampleGames.ids
import com.leclaude.tableurplus.testing.SkyjoGames
import com.leclaude.tableurplus.testing.savedGames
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

    /** Copie terminée à la main, où Sam est arrivé avec 95 points. */
    private val papayooCopy = PapayooSavedGame(
        id = 4,
        createdAt = 1_766_300_000_000,
        setup = PapayooGameSetup(ids.take(3), PapayooVariants(exactScore = true)),
        records = listOf(
            PapayooRoundRecord(PapayooRoundInput(ids.zip(listOf(100, 90, 60)).toMap()), 350, inherited = true),
            PapayooRoundRecord(PapayooRoundInput(ids.zip(listOf(50, 60, 70, 70)).toMap()), 350),
        ),
        target = 350,
        finish = PapayooFinishState(1_766_300_000_002, manual = true),
        sourceGameId = papayoo.id,
        lastActivityAt = 1_766_300_000_002,
        changes = listOf(
            PapayooSetupChange(
                beforeRound = 2,
                setup = PapayooGameSetup(ids.take(4), PapayooVariants(exactScore = true)),
                arrivals = mapOf(ids[3] to 95),
            ),
        ),
    )

    /** Partie avec vengeances : Camille a donné le Papayoo à Sam, qui le lui rend. */
    private val revengeGame = SampleGames.revengeGame(0 to 3, 3 to 0).copy(id = 5)

    private val series = listOf(
        Series(7, PlayedGame(GameType.PAPAYOO), "Réveillon", setOf(papayoo.id)),
        Series(8, PlayedGame(GameType.SKYJO), "Réveillon", setOf(2, 3)),
    )

    private val text =
        BackupMapper.encode(
            SampleGames.players,
            savedGames(listOf(papayoo), listOf(skyjo, copy)),
            exportedAt = 3,
            series,
        )

    private fun refusal(text: String) = assertFailsWith<BackupException> { BackupMapper.decode(text) }.error

    @Test
    fun `export then import gives back the same players and games`() {
        val file = BackupMapper.decode(text)
        assertEquals(SampleGames.players.map { it.name to it.icon }, file.players.map { it.name to it.icon })
        assertEquals(listOf(papayoo), file.papayoo.map { PapayooBackupMapper.toDomain(it, ::PlayerId) })
        assertEquals(listOf(skyjo, copy), file.skyjo.map { SkyjoBackupMapper.toDomain(it, ::PlayerId) })
        assertEquals(
            listOf(
                BackupSeries("papayoo", "Réveillon", listOf(papayoo.id)),
                BackupSeries("skyjo", "Réveillon", listOf(2, 3)),
            ),
            file.series,
        )
    }

    @Test
    fun `a finished copy of a Papayoo game keeps its end, its origin and its arrivals`() {
        val file = BackupMapper.decode(
            BackupMapper.encode(SampleGames.players, savedGames(listOf(papayoo, papayooCopy)), exportedAt = 3),
        )
        assertEquals(papayooCopy, PapayooBackupMapper.toDomain(file.papayoo.last(), ::PlayerId))
    }

    @Test
    fun `the round being entered is not in the file`() {
        val entered = skyjo.copy(draft = SkyjoRoundDraft(mapOf(ids[0] to 12)))
        assertEquals(
            text,
            BackupMapper.encode(SampleGames.players, savedGames(listOf(papayoo), listOf(entered, copy)), 3, series),
        )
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
            // Séries : jeu inconnu, partie d'un autre jeu, nom vide.
            text.replaceFirst("\"type\": \"papayoo\"", "\"type\": \"belote\""),
            text.replaceFirst("\"type\": \"papayoo\"", "\"type\": \"skyjo\""),
            text.replaceFirst("\"name\": \"Réveillon\"", "\"name\": \" \""),
            text.replaceFirst("\"id\": 3,\n            \"createdAt\"", "\"id\": 1,\n            \"createdAt\""),
        )
        damaged.forEachIndexed { index, file ->
            assertTrue(file != text, "Le fichier d'essai $index n'a pas été abîmé")
            assertEquals(BackupError.INVALID_CONTENT, refusal(file), "Fichier d'essai $index")
        }
    }

    @Test
    fun `duplicates are refused, even when the rest of the file is right`() {
        val duplicates = listOf(
            // Un deuxième joueur avec le même identifiant, sous un autre nom.
            text.replaceFirst("\"players\": [", "\"players\": [{ \"id\": 1, \"name\": \"Zoé\" },"),
            // Un score de trop pour un joueur, dans la première manche de chaque jeu.
            text.replaceFirst("\"scores\": [", "\"scores\": [{ \"player\": 1, \"trickPoints\": 0 },"),
            text.replaceBefore("\"skyjo\": [", "").replaceFirst(
                "\"scores\": [",
                "\"scores\": [{ \"player\": 1, \"cards\": 0 },",
            ).let { text.substringBefore("\"skyjo\": [") + it },
            // Deux séries de Papayoo de même nom : les majuscules ne comptent pas.
            text.replaceFirst(
                "\"series\": [",
                "\"series\": [{ \"type\": \"papayoo\", \"name\": \"réveillon\", \"games\": [] },",
            ),
        )
        duplicates.forEachIndexed { index, file ->
            assertTrue(file != text, "Le fichier d'essai $index n'a pas été abîmé")
            assertEquals(BackupError.INVALID_CONTENT, refusal(file), "Fichier d'essai $index")
        }
    }

    @Test
    fun `a file made before the series is still accepted`() {
        val old = text.replace(Regex(",\\s*\"series\": \\[.*]", RegexOption.DOT_MATCHES_ALL), "")
        assertTrue(old != text)
        assertEquals(emptyList(), BackupMapper.decode(old).series)
    }

    @Test
    fun `an absent player only cancels the beginning of the round`() {
        val file = BackupMapper.decode(text).papayoo.single()
        val absent = file.copy(draft = PapayooBackupDraft(bets = listOf(PapayooBackupBet(ids[0].value, 30))))
        assertEquals(PapayooRoundDraft.EMPTY, PapayooBackupMapper.toDomain(absent, ::PlayerId).draft)
    }

    /** Sauvegarde d'une version qui gardait les paris après la suppression d'une manche. */
    @Test
    fun `bets without the bet variant are not restored`() {
        val file = BackupMapper.decode(text).papayoo.single()
        val withoutBets = file.changes.single().let { it.copy(variants = it.variants.copy(betPenalty = null)) }
        assertEquals(
            PapayooRoundDraft(papayoo.draft.papayooSuit),
            PapayooBackupMapper.toDomain(file.copy(changes = listOf(withoutBets)), ::PlayerId).draft,
        )
    }

    @Test
    fun `a game with revenges keeps who played the Papayoo`() {
        val saved = BackupMapper.encode(SampleGames.players, savedGames(listOf(revengeGame)), exportedAt = 3)
        val file = BackupMapper.decode(saved)
        assertEquals(revengeGame, PapayooBackupMapper.toDomain(file.papayoo.single(), ::PlayerId))
        listOf(
            // Joueur inconnu, joueur manquant, points impossibles.
            saved.replaceFirst(Regex("\"papayooGiver\": \\d+"), "\"papayooGiver\": 77"),
            saved.replaceFirst(Regex("\"papayooGiver\": \\d+"), "\"papayooGiver\": null"),
            saved.replaceFirst(Regex("\"papayooHolder\": \\d+"), "\"papayooHolder\": null"),
            saved.replaceFirst("\"revengePoints\": 20", "\"revengePoints\": 0"),
        ).forEachIndexed { index, damaged ->
            assertTrue(damaged != saved, "Le fichier d'essai $index n'a pas été abîmé")
            assertEquals(BackupError.INVALID_CONTENT, refusal(damaged), "Fichier d'essai $index")
        }
    }
}
