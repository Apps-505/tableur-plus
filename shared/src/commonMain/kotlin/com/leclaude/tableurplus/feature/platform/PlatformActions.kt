package com.leclaude.tableurplus.feature.platform

import com.leclaude.tableurplus.core.PlatformNotice

/** Actions des messages de la version web. */
data class PlatformActions(val onInstall: () -> Unit = {}, val onAnswer: (PlatformNotice) -> Unit = {})
