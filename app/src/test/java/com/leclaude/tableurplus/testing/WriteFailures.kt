package com.leclaude.tableurplus.testing

import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import com.leclaude.tableurplus.data.db.TableurPlusDatabase
import kotlinx.coroutines.CancellationException
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Pannes simulées pendant un enregistrement, dans la vraie base : un déclencheur SQLite compte les lignes écrites et
 * refuse celle du rang choisi, comme le ferait un disque plein.
 */
class WriteFailures(private val database: TableurPlusDatabase) {

    private lateinit var tables: List<String>

    suspend fun install() {
        tables = rows("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE '%room%'")
            .mapNotNull { it.single() }
            .filterNot { it.startsWith("android_") || it.startsWith("sqlite_") }
        val triggers = tables.flatMap { table ->
            listOf("INSERT", "UPDATE", "DELETE").map { write ->
                """
                CREATE TRIGGER failure_${table}_$write AFTER $write ON $table BEGIN
                    UPDATE failure SET countdown = countdown - 1;
                    SELECT RAISE(ABORT, '$FAILURE') FROM failure WHERE countdown = 0;
                END
                """
            }
        }
        val counter = listOf("CREATE TABLE failure (countdown INTEGER NOT NULL)", "INSERT INTO failure VALUES (0)")
        (counter + triggers).forEach { execute(it) }
    }

    /**
     * Fait échouer [write] à la première ligne écrite, puis à la deuxième, et ainsi de suite jusqu'à ce qu'elle
     * réussisse. Après chaque panne, la base doit être exactement celle d'avant.
     */
    suspend fun <T> atEveryRow(label: String, write: suspend () -> T): T {
        val before = content()
        for (row in 1..MAX_ROWS) {
            failAt(row)
            val result = attempt(write)
            failAt(NEVER)
            val error = result.exceptionOrNull()
            if (error == null) {
                assertTrue(row > 2, "$label : une seule ligne écrite, rien ne peut l'être à moitié")
                assertNotEquals(before, content(), "$label : rien n'a été enregistré")
                return result.getOrThrow()
            }
            assertTrue(FAILURE in error.message.orEmpty(), "$label, ligne $row : autre erreur, $error")
            assertEquals(before, content(), "$label, panne à la ligne $row : écrit à moitié")
        }
        error("$label : plus de $MAX_ROWS lignes écrites")
    }

    @Suppress("TooGenericExceptionCaught") // Le type de l'erreur dépend du pilote SQLite.
    private suspend fun <T> attempt(write: suspend () -> T): Result<T> = try {
        Result.success(write())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun failAt(row: Int) = execute("UPDATE failure SET countdown = $row")

    private suspend fun execute(sql: String) =
        database.useWriterConnection { connection -> connection.usePrepared(sql) { it.step() } }

    private suspend fun content(): Map<String, List<List<String?>>> = tables.associateWith { rows("SELECT * FROM $it") }

    private suspend fun rows(sql: String): List<List<String?>> = database.useReaderConnection { connection ->
        connection.usePrepared(sql) { row ->
            buildList {
                while (row.step()) {
                    add(List(row.getColumnCount()) { if (row.isNull(it)) null else row.getText(it) })
                }
            }
        }
    }

    private companion object {
        const val FAILURE = "panne simulee"
        const val NEVER = 0
        const val MAX_ROWS = 500
    }
}
