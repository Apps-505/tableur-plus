package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooFinishState
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame

/** Parties terminées qui donnent des succès à Camille, première des joueurs d'exemple. */
object AchievementSamples {
    private const val START = 1_766_200_000_000
    private const val DAY = 86_400_000L

    /** Fin de la partie [number] : une par jour. */
    fun end(number: Int): Long = START + number * DAY

    /** Camille finit dernière, avec une fermeture ratée à 50 points (Analyste). */
    val lost: SkyjoSavedGame = skyjo(1, SkyjoGames.round(25, 5, 9, 12))

    /** Camille gagne d'un point, avec des cartes sous zéro : Couronnes, Sur le fil, Guess who's back et Sang-froid. */
    val won: SkyjoSavedGame = skyjo(2, SkyjoGames.round(-3, 12, -2, 9))

    /** Camille gagne avec un Grand Chelem : Razzia et Touche-à-tout. */
    val papayoo: PapayooSavedGame = SampleGames.game(listOf(SampleGames.round(250, 0, 0, 0, 0, payooOne = 0)), id = 3)
        .let { it.copy(createdAt = end(3), finish = PapayooFinishState(end(3), manual = true)) }

    /** Dix victoires de plus : Passe de trois, argent de Couronnes et bronze de Pilier de table. */
    val streak: List<SkyjoSavedGame> = (4..13).map { skyjo(it, SkyjoGames.round(1, 12, 15, 9)) }

    val all: List<SavedGame> = savedGames(listOf(papayoo), listOf(lost, won) + streak)

    private fun skyjo(number: Int, round: SkyjoRoundInput) =
        SkyjoGames.game(SkyjoGameMode.CLASSIC.settings, round).copy(
            id = number.toLong(),
            createdAt = end(number),
            finish = SkyjoFinishState(end(number), manual = true),
        )
}
