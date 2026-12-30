package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.skullking.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.skullking.fixtures.JULIE
import com.leclaude.tableurplus.domain.skullking.fixtures.PAUL
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_VARIANTS
import com.leclaude.tableurplus.domain.skullking.fixtures.line
import com.leclaude.tableurplus.domain.skullking.fixtures.randomSkullKingPlayers
import com.leclaude.tableurplus.domain.skullking.fixtures.randomSkullKingRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Chaque combinaison de variantes comparée au calcul de référence ([SkullKingReferenceScores]). */
class SkullKingVariantImpactTest {

    @Test
    fun everyCombinationFollowsTheRules() {
        val used = SkullKingVariant.entries.associateWith { 0 }.toMutableMap()
        SKULL_KING_VARIANTS.forEachIndexed { index, chosen ->
            (2..8).forEach { count ->
                val random = Random(index * 10 + count)
                val players = randomSkullKingPlayers(random, count)
                val variants = chosen.forPlayers(count)
                val reference = SkullKingReferenceScores(variants, count)
                val setup = SkullKingGameSetup(players, players.random(random), variants)
                val totals = players.associateWith { 0 }.toMutableMap()
                val records = mutableListOf<SkullKingRoundRecord>()
                repeat(TRIES) {
                    if (records.size == 11) return@repeat
                    val cards = reference.cards(records.size + 1)
                    val input = randomSkullKingRound(random, players, cards)
                    val accepted = reference.accepts(input, cards)
                    val errors = SkullKingRoundScorer.validate(input, setup, cards)
                    assertEquals(
                        accepted,
                        errors.isEmpty(),
                        "$variants, $count joueurs, $cards cartes : $input, $errors",
                    )
                    if (!accepted) return@repeat
                    if (!SkullKingReferenceScores(SkullKingVariants(), count).accepts(input, cards)) {
                        SkullKingVariant.active(variants).forEach { used[it] = used.getValue(it) + 1 }
                    }
                    reference.scores(input, cards).forEach { (player, score) ->
                        totals[player] = totals.getValue(player) + score
                    }
                    records += SkullKingRoundRecord(cards, input)
                }
                val game = SkullKingGameEngine.progress(setup, records, roundCount = 11)
                assertEquals<Map<*, *>>(totals, game.totals, "$variants, $count joueurs")
            }
        }
        // Les manches tirées contiennent bien ce que les variantes permettent.
        used.forEach { (variant, count) -> assertTrue(count > MANY, "$variant : $count") }
    }

    /** Chaque variante, activée seule ou ajoutée à d'autres. */
    private val alone: Map<SkullKingVariant, (SkullKingVariants) -> SkullKingVariants> = mapOf(
        SkullKingVariant.KEPT_BONUS to { it.copy(keptBonus = true) },
        SkullKingVariant.KRAKEN to { it.copy(kraken = true) },
        SkullKingVariant.WHITE_WHALE to { it.copy(whiteWhale = true) },
        SkullKingVariant.LOOT to { it.copy(loot = true) },
    )

    @Test
    fun everyVariantIsChecked() {
        assertEquals(SkullKingVariant.entries, alone.keys.toList())
        alone.forEach { (variant, activate) ->
            assertEquals(listOf(variant), SkullKingVariant.active(activate(SkullKingVariants())))
        }
        assertEquals(16, SKULL_KING_VARIANTS.distinct().size)
    }

    /**
     * Ce qu'une variante peut changer : le plus grand bonus d'une mise réussie, ratée ou à zéro, et le nombre de plis
     * qui peuvent se perdre.
     */
    private fun effects(variants: SkullKingVariants): List<Int> {
        val setup = SkullKingGameSetup(listOf(CAMILLE, PAUL, JULIE), CAMILLE, variants)
        return listOf(line(2, 2), line(2, 1), line(2, 0), line(0, 0), line(0, 1)).map {
            SkullKingRoundScorer.bonusRange(it, variants).max
        } + SkullKingRoundScorer.lostTrickVariants(setup).size
    }

    /** Aucune paire liée : le Butin ne s'ajoute jamais à une mise ratée, même avec les bonus gardés. */
    @Test
    fun noVariantChangesTheEffectOfAnother() {
        val base = effects(SkullKingVariants())
        alone.values.forEach { first ->
            alone.values.filter { it != first }.forEach { second ->
                val one = effects(first(SkullKingVariants()))
                val other = effects(second(SkullKingVariants()))
                val both = effects(second(first(SkullKingVariants())))
                assertEquals(base.indices.map { one[it] + other[it] - base[it] }, both)
            }
        }
    }

    private companion object {
        const val TRIES = 1_500
        const val MANY = 100
    }
}
