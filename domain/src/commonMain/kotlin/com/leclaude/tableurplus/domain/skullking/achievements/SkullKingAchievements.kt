package com.leclaude.tableurplus.domain.skullking.achievements

import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.achievements.GameCourse
import com.leclaude.tableurplus.domain.achievements.RoundStanding
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRanking
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame

/** Succès du Skull King (docs/REGLES.md, § 7 « Succès »). */
object SkullKingAchievements {
    /** Cartes distribuées, au moins, pour une mise à zéro réussie qui compte. */
    const val STOWAWAY_CARDS = 8

    /** Mises réussies de suite dans une partie. */
    const val METRONOME_ROUNDS = 5

    /** Plus petit bonus d'une manche qui compte. */
    const val JACKPOT_BONUS = 60

    /** Points perdus en une manche, au moins. */
    const val SHIPWRECK_LOSS = 80

    fun course(game: SkullKingSavedGame) = GameCourse(
        rounds = game.progress.rounds.map { round ->
            RoundStanding(
                played = game.setup.players,
                places = SkullKingRanking.of(round.totalsAfter).associate { it.player to it.place },
                inherited = round.record.inherited,
            )
        },
        totals = game.progress.totals,
        // Tous les scores sont des multiples de 10.
        smallestLead = SkullKingGameLimits.BONUS_STEP,
    )

    /** Succès mérités par [player] aux manches jouées dans [game], sans celles reprises d'une autre partie. */
    fun of(player: PlayerId, game: SkullKingSavedGame): Set<Achievement> {
        val rounds = game.progress.rounds.filter { player in it.results && !it.record.inherited }
        val lines = rounds.map { it.record.input.players.getValue(player) }
        val results = rounds.map { it.results.getValue(player) }
        val stowaway = rounds.zip(lines).any { (round, line) ->
            line.bid == 0 && line.isMade && round.record.cards >= STOWAWAY_CARDS
        }
        return setOfNotNull(
            Achievement.STOWAWAY.takeIf { stowaway },
            Achievement.METRONOME.takeIf {
                lines.windowed(METRONOME_ROUNDS).any { inARow -> inARow.all { it.isMade } }
            },
            Achievement.JACKPOT.takeIf { results.any { it.bonus >= JACKPOT_BONUS } },
            Achievement.SHIPWRECK.takeIf { results.any { it.score <= -SHIPWRECK_LOSS } },
        )
    }
}
