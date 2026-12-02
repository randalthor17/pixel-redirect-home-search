package app.searchredirect;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * Shizuku UserService: instantiated by Shizuku in a separate process that runs
 * as the shell user. It can `pm grant` WRITE_SECURE_SETTINGS and run `dumpsys`.
 */
public class ShellService extends IShellService.Stub {

    public ShellService() {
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

    @Override
    public String openAllApps() {
        try {
            Process p = new ProcessBuilder(Config.ALL_APPS_ARGV).redirectErrorStream(true).start();
            StringBuilder out = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    out.append(line).append(' ');
                }
            }
            return "exit=" + p.waitFor() + " " + out.toString().trim();
        } catch (Exception e) {
            return "error: " + e;
        }
    }

    @Override
    public String topResumedActivity() {
        try {
            Process p = new ProcessBuilder("dumpsys", "activity", "activities")
                    .redirectErrorStream(true)
                    .start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    String component = TopActivityParser.fromLine(line);
                    if (component != null) {
                        p.destroy(); // the dump is large; the answer is in the first matching line
                        return component;
                    }
                }
            }
            p.waitFor();
            return "";
        } catch (Exception e) {
            return "";
        }
    }
}
