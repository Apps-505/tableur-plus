package com.leclaude.tableurplus.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActionErrorsTest {

    private val errors = ActionErrors()

    @Test
    fun `a failure is reported and does not stop the app`() = runTest {
        assertFalse(errors.guard { error("Refusé par le test") })
        errors.events.first()
    }

    @Test
    fun `leaving the screen is not a failure`() = runTest {
        assertFailsWith<CancellationException> { errors.guard { throw CancellationException("Écran quitté") } }
        assertTrue(errors.guard { })
    }
}
