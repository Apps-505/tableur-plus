package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRevenge
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoAdjustment
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.testing.savedGames
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Sauvegardes d'exemple figées (`app/src/test/resources/backups`) : ce qu'un utilisateur a déjà enregistré doit
 * toujours se relire à l'identique. Les fichiers ne changent jamais, et les scores attendus sont calculés à la main
 * d'après docs/REGLES.md. Nouveau format ou nouvelle donnée : ajouter un fichier, sans toucher aux anciens.
 */
class BackupSamplesTest {

    private val papayooFile = read("papayoo-v1.json")
    private val papayoo = papayooFile.papayoo.associate { it.id to PapayooBackupMapper.toDomain(it, ::PlayerId) }

    private val revengeFile = read("papayoo-v2.json")
    private val revenges = revengeFile.papayoo.associate { it.id to PapayooBackupMapper.toDomain(it, ::PlayerId) }

    private val skyjoFile = read("skyjo-v1.json")
    private val skyjo = skyjoFile.skyjo.associate { it.id to SkyjoBackupMapper.toDomain(it, ::PlayerId) }

    private fun read(name: String): BackupFile =
        BackupMapper.decode(assertNotNull(javaClass.getResource("/backups/$name"), name).readText())

    private fun name(player: PlayerId) = papayooFile.players.single { it.id == player.value }.name

    /** « Paul 155, Camille 340 », dans l'ordre des joueurs à table. */
    private fun line(totals: Map<PlayerId, Int>) = totals.entries.joinToString { "${name(it.key)} ${it.value}" }

    private fun PapayooSavedGame.totals() = progress.rounds.map { line(it.totalsAfter) }

    private fun PapayooSavedGame.places() = progress.ranking.map { "${it.place}. ${name(it.player)} ${it.total}" }

    private fun SkyjoSavedGame.totals() = progress.rounds.map { line(it.totalsAfter) }

    private fun SkyjoSavedGame.places() = progress.ranking.map { "${it.place}. ${name(it.player)} ${it.total}" }

    @Test
    fun `a Papayoo game with every variant, an arrival and a departure`() {
        val game = papayoo.getValue(101)
        assertEquals(
            listOf(
                // Pari de Paul réussi (60 − 60), celui de Julie raté (50 + 20) ; Sam a le Payoo 1 (40 − 10).
                "Camille 100, Paul 0, Julie 70, Sam 30",
                // Grand Chelem de Paul, avec le Payoo 1 : −10, et 250 pour les autres.
                "Camille 350, Paul -10, Julie 320, Sam 280",
                // Camille tombe pile sur 400 : 200. Julie a le Payoo 1 (30 − 10).
                "Camille 200, Paul 90, Julie 340, Sam 350",
                // Sam est parti, Léa arrive avec 245 ; plus de paris, de Payoo 1 bonus ni de score exact.
                "Camille 300, Léa 290, Paul 95, Julie 440",
                "Camille 340, Léa 380, Paul 155, Julie 500",
            ),
            game.totals(),
        )
        assertEquals(listOf("1. Paul 155", "2. Camille 340", "3. Léa 380", "4. Julie 500"), game.places())
        assertEquals(listOf("Paul"), game.progress.winners.map(::name))
        assertEquals("Sam 350", line(game.progress.departed))
        assertEquals(PapayooFinishState(at = 1_766_007_200_000, manual = false), game.finish)
        // Donneurs : sens inverse depuis Julie, puis sens horaire depuis Léa après le changement.
        assertEquals(
            listOf("Julie", "Paul", "Camille", "Léa", "Paul"),
            game.progress.rounds.map { name(it.rules.dealer) },
        )
    }

    @Test
    fun `a copied Papayoo game stopped by hand on a tie`() {
        val game = papayoo.getValue(102)
        assertEquals("Camille 340, Léa 445, Paul 340, Julie 500", game.totals().last())
        assertEquals(listOf("1. Camille 340", "1. Paul 340", "3. Léa 445", "4. Julie 500"), game.places())
        assertEquals(setOf("Camille", "Paul"), game.progress.winners.map(::name).toSet())
        assertEquals(PapayooFinishState(at = 1_766_103_600_000, manual = true), game.finish)
        assertEquals(101, game.sourceGameId)
        assertEquals(600, game.target)
        assertEquals(List(5) { true } + false, game.records.map { it.inherited })
    }

    @Test
    fun `a Papayoo game in progress, with its next round started`() {
        val game = papayoo.getValue(103)
        // Pari de Julie raté (100 + 90), celui de Léa réussi (0 − 0).
        assertEquals(listOf("1. Léa 0", "2. Sam 150", "3. Julie 190"), game.places())
        assertEquals(null, game.finish)
        assertEquals(PapayooRoundDraft(PapayooSuit.DIAMONDS, mapOf(PlayerId(14) to 30)), game.draft)
        assertEquals("Léa", name(game.progress.nextRound.dealer))
    }

    @Test
    fun `a Papayoo game with revenges`() {
        val game = revenges.getValue(301)
        assertEquals(
            listOf(
                // Camille donne le Papayoo à Paul ; son pari est réussi (50 − 50).
                "Camille 0, Paul 100, Julie 60, Sam 40",
                // Sam le donne à Paul.
                "Camille 60, Paul 190, Julie 110, Sam 90",
                // Camille le donne encore à Paul.
                "Camille 70, Paul 270, Julie 210, Sam 150",
                // Paul le rend à Camille : deux Papayoos à 30 points ; pari réussi (90 − 90 + 60).
                "Camille 130, Paul 290, Julie 280, Sam 220",
                // Julie garde le sien. Paul tombe pile sur 350 : 175.
                "Camille 170, Paul 175, Julie 340, Sam 310",
                // La vengeance ne vaut plus que 10 points : Paul rend le sien à Sam (120 + 10).
                "Camille 270, Paul 185, Julie 360, Sam 440",
            ),
            game.totals(),
        )
        assertEquals(listOf("1. Paul 185", "2. Camille 270", "3. Julie 360", "4. Sam 440"), game.places())
        assertEquals(PapayooFinishState(at = 1_767_307_200_000, manual = false), game.finish)
    }

    @Test
    fun `a Papayoo game in progress, with a revenge still possible`() {
        val game = revenges.getValue(302)
        assertEquals(
            listOf(
                "Julie 100, Sam 50, Léa 100",
                // Grand Chelem de Julie, à qui Léa rend le Papayoo : 0 + 20.
                "Julie 120, Sam 300, Léa 350",
                "Julie 220, Sam 400, Léa 400",
            ),
            game.totals(),
        )
        assertEquals(
            listOf(PapayooRevenge(avenger = PlayerId(13), culprit = PlayerId(14))),
            game.progress.nextRound.revenges,
        )
    }

    @Test
    fun `a Skyjo game with the house variants`() {
        val game = skyjo.getValue(201)
        assertEquals(
            listOf(
                // Camille ferme avec 5, le plus petit : Coup double, 0.
                "Camille 0, Paul 20, Julie 30, Sam 12",
                // Paul ferme avec 15, raté : 30, puis palier 50 → 40. Sam : palier 25 → 15.
                "Camille 10, Paul 40, Julie 38, Sam 15",
                // Sam ferme à égalité avec Camille, raté : 18. Paul : pile 100, Sauvetage → 50.
                "Camille 19, Paul 50, Julie 49, Sam 33",
                // Julie ferme avec −3 : −8. Camille : palier 75 → 65.
                "Camille 65, Paul 80, Julie 41, Sam 55",
                // Sam ferme avec 4 : −1. Paul dépasse 100 : la partie s'arrête.
                "Camille 95, Paul 105, Julie 61, Sam 54",
            ),
            game.totals(),
        )
        assertEquals(listOf("1. Sam 54", "2. Julie 61", "3. Camille 95", "4. Paul 105"), game.places())
        assertEquals(listOf("Sam"), game.progress.winners.map(::name))
        assertTrue(game.progress.isOver)
        assertEquals(SkyjoFinishState(at = 1_766_303_600_000, manual = false), game.finish)
    }

    @Test
    fun `a copied Skyjo game that goes on in Survival mode`() {
        val game = skyjo.getValue(202)
        assertEquals(
            listOf(
                // Camille est partie, Léa arrive avec 75, sans palier. Léa ferme avec 3 : −2. Paul : pile 150,
                // Sauvetage → 75, sans palier. Julie : palier 75 → 65. Sam dépasse 150 : éliminé.
                "Paul 75, Léa 73, Julie 65, Sam 154",
                // Paul ferme à égalité avec Léa, raté : 12. Julie : palier 75 → 65.
                "Paul 87, Léa 79, Julie 65, Sam 154",
            ),
            game.totals().takeLast(2),
        )
        assertEquals(listOf("1. Julie 65", "2. Léa 79", "3. Paul 87", "4. Sam 154"), game.places())
        assertEquals(listOf("Julie"), game.progress.winners.map(::name))
        assertEquals(mapOf("Sam" to 6), game.progress.eliminations.mapKeys { name(it.key) })
        assertEquals("Camille 95", line(game.progress.departed))
        assertEquals(SkyjoAdjustment.RESCUE, game.progress.rounds[5].results.getValue(PlayerId(12)).adjustment)
        // Kit de Paul (plus haut score de la dernière manche), déjà utilisé.
        assertEquals(listOf("Paul"), game.progress.kitHolders.map(::name))
        assertEquals(listOf("Paul"), game.usedKits.map(::name))
        assertEquals(SkyjoFinishState(at = 1_766_403_600_000, manual = true), game.finish)
        assertEquals(201, game.sourceGameId)
        assertEquals(List(5) { true } + listOf(false, false), game.records.map { it.inherited })
    }

    @Test
    fun `a Skyjo game in two rounds ends on a tie`() {
        val game = skyjo.getValue(203)
        // Fermetures ratées : Camille avec 0, qui ne double pas, puis Léa à égalité avec 4, doublé (−4 + 8).
        assertEquals(listOf("Camille 0, Léa -4, Sam 7", "Camille 4, Léa 4, Sam 27"), game.totals())
        assertEquals(listOf("1. Camille 4", "1. Léa 4", "3. Sam 27"), game.places())
        assertEquals(setOf("Camille", "Léa"), game.progress.winners.map(::name).toSet())
        assertTrue(game.progress.isOver)
    }

    @Test
    fun `saving the samples again loses nothing`() {
        listOf(papayooFile, revengeFile, skyjoFile, read("skull_king-v4.json")).forEach { file ->
            val again = BackupMapper.encode(
                players = file.players.map { Player(PlayerId(it.id), it.name, assertNotNull(it.icon)) },
                games = savedGames(
                    papayoo = file.papayoo.map { PapayooBackupMapper.toDomain(it, ::PlayerId) },
                    skyjo = file.skyjo.map { SkyjoBackupMapper.toDomain(it, ::PlayerId) },
                    skullKing = file.skullKing.map { SkullKingBackupMapper.toDomain(it, ::PlayerId) },
                ),
                exportedAt = file.exportedAt,
                series = file.series.mapIndexed { index, series ->
                    Series(
                        index + 1L,
                        PlayedGame(assertNotNull(GameType.fromCode(series.type))),
                        series.name,
                        series.games.toSet(),
                    )
                },
            )
            // Un ancien fichier est réécrit dans le format actuel, avec le même contenu.
            assertEquals(file.copy(version = BackupFile.CURRENT_VERSION), BackupMapper.decode(again))
        }
    }

    private val counterFile = read("counter-v3.json")
    private val counters = BackupMapper.counters(counterFile)
    private val counterGames =
        counterFile.counterGames.associate { it.id to CounterBackupMapper.toDomain(it, counters, ::PlayerId) }

    private fun CounterSavedGame.places() = progress.ranking.map { "${it.place}. ${name(it.player)} ${it.total}" }

    @Test
    fun `the counters keep their name, their order and their end`() {
        assertEquals(
            listOf(
                Counter(31, "Belote", "four_leaf_clover", ScoreOrder.HIGHEST_WINS, CounterEnd.Target(300)),
                Counter(32, "Golf", "icon_removed_since", ScoreOrder.LOWEST_WINS, CounterEnd.RoundCount(3)),
                Counter(33, "Tarot", "crown", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual),
            ),
            counters.values.toList(),
        )
        assertEquals(
            listOf(
                BackupSeries("counter", "Vacances", listOf(401, 402), counter = 31),
                BackupSeries("counter", "Vacances", listOf(403), counter = 32),
            ),
            counterFile.series,
        )
    }

    @Test
    fun `a counter game whose end changed, stopped at its new score`() {
        val game = counterGames.getValue(401)
        assertEquals(
            listOf(
                "Camille 100, Paul 80, Julie -20",
                "Camille 220, Paul 230, Julie -20",
                // Camille aurait dépassé 300, mais la fin est à 500 depuis la manche 2 : Paul l'atteint.
                "Camille 310, Paul 510, Julie 20",
            ),
            game.progress.rounds.map { line(it.totalsAfter) },
        )
        assertEquals(listOf("1. Paul 510", "2. Camille 310", "3. Julie 20"), game.places())
        assertEquals(CounterEnd.Target(500), game.progress.setup.end)
        assertEquals(CounterFinishState(at = 1_798_613_600_000, manual = false), game.finish)
    }

    @Test
    fun `a copied counter game stopped by hand on a tie, and one in progress where the lowest wins`() {
        val copy = counterGames.getValue(402)
        assertEquals(listOf("1. Camille 230", "1. Paul 230", "3. Julie -15"), copy.places())
        assertEquals(401, copy.sourceGameId)
        assertEquals(listOf(true, true, false), copy.records.map { it.inherited })
        assertEquals(CounterFinishState(at = 1_798_623_600_000, manual = true), copy.finish)

        val golf = counterGames.getValue(403)
        assertEquals(listOf("1. Léa -4", "2. Sam 7"), golf.places())
        assertEquals(null, golf.finish)
    }
}
