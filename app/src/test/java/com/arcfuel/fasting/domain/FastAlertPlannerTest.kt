package com.arcfuel.fasting.domain

import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FastAlertPlannerTest {

    private fun hours(value: Long) = TimeUnit.HOURS.toMillis(value)

    @Test
    fun `sixteen hour fast reminds every two hours then completes at the goal`() {
        val plan = FastAlertPlanner.plan(16)

        assertEquals((1..7).map { hours(it * 2L) } + hours(16), plan.map { it.delayMillis })
        assertEquals("14h 0m left on your 16h fast.", plan[0].body)
        assertEquals("2h 0m left on your 16h fast.", plan[6].body)
        assertTrue(plan.last().isCompletion)
        assertEquals(1, plan.count { it.isCompletion })
    }

    @Test
    fun `reminder shows minutes left for a goal that is not a multiple of two hours`() {
        val plan = FastAlertPlanner.plan(5)

        assertEquals(listOf(hours(2), hours(4), hours(5)), plan.map { it.delayMillis })
        assertEquals("3h 0m left on your 5h fast.", plan[0].body)
        assertEquals("1h 0m left on your 5h fast.", plan[1].body)
    }

    @Test
    fun `one hour fast has only the completion alert`() {
        val plan = FastAlertPlanner.plan(1)

        assertEquals(1, plan.size)
        assertTrue(plan.single().isCompletion)
    }

    @Test
    fun `alerts already passed are skipped and the rest count down from now`() {
        val upcoming = FastAlertPlanner.upcoming(targetHours = 5, elapsedMillis = hours(3))

        assertEquals(listOf(hours(1), hours(2)), upcoming.map { it.delayMillis })
        assertTrue(upcoming.last().isCompletion)
    }
}
