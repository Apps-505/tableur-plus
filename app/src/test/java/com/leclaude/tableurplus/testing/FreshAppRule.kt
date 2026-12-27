package com.leclaude.tableurplus.testing

import org.junit.rules.ExternalResource
import org.koin.core.context.stopKoin

/**
 * Oublie l'application après le test : la suivante démarre avec une base vide. À placer autour de la règle qui ouvre
 * l'activité (`order = 0`), pour n'agir qu'une fois celle-ci fermée.
 */
class FreshAppRule : ExternalResource() {
    override fun after() = stopKoin()
}
