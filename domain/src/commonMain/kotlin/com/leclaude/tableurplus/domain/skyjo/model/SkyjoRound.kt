package com.leclaude.tableurplus.domain.skyjo.model

import com.leclaude.tableurplus.domain.model.PlayerId

/** Saisie d'une manche : score des cartes de chaque joueur en jeu, avant bonus ou doublement, et joueur qui a fermé. */
data class SkyjoRoundInput(val scores: Map<PlayerId, Int>, val closer: PlayerId)

/** Issue de la fermeture pour un joueur. */
enum class SkyjoClosing { NONE, SUCCESS, FAILURE }

/** Correction appliquée au total après la manche. */
enum class SkyjoAdjustment { NONE, RESCUE, MILESTONE }

/** Résultat d'une manche pour un joueur. */
data class SkyjoPlayerRound(
    /** Score saisi. */
    val cards: Int,
    /** Score retenu, après bonus ou doublement. */
    val score: Int,
    val closing: SkyjoClosing,
    val adjustment: SkyjoAdjustment,
    val totalBefore: Int,
    val totalAfter: Int,
    val eliminated: Boolean,
)
