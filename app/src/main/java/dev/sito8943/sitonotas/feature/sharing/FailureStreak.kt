package dev.sito8943.sitonotas.feature.sharing

import dev.sito8943.kit.network.errorIdFor

/**
 * Counts consecutive failures of one online load. The first failure only
 * offers Retry; when the retry fails too, the user gets a short error ID to
 * quote (the kit's copyable "Error ID"): the failed call's request id, the
 * same one the server logged, or a short code when there was no call.
 */
class FailureStreak(private val newId: (Throwable?) -> String = ::errorIdFor) {
    private var failures = 0

    fun succeeded() {
        failures = 0
    }

    /** Records a failure; returns the error ID from the second one on, else null. */
    fun failed(error: Throwable? = null): String? {
        failures++
        return if (failures >= 2) newId(error) else null
    }
}
