package com.leclaude.tableurplus.data.db.skullking

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundDraft
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame

/** Conversion entre les lignes de la base et les parties du domaine. */
object SkullKingMapper {

    fun toDomain(row: SkullKingGameWithDetails): SkullKingSavedGame {
        val game = row.game
        return SkullKingSavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = SkullKingGameSetup(
                players = row.players.sortedBy { it.seat }.map { PlayerId(it.playerId) },
                firstDealer = PlayerId(row.details.firstDealerId),
                variants = toDomain(row.details.variants),
            ),
            records = row.rounds.sortedBy { it.round.number }.map(::toRecord),
            finish = game.finishedAt?.let { SkullKingFinishState(at = it, manual = game.finishedManually) },
            roundCount = row.details.roundCount,
            sourceGameId = game.sourceGameId,
            lastActivityAt = game.lastActivityAt,
            draft = toDraft(row.details, row.draftScores),
        )
    }

    fun toGameEntity(gameId: Long, game: SkullKingSavedGame) = SkullKingGameEntity(
        gameId = gameId,
        firstDealerId = game.setup.firstDealer.value,
        roundCount = game.roundCount,
        variants = toColumns(game.setup.variants),
    )

    fun toRecord(row: SkullKingRoundWithScores) = SkullKingRoundRecord(
        cards = row.details.cards,
        input = SkullKingRoundInput(
            players = row.scores.associate { score ->
                PlayerId(score.playerId) to SkullKingPlayerRound(score.bid, score.tricks, score.bonus)
            },
            krakenTrick = row.details.lostTricks.krakenTrick,
            whaleTrick = row.details.lostTricks.whaleTrick,
        ),
        inherited = row.round.inherited,
    )

    fun toRoundEntity(roundId: Long, record: SkullKingRoundRecord) = SkullKingRoundEntity(
        roundId = roundId,
        cards = record.cards,
        lostTricks = SkullKingLostTricksColumns(record.input.krakenTrick, record.input.whaleTrick),
    )

    fun toScoreEntities(roundId: Long, input: SkullKingRoundInput): List<SkullKingScoreEntity> =
        input.players.map { (player, line) ->
            SkullKingScoreEntity(roundId, player.value, line.bid, line.tricks, line.bonus)
        }

    fun toDraftEntities(gameId: Long, draft: SkullKingRoundDraft): List<SkullKingDraftScoreEntity> =
        draft.players.map { player ->
            SkullKingDraftScoreEntity(
                gameId = gameId,
                playerId = player.value,
                bid = draft.bids[player],
                tricks = draft.tricks[player],
                bonus = draft.bonuses[player],
            )
        }

    private fun toDraft(details: SkullKingGameEntity, scores: List<SkullKingDraftScoreEntity>): SkullKingRoundDraft {
        fun values(of: (SkullKingDraftScoreEntity) -> Int?): Map<PlayerId, Int> =
            scores.mapNotNull { score -> of(score)?.let { PlayerId(score.playerId) to it } }.toMap()
        return SkullKingRoundDraft(
            bids = values { it.bid },
            bidsConfirmed = details.draftBidsConfirmed,
            tricks = values { it.tricks },
            bonuses = values { it.bonus },
            krakenTrick = details.draftLostTricks.krakenTrick,
            whaleTrick = details.draftLostTricks.whaleTrick,
        )
    }

    private fun toColumns(variants: SkullKingVariants) =
        SkullKingVariantsColumns(variants.keptBonus, variants.kraken, variants.whiteWhale, variants.loot)

    private fun toDomain(columns: SkullKingVariantsColumns) =
        SkullKingVariants(columns.keptBonus, columns.kraken, columns.whiteWhale, columns.loot)
}
