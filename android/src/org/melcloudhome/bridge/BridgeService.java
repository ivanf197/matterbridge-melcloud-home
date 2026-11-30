package org.melcloudhome.bridge;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.*;
import android.net.wifi.WifiManager;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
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
    private StartupTrace trace = new StartupTrace();
    private android.content.SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }
    private void saveTrace() {
        prefs().edit().putString("startupTrace", trace.toString()).putBoolean("traceFinished", trace.finished).apply();
    }
    private void note(String event) { if (trace.add(event)) saveTrace(); }
    private void newTrace() {
        String previous = prefs().getString("startupTrace", "");
        trace = new StartupTrace();
        trace.add("Начата попытка запуска");
        SharedPreferences.Editor edit = prefs().edit();
        if (!previous.isEmpty()) edit.putString("previousTrace", previous + prefs().getString("stopRequest", ""));
        edit.putString("startupTrace", trace.toString()).putBoolean("traceFinished", false).remove("stopRequest").apply();
    }
    private String phase = "Подготовка";
    private String detail = "";
    private boolean registered, online, loaded;
    private volatile long heartbeat;
    private volatile String watchdogFailure = "";
    private volatile long readySince;
    private volatile long bridgeStarted;
    private static final int DEFAULT_PORT = 55440, PORT_COUNT = 4;
    private int serverPort, portsTried;
    private boolean retryPort;
    private final Map<Network, String> localNetworks = new HashMap<>();
    private final ConnectivityManager.NetworkCallback networkEvents = new ConnectivityManager.NetworkCallback() {
        @Override public void onLinkPropertiesChanged(Network network, LinkProperties links) {
            List<String> addresses = new ArrayList<>();
            for (LinkAddress addr : links.getLinkAddresses()) {
                if (addr.getAddress() instanceof java.net.Inet4Address || addr.getAddress().isLinkLocalAddress())
                    addresses.add(addr.toString());
            }
            Collections.sort(addresses);
            String signature = links.getInterfaceName() + addresses.toString();
            if (!signature.equals(localNetworks.put(network, signature))) networkChanged();
        }
        @Override public void onLost(Network network) {
            if (localNetworks.remove(network) != null) networkChanged();
        }
    };
    private final Runnable rebind = () -> {
        if (!localNetworks.isEmpty() && bridgeStarted != 0 && !stopping) {
            watchdogFailure = "Изменилась локальная сеть";
            stopChild();
        }
    };
    private void networkChanged() {
        main.removeCallbacks(rebind);
        if (bridgeStarted != 0 && !stopping) main.postDelayed(rebind, 3000);
    }

    private boolean destroyed;
    private final Runnable watchdog = new Runnable() {
        @Override public void run() {
            java.lang.Process p = child;
            if (stopping || p == null || !p.isAlive()) return;
            long now = SystemClock.uptimeMillis();
            boolean stalled = now - heartbeat >= 120_000;
            boolean startupTimeout = bridgeStarted != 0 && readySince == 0 && now - bridgeStarted >= 180_000;
            if (stalled || startupTimeout) {
                watchdogFailure = stalled ? "Node не ответил за 120 с" : "За 180 с мост и пример не вышли онлайн";
                stopChild(p);
            } else main.postDelayed(this, 30_000);
        }
    };

    static boolean wanted(Context c) { return c.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("wanted", false); }
    static boolean lanAllowed(Context c) { return Build.VERSION.SDK_INT < 37 || c.checkSelfPermission(LAN) == PackageManager.PERMISSION_GRANTED; }
    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        NetworkRequest lan = new NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET).build();
        getSystemService(ConnectivityManager.class).registerNetworkCallback(lan, networkEvents, main);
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
        if (intent != null && intent.getStringExtra("capture") != null) {
            SharedPreferences.Editor edit = prefs().edit().putString("captureAck", intent.getStringExtra("capture"));
            if (worker == null || stopping) edit.putBoolean("traceFinished", false);
            edit.apply();
        }
        if (worker != null) {
            if (stopping && intent != null) getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("wanted", true).apply();
            return START_STICKY;
        }
        stopping = false;
        startForeground(1, notification("Подготовка"));
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("wanted", true).remove("diagnostic").remove("lastFailure").apply();
        worker = new Thread(this::runBridge, "bridge-host");
        worker.start();
        return START_STICKY;
    }
    private void stopChild() {
        java.lang.Process p = child;
        if (p != null) stopChild(p);
    }
    private void stopChild(java.lang.Process p) {
        prefs().edit().putString("stopRequest", Instant.now() + " · " +
                (watchdogFailure.isEmpty() ? "Остановка сервиса" : watchdogFailure)).apply();
        // Let the upstream SIGTERM handler flush storage before a bounded fallback.
        try {
            p.getOutputStream().write("stop\n".getBytes(StandardCharsets.US_ASCII));
            p.getOutputStream().flush();
        } catch (IOException ignored) {
            // A failed control write must not close the stdout reader during shutdown.
            // The deadline below still terminates an unresponsive process.
        }
        main.postDelayed(() -> { if (p.isAlive()) p.destroyForcibly(); }, 8000);
    }

    private void runBridge() {
        PowerManager.WakeLock cpu = getSystemService(PowerManager.class)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Matterbridge:runtime");
        cpu.acquire();
        try {
            supervise();
        } finally {
            cpu.release();
        }
    }

    private void supervise() {
        int failures = 0;
        while (!stopping) {
            newTrace();
            readySince = 0;
            registered = online = loaded = false;
            watchdogFailure = "";
            try {
                runAttempt();
            } catch (Exception ex) {
                trace.finished = true;
                note("Попытка завершилась с ошибкой");
                if (stopping) break;
                if (readySince > 0 && SystemClock.uptimeMillis() - readySince >= 300_000) failures = 0;
                int waitSeconds = Math.min(300, 5 << Math.min(failures, 6));
                failures = Math.min(failures + 1, 7);
                String reason = watchdogFailure.isEmpty() ? ex.getClass().getSimpleName() + ": " + ex.getMessage() : watchdogFailure;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("lastFailure", Instant.now() + " · " + phase + " · " + reason + detail).apply();
                status("Сбой · следующая попытка через " + waitSeconds + " с");
                try { Thread.sleep(waitSeconds * 1000L); }
                catch (InterruptedException interrupted) { if (stopping) break; }
            }
        }
        main.post(() -> {
            if (destroyed) return;
            worker = null;
            if (wanted(this) && lanAllowed(this)) {
                onStartCommand(new Intent(this, BridgeService.class), 0, 0);
                return;
            }
            status("Остановлен");
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        });
    }

    private void runAttempt() throws IOException, InterruptedException {
        WifiManager.MulticastLock multicast = null;
        try {
            setPhase("Подготовка");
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
            serverPort = prefs().getInt("lastOnlinePort", DEFAULT_PORT);
            if (serverPort < DEFAULT_PORT || serverPort >= DEFAULT_PORT + PORT_COUNT) serverPort = DEFAULT_PORT;
            for (portsTried = 1; portsTried <= PORT_COUNT; portsTried++) {
                if (stopping) throw new InterruptedException();
                trace.beginServer();
                retryPort = false;
                online = loaded = false;
                bridgeStarted = SystemClock.uptimeMillis();
                note("Порт Matter: " + serverPort);
                int exit = execute(files, false, files.cli.getPath(), "--homedir", files.home.getPath(), "--bridge", "--novirtual",
                        "--nosudo", "--no-ansi", "--frontend", "8283", "--bind", "127.0.0.1", "--port", Integer.toString(serverPort));
                if (!retryPort) throw new IOException("Процесс моста завершился, код " + exit);
                serverPort = DEFAULT_PORT + (serverPort - DEFAULT_PORT + 1) % PORT_COUNT;
                watchdogFailure = "";
            }
        } finally {
            if (multicast != null && multicast.isHeld()) multicast.release();
            bridgeStarted = 0;
        }
    }
    private void setPhase(String next) throws InterruptedException {
        if (stopping) throw new InterruptedException();
        phase = next;
        detail = "";
        note(next);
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
        File pipeMarker = new File(getCacheDir(), "node-output-error");
        java.nio.file.Files.deleteIfExists(pipeMarker.toPath());
        env.put("BRIDGE_OUTPUT_ERROR_FILE", pipeMarker.getPath());
        java.lang.Process p = builder.start();
        heartbeat = SystemClock.uptimeMillis();
        child = p;
        if (stopping) { p.destroyForcibly(); throw new InterruptedException(); }
        main.postDelayed(watchdog, 30_000);
        StringBuilder report = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (probe && report.length() < 20000) report.append(line).append('\n');
                inspect(line, probe);
            }
            int code = p.waitFor();
            if (pipeMarker.isFile()) {
                try (BufferedReader marker = new BufferedReader(new FileReader(pipeMarker))) {
                    String event = marker.readLine();
                    if (event != null && event.matches("[0-9T:.Z-]{24} (stdout|stderr) (EPIPE|OTHER)"))
                        note("Ошибка записи Node: " + event);
                }
            }
            if (!probe) note("Код завершения Node: " + code);
            if (probe) {
                prefs().edit().putString("diagnostic", report.toString().trim() + "\nКод сетевой диагностики: " + code).apply();
                note("Локальная проверка UDP: код " + code);
            }
            else if (code == 74 && !stopping) throw new IOException("Node потерял канал вывода");
            else if (code != 0 && !(bridgeStarted != 0 && retryPort) && !stopping) throw new IOException("Код процесса " + code);
            return code;
        } finally {
            if (p.isAlive()) p.destroyForcibly();
            child = null;
            main.removeCallbacks(watchdog);
        }
    }
    private void inspect(String line, boolean probe) {
        if ("G0_NODE_ALIVE".equals(line)) {
            heartbeat = SystemClock.uptimeMillis();
            return;
        }
        Matcher error = ERROR.matcher(line);
        if (error.find() && !detail.contains(error.group()) && detail.length() < 150) detail += " " + error.group();
        if (probe) return;
        boolean wasFinished = trace.finished;
        boolean changed = trace.observe(line);
        if (bridgeStarted != 0 && readySince == 0 && !stopping && !retryPort &&
                portsTried < PORT_COUNT && trace.occupiedPort == serverPort) {
            retryPort = true;
            watchdogFailure = "UDP " + serverPort + " занят, повтор на другом порту";
            changed |= trace.add(watchdogFailure);
            stopChild();
        }
        if (retryPort) trace.finished = false;
        if (changed || trace.finished != wasFinished) saveTrace();
        // Keep only known stage names and error codes. Upstream log lines can contain setup codes.
        if (line.contains("Start server node failed") && !detail.contains("Start server node failed"))
            detail = " · Start server node failed" + detail;
        if (line.contains(EXAMPLE) && (line.contains("Added plugin") || line.contains("already registered"))) registered = true;
        boolean wasReady = online && loaded;
        if (line.contains("Server node for") && line.contains(" is online")) online = true;
        if (line.contains("Loaded plugin") && line.contains(EXAMPLE)) loaded = true;
        if (!wasReady && online && loaded) {
            prefs().edit().putInt("lastOnlinePort", serverPort).apply();
            readySince = SystemClock.uptimeMillis();
            status("Мост онлайн · официальный пример загружен");
        }
    }
    @Override public void onDestroy() {
        destroyed = true;
        main.removeCallbacks(rebind);
        getSystemService(ConnectivityManager.class).unregisterNetworkCallback(networkEvents);
        stopping = true;
        if (worker != null && worker.isAlive()) { worker.interrupt(); stopChild(); }
        super.onDestroy();
    }
}
