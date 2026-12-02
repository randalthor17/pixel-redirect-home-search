package app.searchredirect;

import android.content.ComponentName;
import android.content.Context;

import rikka.shizuku.Shizuku;

/**
 * Shared UserService arguments. The activity and the accessibility service must
 * use identical args, so they share one shell process instead of starting two.
 */
final class ShizukuShell {
    private ShizukuShell() {}

    /** Bump when IShellService or ShellService changes, so Shizuku restarts the process. */
    private static final int VERSION = 2;

    static Shizuku.UserServiceArgs args(Context context) {
        return new Shizuku.UserServiceArgs(
                new ComponentName(context.getPackageName(), ShellService.class.getName()))
                .processNameSuffix("shell")
                .daemon(false)
                .version(VERSION);
    }
}
