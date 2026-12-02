# search-redirect

Pixel Launcher's bottom search bar is the Google app's search widget, and tapping it opens the
Google app's search screen. This app redirects that tap to the launcher's own app-drawer search.

## How it works

1. An accessibility service receives window-state events from the Google app only.
2. The bar tap and the Google app icon report the same window class (`GoogleAppActivity`); only the
   launch alias differs: the bar opens `.InternalGoogleAppActivityEntrypoint`, the icon `.SearchActivity`.
   So on each new Google window the app asks Shizuku's shell for the top resumed activity (`dumpsys`).
3. If it is the bar's alias, the shell runs `am start -a android.intent.action.ALL_APPS`, which brings the
   launcher forward with the app drawer open. (An earlier BACK-then-swipe version was racy: the first BACK
   only hid the keyboard, and the swipe then scrolled the Google app.)
4. Without a working Shizuku the service cannot tell the two apart and does nothing (it logs why).

## Status

- `RedirectPolicy` + `Config`: unit-tested on a plain JVM (`./scripts/test-core.sh`).
- Android code (service, Shizuku probe and grant, UI): compiles in CI (GitHub Actions). The redirect itself is **not yet confirmed on a device**.

## Build

Needs JDK 17, the Android SDK (platform 36) and Gradle 8.11+. No wrapper is checked in.

    gradle assembleDebug
    adb install -r app/build/outputs/apk/debug/app-debug.apk

On NixOS, AGP's downloaded `aapt2` usually does not run; point Gradle at the SDK's copy:
`-Pandroid.aapt2FromMavenOverride=$ANDROID_HOME/build-tools/<version>/aapt2`.

## Enable

With Shizuku running: open the app, tap "Grant via Shizuku and enable", and approve Shizuku's prompt.
The app runs `pm grant ... WRITE_SECURE_SETTINGS` as the shell user and turns the service on.

Without Shizuku, grant once over ADB, then tap "Enable service":

    adb shell pm grant app.searchredirect android.permission.WRITE_SECURE_SETTINGS

Watch what the service sees:

    adb logcat -s SearchRedirect:*

Tap the home search bar: expect `window ... GoogleAppActivity`, then `top=...InternalGoogleAppActivityEntrypoint (N ms)`, then `redirect: openAllApps -> exit=0 ... (M ms total)`.
`M ms` is how long the Google screen stays visible before the drawer opens.

## Known limits

- The Google search screen is visible for roughly 300-500 ms before the drawer opens.
- Anything else that opens the bar's alias (for example a Google Search widget placed on the home screen) is redirected too.
- Needs Shizuku running; after a reboot, start Shizuku again.
