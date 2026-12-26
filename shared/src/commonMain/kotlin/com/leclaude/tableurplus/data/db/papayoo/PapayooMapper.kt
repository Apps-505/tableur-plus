package com.leclaude.tableurplus.data.db.papayoo

import com.leclaude.tableurplus.data.db.SetupChangePlayerEntity
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.DealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.RoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.RoundInput
import com.leclaude.tableurplus.domain.papayoo.model.Suit
import com.leclaude.tableurplus.domain.papayoo.rules.FinishState
import com.leclaude.tableurplus.domain.papayoo.rules.GameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.RoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.SavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.SetupChange

/** Conversion entre les lignes de la base et les parties du domaine. */
object PapayooMapper {

    fun toDomain(details: PapayooGameWithDetails): SavedGame {
        val game = details.game
        val settings = details.settings
        return SavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = GameSetup(
                players = details.players.sortedBy { it.seat }.map { PlayerId(it.playerId) },
                variants = VariantsMapper.toDomain(settings.variants),
                firstDealer = PlayerId(settings.firstDealerId),
                dealerRotation = DealerRotation.valueOf(settings.dealerRotation),
            ),
            records = details.rounds.sortedBy { it.round.number }.map(::toRecord),
            target = settings.target,
            finish = game.finishedAt?.let { FinishState(at = it, manual = game.finishedManually) },
            sourceGameId = game.sourceGameId,
            draft = RoundDraft(
                papayooSuit = settings.draftPapayooSuit?.let(Suit::valueOf),
                bets = details.draftBets.associate { PlayerId(it.playerId) to it.bet },
            ),
            lastActivityAt = game.lastActivityAt,
            changes = details.changes.map(::toChange).sortedBy { it.beforeRound },
            entry = EntryMapper.toDomain(settings.draftDetailed, details.draftScores),
        )
    }

    fun toSettingsEntity(gameId: Long, setup: GameSetup, target: Int): PapayooGameEntity = PapayooGameEntity(
        gameId = gameId,
        target = target,
        variants = VariantsMapper.toColumns(setup.variants),
        firstDealerId = setup.firstDealer.value,
        dealerRotation = setup.dealerRotation.name,
    )

    fun toDraftBets(gameId: Long, draft: RoundDraft): List<PapayooDraftBetEntity> =
        draft.bets.map { (player, bet) -> PapayooDraftBetEntity(gameId, player.value, bet) }

    fun toRecord(round: PapayooRoundWithScores): RoundRecord = RoundRecord(
        input = RoundInput(
            trickPoints = round.scores.associate { PlayerId(it.playerId) to it.trickPoints },
            papayooSuit = round.details.papayooSuit?.let(Suit::valueOf),
            papayooHolder = round.details.papayooHolderId?.let(::PlayerId),
            payooOneHolder = round.details.payooOneHolderId?.let(::PlayerId),
            bets = round.scores.mapNotNull { score -> score.bet?.let { PlayerId(score.playerId) to it } }.toMap(),
        ),
        target = round.details.target,
        inherited = round.round.inherited,
    )

    fun toRoundEntity(roundId: Long, record: RoundRecord): PapayooRoundEntity = PapayooRoundEntity(
        roundId = roundId,
        target = record.target,
        papayooSuit = record.input.papayooSuit?.name,
        papayooHolderId = record.input.papayooHolder?.value,
        payooOneHolderId = record.input.payooOneHolder?.value,
    )

    fun toScoreEntities(roundId: Long, input: RoundInput): List<PapayooScoreEntity> =
        input.trickPoints.map { (player, points) ->
            PapayooScoreEntity(roundId, player.value, trickPoints = points, bet = input.bets[player])
        }

    fun toChangeEntity(changeId: Long, change: SetupChange): PapayooSetupChangeEntity = PapayooSetupChangeEntity(
        changeId = changeId,
        variants = VariantsMapper.toColumns(change.setup.variants),
        nextDealerId = change.setup.firstDealer.value,
        dealerRotation = change.setup.dealerRotation.name,
        previousTarget = change.previousTarget,
        target = change.target,
    )

    fun toChangePlayerEntities(changeId: Long, change: SetupChange): List<SetupChangePlayerEntity> =
        change.setup.players.mapIndexed { seat, player ->
            SetupChangePlayerEntity(changeId, seat, player.value, change.arrivals[player])
        }

    private fun toChange(row: PapayooChangeWithPlayers): SetupChange {
        val players = row.players.sortedBy { it.seat }
        return SetupChange(
            beforeRound = row.change.beforeRound,
            setup = GameSetup(
                players = players.map { PlayerId(it.playerId) },
                variants = VariantsMapper.toDomain(row.details.variants),
                firstDealer = PlayerId(row.details.nextDealerId),
                dealerRotation = DealerRotation.valueOf(row.details.dealerRotation),
            ),
            arrivals = players.mapNotNull { player -> player.arrivalScore?.let { PlayerId(player.playerId) to it } }
                .toMap(),
            previousTarget = row.details.previousTarget,
            target = row.details.target,
        )
    }
}
