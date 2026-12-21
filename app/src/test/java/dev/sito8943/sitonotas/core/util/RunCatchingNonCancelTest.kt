package dev.sito8943.sitonotas.core.util

import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RunCatchingNonCancelTest {

    @Test
    fun `returns the value`() {
        assertEquals(3, runCatchingNonCancel { 3 }.getOrNull())
    }

    @Test
    fun `wraps other failures`() {
        val result = runCatchingNonCancel { error("boom") }
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun `rethrows cancellation`() {
        try {
            runCatchingNonCancel { throw CancellationException("stop") }
            fail("expected CancellationException")
        } catch (expected: CancellationException) {
            assertEquals("stop", expected.message)
        }
    }
}
