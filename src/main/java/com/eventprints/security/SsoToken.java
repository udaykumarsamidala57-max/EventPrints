package com.eventprints.security;

import com.eventprints.bean.SessionUser;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Verifies the Office Central sign-on ticket made by PInventory (EventPrintsSsoToken) - same format as
 * Annual Day Gate Pass, with its own audience and key (EVENTPRINTS_SSO_SECRET):
 *
 * Payload: byte 1 | UTF audience | long issuedAt | long expiresAt | UTF username | UTF name | UTF employeeId
 *          | byte flags (1 = admin, 2 = upload, 4 = view; none = approver in an event flow only) | 32-byte nonce
 * Ticket:  base64url(payload) "." base64url(HMAC-SHA256(payload, secret))      valid 60 s, single use (nonce in DB)
 */
public final class SsoToken {

    public static final String AUDIENCE = "pinventory-eventprints";
    public static final int FLAG_ADMIN = 1, FLAG_UPLOAD = 2, FLAG_VIEW = 4;
    static final long SKEW_SEC = 30;
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._@ -]{1,100}");

    public record Claims(SessionUser user, String employeeId, long expEpochSec, String nonce) {}

    private SsoToken() {}

    /** Verifies signature, audience, time and fields. Throws SecurityException if invalid. */
    public static Claims verify(String ticket, String secretHex, long nowEpochSec) {
        try {
            if (ticket == null || ticket.length() > 2000) throw new SecurityException("Invalid ticket");
            int dot = ticket.indexOf('.');
            if (dot <= 0 || dot != ticket.lastIndexOf('.')) throw new SecurityException("Invalid ticket");
            Base64.Decoder dec = Base64.getUrlDecoder();
            byte[] payload = dec.decode(ticket.substring(0, dot));
            byte[] sig = dec.decode(ticket.substring(dot + 1));
            if (!MessageDigest.isEqual(hmac(payload, secretHex), sig)) throw new SecurityException("Bad signature");

            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
                if (in.readByte() != 1) throw new SecurityException("Bad version");
                if (!AUDIENCE.equals(in.readUTF())) throw new SecurityException("Wrong audience");
                long iat = in.readLong(), exp = in.readLong();
                String username = in.readUTF().trim(), name = in.readUTF().trim(), emp = in.readUTF().trim();
                int flags = in.readUnsignedByte();
                byte[] nonce = new byte[32];
                in.readFully(nonce);
                if (in.read() != -1) throw new SecurityException("Trailing data");

                if (iat > nowEpochSec + SKEW_SEC || nowEpochSec > exp || exp - iat > 120) throw new SecurityException("Expired");
                if (!USERNAME.matcher(username).matches()) throw new SecurityException("Invalid username");
                if (name.isEmpty()) name = username;
                if (name.length() > 120) name = name.substring(0, 120);

                SessionUser.Role role = (flags & FLAG_ADMIN) != 0 ? SessionUser.Role.GLOBAL
                        : (flags & FLAG_UPLOAD) != 0 ? SessionUser.Role.EDITOR
                        : (flags & FLAG_VIEW) != 0 ? SessionUser.Role.VIEWER : SessionUser.Role.APPROVER;
                return new Claims(new SessionUser(username, name, role), emp.isEmpty() ? null : emp, exp,
                        Base64.getUrlEncoder().withoutPadding().encodeToString(nonce));
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new SecurityException("Invalid ticket");
        }
    }

    /** Builds a ticket exactly like PInventory does (used by tests and for local testing). */
    public static String issue(String username, String name, String emp, int flags, long iat, byte[] nonce, String secretHex) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream d = new DataOutputStream(bytes)) {
            d.writeByte(1);
            d.writeUTF(AUDIENCE);
            d.writeLong(iat);
            d.writeLong(iat + 60);
            d.writeUTF(username);
            d.writeUTF(name);
            d.writeUTF(emp);
            d.writeByte(flags);
            d.write(nonce);
            d.flush();
            byte[] p = bytes.toByteArray();
            Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
            return enc.encodeToString(p) + "." + enc.encodeToString(hmac(p, secretHex));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] hmac(byte[] data, String secretHex) {
        if (secretHex == null || !secretHex.matches("[0-9a-fA-F]{64}")) throw new SecurityException("SSO key not configured");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(HexFormat.of().parseHex(secretHex), "HmacSHA256"));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
