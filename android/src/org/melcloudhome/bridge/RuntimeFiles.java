package org.melcloudhome.bridge;

import android.content.Context;
import java.io.*;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class RuntimeFiles {
    final File base, bundle, home, cli, plugin;
    private static final String EXAMPLE = "matterbridge-example-dynamic-platform";

    RuntimeFiles(Context context) {
        base = context.getNoBackupFilesDir();
        bundle = new File(base, "bundle");
        home = new File(base, "home");
        cli = new File(bundle, "bridge.cjs");
        plugin = new File(bundle, "node_modules/" + EXAMPLE);
    }

    void prepare(Context context) throws IOException {
        String version;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(context.getAssets().open("bundle.id")))) {
            version = in.readLine();
        }
        if (version == null || !version.matches("[a-f0-9]{64}")) throw new IOException("Некорректная версия пакета");
        File marker = new File(bundle, ".bundle-id");
        File stage = new File(base, "bundle.new");
        File old = new File(base, "bundle.old");
        if (!bundle.exists() && old.exists()) move(old, bundle);
        if (!marker.isFile() || !version.equals(new String(Files.readAllBytes(marker.toPath()), StandardCharsets.US_ASCII))) {
            remove(stage);
            Files.createDirectories(stage.toPath());
            String prefix = stage.getCanonicalPath() + File.separator;
            try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(context.getAssets().open("bundle.zip")))) {
                ZipEntry entry;
                byte[] buf = new byte[65536];
                while ((entry = zip.getNextEntry()) != null) {
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
                    File file = new File(stage, entry.getName());
                    if (!file.getCanonicalPath().startsWith(prefix)) throw new IOException("Некорректный путь в пакете");
                    if (entry.isDirectory()) continue;
                    Files.createDirectories(file.getParentFile().toPath());
                    try (OutputStream out = new BufferedOutputStream(new FileOutputStream(file))) {
                        int len;
                        while ((len = zip.read(buf)) != -1) out.write(buf, 0, len);
                    }
                }
            }
            for (String resource : new String[]{"bridge.cjs", "g0-diagnostics.mjs", "example.json"}) {
                try (InputStream in = context.getAssets().open(resource)) {
                    Files.copy(in, new File(stage, resource).toPath());
                }
            }
            Files.write(new File(stage, ".bundle-id").toPath(), version.getBytes(StandardCharsets.US_ASCII));
            remove(old);
            if (bundle.exists()) move(bundle, old);
            move(stage, bundle);
        }
        remove(old);
        File settings = new File(home, ".matterbridge");
        Files.createDirectories(settings.toPath());
        File config = new File(settings, EXAMPLE + ".config.json");
        if (!config.exists()) {
            File stagedConfig = new File(settings, EXAMPLE + ".new");
            Files.copy(new File(bundle, "example.json").toPath(), stagedConfig.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            move(stagedConfig, config);
        }
    }

    private static void move(File from, File to) throws IOException {
        if (!from.renameTo(to)) throw new IOException("Не удалось переместить " + from.getName());
    }

    private static void remove(File path) throws IOException {
        if (!path.exists()) return;
        File[] children = path.listFiles();
        if (children != null) for (File child : children) remove(child);
        Files.delete(path.toPath());
    }
}
