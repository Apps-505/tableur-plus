package com.leclaude.tableurplus.feature.skullking.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.game.CloseWhenDeleted
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SkullKingRoundEntryRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SkullKingRoundEntryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CloseWhenDeleted(state.closed, onBack)
    LaunchedEffect(state.entry?.saved) {
        if (state.entry?.saved == true) onSaved()
    }
    SkullKingRoundEntryScreen(
        state = state,
        actions = SkullKingRoundEntryActions(
            onBack = onBack,
            onBid = viewModel::setBid,
            onBidsConfirmed = viewModel::confirmBids,
            onTricks = viewModel::setTricks,
            onBonus = viewModel::setBonus,
            onLostTrick = viewModel::setLostTrick,
            onSave = viewModel::save,
            onDeleteRound = viewModel::deleteRound,
        ),
        modifier = modifier,
    )
}

/** Saisie d'une manche en deux pages : les mises avant de jouer, puis les plis et les bonus. */
@Composable
fun SkullKingRoundEntryScreen(
    state: SkullKingRoundEntryUiState,
    actions: SkullKingRoundEntryActions,
    modifier: Modifier = Modifier,
) {
    val entry = state.entry
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        if (entry == null) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (entry.form.bidsConfirmed) skullKingTricksPage(entry, actions) else skullKingBidsPage(entry, actions)
        }
    }
}
