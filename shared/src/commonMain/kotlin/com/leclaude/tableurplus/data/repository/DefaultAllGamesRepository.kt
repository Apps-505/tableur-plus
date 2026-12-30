package com.leclaude.tableurplus.data.repository

import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.repository.AllGamesRepository
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.domain.repository.PapayooRepository
import com.leclaude.tableurplus.domain.repository.SkullKingRepository
import com.leclaude.tableurplus.domain.repository.SkyjoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class DefaultAllGamesRepository(
    private val papayooRepository: PapayooRepository,
    private val skyjoRepository: SkyjoRepository,
    private val counterRepository: CounterRepository,
    private val skullKingRepository: SkullKingRepository,
) : AllGamesRepository {

    override fun observeGames(): Flow<List<SavedGame>> =
        combine(GameType.entries.map(::gamesOf)) { games -> games.toList().flatten() }

    /** Sans `else` : un jeu oublié ne compile pas. */
    private fun gamesOf(type: GameType): Flow<List<SavedGame>> = when (type) {
        GameType.PAPAYOO -> papayooRepository.observeGames().map { it.map(SavedGame::Papayoo) }
        GameType.SKYJO -> skyjoRepository.observeGames().map { it.map(SavedGame::Skyjo) }
        GameType.COUNTER -> counterRepository.observeGames().map { it.map(SavedGame::Counter) }
        GameType.SKULL_KING -> skullKingRepository.observeGames().map { it.map(SavedGame::SkullKing) }
    }
}
