package org.melcloudhome.bridge;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;

public final class MainActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private TextView status;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(BridgeService.PREFS, MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int space = Math.round(20 * getResources().getDisplayMetrics().density);
        panel.setPadding(space, space, space, space);
        scroll.addView(panel);
        TextView title = new TextView(this);
        title.setText("Matterbridge G0");
        title.setTextSize(24);
        panel.addView(title);
        button(panel, "Запустить мост", v -> requestStart());
        button(panel, "Остановить", v -> startService(new Intent(this, BridgeService.class).setAction(BridgeService.STOP)));
        button(panel, "Настроить работу во сне", v -> {
            String action = exempt() ? android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
                    : android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS;
            Intent settings = new Intent(action);
            if (!exempt()) settings.setData(Uri.parse("package:" + getPackageName()));
            try { startActivity(settings); }
            catch (ActivityNotFoundException ex) {
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            }
        });
        button(panel, "Открыть Matterbridge", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://127.0.0.1:8283"))); }
            catch (ActivityNotFoundException ex) { toast("На устройстве нет браузера"); }
        });
        button(panel, "Скопировать диагностику", v -> {
            android.content.ClipboardManager cb = getSystemService(android.content.ClipboardManager.class);
            cb.setPrimaryClip(ClipData.newPlainText("Matterbridge G0", report()));
            toast("Диагностика скопирована");
        });
        status = new TextView(this);
        status.setPadding(0, space, 0, 0);
        status.setTextIsSelectable(true);
        panel.addView(status);
        setContentView(scroll);
    }

    private void button(LinearLayout panel, String text, View.OnClickListener onClick) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(onClick);
        panel.addView(button);
    }

    private void requestStart() {
        ArrayList<String> permissions = new ArrayList<>();
        if (!BridgeService.lanAllowed(this)) permissions.add(BridgeService.LAN);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            permissions.add("android.permission.POST_NOTIFICATIONS");
        if (permissions.isEmpty()) startBridge();
        else requestPermissions(permissions.toArray(new String[0]), 1);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 1 && results.length > 0) startBridge();
    }

    private void startBridge() {
        if (BridgeService.lanAllowed(this)) startForegroundService(new Intent(this, BridgeService.class));
        else toast("Разреши приложению доступ к локальной сети в настройках Android");
    }
    private void toast(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
    private boolean exempt() {
        return getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
    }
    @Override protected void onResume() {
        super.onResume();
        status.setText(report());
    }
    private String report() {
        String summary = prefs.getString("status", "Мост ещё не запускался");
        String diagnostic = prefs.getString("diagnostic", "");
        return Build.MODEL + " · Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "Исключение энергосбережения: " + (exempt() ? "включено" : "не включено")
                + "\n" + summary + "\n" + prefs.getString("lastFailure", "") + (diagnostic.isEmpty() ? "" : "\n\n" + diagnostic);
    }
    @Override protected void onStart() {
        super.onStart();
        prefs.registerOnSharedPreferenceChangeListener(this);
        status.setText(report());
    }
    @Override protected void onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(this);
        super.onStop();
    }
    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) { status.setText(report()); }
}
