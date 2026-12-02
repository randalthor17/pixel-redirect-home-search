package app.searchredirect;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.Path;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;

/**
 * Listens to window changes of the Google app only (see accessibility_service_config.xml).
 * The window class is the same for the home-bar search screen and the Google app
 * icon, so on each new Google window it asks Shizuku's shell which launch alias is
 * on top. If it is the bar's alias: go back, then swipe up to open the app drawer.
 */
public class RedirectService extends AccessibilityService {

    private static final String TAG = "SearchRedirect";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private RedirectPolicy policy;
    private volatile IShellService shell;
    private Shizuku.UserServiceArgs shellArgs;

    private final ServiceConnection shellConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            shell = IShellService.Stub.asInterface(binder);
            Log.i(TAG, "shizuku shell connected");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            shell = null;
            Log.w(TAG, "shizuku shell disconnected");
        }
    };

    private final Shizuku.OnBinderReceivedListener binderReceived = this::bindShell;
    private final Shizuku.OnBinderDeadListener binderDead = () -> {
        shell = null;
        Log.w(TAG, "shizuku binder dead");
    };

    @Override
    protected void onServiceConnected() {
        policy = new RedirectPolicy(Config.GOOGLE_PKG, Config.PROBE_CLASSES,
                Config.BAR_ACTIVITY, Config.DEBOUNCE_MS);
        shellArgs = ShizukuShell.args(this);
        // Sticky: also fires now if Shizuku is already running; fires again after a Shizuku restart.
        Shizuku.addBinderReceivedListenerSticky(binderReceived);
        Shizuku.addBinderDeadListener(binderDead);
        Log.i(TAG, "connected");
    }

    private void bindShell() {
        try {
            if (!Shizuku.pingBinder()
                    || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Log.w(TAG, "shizuku not usable (not running or permission missing)");
                return;
            }
            Shizuku.bindUserService(shellArgs, shellConnection);
        } catch (Throwable t) {
            Log.w(TAG, "bind shizuku shell failed", t);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (policy == null
                || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }
        String pkg = toStr(event.getPackageName());
        String cls = toStr(event.getClassName());
        Log.d(TAG, "window " + pkg + " / " + cls);
        if (policy.shouldProbe(pkg, cls, SystemClock.uptimeMillis())) {
            probe();
        }
    }

    private void probe() {
        final IShellService s = shell;
        if (s == null) {
            Log.w(TAG, "no shizuku shell: cannot tell bar tap from app launch, not redirecting");
            return;
        }
        final long started = SystemClock.uptimeMillis();
        worker.execute(() -> {
            try {
                String top = s.topResumedActivity();
                Log.i(TAG, "top=" + top + " (" + (SystemClock.uptimeMillis() - started) + " ms)");
                if (policy.isBarTap(top)) {
                    handler.post(this::redirect);
                }
            } catch (Throwable t) {
                Log.w(TAG, "probe failed", t);
            }
        });
    }

    @Override
    public void onInterrupt() {
        // Nothing to interrupt: no ongoing feedback.
    }

    @Override
    public void onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived);
        Shizuku.removeBinderDeadListener(binderDead);
        worker.shutdown();
        try {
            if (shell != null) {
                Shizuku.unbindUserService(shellArgs, shellConnection, true);
            }
        } catch (Throwable t) {
            Log.w(TAG, "unbind failed", t);
        }
        super.onDestroy();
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
