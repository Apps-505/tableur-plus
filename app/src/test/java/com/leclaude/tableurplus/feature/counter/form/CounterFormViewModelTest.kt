package com.leclaude.tableurplus.feature.counter.form

import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.repository.CounterUse
import com.leclaude.tableurplus.feature.counter.setup.CounterEndChoices
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.testing.CounterGames
import com.leclaude.tableurplus.testing.FakeCounterRepository
import com.leclaude.tableurplus.testing.MainDispatcherRule
import com.leclaude.tableurplus.testing.assertReported
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CounterFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val errors = ActionErrors()
    private val belote = CounterUse(CounterGames.belote, games = 3)
    private val golf =
        CounterUse(Counter(2, "Golf", "duck", ScoreOrder.LOWEST_WINS, CounterEnd.RoundCount(9)), games = 0)
    private val repository = FakeCounterRepository(listOf(belote, golf))
    private val viewModel = CounterFormViewModel(repository, errors)
    private val form get() = assertNotNull(viewModel.form.value)

    @Test
    fun `a new counter is created and offered for the game`() {
        viewModel.create()
        assertFalse(form.canBeDeleted || form.orderLocked)
        viewModel.setName("Tarot")
        viewModel.setIcon("crown")
        viewModel.setOrder(ScoreOrder.LOWEST_WINS)
        viewModel.setEnd(CounterEnd.Manual)
        viewModel.save()
        assertNull(viewModel.form.value)
        assertEquals(3L, viewModel.created.value)
        val created = repository.counters.value.last().counter
        assertEquals(Counter(3, "Tarot", "crown", ScoreOrder.LOWEST_WINS, CounterEnd.Manual), created)
        viewModel.onCreatedShown()
        assertNull(viewModel.created.value)
    }

    @Test
    fun `a new counter starts with the highest total, 1000 points or 10 rounds`() {
        viewModel.create()
        assertEquals(ScoreOrder.HIGHEST_WINS, form.order)
        assertEquals(CounterEnd.Target(1000), form.end)
        assertEquals(CounterEnd.RoundCount(10), CounterEndChoices.DEFAULT_ROUNDS)
    }

    @Test
    fun `a new counter gets an icon that no other one has`() {
        repository.counters.value = PlayerIcons.all.filter { it.id != "crown" }.mapIndexed { index, icon ->
            CounterUse(CounterGames.belote.copy(id = index + 1L, icon = icon.id), games = 0)
        }
        viewModel.create()
        assertEquals("crown", form.icon)
    }

    @Test
    fun `a refused name keeps the form open until it changes`() {
        viewModel.create()
        viewModel.save()
        assertEquals(NameError.Blank, form.nameError)
        viewModel.setName("skyjo")
        assertNull(form.nameError)
        viewModel.save()
        assertEquals(NameError.Taken("skyjo"), form.nameError)
        viewModel.setName("BELOTE")
        viewModel.save()
        assertEquals(NameError.Taken("BELOTE"), form.nameError)
        assertFalse(form.saving)
        assertEquals(2, repository.counters.value.size)
    }

    @Test
    fun `a failed save keeps the form and can be retried`() {
        viewModel.create()
        viewModel.setName("Tarot")
        repository.failing = true
        viewModel.save()
        assertEquals(NameError.NotSaved, form.nameError)
        assertEquals("Tarot", form.name)
        assertNull(viewModel.created.value)
        repository.failing = false
        viewModel.save()
        assertNull(viewModel.form.value)
    }

    @Test
    fun `a used counter keeps its order and cannot be deleted`() {
        viewModel.edit(1)
        assertEquals(CounterFormUi.of(belote), form)
        assertTrue(form.orderLocked)
        assertFalse(form.canBeDeleted)
        viewModel.setOrder(ScoreOrder.LOWEST_WINS)
        viewModel.setName("Belote bridgée")
        viewModel.setEnd(CounterEnd.Target(2000))
        viewModel.delete()
        assertEquals(2, repository.counters.value.size)
        viewModel.save()
        val saved = CounterGames.belote.copy(name = "Belote bridgée", end = CounterEnd.Target(2000))
        assertEquals(saved, repository.counters.value.first().counter)
        assertNull(viewModel.created.value)
    }

    @Test
    fun `an unused counter can change its order and be deleted`() = runTest {
        viewModel.edit(2)
        viewModel.setOrder(ScoreOrder.HIGHEST_WINS)
        assertEquals(ScoreOrder.HIGHEST_WINS, form.order)
        repository.failing = true
        viewModel.delete()
        errors.assertReported()
        assertEquals(2L, form.editing?.id)
        repository.failing = false
        viewModel.delete()
        assertNull(viewModel.form.value)
        assertEquals(listOf(belote), repository.counters.value)
    }

    @Test
    fun `closing forgets the changes, a missing counter opens nothing`() {
        viewModel.edit(1)
        viewModel.setName("Autre")
        viewModel.close()
        assertNull(viewModel.form.value)
        assertEquals(listOf(belote, golf), repository.counters.value)
        viewModel.edit(9)
        assertNull(viewModel.form.value)
    }
}
