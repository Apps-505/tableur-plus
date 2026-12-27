package com.leclaude.tableurplus.feature.platform

import androidx.lifecycle.ViewModel
import com.leclaude.tableurplus.core.PlatformFeatures
import com.leclaude.tableurplus.core.PlatformNotice
import com.leclaude.tableurplus.core.PlatformState
import kotlinx.coroutines.flow.StateFlow

/** Installation, protection des données et mise à jour de la version web. */
class PlatformViewModel(private val features: PlatformFeatures) : ViewModel() {
    val state: StateFlow<PlatformState> = features.state

    fun install() = features.install()

    fun answer(notice: PlatformNotice) = features.answer(notice)

    fun applyUpdate() = features.applyUpdate()
}
