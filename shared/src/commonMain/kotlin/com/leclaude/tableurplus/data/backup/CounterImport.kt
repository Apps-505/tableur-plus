package com.leclaude.tableurplus.data.backup

import com.leclaude.tableurplus.data.db.counter.CounterDao
import com.leclaude.tableurplus.data.db.counter.CounterMapper
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.ui.icons.PlayerIcons

/** Compteurs d'un fichier de sauvegarde, retrouvés dans la base ou ajoutés ; à appeler dans une transaction. */
internal class CounterImport(private val counterDao: CounterDao) {

    /** Compteur dans la base de chaque identifiant du fichier. */
    suspend fun counters(file: BackupFile): Map<Long, Counter> =
        file.counters.associate { it.id to counter(CounterBackupMapper.toDomain(it), it.createdAt) }

    /**
     * Même nom et même sens : c'est le même compteur, avec les réglages de la base. Même nom et sens contraire : ses
     * scores ne se comparent pas, il s'appelle alors « Belote (2) ».
     */
    private suspend fun counter(counter: Counter, createdAt: Long): Counter {
        var number = 1
        while (true) {
            val name = if (number == 1) counter.name else "${counter.name} ($number)"
            val existing = counterDao.findByKey(PlayerNames.key(name))
            if (existing == null) return insert(counter.copy(name = name), createdAt)
            if (existing.scoreOrder == counter.order) return CounterMapper.toDomain(existing)
            number++
        }
    }

    private suspend fun insert(counter: Counter, createdAt: Long): Counter {
        val icon = counter.icon.takeIf { PlayerIcons.find(it) != null }
            ?: PlayerIcons.randomId(counterDao.getAllCounters().map { it.icon })
        val added = counter.copy(id = 0, icon = icon)
        return added.copy(id = counterDao.insertCounter(CounterMapper.toEntity(added, createdAt)))
    }
}
