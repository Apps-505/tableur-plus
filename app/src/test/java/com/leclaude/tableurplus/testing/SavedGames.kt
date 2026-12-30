package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame

/** Parties de tous les jeux, dans l'ordre où la lecture commune les donne. */
fun savedGames(
    papayoo: List<PapayooSavedGame> = emptyList(),
    skyjo: List<SkyjoSavedGame> = emptyList(),
    counter: List<CounterSavedGame> = emptyList(),
    skullKing: List<SkullKingSavedGame> = emptyList(),
): List<SavedGame> = papayoo.map(SavedGame::Papayoo) + skyjo.map(SavedGame::Skyjo) + counter.map(SavedGame::Counter) +
    skullKing.map(SavedGame::SkullKing)
