package com.leclaude.tableurplus.feature.achievements

import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.achievements.Achievement
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageVector
import org.jetbrains.compose.resources.getDrawableResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AchievementIconsTest {

    /** Chaque icône se lit comme image vectorielle : sinon, elle serait vide à l'écran. */
    @OptIn(ExperimentalResourceApi::class)
    @Test
    fun everyIconDecodes() = runTest {
        val environment = getSystemResourceEnvironment()
        Achievement.entries.forEach {
            getDrawableResourceBytes(environment, it.icon).decodeToImageVector(Density(1f))
        }
    }

    @Test
    fun everyAchievementHasItsOwnNameAndIcon() {
        val count = Achievement.entries.size
        assertEquals(count, Achievement.entries.map { it.label }.distinct().size)
        assertEquals(count, Achievement.entries.map { it.icon }.distinct().size)
    }
}
