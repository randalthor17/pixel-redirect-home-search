package app.searchredirect;

// Runs inside Shizuku's UserService process (shell uid).
interface IShellService {
    // Transaction code required by Shizuku for UserService teardown.
    void destroy() = 16777114;

    // Runs `pm grant <pkg> <permission>`; returns "exit=<code> <output>".
    String grant(String pkg, String permission) = 1;

    // Component of the top resumed activity, e.g. "pkg/.Class"; "" if unknown.
    String topResumedActivity() = 2;

    // Runs `am start -a android.intent.action.ALL_APPS` (opens the launcher's app drawer).
    String openAllApps() = 3;
}
