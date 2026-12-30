package com.leclaude.tableurplus.feature.counter.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.tableurplus.core.ActionErrors
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.repository.CounterRepository
import com.leclaude.tableurplus.feature.players.saveName
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Volet de création et de modification d'un compteur ; la saisie reste locale jusqu'à l'enregistrement. */
class CounterFormViewModel(private val counterRepository: CounterRepository, private val errors: ActionErrors) :
    ViewModel() {

    /** Volet ouvert ; null s'il est fermé. */
    private val _form = MutableStateFlow<CounterFormUi?>(null)
    val form: StateFlow<CounterFormUi?> = _form.asStateFlow()

    /** Compteur qui vient d'être créé, à choisir pour la partie ; remis à null par [onCreatedShown]. */
    private val _created = MutableStateFlow<Long?>(null)
    val created: StateFlow<Long?> = _created.asStateFlow()

    /** Nouveau compteur, avec une icône tirée au hasard parmi celles qu'aucun autre n'a. */
    fun create() {
        viewModelScope.launch {
            val used = counterRepository.observeCounters().first().map { it.counter.icon }
            _form.value = CounterFormUi(icon = PlayerIcons.randomId(used))
        }
    }

    fun edit(counterId: Long) {
        viewModelScope.launch {
            _form.value = counterRepository.observeCounters().first()
                .firstOrNull { it.counter.id == counterId }
                ?.let(CounterFormUi::of)
        }
    }

    fun setName(name: String) = change { it.copy(name = name, nameError = null) }

    fun setIcon(icon: String) = change { it.copy(icon = icon) }

    fun setOrder(order: ScoreOrder) = change { if (it.orderLocked) it else it.copy(order = order) }

    fun setEnd(end: CounterEnd) = change { it.copy(end = end) }

    fun close() {
        _form.value = null
    }

    /** Enregistre, puis ferme le volet ; un nom refusé ou un échec s'affiche sous le nom, et la saisie est gardée. */
    fun save() {
        val current = _form.value?.takeIf { !it.saving } ?: return
        change { it.copy(saving = true, nameError = null) }
        viewModelScope.launch {
            val counter = current.toCounter()
            val error = saveName {
                if (current.editing == null) {
                    counterRepository.createCounter(counter).onSuccess { _created.value = it }
                } else {
                    counterRepository.updateCounter(counter)
                }
            }
            if (error == null) close() else change { it.copy(saving = false, nameError = error) }
        }
    }

    /** Supprime le compteur, sans partie, et ferme le volet ; un échec est signalé et le volet reste ouvert. */
    fun delete() {
        val counter = _form.value?.takeIf { it.canBeDeleted }?.editing ?: return
        viewModelScope.launch {
            val deleted = errors.guard {
                check(counterRepository.deleteCounter(counter.id)) { "Le compteur ${counter.id} a des parties" }
            }
            if (deleted) close()
        }
    }

    fun onCreatedShown() {
        _created.value = null
    }

    private fun change(edit: (CounterFormUi) -> CounterFormUi) = _form.update { it?.let(edit) }
}
