package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.core.ActionErrors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.assertNotNull

/** Un échec vient d'être signalé à l'utilisateur. À appeler dans `runTest`, dont le temps est simulé. */
suspend fun ActionErrors.assertReported() {
    assertNotNull(withTimeoutOrNull(1_000) { events.first() }, "Aucun échec signalé")
}
