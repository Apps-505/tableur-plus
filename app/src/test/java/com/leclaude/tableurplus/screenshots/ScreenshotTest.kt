package com.leclaude.tableurplus.screenshots

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.ui.icons.LocalPlayerIcons
import com.leclaude.tableurplus.ui.theme.TableurPlusTheme
import org.junit.Rule
import org.robolectric.annotation.GraphicsMode

/** Téléphone étroit et haut, comme celui du propriétaire : les textes trop longs s'y voient. */
const val SMALL_PHONE = "fr-w360dp-h800dp-xhdpi"

/**
 * Base des tests d'écran : rendu Robolectric natif, polices et couleurs fixes, pour des captures identiques
 * partout. Références dans `app/src/test/snapshots/`.
 */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class ScreenshotTest {

    private val sampleIcons = SampleGames.icons

    @get:Rule
    val composeRule = createComposeRule()

    /**
     * [screen] : capture tout l'écran, fenêtres de dialogue comprises (sinon, le seul contenu de la page).
     * [prepare] : gestes à faire avant la capture (ouvrir un menu).
     */
    @OptIn(ExperimentalRoborazziApi::class)
    protected fun capture(
        name: String,
        darkTheme: Boolean = false,
        screen: Boolean = false,
        prepare: ComposeContentTestRule.() -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            TableurPlusTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalPlayerIcons provides sampleIcons) {
                    Surface(color = MaterialTheme.colorScheme.background, content = content)
                }
            }
        }
        composeRule.prepare()
        composeRule.waitForIdle()
        val path = "src/test/snapshots/$name.png"
        if (screen) captureScreenRoboImage(path) else composeRule.onRoot().captureRoboImage(path)
    }
}
