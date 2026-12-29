package com.leclaude.tableurplus.feature.editgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.setup.rememberSeatReorderState
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.edit_game
import com.leclaude.tableurplus.resources.edit_game_erase_confirm
import com.leclaude.tableurplus.resources.edit_game_erase_title
import com.leclaude.tableurplus.resources.edit_game_from_round
import com.leclaude.tableurplus.resources.edit_game_save
import com.leclaude.tableurplus.ui.components.DestructiveTextButton
import com.leclaude.tableurplus.ui.components.HeaderInfo
import com.leclaude.tableurplus.ui.components.SaveButton
import com.leclaude.tableurplus.ui.components.ScreenHeader
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableLazyListState
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.Unit

/**
 * Écran « Modifier la partie », commun aux jeux : titre, [content], puis l'enregistrement, avec confirmation
 * s'il efface la saisie de la manche commencée.
 *
 * @param nextRound manche à partir de laquelle la modification vaut ; null pendant la lecture de la partie.
 */
@Composable
internal fun EditGameFrame(
    nextRound: Int?,
    started: StartedRound?,
    canSave: Boolean,
    saveFailed: Boolean,
    onBack: () -> Unit,
    onMoveSeat: (PlayerId, PlayerId) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.(ReorderableLazyListState) -> Unit,
) {
    val listState = rememberLazyListState()
    val reorderState = rememberSeatReorderState(listState, onMoveSeat)
    var confirmErase by rememberSaveable { mutableStateOf(false) }
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") { Header(nextRound, onBack) }
            if (nextRound == null) return@LazyColumn
            if (started != null) item(key = "started") { StartedBanner(started) }
            content(reorderState)
            item(key = "save") {
                SaveButton(
                    label = stringResource(Res.string.edit_game_save),
                    onClick = { if (started?.erases == true) confirmErase = true else onSave() },
                    enabled = canSave,
                    failed = saveFailed,
                )
            }
        }
    }
    if (confirmErase && started != null) {
        EraseDialog(
            text = started.text,
            onConfirm = {
                confirmErase = false
                onSave()
            },
            onDismiss = { confirmErase = false },
        )
    }
}

@Composable
private fun Header(nextRound: Int?, onBack: () -> Unit) {
    ScreenHeader(
        title = stringResource(Res.string.edit_game),
        onBack = onBack,
        subtitle = { nextRound?.let { HeaderInfo(stringResource(Res.string.edit_game_from_round, it)) } },
    )
}

@Composable
private fun StartedBanner(started: StartedRound) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (started.erases) colors.errorContainer else colors.secondaryContainer,
    ) {
        Text(started.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
    }
}

/** Confirmation avant d'effacer le début de la manche commencée. */
@Composable
private fun EraseDialog(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.edit_game_erase_title)) },
        text = { Text(text) },
        confirmButton = {
            DestructiveTextButton(stringResource(Res.string.edit_game_erase_confirm), onClick = onConfirm)
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
