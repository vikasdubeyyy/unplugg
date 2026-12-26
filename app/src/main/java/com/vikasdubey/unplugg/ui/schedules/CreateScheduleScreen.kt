package com.vikasdubey.unplugg.ui.schedules

import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.vikasdubey.unplugg.ui.theme.BadgeTextStyle
import com.vikasdubey.unplugg.ui.theme.DividerColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.data.db.packageList
import com.vikasdubey.unplugg.util.DayOfWeekBits
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.Background
import com.vikasdubey.unplugg.ui.theme.DateTextStyle
import com.vikasdubey.unplugg.ui.stats.formatDuration
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel
import com.vikasdubey.unplugg.ui.theme.Surface as UnpluggSurface

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateScheduleScreen(
    onDone: () -> Unit,
    scheduleId: Long? = null,
    viewModel: CreateScheduleViewModel = hiltViewModel()
) {
    val pickerApps by viewModel.pickerApps.collectAsState()
    val editing by viewModel.editing.collectAsState()

    LaunchedEffect(scheduleId) {
        if (scheduleId != null) viewModel.loadForEdit(scheduleId)
    }

    var name by remember { mutableStateOf("") }
    var startHour by remember { mutableIntStateOf(9) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(17) }
    var endMinute by remember { mutableIntStateOf(0) }
    var selectedDays by remember { mutableStateOf(setOf<Int>()) }
    var selectedPackages by remember { mutableStateOf(setOf<String>()) }

    // Seeds the fields once the schedule arrives. Keyed on the loaded value rather than run in the
    // ViewModel so the fields stay ordinary local state -- the user's in-progress edits must not be
    // overwritten by a later emission.
    LaunchedEffect(editing) {
        editing?.let { schedule ->
            name = schedule.name
            startHour = schedule.startHour
            startMinute = schedule.startMinute
            endHour = schedule.endHour
            endMinute = schedule.endMinute
            selectedDays = DayOfWeekBits.toDaySet(schedule.daysOfWeek)
            selectedPackages = schedule.packageList().toSet()
        }
    }
    var showAllApps by remember { mutableStateOf(false) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))

        Text(
            text = stringResource(R.string.create_schedule_back),
            color = TextPrimary,
            modifier = Modifier
                .clickable(onClick = onDone)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        )

        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.create_schedule_name_label)) },
                placeholder = { Text(stringResource(R.string.create_schedule_name_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))

            Spacer(Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TimeField(
                    label = stringResource(R.string.create_schedule_start_label),
                    hour = startHour,
                    minute = startMinute,
                    onClick = { showStartPicker = true }
                )
                TimeField(
                    label = stringResource(R.string.create_schedule_end_label),
                    hour = endHour,
                    minute = endMinute,
                    onClick = { showEndPicker = true }
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayChipData().forEach { (bit, label) ->
                    DayCircle(
                        label = label,
                        selected = bit in selectedDays,
                        onClick = {
                            selectedDays =
                                if (bit in selectedDays) selectedDays - bit else selectedDays + bit
                        }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.create_schedule_apps_label),
                style = SectionLabelTextStyle,
                color = TextSectionLabel
            )
        }

        // Wrapping chips rather than one app per row. The vertical checklist fitted about eight
        // apps on screen; this fits roughly thirty, and picking six for a schedule was a long scroll
        // through a list already sorted by the thing that matters. Selection is still just a set of
        // package names, so only the rendering changed.
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            val visibleApps = if (showAllApps) pickerApps else pickerApps.take(PICKER_COLLAPSED_COUNT)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleApps.forEach { pickerApp ->
                    val packageName = pickerApp.app.packageName
                    AppPickerChip(
                        name = pickerApp.app.displayName,
                        // 7-day screen time. Null when usage access is off, so the annotation simply
                        // does not appear rather than showing a misleading "0m".
                        usage = pickerApp.usageMs?.let { formatDuration(LocalContext.current, it) },
                        selected = packageName in selectedPackages,
                        onClick = {
                            selectedPackages = if (packageName in selectedPackages) {
                                selectedPackages - packageName
                            } else {
                                selectedPackages + packageName
                            }
                        }
                    )
                }
            }

            // The list is sorted most-used-first, so the collapsed view is usually the whole answer
            // -- the apps worth scheduling are the ones eating the time.
            if (pickerApps.size > PICKER_COLLAPSED_COUNT) {
                Text(
                    text = stringResource(
                        if (showAllApps) R.string.create_schedule_show_less
                        else R.string.create_schedule_show_more
                    ),
                    style = DateTextStyle,
                    color = TextSectionLabel,
                    modifier = Modifier
                        .clickable { showAllApps = !showAllApps }
                        .padding(vertical = 14.dp)
                )
            }

            Spacer(Modifier.height(8.dp))
        }

        // Equal start and end is ambiguous — zero-length or a full 24 hours? — so it's rejected
        // rather than guessed at. Start > end is fine now: it means the window crosses midnight.
        val sameTime = startHour == endHour && startMinute == endMinute
        val canSave = name.isNotBlank() && selectedDays.isNotEmpty() &&
            selectedPackages.isNotEmpty() && !sameTime

        if (sameTime) {
            Text(
                text = stringResource(R.string.create_schedule_same_time_error),
                style = DateTextStyle,
                color = AccentBlocked,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        Button(
            onClick = {
                if (canSave) {
                    val daysBitmask = selectedDays.fold(0) { acc, bit -> acc or bit }
                    viewModel.saveSchedule(
                        name = name,
                        startHour = startHour,
                        startMinute = startMinute,
                        endHour = endHour,
                        endMinute = endMinute,
                        daysOfWeek = daysBitmask,
                        selectedPackages = selectedPackages,
                        onSaved = onDone
                    )
                }
            },
            enabled = canSave,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                stringResource(
                    if (editing == null) R.string.create_schedule_save
                    else R.string.create_schedule_update
                )
            )
        }

        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }

    if (showStartPicker) {
        AppTimePickerDialog(
            initialHour = startHour,
            initialMinute = startMinute,
            onConfirm = { h, m -> startHour = h; startMinute = m; showStartPicker = false },
            onDismiss = { showStartPicker = false }
        )
    }
    if (showEndPicker) {
        AppTimePickerDialog(
            initialHour = endHour,
            initialMinute = endMinute,
            onConfirm = { h, m -> endHour = h; endMinute = m; showEndPicker = false },
            onDismiss = { showEndPicker = false }
        )
    }
}

@Composable
private fun TimeField(label: String, hour: Int, minute: Int, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = SectionLabelTextStyle, color = TextSectionLabel)
        Spacer(Modifier.height(4.dp))
        Text(text = formatTime(hour, minute), style = AppNameTextStyle, color = TextPrimary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    Dialog(onDismissRequest = onDismiss) {
        Surface(color = UnpluggSurface) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = state)
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.create_schedule_time_cancel))
                    }
                    TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                        Text(stringResource(R.string.create_schedule_time_confirm))
                    }
                }
            }
        }
    }
}

/** How many apps the picker shows before the "show more" row. */
private const val PICKER_COLLAPSED_COUNT = 15

private val DAY_CIRCLE_SIZE = 40.dp

/**
 * One day of the week as a circle.
 *
 * Circular rather than Material's pill-shaped `FilterChip`: seven pills in a row wrap awkwardly on a
 * narrow screen and read as seven separate controls, where seven circles read as one week.
 */
@Composable
private fun DayCircle(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(DAY_CIRCLE_SIZE)
            .clip(CircleShape)
            .background(if (selected) TextPrimary else Color.Transparent)
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, DividerColor, CircleShape)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = AppNameTextStyle,
            // Inverted on the filled state, which is the only place in the app that goes light-on-
            // dark -- and the clearest way to show selection without colour.
            color = if (selected) Background else TextSectionLabel
        )
    }
}

/**
 * One app in the picker, carrying its 7-day screen time.
 *
 * The usage figure is the point: it turns choosing what to block from recall into recognition, which
 * is the one input idea worth taking from the reference app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppPickerChip(
    name: String,
    usage: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = name, style = DateTextStyle)
                if (usage != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = usage,
                        style = BadgeTextStyle,
                        color = if (selected) Background.copy(alpha = 0.7f) else TextSectionLabel
                    )
                }
            }
        },
        shape = RoundedCornerShape(percent = 50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            labelColor = TextPrimary,
            selectedContainerColor = TextPrimary,
            selectedLabelColor = Background
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = DividerColor,
            selectedBorderColor = TextPrimary
        )
    )
}
