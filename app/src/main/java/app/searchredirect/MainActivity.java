package app.searchredirect;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Minimal status screen. Enables the accessibility service by writing the
 * secure setting directly, which needs WRITE_SECURE_SETTINGS (granted once
 * over ADB now, via Shizuku in a later step).
 */
public class MainActivity extends Activity {

    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        status = new TextView(this);
        status.setTextIsSelectable(true);

        Button enable = new Button(this);
        enable.setText("Enable service");
        enable.setOnClickListener(v -> {
            enableService();
            refresh();
        });

        root.addView(status);
        root.addView(enable);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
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
        if (!canWriteSecure()) {
            sb.append("\nGrant once with:\nadb shell pm grant ")
                    .append(getPackageName())
                    .append(" android.permission.WRITE_SECURE_SETTINGS\n");
        }
        status.setText(sb.toString());
    }
}
