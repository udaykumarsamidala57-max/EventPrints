package com.eventprints.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Indian date formats and friendly file sizes. */
public final class Fmt {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a", Locale.ENGLISH);

    private Fmt() {}

    public static String date(LocalDate d) { return d == null ? "" : DATE.format(d); }

    public static String dateTime(LocalDateTime dt) { return dt == null ? "" : DATE_TIME.format(dt); }

    public static String size(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024L * 1024) return String.format(Locale.ENGLISH, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.ENGLISH, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    public static LocalDateTime nowIst() { return LocalDateTime.now(AppConfig.IST); }
}
