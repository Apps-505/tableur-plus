package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.back
import com.leclaude.tableurplus.resources.ic_arrow_back
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * En-tête d'un écran : retour, [icon] éventuelle, titre, ligne [subtitle] éventuelle et [actions] à droite.
 *
 * Le titre rétrécit pour tenir sur une ligne à côté de l'icône et des boutons. S'il est encore trop long, il passe
 * sur [maxTitleLines] lignes avant d'être coupé.
 */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    maxTitleLines: Int = 1,
    icon: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
    subtitle: @Composable () -> Unit = {},
) {
    var titleLines by remember(title) { mutableIntStateOf(1) }
    val titleStyle = MaterialTheme.typography.headlineSmall
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = stringResource(Res.string.back))
        }
        icon()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = if (titleLines > 1) titleStyle.copy(lineHeight = 1.2.em) else titleStyle,
                modifier = Modifier.semantics { heading() },
                maxLines = titleLines,
                onTextLayout = { if (it.hasVisualOverflow) titleLines = maxTitleLines },
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 24.sp, stepSize = 0.5.sp),
            )
            subtitle()
        }
        actions()
    }
}

/** Ligne d'information sous le titre d'un écran. */
@Composable
fun HeaderInfo(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
