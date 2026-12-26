package com.vikasdubey.unplugg.data.repository

import com.vikasdubey.unplugg.data.db.BlockSchedule
import com.vikasdubey.unplugg.data.db.BlockScheduleDao
import com.vikasdubey.unplugg.util.DayOfWeekBits
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleRepository @Inject constructor(
    private val dao: BlockScheduleDao
) {
    fun getSchedules(): Flow<List<BlockSchedule>> = dao.getAll()

    suspend fun getSchedule(scheduleId: Long): BlockSchedule? = dao.getById(scheduleId)

    suspend fun insertSchedule(schedule: BlockSchedule): Long = dao.insert(schedule)

    suspend fun updateSchedule(schedule: BlockSchedule) = dao.update(schedule)

    suspend fun deleteSchedule(schedule: BlockSchedule) = dao.delete(schedule)

    /**
     * Schedules covering [now], including windows that wrap past midnight.
     *
     * For a wrap-around window the selected weekday is the day the window **starts** — a Monday
     * 23:00–10:00 schedule runs Monday night into Tuesday morning. That means the morning portion
     * has to be matched against *yesterday's* bit, not today's, which is why both are computed.
     *
     * A schedule whose start equals its end is treated as never active rather than as a 24-hour
     * window; the ambiguity isn't worth guessing at, and the UI blocks creating one.
     */
    suspend fun getActiveSchedules(now: LocalDateTime): List<BlockSchedule> {
        val nowMinutes = now.hour * 60 + now.minute
        val todayBit = DayOfWeekBits.bitFor(now.dayOfWeek)
        val yesterdayBit = DayOfWeekBits.bitFor(now.minusDays(1).dayOfWeek)

        return dao.getAllOnce().filter { schedule ->
            val start = schedule.startHour * 60 + schedule.startMinute
            val end = schedule.endHour * 60 + schedule.endMinute
            val runsToday = (schedule.daysOfWeek and todayBit) != 0
            val startedYesterday = (schedule.daysOfWeek and yesterdayBit) != 0

            when {
                start == end -> false
                start < end -> runsToday && nowMinutes >= start && nowMinutes < end
                // Wrap-around: either late on a selected day, or early on the day after one.
                else -> (runsToday && nowMinutes >= start) ||
                    (startedYesterday && nowMinutes < end)
            }
        }
    }
}

/** True when the window runs past midnight into the next day. */
fun BlockSchedule.isOvernight(): Boolean =
    (endHour * 60 + endMinute) <= (startHour * 60 + startMinute)
