package com.leclaude.tableurplus.feature.achievements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.achievement_medal_gold
import com.leclaude.tableurplus.resources.achievements_header
import com.leclaude.tableurplus.resources.achievements_none
import com.leclaude.tableurplus.resources.achievements_none_text
import com.leclaude.tableurplus.ui.components.EmptyPage
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.ScreenHeader
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AchievementsRoute(
    onBack: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AchievementsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var opened by rememberSaveable { mutableStateOf<Achievement?>(null) }
    val deleted = !state.loading && state.player == null
    LaunchedEffect(deleted) { if (deleted) onBack() }
    AchievementsScreen(state, onBack, onNewGame, onOpen = { opened = it }, modifier)
    val shown = state.achievements.groups.flatMap { it.achievements }.firstOrNull { it.achievement == opened }
    if (shown != null) FormSheet(onDismiss = { opened = null }) { AchievementSheet(shown, state.now) }
}

/** Succès d'un joueur : ceux de tous les jeux, puis ceux de chaque jeu. Toucher un succès l'explique. */
@Composable
fun AchievementsScreen(
    state: AchievementsUiState,
    onBack: () -> Unit,
    onNewGame: () -> Unit,
    onOpen: (Achievement) -> Unit,
    modifier: Modifier = Modifier,
) {
    val player = state.player ?: return
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") { Header(player, state.achievements, onBack) }
        if (state.achievements.earned == 0) {
            item(key = "none") {
                EmptyPage(
                    picture = Res.drawable.achievement_medal_gold,
                    title = stringResource(Res.string.achievements_none),
                    text = stringResource(Res.string.achievements_none_text),
                    onNewGame = onNewGame,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
        items(state.achievements.groups, key = { it.game?.name.orEmpty() }) { AchievementGroupCard(it, onOpen) }
    }
}

@Composable
private fun Header(player: PlayerRowUi, achievements: AchievementsUi, onBack: () -> Unit) {
    ScreenHeader(
        title = player.name,
        onBack = onBack,
        icon = {
            PlayerAvatar(
                player.name,
                player.colorIndex,
                Modifier.padding(end = 12.dp),
                size = 52.dp,
                icon = player.icon,
            )
        },
        subtitle = {
            HeaderInfo(stringResource(Res.string.achievements_header, achievements.earned, achievements.total))
        },
    )
}
