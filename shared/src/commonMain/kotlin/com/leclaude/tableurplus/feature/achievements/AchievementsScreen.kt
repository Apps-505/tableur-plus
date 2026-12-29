package com.leclaude.tableurplus.feature.achievements

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.feature.players.PlayerRowUi
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.achievement_medal_gold
import com.leclaude.tableurplus.resources.achievements_header
import com.leclaude.tableurplus.resources.achievements_none
import com.leclaude.tableurplus.resources.achievements_none_text
import com.leclaude.tableurplus.resources.home_new_game
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.ScreenHeader
import org.jetbrains.compose.resources.painterResource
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
        if (state.achievements.earned == 0) item(key = "none") { NoAchievement(onNewGame) }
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

@Composable
private fun NoAchievement(onNewGame: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(Res.drawable.achievement_medal_gold),
            contentDescription = null,
            modifier = Modifier.size(80.dp),
        )
        Text(
            text = stringResource(Res.string.achievements_none),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.achievements_none_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        MainButton(stringResource(Res.string.home_new_game), onNewGame, Modifier.padding(top = 8.dp))
    }
}
