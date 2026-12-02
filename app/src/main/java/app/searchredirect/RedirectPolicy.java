package app.searchredirect;

import java.util.Set;

/**
 * Two-step decision, pure Java so it can be unit-tested on a plain JVM.
 *
 * 1. {@link #shouldProbe}: a Google-app window opened, so ask the system which
 *    activity alias is on top (the window class alone cannot tell the home
 *    search bar from the Google app icon).
 * 2. {@link #isBarTap}: the answer says the bar's alias, so redirect.
 */
public final class RedirectPolicy {

    private static final long NEVER = Long.MIN_VALUE;

    private final String searchPkg;
    private final Set<String> probeClasses;
    private final String barActivity;
    private final long debounceMs;

    private long lastProbeMs = NEVER;

    public RedirectPolicy(String searchPkg, Set<String> probeClasses,
                          String barActivity, long debounceMs) {
        this.searchPkg = searchPkg;
        this.probeClasses = probeClasses;
        this.barActivity = barActivity;
        this.debounceMs = debounceMs;
    }

    /** Feed one TYPE_WINDOW_STATE_CHANGED event. True means: probe the top activity now. */
    public boolean shouldProbe(String pkg, String cls, long nowMs) {
        if (!searchPkg.equals(pkg) || cls == null || !probeClasses.contains(cls)) {
            return false;
        }
        if (lastProbeMs != NEVER && nowMs - lastProbeMs < debounceMs) {
            return false;
        }
        lastProbeMs = nowMs;
        return true;
    }

    /** @param component output of the top-activity probe, like "pkg/.Class"; may be null or empty */
    public boolean isBarTap(String component) {
        return component != null
                && component.startsWith(searchPkg + "/")
                && component.endsWith("." + barActivity);
    }
}
