package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.data.db.counter.CounterEndColumns
import com.leclaude.tableurplus.data.db.counter.CounterMapper
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.model.CounterNames
import com.leclaude.tableurplus.domain.counter.rules.CounterEndChange
import com.leclaude.tableurplus.domain.counter.rules.CounterFinishState
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.model.ScoreOrder

/** Compteurs et leurs parties : conversion entre le domaine et le fichier de sauvegarde. */
object CounterBackupMapper {
    private val orders = mapOf(ScoreOrder.HIGHEST_WINS to "highest", ScoreOrder.LOWEST_WINS to "lowest")

    fun toBackup(counter: Counter, createdAt: Long) = CounterBackup(
        id = counter.id,
        createdAt = createdAt,
        name = counter.name,
        icon = counter.icon,
        order = orders.getValue(counter.order),
        end = toBackup(counter.end),
    )

    fun toBackup(game: CounterSavedGame) = CounterBackupGame(
        id = game.id,
        counter = game.counter.id,
        createdAt = game.createdAt,
        lastActivityAt = game.lastActivityAt,
        finishedAt = game.finish?.at,
        finishedManually = game.finish?.manual ?: false,
        sourceGameId = game.sourceGameId,
        seats = game.players.map { it.value },
        end = toBackup(game.end),
        rounds = game.records.map { record ->
            CounterBackupRound(
                inherited = record.inherited,
                scores = record.scores.map { (player, points) -> CounterBackupScore(player.value, points) },
            )
        },
        changes = game.changes.map { CounterBackupChange(it.beforeRound, toBackup(it.end)) },
    )

    private fun toBackup(end: CounterEnd) = CounterMapper.toColumns(end).run { CounterBackupEnd(target, rounds) }

    /** Compteur vérifié ; son icône peut être inconnue. */
    fun toDomain(counter: CounterBackup): Counter {
        val name = PlayerNames.clean(counter.name)
        require(name.isNotEmpty()) { "Nom de compteur vide" }
        require(!CounterNames.isReserved(name)) { "Compteur « $name » : nom d'un jeu" }
        val order = orders.entries.firstOrNull { it.value == counter.order }?.key
        return Counter(
            id = counter.id,
            name = name,
            icon = counter.icon.orEmpty(),
            order = requireNotNull(order) { "Sens « ${counter.order} » inconnu" },
            end = toDomain(counter.end),
        )
    }

    /**
     * Partie vérifiée : elle est rejouée. [counters] : compteurs du fichier ; [player] : joueur désigné par un
     * identifiant du fichier. Lève une [IllegalArgumentException] si elle est abîmée.
     */
    fun toDomain(game: CounterBackupGame, counters: Map<Long, Counter>, player: (Long) -> PlayerId): CounterSavedGame {
        val saved = CounterSavedGame(
            id = game.id,
            createdAt = game.createdAt,
            counter = requireNotNull(counters[game.counter]) { "Compteur ${game.counter} inconnu" },
            players = game.seats.map(player),
            end = toDomain(game.end),
            records = game.rounds.map { round ->
                requireDistinct(round.scores.map { it.player }) { "Deux scores pour un joueur" }
                CounterRoundRecord(round.scores.associate { player(it.player) to it.points }, round.inherited)
            },
            finish = game.finishedAt?.let { CounterFinishState(it, game.finishedManually) },
            sourceGameId = game.sourceGameId,
            lastActivityAt = maxOf(game.lastActivityAt, game.createdAt),
            changes = game.changes.map { CounterEndChange(it.beforeRound, toDomain(it.end)) },
        )
        // Rejouer la partie vérifie ses joueurs, chaque score et la place des changements.
        checkNotNull(saved.progress)
        return saved
    }

    private fun toDomain(end: CounterBackupEnd): CounterEnd {
        require(end.target == null || end.rounds == null) { "Deux fins de partie" }
        return CounterMapper.toDomain(CounterEndColumns(end.target, end.rounds))
    }
}
