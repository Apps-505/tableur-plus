@file:OptIn(ExperimentalSerializationApi::class)

package com.leclaude.tableurplus.data.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.descriptors.elementDescriptors
import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

/**
 * Champs du fichier de sauvegarde, figés pour chaque version du format (`app/src/test/resources/backup-format`). Tout
 * champ ajouté, retiré ou modifié échoue ici, pour ne jamais oublier de décider si la version change (ADR 0010).
 */
class BackupFormatTest {

    private val version = BackupFile.CURRENT_VERSION

    /** Une ligne par champ : « SkyjoBackupScore.cards: INT ». */
    private fun fields(descriptor: SerialDescriptor, seen: MutableSet<String> = mutableSetOf()): List<String> {
        val own = if (descriptor.kind == StructureKind.CLASS && seen.add(descriptor.name)) {
            (0 until descriptor.elementsCount).map { index ->
                val optional = if (descriptor.isElementOptional(index)) ", facultatif" else ""
                val type = type(descriptor.getElementDescriptor(index))
                "${descriptor.name}.${descriptor.getElementName(index)}: $type$optional"
            }
        } else {
            emptyList()
        }
        // Classe déjà vue : ses champs aussi.
        if (own.isEmpty() && descriptor.kind == StructureKind.CLASS) return emptyList()
        return own + descriptor.elementDescriptors.flatMap { fields(it, seen) }
    }

    private val SerialDescriptor.name get() = serialName.removeSuffix("?").substringAfterLast('.')

    private fun type(descriptor: SerialDescriptor): String {
        val name = when (descriptor.kind) {
            StructureKind.LIST -> "liste de ${type(descriptor.getElementDescriptor(0))}"
            StructureKind.CLASS -> descriptor.name
            else -> descriptor.kind.toString()
        }
        return if (descriptor.isNullable) "$name ou null" else name
    }

    private fun frozen(number: Int): List<String>? =
        File("src/test/resources/backup-format/v$number.txt").takeIf { it.exists() }?.readLines()

    @Test
    fun `the format only changes with a decision about its version`() {
        val current = fields(BackupFile.serializer().descriptor)
        // Version tout juste incrémentée : ce qui change depuis la précédente.
        val before = frozen(version) ?: frozen(version - 1).orEmpty()
        val changes = (current - before.toSet()).map { "+ $it" } + (before - current.toSet()).map { "- $it" }
        assertTrue(
            changes.isEmpty() && frozen(version) != null,
            """
            Contenu de la sauvegarde modifié, ou fichier backup-format/v$version.txt absent (ADR 0010).
            Champ facultatif sans effet sur un score : compléter v$version.txt avec les lignes ci-dessous.
            Tout le reste, dont une variante comptée ou un jeu : incrémenter CURRENT_VERSION, puis créer le fichier de
            la nouvelle version, copie du précédent avec ces lignes. Ne pas toucher à ceux des versions d'avant.
            """.trimIndent() + changes.joinToString("") { "\n$it" },
        )
    }

    @Test
    fun `each version has its sample`() {
        val samples = checkNotNull(File("src/test/resources/backups").list()).toList()
        val missing = (1..version).filter { number -> samples.none { it.endsWith("-v$number.json") } }
        assertTrue(missing.isEmpty(), "Sauvegarde d'exemple absente pour les versions $missing (BackupSamplesTest)")
    }
}
