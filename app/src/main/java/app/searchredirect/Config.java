package app.searchredirect;

import java.util.Collections;
import java.util.Set;

/** Constants measured on a Pixel 8a with `dumpsys activity activities`. */
final class Config {
    private Config() {}

    static final String LAUNCHER_PKG = "com.google.android.apps.nexuslauncher";
    static final String GOOGLE_PKG = "com.google.android.googlequicksearchbox";

    /**
     * Activity shown when the home-screen search bar is tapped.
     * The Google app icon opens ".SearchActivity" instead, which must NOT match.
     */
    static final Set<String> SEARCH_CLASSES = Collections.singleton(
            GOOGLE_PKG + ".InternalGoogleAppActivityEntrypoint");

    /** Max gap between launcher-in-front and the search screen appearing. */
    static final long WINDOW_MS = 1500;

    /** Wait after BACK so the launcher is settled before swiping up. */
    static final long SWIPE_DELAY_MS = 300;
}
