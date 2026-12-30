package com.leclaude.tableurplus.domain.achievements

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder

/** Palier [step] (à partir de 1) d'un succès, obtenu à la partie [gameId], finie à la date [at]. */
data class AchievementUnlock(val achievement: Achievement, val step: Int, val gameId: Long, val at: Long)

/**
 * Succès d'un joueur (docs/REGLES.md, § 7 « Succès »).
 *
 * Calculés à partir de toutes ses parties, jamais enregistrés : supprimer ou corriger une partie peut en retirer un.
 *
 * @property unlocks paliers obtenus, du plus ancien au plus récent.
 * @property counts avancement de chaque succès, comparé à [Achievement.steps].
 */
data class PlayerAchievements(val unlocks: List<AchievementUnlock>, val counts: Map<Achievement, Int>) {

    /** Paliers obtenus de [achievement], dans l'ordre. */
    fun of(achievement: Achievement): List<AchievementUnlock> = unlocks.filter { it.achievement == achievement }

    companion object {
        fun of(player: PlayerId, games: List<SavedGame>): PlayerAchievements {
            val career = Career(player)
            games
                .filter { it.finishedAt != null && player in it.allPlayers }
                .map { it to GameCourse.of(it) }
                .filter { (_, course) -> course.rounds.isNotEmpty() }
                .sortedWith(compareBy({ (game, _) -> game.finishedAt }, { (game, _) -> game.createdAt }))
                .forEach { (game, course) -> career.add(game, course) }
            return PlayerAchievements(career.unlocks, career.counts)
        }
    }
}

/** Parcours de [player], une partie terminée après l'autre. */
private class Career(private val player: PlayerId) {
    val counts = mutableMapOf<Achievement, Int>()
    val unlocks = mutableListOf<AchievementUnlock>()

    /** Succès comptés d'une partie à l'autre, notés par [addUp]. */
    private val addedUp = mutableSetOf<Achievement>()
    private val gamesWon = mutableSetOf<PlayedGame>()
    private var streak = 0
    private var wasLast = false

    fun add(game: SavedGame, course: GameCourse) {
        val isCopy = game.sourceGameId != null
        // Parti en cours de partie : la partie ne compte pas pour lui, sauf ce qu'il a fait à ses manches.
        val stayed = player in game.places
        if (stayed) {
            if (!isCopy) resultsOf(game, course).forEach(::reach)
            count(game)
        }
        if (course.hasFallen(player)) reach(Achievement.FREE_FALL)
        GameCourse.ownAchievements(player, game).forEach(::reach)
        unlock(game, onlyRounds = isCopy || !stayed)
    }

    /** Succès dus au résultat de la partie elle-même ; à lire avant [count], qui oublie la partie précédente. */
    private fun resultsOf(game: SavedGame, course: GameCourse): List<Achievement> {
        if (game.places.getValue(player) != 1) return emptyList()
        return listOfNotNull(
            Achievement.COMEBACK.takeIf { course.wasLastHalfway(player) },
            Achievement.BUZZER_BEATER.takeIf { isBarelyAhead(course, game.scoreOrder) },
            Achievement.GUESS_WHO.takeIf { wasLast },
        )
    }

    private fun isBarelyAhead(course: GameCourse, order: ScoreOrder): Boolean {
        val second = (course.totals - player).values.minWithOrNull(order.bestFirst()) ?: return false
        return order.lead(course.totals.getValue(player), second) == course.smallestLead
    }

    /** Victoires, parties terminées et séries : les copies comptent aussi. */
    private fun count(game: SavedGame) {
        val won = game.places.getValue(player) == 1
        streak = if (won) streak + 1 else 0
        if (won) gamesWon += game.played
        wasLast = GameCourse.isLast(player, game.places)
        addUp(Achievement.REGULAR, counted(Achievement.REGULAR) + 1)
        addUp(Achievement.CROWNS, counted(Achievement.CROWNS) + if (won) 1 else 0)
        addUp(Achievement.HAT_TRICK, maxOf(counted(Achievement.HAT_TRICK), streak))
        addUp(Achievement.VERSATILE, gamesWon.size)
    }

    private fun addUp(achievement: Achievement, count: Int) {
        counts[achievement] = count
        addedUp += achievement
    }

    private fun counted(achievement: Achievement): Int = counts[achievement] ?: 0

    private fun reach(achievement: Achievement) {
        counts[achievement] = 1
    }

    /**
     * Note les paliers atteints et pas encore obtenus. [onlyRounds] : la partie ne donne que des succès de manche ;
     * un palier de victoires atteint par une copie attend la partie suivante.
     */
    private fun unlock(game: SavedGame, onlyRounds: Boolean) {
        val at = game.finishedAt ?: return
        Achievement.entries.filterNot { onlyRounds && it in addedUp }.forEach { achievement ->
            val done = unlocks.count { it.achievement == achievement }
            val reached = achievement.steps.count { it <= counted(achievement) }
            for (step in done + 1..reached) unlocks += AchievementUnlock(achievement, step, game.id, at)
        }
    }
}
