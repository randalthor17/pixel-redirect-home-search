package app.searchredirect;

import java.util.Arrays;

/** Dependency-free test runner for GrantCommand. Exit code 1 on any failure. */
public final class GrantCommandCheck {

    private static int failures = 0;

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println((ok ? "ok   " : "FAIL ") + name);
    }

    private static boolean rejects(String pkg, String perm) {
        try {
            GrantCommand.argv(pkg, perm);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    public static void main(String[] args) {
        String perm = "android.permission.WRITE_SECURE_SETTINGS";

        check("builds argv", Arrays.equals(
                new String[] {"pm", "grant", "app.searchredirect", perm},
                GrantCommand.argv("app.searchredirect", perm)));
        check("rejects shell metacharacters in package",
                rejects("app.x; reboot", perm));
        check("rejects space in package", rejects("app. searchredirect", perm));
        check("rejects package without dot", rejects("searchredirect", perm));
        check("rejects null package", rejects(null, perm));
        check("rejects non-android permission", rejects("app.searchredirect", "com.evil.PERM"));
        check("rejects lowercase permission name",
                rejects("app.searchredirect", "android.permission.write_secure_settings"));
        check("rejects null permission", rejects("app.searchredirect", null));
        check("rejects permission with trailing junk",
                rejects("app.searchredirect", perm + " --user 0"));

        if (failures > 0) {
            System.out.println(failures + " FAILED");
            System.exit(1);
        }
        System.out.println("all passed");
    }
}
