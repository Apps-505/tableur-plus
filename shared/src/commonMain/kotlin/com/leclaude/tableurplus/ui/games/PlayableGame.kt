package com.leclaude.tableurplus.ui.games

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_papayoo
import com.leclaude.tableurplus.resources.game_papayoo_name
import com.leclaude.tableurplus.resources.game_skyjo
import com.leclaude.tableurplus.resources.game_skyjo_name
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean

/** Jeux qui ont leurs écrans, dans l'ordre proposé à « Nouvelle partie », avec leur nom et leur icône. */
enum class PlayableGame(val type: GameType, val label: StringResource, val icon: DrawableResource) : ShownGame {
    PAPAYOO(GameType.PAPAYOO, Res.string.game_papayoo_name, Res.drawable.game_papayoo),
    SKYJO(GameType.SKYJO, Res.string.game_skyjo_name, Res.drawable.game_skyjo),
    ;

    override val playable get() = this
    override val played get() = PlayedGame(type)
    override val key get() = name

    @Composable
    override fun title(): String = stringResource(label)

    companion object {
        /** Sans `else` : un jeu enregistré sans écrans ne compile pas. */
        fun of(type: GameType): PlayableGame = when (type) {
            GameType.PAPAYOO -> PAPAYOO
            GameType.SKYJO -> SKYJO
        }
    }
}

/** Icône du jeu. [described] : lire son nom à voix haute, quand il n'est pas écrit à côté. */
@Composable
fun GameIcon(game: ShownGame, modifier: Modifier = Modifier, size: Dp = 44.dp, described: Boolean = true) {
    Image(
        painter = painterResource(iconOf(game)),
        contentDescription = if (described) game.title() else null,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * CORNER_RATIO)),
    )
}

/** Sans `else` : un cas ajouté à [ShownGame] sans icône ne compile pas. */
private fun iconOf(game: ShownGame): DrawableResource = when (game) {
    is PlayableGame -> game.icon
}

private const val CORNER_RATIO = 0.27f
