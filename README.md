# Unplugg

A text-only Android launcher that makes the phone calmer through deliberate friction instead of
willpower. No icons, no wallpaper, no grid: a clock and a list of names on a black screen.

I built it for my own phone and install it by sideloading. It is not on the Play Store, and I have
only tested it on a Samsung phone running Android 16.

![Unplugg: the home screen with a clock and three pinned apps, beside the Features list](docs/screenshot.webp)

<p>
  <img src="docs/screenshots/home.webp" width="240" alt="Home screen with the clock before any app is pinned">
  <img src="docs/screenshots/features.webp" width="240" alt="Features list">
  <img src="docs/screenshots/setup.webp" width="240" alt="Setup screen listing the permissions">
</p>

## What it does

### Home
- **Text-only launcher** — replaces the system home screen. Clock, date, and a plain list of app
  names. No icons, no wallpaper, no widgets.
- **Favourites** — pin the handful of apps you actually need; everything else stays out of sight.
- **Folders**, an app drawer with an A-Z rail, and **swipe up to search**.
- **Long-press any app** for favourite / rename / hide / block / session config / monochrome.
- **Rename apps** to something quieter, or **hide** them from every list entirely.

### Focus & blocking
- **App Blocker** — lock yourself out of an app for 4 hours up to 30 days. Enforced by an
  accessibility service, so it works no matter how the app is launched, not just from Unplugg.
- **Blocking Schedules** — recurring named windows with per-weekday selection, including
  **overnight windows** that cross midnight (e.g. 23:00 → 10:00). Applied by a periodic worker.
- **Session Limits** — cap how long an app may stay open. When time is up, a screen offers a single
  five-minute extension or a way out.
- **Mindful Launch Delay** — a countdown overlay before a chosen app opens, so habit taps have to
  survive a pause. Cancel, or open anyway.
- Global on/off switches for session limits and launch delay that suppress behaviour without
  discarding per-app configuration.

### Notifications & display
- **Notification Filter** — notifications are allowed by default; opt individual apps *out*, and
  theirs get cancelled from the shade and archived instead.
- **Filtered inbox** — read what was suppressed on your terms, with a count badge on the home
  screen. Tap to expand, swipe to dismiss.
- **Monochrome Mode** — selected apps render the screen in true grayscale while they're in the
  foreground, draining their visual pull. Restores automatically on leaving.

### Screen time
- **Stats** — today's total against a daily goal, comparison with yesterday, and a top-5 bar chart.
- **Counters** for blocks triggered, sessions started and launch delays shown.
- **Focus streak** — consecutive completed days under your goal.
- **Daily snapshots** persisted just after midnight, recording totals the system can't reconstruct.

## Privacy and permissions

The app asks for powerful permissions: it can see which app is in front, read notifications and, for
Monochrome Mode, change secure settings. It has no `INTERNET` permission, so it cannot send any
of that itself (Android's own device backup may copy the app's data). Read the code before granting them, as you should with any sideloaded app.

## How it fits together

Kotlin · Jetpack Compose · MVVM + Repository · Hilt · Room · DataStore · WorkManager

```
data/        Room entities + DAOs, DataStore preferences, repositories
domain/      Pure Kotlin models
service/     Accessibility, notification listener, usage stats, workers, receivers
ui/          Compose screens by feature area
```

Key mechanisms:
- **Accessibility service** watches foreground-app changes to drive blocking, session limits and the
  launch delay. Repositories keep in-memory snapshots so the callback can answer synchronously.
- **Grayscale** is applied through the system colour-correction daltonizer, which needs a one-time
  `WRITE_SECURE_SETTINGS` grant. An overlay fallback was tried and removed — an overlay's paint
  cannot desaturate windows composited beneath it.
- **Usage data** comes from `UsageStatsManager`; the permission is checked via `AppOpsManager`,
  since `PACKAGE_USAGE_STATS` is special-access and invisible to `checkSelfPermission`.

## Run it

Build and install (JDK 25 and the Android SDK; Android 12 or newer on the phone):

```bash
./gradlew :app:installDebug
```

Unplugg needs several permissions that Android only grants by hand:

| Permission | Needed for | How |
|---|---|---|
| Accessibility service | Blocking, session limits, launch delay | Settings → Accessibility → Unplugg |
| Notification access | Notification filter | Settings → Notification access |
| Usage access | Screen time stats | In-app prompt on the Stats screen |
| `WRITE_SECURE_SETTINGS` | Monochrome mode | `adb shell pm grant com.vikasdubey.unplugg android.permission.WRITE_SECURE_SETTINGS` |
| Display over other apps | Launch delay | Settings → Apps → Special access → Appear on top |
| Battery optimisation exemption | Keeping the service alive on Samsung | Settings → Battery → Unrestricted |

Then set Unplugg as your home app: Settings → Apps → Default apps → Home app.

> On Samsung, reinstalling the APK leaves the accessibility service listed as enabled while it has
> silently stopped delivering events. Toggle it off and on after each reinstall.

---

`tools/setup-device.ps1` (PowerShell) sets the grants that ADB can set.

## Install a release APK

Releases are published by pushing a `v*` tag that matches `versionName`. Play Protect may block an
APK opened from a browser, Drive or a file manager because Unplugg asks for accessibility and
notification access. Installing over USB normally works:

```bash
adb install unplugg-v1.0.apk
```

Then grant the permissions listed above. A debug build has a different signature, so uninstall it
first; that erases its data.

## Tests

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest   # needs a phone; uninstalls the app and its data
```

## Known gaps

- Favourites can't be reordered.
- No theme switching: the palette is fixed black.

## License

MIT, see [`LICENSE`](LICENSE).
