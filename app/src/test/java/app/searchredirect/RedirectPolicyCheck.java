package app.searchredirect;

/**
 * Dependency-free test runner (no JUnit) so it runs with plain javac/java.
 * Exit code 1 on any failure.
 */
public final class RedirectPolicyCheck {

    private static final String GOOGLE = Config.GOOGLE_PKG;
    private static final String CLS = "com.google.android.apps.search.googleapp.activity.GoogleAppActivity";

    private static int failures = 0;

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println((ok ? "ok   " : "FAIL ") + name);
    }

    private static RedirectPolicy policy() {
        return new RedirectPolicy(Config.GOOGLE_PKG, Config.PROBE_CLASSES,
                Config.BAR_ACTIVITY, Config.DEBOUNCE_MS);
    }

    public static void main(String[] args) {
        // Step 1: when to probe. Event data taken from the real logcat.
        RedirectPolicy p = policy();
        check("probes on Google window GoogleAppActivity", p.shouldProbe(GOOGLE, CLS, 1000));
        check("debounces the second event 6 ms later", !p.shouldProbe(GOOGLE, CLS, 1006));
        check("debounces just inside the interval",
                !p.shouldProbe(GOOGLE, CLS, 1000 + Config.DEBOUNCE_MS - 1));
        check("probes again after the interval",
                p.shouldProbe(GOOGLE, CLS, 1000 + Config.DEBOUNCE_MS));

        p = policy();
        check("ignores FrameLayout inside Google app",
                !p.shouldProbe(GOOGLE, "android.widget.FrameLayout", 1000));
        check("ignores the launcher package",
                !p.shouldProbe("com.google.android.apps.nexuslauncher",
                        "com.google.android.apps.nexuslauncher.NexusLauncherActivity", 1000));
        check("ignores null package", !p.shouldProbe(null, CLS, 1000));
        check("ignores null class", !p.shouldProbe(GOOGLE, null, 1000));
        check("an ignored event does not start the debounce",
                p.shouldProbe(GOOGLE, CLS, 1001));

        // Step 2: classify the probe result. Strings are real dumpsys output.
        p = policy();
        check("bar tap alias is a bar tap",
                p.isBarTap("com.google.android.googlequicksearchbox/.InternalGoogleAppActivityEntrypoint"));
        check("full-class form of the bar alias is a bar tap",
                p.isBarTap("com.google.android.googlequicksearchbox/com.google.android.googlequicksearchbox.InternalGoogleAppActivityEntrypoint"));
        check("Google app icon (SearchActivity) is NOT a bar tap",
                !p.isBarTap("com.google.android.googlequicksearchbox/.SearchActivity"));
        check("launcher on top is NOT a bar tap",
                !p.isBarTap("com.google.android.apps.nexuslauncher/.NexusLauncherActivity"));
        check("same alias name in another package is NOT a bar tap",
                !p.isBarTap("com.example.other/.InternalGoogleAppActivityEntrypoint"));
        check("empty probe result is NOT a bar tap", !p.isBarTap(""));
        check("null probe result is NOT a bar tap", !p.isBarTap(null));

        check("all-apps command is exactly the one verified on device",
                java.util.Arrays.equals(Config.ALL_APPS_ARGV,
                        new String[] {"am", "start", "-a", "android.intent.action.ALL_APPS"}));

        if (failures > 0) {
            System.out.println(failures + " FAILED");
            System.exit(1);
        }
        System.out.println("all passed");
    }
}
