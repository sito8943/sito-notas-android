package dev.sito8943.sitonotas.feature.sync

import dev.sito8943.kit.sync.SyncStatus

/**
 * Lo que la barra de Notas muestra mientras la sincronizacion este rota:
 * persistente (no un snackbar), se apaga solo cuando una pasada sale bien.
 */
sealed interface SyncMarker {
    /** Algunos cambios no subieron; [failed] de ellos. */
    data class Partial(val failed: Int) : SyncMarker

    /** La pasada entera fallo por el servidor. Sin red no hay marca: no es un error. */
    data object Failed : SyncMarker

    companion object {
        fun of(status: SyncStatus): SyncMarker? = when (status) {
            is SyncStatus.PartialFailure -> Partial(status.failed)
            is SyncStatus.Failed -> if (status.offline) null else Failed
            else -> null
        }
    }
}
