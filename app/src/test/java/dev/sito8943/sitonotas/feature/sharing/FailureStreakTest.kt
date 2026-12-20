package dev.sito8943.sitonotas.feature.sharing

import dev.sito8943.kit.network.ApiException
import dev.sito8943.kit.network.newErrorId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FailureStreakTest {
    @Test
    fun `first failure has no id, the failed retry has one`() {
        val streak = FailureStreak { "ABC123" }
        assertNull(streak.failed())
        assertEquals("ABC123", streak.failed())
        assertEquals("ABC123", streak.failed())
    }

    @Test
    fun `a success resets the streak`() {
        val streak = FailureStreak { "ABC123" }
        streak.failed()
        streak.succeeded()
        assertNull(streak.failed())
    }

    @Test
    fun `default ids are short, upper case and different`() {
        val streak = FailureStreak()
        streak.failed()
        val first = streak.failed()
        assertNotNull(first)
        assertEquals(6, first!!.length)
        assertTrue(first.all { it.isUpperCase() || it.isDigit() })
        assertEquals(6, newErrorId().length)
    }

    @Test
    fun `the failed call's request id is the error id`() {
        val streak = FailureStreak()
        val rejected = ApiException(status = 500, requestId = "REQ1234567")
        streak.failed(rejected)
        assertEquals("REQ1234567", streak.failed(rejected))
    }
}
