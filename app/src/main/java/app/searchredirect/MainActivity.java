package app.searchredirect;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import rikka.shizuku.Shizuku;

/**
 * Status screen. Gets WRITE_SECURE_SETTINGS through Shizuku (runs `pm grant`
 * as the shell user), then enables the accessibility service by writing the
 * secure setting directly. The manual `adb shell pm grant` still works.
 */
public class MainActivity extends Activity {

    private static final int REQ_SHIZUKU = 1;

    private TextView status;
    private String note = "";

    private Shizuku.UserServiceArgs userServiceArgs;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (requestCode, grantResult) -> {
                if (requestCode == REQ_SHIZUKU && grantResult == PackageManager.PERMISSION_GRANTED) {
                    grantViaShizuku();
                } else {
                    note = "Shizuku permission was denied.";
                    refresh();
                }
            };

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            IGrantService service = IGrantService.Stub.asInterface(binder);
            try {
                note = "pm grant: " + service.grant(getPackageName(),
                        Manifest.permission.WRITE_SECURE_SETTINGS);
            } catch (RemoteException e) {
                note = "grant failed: " + e;
            }
            Shizuku.unbindUserService(userServiceArgs, connection, true);
            enableService();
            refresh();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            // Nothing to clean up: the service is unbound right after use.
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Shizuku.addRequestPermissionResultListener(permissionListener);

        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        status = new TextView(this);
        status.setTextIsSelectable(true);

        Button shizukuButton = new Button(this);
        shizukuButton.setText("Grant via Shizuku and enable");
        shizukuButton.setOnClickListener(v -> grantViaShizuku());

        Button enableButton = new Button(this);
        enableButton.setText("Enable service");
        enableButton.setOnClickListener(v -> {
            enableService();
            refresh();
        });

        root.addView(status);
        root.addView(shizukuButton);
        root.addView(enableButton);
        setContentView(root);
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void grantViaShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                note = "Shizuku is not running. Start it first.";
                refresh();
                return;
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQ_SHIZUKU);
                return;
            }
            userServiceArgs = new Shizuku.UserServiceArgs(
                    new ComponentName(getPackageName(), GrantService.class.getName()))
                    .processNameSuffix("grant")
                    .daemon(false)
                    .version(1);
            Shizuku.bindUserService(userServiceArgs, connection);
        } catch (Throwable t) {
            note = "Shizuku error: " + t;
            refresh();
        }
    }

    private boolean canWriteSecure() {
        return checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private ComponentName serviceComponent() {
        return new ComponentName(this, RedirectService.class);
    }

    private boolean serviceEnabled() {
        String list = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) {
            return false;
        }
        // The system may store the short form (pkg/.Class); compare parsed components.
        for (String entry : list.split(":")) {
            if (serviceComponent().equals(ComponentName.unflattenFromString(entry))) {
                return true;
            }
        }
        return false;
    }

    private void enableService() {
        if (!canWriteSecure() || serviceEnabled()) {
            return;
        }
        String list = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        String id = serviceComponent().flattenToString();
        String updated = (list == null || list.isEmpty()) ? id : list + ":" + id;
        Settings.Secure.putString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, updated);
        Settings.Secure.putInt(getContentResolver(),
                Settings.Secure.ACCESSIBILITY_ENABLED, 1);
    }

    private void refresh() {
        StringBuilder sb = new StringBuilder();
        sb.append("WRITE_SECURE_SETTINGS: ").append(canWriteSecure() ? "granted" : "missing").append('\n');
        sb.append("Service: ").append(serviceEnabled() ? "enabled" : "disabled").append('\n');
        if (!note.isEmpty()) {
            sb.append('\n').append(note).append('\n');
        }
        if (!canWriteSecure()) {
            sb.append("\nOr grant manually:\nadb shell pm grant ")
                    .append(getPackageName())
                    .append(" android.permission.WRITE_SECURE_SETTINGS\n");
        }
        status.setText(sb.toString());
    }
}
