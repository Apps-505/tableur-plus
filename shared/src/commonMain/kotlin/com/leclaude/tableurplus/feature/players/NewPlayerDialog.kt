package com.leclaude.tableurplus.feature.players

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_add
import com.leclaude.tableurplus.resources.players_new
import com.leclaude.tableurplus.ui.components.rememberOpeningFocus
import com.leclaude.tableurplus.ui.icons.LocalPlayerIcons
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Petite fenêtre de création d'un joueur. Une icône libre est tirée au hasard à l'ouverture et peut être changée avant
 * de valider. [initialIcon] : icône imposée (tests).
 */
@Composable
fun NewPlayerDialog(
    error: NameError?,
    onConfirm: (name: String, icon: String) -> Unit,
    onDismiss: () -> Unit,
    initialIcon: String? = null,
) {
    val usedIcons = LocalPlayerIcons.current.values
    var name by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf(initialIcon ?: PlayerIcons.randomId(usedIcons)) }
    Dialog(onDismissRequest = onDismiss) {
        NewPlayerForm(
            name = name,
            icon = icon,
            error = error,
            onName = { name = it },
            onIcon = { icon = it },
            onConfirm = { onConfirm(name, icon) },
            onDismiss = onDismiss,
        )
    }
}

/** Contenu de la fenêtre de création. */
@Composable
fun NewPlayerForm(
    name: String,
    icon: String,
    error: NameError?,
    onName: (String) -> Unit,
    onIcon: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FormTitle(stringResource(Res.string.players_new))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconButtonWithPicker(name, colorIndex = 0, icon = icon, size = 64.dp, onIcon = onIcon)
                NameField(
                    name = name,
                    error = error,
                    onName = onName,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(rememberOpeningFocus()),
                    onDone = onConfirm,
                )
            }
            FormButtons(stringResource(Res.string.action_add), onConfirm, onDismiss)
        }
    }
}
