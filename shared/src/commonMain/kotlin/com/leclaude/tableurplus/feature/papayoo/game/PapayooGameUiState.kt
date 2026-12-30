package com.leclaude.tableurplus.feature.papayoo.game

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEngine
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameLifecycle
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRevenge
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.feature.game.DepartedRow
import com.leclaude.tableurplus.feature.game.ScoreSeries
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList

/** État de l'écran d'une partie ; [targetRequest] : choix de la cible pour reprendre ou dupliquer. */
data class PapayooGameUiState(
    val loading: Boolean = true,
    val game: PapayooGameUi? = null,
    val targetRequest: PapayooTargetRequest? = null,
) {
    /** Partie supprimée ou introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && game == null
}

/**
 * Une partie affichée.
 *
 * @property targetReached la cible est atteinte : reprendre impose d'en choisir une plus haute.
 * @property minimumTarget plus petite cible acceptable pour reprendre ou dupliquer.
 * @property players noms de tous les joueurs ayant pris part à la partie, dans l'ordre de leur arrivée ;
 *   l'index sert de couleur et d'ordre des colonnes.
 * @property series scores de chaque joueur, dans l'ordre de [players].
 * @property rounds résultats de chaque manche (dans l'ordre de [players]).
 * @property changes changements de paramètres, affichés dans le tableau avant leur manche.
 * @property departed joueurs partis en cours de partie, hors classement.
 * @property revenges vengeances en attente (variante « Vengeance ») ; vide si la partie est terminée.
 * @property rules règles à rappeler avec le « ? ».
 */
data class PapayooGameUi(
    val gameId: Long,
    val createdAt: Long,
    val target: Int,
    val targetReached: Boolean,
    val minimumTarget: Int,
    val finished: Boolean,
    val players: List<String>,
    val ranking: List<PapayooGameRankingRow>,
    val series: List<ScoreSeries>,
    val rounds: List<PapayooRoundRow>,
    val winners: List<String>,
    val nextRound: Int,
    val nextDealer: String,
    val rules: PapayooRulesUi,
    val changes: List<PapayooChangeRow> = emptyList(),
    val departed: List<DepartedRow> = emptyList(),
    val revenges: List<PapayooRevengeRow> = emptyList(),
)

data class PapayooGameRankingRow(
    val playerId: PlayerId,
    val name: String,
    val colorIndex: Int,
    val total: Int,
    val place: Int,
    val lastRound: Int?,
    val remaining: Int,
)

/**
 * [results] : résultat de chaque joueur, null s'il n'a pas joué cette manche ; [revenge] : vengeance prise ;
 * [halvings] : totaux divisés par deux par le Score exact.
 */
data class PapayooRoundRow(
    val number: Int,
    val results: List<Int?>,
    val inherited: Boolean,
    val revenge: PapayooRevengeRow? = null,
    val halvings: List<PapayooHalvingRow> = emptyList(),
)

/** Total divisé par deux (variante « Score exact ») ; [player] : index dans les joueurs de la partie. */
data class PapayooHalvingRow(val player: Int, val from: Int, val to: Int)

/** Vengeance possible ou prise ; [avenger] et [culprit] : index dans les joueurs de la partie. */
data class PapayooRevengeRow(val avenger: Int, val culprit: Int, val points: Int)

/** Changement de paramètres décidé avant la manche [beforeRound]. */
data class PapayooChangeRow(val beforeRound: Int, val items: List<PapayooChangeItem>)

/** Un élément d'un changement de paramètres, dans l'ordre d'affichage. */
sealed interface PapayooChangeItem {
    data class Target(val from: Int, val to: Int) : PapayooChangeItem

    data class Arrival(val name: String, val score: Int) : PapayooChangeItem

    data class Departure(val name: String) : PapayooChangeItem

    /** Ordre autour de la table modifié (mêmes joueurs ou non). */
    data object Seating : PapayooChangeItem

    /** Nouvelles variantes : [variants] vide si plus aucune. */
    data class Variants(val variants: List<PapayooVariant>) : PapayooChangeItem

    data class Dealer(val name: String) : PapayooChangeItem

    data class Rotation(val rotation: PapayooDealerRotation) : PapayooChangeItem
}

/** Construit l'état de l'écran d'une partie à partir de la partie enregistrée. */
object PapayooGameUiMapper {

    fun map(game: PapayooSavedGame, players: List<Player>): PapayooGameUi {
        val names: Map<PlayerId, String> = players.associate { it.id to it.name }
        val progress = game.progress
        val everyone = progress.allPlayers
        val lastRound = progress.rounds.lastOrNull()
        return PapayooGameUi(
            gameId = game.id,
            createdAt = game.createdAt,
            target = game.target,
            targetReached = progress.isTargetReached,
            minimumTarget = PapayooGameLifecycle.minimumTarget(progress),
            finished = game.isFinished,
            players = everyone.map { names[it].orEmpty() },
            ranking = progress.ranking.map { ranked ->
                PapayooGameRankingRow(
                    playerId = ranked.player,
                    name = names[ranked.player].orEmpty(),
                    colorIndex = everyone.indexOf(ranked.player),
                    total = ranked.total,
                    place = ranked.place,
                    lastRound = lastRound?.score?.players?.get(ranked.player)?.total,
                    remaining = progress.remainingBeforeTarget(ranked.player),
                )
            },
            series = everyone.mapIndexed { index, player -> series(game, player, index, names) },
            rounds = progress.rounds.map { round ->
                PapayooRoundRow(
                    number = round.number,
                    results = everyone.map { round.score.players[it]?.total },
                    inherited = round.record.inherited,
                    revenge = round.score.revenge?.let { revengeRow(it.revenge, it.points, everyone) },
                    halvings = round.halvings.map { (player, halving) ->
                        PapayooHalvingRow(everyone.indexOf(player), halving.from, halving.to)
                    },
                )
            },
            winners = if (game.isFinished) {
                everyone.filter { it in progress.winners }.map { names[it].orEmpty() }
            } else {
                emptyList()
            },
            nextRound = progress.nextRoundNumber,
            nextDealer = names[progress.nextRound.dealer].orEmpty(),
            rules = PapayooRulesUi.of(game),
            changes = progress.changes.map { change(game, it, names) },
            departed = progress.departed.map { (player, total) ->
                DepartedRow(player, names[player].orEmpty(), everyone.indexOf(player), total)
            },
            revenges = if (game.isFinished) emptyList() else pendingRevenges(progress.nextRound, everyone),
        )
    }

    private fun revengeRow(revenge: PapayooRevenge, points: Int, everyone: List<PlayerId>) =
        PapayooRevengeRow(everyone.indexOf(revenge.avenger), everyone.indexOf(revenge.culprit), points)

    private fun pendingRevenges(next: PapayooRoundRules, everyone: List<PlayerId>): List<PapayooRevengeRow> {
        val variant = next.variants.revenge ?: return emptyList()
        return next.revenges.map { revengeRow(it, it.papayoos * variant.points, everyone) }
    }

    private fun series(
        game: PapayooSavedGame,
        player: PlayerId,
        colorIndex: Int,
        names: Map<PlayerId, String>,
    ): ScoreSeries {
        val progress = game.progress
        val points = MutableList<Int?>(progress.rounds.size + 1) { null }
        if (player in game.setup.players) points[0] = 0
        progress.changes.forEach { change -> change.arrivals[player]?.let { points[change.beforeRound - 1] = it } }
        progress.rounds.forEach { round -> round.totalsAfter[player]?.let { points[round.number] = it } }
        return ScoreSeries(
            name = names[player].orEmpty(),
            colorIndex = colorIndex,
            points = points,
            rounds = progress.rounds.map { it.score.players[player]?.total },
        )
    }

    /** Ce qui change avant la manche, par rapport à la partie telle qu'elle aurait continué sans ce changement. */
    private fun change(
        game: PapayooSavedGame,
        change: PapayooSetupChange,
        names: Map<PlayerId, String>,
    ): PapayooChangeRow {
        val before = PapayooGameEngine.progress(
            game.setup,
            game.records.take(change.beforeRound - 1),
            game.target,
            game.changes.filter { it.beforeRound < change.beforeRound },
        )
        val old = before.setup
        val new = change.setup
        val items = buildList {
            val from = change.previousTarget
            val to = change.target
            if (from != null && to != null) add(PapayooChangeItem.Target(from, to))
            old.players.filterNot { it in new.players }.forEach {
                add(PapayooChangeItem.Departure(names[it].orEmpty()))
            }
            change.arrivals.forEach { (player, score) ->
                add(PapayooChangeItem.Arrival(names[player].orEmpty(), score))
            }
            val kept = new.players.filter { it in old.players }
            if (kept != old.players.filter { it in new.players }) add(PapayooChangeItem.Seating)
            if (new.variants != old.variants) add(PapayooChangeItem.Variants(PapayooVariant.active(new.variants)))
            if (new.firstDealer !=
                before.nextRound.dealer
            ) {
                add(PapayooChangeItem.Dealer(names[new.firstDealer].orEmpty()))
            }
            if (new.dealerRotation != old.dealerRotation) add(PapayooChangeItem.Rotation(new.dealerRotation))
        }
        return PapayooChangeRow(change.beforeRound, items)
    }
}
