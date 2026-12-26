package com.vikasdubey.unplugg.ui.setup

import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vikasdubey.unplugg.R
import com.vikasdubey.unplugg.ui.features.FeatureDetailScaffold
import com.vikasdubey.unplugg.ui.features.OnResumeEffect
import com.vikasdubey.unplugg.ui.theme.AccentBlocked
import com.vikasdubey.unplugg.ui.theme.AccentTimer
import com.vikasdubey.unplugg.ui.theme.BadgeTextStyle
import com.vikasdubey.unplugg.ui.theme.FeatureSubtitleTextStyle
import com.vikasdubey.unplugg.ui.theme.FeatureTitleTextStyle
import com.vikasdubey.unplugg.ui.theme.SectionLabelTextStyle
import com.vikasdubey.unplugg.ui.theme.Surface
import com.vikasdubey.unplugg.ui.theme.TextFeatureSubtitle
import com.vikasdubey.unplugg.ui.theme.TextPrimary
import com.vikasdubey.unplugg.ui.theme.TextSecondary
import com.vikasdubey.unplugg.ui.theme.TextSectionLabel

/**
 * The consolidated first-run setup surface.
 *
 * Unplugg needs six manual grants, each in a different corner of system Settings, and every one of
 * them fails *silently* — an ungranted permission means a feature quietly does nothing rather than
 * reporting an error. Until this screen existed the app could not be fully configured without adb.
 *
 * Deliberately a normal screen rather than a blocking first-run wizard: Unplugg is already usable
 * as a launcher with none of these granted, and a wall between the user and their home screen would
 * be worse than a list they can work through at their own pace.
 */
@Composable
fun SetupScreen(
    onBack: () -> Unit,
    viewModel: SetupViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // The role chooser returns a result, so it needs a launcher rather than startActivity. Refreshing
    // on the callback means the row updates the moment the chooser closes, without waiting for the
    // resume pass.
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { viewModel.refresh() }

    OnResumeEffect { viewModel.refresh() }

    FeatureDetailScaffold(
        title = stringResource(R.string.setup_title),
        onBack = onBack,
        description = stringResource(
            R.string.setup_progress,
            state.grantedCount,
            state.totalCount
        )
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {

            SectionLabel(stringResource(R.string.setup_section_permissions))

            SetupStep.entries.forEach { step ->
                val info = step.info()
                SetupRow(
                    title = stringResource(info.title),
                    subtitle = stringResource(info.subtitle),
                    granted = state.granted[step] == true,
                    howTo = info.howTo?.let { stringResource(it) },
                    actionLabel = stringResource(
                        if (step == SetupStep.SECURE_SETTINGS) R.string.setup_action_copy
                        else R.string.setup_action_open
                    ),
                    onAction = {
                        if (step == SetupStep.SECURE_SETTINGS) {
                            copyAdbCommand(context)
                        } else {
                            // Must happen before the settings screen opens; see the KDoc on
                            // SetupViewModel.onLeavingForSettings.
                            viewModel.onLeavingForSettings()
                            context.openSettingsFor(step)
                        }
                    }
                )
            }

            SectionLabel(stringResource(R.string.setup_section_home))

            SetupRow(
                title = stringResource(R.string.setup_default_launcher),
                subtitle = if (state.isDefaultLauncher) {
                    stringResource(R.string.setup_default_launcher_yes)
                } else {
                    state.currentLauncherLabel?.let {
                        stringResource(R.string.setup_default_launcher_current, it)
                    } ?: stringResource(R.string.setup_default_launcher_no)
                },
                granted = state.isDefaultLauncher,
                actionLabel = stringResource(
                    if (state.isDefaultLauncher) R.string.setup_action_switch_back
                    else R.string.setup_action_set_default
                ),
                onAction = {
                    // Prefer the one-tap chooser, but only through the result launcher -- see the
                    // KDoc on homeRoleIntent for why startActivity silently does nothing here.
                    val roleIntent = context.homeRoleIntent()
                    if (roleIntent == null) {
                        context.openHomeSettings()
                    } else {
                        runCatching { roleLauncher.launch(roleIntent) }
                            .onFailure { context.openHomeSettings() }
                    }
                }
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.setup_footer),
                style = FeatureSubtitleTextStyle,
                color = TextFeatureSubtitle,
                textAlign = TextAlign.Start,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

/**
 * [howTo] is what to do *after* the deep-link lands, and it is the part that decides whether a grant
 * actually happens.
 *
 * Every one of these buttons drops the user into a long system list where they must find Unplugg and
 * flip a switch. A deep-link with no instructions is where grants quietly fail: the
 * overlay permission once sat ungranted for days and the launch
 * delay silently did nothing the whole time. Null where there is no system screen to land on.
 */
private data class StepInfo(val title: Int, val subtitle: Int, val howTo: Int? = null)

private fun SetupStep.info(): StepInfo = when (this) {
    SetupStep.ACCESSIBILITY -> StepInfo(
        R.string.setup_accessibility, R.string.setup_accessibility_why, R.string.setup_howto_toggle
    )
    SetupStep.NOTIFICATION_ACCESS -> StepInfo(
        R.string.setup_notifications, R.string.setup_notifications_why, R.string.setup_howto_toggle
    )
    SetupStep.USAGE_ACCESS -> StepInfo(
        R.string.setup_usage, R.string.setup_usage_why, R.string.setup_howto_toggle
    )
    SetupStep.OVERLAY -> StepInfo(
        R.string.setup_overlay, R.string.setup_overlay_why, R.string.setup_howto_toggle
    )
    SetupStep.BATTERY -> StepInfo(
        R.string.setup_battery, R.string.setup_battery_why, R.string.setup_howto_battery
    )
    // No system screen — the row copies an adb command instead, so there is nothing to land on.
    SetupStep.SECURE_SETTINGS -> StepInfo(
        R.string.setup_secure, R.string.setup_secure_why
    )
}

/**
 * Deep-links to the system screen that grants each permission.
 *
 * Battery optimisation uses the *list* screen rather than
 * `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, which pops a direct allow dialog but needs the
 * REQUEST_IGNORE_BATTERY_OPTIMIZATIONS permission and is policy-sensitive. The list works with no
 * extra declaration.
 *
 * Every launch is wrapped: an OEM can ship a ROM missing any of these screens, and a crash here
 * would be a poor result for a screen whose whole purpose is helping the user.
 */
private fun Context.openSettingsFor(step: SetupStep) {
    val intent = when (step) {
        SetupStep.ACCESSIBILITY -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        SetupStep.NOTIFICATION_ACCESS -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        SetupStep.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        SetupStep.OVERLAY -> Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        SetupStep.BATTERY -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        SetupStep.SECURE_SETTINGS -> return
    }
    launchSafely(intent, R.string.setup_error_no_screen)
}

/**
 * Both "set as default" and "switch away" land on the same system screen.
 *
 * `RoleManager.createRequestRoleIntent(ROLE_HOME)` shows a one-tap chooser and is the better path
 * when the role is available; falling back to the Home-app settings screen otherwise. Switching
 * *away* always uses the settings screen — the role request cannot express "pick something else".
 */
/**
 * The one-tap role chooser, or null when it is unavailable or already held.
 *
 * Returned rather than launched, because **this intent cannot be started with `startActivity`.** The
 * role dialog is only honoured when launched *for a result* from an Activity; started with
 * `FLAG_ACTIVITY_NEW_TASK` the platform drops it silently — no dialog, and no exception either, so
 * nothing catches it and nothing is reported. That is precisely how this button once did nothing at all. The caller must route it through an
 * `ActivityResultLauncher`.
 */
private fun Context.homeRoleIntent(): Intent? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val roleManager = getSystemService(RoleManager::class.java) ?: return null
    return if (roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
        !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
    ) {
        roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
    } else {
        null
    }
}

/** Fallback for switching *away*, and wherever the role chooser is unavailable. */
private fun Context.openHomeSettings() {
    launchSafely(Intent(Settings.ACTION_HOME_SETTINGS), R.string.setup_error_no_screen)
}

private fun Context.launchSafely(intent: Intent, errorRes: Int) {
    runCatching {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        Toast.makeText(this, getString(errorRes), Toast.LENGTH_LONG).show()
    }
}

/**
 * WRITE_SECURE_SETTINGS has no in-app grant path and never will — it is signature-level, and the
 * only route is adb from a computer. So the honest affordance is to hand over the exact command
 * rather than pretend a button could do it.
 */
private fun copyAdbCommand(context: Context) {
    val command = context.getString(R.string.setup_secure_command, context.packageName)
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("adb", command))
    Toast.makeText(context, R.string.setup_secure_copied, Toast.LENGTH_LONG).show()
}

@Composable
private fun SectionLabel(text: String) {
    Spacer(Modifier.height(24.dp))
    Text(
        text = text,
        style = SectionLabelTextStyle,
        color = TextSectionLabel,
        modifier = Modifier.padding(horizontal = 24.dp)
    )
    Spacer(Modifier.height(8.dp))
}

/**
 * One grant. Status is carried by a text chip rather than a colour alone — "Granted"/"Needed" reads
 * correctly regardless of colour vision, and this palette is already very low contrast.
 */
@Composable
private fun SetupRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    howTo: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .background(Surface, RoundedCornerShape(12.dp))
            .clickable(enabled = !granted, onClick = onAction)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = FeatureTitleTextStyle, color = TextPrimary)
            Text(
                text = stringResource(
                    if (granted) R.string.setup_status_granted else R.string.setup_status_needed
                ),
                style = BadgeTextStyle,
                color = if (granted) AccentTimer else AccentBlocked
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(text = subtitle, style = FeatureSubtitleTextStyle, color = TextFeatureSubtitle)

        // Only shown while the grant is missing. Once it is in place the instructions are noise, and
        // the reassurance about reversibility answers a worry the user no longer has.
        if (!granted && howTo != null) {
            Spacer(Modifier.height(8.dp))
            Text(text = howTo, style = FeatureSubtitleTextStyle, color = TextSecondary)
            Text(
                text = stringResource(R.string.setup_reversible),
                style = FeatureSubtitleTextStyle,
                color = TextSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        // Granted rows keep their action available -- the user may want to revoke, or re-copy the
        // adb command -- but it stops being the row's primary affordance.
        TextButton(onClick = onAction, modifier = Modifier.padding(top = 4.dp)) {
            Text(actionLabel, color = TextPrimary)
        }
    }
}
