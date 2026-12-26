package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.db.BlockSchedule
import com.vikasdubey.unplugg.data.db.BlockScheduleDao
import com.vikasdubey.unplugg.util.DayOfWeekBits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/**
 * Covers [ScheduleRepository.getActiveSchedules], especially windows that wrap past midnight —
 * the case that once silently never fired.
 */
class ScheduleRepositoryTest {

    private class FakeDao(private val schedules: List<BlockSchedule>) : BlockScheduleDao {
        override fun getAll(): Flow<List<BlockSchedule>> = flowOf(schedules)
        override suspend fun getAllOnce(): List<BlockSchedule> = schedules
        override suspend fun getById(scheduleId: Long): BlockSchedule? =
            schedules.find { it.id == scheduleId }

        override suspend fun insert(schedule: BlockSchedule): Long = 0
        override suspend fun update(schedule: BlockSchedule) = Unit
        override suspend fun delete(schedule: BlockSchedule) = Unit
    }

    private fun repositoryWith(vararg schedules: BlockSchedule) =
        ScheduleRepository(FakeDao(schedules.toList()))

    private fun schedule(
        startHour: Int,
        startMinute: Int = 0,
        endHour: Int,
        endMinute: Int = 0,
        days: Int
    ) = BlockSchedule(
        id = 1,
        name = "test",
        startHour = startHour,
        startMinute = startMinute,
        endHour = endHour,
        endMinute = endMinute,
        daysOfWeek = days,
        packageNames = "com.example.app"
    )

    // 2026-07-20 is a Monday, so these fixtures read unambiguously.
    private fun mondayAt(hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 7, 20, hour, minute)
    private fun tuesdayAt(hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 7, 21, hour, minute)

    @Test
    fun `same-day window is active inside its range`() = runTest {
        val repository = repositoryWith(schedule(9, endHour = 17, days = DayOfWeekBits.MONDAY))
        assertEquals(1, repository.getActiveSchedules(mondayAt(12)).size)
    }

    @Test
    fun `same-day window is inactive outside its range`() = runTest {
        val repository = repositoryWith(schedule(9, endHour = 17, days = DayOfWeekBits.MONDAY))
        assertTrue(repository.getActiveSchedules(mondayAt(18)).isEmpty())
    }

    @Test
    fun `same-day window ignores days that aren't selected`() = runTest {
        val repository = repositoryWith(schedule(9, endHour = 17, days = DayOfWeekBits.MONDAY))
        assertTrue(repository.getActiveSchedules(tuesdayAt(12)).isEmpty())
    }

    @Test
    fun `overnight window is active in its evening portion on the selected day`() = runTest {
        val repository = repositoryWith(schedule(23, endHour = 10, days = DayOfWeekBits.MONDAY))
        assertEquals(1, repository.getActiveSchedules(mondayAt(23, 30)).size)
    }

    /** The regression that mattered: the morning half belongs to the *previous* day's bit. */
    @Test
    fun `overnight window is active next morning when it started on the selected day`() = runTest {
        val repository = repositoryWith(schedule(23, endHour = 10, days = DayOfWeekBits.MONDAY))
        assertEquals(1, repository.getActiveSchedules(tuesdayAt(7)).size)
    }

    @Test
    fun `overnight window is inactive in the gap between end and start`() = runTest {
        val repository = repositoryWith(schedule(23, endHour = 10, days = DayOfWeekBits.MONDAY))
        assertTrue(repository.getActiveSchedules(mondayAt(15)).isEmpty())
    }

    @Test
    fun `overnight window does not leak into a morning whose previous day wasn't selected`() =
        runTest {
            // Only Monday is selected, so Monday morning (preceded by Sunday) must stay clear.
            val repository = repositoryWith(schedule(23, endHour = 10, days = DayOfWeekBits.MONDAY))
            assertTrue(repository.getActiveSchedules(mondayAt(7)).isEmpty())
        }

    @Test
    fun `boundaries are inclusive of start and exclusive of end`() = runTest {
        val repository = repositoryWith(schedule(9, endHour = 17, days = DayOfWeekBits.MONDAY))
        assertEquals(1, repository.getActiveSchedules(mondayAt(9, 0)).size)
        assertTrue(repository.getActiveSchedules(mondayAt(17, 0)).isEmpty())
    }

    @Test
    fun `equal start and end is never active`() = runTest {
        val repository = repositoryWith(schedule(9, endHour = 9, days = DayOfWeekBits.MONDAY))
        assertTrue(repository.getActiveSchedules(mondayAt(9)).isEmpty())
        assertTrue(repository.getActiveSchedules(mondayAt(15)).isEmpty())
    }

    @Test
    fun `isOvernight identifies wrap-around windows`() {
        assertTrue(schedule(23, endHour = 10, days = DayOfWeekBits.MONDAY).isOvernight())
        assertFalse(schedule(9, endHour = 17, days = DayOfWeekBits.MONDAY).isOvernight())
    }
}
