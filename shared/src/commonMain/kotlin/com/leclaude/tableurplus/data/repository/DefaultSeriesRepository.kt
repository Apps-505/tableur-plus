package com.leclaude.tableurplus.data.repository

import androidx.room3.withWriteTransaction
import com.leclaude.tableurplus.data.db.NO_COUNTER
import com.leclaude.tableurplus.data.db.SeriesEntity
import com.leclaude.tableurplus.data.db.SeriesGameEntity
import com.leclaude.tableurplus.data.db.SeriesWithGames
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.repository.SeriesNameError
import com.leclaude.tableurplus.domain.repository.SeriesRepository
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.series.SeriesChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DefaultSeriesRepository(private val database: TableurPlusDatabase) : SeriesRepository {

    private val seriesDao = database.seriesDao()
    private val gameDao = database.gameDao()

    override fun observeSeries(): Flow<List<Series>> =
        seriesDao.observeAll().map { it.mapNotNull(SeriesWithGames::toDomain) }

    override suspend fun setSeries(gameId: Long, choice: SeriesChoice) = database.withWriteTransaction {
        val game = playedGame(gameId)
        val created = choice.created.map { idOf(game, it) }
        choice.existing.forEach { requireSameGame(it, game) }
        seriesDao.removeFromAll(gameId)
        seriesDao.addGames((choice.existing + created).map { SeriesGameEntity(it, gameId) })
        seriesDao.deleteEmpty()
    }

    override suspend fun addGames(seriesId: Long, gameIds: Set<Long>) = database.withWriteTransaction {
        gameIds.forEach { requireSameGame(seriesId, playedGame(it)) }
        seriesDao.addGames(gameIds.map { SeriesGameEntity(seriesId, it) })
    }

    override suspend fun removeGame(seriesId: Long, gameId: Long) = database.withWriteTransaction {
        seriesDao.removeGame(seriesId, gameId)
        seriesDao.deleteEmpty()
    }

    override suspend fun rename(seriesId: Long, name: String): Result<Unit> = database.withWriteTransaction {
        val series = requireNotNull(seriesDao.get(seriesId)) { "Série $seriesId introuvable" }
        val cleaned = PlayerNames.clean(name)
        val owner = seriesDao.findByKey(series.type, series.counterId, PlayerNames.key(cleaned))
        when {
            cleaned.isEmpty() -> Result.failure(SeriesNameError.Blank())

            owner != null && owner.id != seriesId -> Result.failure(SeriesNameError.AlreadyUsed(owner.name))

            else -> {
                seriesDao.rename(seriesId, cleaned, PlayerNames.key(cleaned))
                Result.success(Unit)
            }
        }
    }

    override suspend fun delete(seriesId: Long) = seriesDao.delete(seriesId)

    /** Jeu d'une série ou d'une partie : son type et, pour un compteur, lequel. */
    private data class SeriesOwner(val type: String, val counterId: Long)

    private suspend fun playedGame(gameId: Long) = SeriesOwner(
        type = requireNotNull(gameDao.get(gameId)) { "Partie $gameId introuvable" }.type,
        counterId = database.counterDao().counterOf(gameId) ?: NO_COUNTER,
    )

    private suspend fun requireSameGame(seriesId: Long, game: SeriesOwner) {
        val series = requireNotNull(seriesDao.get(seriesId)) { "Série $seriesId introuvable" }
        require(SeriesOwner(series.type, series.counterId) == game) {
            "La série « ${series.name} » est celle d'un autre jeu"
        }
    }

    /** Série de ce nom, créée si elle n'existe pas. */
    private suspend fun idOf(game: SeriesOwner, name: String): Long {
        val cleaned = PlayerNames.clean(name)
        require(cleaned.isNotEmpty()) { "Nom de série vide" }
        val key = PlayerNames.key(cleaned)
        return seriesDao.findByKey(game.type, game.counterId, key)?.id
            ?: seriesDao.insert(
                SeriesEntity(type = game.type, counterId = game.counterId, name = cleaned, nameKey = key),
            )
    }
}
