package xyz.miramontes.heartbeatrr.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Formats values into human-readable text for logs and Discord messages. */
public final class DisplayFormatter {

    private static final int SECONDS_PER_MINUTE = 60;
    private static final int SECONDS_PER_HOUR = 60 * SECONDS_PER_MINUTE;
    private static final int SECONDS_PER_DAY = 24 * SECONDS_PER_HOUR;

    private DisplayFormatter() {}

    /**
     * Converts a number of seconds into a readable duration, e.g. {@code 90061} becomes {@code "1
     * day 1 hour 1 minute 1 second"}. Zero-valued units are omitted.
     *
     * @param seconds the duration in seconds
     * @return the duration as text, or an empty string when {@code seconds} is zero
     */
    public static String humanizeSeconds(int seconds) {
        List<String> parts = new ArrayList<>();

        int days = seconds / SECONDS_PER_DAY;
        seconds %= SECONDS_PER_DAY;
        if (days > 0) parts.add(days + (days > 1 ? " days" : " day"));

        int hours = seconds / SECONDS_PER_HOUR;
        seconds %= SECONDS_PER_HOUR;
        if (hours > 0) parts.add(hours + (hours > 1 ? " hours" : " hour"));

        int minutes = seconds / SECONDS_PER_MINUTE;
        seconds %= SECONDS_PER_MINUTE;
        if (minutes > 0) parts.add(minutes + (minutes > 1 ? " minutes" : " minute"));

        if (seconds > 0) parts.add(seconds + (seconds > 1 ? " seconds" : " second"));

        return String.join(" ", parts);
    }

    /**
     * Lists services one per line as {@code name(url)}.
     *
     * @param services a map of service name to URL
     * @return the services as multi-line text
     */
    public static String listServices(Map<String, String> services) {
        return services.entrySet().stream()
                .map(entry -> entry.getKey() + "(" + entry.getValue() + ")")
                .collect(Collectors.joining("\n"));
    }
}
