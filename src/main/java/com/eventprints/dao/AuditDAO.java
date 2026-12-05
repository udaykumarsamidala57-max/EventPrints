package com.eventprints.dao;

import com.eventprints.util.DB;
import com.eventprints.util.Fmt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Audit trail. Failures are logged but never block the user action. */
public class AuditDAO {

    private static final Logger LOG = Logger.getLogger(AuditDAO.class.getName());

    public void log(String user, String action, String entity, Long entityId, String details, String ip) {
        String sql = "INSERT INTO ep_audit_log (username, action, entity, entity_id, details, ip, created_at)"
                   + " VALUES (?,?,?,?,?,?,?)";
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user);
            ps.setString(2, action);
            ps.setString(3, entity);
            ps.setObject(4, entityId);
            ps.setString(5, details != null && details.length() > 500 ? details.substring(0, 500) : details);
            ps.setString(6, ip);
            ps.setObject(7, Fmt.nowIst());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Audit log failed: " + action, e);
        }
    }
}
