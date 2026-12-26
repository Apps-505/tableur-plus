package com.leclaude.tableurplus.data.db.skyjo

import com.leclaude.tableurplus.data.db.SetupChangePlayerEntity
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange

/** Conversion entre les lignes de la base et les parties du domaine. */
object SkyjoMapper {

    fun toDomain(row: SkyjoGameWithDetails): SkyjoSavedGame {
        val game = row.game
        return SkyjoSavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = SkyjoGameSetup(
                players = row.players.sortedBy { it.seat }.map { PlayerId(it.playerId) },
                settings = SkyjoSettingsMapper.toDomain(row.details.settings),
            ),
            records = row.rounds.sortedBy { it.round.number }.map(::toRecord),
            finish = game.finishedAt?.let { SkyjoFinishState(at = it, manual = game.finishedManually) },
            sourceGameId = game.sourceGameId,
            usedKits = row.usedKits.map { PlayerId(it.playerId) }.toSet(),
            lastActivityAt = game.lastActivityAt,
            changes = row.changes.map(::toChange).sortedBy { it.beforeRound },
            draft = SkyjoRoundDraft(
                scores = row.draftScores.associate { PlayerId(it.playerId) to it.cards },
                closer = row.details.draftCloserId?.let(::PlayerId),
            ),
        )
    }

    fun toGameEntity(gameId: Long, settings: SkyjoGameSettings): SkyjoGameEntity =
        SkyjoGameEntity(gameId, SkyjoSettingsMapper.toColumns(settings))

    fun toRecord(row: SkyjoRoundWithScores): SkyjoRoundRecord = SkyjoRoundRecord(
        input = SkyjoRoundInput(
            scores = row.scores.associate { PlayerId(it.playerId) to it.cards },
            closer = PlayerId(row.details.closerId),
        ),
        inherited = row.round.inherited,
    )

    fun toRoundEntity(roundId: Long, input: SkyjoRoundInput): SkyjoRoundEntity =
        SkyjoRoundEntity(roundId, closerId = input.closer.value)

    fun toScoreEntities(roundId: Long, input: SkyjoRoundInput): List<SkyjoScoreEntity> =
        input.scores.map { (player, cards) -> SkyjoScoreEntity(roundId, player.value, cards) }

    fun toDraftScores(gameId: Long, draft: SkyjoRoundDraft): List<SkyjoDraftScoreEntity> =
        draft.scores.map { (player, cards) -> SkyjoDraftScoreEntity(gameId, player.value, cards) }

    fun toChangeEntity(changeId: Long, change: SkyjoSetupChange): SkyjoSetupChangeEntity =
        SkyjoSetupChangeEntity(changeId, SkyjoSettingsMapper.toColumns(change.setup.settings))

    fun toChangePlayerEntities(changeId: Long, change: SkyjoSetupChange): List<SetupChangePlayerEntity> =
        change.setup.players.mapIndexed { seat, player ->
            SetupChangePlayerEntity(changeId, seat, player.value, change.arrivals[player])
        }

    fun toChange(row: SkyjoChangeWithPlayers): SkyjoSetupChange {
        val players = row.players.sortedBy { it.seat }
        return SkyjoSetupChange(
            beforeRound = row.change.beforeRound,
            setup = SkyjoGameSetup(
                players = players.map { PlayerId(it.playerId) },
                settings = SkyjoSettingsMapper.toDomain(row.details.settings),
            ),
            arrivals = players.mapNotNull { player -> player.arrivalScore?.let { PlayerId(player.playerId) to it } }
                .toMap(),
        )
    }
}
