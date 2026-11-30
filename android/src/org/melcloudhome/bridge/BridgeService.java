package org.melcloudhome.bridge;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.wifi.WifiManager;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;

public final class BridgeService extends Service {
    static final String PREFS = "bridge", STOP = "org.melcloudhome.bridge.STOP";
    static final String LAN = "android.permission.ACCESS_LOCAL_NETWORK";
    private static final String CHANNEL = "bridge";
    private static final String EXAMPLE = "matterbridge-example-dynamic-platform";
    private static final Pattern ERROR = Pattern.compile("\\b(E[A-Z_]{2,}|ERR_[A-Z_]+|uv_interface_addresses|dlopen failed|CANNOT LINK EXECUTABLE|MODULE_NOT_FOUND)\\b");
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean stopping;
    private volatile java.lang.Process child;
    private Thread worker;
    private String phase = "Подготовка";
    private String detail = "";
    private boolean registered, online, loaded;

    static boolean wanted(Context c) { return c.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("wanted", false); }
    static boolean lanAllowed(Context c) { return Build.VERSION.SDK_INT < 37 || c.checkSelfPermission(LAN) == PackageManager.PERMISSION_GRANTED; }
    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, "Работа моста", NotificationManager.IMPORTANCE_LOW));
    }
    private Notification notification(String text) {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, BridgeService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("Matterbridge").setContentText(text).setOngoing(true).setContentIntent(open)
                .addAction(new Notification.Action.Builder(null, "Остановить", stop).build()).build();
    }
    private void status(String text) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("status", Instant.now() + " · " + text).apply();
        if (!stopping) getSystemService(NotificationManager.class).notify(1, notification(text));
    }
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent != null && STOP.equals(intent.getAction())) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("wanted", false).apply();
            stopping = true;
            if (worker == null) { status("Остановлен"); stopSelf(); }
            else {
                worker.interrupt();
                stopChild();
            }
            return START_NOT_STICKY;
        }
        if (!lanAllowed(this) || (intent == null && !wanted(this))) { stopSelf(); return START_NOT_STICKY; }
        if (worker != null) return stopping ? START_NOT_STICKY : START_STICKY;
        startForeground(1, notification("Подготовка"));
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("wanted", true).remove("diagnostic").apply();
        worker = new Thread(this::runBridge, "bridge-host");
        worker.start();
        return START_STICKY;
    }
    private void stopChild() {
        java.lang.Process p = child;
        if (p == null) return;
        // Let the upstream SIGTERM handler flush storage before a bounded fallback.
        try {
            p.getOutputStream().write("stop\n".getBytes(StandardCharsets.US_ASCII));
            p.getOutputStream().flush();
        } catch (IOException ignored) { p.destroy(); }
        main.postDelayed(() -> { if (p.isAlive()) p.destroyForcibly(); }, 8000);
    }

    private void runBridge() {
        WifiManager.MulticastLock multicast = null;
        String ending;
        try {
            status(phase);
            RuntimeFiles files = new RuntimeFiles(this);
            files.prepare(this);
            WifiManager wifi = getApplicationContext().getSystemService(WifiManager.class);
            if (wifi != null) {
                multicast = wifi.createMulticastLock("matterbridge-mdns");
                multicast.acquire();
            }
            setPhase("Диагностика Node и сети");
            execute(files, true, new File(files.bundle, "g0-diagnostics.mjs").getPath());
            setPhase("Регистрация официального примера");
            execute(files, false, files.cli.getPath(), "--add", files.plugin.getPath(), "--homedir", files.home.getPath(), "--nosudo", "--no-ansi");
            if (!registered) throw new IOException("Upstream не подтвердил регистрацию примера");
            setPhase("Запуск оригинального Matterbridge");
            int exit = execute(files, false, files.cli.getPath(), "--homedir", files.home.getPath(), "--bridge", "--novirtual",
                    "--nosudo", "--no-ansi", "--frontend", "8283", "--bind", "127.0.0.1", "--port", "5540");
            throw new IOException("Процесс моста завершился, код " + exit);
        } catch (Exception ex) {
            ending = stopping ? "Остановлен" : phase + " — " + ex.getClass().getSimpleName() + ": " + ex.getMessage() + detail;
        } finally {
            java.lang.Process p = child;
            if (p != null && p.isAlive()) p.destroyForcibly();
            if (multicast != null && multicast.isHeld()) multicast.release();
        }
        String result = ending;
        main.post(() -> {
            stopping = true;
            status(result);
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("wanted", false).apply();
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        });
    }
    private void setPhase(String next) throws InterruptedException {
        if (stopping) throw new InterruptedException();
        phase = next;
        detail = "";
        status(phase);
    }
    private int execute(RuntimeFiles files, boolean probe, String... args) throws IOException, InterruptedException {
        if (stopping) throw new InterruptedException();
        String lib = getApplicationInfo().nativeLibraryDir;
        List<String> command = new ArrayList<>();
        command.add(new File(lib, "libbridge_runner.so").getPath());
        Collections.addAll(command, args);
        ProcessBuilder builder = new ProcessBuilder(command).directory(files.bundle).redirectErrorStream(true);
        Map<String,String> env = builder.environment();
        env.put("BRIDGE_SERVICE_PID", Integer.toString(android.os.Process.myPid()));
        env.put("LD_LIBRARY_PATH", lib);
        env.put("HOME", files.home.getPath());
        env.put("TMPDIR", getCacheDir().getPath());
        env.put("MATTERBRIDGE_LINK_LOCAL_PLUGINS", "false");
        env.put("NO_COLOR", "1");
        java.lang.Process p = builder.start();
        child = p;
        if (stopping) { p.destroyForcibly(); throw new InterruptedException(); }
        StringBuilder report = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (probe && report.length() < 20000) report.append(line).append('\n');
                inspect(line, probe);
            }
            int code = p.waitFor();
            if (probe) getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString("diagnostic", report.toString().trim() + "\nКод сетевой диагностики: " + code).apply();
            else if (code != 0 && !stopping) throw new IOException("Код процесса " + code);
            return code;
        } finally {
            if (p.isAlive()) p.destroyForcibly();
            child = null;
        }
    }
    private void inspect(String line, boolean probe) {
        Matcher error = ERROR.matcher(line);
        if (error.find() && !detail.contains(error.group()) && detail.length() < 150) detail += " " + error.group();
        if (probe) return;
        if (line.contains(EXAMPLE) && (line.contains("Added plugin") || line.contains("already registered"))) registered = true;
        boolean wasReady = online && loaded;
        if (line.contains("Server node for") && line.contains(" is online")) online = true;
        if (line.contains("Loaded plugin") && line.contains(EXAMPLE)) loaded = true;
        if (!wasReady && online && loaded) status("Мост онлайн · официальный пример загружен");
    }
    @Override public void onDestroy() {
        stopping = true;
        if (worker != null && worker.isAlive()) { worker.interrupt(); stopChild(); }
        super.onDestroy();
    }
}
