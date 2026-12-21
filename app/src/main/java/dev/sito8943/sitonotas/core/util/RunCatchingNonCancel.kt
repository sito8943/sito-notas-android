package dev.sito8943.sitonotas.core.util

import kotlin.coroutines.cancellation.CancellationException

/**
 * Like [runCatching], but rethrows [CancellationException] so a cancelled coroutine stops
 * instead of turning into a failure result. Use it in `suspend` code.
 *
 * SitoKit candidate: FocusHabit has its own copy (`core/util/RunCatchingNonCancel.kt`).
 */
inline fun <T> runCatchingNonCancel(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
