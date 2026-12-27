package com.leclaude.tableurplus.feature.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.feature.gamelist.GameSummary
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.series_place
import com.leclaude.tableurplus.ui.components.SecondaryButton
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Place d'une partie dans une série : [number], de 1 (la plus ancienne) à la dernière. */
data class SeriesPlaceUi(val seriesId: Long, val name: String, val number: Int)

object SeriesPlaces {
    /** Séries de la partie [gameId], par nom. [games] : toutes les parties, qui donnent l'ordre dans la série. */
    fun of(gameId: Long, series: List<Series>, games: List<GameSummary>): List<SeriesPlaceUi> = series
        .filter { gameId in it.gameIds }
        .sortedBy { PlayerNames.sortKey(it.name) }
        .map { one -> SeriesPlaceUi(one.id, one.name, ordered(one, games).indexOfFirst { it.id == gameId } + 1) }

    /** Parties d'une série, dans l'ordre où elles ont commencé. */
    fun ordered(series: Series, games: List<GameSummary>): List<GameSummary> =
        games.filter { it.id in series.gameIds }.sortedWith(compareBy({ it.createdAt }, { it.id }))
}

/** « Réveillon · partie 3 ». */
@Composable
internal fun seriesPlaceText(place: SeriesPlaceUi): String =
    stringResource(Res.string.series_place, place.name, place.number)

/** Séries de la partie, sous son titre ; en toucher une l'ouvre. */
@Composable
fun SeriesLinks(places: List<SeriesPlaceUi>, onOpen: (Long) -> Unit) {
    if (places.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
        places.forEach { SecondaryButton(seriesPlaceText(it), onClick = { onOpen(it.seriesId) }) }
    }
}

/** [SeriesLinks] de la partie affichée. */
@Composable
internal fun GameSeriesLinks(onOpen: (Long) -> Unit, viewModel: GameSeriesViewModel = koinViewModel()) {
    val places by viewModel.places.collectAsStateWithLifecycle()
    SeriesLinks(places, onOpen)
}
