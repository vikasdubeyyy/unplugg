package com.vikasdubey.unplugg.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.ui.theme.ClockTextStyle
import com.vikasdubey.unplugg.ui.theme.DateTextStyle
import com.vikasdubey.unplugg.ui.theme.TextDate
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary

/** Diameter of the battery arc. Sized to sit around the clock block, not inside it. */
private val ARC_SIZE = 190.dp
private val ARC_STROKE = 2.dp

/** The arc starts at 12 o'clock and sweeps clockwise. -90° is 12 o'clock in Compose's sweep space. */
private const val ARC_START_DEGREES = -90f
private const val ARC_FULL_SWEEP = 360f

/**
 * Clock and date, with a thin battery arc sweeping clockwise from twelve o'clock.
 *
 * An arc rather than a full ring, matching the reference app — and their own coach mark confirms it
 * is a battery indicator rather than decoration. The arc is drawn only as far as the charge level,
 * so the *unfilled* portion is absent rather than drawn in a dimmer tone: on a true-black panel an
 * unlit track is still a visible grey circle, and that is more chrome than this screen wants.
 *
 * [batteryFraction] is null when capacity is unavailable, and then nothing is drawn at all. An
 * indicator that lies is worse than one that is absent.
 */
@Composable
fun ClockWithBatteryArc(
    clock: String,
    date: String,
    batteryFraction: Float?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (batteryFraction != null) {
            Canvas(modifier = Modifier.size(ARC_SIZE)) {
                val stroke = ARC_STROKE.toPx()
                val inset = stroke / 2f
                drawArc(
                    color = TextSecondary,
                    startAngle = ARC_START_DEGREES,
                    sweepAngle = ARC_FULL_SWEEP * batteryFraction,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = clock,
                style = ClockTextStyle,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = date,
                style = DateTextStyle,
                color = TextDate,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
