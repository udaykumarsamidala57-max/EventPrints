package com.eventprints.dao;

import com.eventprints.bean.Approval;
import com.eventprints.bean.PendingItem;
import com.eventprints.util.DB;
import com.eventprints.util.Fmt;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** Approve / reject versions level by level. */
public class ApprovalDAO {

    public record Result(boolean ok, String message, String newStatus, Integer newLevel) {}

    private static final String PENDING_COLS =
            "SELECT v.id, v.version_no, v.current_level, v.original_name, v.content_type, v.size_bytes, v.remarks, "
          + "v.uploaded_by, v.uploaded_at, a.id AS artwork_id, a.title, a.type, e.id AS event_id, e.name AS event_name, "
          + "(SELECT COUNT(DISTINCT x.level_no) FROM ep_flow_approver x WHERE x.event_id = e.id) AS levels_total, "
          + "(SELECT COUNT(DISTINCT y.level_no) FROM ep_version_approval y WHERE y.version_id = v.id AND y.action = 'APPROVED') AS levels_done "
          + "FROM ep_artwork_versions v JOIN ep_artworks a ON a.id = v.artwork_id JOIN ep_events e ON e.id = a.event_id ";
    private static final String PENDING_WHERE = "WHERE v.approval_status = 'PENDING' AND v.is_deleted = 0 AND e.status = 'ACTIVE' ";
    /** Waiting at a level where the user (parameter 1) is an approver; Global users see every waiting item. */
    private static String pendingSql(boolean global) {
        return PENDING_COLS + (global ? PENDING_WHERE + "AND ? IS NOT NULL "
                : "JOIN ep_flow_approver f ON f.event_id = e.id AND f.level_no = v.current_level AND f.username = ? " + PENDING_WHERE);
    }

    /** Versions waiting for this user (Global: all waiting versions, they may approve all levels at once). */
    public List<PendingItem> pendingFor(String username, boolean global) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                pendingSql(global) + "ORDER BY v.uploaded_at, v.id LIMIT 500")) {
            ps.setString(1, username);
            List<PendingItem> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PendingItem p = new PendingItem();
                    p.setVersionId(rs.getInt("id"));
                    p.setVersionNo(rs.getInt("version_no"));
                    p.setLevel(rs.getInt("current_level"));
                    p.setOriginalName(rs.getString("original_name"));
                    p.setContentType(rs.getString("content_type"));
                    p.setSizeBytes(rs.getLong("size_bytes"));
                    p.setRemarks(rs.getString("remarks"));
                    p.setUploadedBy(rs.getString("uploaded_by"));
                    p.setUploadedAt(rs.getObject("uploaded_at", LocalDateTime.class));
                    p.setArtworkId(rs.getInt("artwork_id"));
                    p.setTitle(rs.getString("title"));
                    p.setType(rs.getString("type"));
                    p.setEventId(rs.getInt("event_id"));
                    p.setEventName(rs.getString("event_name"));
                    p.setLevelsTotal(rs.getInt("levels_total"));
                    p.setLevelsDone(rs.getInt("levels_done"));
                    out.add(p);
                }
            }
            return out;
        }
    }

    public int countPendingFor(String username, boolean global) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM (" + pendingSql(global) + ") z")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Approval actions of all versions of an event: versionId -> actions in order. */
    public Map<Integer, List<Approval>> trailForEvent(int eventId) throws SQLException {
        Map<Integer, List<Approval>> m = new HashMap<>();
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT p.* FROM ep_version_approval p JOIN ep_artwork_versions v ON v.id = p.version_id "
              + "JOIN ep_artworks a ON a.id = v.artwork_id WHERE a.event_id = ? ORDER BY p.acted_at, p.id")) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Approval a = new Approval();
                    a.setVersionId(rs.getInt("version_id"));
                    a.setLevelNo(rs.getInt("level_no"));
                    a.setAction(rs.getString("action"));
                    a.setUsername(rs.getString("username"));
                    a.setDisplayName(rs.getString("display_name"));
                    a.setRemarks(rs.getString("remarks"));
                    a.setBypass(rs.getBoolean("bypass"));
                    a.setActedAt(rs.getObject("acted_at", LocalDateTime.class));
                    m.computeIfAbsent(a.getVersionId(), k -> new ArrayList<>()).add(a);
                }
            }
        }
        return m;
    }

    /**
     * Approve or reject a version at its current level. The user must be an approver of that level of the
     * version's event - or a Global user, whose approval is final (all remaining levels bypassed).
     * Locks the version row so two approvers cannot act on the same level at once.
     */
    public Result act(int versionId, String username, String displayName, boolean approve, String remarks,
                      boolean global) throws SQLException {
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int eventId, level;
                try (PreparedStatement ps = c.prepareStatement("SELECT v.approval_status, v.current_level, v.is_deleted, "
                        + "a.event_id, e.status FROM ep_artwork_versions v JOIN ep_artworks a ON a.id = v.artwork_id "
                        + "JOIN ep_events e ON e.id = a.event_id WHERE v.id = ? FOR UPDATE")) {
                    ps.setInt(1, versionId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return new Result(false, "Version not found.", null, null); }
                        if (!"PENDING".equals(rs.getString(1)) || rs.getBoolean(3)) {
                            c.rollback();
                            return new Result(false, "This version is no longer waiting for approval.", null, null);
                        }
                        if (!"ACTIVE".equals(rs.getString(5))) {
                            c.rollback();
                            return new Result(false, "The event is archived.", null, null);
                        }
                        level = rs.getInt(2);
                        eventId = rs.getInt(4);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT 1 FROM ep_flow_approver WHERE event_id = ? AND level_no = ? AND username = ?")) {
                    ps.setInt(1, eventId);
                    ps.setInt(2, level);
                    ps.setString(3, username);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() && !global) {
                            c.rollback();
                            return new Result(false, "You are not an approver for level L" + level + " of this event.", null, null);
                        }
                    }
                }
                Integer next = approve ? FlowDAO.nextLevel(c, eventId, level) : null;
                boolean bypass = global && approve;                       // Global approval is final
                if (bypass) next = null;
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO ep_version_approval "
                        + "(version_id, level_no, action, username, display_name, remarks, bypass, acted_at) VALUES (?,?,?,?,?,?,?,?)")) {
                    ps.setInt(1, versionId);
                    ps.setInt(2, level);
                    ps.setString(3, approve ? "APPROVED" : "REJECTED");
                    ps.setString(4, username);
                    ps.setString(5, global ? displayName + " (Global)" : displayName);
                    ps.setString(6, remarks);
                    ps.setBoolean(7, bypass);
                    ps.setObject(8, Fmt.nowIst());
                    ps.executeUpdate();
                }
                String status = !approve ? "REJECTED" : next == null ? "APPROVED" : "PENDING";
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE ep_artwork_versions SET approval_status = ?, current_level = ? WHERE id = ?")) {
                    ps.setString(1, status);
                    ps.setObject(2, next);
                    ps.setInt(3, versionId);
                    ps.executeUpdate();
                }
                c.commit();
                String msg = !approve ? "Rejected at L" + level + "."
                        : bypass ? "Approved by Global (all levels). It is now Ready to Print."
                        : next == null ? "Approved at L" + level + ". It is now Ready to Print."
                        : "Approved at L" + level + ". Sent to L" + next + ".";
                return new Result(true, msg, status, next);
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }
}
