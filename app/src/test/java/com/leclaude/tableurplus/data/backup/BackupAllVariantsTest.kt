package com.leclaude.tableurplus.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.backup.BackupRepository
import com.leclaude.tableurplus.domain.backup.ImportMode
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.PlayerRepository
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameEdit
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.testing.FreshAppRule
import com.leclaude.tableurplus.testing.oneSettingAtATime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * Chaque variante de chaque jeu, activée seule dans la vraie base, au départ d'une partie puis en cours de partie :
 * elle y est relue, et revient aussi d'une sauvegarde. Une variante oubliée dans la base ou dans le fichier échoue ici.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class BackupAllVariantsTest {

    @get:Rule
    val freshApp = FreshAppRule()

    /** Variantes des parties d'un jeu : choisies au départ, ou par un changement en cours de partie. */
    private data class Kept(val atStart: Set<Any>, val changed: Set<Any>)

    private val papayooVariants = oneSettingAtATime(
        PapayooVariants.NONE,
        mapOf(
            "bet" to listOf(
                PapayooBetVariant(PapayooBetPenalty.EqualToBet),
                PapayooBetVariant(PapayooBetPenalty.Fixed(points = 35)),
            ),
            "passRotation" to listOf(
                PapayooPassRotation.LeftRight(),
                PapayooPassRotation.LeftRight(withNoPassRound = true),
                PapayooPassRotation.Progressive,
            ),
            "revenge" to listOf(PapayooRevengeVariant(), PapayooRevengeVariant(points = 35)),
        ),
    )

    private val skyjoVariants = oneSettingAtATime(SkyjoVariants(), mapOf("milestoneBonus" to listOf(-15)))

    private suspend fun createPapayooGames(repository: PapayooRepository, seats: List<PlayerId>) =
        papayooVariants.forEach { variants ->
            repository.createGame(PapayooGameSetup(seats, variants), TARGET)
            val changed = repository.createGame(PapayooGameSetup(seats, PapayooVariants.NONE), TARGET)
            val edit = PapayooGameEdit(
                players = seats,
                variants = variants,
                nextDealer = seats.first(),
                dealerRotation = PapayooDealerRotation.CLOCKWISE,
                target = TARGET,
                arrivals = emptyMap(),
            )
            repository.editGame(changed, edit)
        }

    private suspend fun createSkyjoGames(repository: SkyjoRepository, seats: List<PlayerId>) =
        skyjoVariants.map { SkyjoGameSettings(variants = it) }.forEach { settings ->
            repository.createGame(SkyjoGameSetup(seats, settings))
            val changed = repository.createGame(SkyjoGameSetup(seats, SkyjoGameSettings()))
            repository.editGame(changed, SkyjoGameEdit(seats, settings))
        }

    /** Un compteur n'a pas de variante : ses réglages sont le sens du score et la fin. */
    private val counterEnds = ScoreOrder.entries.flatMap { order ->
        listOf(CounterEnd.Target(750), CounterEnd.RoundCount(12), CounterEnd.Manual).map { order to it }
    }

    private suspend fun createCounterGames(repository: CounterRepository, seats: List<PlayerId>) =
        ScoreOrder.entries.forEach { order ->
            val counter = Counter(0, "Compteur $order", "fox", order, CounterEnd.Target(20))
            val id = repository.createCounter(counter).getOrThrow()
            counterEnds.filter { it.first == order }.forEach { (_, end) ->
                repository.createGame(id, seats, end)
                val changed = repository.createGame(id, seats, CounterEnd.Target(20))
                repository.changeEnd(changed, end)
            }
        }

    private val skullKingVariants = oneSettingAtATime(
        SkullKingVariants(),
        mapOf(
            "keptBonus" to listOf(true),
            "kraken" to listOf(true),
            "whiteWhale" to listOf(true),
            "loot" to listOf(true),
        ),
    )

    private suspend fun createSkullKingGames(repository: SkullKingRepository, seats: List<PlayerId>) =
        skullKingVariants.forEach { repository.createGame(SkullKingGameSetup(seats, seats.first(), it)) }

    /** Variantes qu'une partie en cours peut recevoir : aucune au Skull King, dont les paramètres sont fixes. */
    private fun changesOf(type: GameType): Set<Any> = when (type) {
        GameType.PAPAYOO, GameType.SKYJO, GameType.COUNTER -> variantsOf(type)
        GameType.SKULL_KING -> emptySet()
    }

    /** Sans `else` : un nouveau jeu ne compile qu'avec ses variantes. */
    private fun variantsOf(type: GameType): Set<Any> = when (type) {
        GameType.PAPAYOO -> papayooVariants.toSet()
        GameType.SKYJO -> skyjoVariants.toSet()
        GameType.COUNTER -> counterEnds.toSet()
        GameType.SKULL_KING -> skullKingVariants.toSet()
    }

    private fun atStart(saved: SavedGame): Any = when (saved) {
        is SavedGame.Papayoo -> saved.game.setup.variants
        is SavedGame.Skyjo -> saved.game.setup.settings.variants
        is SavedGame.Counter -> saved.game.counter.order to saved.game.end
        is SavedGame.SkullKing -> saved.game.setup.variants
    }

    private fun changed(saved: SavedGame): Any? = when (saved) {
        is SavedGame.Papayoo -> saved.game.changes.singleOrNull()?.setup?.variants
        is SavedGame.Skyjo -> saved.game.changes.singleOrNull()?.setup?.settings?.variants
        is SavedGame.Counter -> saved.game.changes.singleOrNull()?.let { saved.game.counter.order to it.end }
        is SavedGame.SkullKing -> null
    }

    private fun kept(games: List<SavedGame>): Map<GameType, Kept> = games.groupBy { it.type }.mapValues { (_, all) ->
        val (withChange, without) = all.partition { changed(it) != null }
        Kept(without.map(::atStart).toSet(), withChange.mapNotNull(::changed).toSet())
    }

    @Test
    fun `every variant survives the database and a backup`() = runBlocking {
        val koin = GlobalContext.get()
        val players = koin.get<PlayerRepository>()
        val seats = listOf("Camille", "Paul", "Julie").map { players.addPlayer(it, "fox").getOrThrow().id }
        createPapayooGames(koin.get(), seats)
        createSkyjoGames(koin.get(), seats)
        createCounterGames(koin.get(), seats)
        createSkullKingGames(koin.get(), seats)
        val games = koin.get<AllGamesRepository>()
        val expected = GameType.entries.associateWith { Kept(variantsOf(it), changesOf(it)) }
        assertEquals(expected, kept(games.observeGames().first()), "Base")

        val backups = koin.get<BackupRepository>()
        backups.import(backups.check(backups.export()), ImportMode.REPLACE)
        assertEquals(expected, kept(games.observeGames().first()), "Sauvegarde")
    }

    private companion object {
        const val TARGET = 350
    }
}
