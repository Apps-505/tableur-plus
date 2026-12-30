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
import com.leclaude.tableurplus.resources.game_counter
import com.leclaude.tableurplus.resources.game_counter_name
import com.leclaude.tableurplus.resources.game_papayoo
import com.leclaude.tableurplus.resources.game_papayoo_name
import com.leclaude.tableurplus.resources.game_skull_king
import com.leclaude.tableurplus.resources.game_skull_king_name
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
    SKULL_KING(GameType.SKULL_KING, Res.string.game_skull_king_name, Res.drawable.game_skull_king),

    /** Écrans communs à tous les compteurs ; une partie montre le sien ([ShownCounter]). */
    COUNTER(GameType.COUNTER, Res.string.game_counter_name, Res.drawable.game_counter),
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
            GameType.COUNTER -> COUNTER
            GameType.SKULL_KING -> SKULL_KING
        }
    }
}

/** Icône du jeu. [described] : lire son nom à voix haute, quand il n'est pas écrit à côté. */
@Composable
fun GameIcon(game: ShownGame, modifier: Modifier = Modifier, size: Dp = 44.dp, described: Boolean = true) {
    val description = if (described) game.title() else null
    // Sans `else` : un cas ajouté à ShownGame sans icône ne compile pas.
    when (game) {
        is PlayableGame -> Image(
            painter = painterResource(game.icon),
            contentDescription = description,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * CORNER_RATIO)),
        )

        is ShownCounter -> CounterIcon(game.icon, modifier, size, name = description)
    }
}

private const val CORNER_RATIO = 0.27f
