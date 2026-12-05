package com.eventprints.util;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneId;

/** Reads configuration from environment variables (set them in Railway → Variables). */
public final class AppConfig {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private AppConfig() {}

    /** DB_URL overrides (local testing); on Railway it is built from MYSQLHOST / MYSQLPORT like Annual Day. */
    public static String dbUrl() {
        String url = env("DB_URL", "");
        if (!url.isEmpty()) return url;
        String db = env("EVENTPRINTS_DB_NAME", "eventprints");
        if (!db.matches("[A-Za-z0-9_]{1,64}")) throw new IllegalStateException("Invalid EVENTPRINTS_DB_NAME");
        return "jdbc:mysql://" + required("MYSQLHOST") + ":" + env("MYSQLPORT", "3306") + "/" + db
                + "?createDatabaseIfNotExist=true&serverTimezone=Asia/Kolkata&useUnicode=true&characterEncoding=UTF-8";
    }
    public static String dbUser() { String u = env("DB_USER", ""); return u.isEmpty() ? required("MYSQLUSER") : u; }
    public static String dbPass() { String p = System.getenv("DB_PASS"); return p != null ? p : required("MYSQLPASSWORD"); }

    /** 64 hex characters, same value as EVENTPRINTS_SSO_SECRET on PInventory (Office Central). */
    public static String ssoSecret() {
        String s = required("EVENTPRINTS_SSO_SECRET");
        if (!s.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalStateException("EVENTPRINTS_SSO_SECRET must be 64 hexadecimal characters");
        }
        return s;
    }

    /** Folder for uploaded files. On Railway, mount a Volume here (e.g. /data/eventprints). */
    public static Path uploadDir() {
        return Paths.get(env("UPLOAD_DIR", "/data/eventprints")).toAbsolutePath().normalize();
    }

    /** Max upload size in MB (default 50). */
    public static long maxUploadBytes() {
        long mb = Long.parseLong(env("MAX_UPLOAD_MB", "50"));
        return mb * 1024L * 1024L;
    }

    /** Office Central home URL, used for the "Back to Office Central" link and login page. */
    public static String officeCentralUrl() { return env("OFFICE_CENTRAL_URL", "https://srsadmincentral.in/"); }

    private static String env(String key, String def) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? def : v.trim();
    }

    private static String required(String key) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) {
            throw new IllegalStateException("Missing environment variable: " + key);
        }
        return v.trim();
    }
}
