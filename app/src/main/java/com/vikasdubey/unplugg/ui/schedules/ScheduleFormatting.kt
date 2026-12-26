package com.vikasdubey.unplugg.ui.schedules

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.data.db.BlockSchedule
import com.vikasdubey.unplugg.data.repository.isOvernight
import com.vikasdubey.unplugg.util.DayOfWeekBits

@Composable
fun dayChipData(): List<Pair<Int, String>> = listOf(
    DayOfWeekBits.MONDAY to stringResource(R.string.day_mon_short),
    DayOfWeekBits.TUESDAY to stringResource(R.string.day_tue_short),
    DayOfWeekBits.WEDNESDAY to stringResource(R.string.day_wed_short),
    DayOfWeekBits.THURSDAY to stringResource(R.string.day_thu_short),
    DayOfWeekBits.FRIDAY to stringResource(R.string.day_fri_short),
    DayOfWeekBits.SATURDAY to stringResource(R.string.day_sat_short),
    DayOfWeekBits.SUNDAY to stringResource(R.string.day_sun_short)
)

@Composable
fun daysSummary(bitmask: Int): String =
    dayChipData().filter { (bit, _) -> bitmask and bit != 0 }.joinToString(" ") { it.second }

fun formatTime(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)

/**
 * "23:00–10:00 +1d" for windows that wrap past midnight, so a night schedule doesn't read as a
 * nonsensical backwards range.
 */
@Composable
fun formatTimeRange(schedule: BlockSchedule): String {
    val range = "${formatTime(schedule.startHour, schedule.startMinute)}–" +
        formatTime(schedule.endHour, schedule.endMinute)
    return if (schedule.isOvernight()) {
        "$range ${stringResource(R.string.schedules_next_day_suffix)}"
    } else {
        range
    }
}
