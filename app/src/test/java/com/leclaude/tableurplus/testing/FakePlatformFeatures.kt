package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.core.PlatformFeatures
import com.leclaude.tableurplus.core.PlatformNotice
import com.leclaude.tableurplus.core.PlatformState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Note les demandes ; [state] se change depuis le test. */
class FakePlatformFeatures(initial: PlatformState = PlatformState()) : PlatformFeatures {
    override val state = MutableStateFlow(initial)
    val calls = mutableListOf<String>()

    override fun install() {
        calls += "install"
    }

    override fun answer(notice: PlatformNotice) = state.update { it.copy(notices = it.notices - notice) }

    override fun applyUpdate() {
        calls += "update"
    }
}
