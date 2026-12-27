package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.dealer
import com.leclaude.tableurplus.resources.game_dealer
import com.leclaude.tableurplus.resources.ic_dealer
import com.leclaude.tableurplus.resources.ic_dealer_outline
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Cartes en éventail : pleines et orange pour le donneur, en contour pour les autres. */
@Composable
fun DealerIcon(selected: Boolean, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(if (selected) Res.drawable.ic_dealer else Res.drawable.ic_dealer_outline),
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** Choix du donneur : un seul joueur sélectionné. [description] : texte lu par TalkBack. */
@Composable
fun DealerButton(selected: Boolean, onClick: () -> Unit, description: String) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            role = Role.RadioButton
            this.selected = selected
        },
    ) {
        DealerIcon(selected)
    }
}

/** « Donneur : Paul », précédé de l'icône du donneur. */
@Composable
fun DealerLine(name: String, modifier: Modifier = Modifier) {
    DealerText(stringResource(Res.string.game_dealer, name), selected = true, modifier = modifier)
}

/** Mode d'emploi du choix du donneur, précédé de l'icône à toucher. */
@Composable
fun DealerHint(text: String, modifier: Modifier = Modifier) {
    DealerText(text, selected = false, modifier = modifier)
}

/** Question à laquelle il faut répondre pour continuer, bien visible. */
@Composable
fun DealerQuestion(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DealerIcon(selected = true, Modifier.size(24.dp))
            Text(text, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun DealerText(text: String, selected: Boolean, modifier: Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DealerIcon(selected, Modifier.size(20.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Nom d'un joueur à table, avec la mention « Donneur » s'il distribue. */
@Composable
fun SeatName(name: String, isDealer: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        PlayerName(name, MaterialTheme.typography.bodyLarge)
        if (isDealer) {
            Text(
                text = stringResource(Res.string.dealer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}
