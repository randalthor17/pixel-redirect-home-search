package app.searchredirect;

import java.util.Collections;

/**
 * Dependency-free test runner (no JUnit) so it runs with plain javac/java.
 * Exit code 1 on any failure.
 */
public final class RedirectPolicyCheck {

    private static final String LAUNCHER = "com.google.android.apps.nexuslauncher";
    private static final String GOOGLE = "com.google.android.googlequicksearchbox";
    private static final String SEARCH_CLS = "com.example.SearchOverlay";
    private static final String MAIN_CLS = "com.example.GoogleMain";

    private static int failures = 0;

    private static RedirectPolicy policy() {
        return new RedirectPolicy(LAUNCHER, GOOGLE,
                Collections.singleton(SEARCH_CLS), 1500);
    }

    private static void expect(String name, RedirectPolicy.Action want,
                               RedirectPolicy.Action got) {
        if (want != got) {
            failures++;
            System.out.println("FAIL " + name + ": want " + want + " got " + got);
        } else {
            System.out.println("ok   " + name);
        }
    }

    public static void main(String[] args) {
        RedirectPolicy.Action NONE = RedirectPolicy.Action.NONE;
        RedirectPolicy.Action GO = RedirectPolicy.Action.REDIRECT;

        // Tap home bar: launcher in front, then Google search screen.
        RedirectPolicy p = policy();
        p.onWindowChanged(LAUNCHER, "x", 1000);
        expect("redirects launcher -> search screen",
                GO, p.onWindowChanged(GOOGLE, SEARCH_CLS, 1200));

        // Google app opened from its icon: wrong class.
        p = policy();
        p.onWindowChanged(LAUNCHER, "x", 1000);
        expect("ignores Google main activity",
                NONE, p.onWindowChanged(GOOGLE, MAIN_CLS, 1200));

        // Search screen with no launcher before it (e.g. from another app).
        p = policy();
        expect("ignores search screen without launcher first",
                NONE, p.onWindowChanged(GOOGLE, SEARCH_CLS, 1200));

        // Launcher was in front long ago.
        p = policy();
        p.onWindowChanged(LAUNCHER, "x", 1000);
        expect("ignores stale launcher",
                NONE, p.onWindowChanged(GOOGLE, SEARCH_CLS, 1000 + 1501));

        // Boundary: exactly at the window edge still counts.
        p = policy();
        p.onWindowChanged(LAUNCHER, "x", 1000);
        expect("window edge inclusive",
                GO, p.onWindowChanged(GOOGLE, SEARCH_CLS, 1000 + 1500));

        // Duplicate event for the same window must not fire twice.
        p = policy();
        p.onWindowChanged(LAUNCHER, "x", 1000);
        p.onWindowChanged(GOOGLE, SEARCH_CLS, 1100);
        expect("no double fire",
                NONE, p.onWindowChanged(GOOGLE, SEARCH_CLS, 1150));

        // After the redirect the launcher comes back; a new tap must work.
        p = policy();
        p.onWindowChanged(LAUNCHER, "x", 1000);
        p.onWindowChanged(GOOGLE, SEARCH_CLS, 1100);
        p.onWindowChanged(LAUNCHER, "x", 1300);
        expect("fires again after launcher returns",
                GO, p.onWindowChanged(GOOGLE, SEARCH_CLS, 4000 - 2000));

        // Another app in between (e.g. a transient SystemUI window) is tolerated
        // as long as the launcher was recent.
        p = policy();
        p.onWindowChanged(LAUNCHER, "x", 1000);
        p.onWindowChanged("com.android.systemui", "y", 1050);
        expect("tolerates transient window between",
                GO, p.onWindowChanged(GOOGLE, SEARCH_CLS, 1200));

        // Real values measured on device (Config): bar tap vs Google app icon.
        RedirectPolicy real = new RedirectPolicy(Config.LAUNCHER_PKG, Config.GOOGLE_PKG,
                Config.SEARCH_CLASSES, Config.WINDOW_MS);
        real.onWindowChanged(Config.LAUNCHER_PKG,
                Config.LAUNCHER_PKG + ".NexusLauncherActivity", 1000);
        expect("real: Google app icon (SearchActivity) is NOT redirected", NONE,
                real.onWindowChanged(Config.GOOGLE_PKG,
                        Config.GOOGLE_PKG + ".SearchActivity", 1100));
        real.onWindowChanged(Config.LAUNCHER_PKG,
                Config.LAUNCHER_PKG + ".NexusLauncherActivity", 2000);
        expect("real: bar tap (InternalGoogleAppActivityEntrypoint) IS redirected", GO,
                real.onWindowChanged(Config.GOOGLE_PKG,
                        Config.GOOGLE_PKG + ".InternalGoogleAppActivityEntrypoint", 2100));

        // Null safety.
        p = policy();
        expect("null package", NONE, p.onWindowChanged(null, null, 0));
        p.onWindowChanged(LAUNCHER, "x", 1000);
        expect("null class", NONE, p.onWindowChanged(GOOGLE, null, 1100));

        if (failures > 0) {
            System.out.println(failures + " FAILED");
            System.exit(1);
        }
        System.out.println("all passed");
    }
}
