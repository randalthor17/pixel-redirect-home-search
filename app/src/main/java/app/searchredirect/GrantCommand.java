package app.searchredirect;

import java.util.regex.Pattern;

/**
 * Builds the argv for `pm grant`. Pure Java so it is unit-tested on a plain JVM.
 *
 * The command runs as the shell user inside the Shizuku UserService, so the
 * inputs are validated even though they are passed as an argv array (no shell).
 */
final class GrantCommand {
    private GrantCommand() {}

    private static final Pattern PACKAGE = Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
    private static final Pattern PERMISSION = Pattern.compile("android\\.permission\\.[A-Z][A-Z0-9_]*");

    /** @throws IllegalArgumentException if either input is not well-formed */
    static String[] argv(String pkg, String permission) {
        if (pkg == null || !PACKAGE.matcher(pkg).matches()) {
            throw new IllegalArgumentException("bad package: " + pkg);
        }
        if (permission == null || !PERMISSION.matcher(permission).matches()) {
            throw new IllegalArgumentException("bad permission: " + permission);
        }
        return new String[] {"pm", "grant", pkg, permission};
    }
}
