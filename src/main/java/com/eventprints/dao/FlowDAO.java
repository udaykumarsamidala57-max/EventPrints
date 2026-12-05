package com.eventprints.dao;

import com.eventprints.bean.DirectoryUser;
import com.eventprints.bean.FlowApprover;
import com.eventprints.util.DB;
import com.eventprints.util.Fmt;

import java.sql.*;
import java.util.*;

/** Approval flow of each event: levels L1, L2 ... with one or more approvers each. */
public class FlowDAO {

    public List<FlowApprover> list(int eventId) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM ep_flow_approver WHERE event_id = ? ORDER BY level_no, display_name")) {
            ps.setInt(1, eventId);
            List<FlowApprover> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FlowApprover f = new FlowApprover();
                    f.setId(rs.getInt("id"));
                    f.setEventId(rs.getInt("event_id"));
                    f.setLevelNo(rs.getInt("level_no"));
                    f.setUsername(rs.getString("username"));
                    f.setDisplayName(rs.getString("display_name"));
                    f.setUserType(rs.getString("user_type"));
                    out.add(f);
                }
            }
            return out;
        }
    }

    /** Levels grouped: level -> approvers (sorted by level). */
    public SortedMap<Integer, List<FlowApprover>> byLevel(int eventId) throws SQLException {
        SortedMap<Integer, List<FlowApprover>> m = new TreeMap<>();
        for (FlowApprover f : list(eventId)) m.computeIfAbsent(f.getLevelNo(), k -> new ArrayList<>()).add(f);
        return m;
    }

    /** @return false if this person is already at that level. */
    public boolean add(int eventId, int level, DirectoryUser u, String by) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO ep_flow_approver (event_id, level_no, username, display_name, user_type, created_by, created_at)"
                        + " VALUES (?,?,?,?,?,?,?)")) {
            ps.setInt(1, eventId);
            ps.setInt(2, level);
            ps.setString(3, u.username());
            ps.setString(4, u.name());
            ps.setString(5, u.type());
            ps.setString(6, by);
            ps.setObject(7, Fmt.nowIst());
            ps.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException dup) {
            return false;
        }
    }

    public FlowApprover remove(int id, int eventId) throws SQLException {
        FlowApprover found = null;
        for (FlowApprover f : list(eventId)) if (f.getId() == id) found = f;
        if (found == null) return null;
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM ep_flow_approver WHERE id = ? AND event_id = ?")) {
            ps.setInt(1, id);
            ps.setInt(2, eventId);
            ps.executeUpdate();
        }
        return found;
    }

    /** Event ids whose flow includes this user. */
    public Set<Integer> eventIdsFor(String username) throws SQLException {
        Set<Integer> out = new HashSet<>();
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT DISTINCT event_id FROM ep_flow_approver WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(rs.getInt(1));
            }
        }
        return out;
    }

    /** Approver counts per event (for the Settings list). */
    public Map<Integer, int[]> summary() throws SQLException {
        Map<Integer, int[]> m = new HashMap<>();
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT event_id, COUNT(DISTINCT level_no), COUNT(*) FROM ep_flow_approver GROUP BY event_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.put(rs.getInt(1), new int[] {rs.getInt(2), rs.getInt(3)});
        }
        return m;
    }

    /** Lowest level of the event's flow, or null when the event has no flow. */
    static Integer firstLevel(Connection c, int eventId) throws SQLException {
        return nextLevel(c, eventId, Integer.MIN_VALUE);
    }

    /** Lowest level greater than {@code after}, or null. */
    static Integer nextLevel(Connection c, int eventId, int after) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT MIN(level_no) FROM ep_flow_approver WHERE event_id = ? AND level_no > ?")) {
            ps.setInt(1, eventId);
            ps.setInt(2, after);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                int v = rs.getInt(1);
                return rs.wasNull() ? null : v;
            }
        }
    }

    /**
     * After the flow is changed: versions still pending at a level that no longer has approvers move to the next
     * level that has; if none is left they become approved. Returns how many versions changed.
     */
    public int realignPending(int eventId) throws SQLException {
        int changed = 0;
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                List<int[]> pend = new ArrayList<>();
                try (PreparedStatement ps = c.prepareStatement("SELECT v.id, v.current_level FROM ep_artwork_versions v "
                        + "JOIN ep_artworks a ON a.id = v.artwork_id WHERE a.event_id = ? AND v.approval_status = 'PENDING' "
                        + "AND v.is_deleted = 0 FOR UPDATE")) {
                    ps.setInt(1, eventId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) pend.add(new int[] {rs.getInt(1), rs.getInt(2)});
                    }
                }
                for (int[] p : pend) {
                    Integer lvl = nextLevel(c, eventId, p[1] - 1);   // same level if it still has approvers
                    if (lvl != null && lvl == p[1]) continue;
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE ep_artwork_versions SET approval_status = ?, current_level = ? WHERE id = ?")) {
                        ps.setString(1, lvl == null ? "APPROVED" : "PENDING");
                        ps.setObject(2, lvl);
                        ps.setInt(3, p[0]);
                        ps.executeUpdate();
                        changed++;
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
        return changed;
    }
}
