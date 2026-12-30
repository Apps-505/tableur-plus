package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.model.GameType

/** Nom du jeu au début des classes qui lui sont propres : « Papayoo » pour [GameType.PAPAYOO]. */
val GameType.codeName: String
    get() = name.split('_').joinToString("") { word -> word.lowercase().replaceFirstChar(Char::uppercase) }
