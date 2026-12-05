package com.eventprints.security;

import com.eventprints.bean.SessionUser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SsoTokenTest {

    private static final String KEY = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String OTHER = "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210";
    private static final long NOW = 1_800_000_000L;
    private static final byte[] NONCE = new byte[32];

    private static String t(int flags, long iat, String key) {
        return SsoToken.issue("uday.k", "Uday Kumar", "EMP01", flags, iat, NONCE, key);
    }

    @Test
    void rolesFromFlags() {
        assertEquals(SessionUser.Role.GLOBAL, SsoToken.verify(t(1, NOW, KEY), KEY, NOW).user().getRole());
        assertEquals(SessionUser.Role.EDITOR, SsoToken.verify(t(2, NOW, KEY), KEY, NOW).user().getRole());
        assertEquals(SessionUser.Role.VIEWER, SsoToken.verify(t(4, NOW, KEY), KEY, NOW).user().getRole());
        assertEquals(SessionUser.Role.APPROVER, SsoToken.verify(t(0, NOW, KEY), KEY, NOW).user().getRole());
        SsoToken.Claims c = SsoToken.verify(t(3, NOW, KEY), KEY, NOW + 30);
        assertEquals("uday.k", c.user().getUsername());
        assertEquals("Uday Kumar", c.user().getDisplayName());
        assertEquals("EMP01", c.employeeId());
    }

    @Test
    void wrongKeyRejected() {
        assertThrows(SecurityException.class, () -> SsoToken.verify(t(1, NOW, OTHER), KEY, NOW));
    }

    @Test
    void tamperedRejected() {
        String tok = t(0, NOW, KEY);
        char[] ch = tok.toCharArray();
        ch[10] = ch[10] == 'A' ? 'B' : 'A';
        assertThrows(SecurityException.class, () -> SsoToken.verify(new String(ch), KEY, NOW));
    }

    @Test
    void expiredAndFutureRejected() {
        assertThrows(SecurityException.class, () -> SsoToken.verify(t(1, NOW, KEY), KEY, NOW + 61));
        assertThrows(SecurityException.class, () -> SsoToken.verify(t(1, NOW + 300, KEY), KEY, NOW));
    }

    @Test
    void garbageRejected() {
        assertThrows(SecurityException.class, () -> SsoToken.verify("abc", KEY, NOW));
        assertThrows(SecurityException.class, () -> SsoToken.verify(null, KEY, NOW));
        assertThrows(SecurityException.class, () -> SsoToken.verify("a.b.c", KEY, NOW));
        assertThrows(SecurityException.class, () -> SsoToken.verify(t(1, NOW, KEY), "short", NOW));
    }
}
