package app.searchredirect;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts the top resumed activity from one line of `dumpsys activity activities`.
 * Pure Java so it is unit-tested against real output captured on a Pixel 8a.
 */
final class TopActivityParser {
    private TopActivityParser() {}

    private static final Pattern TOP = Pattern.compile(
            "topResumedActivity=ActivityRecord\\{[0-9a-f]+ u\\d+ (\\S+) t\\d+\\}");

    /** @return "pkg/.Class" (or "pkg/full.Class") if the line is the top-resumed line, else null */
    static String fromLine(String line) {
        if (line == null) {
            return null;
        }
        Matcher m = TOP.matcher(line);
        return m.find() ? m.group(1) : null;
    }
}
