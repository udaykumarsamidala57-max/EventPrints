package com.eventprints.dao;

import com.eventprints.util.DB;
import com.eventprints.util.Fmt;

import java.sql.*;
import java.time.LocalDateTime;

/** Records used SSO nonces so a captured SSO link cannot be replayed. */
public class NonceDAO {

    /** @return true if the nonce was unused (and is now consumed), false if already used. */
    public boolean consume(String nonce, LocalDateTime expiresAt) throws SQLException {
        try (Connection c = DB.get()) {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM ep_sso_nonce WHERE expires_at < ?")) {
                ps.setObject(1, Fmt.nowIst());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO ep_sso_nonce (nonce, expires_at) VALUES (?, ?)")) {
                ps.setString(1, nonce);
                ps.setObject(2, expiresAt);
                ps.executeUpdate();
                return true;
            } catch (SQLIntegrityConstraintViolationException dup) {
                return false;
            }
        }
    }
}
