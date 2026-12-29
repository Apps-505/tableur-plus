package com.leclaude.tableurplus.feature.achievements

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.unit.Dp
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.achievement_medal_bronze
import com.leclaude.tableurplus.resources.achievement_medal_gold
import com.leclaude.tableurplus.resources.achievement_medal_silver
import org.jetbrains.compose.resources.painterResource

/** Une médaille par palier, du premier au dernier. */
private val medals = listOf(
    Res.drawable.achievement_medal_bronze,
    Res.drawable.achievement_medal_silver,
    Res.drawable.achievement_medal_gold,
)

/**
 * Icône d'un succès, en gris tant qu'il n'est pas obtenu ([step] à 0). Un succès à plusieurs paliers porte la
 * médaille du palier [step], en bas à droite.
 */
@Composable
internal fun AchievementMedal(achievement: Achievement, step: Int, size: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val earned = step > 0
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .background(
                if (earned) colors.primaryContainer else colors.surfaceVariant.copy(alpha = LOCKED_BACKGROUND_ALPHA),
                RoundedCornerShape(size * CORNER_RATIO),
            ),
    ) {
        Image(
            painter = painterResource(achievement.icon),
            contentDescription = null,
            colorFilter = if (earned) null else grey,
            modifier = Modifier
                .size(size * ICON_RATIO)
                .alpha(if (earned) 1f else LOCKED_ALPHA),
        )
        if (earned && achievement.steps.size > 1) {
            Image(
                painter = painterResource(medals[step - 1]),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = size * MEDAL_OFFSET_X, y = size * MEDAL_OFFSET_Y)
                    .size(size * MEDAL_RATIO),
            )
        }
    }
}

private val grey = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

private const val CORNER_RATIO = 0.28f
private const val ICON_RATIO = 0.66f
private const val LOCKED_ALPHA = 0.5f
private const val LOCKED_BACKGROUND_ALPHA = 0.55f
private const val MEDAL_RATIO = 0.5f
private const val MEDAL_OFFSET_X = 0.16f
private const val MEDAL_OFFSET_Y = 0.14f
