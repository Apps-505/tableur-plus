package com.leclaude.tableurplus.feature.counter.form

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.ic_edit
import com.leclaude.tableurplus.resources.icons_change
import com.leclaude.tableurplus.ui.icons.PlayerIconPicker
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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

/** [CounterIcon] avec un stylo : la toucher ouvre toutes les icônes et la recherche. */
@Composable
internal fun CounterIconButton(icon: String, onIcon: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(Res.string.icons_change)
    Box {
        CounterIcon(
            icon = icon,
            size = 88.dp,
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button) { picking = true }
                .semantics { contentDescription = description },
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 6.dp, y = 6.dp)
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_edit),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
    if (picking) {
        PlayerIconPicker(
            selected = icon,
            onPick = {
                picking = false
                onIcon(it)
            },
            onDismiss = { picking = false },
        )
    }
}

/** Le même en clair et en sombre, comme les icônes des jeux. */
private val CounterIconBackground = Color(0xFF0E6E88)
private const val CORNER_RATIO = 0.27f
private const val ICON_RATIO = 0.7f
