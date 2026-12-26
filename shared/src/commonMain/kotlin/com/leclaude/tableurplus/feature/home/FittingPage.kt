package com.leclaude.tableurplus.feature.home

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import kotlin.Unit

/**
 * [main], puis autant de lignes que l'écran peut en montrer sans défiler, au plus [rows] : [lines] reçoit leur nombre.
 * L'écran ne défile que si [main] ne tient pas à lui seul.
 */
@Composable
internal fun FittingPage(rows: Int, main: @Composable () -> Unit, lines: @Composable (Int) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenHeight = constraints.maxHeight
        SubcomposeLayout(modifier = Modifier.verticalScroll(rememberScrollState())) { constraints ->
            val top = subcompose("main", main).first().measure(constraints)
            val list = (rows downTo 1).firstNotNullOfOrNull { count ->
                subcompose(count) { lines(count) }
                    .first()
                    .measure(constraints)
                    .takeIf { top.height + it.height <= screenHeight }
            }
            layout(constraints.maxWidth, top.height + (list?.height ?: 0)) {
                top.place(0, 0)
                list?.place(0, top.height)
            }
        }
    }
}
