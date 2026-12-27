package com.leclaude.tableurplus.feature.platform

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.ic_close
import com.leclaude.tableurplus.resources.update_close
import com.leclaude.tableurplus.resources.update_reload
import com.leclaude.tableurplus.resources.update_title
import com.leclaude.tableurplus.ui.components.ActionButton
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Annonce une nouvelle version du site. La croix la ferme jusqu'à la prochaine ouverture. */
@Composable
internal fun UpdateBannerHost(modifier: Modifier = Modifier, viewModel: PlatformViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var closed by rememberSaveable { mutableStateOf(false) }
    if (state.updateReady && !closed) {
        UpdateBanner(onReload = viewModel::applyUpdate, onClose = { closed = true }, modifier = modifier)
    }
}

/** « Nouvelle version disponible » : recharger maintenant, ou fermer. */
@Composable
fun UpdateBanner(onReload: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Text(
                text = stringResource(Res.string.update_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            ActionButton(stringResource(Res.string.update_reload), onReload)
            IconButton(onClick = onClose) {
                Icon(painterResource(Res.drawable.ic_close), stringResource(Res.string.update_close))
            }
        }
    }
}
