package com.leclaude.tableurplus.feature.game

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.ui.format.score
import kotlin.Int
import kotlin.String

/** Joueur parti en cours de partie, avec son score au moment de son départ. */
data class DepartedRow(val playerId: PlayerId, val name: String, val colorIndex: Int, val total: Int)
