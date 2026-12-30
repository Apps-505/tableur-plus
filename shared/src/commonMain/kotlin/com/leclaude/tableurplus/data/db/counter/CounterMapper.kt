package com.leclaude.tableurplus.data.db.counter

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterRoundDraft
import com.leclaude.tableurplus.domain.counter.rules.CounterEndChange
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames

/** Conversion entre les lignes de la base et les parties du domaine. */
object CounterMapper {

    fun toDomain(row: CounterGameWithDetails): CounterSavedGame {
        val game = row.game
        return CounterSavedGame(
            id = game.id,
            createdAt = game.createdAt,
            counter = toDomain(row.details.counter),
            players = row.players.sortedBy { it.seat }.map { PlayerId(it.playerId) },
            end = toDomain(row.details.game.end),
            records = row.rounds.sortedBy { it.round.number }.map(::toRecord),
            finish = game.finishedAt?.let { CounterFinishState(at = it, manual = game.finishedManually) },
            sourceGameId = game.sourceGameId,
            lastActivityAt = game.lastActivityAt,
            changes = row.changes.map(::toChange).sortedBy { it.beforeRound },
            draft = CounterRoundDraft(row.draftScores.associate { PlayerId(it.playerId) to it.points }),
        )
    }

    fun toDomain(counter: CounterEntity) =
        Counter(counter.id, counter.name, counter.icon, counter.scoreOrder, toDomain(counter.end))

    /** Le nom est nettoyé ici : sa clé et lui viennent toujours du même texte. */
    fun toEntity(counter: Counter, createdAt: Long): CounterEntity {
        val name = PlayerNames.clean(counter.name)
        return CounterEntity(
            id = counter.id,
            name = name,
            nameKey = PlayerNames.key(name),
            icon = counter.icon,
            scoreOrder = counter.order,
            end = toColumns(counter.end),
            createdAt = createdAt,
        )
    }

    fun toColumns(end: CounterEnd): CounterEndColumns = when (end) {
        is CounterEnd.Target -> CounterEndColumns(target = end.score, rounds = null)
        is CounterEnd.RoundCount -> CounterEndColumns(target = null, rounds = end.rounds)
        CounterEnd.Manual -> CounterEndColumns(target = null, rounds = null)
    }

    fun toDomain(end: CounterEndColumns): CounterEnd = when {
        end.target != null -> CounterEnd.Target(end.target)
        end.rounds != null -> CounterEnd.RoundCount(end.rounds)
        else -> CounterEnd.Manual
    }

    private fun toRecord(row: CounterRoundWithScores) = CounterRoundRecord(
        scores = row.scores.associate { PlayerId(it.playerId) to it.points },
        inherited = row.round.inherited,
    )

    private fun toChange(row: CounterChangeWithEnd) =
        CounterEndChange(row.change.beforeRound, toDomain(row.details.end))
}
