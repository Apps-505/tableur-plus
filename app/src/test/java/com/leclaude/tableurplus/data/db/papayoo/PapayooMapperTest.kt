package com.leclaude.tableurplus.data.db.papayoo

import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.GamePlayerEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PapayooMapperTest {

    private val game = GameEntity(
        id = 9,
        type = "papayoo",
        createdAt = 100,
        lastActivityAt = 150,
        finishedAt = 200,
        finishedManually = true,
        sourceGameId = 3,
    )
    private val settings = PapayooGameEntity(
        gameId = 9,
        target = 350,
        variants = PapayooVariantsMapper.toColumns(PapayooVariants.NONE),
        firstDealerId = 11,
        dealerRotation = "CLOCKWISE",
    )

    private fun round(number: Int, points: List<Int>, bet: Int? = null) = PapayooRoundWithScores(
        round = RoundEntity(id = number.toLong(), gameId = 9, number = number, inherited = number == 1),
        details = PapayooRoundEntity(
            roundId = number.toLong(),
            target = 350,
            papayooSuit = "HEARTS",
            papayooHolderId = 12,
            payooOneHolderId = null,
            papayooGiverId = 11,
        ),
        scores = points.mapIndexed { index, value ->
            PapayooScoreEntity(roundId = number.toLong(), playerId = 10L + index, trickPoints = value, bet = bet)
        },
    )

    @Test
    fun `players follow their seats and rounds their numbers`() {
        val details = PapayooGameWithDetails(
            game = game,
            settings = settings,
            players = listOf(GamePlayerEntity(9, 2, 12), GamePlayerEntity(9, 0, 10), GamePlayerEntity(9, 1, 11)),
            rounds = listOf(round(2, listOf(50, 100, 100)), round(1, listOf(150, 50, 50), bet = 50)),
        )
        val saved = PapayooMapper.toDomain(details)
        assertEquals(listOf(PlayerId(10), PlayerId(11), PlayerId(12)), saved.setup.players)
        assertEquals(listOf(true, false), saved.records.map { it.inherited })
        assertEquals(PapayooFinishState(at = 200, manual = true), saved.finish)
        assertEquals(PlayerId(11), saved.setup.firstDealer)
        assertEquals(3L, saved.sourceGameId)
        val first = saved.records.first().input
        assertEquals(PapayooSuit.HEARTS, first.papayooSuit)
        assertEquals(PlayerId(12), first.papayooHolder)
        assertEquals(PlayerId(11), first.papayooGiver)
        assertEquals(mapOf(PlayerId(10) to 50, PlayerId(11) to 50, PlayerId(12) to 50), first.bets)
    }

    @Test
    fun `a round converts back to entities`() {
        val record = PapayooMapper.toRecord(round(1, listOf(150, 50, 50), bet = 50))
        val entity = PapayooMapper.toRoundEntity(roundId = 1, record = record)
        assertEquals("HEARTS", entity.papayooSuit)
        assertEquals(12L, entity.papayooHolderId)
        assertEquals(11L, entity.papayooGiverId)
        assertEquals(true, record.inherited)
        assertEquals(listOf(150, 50, 50), PapayooMapper.toScoreEntities(1, record.input).map { it.trickPoints })
    }

    @Test
    fun `an unfinished entry converts to rows and back`() {
        val entry = PapayooEntryDraft(
            detailed = true,
            trickPoints = mapOf(PlayerId(10) to 0, PlayerId(11) to 120),
            papayooHolder = PlayerId(11),
            payooOneHolder = PlayerId(10),
            payoos = mapOf(PlayerId(11) to setOf(1, 7, 20), PlayerId(12) to setOf(2)),
            detailPapayooHolder = PlayerId(12),
            detailPlayer = PlayerId(10),
        )
        val details = PapayooGameWithDetails(
            game = game,
            settings = settings.copy(draftDetailed = true),
            players = List(3) { GamePlayerEntity(9, it, 10L + it) },
            rounds = emptyList(),
            draftScores = PapayooEntryMapper.toEntities(gameId = 9, entry = entry),
        )
        assertEquals(entry, PapayooMapper.toDomain(details).entry)
    }

    @Test
    fun `each card of an unfinished entry goes back to its own holder`() {
        val entry = PapayooEntryDraft(
            trickPoints = mapOf(PlayerId(10) to 100, PlayerId(11) to 90, PlayerId(12) to 60),
            papayooHolder = PlayerId(11),
            payooOneHolder = PlayerId(12),
            papayooGiver = PlayerId(10),
        )
        val rows = PapayooEntryMapper.toEntities(gameId = 9, entry = entry)
        assertEquals(entry, PapayooEntryMapper.toDomain(detailed = false, scores = rows))
    }

    @Test
    fun `an entry with only who played the papayoo is kept`() {
        val entry = PapayooEntryDraft(papayooGiver = PlayerId(10))
        assertFalse(entry.isEmpty)
        val rows = PapayooEntryMapper.toEntities(gameId = 9, entry = entry)
        assertEquals(entry, PapayooEntryMapper.toDomain(detailed = false, scores = rows))
    }

    /** Partie enregistrée par une version qui gardait les paris après la suppression d'une manche. */
    @Test
    fun `bets kept without the bet variant are ignored`() {
        val details = PapayooGameWithDetails(
            game = game,
            settings = settings.copy(draftPapayooSuit = "HEARTS"),
            players = List(3) { GamePlayerEntity(9, it, 10L + it) },
            rounds = emptyList(),
            draftBets = listOf(PapayooDraftBetEntity(gameId = 9, playerId = 10, bet = 60)),
        )
        assertEquals(PapayooRoundDraft(PapayooSuit.HEARTS), PapayooMapper.toDomain(details).draft)
        val bets = PapayooVariants(bet = PapayooBetVariant(PapayooBetPenalty.EqualToBet))
        val allowed = details.copy(settings = details.settings.copy(variants = PapayooVariantsMapper.toColumns(bets)))
        assertEquals(mapOf(PlayerId(10) to 60), PapayooMapper.toDomain(allowed).draft.bets)
    }
}
