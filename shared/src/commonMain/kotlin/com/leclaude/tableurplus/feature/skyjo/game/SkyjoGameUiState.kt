package com.leclaude.tableurplus.feature.skyjo.game

import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoAdjustment
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoClosing
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoProgressRound
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRankedPlayer
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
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

/** État de l'écran d'une partie. [endRequest] : fin de partie à repousser avant de reprendre ou de dupliquer. */
data class SkyjoGameUiState(
    val loading: Boolean = true,
    val game: SkyjoGameUi? = null,
    val endRequest: SkyjoEndRequest? = null,
) {
    /** Partie supprimée ou introuvable : l'écran se ferme. */
    val closed: Boolean get() = !loading && game == null
}

/**
 * Une partie affichée.
 *
 * @property settings réglages en vigueur pour la prochaine manche.
 * @property variants variantes qui ont un effet dans la prochaine manche.
 * @property players noms de tous les joueurs ayant pris part à la partie, dans l'ordre de leur arrivée ;
 *   l'index sert de couleur et d'ordre des colonnes.
 * @property series totaux de chaque joueur, dans l'ordre de [players].
 * @property changes changements de paramètres, affichés dans le tableau avant leur manche.
 * @property departed joueurs partis en cours de partie, hors classement.
 */
data class SkyjoGameUi(
    val gameId: Long,
    val createdAt: Long,
    val settings: SkyjoGameSettings,
    val variants: List<SkyjoVariant>,
    val finished: Boolean,
    val players: List<String>,
    val ranking: List<SkyjoGameRankingRow>,
    val series: List<ScoreSeries>,
    val rounds: List<SkyjoRoundRow>,
    val winners: List<String>,
    val nextRound: Int,
    val changes: List<SkyjoChangeRow>,
    val departed: List<DepartedRow>,
)

/**
 * [lastRound] : score retenu à la dernière manche. [eliminatedAt] : manche de sortie (Survie).
 * [progress] : part de la limite déjà atteinte, entre 0 et 1 ; null sans limite de points.
 * [kitUsed] : kit de secours de la manche en cours, utilisé ou non ; null s'il n'en a pas.
 */
data class SkyjoGameRankingRow(
    val playerId: PlayerId,
    val name: String,
    val colorIndex: Int,
    val total: Int,
    val place: Int,
    val lastRound: Int?,
    val progress: Float?,
    val eliminatedAt: Int?,
    val kitUsed: Boolean?,
)

/** [cells] : résultat de chaque joueur, null s'il n'a pas joué cette manche. */
data class SkyjoRoundRow(val number: Int, val cells: List<SkyjoRoundCell?>)

/** Résultat d'un joueur ; [milestoneBonus] : bonus de palier obtenu. */
data class SkyjoRoundCell(
    val score: Int,
    val closing: SkyjoClosing = SkyjoClosing.NONE,
    val rescued: Boolean = false,
    val milestoneBonus: Int? = null,
    val eliminated: Boolean = false,
)

/** Part de [limit] déjà atteinte, entre 0 et 1. */
fun skyjoLimitProgress(total: Int, limit: Int): Float = (total.toFloat() / limit).coerceIn(0f, 1f)

/** Construit l'état de l'écran d'une partie à partir de la partie enregistrée. */
object SkyjoGameUiMapper {

    fun map(game: SkyjoSavedGame, players: List<Player>): SkyjoGameUi {
        val names: Map<PlayerId, String> = players.associate { it.id to it.name }
        val progress = game.progress
        val everyone = progress.allPlayers
        return SkyjoGameUi(
            gameId = game.id,
            createdAt = game.createdAt,
            settings = progress.setup.settings,
            variants = SkyjoVariant.inRound(progress.setup.settings, progress.nextRound.players.size),
            finished = game.isFinished,
            players = everyone.map { names[it].orEmpty() },
            ranking = progress.ranking.map { rankingRow(game, it, names) },
            series = everyone.mapIndexed { index, player -> series(game, player, index, names) },
            rounds = progress.rounds.map { round -> SkyjoRoundRow(round.number, everyone.map { cell(round, it) }) },
            winners = if (game.isFinished) {
                everyone.filter { it in progress.winners }.map { names[it].orEmpty() }
            } else {
                emptyList()
            },
            nextRound = progress.nextRound.number,
            changes = SkyjoGameChangesMapper.map(game, names),
            departed = progress.departed.map { (player, total) ->
                DepartedRow(player, names[player].orEmpty(), everyone.indexOf(player), total)
            },
        )
    }

    private fun rankingRow(
        game: SkyjoSavedGame,
        ranked: SkyjoRankedPlayer,
        names: Map<PlayerId, String>,
    ): SkyjoGameRankingRow {
        val progress = game.progress
        val player = ranked.player
        val hasKit = !game.isFinished && player in progress.kitHolders
        return SkyjoGameRankingRow(
            playerId = player,
            name = names[player].orEmpty(),
            colorIndex = progress.allPlayers.indexOf(player),
            total = ranked.total,
            place = ranked.place,
            lastRound = progress.rounds.lastOrNull()?.results?.get(player)?.score,
            progress = progress.setup.settings.pointLimit?.let { skyjoLimitProgress(ranked.total, it) },
            eliminatedAt = progress.eliminations[player],
            kitUsed = if (hasKit) player in game.usedKits else null,
        )
    }

    private fun cell(round: SkyjoProgressRound, player: PlayerId): SkyjoRoundCell? =
        round.results[player]?.let { result ->
            SkyjoRoundCell(
                score = result.score,
                closing = result.closing,
                rescued = result.adjustment == SkyjoAdjustment.RESCUE,
                milestoneBonus = round.rules.settings.variants.milestoneBonus
                    .takeIf { result.adjustment == SkyjoAdjustment.MILESTONE },
                eliminated = result.eliminated,
            )
        }

    private fun series(
        game: SkyjoSavedGame,
        player: PlayerId,
        colorIndex: Int,
        names: Map<PlayerId, String>,
    ): ScoreSeries {
        val progress = game.progress
        val points = MutableList<Int?>(progress.rounds.size + 1) { null }
        if (player in game.setup.players) points[0] = 0
        progress.changes.forEach { change -> change.arrivals[player]?.let { points[change.beforeRound - 1] = it } }
        // La courbe s'arrête à l'élimination ; un joueur qui revient en jeu repart de son total.
        progress.rounds.forEach { round ->
            round.results[player]?.let { result ->
                points[round.number - 1] = result.totalBefore
                points[round.number] = result.totalAfter
            }
        }
        return ScoreSeries(
            name = names[player].orEmpty(),
            colorIndex = colorIndex,
            points = points,
            rounds = progress.rounds.map { it.results[player]?.score },
        )
    }
}
