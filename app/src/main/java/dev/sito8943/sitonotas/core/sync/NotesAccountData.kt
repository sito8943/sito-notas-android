package dev.sito8943.sitonotas.core.sync

import androidx.room.withTransaction
import dev.sito8943.kit.sync.AccountData
import dev.sito8943.kit.sync.AccountGuard
import dev.sito8943.kit.sync.DataOwnerStore
import dev.sito8943.kit.sync.PendingChanges
import dev.sito8943.sitonotas.core.data.NotesDatabase
import dev.sito8943.sitonotas.core.data.entity.newClientId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * El [AccountGuard] de SitoKit para esta base de datos: que las notas de una
 * cuenta no acaben en otra al cambiar de cuenta en el mismo telefono. Las
 * reglas (lo hecho sin cuenta va a la primera que entra; otra cuenta con
 * cambios pendientes espera una decision) viven en el kit; esto es lo que
 * significan en Room.
 */
fun notesAccountGuard(database: NotesDatabase, state: SyncStateStore): AccountGuard =
    AccountGuard(owner = state.asDataOwnerStore(), data = NotesAccountData(database, state))

/** Lo que observa el coordinador: cuantas filas pendientes y su `local_version` mas alta. */
fun NotesDatabase.pendingChanges(): Flow<PendingChanges> =
    sync().observePendingStats().map { PendingChanges(it.count, it.version) }

/** `data_owner` sigue donde estuvo siempre (DataStore, clave `data_owner`). */
private fun SyncStateStore.asDataOwnerStore() = object : DataOwnerStore {
    override suspend fun dataOwner(): Long? = this@asDataOwnerStore.dataOwner()

    override suspend fun setDataOwner(userId: Long) = this@asDataOwnerStore.setDataOwner(userId)
}

class NotesAccountData(
    private val database: NotesDatabase,
    private val state: SyncStateStore,
) : AccountData {

    override suspend fun pendingCount(): Int = database.sync().pendingCount()

    override suspend fun inTransaction(block: suspend () -> Unit) {
        database.withTransaction { block() }
    }

    /** Sin nada pendiente: lo de la cuenta anterior se borra de aqui (sigue en el servidor). */
    override suspend fun dropPreviousAccount() {
        database.notes().deleteSynced()
        database.categories().deleteSynced()
    }

    override suspend fun discardAll() {
        database.notes().deleteAll()
        database.categories().deleteAll()
    }

    override suspend fun clearCursors(userId: Long) = state.clearCursors(userId)

    /** Lo pendiente pasa a ser alta en la cuenta nueva, con las categorias que use. */
    override suspend fun adoptPending() {
        val notes = database.notes()
        val categories = database.categories()

        val keptNotes = notes.getAll().filter { it.pending && !it.purged }
        // Borrar para siempre algo de la otra cuenta no tiene sentido en esta.
        notes.deleteByIds(notes.getAll().filter { it.purged }.map { it.id })
        keptNotes.filter { it.remoteId != null }.forEach { notes.unlinkRemote(it.id, newClientId()) }

        val usedByKept = keptNotes.flatMap { notes.categoryIdsOf(it.id) }.toSet()
        val allCategories = categories.getAll()
        categories.deleteByIds(allCategories.filter { it.purged }.map { it.id })
        allCategories
            .filter { !it.purged && it.remoteId != null && (it.dirty || it.id in usedByKept) }
            .forEach { categories.unlinkRemote(it.id, newClientId()) }

        notes.deleteSynced()
        categories.deleteSynced()
    }
}
