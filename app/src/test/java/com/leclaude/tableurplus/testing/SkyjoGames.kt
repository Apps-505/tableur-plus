package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.skyjo.model.GameMode
import com.leclaude.tableurplus.domain.skyjo.model.RoundInput
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.GameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.RoundRecord
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.testing.SampleGames.ids
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlin.Int

/** Parties de Skyjo d'exemple, avec les joueurs de [SampleGames]. */
object SkyjoGames {
    /** Scores dans l'ordre des joueurs ; [closer] : place du joueur qui a fermé. */
    fun round(vararg scores: Int, closer: Int = 0) = RoundInput(ids.zip(scores.toList()).toMap(), ids[closer])

    fun game(settings: SkyjoGameSettings, vararg rounds: RoundInput, playerCount: Int = 4) = SkyjoSavedGame(
        id = 1,
        createdAt = 1_766_200_000_000,
        setup = GameSetup(ids.take(playerCount), settings),
        records = rounds.map { RoundRecord(it) },
        finish = null,
    )

    /** Partie Skyjobar : palier, fermeture ratée, sauvetage et kit y figurent. */
    fun skyjobar() = game(
        GameMode.SKYJOBAR.settings,
        round(4, 25, 31, 18),
        round(12, 38, 9, 27, closer = 3),
        round(20, 17, 14, 11, closer = 3),
        round(8, 25, -3, 22, closer = 2),
    )

    /** Partie Survie : Paul est sorti. */
    fun survival() = game(
        GameMode.SURVIVAL.settings,
        round(6, 52, 31, 18),
        round(12, 58, 9, 28),
        round(22, 0, 17, 9).let { it.copy(scores = it.scores - ids[1]) },
    )
}
