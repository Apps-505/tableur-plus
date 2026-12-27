package com.leclaude.tableurplus.feature.platform

import com.leclaude.tableurplus.core.PlatformNotice
import com.leclaude.tableurplus.core.PlatformState
import com.leclaude.tableurplus.testing.FakePlatformFeatures
import org.junit.Test
import kotlin.test.assertEquals

class PlatformViewModelTest {

    @Test
    fun `an answered notice goes away, the other stays`() {
        val features = FakePlatformFeatures(PlatformState(notices = PlatformNotice.entries.toSet()))
        val viewModel = PlatformViewModel(features)
        viewModel.answer(PlatformNotice.INSTALL)
        assertEquals(setOf(PlatformNotice.STORAGE), viewModel.state.value.notices)
    }

    @Test
    fun `installing and updating are left to the platform`() {
        val features = FakePlatformFeatures()
        val viewModel = PlatformViewModel(features)
        viewModel.install()
        viewModel.applyUpdate()
        assertEquals(listOf("install", "update"), features.calls)
    }
}
