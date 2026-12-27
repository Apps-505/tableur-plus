package com.leclaude.tableurplus.feature.game

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.edit_game
import com.leclaude.tableurplus.resources.game_title
import com.leclaude.tableurplus.resources.game_undo
import com.leclaude.tableurplus.resources.ic_undo
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.PenButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.format.shortDate
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Unit

/**
 * En-tête d'une partie : jeu, date, manches jouées et [end] (fin de partie), puis les boutons.
 *
 * @param extraAction bouton propre au jeu, avant les autres.
 */
@Composable
internal fun GameHeader(
    game: PlayableGame,
    createdAt: Long,
    rounds: Int,
    end: String,
    finished: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onEdit: () -> Unit,
    extraAction: @Composable () -> Unit = {},
) {
    ScreenHeader(
        title = stringResource(Res.string.game_title, shortDate(createdAt)),
        onBack = onBack,
        maxTitleLines = 2,
        icon = { GameIcon(game, modifier = Modifier.padding(end = 10.dp), size = 40.dp) },
        actions = {
            extraAction()
            // Une partie terminée se reprend avec le bouton « Reprendre » ; en cours, ses paramètres se modifient.
            if (!finished) PenButton(stringResource(Res.string.edit_game), onClick = onEdit)
            if (rounds > 0) {
                IconButton(onClick = onUndo) {
                    Icon(
                        painterResource(Res.drawable.ic_undo),
                        contentDescription = stringResource(Res.string.game_undo),
                    )
                }
            }
        },
        // Espaces insécables : si la ligne est trop longue, elle se coupe entre deux informations.
        subtitle = {
            val played = pluralStringResource(Res.plurals.rounds_count, rounds, rounds)
            HeaderInfo("$played · $end".replace(Regex("(?<![·,]) (?!·)"), "\u00A0"))
        },
    )
}
