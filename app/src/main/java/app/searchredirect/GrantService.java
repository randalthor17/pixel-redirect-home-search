package app.searchredirect;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * Shizuku UserService: instantiated by Shizuku in a separate process that runs
 * as the shell user, which may `pm grant` WRITE_SECURE_SETTINGS.
 */
public class GrantService extends IGrantService.Stub {

    public GrantService() {
        // Shizuku requires a public no-arg (or Context) constructor.
    }

    @Override
    public void destroy() {
        System.exit(0);
    }

    @Override
    public String grant(String pkg, String permission) {
        try {
            Process p = new ProcessBuilder(GrantCommand.argv(pkg, permission))
                    .redirectErrorStream(true)
                    .start();
            StringBuilder out = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    out.append(line).append(' ');
                }
            }
            int code = p.waitFor();
            return "exit=" + code + " " + out.toString().trim();
        } catch (Exception e) {
            return "error: " + e;
        }
    }
}
