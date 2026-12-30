package com.leclaude.tableurplus.feature.newgame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.feature.counter.newgame.CounterNewGameRoute
import com.leclaude.tableurplus.feature.papayoo.newgame.PapayooNewGameRoute
import com.leclaude.tableurplus.feature.skullking.newgame.SkullKingNewGameRoute
import com.leclaude.tableurplus.feature.skyjo.newgame.SkyjoNewGameRoute
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.koin.compose.viewmodel.koinViewModel
import kotlin.Long
import kotlin.Unit

/** Nouvelle partie. Les réglages de chaque jeu restent en place quand on passe d'un jeu à l'autre. */
@Composable
fun NewGameRoute(
    onBack: () -> Unit,
    onGameCreated: (PlayableGame, Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GameChoiceViewModel = koinViewModel(),
) {
    val game by viewModel.game.collectAsStateWithLifecycle()
    when (game) {
        PlayableGame.PAPAYOO -> PapayooNewGameRoute(
            onBack = onBack,
            onGame = viewModel::select,
            onGameCreated = { onGameCreated(PlayableGame.PAPAYOO, it) },
            modifier = modifier,
        )

        PlayableGame.SKYJO -> SkyjoNewGameRoute(
            onBack = onBack,
            onGame = viewModel::select,
            onGameCreated = { onGameCreated(PlayableGame.SKYJO, it) },
            modifier = modifier,
        )

        PlayableGame.SKULL_KING -> SkullKingNewGameRoute(
            onBack = onBack,
            onGame = viewModel::select,
            onGameCreated = { onGameCreated(PlayableGame.SKULL_KING, it) },
            modifier = modifier,
        )

        PlayableGame.COUNTER -> CounterNewGameRoute(
            onBack = onBack,
            onGame = viewModel::select,
            onGameCreated = { onGameCreated(PlayableGame.COUNTER, it) },
            modifier = modifier,
        )

        null -> Unit
    }
}
