package com.arcfuel.fasting.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FastTimeRulesTest {

    private val now = 1_000_000_000L
    private val hour = 3_600_000L

    @Test
    fun `a running fast can start in the past`() {
        assertNull(FastTimeRules.validate(startedAtMillis = now - 10 * hour, endedAtMillis = null, nowMillis = now))
    }

    @Test
    fun `a start time in the future is rejected`() {
        assertEquals(FastTimeError.START_IN_FUTURE, FastTimeRules.validate(now + 1, null, now))
    }

    @Test
    fun `an end time in the future is rejected`() {
        assertEquals(FastTimeError.END_IN_FUTURE, FastTimeRules.validate(now - 2 * hour, now + 1, now))
    }

    @Test
    fun `an end time before the start is rejected`() {
        assertEquals(FastTimeError.END_BEFORE_START, FastTimeRules.validate(now - hour, now - 2 * hour, now))
    }

    @Test
    fun `a finished fast that ends after it starts is accepted`() {
        assertNull(FastTimeRules.validate(now - 12 * hour, now - hour, now))
    }
}
