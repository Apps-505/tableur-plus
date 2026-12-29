package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.data.db.papayoo.PapayooVariantsColumns
import com.leclaude.tableurplus.data.db.papayoo.PapayooVariantsMapper
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEditing
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundRecord
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundScorer
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSetupChange
import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.flow.map

/** Parties de Papayoo : conversion entre le domaine et le fichier de sauvegarde. */
object PapayooBackupMapper {

    fun toBackup(game: PapayooSavedGame) = PapayooBackupGame(
        id = game.id,
        createdAt = game.createdAt,
        lastActivityAt = game.lastActivityAt,
        finishedAt = game.finish?.at,
        finishedManually = game.finish?.manual ?: false,
        sourceGameId = game.sourceGameId,
        target = game.target,
        seats = game.setup.players.map { it.value },
        firstDealer = game.setup.firstDealer.value,
        dealerRotation = game.setup.dealerRotation.name,
        variants = toBackup(game.setup.variants),
        rounds = game.records.map(::toBackup),
        draft = game.draft.takeIf { !it.isEmpty }?.let { draft ->
            PapayooBackupDraft(
                draft.papayooSuit?.name,
                draft.bets.map { (player, bet) -> PapayooBackupBet(player.value, bet) },
            )
        },
        changes = game.changes.map(::toBackup),
    )

    private fun toBackup(record: PapayooRoundRecord) = PapayooBackupRound(
        target = record.target,
        inherited = record.inherited,
        papayooSuit = record.input.papayooSuit?.name,
        papayooHolder = record.input.papayooHolder?.value,
        payooOneHolder = record.input.payooOneHolder?.value,
        papayooGiver = record.input.papayooGiver?.value,
        scores = record.input.trickPoints.map { (player, points) ->
            PapayooBackupScore(player.value, points, record.input.bets[player])
        },
    )

    private fun toBackup(change: PapayooSetupChange) = PapayooBackupChange(
        beforeRound = change.beforeRound,
        seats = change.setup.players.map { it.value },
        nextDealer = change.setup.firstDealer.value,
        dealerRotation = change.setup.dealerRotation.name,
        variants = toBackup(change.setup.variants),
        arrivals = change.arrivals.map { (player, score) -> BackupArrival(player.value, score) },
        previousTarget = change.previousTarget,
        target = change.target,
    )

    private fun toBackup(variants: PapayooVariants) = PapayooVariantsMapper.toColumns(variants).run {
        PapayooBackupVariants(
            grandSlam = grandSlam,
            payooOneBonus = payooOneBonus,
            betPenalty = betPenalty,
            betPenaltyPoints = betPenaltyPoints,
            passRotation = passRotation,
            passNoPassRound = passNoPassRound,
            exactScore = exactScore,
            revengePoints = revengePoints,
        )
    }

    /**
     * Partie vérifiée : elle est rejouée, chaque manche avec ses propres règles. [player] : joueur désigné par un
     * identifiant du fichier. Lève une [IllegalArgumentException] ou une [IllegalStateException] si elle est abîmée.
     */
    fun toDomain(game: PapayooBackupGame, player: (Long) -> PlayerId): PapayooSavedGame {
        require(game.target > 0) { "Cible invalide" }
        val saved = PapayooSavedGame(
            id = game.id,
            createdAt = game.createdAt,
            setup = PapayooGameSetup(
                players = game.seats.map(player),
                variants = toDomain(game.variants),
                firstDealer = player(game.firstDealer),
                dealerRotation = PapayooDealerRotation.valueOf(game.dealerRotation),
            ),
            records = game.rounds.map { toDomain(it, player) },
            target = game.target,
            finish = game.finishedAt?.let { PapayooFinishState(it, game.finishedManually) },
            sourceGameId = game.sourceGameId,
            lastActivityAt = maxOf(game.lastActivityAt, game.createdAt),
            changes = game.changes.map { toDomain(it, player) },
            draft = game.draft?.let { toDomain(it, player) } ?: PapayooRoundDraft.EMPTY,
        )
        saved.progress.rounds.forEach { round ->
            val errors = PapayooRoundScorer.validate(round.record.input, round.rules.players, round.rules.variants)
            require(errors.isEmpty()) { "Manche ${round.rules.number} : $errors" }
        }
        // Début de manche refusé par les règles de la manche (joueur absent, pas de pari) : la partie reste valable.
        return saved.copy(draft = PapayooGameEditing.playableDraft(saved))
    }

    private fun toDomain(round: PapayooBackupRound, player: (Long) -> PlayerId): PapayooRoundRecord {
        requireDistinct(round.scores.map { it.player }) { "Deux scores pour un joueur" }
        return PapayooRoundRecord(
            input = PapayooRoundInput(
                trickPoints = round.scores.associate { player(it.player) to it.trickPoints },
                papayooSuit = round.papayooSuit?.let(PapayooSuit::valueOf),
                papayooHolder = round.papayooHolder?.let(player),
                payooOneHolder = round.payooOneHolder?.let(player),
                bets = round.scores.mapNotNull { score -> score.bet?.let { player(score.player) to it } }.toMap(),
                papayooGiver = round.papayooGiver?.let(player),
            ),
            target = round.target,
            inherited = round.inherited,
        )
    }

    private fun toDomain(draft: PapayooBackupDraft, player: (Long) -> PlayerId) = PapayooRoundDraft(
        papayooSuit = draft.papayooSuit?.let(PapayooSuit::valueOf),
        bets = draft.bets.associate { player(it.player) to it.bet },
    )

    private fun toDomain(change: PapayooBackupChange, player: (Long) -> PlayerId) = PapayooSetupChange(
        beforeRound = change.beforeRound,
        setup = PapayooGameSetup(
            players = change.seats.map(player),
            variants = toDomain(change.variants),
            firstDealer = player(change.nextDealer),
            dealerRotation = PapayooDealerRotation.valueOf(change.dealerRotation),
        ),
        arrivals = change.arrivals.associate { player(it.player) to it.score },
        previousTarget = change.previousTarget,
        target = change.target,
    )

    private fun toDomain(variants: PapayooBackupVariants): PapayooVariants = PapayooVariantsMapper.toDomain(
        PapayooVariantsColumns(
            grandSlam = variants.grandSlam,
            payooOneBonus = variants.payooOneBonus,
            betPenalty = variants.betPenalty,
            betPenaltyPoints = variants.betPenaltyPoints,
            passRotation = variants.passRotation,
            passNoPassRound = variants.passNoPassRound,
            exactScore = variants.exactScore,
            revengePoints = variants.revengePoints,
        ),
    )
}
