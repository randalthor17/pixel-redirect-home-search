package app.searchredirect;

import java.util.Set;

/**
 * Decides when to hijack the Google app search screen and send the user to
 * the launcher's own app-drawer search instead.
 *
 * Pure Java on purpose: no Android imports, so it can be unit-tested on a
 * plain JVM. The accessibility service feeds it window-change events and
 * performs whatever {@link Action} comes back.
 *
 * Rule: redirect only when the Google search screen appears right after the
 * launcher was in the foreground. That distinguishes "tapped the home bar"
 * from "opened search inside the Google app" or "launched Google app icon".
 */
public final class RedirectPolicy {

    public enum Action { NONE, REDIRECT }

    private static final long NEVER = Long.MIN_VALUE;

    private final String launcherPkg;
    private final String searchPkg;
    private final Set<String> searchClasses;
    private final long windowMs;

    /** Last time the launcher was seen in front; consumed by a redirect. */
    private long launcherSeenAtMs = NEVER;

    /**
     * @param launcherPkg   package of the launcher (com.google.android.apps.nexuslauncher)
     * @param searchPkg     package that hosts the unwanted search screen (Google app)
     * @param searchClasses fully-qualified activity/window class names of that screen
     * @param windowMs      max gap between launcher-in-front and search-screen-appears
     */
    public RedirectPolicy(String launcherPkg, String searchPkg,
                          Set<String> searchClasses, long windowMs) {
        this.launcherPkg = launcherPkg;
        this.searchPkg = searchPkg;
        this.searchClasses = searchClasses;
        this.windowMs = windowMs;
    }

    /** Feed one TYPE_WINDOW_STATE_CHANGED event. */
    public Action onWindowChanged(String pkg, String cls, long nowMs) {
        if (pkg == null) {
            return Action.NONE;
        }
        if (pkg.equals(launcherPkg)) {
            launcherSeenAtMs = nowMs;
            return Action.NONE;
        }
        if (pkg.equals(searchPkg)
                && cls != null
                && searchClasses.contains(cls)
                && launcherSeenAtMs != NEVER
                && nowMs - launcherSeenAtMs <= windowMs) {
            // Consume, so a duplicate event for the same window cannot fire twice.
            launcherSeenAtMs = NEVER;
            return Action.REDIRECT;
        }
        return Action.NONE;
    }
}
