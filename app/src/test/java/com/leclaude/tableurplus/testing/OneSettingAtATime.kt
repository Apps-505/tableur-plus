package com.leclaude.tableurplus.testing

import java.lang.reflect.Modifier
import kotlin.test.assertEquals

/**
 * Copies de [base], une classe de réglages, avec un seul réglage différent à la fois. Les réglages sont lus dans la
 * classe elle-même : un réglage ajouté plus tard est essayé sans rien changer ici.
 *
 * @param samples valeurs à essayer pour chaque réglage qui n'est pas un simple oui ou non, d'après son nom.
 */
fun <T : Any> oneSettingAtATime(base: T, samples: Map<String, List<Any>>): List<T> {
    val fields = base.javaClass.declaredFields
        .filterNot { Modifier.isStatic(it.modifiers) || it.isSynthetic }
        .onEach { it.isAccessible = true }
    val constructor = base.javaClass.declaredConstructors.single { constructor ->
        !constructor.isSynthetic && constructor.parameterTypes.toList() == fields.map { it.type }
    }
    val current = fields.map { it.get(base) }
    return fields.flatMapIndexed { index, field ->
        val value = current[index]
        val others = if (value is Boolean) {
            listOf(!value)
        } else {
            checkNotNull(samples[field.name]) { "Réglage « ${field.name} » : donner des valeurs à essayer" }
        }
        others.map { other ->
            val arguments = current.toMutableList().also { it[index] = other }
            val copy = checkNotNull(base.javaClass.cast(constructor.newInstance(*arguments.toTypedArray())))
            assertEquals(arguments, fields.map { it.get(copy) }, "Réglage « ${field.name} » mal essayé")
            copy
        }
    }
}
