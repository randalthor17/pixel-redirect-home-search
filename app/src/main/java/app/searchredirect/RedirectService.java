package app.searchredirect;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

/**
 * Watches window changes (only from the launcher and the Google app, see
 * accessibility_service_config.xml). When RedirectPolicy says the home-bar
 * search screen just opened, go back and swipe up to open the app drawer.
 */
public class RedirectService extends AccessibilityService {

    private static final String TAG = "SearchRedirect";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private RedirectPolicy policy;

    @Override
    protected void onServiceConnected() {
        policy = new RedirectPolicy(Config.LAUNCHER_PKG, Config.GOOGLE_PKG,
                Config.SEARCH_CLASSES, Config.WINDOW_MS);
        Log.i(TAG, "connected");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (policy == null
                || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }
        String pkg = toStr(event.getPackageName());
        String cls = toStr(event.getClassName());
        // Logged on purpose: if the redirect misfires, these lines show the real class names.
        Log.d(TAG, "window " + pkg + " / " + cls);
        if (policy.onWindowChanged(pkg, cls, SystemClock.uptimeMillis())
                == RedirectPolicy.Action.REDIRECT) {
            redirect();
        }
    }

    @Override
    public void onInterrupt() {
        // Nothing to interrupt: no ongoing feedback.
    }

    private void redirect() {
        Log.i(TAG, "redirect: back, then swipe up");
        performGlobalAction(GLOBAL_ACTION_BACK);
        handler.postDelayed(this::swipeUp, Config.SWIPE_DELAY_MS);
    }

    /** Same swipe that opened the drawer via `adb shell input swipe 540 2000 540 800 150`. */
    private void swipeUp() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float x = dm.widthPixels / 2f;
        Path path = new Path();
        path.moveTo(x, dm.heightPixels * 0.83f);
        path.lineTo(x, dm.heightPixels * 0.33f);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 150))
                .build();
        boolean ok = dispatchGesture(gesture, null, null);
        Log.i(TAG, "swipe dispatched=" + ok);
    }

    private static String toStr(CharSequence cs) {
        return cs == null ? null : cs.toString();
    }
}
