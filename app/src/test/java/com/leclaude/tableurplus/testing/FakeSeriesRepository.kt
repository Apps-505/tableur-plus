package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.repository.SeriesNameError
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.series.SeriesChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Faux dépôt en mémoire pour les séries de [game]. */
class FakeSeriesRepository(
    initial: List<Series> = emptyList(),
    private val game: PlayedGame = PlayedGame(GameType.SKYJO),
) : SeriesRepository {
    val series = MutableStateFlow(initial)

    /** Fait échouer tous les enregistrements. */
    var failing = false

    override fun observeSeries(): Flow<List<Series>> = series

    override suspend fun setSeries(gameId: Long, choice: SeriesChoice) {
        val next = (series.value.maxOfOrNull { it.id } ?: 0) + 1
        val created = choice.created.mapIndexed { index, name -> Series(next + index, game, name, setOf(gameId)) }
        replace(
            series.value.map {
                it.copy(gameIds = if (it.id in choice.existing) it.gameIds + gameId else it.gameIds - gameId)
            } + created,
        )
    }

    override suspend fun addGames(seriesId: Long, gameIds: Set<Long>) =
        update(seriesId) { it.copy(gameIds = it.gameIds + gameIds) }

    override suspend fun removeGame(seriesId: Long, gameId: Long) =
        update(seriesId) { it.copy(gameIds = it.gameIds - gameId) }

    override suspend fun rename(seriesId: Long, name: String): Result<Unit> {
        val error = when {
            name.isBlank() -> SeriesNameError.Blank()
            series.value.any { it.name == name && it.id != seriesId } -> SeriesNameError.AlreadyUsed(name)
            else -> null
        }
        if (error == null) update(seriesId) { it.copy(name = name) }
        return error?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    override suspend fun delete(seriesId: Long) = replace(series.value.filter { it.id != seriesId })

    private fun update(seriesId: Long, change: (Series) -> Series) =
        replace(series.value.map { if (it.id == seriesId) change(it) else it })

    private fun replace(all: List<Series>) {
        check(!failing) { "Enregistrement refusé par le test" }
        series.value = all.filter { it.gameIds.isNotEmpty() }
    }
}
