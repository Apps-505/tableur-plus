package com.leclaude.tableurplus.feature.counter.game

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.game.ScoreSeries
import kotlinx.coroutines.flow.map
import org.koin.core.component.get
import kotlin.Float
import kotlin.Long
import kotlin.collections.List

/** État de l'écran d'une partie. [endRequest] : fin à remplacer avant de reprendre ou de dupliquer. */
data class CounterGameUiState(
    val loading: Boolean = true,
    val game: CounterGameUi? = null,
    val endRequest: CounterEndRequest? = null,
) {
    /** Partie supprimée ou introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && game == null
}

/**
 * Une partie affichée.
 *
 * @property end fin en vigueur pour la prochaine manche.
 * @property players noms des joueurs autour de la table ; l'index sert de couleur et d'ordre des colonnes.
 * @property series totaux de chaque joueur, dans l'ordre de [players].
 * @property rounds score de chaque joueur à chaque manche, dans l'ordre de [players].
 * @property changes changements de fin, affichés dans le tableau avant leur manche.
 */
data class CounterGameUi(
    val gameId: Long,
    val createdAt: Long,
    val counter: Counter,
    val end: CounterEnd,
    val finished: Boolean,
    val players: List<String>,
    val ranking: List<CounterGameRankingRow>,
    val series: List<ScoreSeries>,
    val rounds: List<List<Int>>,
    val winners: List<String>,
    val changes: List<CounterChangeRow>,
) {
    val target: Int? get() = (end as? CounterEnd.Target)?.score
}

/** [progress] : part du score de fin déjà atteinte, entre 0 et 1 ; null sans score de fin. */
data class CounterGameRankingRow(
    val playerId: PlayerId,
    val name: String,
    val colorIndex: Int,
    val total: Int,
    val place: Int,
    val lastRound: Int?,
    val progress: Float?,
)

/** Changement de fin décidé avant la manche [beforeRound]. */
data class CounterChangeRow(val beforeRound: Int, val from: CounterEnd, val to: CounterEnd)

/** Construit l'état de l'écran d'une partie à partir de la partie enregistrée. */
object CounterGameUiMapper {

    fun map(game: CounterSavedGame, players: List<Player>): CounterGameUi {
        val names = players.associate { it.id to it.name }
        val progress = game.progress
        val end = progress.setup.end
        return CounterGameUi(
            gameId = game.id,
            createdAt = game.createdAt,
            counter = game.counter,
            end = end,
            finished = game.isFinished,
            players = game.players.map { names[it].orEmpty() },
            ranking = progress.ranking.map { ranked ->
                CounterGameRankingRow(
                    playerId = ranked.player,
                    name = names[ranked.player].orEmpty(),
                    colorIndex = game.players.indexOf(ranked.player),
                    total = ranked.total,
                    place = ranked.place,
                    lastRound = game.records.lastOrNull()?.scores?.get(ranked.player),
                    progress = (end as? CounterEnd.Target)?.let {
                        (ranked.total.toFloat() / it.score).coerceIn(0f, 1f)
                    },
                )
            },
            series = game.players.mapIndexed { index, player ->
                ScoreSeries(
                    name = names[player].orEmpty(),
                    colorIndex = index,
                    points = listOf(0) + progress.rounds.map { it.totalsAfter.getValue(player) },
                    rounds = game.records.map { it.scores.getValue(player) },
                )
            },
            rounds = game.records.map { record -> game.players.map { record.scores.getValue(it) } },
            winners = if (game.isFinished) {
                game.players.filter { it in progress.winners }.map { names[it].orEmpty() }
            } else {
                emptyList()
            },
            changes = changes(game),
        )
    }

    private fun changes(game: CounterSavedGame): List<CounterChangeRow> {
        val sorted = game.changes.sortedBy { it.beforeRound }
        val before = listOf(game.end) + sorted.map { it.end }
        return sorted.zip(before) { change, previous -> CounterChangeRow(change.beforeRound, previous, change.end) }
    }
}
