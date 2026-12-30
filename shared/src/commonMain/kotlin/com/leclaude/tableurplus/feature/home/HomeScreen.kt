package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.core.PlatformNotice
import com.leclaude.tableurplus.feature.backup.BackupActions
import com.leclaude.tableurplus.feature.backup.BackupUiState
import com.leclaude.tableurplus.feature.backup.ReminderCard
import com.leclaude.tableurplus.feature.backup.RestoreCard
import com.leclaude.tableurplus.feature.platform.InstallCard
import com.leclaude.tableurplus.feature.platform.PlatformActions
import com.leclaude.tableurplus.feature.platform.StorageCard
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.app_logo
import com.leclaude.tableurplus.resources.app_name
import com.leclaude.tableurplus.resources.home_first_text
import com.leclaude.tableurplus.resources.home_first_title
import com.leclaude.tableurplus.resources.home_new_game
import com.leclaude.tableurplus.resources.ic_add
import com.leclaude.tableurplus.resources.ic_more
import com.leclaude.tableurplus.resources.settings_title
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Accueil : dernière partie utilisée, nouvelle partie, dernières parties ; proposition de restauration ou rappel. */
@Composable
fun HomeScreen(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    backup: BackupUiState = BackupUiState(),
    backupActions: BackupActions = BackupActions(),
    notices: Set<PlatformNotice> = emptySet(),
    platformActions: PlatformActions = PlatformActions(),
) {
    Box(modifier = modifier) {
        FittingPage(
            rows = state.recentGames.size,
            main = {
                MainPart(
                    state = state,
                    actions = actions,
                    above = when {
                        PlatformNotice.INSTALL in notices -> {
                            { InstallCard(platformActions) }
                        }

                        backup.restoreOffer -> {
                            { RestoreCard(backup.busy, backupActions) }
                        }

                        else -> null
                    },
                    below = {
                        val reminder = backup.reminder
                        when {
                            PlatformNotice.STORAGE in notices -> StorageCard(platformActions, backupActions.onExport)
                            reminder != null -> ReminderCard(reminder, backup.busy, backupActions)
                        }
                    },
                )
            },
            lines = { count ->
                RecentGames(
                    state.recentGames(count),
                    state.now,
                    onOpen = { actions.onOpenGame(it.game.playable, it.gameId) },
                )
            },
        )
    }
}

/**
 * Titre, dernière partie et « Nouvelle partie », ou invitation à jouer s'il n'y a aucune partie. Un seul message à la
 * fois : [above] au-dessus de « Nouvelle partie », sinon [below] sous le bouton.
 */
@Composable
private fun MainPart(
    state: HomeUiState,
    actions: HomeActions,
    above: (@Composable () -> Unit)?,
    below: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Title(actions.onSettings)
        if (state.loading) return@Column
        val current = state.currentGame
        val finished = state.finishedGame
        if (current == null && finished == null) {
            above?.invoke()
            FirstGame(actions.onNewGame, compact = above != null)
        } else {
            current?.let {
                CurrentGameCard(it, state.now, onOpen = { actions.onOpenGame(it.game.playable, it.gameId) })
            }
            finished?.let {
                FinishedGameCard(
                    game = it,
                    now = state.now,
                    onReplay = { actions.onReplay(it.item.game.playable, it.item.gameId) },
                    onDetails = { actions.onOpenGame(it.item.game.playable, it.item.gameId) },
                )
            }
            above?.invoke()
            NewGameButton(actions.onNewGame)
            if (above == null) below()
        }
    }
}

/** Logo et nom de l'appli, et menu ⋮ qui ouvre les réglages. */
@Composable
private fun Title(onSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(Res.drawable.app_logo),
            contentDescription = null,
            modifier = Modifier
                .padding(end = 12.dp)
                .size(40.dp),
        )
        Text(
            text = stringResource(Res.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(onClick = onSettings, modifier = Modifier.offset(x = 12.dp)) {
            Icon(
                painter = painterResource(Res.drawable.ic_more),
                contentDescription = stringResource(Res.string.settings_title),
            )
        }
    }
}

@Composable
private fun NewGameButton(onNewGame: () -> Unit) {
    MainButton(stringResource(Res.string.home_new_game), onClick = onNewGame, icon = Res.drawable.ic_add)
}

/** Accueil sans aucune partie : illustration, explication et bouton. [compact] : un message est affiché au-dessus. */
@Composable
private fun FirstGame(onNewGame: () -> Unit, compact: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (compact) 16.dp else 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf("fox" to 64.dp, "crown" to 96.dp, "octopus" to 64.dp).forEach { (icon, size) ->
                PlayerIcons.find(icon)?.let { Image(painterResource(it.drawable), null, Modifier.size(size)) }
            }
        }
        Text(stringResource(Res.string.home_first_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(Res.string.home_first_text),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        NewGameButton(onNewGame)
    }
}
