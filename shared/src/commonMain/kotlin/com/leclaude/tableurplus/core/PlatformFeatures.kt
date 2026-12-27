package com.leclaude.tableurplus.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Installation de la version web sur l'écran d'accueil. */
enum class InstallOption {
    /** Sans objet : appli Android, version web déjà installée, ou navigateur qui ne le permet pas. */
    NONE,

    /** Le navigateur ouvre lui-même la proposition d'installation. */
    PROMPT,

    /** iPhone et iPad : à faire soi-même, par « Partager › Sur l'écran d'accueil ». */
    IOS_INSTRUCTIONS,
}

/** Message de l'accueil montré une seule fois. */
enum class PlatformNotice { INSTALL, STORAGE }

/**
 * Ce que la version web signale ; rien sur Android.
 *
 * @property notices messages de l'accueil qui n'ont pas encore reçu de réponse.
 * @property updateReady une nouvelle version du site est prête.
 */
data class PlatformState(
    val install: InstallOption = InstallOption.NONE,
    val notices: Set<PlatformNotice> = emptySet(),
    val updateReady: Boolean = false,
)

/** Installation, protection des données et mise à jour de la version web (docs/REGLES.md, § 10). */
interface PlatformFeatures {
    val state: StateFlow<PlatformState>

    /** Ouvre la proposition d'installation du navigateur ([InstallOption.PROMPT]). */
    fun install()

    /** Le message a reçu une réponse : il ne revient plus. */
    fun answer(notice: PlatformNotice)

    /** Recharge la page sur la nouvelle version. */
    fun applyUpdate()
}

/** Android : le système s'occupe de l'installation et des mises à jour. */
object NoPlatformFeatures : PlatformFeatures {
    override val state: StateFlow<PlatformState> = MutableStateFlow(PlatformState())

    override fun install() = Unit

    override fun answer(notice: PlatformNotice) = Unit

    override fun applyUpdate() = Unit
}
