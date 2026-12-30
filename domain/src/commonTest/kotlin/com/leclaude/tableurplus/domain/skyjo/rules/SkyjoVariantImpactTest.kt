package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.fixtures.COUNTED_SKYJO_VARIANTS
import com.leclaude.tableurplus.domain.skyjo.fixtures.SKYJO_ENDS
import com.leclaude.tableurplus.domain.skyjo.fixtures.randomSkyjoPlayers
import com.leclaude.tableurplus.domain.skyjo.fixtures.randomSkyjoRound
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoAdjustment
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoClosing
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Contrôle d'impact entre variantes, sur des parties tirées au hasard, toujours les mêmes (docs/AJOUTER.md, « Une
 * variante »). Une nouvelle variante comptée s'ajoute à [COUNTED_SKYJO_VARIANTS], à [SkyjoReferenceScores] et à
 * [counted] ; une variante seulement rappelée, à [reminded]. Oubliée, elle fait échouer [everyVariantIsChecked].
 */
class SkyjoVariantImpactTest {

    private fun withRound(random: Random, game: SkyjoSavedGame): SkyjoSavedGame {
        val next = game.progress.nextRound
        val totals = next.players.associateWith(game.progress.totals::getValue)
        val input = randomSkyjoRound(random, totals, next.settings.pointLimit)
        return game.copy(records = game.records + SkyjoRoundRecord(input))
    }

    /** Modification au hasard, comme sur l'écran « Modifier la partie » ; sans effet si elle serait refusée. */
    private fun edited(random: Random, game: SkyjoSavedGame): SkyjoSavedGame {
        val now = game.progress.setup
        val players = if (random.nextBoolean()) randomSkyjoPlayers(random) else now.players
        val edit = SkyjoGameEdit(
            players = players,
            settings = SkyjoGameSettings(SKYJO_ENDS.random(random), COUNTED_SKYJO_VARIANTS.random(random)),
            arrivals = (players - now.players.toSet()).associateWith { random.nextInt(90) },
        )
        if (SkyjoGameEditing.validate(edit, game).isNotEmpty()) return game
        return game.copy(changes = game.changes + listOfNotNull(SkyjoGameEditing.change(edit, game)))
    }

    /** Partie au hasard, finie ou non, modifiée en route ; une modification peut la reprendre quand elle se termine. */
    private fun randomGame(random: Random, settings: SkyjoGameSettings): SkyjoSavedGame {
        val setup = SkyjoGameSetup(randomSkyjoPlayers(random), settings)
        var game = SkyjoSavedGame(1, 0, setup, emptyList(), finish = null)
        val rounds = random.nextInt(1, 13)
        while (!game.progress.isOver && game.records.size < rounds) {
            game = withRound(random, game)
            if (random.nextInt(4) == 0) game = edited(random, game)
        }
        return game
    }

    private fun assertFollowsTheRules(game: SkyjoSavedGame, where: String) {
        val reference = SkyjoReferenceScores(game.setup)
        game.progress.rounds.forEach { round ->
            game.progress.changeBefore(round.number)?.let(reference::change)
            val scores = reference.play(round.record.input)
            assertEquals(scores, round.results.mapValues { it.value.score }, "$where, manche ${round.number}")
            assertEquals(reference.totals, round.totalsAfter, "$where, manche ${round.number}")
        }
        game.progress.changeBefore(game.records.size + 1)?.let(reference::change)
        assertEquals(reference.totals, game.progress.totals, where)
        assertEquals(reference.out, game.progress.eliminations, where)
        assertEquals(reference.isOver, game.progress.isOver, where)
        assertEquals(reference.kitHolders, game.progress.kitHolders, where)
    }

    /** Une partie par combinaison, fin de partie et graine. */
    private fun forEachGame(check: (game: SkyjoSavedGame, random: Random, where: String) -> Unit) =
        COUNTED_SKYJO_VARIANTS.forEachIndexed { index, variants ->
            SKYJO_ENDS.forEach { end ->
                repeat(GAMES) { seed ->
                    val random = Random(index * GAMES + seed)
                    check(randomGame(random, SkyjoGameSettings(end, variants)), random, "$variants, $end, partie $seed")
                }
            }
        }

    @Test
    fun everyCombinationGivesTheScoresWrittenInTheRules() {
        val seen = mutableListOf<SkyjoProgressRound>()
        var kits = 0
        forEachGame { game, _, where ->
            assertFollowsTheRules(game, where)
            seen += game.progress.rounds
            kits += game.progress.kitHolders.size
        }
        // Les parties tirées contiennent bien ce que chaque variante déclenche.
        val results = seen.flatMap { it.results.values }
        assertTrue(results.count { it.closing == SkyjoClosing.SUCCESS && it.score != it.cards } > MANY, "Coup double")
        assertTrue(results.count { it.adjustment == SkyjoAdjustment.RESCUE } > MANY, "Sauvetage")
        assertTrue(results.count { it.adjustment == SkyjoAdjustment.MILESTONE } > MANY, "Paliers")
        assertTrue(results.count { it.eliminated } > MANY, "Survie")
        assertTrue(kits > MANY, "Kits : $kits")
    }

    /** Partie modifiée avant la prochaine manche, puis dernière manche corrigée ou supprimée. */
    @Test
    fun noCombinationLeavesAPlayerBeyondTheLimitAfterACorrection() {
        var corrected = 0
        forEachGame { played, random, where ->
            val game = played.copy(changes = played.changes.filter { it.beforeRound <= played.records.size })
            if (game.progress.isOver) return@forEachGame
            val changed = edited(random, game)
            val before = game.copy(records = game.records.dropLast(1))
            assertFollowsTheRules(before, "$where, dernière manche supprimée")
            val fixed = changed.copy(records = withRound(random, before).records)
            assertFollowsTheRules(fixed, "$where, dernière manche corrigée")
            val limit = fixed.progress.nextRound.settings.pointLimit
            if (!fixed.progress.isOver && limit != null) {
                val highest = fixed.progress.nextRound.players.maxOf(fixed.progress.totals::getValue)
                assertTrue(highest <= limit, "$where : $highest pour une limite de $limit")
                corrected++
            }
        }
        assertTrue(corrected > MANY, "Corrections : $corrected")
    }

    /** Chaque variante comptée par l'appli, activée seule ou ajoutée à d'autres. */
    private val counted: Map<SkyjoVariant, (SkyjoVariants) -> SkyjoVariants> = mapOf(
        SkyjoVariant.CLOSING_BONUS to { it.copy(closingBonus = true) },
        SkyjoVariant.RESCUE to { it.copy(rescue = true) },
        SkyjoVariant.MILESTONES to { it.copy(milestoneBonus = -10) },
        SkyjoVariant.SURVIVAL to { it.copy(survival = true) },
        SkyjoVariant.RESCUE_KIT to { it.copy(rescueKit = true) },
    )

    /**
     * Paires dont l'effet commun n'est pas la somme des deux effets : l'ordre y compte. Chacune a une règle dans
     * docs/REGLES.md et un exemple chiffré dans [SkyjoVariantCombinationsTest] ou [SkyjoRoundScorerTest].
     */
    private val linked = setOf(
        SkyjoVariant.CLOSING_BONUS to SkyjoVariant.RESCUE,
        SkyjoVariant.CLOSING_BONUS to SkyjoVariant.MILESTONES,
        SkyjoVariant.CLOSING_BONUS to SkyjoVariant.SURVIVAL,
        SkyjoVariant.SURVIVAL to SkyjoVariant.RESCUE_KIT,
    )

    /** Résultat d'une manche : score, total, élimination et kit de chaque joueur. */
    private fun outcome(random: Random, variants: SkyjoVariants): List<Int> {
        val totals = listOf(A, B, C, D).associateWith { random.nextInt(0, 100) }
        val input = randomSkyjoRound(random, totals, limit = 100)
        val scorer = SkyjoRoundScorer(SkyjoGameSettings(variants = variants))
        val results = scorer.score(totals, input)
        val kits = scorer.kitHolders(results)
        return results.flatMap { (player: PlayerId, result) ->
            listOf(result.score, result.totalAfter, if (result.eliminated) 1 else 0, if (player in kits) 1 else 0)
        }
    }

    @Test
    fun onlyTheDeclaredPairsOfVariantsChangeEachOther() {
        val variants = counted.keys.toList()
        val pairs = variants.flatMapIndexed { index, first -> variants.drop(index + 1).map { first to it } }
        val found = pairs.filter { (first, second) ->
            val withFirst = counted.getValue(first)(SkyjoVariants())
            val withSecond = counted.getValue(second)(SkyjoVariants())
            val withBoth = counted.getValue(second)(withFirst)
            (0 until PAIR_TRIES).any { seed ->
                val base = outcome(Random(seed), SkyjoVariants())
                val one = outcome(Random(seed), withFirst)
                val other = outcome(Random(seed), withSecond)
                val both = outcome(Random(seed), withBoth)
                base.indices.any { both[it] - one[it] != other[it] - base[it] }
            }
        }
        assertEquals(linked, found.toSet())
    }

    /** Chaque variante seulement rappelée aux joueurs. */
    private val reminded: Map<SkyjoVariant, (SkyjoVariants) -> SkyjoVariants> = mapOf(
        SkyjoVariant.IDENTICAL_ROW to { it.copy(identicalRow = true) },
        SkyjoVariant.STRAIGHT to { it.copy(straight = true) },
        SkyjoVariant.GAMBLER to { it.copy(gambler = true) },
        SkyjoVariant.DOUBLE_DISCARD to { it.copy(doubleDiscard = true) },
        SkyjoVariant.ME_FIRST to { it.copy(meFirst = true) },
    )

    private fun active(variants: SkyjoVariants) = SkyjoVariant.active(SkyjoGameSettings(variants = variants))

    @Test
    fun everyVariantIsChecked() {
        val checked = counted.toList() + reminded.toList()
        assertEquals(SkyjoVariant.entries, checked.map { it.first }.sorted(), "Variantes comptées ou rappelées")
        checked.forEach { (variant, change) ->
            assertEquals(listOf(variant), active(change(SkyjoVariants())), "Réglage de $variant")
        }
        assertEquals(counted.keys, COUNTED_SKYJO_VARIANTS.flatMap(::active).toSet(), "COUNTED_SKYJO_VARIANTS")
        // Les manches au hasard la déclenchent : sinon, une règle absente du calcul de référence ne se verrait pas.
        counted.forEach { (variant, change) ->
            val changesScores = (0 until PAIR_TRIES).any { seed ->
                outcome(Random(seed), SkyjoVariants()) != outcome(Random(seed), change(SkyjoVariants()))
            }
            assertTrue(changesScores, "$variant sans effet : la déclencher dans randomSkyjoRound")
        }
    }

    @Test
    fun aReminderNeverChangesTheScores() = COUNTED_SKYJO_VARIANTS.forEachIndexed { index, variants ->
        val lastTurn: (SkyjoVariants) -> SkyjoVariants = { it.copy(gambler = true, gamblerOnLastTurn = true) }
        (reminded.values + lastTurn).forEach { remind ->
            val game = randomGame(Random(index), SkyjoGameSettings(variants = variants))
            val setup = game.setup.copy(settings = SkyjoGameSettings(variants = remind(variants)))
            val same = SkyjoGameEngine.progress(setup, game.records, game.changes)
            assertEquals(game.progress.rounds.map { it.results }, same.rounds.map { it.results }, "$setup")
            assertEquals(game.progress.kitHolders, same.kitHolders, "$setup")
            assertEquals(game.progress.isOver, same.isOver, "$setup")
        }
    }

    private companion object {
        /** Parties par combinaison et fin de partie, et essais par paire. */
        const val GAMES = 12
        const val PAIR_TRIES = 4_000
        const val MANY = 200
    }
}
