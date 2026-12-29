package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.ic_edit
import org.jetbrains.compose.resources.painterResource

/** Stylo dans un rond : ouvre une modification. [description] : texte lu par TalkBack. */
@Composable
fun PenButton(description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    IconButton(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(colors.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_edit),
                contentDescription = description,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** [PenButton] à droite d'un en-tête : le rond s'aligne sur le bord des cartes. */
@Composable
fun HeaderPenButton(description: String, onClick: () -> Unit) =
    PenButton(description, onClick, Modifier.offset(x = 4.dp))
