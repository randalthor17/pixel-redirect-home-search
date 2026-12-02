package app.searchredirect;

// Runs inside Shizuku's UserService process (shell uid).
interface IGrantService {
    // Transaction code required by Shizuku for UserService teardown.
    void destroy() = 16777114;

    // Runs `pm grant <pkg> <permission>`; returns "exit=<code> <output>".
    String grant(String pkg, String permission) = 1;
}
