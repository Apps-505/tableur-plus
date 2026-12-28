package com.leclaude.tableurplus.feature.ranking

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.ic_expand
import com.leclaude.tableurplus.resources.icon_crown
import com.leclaude.tableurplus.resources.ranking_nobody
import com.leclaude.tableurplus.resources.ranking_title
import com.leclaude.tableurplus.ui.format.leadersText
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

/** Entrée du classement, en haut de la liste des joueurs. [leaders] : premiers, vide si personne n'est classé. */
@Composable
internal fun RankingCard(leaders: List<String>, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(painterResource(Res.drawable.icon_crown), contentDescription = null, modifier = Modifier.size(36.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.ranking_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (leaders.isEmpty()) stringResource(Res.string.ranking_nobody) else leadersText(leaders),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(Res.drawable.ic_expand),
                contentDescription = null,
                modifier = Modifier.rotate(TO_THE_RIGHT),
            )
        }
    }
}

/** La flèche commune pointe vers le bas. */
private const val TO_THE_RIGHT = -90f
