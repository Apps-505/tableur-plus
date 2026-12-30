package com.leclaude.tableurplus.ui.games

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import org.jetbrains.compose.resources.painterResource

/**
 * Icône d'un compteur : celle choisie dans l'app, sur un fond qui la distingue de la pastille d'un joueur.
 * [name] : lu à voix haute, quand il n'est pas écrit à côté.
 */
@Composable
fun CounterIcon(icon: String, modifier: Modifier = Modifier, size: Dp = 44.dp, name: String? = null) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .background(CounterIconBackground, RoundedCornerShape(size * CORNER_RATIO)),
    ) {
        PlayerIcons.find(icon)?.let {
            Image(painterResource(it.drawable), contentDescription = name, modifier = Modifier.size(size * ICON_RATIO))
        }
    }
}

/** Le même en clair et en sombre, comme les icônes des jeux. */
private val CounterIconBackground = Color(0xFF0E6E88)
private const val CORNER_RATIO = 0.27f
private const val ICON_RATIO = 0.7f
