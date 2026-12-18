package dev.sito8943.sitonotas.feature.sharing

import dev.sito8943.kit.network.newErrorId

/**
 * Counts consecutive failures of one online load. The first failure only
 * offers Retry; when the retry fails too, the user gets a short error ID to
 * quote (the kit's copyable "Error ID").
 */
class FailureStreak(private val newId: () -> String = { newErrorId() }) {
    private var failures = 0

    fun succeeded() {
        failures = 0
    }

    /** Records a failure; returns the error ID from the second one on, else null. */
    fun failed(): String? {
        failures++
        return if (failures >= 2) newId() else null
    }
}
