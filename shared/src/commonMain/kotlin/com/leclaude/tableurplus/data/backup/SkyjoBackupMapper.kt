package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.data.db.skyjo.SkyjoSettingsColumns
import com.leclaude.tableurplus.data.db.skyjo.SkyjoSettingsMapper
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundScorer
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.flow.map
import kotlinx.datetime.number

/** Parties de Skyjo : conversion entre le domaine et le fichier de sauvegarde. */
object SkyjoBackupMapper {

    fun toBackup(game: SkyjoSavedGame) = SkyjoBackupGame(
        id = game.id,
        createdAt = game.createdAt,
        lastActivityAt = game.lastActivityAt,
        finishedAt = game.finish?.at,
        finishedManually = game.finish?.manual ?: false,
        sourceGameId = game.sourceGameId,
        seats = game.setup.players.map { it.value },
        settings = toBackup(game.setup.settings),
        rounds = game.records.map { record ->
            SkyjoBackupRound(
                closer = record.input.closer.value,
                inherited = record.inherited,
                scores = record.input.scores.map { (player, cards) -> SkyjoBackupScore(player.value, cards) },
            )
        },
        usedKits = game.usedKits.map { it.value },
        changes = game.changes.map { change ->
            SkyjoBackupChange(
                beforeRound = change.beforeRound,
                seats = change.setup.players.map { it.value },
                settings = toBackup(change.setup.settings),
                arrivals = change.arrivals.map { (player, score) -> BackupArrival(player.value, score) },
            )
        },
    )

    private fun toBackup(settings: SkyjoGameSettings) = SkyjoSettingsMapper.toColumns(settings).run {
        SkyjoBackupSettings(
            pointLimit = pointLimit,
            maxRounds = maxRounds,
            closingBonus = closingBonus,
            rescue = rescue,
            milestoneBonus = milestoneBonus,
            survival = survival,
            rescueKit = rescueKit,
            identicalRow = identicalRow,
            straight = straight,
            gambler = gambler,
            gamblerOnLastTurn = gamblerOnLastTurn,
            doubleDiscard = doubleDiscard,
            meFirst = meFirst,
        )
    }

    /**
     * Partie vérifiée : elle est rejouée, chaque manche avec ses propres règles. [player] : joueur désigné par un
     * identifiant du fichier. Lève une [IllegalArgumentException] ou une [IllegalStateException] si elle est abîmée.
     */
    fun toDomain(game: SkyjoBackupGame, player: (Long) -> PlayerId): SkyjoSavedGame {
        val saved = SkyjoSavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = SkyjoGameSetup(game.seats.map(player), toDomain(game.settings)),
            records = game.rounds.map { toDomain(it, player) },
            finish = game.finishedAt?.let { SkyjoFinishState(it, game.finishedManually) },
            sourceGameId = game.sourceGameId,
            usedKits = game.usedKits.map(player).toSet(),
            lastActivityAt = maxOf(game.lastActivityAt, game.createdAt),
            changes = game.changes.map { change ->
                SkyjoSetupChange(
                    beforeRound = change.beforeRound,
                    setup = SkyjoGameSetup(change.seats.map(player), toDomain(change.settings)),
                    arrivals = change.arrivals.associate { player(it.player) to it.score },
                )
            },
        )
        saved.progress.rounds.forEach { round ->
            val errors = SkyjoRoundScorer.validate(round.record.input, round.rules.players)
            require(errors.isEmpty()) { "Manche ${round.number} : $errors" }
        }
        return saved
    }

    private fun toDomain(round: SkyjoBackupRound, player: (Long) -> PlayerId): SkyjoRoundRecord {
        requireDistinct(round.scores.map { it.player }) { "Deux scores pour un joueur" }
        val scores = round.scores.associate { player(it.player) to it.cards }
        return SkyjoRoundRecord(SkyjoRoundInput(scores, player(round.closer)), round.inherited)
    }

    private fun toDomain(settings: SkyjoBackupSettings): SkyjoGameSettings = SkyjoSettingsMapper.toDomain(
        SkyjoSettingsColumns(
            pointLimit = settings.pointLimit,
            maxRounds = settings.maxRounds,
            closingBonus = settings.closingBonus,
            rescue = settings.rescue,
            milestoneBonus = settings.milestoneBonus,
            survival = settings.survival,
            rescueKit = settings.rescueKit,
            identicalRow = settings.identicalRow,
            straight = settings.straight,
            gambler = settings.gambler,
            gamblerOnLastTurn = settings.gamblerOnLastTurn,
            doubleDiscard = settings.doubleDiscard,
            meFirst = settings.meFirst,
        ),
    )
}
