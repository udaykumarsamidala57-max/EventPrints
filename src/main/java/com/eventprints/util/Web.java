package com.eventprints.util;

import com.eventprints.bean.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Small request helpers: current user, CSRF, parameter parsing, flash messages. */
public final class Web {

    public static final String USER_ATTR = "epUser";
    public static final String CSRF_ATTR = "csrfToken";
    private static final SecureRandom RNG = new SecureRandom();

    private Web() {}

    public static SessionUser user(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (SessionUser) s.getAttribute(USER_ATTR);
    }

    public static String newToken(int bytes) {
        byte[] b = new byte[bytes];
        RNG.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    /** Verifies the CSRF token from a POST form. Call at the top of every doPost. */
    public static boolean csrfOk(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s == null) return false;
        String expected = (String) s.getAttribute(CSRF_ATTR);
        String actual = req.getParameter("_csrf");
        if (expected == null || actual == null) return false;
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                                     actual.getBytes(StandardCharsets.UTF_8));
    }

    public static void forbidden(HttpServletResponse resp, String msg) throws IOException {
        resp.sendError(HttpServletResponse.SC_FORBIDDEN, msg);
    }

    public static Integer intParam(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) return null;
        try {
            return Integer.valueOf(v.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Trimmed parameter; null if blank. Rejects over-long input. */
    public static String text(HttpServletRequest req, String name, int maxLen) {
        String v = req.getParameter(name);
        if (v == null) return null;
        v = v.trim();
        if (v.isEmpty()) return null;
        if (v.length() > maxLen) throw new IllegalArgumentException(name + " is too long (max " + maxLen + ")");
        return v;
    }

    public static void flash(HttpServletRequest req, String type, String msg) {
        HttpSession s = req.getSession(false);
        if (s != null) {
            s.setAttribute("flashType", type);
            s.setAttribute("flashMsg", msg);
        }
    }

    public static String ip(HttpServletRequest req) {
        String ip = req.getRemoteAddr();
        return ip != null && ip.length() > 45 ? ip.substring(0, 45) : ip;
    }
}
