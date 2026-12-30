package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame

/** Parties de Skull King : conversion entre le domaine et le fichier de sauvegarde. */
object SkullKingBackupMapper {

    fun toBackup(game: SkullKingSavedGame) = SkullKingBackupGame(
        id = game.id,
        createdAt = game.createdAt,
        lastActivityAt = game.lastActivityAt,
        finishedAt = game.finish?.at,
        finishedManually = game.finish?.manual ?: false,
        sourceGameId = game.sourceGameId,
        seats = game.setup.players.map { it.value },
        firstDealer = game.setup.firstDealer.value,
        roundCount = game.roundCount,
        variants = game.setup.variants.run { SkullKingBackupVariants(keptBonus, kraken, whiteWhale, loot) },
        rounds = game.records.map(::toBackup),
    )

    private fun toBackup(record: SkullKingRoundRecord) = SkullKingBackupRound(
        cards = record.cards,
        inherited = record.inherited,
        krakenTrick = record.input.krakenTrick,
        whaleTrick = record.input.whaleTrick,
        scores = record.input.players.map { (player, line) ->
            SkullKingBackupScore(player.value, line.bid, line.tricks, line.bonus)
        },
    )

    /**
     * Partie vérifiée : elle est rejouée. [player] : joueur désigné par un identifiant du fichier. Lève une
     * [IllegalArgumentException] si elle est abîmée.
     */
    fun toDomain(game: SkullKingBackupGame, player: (Long) -> PlayerId): SkullKingSavedGame {
        require(game.roundCount <= maxOf(SkullKingGameLimits.ROUNDS, game.rounds.size + 1)) {
            "Trop de manches prévues : ${game.roundCount}"
        }
        val saved = SkullKingSavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = SkullKingGameSetup(
                players = game.seats.map(player),
                firstDealer = player(game.firstDealer),
                variants = game.variants.run { SkullKingVariants(keptBonus, kraken, whiteWhale, loot) },
            ),
            records = game.rounds.map { toDomain(it, player) },
            finish = game.finishedAt?.let { SkullKingFinishState(it, game.finishedManually) },
            roundCount = game.roundCount,
            sourceGameId = game.sourceGameId,
            lastActivityAt = maxOf(game.lastActivityAt, game.createdAt),
        )
        // Rejouer la partie vérifie chaque manche et leur nombre.
        checkNotNull(saved.progress)
        return saved
    }

    private fun toDomain(round: SkullKingBackupRound, player: (Long) -> PlayerId): SkullKingRoundRecord {
        requireDistinct(round.scores.map { it.player }) { "Deux scores pour un joueur" }
        return SkullKingRoundRecord(
            cards = round.cards,
            input = SkullKingRoundInput(
                players = round.scores.associate {
                    player(it.player) to SkullKingPlayerRound(it.bid, it.tricks, it.bonus)
                },
                krakenTrick = round.krakenTrick,
                whaleTrick = round.whaleTrick,
            ),
            inherited = round.inherited,
        )
    }
}
