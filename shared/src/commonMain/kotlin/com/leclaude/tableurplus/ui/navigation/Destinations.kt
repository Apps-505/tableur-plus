package com.leclaude.tableurplus.ui.navigation

import com.leclaude.tableurplus.feature.newgame.NewGameSeries
import com.leclaude.tableurplus.feature.newgame.NewGameStart
import com.leclaude.tableurplus.feature.stats.StatsArguments
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.Boolean
import kotlin.Long
import kotlin.String

/** Destinations de l'application. Leur nom de série est l'adresse affichée par le navigateur (version web). */
@Serializable
@SerialName("accueil")
data object HomeDestination

@Serializable
@SerialName("historique")
data object HistoryDestination

@Serializable
@SerialName("joueurs")
data object PlayersDestination

@Serializable
@SerialName("classement")
data object RankingDestination

/** [selectedGame] : jeu affiché à l'ouverture, tous par défaut. */
@Serializable
@SerialName("joueur")
data class PlayerStatsDestination(val playerId: Long, val selectedGame: String = StatsArguments.ALL_GAMES)

/** Succès d'un joueur. */
@Serializable
@SerialName("succes")
data class AchievementsDestination(val playerId: Long)

/** Statistiques comparées des joueurs d'une partie de [game]. */
@Serializable
@SerialName("statistiques")
data class CompareStatsDestination(val game: String, val gameId: Long)

/**
 * [seriesId] : série dont on joue la « Partie suivante ». [game] et [gameId] : partie dont on reprend les réglages,
 * à la place de la dernière.
 */
@Serializable
@SerialName("nouvelle-partie")
data class NewGameDestination(
    val seriesId: Long = NewGameSeries.NO_SERIES,
    val game: String = NewGameStart.NO_GAME,
    val gameId: Long = 0,
)

@Serializable
@SerialName("serie")
data class SeriesDestination(val seriesId: Long)

// Les noms des propriétés sont ceux que lisent les ViewModels.
@Serializable
@SerialName("papayoo")
data class PapayooGameDestination(val gameId: Long)

@Serializable
@SerialName("papayoo-manche")
data class PapayooRoundStartDestination(val gameId: Long)

/** [correction] : corriger la dernière manche au lieu d'en saisir une nouvelle. */
@Serializable
@SerialName("papayoo-saisie")
data class PapayooRoundEntryDestination(val gameId: Long, val correction: Boolean = false)

@Serializable
@SerialName("papayoo-modifier")
data class PapayooEditGameDestination(val gameId: Long)

@Serializable
@SerialName("skyjo")
data class SkyjoGameDestination(val gameId: Long)

/** [correction] : corriger la dernière manche au lieu d'en saisir une nouvelle. */
@Serializable
@SerialName("skyjo-saisie")
data class SkyjoRoundEntryDestination(val gameId: Long, val correction: Boolean = false)

@Serializable
@SerialName("skyjo-modifier")
data class SkyjoEditGameDestination(val gameId: Long)

@Serializable
@SerialName("compteur")
data class CounterGameDestination(val gameId: Long)

/** [correction] : corriger la dernière manche au lieu d'en saisir une nouvelle. */
@Serializable
@SerialName("compteur-saisie")
data class CounterRoundEntryDestination(val gameId: Long, val correction: Boolean = false)

@Serializable
@SerialName("compteur-modifier")
data class CounterEditGameDestination(val gameId: Long)

@Serializable
@SerialName("skull-king")
data class SkullKingGameDestination(val gameId: Long)

/** [correction] : corriger la dernière manche au lieu d'en saisir une nouvelle. */
@Serializable
@SerialName("skull-king-saisie")
data class SkullKingRoundEntryDestination(val gameId: Long, val correction: Boolean = false)
