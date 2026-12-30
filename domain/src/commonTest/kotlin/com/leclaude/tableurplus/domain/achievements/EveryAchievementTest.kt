package com.leclaude.tableurplus.domain.achievements

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.papayoo.fixtures.FIVE_PLAYERS
import com.leclaude.tableurplus.domain.papayoo.fixtures.PAUL
import com.leclaude.tableurplus.domain.papayoo.fixtures.round5
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.domain.skyjo.rules.B
import com.leclaude.tableurplus.domain.skyjo.rules.C
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.round
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Chaque succès s'obtient vraiment, et dans son jeu. Un succès ajouté dont la condition n'est jamais calculée, ou
 * rattaché au mauvais jeu, échoue ici : ajouter une partie d'exemple où Camille l'obtient.
 */
class EveryAchievementTest {

    private val me = CAMILLE

    private fun skyjo(vararg rounds: SkyjoRoundRecord, at: Long = 1, variants: SkyjoVariants = SkyjoVariants()) =
        SavedGame.Skyjo(
            SkyjoSavedGame(
                id = at,
                createdAt = at,
                setup = SkyjoGameSetup(listOf(me, B, C), SkyjoGameSettings(variants = variants)),
                records = rounds.toList(),
                finish = SkyjoFinishState(at, manual = true),
            ),
        )

    private fun papayoo(
        vararg rounds: PapayooRoundInput,
        at: Long = 1,
        variants: PapayooVariants = PapayooVariants.NONE,
    ) = SavedGame.Papayoo(
        PapayooSavedGame(
            id = at,
            createdAt = at,
            setup = PapayooGameSetup(FIVE_PLAYERS, variants),
            records = rounds.map { PapayooRoundRecord(it, TARGET) },
            target = TARGET,
            finish = PapayooFinishState(at, manual = true),
        ),
    )

    private fun counter(vararg rounds: Map<PlayerId, Int>, at: Long = 1) = SavedGame.Counter(
        CounterSavedGame(
            id = at,
            createdAt = at,
            counter = Counter(1, "Belote", "fox", ScoreOrder.HIGHEST_WINS, CounterEnd.Manual),
            players = listOf(me, B, C),
            end = CounterEnd.Manual,
            records = rounds.map { CounterRoundRecord(it) },
            finish = CounterFinishState(at, manual = true),
        ),
    )

    /** Camille joue [mine], une ligne par manche ; B remporte les autres plis. */
    private fun skullKing(vararg mine: SkullKingPlayerRound, at: Long = 1) = SavedGame.SkullKing(
        SkullKingSavedGame(
            id = at,
            createdAt = at,
            setup = SkullKingGameSetup(listOf(me, B, C), firstDealer = me),
            records = mine.mapIndexed { index, line ->
                val cards = index + 1
                val rest = cards - line.tricks
                val others = mapOf(B to SkullKingPlayerRound(rest, rest), C to SkullKingPlayerRound(1, 0))
                SkullKingRoundRecord(cards, SkullKingRoundInput(others + (me to line)))
            },
            finish = SkullKingFinishState(at, manual = true),
        ),
    )

    /** Parties où Camille obtient tous les succès propres au jeu. Sans `else`, pour ne pas en oublier un. */
    private fun examples(type: GameType): List<SavedGame> = when (type) {
        GameType.PAPAYOO -> {
            val even = round5(50, 50, 50, 50, 50)
            val nothing = round5(0, 100, 50, 50, 50)
            val received = even.copy(papayooGiver = PAUL, papayooHolder = me)
            val returned = even.copy(papayooGiver = me, papayooHolder = PAUL)
            val bet = round5(20, 80, 50, 50, 50, bets = mapOf(me to 20))
            listOf(
                papayoo(round5(250, 0, 0, 0, 0)),
                papayoo(nothing, nothing, nothing),
                papayoo(received, received, received),
                papayoo(bet, variants = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.Fixed()))),
                papayoo(received, received, returned, variants = PapayooVariants(revenge = PapayooRevengeVariant())),
            )
        }

        GameType.SKYJO -> {
            val closed = round(me to 5, B to 20, C to 30)
            listOf(
                skyjo(round(B to 5, me to -1, C to 30)),
                skyjo(closed, closed),
                skyjo(round(me to 20, B to 4, C to 30)),
                skyjo(round(B to 4, me to 100, C to 30), variants = SkyjoVariants(rescue = true)),
            )
        }

        // Aucun succès propre, mais une partie pour le sens du score.
        GameType.COUNTER -> listOf(counter(mapOf(me to 10, B to 30, C to 20)))

        GameType.SKULL_KING -> {
            // Huit mises à zéro réussies, un gros bonus, puis 100 points perdus.
            val zeros = Array(8) { SkullKingPlayerRound(bid = 0, tricks = 0) }
            listOf(skullKing(*zeros, SkullKingPlayerRound(3, 3, bonus = 60), SkullKingPlayerRound(0, 1)))
        }
    }

    @Test
    fun everyAchievementOfAGameIsEarnedInThatGame() = GameType.entries.forEach { type ->
        val earned = examples(type).flatMap { GameCourse.ownAchievements(me, it) }.toSet()
        assertEquals(Achievement.entries.filter { it.game == type }.toSet(), earned, "$type")
    }

    /** Sans quoi séries, statistiques et succès communs contrediraient le classement du jeu (ADR 0015). */
    @Test
    fun theScoreOrderOfAGameMatchesItsRanking() = GameType.entries.flatMap(::examples).forEach { game ->
        val totals = GameCourse.of(game).totals
        val best = totals.values.minWithOrNull(game.scoreOrder.bestFirst())
        assertEquals(totals.filterValues { it == best }.keys, game.places.filterValues { it == 1 }.keys, "$game")
    }

    /** Dix parties : dernière, gagnée d'un point, gagnée à un autre jeu, remontée, chute, puis des victoires. */
    private val career: List<SavedGame> = run {
        val won = round(B to 10, me to 1, C to 30)
        val last = round(B to 10, me to 40, C to 30)
        val back = round(B to 60, me to 0, C to 60)
        listOf(
            skyjo(last, at = 1),
            skyjo(round(me to 1, B to 2, C to 30), at = 2),
            papayoo(round5(10, 60, 60, 60, 60), at = 3),
            skyjo(last, last, back, back, at = 4),
            papayoo(round5(10, 60, 60, 60, 60), round5(250, 0, 0, 0, 0), at = 5),
        ) + (6L..10L).map { skyjo(won, at = it) }
    }

    @Test
    fun everyCommonAchievementCanBeEarned() {
        val unlocked = PlayerAchievements.of(me, career).unlocks.map { it.achievement }.toSet()
        val common = Achievement.entries.filter { it.game == null }.toSet()
        assertEquals(common, unlocked.filter { it.game == null }.toSet())
    }

    private companion object {
        const val TARGET = 2000
    }
}
