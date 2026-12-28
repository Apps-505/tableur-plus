package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.Modifier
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

/** À côté de [MainButton], sur la même ligne et de même hauteur : contour seul, texte seul. */
@Composable
fun MainSideButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = MainHeight),
        shape = MainShape,
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) { Text(label, style = MaterialTheme.typography.labelLarge) }
}

/** Action la plus utile d'une carte, d'un volet ou d'un message : bleu canard. */
@Composable
fun ActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = StandardHeight),
        shape = StandardShape,
    ) {
        icon?.let {
            Icon(painterResource(it), contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** Autre action possible : contour seul. */
@Composable
fun SecondaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = StandardHeight),
        shape = StandardShape,
    ) { Text(label, style = MaterialTheme.typography.labelLarge) }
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
