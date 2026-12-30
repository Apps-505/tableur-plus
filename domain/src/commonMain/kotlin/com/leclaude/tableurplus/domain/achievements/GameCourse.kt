package com.leclaude.tableurplus.domain.achievements

import com.leclaude.tableurplus.domain.counter.achievements.CounterAchievements
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.achievements.PapayooAchievements
import com.leclaude.tableurplus.domain.skullking.achievements.SkullKingAchievements
import com.leclaude.tableurplus.domain.skyjo.achievements.SkyjoAchievements

/**
 * Classement après une manche.
 *
 * @property played joueurs qui ont joué cette manche.
 * @property places place de chaque joueur présent, ex æquo compris.
 * @property inherited manche reprise d'une autre partie : ce qui s'y est passé compte dans celle-ci.
 */
data class RoundStanding(val played: Collection<PlayerId>, val places: Map<PlayerId, Int>, val inherited: Boolean)

/**
 * Déroulement d'une partie, tel que les succès le lisent, quel que soit le jeu.
 *
 * @property rounds classement après chaque manche.
 * @property totals scores finaux des joueurs encore présents.
 * @property smallestLead plus petit écart possible entre deux scores différents.
 */
data class GameCourse(val rounds: List<RoundStanding>, val totals: Map<PlayerId, Int>, val smallestLead: Int = 1) {

    /** Vrai si [player] était dernier à la moitié de la partie, sans que tous soient à égalité. */
    fun wasLastHalfway(player: PlayerId): Boolean =
        rounds.size >= MIN_ROUNDS_FOR_HALF && isLast(player, rounds[rounds.size / 2 - 1].places)

    /** Vrai si [player] a perdu plus de [MAX_PLACES_LOST] places pendant une manche jouée dans cette partie. */
    fun hasFallen(player: PlayerId): Boolean = rounds.zipWithNext().any { (before, after) ->
        !after.inherited && player in after.played && placesLost(player, before.places, after.places) > MAX_PLACES_LOST
    }

    /** Entre les seuls joueurs présents aux deux manches : une arrivée ou un départ ne fait perdre aucune place. */
    private fun placesLost(player: PlayerId, before: Map<PlayerId, Int>, after: Map<PlayerId, Int>): Int {
        if (player !in before) return 0
        val both = before.keys intersect after.keys
        return ahead(player, after, both) - ahead(player, before, both)
    }

    private fun ahead(player: PlayerId, places: Map<PlayerId, Int>, among: Set<PlayerId>): Int =
        among.count { places.getValue(it) < places.getValue(player) }

    companion object {
        /** En dessous, la moitié de la partie ne veut rien dire. */
        private const val MIN_ROUNDS_FOR_HALF = 4
        private const val MAX_PLACES_LOST = 3

        /** Dernière place, partagée ou non ; personne n'est dernier si tous sont à égalité. */
        fun isLast(player: PlayerId, places: Map<PlayerId, Int>): Boolean {
            val place = places[player] ?: return false
            return place > 1 && place == places.values.max()
        }

        /** Sans `else` : un jeu ajouté ne compile qu'une fois traité ici. */
        fun of(saved: SavedGame): GameCourse = when (saved) {
            is SavedGame.Papayoo -> PapayooAchievements.course(saved.game)
            is SavedGame.Skyjo -> SkyjoAchievements.course(saved.game)
            is SavedGame.Counter -> CounterAchievements.course(saved.game)
            is SavedGame.SkullKing -> SkullKingAchievements.course(saved.game)
        }

        /** Succès propres au jeu que [player] a mérités aux manches jouées dans cette partie. */
        fun ownAchievements(player: PlayerId, saved: SavedGame): Set<Achievement> = when (saved) {
            is SavedGame.Papayoo -> PapayooAchievements.of(player, saved.game)
            is SavedGame.Skyjo -> SkyjoAchievements.of(player, saved.game)
            is SavedGame.Counter -> emptySet()
            is SavedGame.SkullKing -> SkullKingAchievements.of(player, saved.game)
        }
    }
}
