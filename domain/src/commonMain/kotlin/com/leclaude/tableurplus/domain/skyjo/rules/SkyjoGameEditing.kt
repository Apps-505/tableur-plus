package com.leclaude.tableurplus.domain.skyjo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameLimits
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import kotlin.math.roundToInt

/**
 * Paramètres demandés pour la suite d'une partie.
 *
 * @property players joueurs présents, dans l'ordre autour de la table, éliminés compris.
 * @property arrivals score de départ des joueurs qui arrivent ou reviennent.
 */
data class SkyjoGameEdit(
    val players: List<PlayerId>,
    val settings: SkyjoGameSettings,
    val arrivals: Map<PlayerId, Int> = emptyMap(),
)

/** Erreurs d'une modification de partie. */
sealed interface SkyjoEditError {
    data object PlayerCount : SkyjoEditError

    /** Score d'arrivée manquant, ou donné à un joueur déjà présent. */
    data object Arrivals : SkyjoEditError

    /** La partie s'arrêterait aussitôt : la limite doit valoir au moins [minimum]. */
    data class LimitTooLow(val minimum: Int) : SkyjoEditError

    /** Le nombre de manches est déjà atteint : il doit valoir au moins [minimum]. */
    data class TooFewRounds(val minimum: Int) : SkyjoEditError
}

/**
 * Règles de modification et de reprise d'une partie commencée (docs/REGLES.md, « Skyjo »).
 *
 * Une modification vaut à partir de la prochaine manche. Si un changement est déjà prévu pour cette manche, la nouvelle
 * modification le remplace : elle se calcule toujours depuis l'état d'avant ce changement, la « base ».
 */
object SkyjoGameEditing {

    /** Partie telle qu'avant le changement prévu pour la prochaine manche : base d'une modification. */
    fun base(game: SkyjoSavedGame): SkyjoSavedGame =
        game.copy(changes = game.changes.filter { it.beforeRound <= game.records.size })

    /** Score d'arrivée proposé : moyenne des totaux des joueurs en jeu, arrondie à l'entier le plus proche. */
    fun defaultArrivalScore(base: SkyjoGameProgress): Int =
        base.nextRound.players.map(base.totals::getValue).average().roundToInt()

    fun validate(edit: SkyjoGameEdit, game: SkyjoSavedGame): List<SkyjoEditError> {
        val base = base(game)
        val present = base.progress.setup.players
        val structural = buildList {
            if (edit.players.size !in SkyjoGameLimits.PLAYERS || edit.players.distinct().size != edit.players.size) {
                add(SkyjoEditError.PlayerCount)
            }
            if (edit.arrivals.keys != edit.players.filterNot { it in present }.toSet()) add(SkyjoEditError.Arrivals)
        }
        return structural.ifEmpty { endErrors(edit, base) }
    }

    /**
     * Changement à enregistrer pour la prochaine manche, ou null si la modification ne change rien
     * par rapport à la base (le changement prévu est alors supprimé).
     */
    fun change(edit: SkyjoGameEdit, game: SkyjoSavedGame): SkyjoSetupChange? {
        val errors = validate(edit, game)
        require(errors.isEmpty()) { "Modification invalide : $errors" }
        val change = toChange(edit, game)
        return change.takeIf { it.setup != base(game).progress.setup }
    }

    /** Modification qui ne change que la fin de partie : reprise ou copie d'une partie terminée. */
    fun withEnd(game: SkyjoSavedGame, end: SkyjoGameEnd): SkyjoGameEdit {
        val setup = game.progress.setup
        val pending = game.changes.firstOrNull { it.beforeRound == game.records.size + 1 }
        return SkyjoGameEdit(setup.players, setup.settings.copy(end = end), pending?.arrivals.orEmpty())
    }

    /** Plus petite limite de points qui laisse la partie de [edit] continuer. */
    fun minimumLimit(edit: SkyjoGameEdit, game: SkyjoSavedGame): Int = minimumLimitFrom(edit, base(game))

    private fun endErrors(edit: SkyjoGameEdit, base: SkyjoSavedGame): List<SkyjoEditError> = buildList {
        val maxRounds = edit.settings.end.maxRounds
        if (maxRounds != null && maxRounds <= base.records.size) add(SkyjoEditError.TooFewRounds(base.records.size + 1))
        if (edit.settings.pointLimit != null && !limitFits(edit, base)) {
            add(SkyjoEditError.LimitTooLow(minimumLimitFrom(edit, base)))
        }
    }

    private fun minimumLimitFrom(edit: SkyjoGameEdit, base: SkyjoSavedGame): Int =
        generateSequence(SkyjoGameLimits.POINT_LIMIT_STEP) { it + SkyjoGameLimits.POINT_LIMIT_STEP }.first { limit ->
            limitFits(edit.copy(settings = edit.settings.copy(end = SkyjoGameEnd.PointLimit(limit))), base)
        }

    /** Vrai si la partie continue avec la limite de [edit], sans tenir compte du nombre de manches. */
    private fun limitFits(edit: SkyjoGameEdit, base: SkyjoSavedGame): Boolean {
        val limit = checkNotNull(edit.settings.pointLimit)
        val unlimited = edit.copy(settings = edit.settings.copy(end = SkyjoGameEnd.PointLimit(limit)))
        val after = SkyjoGameEngine.progress(base.setup, base.records, base.changes + toChange(unlimited, base))
        // Avec Survie, un joueur en jeu peut être à la limite exacte, jamais au-delà.
        return !after.isOver && after.nextRound.players.all { after.totals.getValue(it) <= limit }
    }

    private fun toChange(edit: SkyjoGameEdit, game: SkyjoSavedGame) =
        SkyjoSetupChange(game.records.size + 1, SkyjoGameSetup(edit.players, edit.settings), edit.arrivals)
}
