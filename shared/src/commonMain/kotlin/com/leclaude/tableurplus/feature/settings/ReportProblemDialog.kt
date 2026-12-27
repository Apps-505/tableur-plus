package com.leclaude.tableurplus.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.core.AppInfo
import com.leclaude.tableurplus.core.ProblemReport
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.report_by_email
import com.leclaude.tableurplus.resources.report_email_body
import com.leclaude.tableurplus.resources.report_email_subject
import com.leclaude.tableurplus.resources.report_no_app
import com.leclaude.tableurplus.resources.report_on_github
import com.leclaude.tableurplus.resources.report_problem
import com.leclaude.tableurplus.resources.report_text
import com.leclaude.tableurplus.ui.components.ActionButton
import com.leclaude.tableurplus.ui.components.SecondaryButton
import org.jetbrains.compose.resources.stringResource

/** Ouvre [uri] ; renvoie faux si aucune application du téléphone ne le peut. */
internal fun UriHandler.tryOpen(uri: String): Boolean = try {
    openUri(uri)
    true
} catch (e: IllegalArgumentException) {
    println("Lien impossible à ouvrir : $e")
    false
}

/** Signaler un problème : par e-mail ou sur GitHub, avec la version et l'appareil de [info] déjà remplis. */
@Composable
fun ReportProblemDialog(info: AppInfo, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var noApp by rememberSaveable { mutableStateOf(false) }

    fun open(uri: String) {
        if (uriHandler.tryOpen(uri)) onDismiss() else noApp = true
    }
    val subject = stringResource(Res.string.report_email_subject, info.version)
    val body = stringResource(Res.string.report_email_body, info.version, info.device)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.report_problem)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(Res.string.report_text))
                if (noApp) {
                    SelectionContainer {
                        Text(
                            text = stringResource(Res.string.report_no_app, ProblemReport.EMAIL),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                ActionButton(
                    label = stringResource(Res.string.report_by_email),
                    onClick = { open(ProblemReport.emailUri(subject, body)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    label = stringResource(Res.string.report_on_github),
                    onClick = { open(ProblemReport.issueUri(info)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
