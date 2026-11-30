package org.melcloudhome.bridge;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bounded, copyable observations. Raw Matter log lines can include onboarding secrets. */
final class StartupTrace {
    private static final Pattern CAUSE = Pattern.compile(
            "\\b(?:EADDRINUSE|EADDRNOTAVAIL|EACCES|EPERM|ENODEV|ENETUNREACH|ENETDOWN|EINVAL|ENOENT|EPIPE|"
            + "ENOBUFS|EAFNOSUPPORT|ENOTSUP|EIO|ETIMEDOUT|EBADF|AddressInUseError|BindError|NetworkError|"
            + "NoAddressAvailableError|ImplementationError|StorageError|InternalError|ValidationError|"
            + "InitializationError|DependencyError|TypeError|RangeError|Unknown interface|No IPv[46] addresses|"
            + "Cannot bind|addMembership|setMulticastInterface|setMulticastTTL|uv_interface_addresses)\\b");
    private static final Pattern FRAME = Pattern.compile(
            "/([A-Za-z][A-Za-z0-9_.-]{0,60}\\.(?:m?js|cjs)):(\\d{1,6}):(\\d{1,5})\\)?$");
    private final LinkedHashSet<String> events = new LinkedHashSet<>();
    private final StringBuilder text = new StringBuilder();
    private int contextLines, frames;
    boolean finished;

    boolean add(String event) {
        if (event.isEmpty() || !events.add(event)) return false;
        text.append(Instant.now()).append(" · ").append(event).append('\n');
        return true;
    }
    boolean observe(String line) {
        String stage = "";
        if (line.contains("Start server node failed")) {
            stage = "Ошибка запуска Matter-сервера";
            finished = true;
            contextLines = 20;
        } else if (line.contains(" is in error state") || line.contains("Matterbridge.loadInstance() failed")) {
            stage = "Ошибка инициализации Matterbridge";
            finished = true;
            contextLines = 20;
        } else if (line.contains("Server node for") && line.contains(" is online")) {
            stage = "Matter-сервер online";
            finished = true;
        } else if (line.contains("Server node for") && line.contains(" is offline")) {
            stage = "Matter-сервер offline";
            finished = true;
        } else if (line.contains("Starting ") && line.contains(" server node")) stage = "Запрошен старт Matter-сервера";
        else if (line.contains("Created server node for")) stage = "Создан Matter-сервер";
        else if (line.contains("Loaded plugin") && line.contains("matterbridge-example-dynamic-platform")) stage = "Пример загружен";
        else if (line.contains("[error]") || line.contains("[fatal]")) {
            stage = "Ошибка в журнале Node";
            contextLines = 20;
        }
        boolean changed = add(stage);
        if (contextLines > 0) {
            contextLines--;
            Matcher cause = CAUSE.matcher(line);
            while (cause.find()) changed |= add("Причина/операция: " + cause.group());
            if (frames < 4 && line.trim().startsWith("at ") && line.contains("/node_modules/")) {
                Matcher frame = FRAME.matcher(line);
                if (frame.find() && add("Стек: " + frame.group(1) + ":" + frame.group(2) + ":" + frame.group(3))) {
                    frames++;
                    changed = true;
                }
            }
        }
        return changed;
    }
    @Override public String toString() { return text.toString(); }
}
