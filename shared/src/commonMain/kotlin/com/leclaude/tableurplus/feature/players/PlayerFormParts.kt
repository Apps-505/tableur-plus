package com.leclaude.tableurplus.feature.players

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.ic_edit
import com.leclaude.tableurplus.resources.icons_change
import com.leclaude.tableurplus.resources.players_name
import com.leclaude.tableurplus.resources.players_name_blank
import com.leclaude.tableurplus.resources.players_name_taken
import com.leclaude.tableurplus.resources.save_failed
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.icons.PlayerIconPicker
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FormTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
}

/** Pastille du joueur, avec un stylo : la toucher ouvre toutes les icônes et la recherche. */
@Composable
internal fun IconButtonWithPicker(name: String, colorIndex: Int, icon: String, size: Dp, onIcon: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(Res.string.icons_change)
    Box {
        PlayerAvatar(
            name = name,
            colorIndex = colorIndex,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button) { picking = true }
                .semantics { contentDescription = description },
            size = size,
            icon = icon,
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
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

/** Nom à taper. [onDone] : ce que fait Entrée ; null, elle ferme le clavier. */
@Composable
internal fun NameField(
    name: String,
    error: NameError?,
    onName: (String) -> Unit,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val message = when (error) {
        null -> null
        NameError.Blank -> stringResource(Res.string.players_name_blank)
        is NameError.Taken -> stringResource(Res.string.players_name_taken, error.name)
        NameError.NotSaved -> stringResource(Res.string.save_failed)
    }
    // Curseur après le nom : une case ouverte par le code le placerait au début.
    var field by remember { mutableStateOf(TextFieldValue(name, TextRange(name.length))) }
    OutlinedTextField(
        value = if (field.text == name) field else TextFieldValue(name, TextRange(name.length)),
        onValueChange = {
            field = it
            if (it.text != name) onName(it.text)
        },
        modifier = modifier,
        label = { Text(stringResource(Res.string.players_name)) },
        isError = message != null,
        supportingText = message?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = onDone?.let { done -> { done() } }),
    )
}

@Composable
internal fun FormButtons(confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SecondaryButton(stringResource(Res.string.action_cancel), onDismiss, Modifier.weight(1f))
        ActionButton(confirm, onConfirm, Modifier.weight(1f))
    }
}
