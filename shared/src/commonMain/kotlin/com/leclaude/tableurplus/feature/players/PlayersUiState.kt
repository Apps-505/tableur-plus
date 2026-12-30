package com.leclaude.tableurplus.feature.players

import com.leclaude.tableurplus.core.trySave
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.repository.CounterNameError
import com.leclaude.tableurplus.domain.repository.PlayerNameError
import com.leclaude.tableurplus.domain.repository.SeriesNameError
import kotlinx.coroutines.flow.map
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map

/** [colorIndex] : couleur de la pastille, tirée de l'identifiant pour ne jamais changer. */
data class PlayerRowUi(
    val id: PlayerId,
    val name: String,
    val icon: String,
    val colorIndex: Int,
    val gamesPlayed: Int,
    val wins: Int = 0,
) {
    /** Seul un joueur sans aucune partie se supprime. */
    val canBeDeleted: Boolean get() = gamesPlayed == 0
}

/** Fenêtre ouverte au-dessus de la liste. */
sealed interface PlayerEditor {
    data object New : PlayerEditor

    data class Edit(val player: PlayerRowUi) : PlayerEditor
}

/** Nom refusé, affiché sous le champ. */
sealed interface NameError {
    data object Blank : NameError

    data class Taken(val name: String) : NameError

    /** Le nom convient, mais l'enregistrement a échoué. */
    data object NotSaved : NameError
}

/** Message à afficher pour un nom de joueur, de série ou de compteur refusé ; toute autre erreur est relancée. */
private fun nameErrorOf(error: Throwable): NameError = when (error) {
    is PlayerNameError.Blank, is SeriesNameError.Blank, is CounterNameError.Blank -> NameError.Blank
    is PlayerNameError.AlreadyUsed -> NameError.Taken(error.name)
    is SeriesNameError.AlreadyUsed -> NameError.Taken(error.name)
    is CounterNameError.AlreadyUsed -> NameError.Taken(error.name)
    else -> throw error
}

/** Enregistre un nom avec [save]. Renvoie l'erreur à montrer dans la fenêtre, qui reste ouverte ; null : enregistré. */
internal suspend fun saveName(save: suspend () -> Result<*>): NameError? {
    var refused: NameError? = null
    val done = trySave { save().onFailure { refused = nameErrorOf(it) } }
    return if (done) refused else NameError.NotSaved
}

/** [rankingLeaders] : premiers du classement, vide si personne n'est classé ; null sans aucune partie terminée. */
data class PlayersUiState(
    val loading: Boolean = true,
    val players: List<PlayerRowUi> = emptyList(),
    val editor: PlayerEditor? = null,
    val nameError: NameError? = null,
    val rankingLeaders: List<String>? = null,
)

/** Lignes de la liste, dans l'ordre alphabétique donné par le dépôt. */
fun playerRows(
    players: List<Player>,
    gameCounts: Map<PlayerId, Int>,
    wins: Map<PlayerId, Int> = emptyMap(),
): List<PlayerRowUi> = players.map {
    PlayerRowUi(
        id = it.id,
        name = it.name,
        icon = it.icon,
        colorIndex = (it.id.value - 1).toInt(),
        gamesPlayed = gameCounts[it.id] ?: 0,
        wins = wins[it.id] ?: 0,
    )
}
