@file:OptIn(ExperimentalWasmJsInterop::class)

package com.leclaude.tableurplus.web

import com.leclaude.tableurplus.core.InstallOption
import com.leclaude.tableurplus.core.PlatformFeatures
import com.leclaude.tableurplus.core.PlatformNotice
import com.leclaude.tableurplus.core.PlatformState
import com.leclaude.tableurplus.platform.tableurPlusWeb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Suit ce que le navigateur permet et annonce. Les messages déjà vus sont notés dans le navigateur. */
class WebPlatformFeatures(private val scope: CoroutineScope = MainScope()) : PlatformFeatures {

    private val current = MutableStateFlow(PlatformState())
    override val state: StateFlow<PlatformState> = current.asStateFlow()

    init {
        onInstallOption(tableurPlusWeb.installOption())
        scope.launch {
            while (true) onInstallOption(tableurPlusWeb.nextInstallOption().await<JsString>().toString())
        }
        scope.launch {
            val ready = tableurPlusWeb.waitForUpdate().await<JsBoolean>().toBoolean()
            current.update { it.copy(updateReady = ready) }
        }
        scope.launch {
            val answer = tableurPlusWeb.persist().await<JsString>().toString()
            show(PlatformNotice.STORAGE, visible = answer == "no")
        }
    }

    override fun install() {
        scope.launch { tableurPlusWeb.install().await<JsAny?>() }
    }

    override fun answer(notice: PlatformNotice) {
        tableurPlusWeb.answer(notice.name)
        show(notice, visible = false)
    }

    override fun applyUpdate() {
        scope.launch { tableurPlusWeb.applyUpdate().await<JsAny?>() }
    }

    private fun onInstallOption(value: String) {
        val option = when (value) {
            "prompt" -> InstallOption.PROMPT
            "ios" -> InstallOption.IOS_INSTRUCTIONS
            else -> InstallOption.NONE
        }
        current.update { it.copy(install = option) }
        show(PlatformNotice.INSTALL, visible = option != InstallOption.NONE)
    }

    private fun show(notice: PlatformNotice, visible: Boolean) = current.update {
        val shown = visible && !tableurPlusWeb.answered(notice.name)
        it.copy(notices = if (shown) it.notices + notice else it.notices - notice)
    }
}
