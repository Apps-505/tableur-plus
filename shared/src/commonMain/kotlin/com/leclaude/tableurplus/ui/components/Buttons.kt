package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

// Boutons communs à tous les écrans : quand utiliser lequel, et où le placer (docs/adr/0003-boutons-communs.md).

private val MainHeight = 56.dp
private val MainShape = RoundedCornerShape(16.dp)
private val StandardHeight = 48.dp
private val StandardShape = RoundedCornerShape(12.dp)

/** Action principale de l'écran, une seule par écran : orange, grande, sur toute la largeur. */
@Composable
fun MainButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: DrawableResource? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MainHeight),
        shape = MainShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
    ) {
        icon?.let {
            Icon(painterResource(it), contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * À gauche de [MainButton], sur la même ligne : contour et texte seuls (docs/adr/0011-rejouer.md) ; [detail] : ligne
 * plus petite sous [label].
 */
@Composable
fun MainSideButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, detail: String? = null) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = MainHeight),
        shape = MainShape,
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            detail?.let { Text(it, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center) }
        }
    }
}

/** Action la plus utile d'une carte, d'un volet ou d'un message : bleu canard. */
@Composable
fun ActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = StandardHeight),
        shape = StandardShape,
        contentPadding = standardPadding(icon),
    ) { StandardLabel(label, icon) }
}

/** Autre action possible : contour seul. */
@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = StandardHeight),
        shape = StandardShape,
        contentPadding = standardPadding(icon),
    ) { StandardLabel(label, icon) }
}

/** Avec une icône, marges réduites : deux boutons tiennent côte à côte sur un petit téléphone. */
private fun standardPadding(icon: DrawableResource?): PaddingValues =
    if (icon == null) ButtonDefaults.ContentPadding else PaddingValues(horizontal = 10.dp, vertical = 6.dp)

@Composable
private fun StandardLabel(label: String, icon: DrawableResource?) {
    icon?.let {
        Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
    }
    Text(label, style = MaterialTheme.typography.labelLarge)
}

/** Action qui supprime des données pour de bon : rouge. */
@Composable
fun DestructiveTextButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) { Text(label) }
}
