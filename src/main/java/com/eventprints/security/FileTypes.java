package com.eventprints.security;

import java.util.Locale;
import java.util.Map;

/**
 * Allowed upload types. The stored content type always comes from this table (never from the
 * browser), and the first bytes of the file must match the expected signature.
 * SVG/HTML are deliberately not allowed (they can carry scripts).
 */
public final class FileTypes {

    public record Type(String contentType, byte[][] signatures) {}

    private static final byte[] PDF  = {'%', 'P', 'D', 'F'};
    private static final byte[] PS   = {'%', '!', 'P', 'S'};
    private static final byte[] PNG  = {(byte) 0x89, 'P', 'N', 'G'};
    private static final byte[] JPG  = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PSD  = {'8', 'B', 'P', 'S'};
    private static final byte[] TIFF_LE = {'I', 'I', 42, 0};
    private static final byte[] TIFF_BE = {'M', 'M', 0, 42};
    private static final byte[] RIFF = {'R', 'I', 'F', 'F'};

    private static final Map<String, Type> ALLOWED = Map.of(
            "pdf",  new Type("application/pdf", new byte[][]{PDF}),
            "png",  new Type("image/png", new byte[][]{PNG}),
            "jpg",  new Type("image/jpeg", new byte[][]{JPG}),
            "jpeg", new Type("image/jpeg", new byte[][]{JPG}),
            "psd",  new Type("image/vnd.adobe.photoshop", new byte[][]{PSD}),
            "ai",   new Type("application/postscript", new byte[][]{PDF, PS}),
            "cdr",  new Type("application/vnd.corel-draw", new byte[][]{RIFF}),
            "tif",  new Type("image/tiff", new byte[][]{TIFF_LE, TIFF_BE}),
            "tiff", new Type("image/tiff", new byte[][]{TIFF_LE, TIFF_BE})
    );

    public static final String ACCEPT_ATTR = ".pdf,.png,.jpg,.jpeg,.psd,.ai,.cdr,.tif,.tiff";

    private FileTypes() {}

    /** Lower-case extension without dot, or null. */
    public static String extension(String fileName) {
        if (fileName == null) return null;
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) return null;
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public static Type forExtension(String ext) {
        return ext == null ? null : ALLOWED.get(ext);
    }

    public static boolean matchesSignature(Type t, byte[] head, int len) {
        for (byte[] sig : t.signatures()) {
            if (len < sig.length) continue;
            boolean ok = true;
            for (int i = 0; i < sig.length; i++) {
                if (head[i] != sig[i]) { ok = false; break; }
            }
            if (ok) return true;
        }
        return false;
    }

    /** Keeps only the file name part, removes control/unsafe characters, max 200 chars. */
    public static String cleanName(String submitted) {
        if (submitted == null) return "file";
        String n = submitted.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        n = n.replaceAll("[\\p{Cntrl}\"<>|:*?]", "_").trim();
        if (n.isEmpty()) n = "file";
        if (n.length() > 200) {
            String ext = extension(n);
            n = n.substring(0, 190) + (ext != null ? "." + ext : "");
        }
        return n;
    }
}
