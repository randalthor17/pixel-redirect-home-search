package app.searchredirect;

import java.util.Collections;
import java.util.Set;

/** Constants measured on a Pixel 8a (logcat + `dumpsys activity activities`). */
final class Config {
    private Config() {}

    static final String GOOGLE_PKG = "com.google.android.googlequicksearchbox";

    /**
     * Window class reported for BOTH the home-bar search screen and the Google app icon
     * (the launch aliases resolve to this one activity), so it only triggers a probe.
     */
    static final Set<String> PROBE_CLASSES = Collections.singleton(
            "com.google.android.apps.search.googleapp.activity.GoogleAppActivity");

    /**
     * Launch alias used by the home-bar tap. The Google app icon launches
     * ".SearchActivity" instead. Only `dumpsys` shows the alias name.
     */
    static final String BAR_ACTIVITY = "InternalGoogleAppActivityEntrypoint";

    /** One window opening emits several events; probe at most once per this interval. */
    static final long DEBOUNCE_MS = 1000;

    /** Opens the launcher's app drawer. Confirmed on a Pixel 8a with `adb shell am start -a ...`. */
    static final String[] ALL_APPS_ARGV = {
            "am", "start", "-a", "android.intent.action.ALL_APPS"};
}
