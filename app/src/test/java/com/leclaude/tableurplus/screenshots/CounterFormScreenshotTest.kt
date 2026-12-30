package com.leclaude.tableurplus.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.repository.CounterUse
import com.leclaude.tableurplus.feature.counter.form.CounterFormActions
import com.leclaude.tableurplus.feature.counter.form.CounterFormContent
import com.leclaude.tableurplus.feature.counter.form.CounterFormUi
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.testing.CounterGames
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = SMALL_PHONE)
class CounterFormScreenshotTest : ScreenshotTest() {

    private fun form(name: String, form: CounterFormUi, darkTheme: Boolean = false) = capture(name, darkTheme) {
        Box(Modifier.padding(top = 20.dp)) { CounterFormContent(form, CounterFormActions(), onDelete = {}) }
    }

    @Test
    fun create() = form("counter_form_new", CounterFormUi(name = "Belote", icon = "four_leaf_clover"))

    @Test
    fun refusedName() = form(
        "counter_form_refused_dark",
        CounterFormUi(
            name = "Skyjo",
            icon = "crown",
            order = ScoreOrder.LOWEST_WINS,
            end = CounterEnd.Manual,
            nameError = NameError.Taken("Skyjo"),
        ),
        darkTheme = true,
    )

    /** Des parties l'utilisent : « Qui gagne » verrouillé, pas de suppression. */
    @Test
    fun used() = form("counter_form_used", CounterFormUi.of(CounterUse(CounterGames.belote, games = 3)))

    /** Aucune partie : il se supprime. Valeur libre à cinq chiffres. */
    @Test
    fun unused() = form(
        "counter_form_unused",
        CounterFormUi.of(CounterUse(CounterGames.belote.copy(end = CounterEnd.Target(99_999)), games = 0)),
    )
}
