package com.leclaude.tableurplus.feature.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.edit_game
import com.leclaude.tableurplus.resources.game_title
import com.leclaude.tableurplus.resources.ic_rules
import com.leclaude.tableurplus.resources.rounds_count
import com.leclaude.tableurplus.resources.rules_title
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.HeaderPenButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import com.leclaude.tableurplus.ui.format.shortDate
import com.leclaude.tableurplus.ui.games.GameIcon
import com.leclaude.tableurplus.ui.games.ShownGame
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Unit

/** En-tête d'une partie : jeu et ses règles, date, manches jouées et [end] (fin de partie), puis modification. */
@Composable
internal fun GameHeader(
    game: ShownGame,
    createdAt: Long,
    rounds: Int,
    end: String,
    finished: Boolean,
    onBack: () -> Unit,
    onRules: () -> Unit,
    onEdit: () -> Unit,
) {
    val played = pluralStringResource(Res.plurals.rounds_count, rounds, rounds)
    // Une partie terminée se reprend avec le bouton « Reprendre » ; en cours, ses paramètres se modifient.
    GameHeader(game, createdAt, "$played · $end", onBack, onRules, onEdit = if (finished) null else onEdit)
}

/** En-tête d'une partie : jeu et ses règles, date, [info] ; [onEdit] null si ses paramètres ne se modifient pas. */
@Composable
internal fun GameHeader(
    game: ShownGame,
    createdAt: Long,
    info: String,
    onBack: () -> Unit,
    onRules: () -> Unit,
    onEdit: (() -> Unit)? = null,
) {
    ScreenHeader(
        title = stringResource(Res.string.game_title, shortDate(createdAt)),
        onBack = onBack,
        icon = { RulesIcon(game, onRules) },
        actions = {
            if (onEdit != null) HeaderPenButton(stringResource(Res.string.edit_game), onClick = onEdit)
        },
        // Espaces insécables : si la ligne est trop longue, elle se coupe entre deux informations.
        subtitle = { HeaderInfo(info.replace(Regex("(?<![·,]) (?!·)"), "\u00A0")) },
    )
}

/** Icône du jeu avec un « ? » au coin : la toucher, n'importe où, ouvre le rappel des règles. */
@Composable
private fun RulesIcon(game: ShownGame, onRules: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .padding(end = 8.dp)
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onRules),
    ) {
        GameIcon(game, Modifier.align(Alignment.CenterStart), size = 40.dp)
        Icon(
            painter = painterResource(Res.drawable.ic_rules),
            contentDescription = stringResource(Res.string.rules_title),
            tint = colors.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(colors.background, CircleShape)
                .padding(1.dp)
                .size(22.dp),
        )
    }
}
