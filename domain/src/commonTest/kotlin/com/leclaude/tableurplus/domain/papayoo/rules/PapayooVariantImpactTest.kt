package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.fixtures.ALL_PAPAYOO_VARIANTS
import com.leclaude.tableurplus.domain.papayoo.fixtures.FOUR_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.askedBy
import com.leclaude.tableurplus.domain.papayoo.fixtures.randomPapayooPlayers
import com.leclaude.tableurplus.domain.papayoo.fixtures.randomPapayooRound
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Contrôle d'impact entre variantes, sur des parties tirées au hasard, toujours les mêmes (docs/AJOUTER.md, « Une
 * variante »). Une nouvelle variante s'ajoute à [ALL_PAPAYOO_VARIANTS], à [PapayooReferenceScores] et à [alone].
 * Oubliée, elle fait échouer [every_variant_is_checked].
 */
class PapayooVariantImpactTest {

    /** Partie au hasard, avec des changements de joueurs et de variantes, dont la cible est souvent atteinte pile. */
    private fun randomGame(random: Random, variants: PapayooVariants): PapayooSavedGame {
        val seats = randomPapayooPlayers(random)
        val setup = PapayooGameSetup(seats, variants)
        var game = PapayooSavedGame(1, 0, setup, emptyList(), TARGET, finish = null)
        repeat(random.nextInt(2, 9)) { played ->
            if (played > 0 && random.nextInt(4) == 0) game = game.copy(changes = game.changes + change(random, game))
            val next = game.progress.nextRound
            val input = randomPapayooRound(random, next.players).askedBy(next.variants)
            // Totaux de cette manche avant le Score exact : aucune cible n'est aussi haute.
            val reached = game.copy(records = game.records + PapayooRoundRecord(input, OUT_OF_REACH)).progress.totals
            val target = reached.values.filter { it > 0 && random.nextBoolean() }.randomOrNull(random) ?: TARGET
            game = game.copy(records = game.records + PapayooRoundRecord(input, target))
        }
        return game
    }

    private fun change(random: Random, game: PapayooSavedGame): PapayooSetupChange {
        val now = game.progress.setup
        val players = if (random.nextBoolean()) randomPapayooPlayers(random) else now.players
        val variants = if (random.nextBoolean()) ALL_PAPAYOO_VARIANTS.random(random) else now.variants
        return PapayooSetupChange(
            beforeRound = game.records.size + 1,
            setup = PapayooGameSetup(players, variants),
            arrivals = (players - now.players.toSet()).associateWith { random.nextInt(200) },
        )
    }

    @Test
    fun every_combination_gives_the_scores_written_in_the_rules() {
        val seen = mutableListOf<PapayooProgressRound>()
        ALL_PAPAYOO_VARIANTS.forEachIndexed { index, variants ->
            repeat(GAMES) { seed ->
                val game = randomGame(Random(index * GAMES + seed), variants)
                val reference = PapayooReferenceScores(game.setup)
                game.progress.rounds.forEach { round ->
                    val where = "$variants, partie $seed, manche ${round.number}"
                    game.progress.changeBefore(round.number)?.let(reference::change)
                    assertEquals(reference.nextPasses(), round.rules.passes.map { it.from to it.to }.toSet(), where)
                    val halved = reference.play(round.record.input, round.record.target)
                    assertEquals(reference.totals, round.totalsAfter, where)
                    assertEquals(halved, round.halved, where)
                }
                val waiting = game.progress.nextRound.revenges.associate { (it.avenger to it.culprit) to it.papayoos }
                assertEquals(reference.owed, waiting, "$variants, partie $seed")
                seen += game.progress.rounds
            }
        }
        // Les parties tirées contiennent bien ce que chaque variante déclenche.
        assertTrue(seen.count { it.score.grandSlam != null } > MANY, "Grand Chelem")
        assertTrue(seen.count { round -> round.score.players.values.any { it.payooOneBonus != 0 } } > MANY, "Payoo 1")
        assertTrue(seen.count { round -> round.score.players.values.any { it.bet is PapayooBetOutcome.Won } } > MANY)
        assertTrue(seen.count { it.halved.isNotEmpty() } > MANY, "Score exact")
        assertTrue(seen.count { (it.score.revenge?.revenge?.papayoos ?: 0) > 1 } > 0, "Plusieurs Papayoos vengés")
    }

    /** Chaque variante, activée seule ou ajoutée à d'autres. */
    private val alone: Map<PapayooVariant, (PapayooVariants) -> PapayooVariants> = mapOf(
        PapayooVariant.GRAND_SLAM to { it.copy(grandSlam = true) },
        PapayooVariant.PAYOO_ONE to { it.copy(payooOneBonus = true) },
        PapayooVariant.BET to { it.copy(bet = PapayooBetVariant(PapayooBetPenalty.Fixed(20))) },
        PapayooVariant.ROTATION to { it.copy(passRotation = PapayooPassRotation.Progressive) },
        PapayooVariant.EXACT_SCORE to { it.copy(exactScore = true) },
        PapayooVariant.REVENGE to { it.copy(revenge = PapayooRevengeVariant()) },
    )

    /**
     * Paires dont l'effet commun n'est pas la somme des deux effets : l'ordre y compte. Chacune a une règle dans
     * docs/REGLES.md et un exemple chiffré dans [PapayooVariantCombinationsTest] ou [PapayooRevengeTest].
     */
    private val linked = setOf(
        PapayooVariant.GRAND_SLAM to PapayooVariant.EXACT_SCORE,
        PapayooVariant.PAYOO_ONE to PapayooVariant.EXACT_SCORE,
        PapayooVariant.BET to PapayooVariant.EXACT_SCORE,
        PapayooVariant.EXACT_SCORE to PapayooVariant.REVENGE,
    )

    private fun totals(rounds: List<PapayooRoundInput>, variants: PapayooVariants, target: Int): Map<PlayerId, Int> =
        PapayooGameEngine.progress(
            PapayooGameSetup(FOUR_PLAYERS, variants),
            rounds.map { PapayooRoundRecord(it.askedBy(variants), target) },
            currentTarget = target,
        ).totals

    private fun changesTheTotals(random: Random, change: (PapayooVariants) -> PapayooVariants): Boolean {
        val rounds = List(2) { randomPapayooRound(random, FOUR_PLAYERS) }
        val none = PapayooVariants.NONE
        val target = totals(rounds, none, OUT_OF_REACH).values.filter { it > 0 }.randomOrNull(random) ?: TARGET
        return totals(rounds, none, target) != totals(rounds, change(none), target)
    }

    @Test
    fun every_variant_is_checked() {
        assertEquals(PapayooVariant.entries, alone.keys.sorted(), "Variantes activées seules")
        alone.forEach { (variant, change) ->
            val active = PapayooVariant.active(change(PapayooVariants.NONE))
            assertEquals(listOf(variant), active, "Réglage de $variant")
        }
        val combined = ALL_PAPAYOO_VARIANTS.flatMap(PapayooVariant::active).toSet()
        assertEquals(PapayooVariant.entries.toSet(), combined, "ALL_PAPAYOO_VARIANTS")
        // Les manches au hasard la déclenchent : sinon, une règle absente du calcul de référence ne se verrait pas.
        // L'Écart tournant change les cartes données, jamais les scores.
        (alone - PapayooVariant.ROTATION).forEach { (variant, change) ->
            val changesScores = (0 until PAIR_TRIES).any { changesTheTotals(Random(it), change) }
            assertTrue(changesScores, "$variant sans effet : la déclencher dans randomPapayooRound")
        }
    }

    /** Vrai si, sur ces deux manches, [first] et [second] ensemble ne font pas la somme de leurs effets. */
    private fun changeEachOther(
        random: Random,
        first: (PapayooVariants) -> PapayooVariants,
        second: (PapayooVariants) -> PapayooVariants,
    ): Boolean {
        val rounds = List(2) { randomPapayooRound(random, FOUR_PLAYERS) }

        fun totals(variants: PapayooVariants, target: Int) = totals(rounds, variants, target)
        val none = PapayooVariants.NONE
        val both = second(first(none))
        val aimed = listOf(none, first(none), second(none), both).random(random)
        val target = totals(aimed, OUT_OF_REACH).values.filter { it > 0 }.randomOrNull(random) ?: TARGET
        val base = totals(none, target)
        val withFirst = totals(first(none), target)
        val withSecond = totals(second(none), target)
        val withBoth = totals(both, target)
        return FOUR_PLAYERS.any { player ->
            withBoth.getValue(player) - withFirst.getValue(player) !=
                withSecond.getValue(player) - base.getValue(player)
        }
    }

    @Test
    fun only_the_declared_pairs_of_variants_change_each_other() {
        val variants = alone.keys.toList()
        val pairs = variants.flatMapIndexed { index, first -> variants.drop(index + 1).map { first to it } }
        val found = pairs.filter { (first, second) ->
            (0 until PAIR_TRIES).any { seed ->
                changeEachOther(Random(seed), alone.getValue(first), alone.getValue(second))
            }
        }
        assertEquals(linked, found.toSet())
    }

    /** Variantes modifiées avant la prochaine manche et paris saisis, puis dernière manche supprimée. */
    @Test
    fun no_combination_blocks_the_round_replayed_after_a_deletion() {
        var kept = 0
        ALL_PAPAYOO_VARIANTS.forEachIndexed { index, variants ->
            repeat(GAMES) { seed ->
                val random = Random(index * GAMES + seed)
                val game = randomGame(random, variants)
                val edited = game.copy(changes = game.changes + change(random, game))
                val bets = randomPapayooRound(random, edited.progress.nextRound.players)
                    .askedBy(edited.progress.nextRound.variants).bets
                val base = PapayooGameEditing.base(edited.copy(draft = edited.draft.copy(bets = bets)))
                val deleted = base.copy(records = base.records.dropLast(1))
                val draft = PapayooGameEditing.playableDraft(deleted)
                val next = deleted.progress.nextRound
                val replayed = randomPapayooRound(random, next.players).askedBy(next.variants).copy(bets = draft.bets)
                val errors = PapayooRoundScorer.validate(replayed, next.players, next.variants)
                assertEquals(emptyList(), errors, "$variants, partie $seed")
                if (draft.bets.isNotEmpty()) kept++
            }
        }
        assertTrue(kept > MANY, "Paris gardés : $kept")
    }

    private companion object {
        const val TARGET = 350
        const val OUT_OF_REACH = 1_000_000

        /** Parties par combinaison, et essais par paire. */
        const val GAMES = 12
        const val PAIR_TRIES = 2_000
        const val MANY = 200
    }
}
