package com.leclaude.tableurplus.data.db.papayoo

import com.leclaude.tableurplus.data.db.SetupChangePlayerEntity
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange

/** Conversion entre les lignes de la base et les parties du domaine. */
object PapayooMapper {

    fun toDomain(details: PapayooGameWithDetails): PapayooSavedGame {
        val game = details.game
        val settings = details.settings
        val saved = PapayooSavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = PapayooGameSetup(
                players = details.players.sortedBy { it.seat }.map { PlayerId(it.playerId) },
                variants = PapayooVariantsMapper.toDomain(settings.variants),
                firstDealer = PlayerId(settings.firstDealerId),
                dealerRotation = PapayooDealerRotation.valueOf(settings.dealerRotation),
            ),
            records = details.rounds.sortedBy { it.round.number }.map(::toRecord),
            target = settings.target,
            finish = game.finishedAt?.let { PapayooFinishState(at = it, manual = game.finishedManually) },
            sourceGameId = game.sourceGameId,
            draft = PapayooRoundDraft(
                papayooSuit = settings.draftPapayooSuit?.let(PapayooSuit::valueOf),
                bets = details.draftBets.associate { PlayerId(it.playerId) to it.bet },
            ),
            lastActivityAt = game.lastActivityAt,
            changes = details.changes.map(::toChange).sortedBy { it.beforeRound },
            entry = PapayooEntryMapper.toDomain(settings.draftDetailed, details.draftScores),
        )
        // Une version précédente gardait des paris que la manche refuse.
        return saved.copy(draft = PapayooGameEditing.playableDraft(saved))
    }

    fun toSettingsEntity(gameId: Long, setup: PapayooGameSetup, target: Int): PapayooGameEntity = PapayooGameEntity(
        gameId = gameId,
        target = target,
        variants = PapayooVariantsMapper.toColumns(setup.variants),
        firstDealerId = setup.firstDealer.value,
        dealerRotation = setup.dealerRotation.name,
    )

    fun toDraftBets(gameId: Long, draft: PapayooRoundDraft): List<PapayooDraftBetEntity> =
        draft.bets.map { (player, bet) -> PapayooDraftBetEntity(gameId, player.value, bet) }

    fun toRecord(round: PapayooRoundWithScores): PapayooRoundRecord = PapayooRoundRecord(
        input = PapayooRoundInput(
            trickPoints = round.scores.associate { PlayerId(it.playerId) to it.trickPoints },
            papayooSuit = round.details.papayooSuit?.let(PapayooSuit::valueOf),
            papayooHolder = round.details.papayooHolderId?.let(::PlayerId),
            payooOneHolder = round.details.payooOneHolderId?.let(::PlayerId),
            bets = round.scores.mapNotNull { score -> score.bet?.let { PlayerId(score.playerId) to it } }.toMap(),
            papayooGiver = round.details.papayooGiverId?.let(::PlayerId),
        ),
        target = round.details.target,
        inherited = round.round.inherited,
    )

    fun toRoundEntity(roundId: Long, record: PapayooRoundRecord): PapayooRoundEntity = PapayooRoundEntity(
        roundId = roundId,
        target = record.target,
        papayooSuit = record.input.papayooSuit?.name,
        papayooHolderId = record.input.papayooHolder?.value,
        payooOneHolderId = record.input.payooOneHolder?.value,
        papayooGiverId = record.input.papayooGiver?.value,
    )

    fun toScoreEntities(roundId: Long, input: PapayooRoundInput): List<PapayooScoreEntity> =
        input.trickPoints.map { (player, points) ->
            PapayooScoreEntity(roundId, player.value, trickPoints = points, bet = input.bets[player])
        }

    fun toChangeEntity(changeId: Long, change: PapayooSetupChange): PapayooSetupChangeEntity = PapayooSetupChangeEntity(
        changeId = changeId,
        variants = PapayooVariantsMapper.toColumns(change.setup.variants),
        nextDealerId = change.setup.firstDealer.value,
        dealerRotation = change.setup.dealerRotation.name,
        previousTarget = change.previousTarget,
        target = change.target,
    )

    fun toChangePlayerEntities(changeId: Long, change: PapayooSetupChange): List<SetupChangePlayerEntity> =
        change.setup.players.mapIndexed { seat, player ->
            SetupChangePlayerEntity(changeId, seat, player.value, change.arrivals[player])
        }

    private fun toChange(row: PapayooChangeWithPlayers): PapayooSetupChange {
        val players = row.players.sortedBy { it.seat }
        return PapayooSetupChange(
            beforeRound = row.change.beforeRound,
            setup = PapayooGameSetup(
                players = players.map { PlayerId(it.playerId) },
                variants = PapayooVariantsMapper.toDomain(row.details.variants),
                firstDealer = PlayerId(row.details.nextDealerId),
                dealerRotation = PapayooDealerRotation.valueOf(row.details.dealerRotation),
            ),
            arrivals = players.mapNotNull { player -> player.arrivalScore?.let { PlayerId(player.playerId) to it } }
                .toMap(),
            previousTarget = row.details.previousTarget,
            target = row.details.target,
        )
    }
}
