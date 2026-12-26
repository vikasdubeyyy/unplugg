<#
.SYNOPSIS
    Restores every ADB-grantable permission Unplugg needs after an install, reinstall or uninstall.

.DESCRIPTION
    Unplugg needs several manual grants. This script sets the ones ADB can set, idempotently, and
    reports the rest.

    Usage access is granted via the appop, not `pm grant`: on Android 13
    `pm grant android.permission.PACKAGE_USAGE_STATS` reports success and dumpsys shows
    `granted=true`, but the `GET_USAGE_STATS` appop stays at MODE_DEFAULT, so the standard check
    still sees "not granted". `appops set ... allow` is the line that works.

.PARAMETER Serial
    Target device serial. Required when more than one device is attached (a phone on both USB and
    wireless ADB shows up twice -- check with `adb devices`).

.PARAMETER IncludeAccessibility
    Also re-enable the accessibility service. Off by default because it writes a device-wide
    security setting; see the warning in that section.

.EXAMPLE
    .\tools\setup-device.ps1 -Serial YOUR_SERIAL
    .\tools\setup-device.ps1 -Serial YOUR_SERIAL -IncludeAccessibility
#>

param(
    [string]$Serial,
    [switch]$IncludeAccessibility
)

$ErrorActionPreference = 'Stop'

$Package = 'com.vikasdubey.unplugg'
$AccessibilityService = "$Package/$Package.service.UnpluggAccessibilityService"
$NotificationListener = "$Package/$Package.service.NotificationListenerService"

$adbArgs = @()
if ($Serial) { $adbArgs += @('-s', $Serial) }

function Invoke-Adb { adb @adbArgs @args }

# Some of these settings are written asynchronously by the system server, so a read issued
# immediately after the write can miss it -- which produced a false [FAIL] for notification access
# on the first run of this script. Poll briefly instead of trusting a single read.
function Test-Until([scriptblock]$check, [int]$attempts = 5) {
    for ($i = 0; $i -lt $attempts; $i++) {
        if (& $check) { return $true }
        Start-Sleep -Milliseconds 300
    }
    return $false
}

function Write-Step($label, $ok, $detail) {
    $mark = if ($ok) { '[ OK ]' } else { '[FAIL]' }
    $color = if ($ok) { 'Green' } else { 'Red' }
    Write-Host ("{0} {1}" -f $mark, $label) -ForegroundColor $color
    if ($detail) { Write-Host ("       {0}" -f $detail) -ForegroundColor DarkGray }
}

# --- preflight ---------------------------------------------------------------

$devices = @(adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\sdevice$' })
if ($devices.Count -eq 0) { throw 'No device attached. Connect the phone and enable USB debugging.' }
if ($devices.Count -gt 1 -and -not $Serial) {
    Write-Host 'Multiple devices attached:' -ForegroundColor Yellow
    $devices | ForEach-Object { Write-Host "  $_" }
    throw 'Pass -Serial to choose one. The same phone on USB and wireless ADB appears twice.'
}

if (-not (Invoke-Adb shell "pm path --user 0 $Package")) {
    throw "$Package is not installed. Run: ./gradlew :app:installDebug"
}
Write-Host "Configuring $Package" -ForegroundColor Cyan
Write-Host ''

# --- 1. WRITE_SECURE_SETTINGS -- the real monochrome path --------------------
# Without this MonochromeController.apply() is a no-op and the UI shows its red warning line.

Invoke-Adb shell "pm grant $Package android.permission.WRITE_SECURE_SETTINGS" | Out-Null
$wss = Test-Until { Invoke-Adb shell "dumpsys package $Package" |
                    Select-String 'WRITE_SECURE_SETTINGS: granted=true' -Quiet }
Write-Step 'WRITE_SECURE_SETTINGS (monochrome / daltonizer)' $wss

# --- 2. Usage access ---------------------------------------------------------
# appops, NOT pm grant -- see the .DESCRIPTION note above.

Invoke-Adb shell "cmd appops set $Package GET_USAGE_STATS allow" | Out-Null
$usage = Test-Until { (Invoke-Adb shell "cmd appops get $Package GET_USAGE_STATS") -match 'allow' }
Write-Step 'Usage access (Stats screen)' $usage 'via appops; pm grant alone leaves this MODE_DEFAULT'

# --- 3. Notification access --------------------------------------------------
# `cmd notification allow_listener` appends to enabled_notification_listeners rather than
# replacing it, so unlike the accessibility setting there is no clobber risk here.

Invoke-Adb shell "cmd notification allow_listener $NotificationListener" | Out-Null
$notif = Test-Until { (Invoke-Adb shell 'settings get secure enabled_notification_listeners') -match [regex]::Escape($Package) }
Write-Step 'Notification access (notification filter)' $notif

# --- 4. Doze allowlist -------------------------------------------------------
# Samsung Freecess freezes the process while a target app is foreground, stalling the delay
# overlay's countdown and its touch handling (a recurring problem).

Invoke-Adb shell "dumpsys deviceidle whitelist +$Package" | Out-Null
$doze = Test-Until { (Invoke-Adb shell 'dumpsys deviceidle whitelist') -match [regex]::Escape($Package) }
Write-Step 'Doze allowlist (overlay reliability)' $doze

# --- 5. Accessibility service ------------------------------------------------
# WARNING, and the reason this is opt-in:
#
# `enabled_accessibility_services` is a single colon-separated string shared by every accessibility
# service on the device. Writing it replaces the whole value, which can silently switch another
# app's service off, or back on.
#
# So: read the live value, append only if absent, never reconstruct from any hardcoded list.

if ($IncludeAccessibility) {
    $current = (Invoke-Adb shell 'settings get secure enabled_accessibility_services').Trim()
    if ($current -eq 'null') { $current = '' }

    if ($current -like "*$AccessibilityService*") {
        Write-Step 'Accessibility service' $true 'already enabled; left untouched'
    } else {
        $new = if ([string]::IsNullOrWhiteSpace($current)) { $AccessibilityService }
               else { "$current`:$AccessibilityService" }

        Write-Host '       preserving existing entries:' -ForegroundColor DarkGray
        if ($current) { $current -split ':' | ForEach-Object { Write-Host "         - $_" -ForegroundColor DarkGray } }
        else { Write-Host '         (none)' -ForegroundColor DarkGray }

        Invoke-Adb shell "settings put secure enabled_accessibility_services '$new'" | Out-Null
        Invoke-Adb shell 'settings put secure accessibility_enabled 1' | Out-Null

        $verify = (Invoke-Adb shell 'settings get secure enabled_accessibility_services') -match [regex]::Escape($Package)
        Write-Step 'Accessibility service' $verify
    }

    # Listed != delivering events. A service can report as bound but send
    # nothing after a reinstall; dumpsys is the only honest check.
    $bound = (Invoke-Adb shell 'dumpsys accessibility') -match 'Bound services.*Unplugg'
    if (-not $bound) {
        Write-Host '       NOTE: not listed under Bound services yet. After a reinstall the service' -ForegroundColor Yellow
        Write-Host '       often needs an off/on toggle in Settings before it delivers events.' -ForegroundColor Yellow
    }
} else {
    Write-Host '[SKIP] Accessibility service' -ForegroundColor Yellow
    Write-Host '       Writes a device-wide security setting shared with other apps.' -ForegroundColor DarkGray
    Write-Host '       Re-run with -IncludeAccessibility, or enable it in Settings > Accessibility.' -ForegroundColor DarkGray
}

# --- not automatable ---------------------------------------------------------

Write-Host ''
Write-Host 'Not restorable over ADB:' -ForegroundColor Cyan
Write-Host '  - DataStore preferences (favourites, hidden apps, renames, monochrome flags, global' -ForegroundColor DarkGray
Write-Host '    toggles). An uninstall destroys these and nothing can rebuild them. Back up' -ForegroundColor DarkGray
Write-Host '    files/datastore/ before anything that changes install state -- including' -ForegroundColor DarkGray
Write-Host '    connectedAndroidTest, which uninstalls the app by default.' -ForegroundColor DarkGray
Write-Host ''
Write-Host 'Set as default home app: Settings > Apps > Default apps > Home app' -ForegroundColor DarkGray
