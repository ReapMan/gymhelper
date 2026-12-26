package com.example.gymtracker

import com.example.gymtracker.ui.*
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutRecoveryTest {
    @Test fun oldSessionWithThreeSets() {
        assertEquals(listOf(8L), restorePlanIds(emptyList(), emptyList(), listOf(8, 8, 8)))
    }
    @Test fun keepOrderAndUnstartedExercises() {
        assertEquals(listOf(7L, 3L, 2L, 9L), restorePlanIds(listOf(7, 3), listOf(2, 7), listOf(3, 9, 9)))
    }
    @Test fun deepSleepSkipsTicks() {
        assertEquals(125L, elapsedSeconds(850, 126200))
        assertEquals(0L, elapsedSeconds(null, 126200))
    }
    @Test fun sameBootIgnoresManualClockChange() {
        assertEquals(1234L, restoreBase(1234, true, 5000, 90000, 8000))
    }
    @Test fun rebootUsesWallTime() {
        val base = restoreBase(10000, false, 100000, 170000, 5000)
        assertEquals(65L, elapsedSeconds(base, 5000))
        assertEquals(0L, elapsedSeconds(restoreBase(500, false, 1000, 0, 100), 100))
    }
}
