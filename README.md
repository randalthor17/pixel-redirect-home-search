# search-redirect

Pixel Launcher's bottom search bar is the Google app's search widget, and tapping it opens the
Google app's search screen. This app redirects that tap to the launcher's own app-drawer search.

## How it works

1. An accessibility service receives window-state events from only the launcher and the Google app.
2. `RedirectPolicy` fires when `com.google.android.googlequicksearchbox/.InternalGoogleAppActivityEntrypoint`
   appears within 1.5 s of the launcher being in front. The Google app icon opens `.SearchActivity`
   instead, so it is not touched.
3. The service performs BACK, waits 300 ms, then swipes up from the bottom, which opens the app drawer.
   With "Swipe up to start search" enabled in Home settings, the keyboard opens too.

## Status

- `RedirectPolicy` + `Config`: unit-tested on a plain JVM (`./scripts/test-core.sh`).
- Android code (service, Shizuku grant, UI): compiles in CI (GitHub Actions) but has **not been run on a device yet**.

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

Tap the home search bar: expect `window ... InternalGoogleAppActivityEntrypoint`, then `redirect`.
If the redirect does not fire, the logged `window` lines show the real class names to put in `Config`.

## Known limits

- The Google search screen is visible for roughly 300-500 ms before the drawer opens.
- A Google Search widget placed elsewhere on the home screen is redirected too.
