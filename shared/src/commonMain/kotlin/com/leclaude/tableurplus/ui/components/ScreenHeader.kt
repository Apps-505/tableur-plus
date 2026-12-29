package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.back
import com.leclaude.tableurplus.resources.ic_arrow_back
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * En-tête d'un écran : retour, [icon] éventuelle, titre, ligne [subtitle] éventuelle et [actions] à droite.
 *
 * La flèche est alignée sur le bord des cartes. Le titre a la même taille sur tous les écrans ; trop long, il passe
 * sur deux lignes avant d'être coupé.
 */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    icon: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
    subtitle: @Composable () -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.pulledLeft(ICON_BUTTON_MARGIN)) {
            Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = stringResource(Res.string.back))
        }
        icon()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                modifier = Modifier.semantics { heading() },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle()
        }
        actions()
    }
}

/** Déborde de [margin] à gauche sans rétrécir la zone d'appui, et rend cette place à ce qui suit. */
private fun Modifier.pulledLeft(margin: Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = margin.roundToPx()
    layout(placeable.width - shift, placeable.height) { placeable.placeRelative(-shift, 0) }
}

/** Marge entre le bord d'un bouton de 48 dp et son icône de 24 dp. */
private val ICON_BUTTON_MARGIN = 12.dp

/** Ligne d'information sous le titre d'un écran. */
@Composable
fun HeaderInfo(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
