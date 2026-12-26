package com.vikasdubey.unplugg.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.ui.theme.AppNameTextStyle
import com.vikasdubey.unplugg.ui.theme.BadgeTextStyle
import com.vikasdubey.unplugg.ui.theme.DateTextStyle
import com.vikasdubey.unplugg.ui.theme.DividerColor
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.Surface
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel

/** Scrim opacity — dark enough to read against, light enough to still see the screen being taught. */
private const val SCRIM_ALPHA = 0.86f

/**
 * The coach-mark tour, drawn **inside the Compose tree** as a sibling of the app content.
 *
 * Not a `TYPE_APPLICATION_OVERLAY` window, deliberately. Two earlier overlays (a launch delay
 * and a grayscale fallback) both thrashed in add/remove loops because their own window events were
 * attributed to our package, and an Unplugg overlay can stop Android accepting a permission-dialog
 * confirmation. A tour has no
 * need to draw outside our own activity, so it does not take on any of that.
 *
 * The scrim swallows taps and drags so a mistimed gesture cannot launch an app through the tour.
 */
@Composable
fun CoachMarkTour(
    stepIndex: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val step = COACH_STEPS.getOrNull(stepIndex) ?: return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = SCRIM_ALPHA))
            // Consume every pointer event. Without this a drag that starts on the scrim would reach
            // the pager underneath, and the user would be swiping pages behind an explanation of
            // how to swipe pages.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
    ) {
        if (step.anchor == CoachAnchor.RIGHT_EDGE) {
            RightEdgeHighlight(modifier = Modifier.align(Alignment.CenterEnd))
        }

        CoachCard(
            step = step,
            stepIndex = stepIndex,
            onNext = onNext,
            onSkip = onSkip,
            modifier = Modifier
                .align(
                    when (step.anchor) {
                        CoachAnchor.TOP -> Alignment.TopCenter
                        CoachAnchor.BOTTOM -> Alignment.BottomCenter
                        CoachAnchor.CENTRE, CoachAnchor.RIGHT_EDGE -> Alignment.Center
                    }
                )
                .padding(
                    horizontal = if (step.anchor == CoachAnchor.RIGHT_EDGE) 44.dp else 24.dp,
                    vertical = 72.dp
                )
        )
    }
}

/** Traces where the A–Z rail sits, so step three has something to point at. */
@Composable
private fun RightEdgeHighlight(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(end = 6.dp)
            .width(28.dp)
            .fillMaxHeight(fraction = 0.62f)
            .border(
                width = 1.dp,
                color = TextSecondary,
                shape = RoundedCornerShape(14.dp)
            )
    )
}

@Composable
private fun CoachCard(
    step: CoachStep,
    stepIndex: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Text(
            text = stringResource(
                R.string.tour_step_counter,
                stepIndex + 1,
                COACH_STEPS.size
            ),
            style = SectionLabelTextStyle,
            color = TextSectionLabel
        )

        Spacer(Modifier.height(10.dp))

        Text(text = stringResource(step.titleRes), style = AppNameTextStyle, color = TextPrimary)

        Spacer(Modifier.height(8.dp))

        Text(text = stringResource(step.bodyRes), style = DateTextStyle, color = TextSecondary)

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepDots(current = stepIndex)

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Skip stays on every step, not just the first. A tour you can only escape at the
                // start is a wizard wearing a different hat.
                Text(
                    text = stringResource(R.string.tour_skip),
                    style = BadgeTextStyle,
                    color = TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSkip)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )

                Spacer(Modifier.width(4.dp))

                Text(
                    text = if (isLastStep(stepIndex)) {
                        stringResource(R.string.tour_done)
                    } else {
                        stringResource(R.string.tour_next)
                    },
                    style = AppNameTextStyle,
                    color = TextPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onNext)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun StepDots(current: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        COACH_STEPS.indices.forEach { index ->
            Box(
                modifier = Modifier
                    .padding(end = 5.dp)
                    .size(5.dp)
                    .background(
                        color = if (index == current) TextSecondary else DividerColor,
                        shape = RoundedCornerShape(percent = 50)
                    )
            )
        }
    }
}
