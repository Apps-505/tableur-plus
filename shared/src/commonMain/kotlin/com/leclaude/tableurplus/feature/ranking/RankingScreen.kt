package com.leclaude.tableurplus.feature.ranking

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.stats.PlayerRanking
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.feature.stats.StatsGameChoice
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.icon_crown
import com.leclaude.tableurplus.resources.ranking_always
import com.leclaude.tableurplus.resources.ranking_nobody
import com.leclaude.tableurplus.resources.ranking_nobody_text
import com.leclaude.tableurplus.resources.ranking_nobody_text_year
import com.leclaude.tableurplus.resources.ranking_title
import com.leclaude.tableurplus.resources.ranking_wins
import com.leclaude.tableurplus.resources.ranking_year
import com.leclaude.tableurplus.resources.stats_column_share
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.games.ShownGame
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Unit

@Composable
fun RankingRoute(
    onBack: () -> Unit,
    onOpenPlayer: (PlayerId, ShownGame?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RankingViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RankingScreen(
        state = state,
        onBack = onBack,
        onSelectGame = viewModel::selectGame,
        onSelectPeriod = viewModel::selectPeriod,
        onSelectSort = viewModel::selectSort,
        onOpenPlayer = { onOpenPlayer(it, state.choice.game) },
        modifier = modifier,
    )
}

/** Tous les joueurs : podium, tableau des joueurs classés, puis ceux qui ont trop peu de parties terminées. */
@Composable
fun RankingScreen(
    state: RankingUiState,
    onBack: () -> Unit,
    onSelectGame: (ShownGame?) -> Unit,
    onSelectPeriod: (RankingPeriod) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onOpenPlayer: (PlayerId) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) return
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") { ScreenHeader(title = stringResource(Res.string.ranking_title), onBack = onBack) }
        item(key = "games") { StatsGameChoice(state.games, state.choice.game, onSelectGame) }
        item(key = "choices") { PeriodAndSort(state.choice, onSelectPeriod, onSelectSort) }
        if (state.ranked.isEmpty()) {
            item(key = "nobody") { NobodyRanked(state.choice.period) }
        } else {
            item(key = "podium") { RankingPodium(state.podium, state.choice.sort, onOpenPlayer) }
        }
        if (state.ranked.isNotEmpty() || state.unranked.isNotEmpty()) {
            item(key = "table") { RankingTable(state, onOpenPlayer) }
        }
    }
}

/** Deux petits sélecteurs sur la même ligne. */
@Composable
private fun PeriodAndSort(
    choice: RankingChoice,
    onSelectPeriod: (RankingPeriod) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceRow(
            options = listOf(
                RankingPeriod.ALWAYS to stringResource(Res.string.ranking_always),
                RankingPeriod.THIS_YEAR to stringResource(Res.string.ranking_year),
            ),
            selected = choice.period,
            onSelect = onSelectPeriod,
            modifier = Modifier.weight(1f),
            compact = true,
        )
        ChoiceRow(
            options = listOf(
                RankingSort.SHARE to stringResource(Res.string.stats_column_share),
                RankingSort.WINS to stringResource(Res.string.ranking_wins),
            ),
            selected = choice.sort,
            onSelect = onSelectSort,
            modifier = Modifier.weight(1f),
            compact = true,
        )
    }
}

@Composable
private fun NobodyRanked(period: RankingPeriod) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(Res.drawable.icon_crown), contentDescription = null, modifier = Modifier.size(80.dp))
        Text(
            text = stringResource(Res.string.ranking_nobody),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        val text = when (period) {
            RankingPeriod.ALWAYS -> Res.string.ranking_nobody_text
            RankingPeriod.THIS_YEAR -> Res.string.ranking_nobody_text_year
        }
        Text(
            text = stringResource(text, PlayerRanking.MIN_GAMES),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
