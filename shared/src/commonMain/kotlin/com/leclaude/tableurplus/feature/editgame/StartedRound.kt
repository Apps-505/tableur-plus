package com.leclaude.tableurplus.feature.editgame

import kotlin.Boolean
import kotlin.String

/** Manche commencée : [text] dit ce que devient la saisie ; [erases] : la modification l'effacera. */
data class StartedRound(val text: String, val erases: Boolean)
