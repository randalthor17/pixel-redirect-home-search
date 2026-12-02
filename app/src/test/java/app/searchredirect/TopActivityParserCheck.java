package app.searchredirect;

/** Tests TopActivityParser against lines captured from a real device. */
public final class TopActivityParserCheck {

    private static int failures = 0;

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println((ok ? "ok   " : "FAIL ") + name);
    }

    public static void main(String[] args) {
        check("launcher line", "com.google.android.apps.nexuslauncher/.NexusLauncherActivity".equals(
                TopActivityParser.fromLine(
                        "      topResumedActivity=ActivityRecord{2155875 u0 com.google.android.apps.nexuslauncher/.NexusLauncherActivity t897}")));
        check("bar tap line", "com.google.android.googlequicksearchbox/.InternalGoogleAppActivityEntrypoint".equals(
                TopActivityParser.fromLine(
                        "      topResumedActivity=ActivityRecord{115091312 u0 com.google.android.googlequicksearchbox/.InternalGoogleAppActivityEntrypoint t901}")));
        check("icon line", "com.google.android.googlequicksearchbox/.SearchActivity".equals(
                TopActivityParser.fromLine(
                        "  topResumedActivity=ActivityRecord{100946434 u0 com.google.android.googlequicksearchbox/.SearchActivity t906}")));
        check("ignores history line (not top-resumed)", TopActivityParser.fromLine(
                "    * Hist  #0: ActivityRecord{245651001 u0 com.google.android.googlequicksearchbox/.InternalGoogleAppActivityEntrypoint t905}") == null);
        check("ignores mResumedActivity-style line", TopActivityParser.fromLine(
                "  mResumedActivity: ActivityRecord{1 u0 a.b/.C t1}") == null);
        check("ignores empty line", TopActivityParser.fromLine("") == null);
        check("ignores null", TopActivityParser.fromLine(null) == null);

        if (failures > 0) {
            System.out.println(failures + " FAILED");
            System.exit(1);
        }
        System.out.println("all passed");
    }
}
