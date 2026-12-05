package com.eventprints.dao;

import com.eventprints.bean.Artwork;
import com.eventprints.bean.ArtworkVersion;
import com.eventprints.util.DB;
import com.eventprints.util.Fmt;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class ArtworkDAO {

    /** All artworks of an event with their versions (newest first), grouped Poster → Certificate → others. */
    public List<Artwork> listByEvent(int eventId) throws SQLException {
        String sqlA = "SELECT * FROM ep_artworks WHERE event_id = ?"
                    + " ORDER BY FIELD(type,'POSTER','CERTIFICATE','BANNER','INVITATION','OTHER'), title";
        String sqlV = "SELECT v.* FROM ep_artwork_versions v JOIN ep_artworks a ON a.id = v.artwork_id"
                    + " WHERE a.event_id = ? ORDER BY v.artwork_id, v.version_no DESC";
        try (Connection c = DB.get()) {
            Map<Integer, Artwork> byId = new LinkedHashMap<>();
            try (PreparedStatement ps = c.prepareStatement(sqlA)) {
                ps.setInt(1, eventId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Artwork a = mapArtwork(rs);
                        byId.put(a.getId(), a);
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(sqlV)) {
                ps.setInt(1, eventId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ArtworkVersion v = mapVersion(rs);
                        Artwork a = byId.get(v.getArtworkId());
                        if (a != null) a.getVersions().add(v);
                    }
                }
            }
            return new ArrayList<>(byId.values());
        }
    }

    public Artwork get(int artworkId) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ep_artworks WHERE id = ?")) {
            ps.setInt(1, artworkId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapArtwork(rs) : null;
            }
        }
    }

    /** Event id of a version, or null. */
    public Integer eventOfVersion(int versionId) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "SELECT a.event_id FROM ep_artwork_versions v JOIN ep_artworks a ON a.id = v.artwork_id WHERE v.id = ?")) {
            ps.setInt(1, versionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    public ArtworkVersion getVersion(int versionId) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ep_artwork_versions WHERE id = ?")) {
            ps.setInt(1, versionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapVersion(rs) : null;
            }
        }
    }

    /**
     * Adds a new version in one transaction. If artworkId is null, the artwork (event, type, title)
     * is found or created. The artwork row is locked so two simultaneous uploads get distinct
     * version numbers. Returns the new version number.
     */
    public int addVersion(Integer artworkId, int eventId, String type, String title,
                          ArtworkVersion v, String user) throws SQLException {
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                LocalDateTime now = Fmt.nowIst();
                int aid;
                if (artworkId != null) {
                    aid = artworkId;
                } else {
                    // Find-or-create; LAST_INSERT_ID(id) returns the existing id on duplicate
                    String ins = "INSERT INTO ep_artworks (event_id, type, title, created_by, created_at) VALUES (?,?,?,?,?)"
                               + " ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)";
                    try (PreparedStatement ps = c.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, eventId);
                        ps.setString(2, type);
                        ps.setString(3, title);
                        ps.setString(4, user);
                        ps.setObject(5, now);
                        ps.executeUpdate();
                        try (ResultSet rs = ps.getGeneratedKeys()) {
                            rs.next();
                            aid = rs.getInt(1);
                        }
                    }
                }

                // Lock artwork row (also confirms it belongs to this event)
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT id FROM ep_artworks WHERE id = ? AND event_id = ? FOR UPDATE")) {
                    ps.setInt(1, aid);
                    ps.setInt(2, eventId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Artwork not found for this event");
                    }
                }

                // Numbers are never reused, even after a version is deleted
                int next;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COALESCE(MAX(version_no), 0) + 1 FROM ep_artwork_versions WHERE artwork_id = ?")) {
                    ps.setInt(1, aid);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        next = rs.getInt(1);
                    }
                }

                // Event with an approval flow: the new version waits at its first level; otherwise ready at once.
                Integer first = FlowDAO.firstLevel(c, eventId);
                v.setApprovalStatus(first == null ? "NOT_REQUIRED" : "PENDING");
                v.setCurrentLevel(first);

                String insV = "INSERT INTO ep_artwork_versions (artwork_id, version_no, original_name, stored_name,"
                            + " content_type, size_bytes, sha256, remarks, uploaded_by, uploaded_at, approval_status, current_level)"
                            + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
                try (PreparedStatement ps = c.prepareStatement(insV, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, aid);
                    ps.setInt(2, next);
                    ps.setString(3, v.getOriginalName());
                    ps.setString(4, v.getStoredName());
                    ps.setString(5, v.getContentType());
                    ps.setLong(6, v.getSizeBytes());
                    ps.setString(7, v.getSha256());
                    ps.setString(8, v.getRemarks());
                    ps.setString(9, user);
                    ps.setObject(10, now);
                    ps.setString(11, v.getApprovalStatus());
                    ps.setObject(12, first);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        v.setId(rs.getInt(1));
                    }
                }
                c.commit();
                v.setArtworkId(aid);
                v.setVersionNo(next);
                return next;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Soft delete; the previous version automatically becomes the latest. */
    public boolean softDeleteVersion(int versionId, String user) throws SQLException {
        String sql = "UPDATE ep_artwork_versions SET is_deleted = 1, deleted_by = ?, deleted_at = ?"
                   + " WHERE id = ? AND is_deleted = 0";
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user);
            ps.setObject(2, Fmt.nowIst());
            ps.setInt(3, versionId);
            return ps.executeUpdate() == 1;
        }
    }

    private static Artwork mapArtwork(ResultSet rs) throws SQLException {
        Artwork a = new Artwork();
        a.setId(rs.getInt("id"));
        a.setEventId(rs.getInt("event_id"));
        a.setType(rs.getString("type"));
        a.setTitle(rs.getString("title"));
        a.setCreatedBy(rs.getString("created_by"));
        return a;
    }

    private static ArtworkVersion mapVersion(ResultSet rs) throws SQLException {
        ArtworkVersion v = new ArtworkVersion();
        v.setId(rs.getInt("id"));
        v.setArtworkId(rs.getInt("artwork_id"));
        v.setVersionNo(rs.getInt("version_no"));
        v.setOriginalName(rs.getString("original_name"));
        v.setStoredName(rs.getString("stored_name"));
        v.setContentType(rs.getString("content_type"));
        v.setSizeBytes(rs.getLong("size_bytes"));
        v.setSha256(rs.getString("sha256"));
        v.setRemarks(rs.getString("remarks"));
        v.setUploadedBy(rs.getString("uploaded_by"));
        v.setUploadedAt(rs.getObject("uploaded_at", LocalDateTime.class));
        v.setDeleted(rs.getBoolean("is_deleted"));
        v.setDeletedBy(rs.getString("deleted_by"));
        v.setDeletedAt(rs.getObject("deleted_at", LocalDateTime.class));
        v.setApprovalStatus(rs.getString("approval_status"));
        int lvl = rs.getInt("current_level");
        v.setCurrentLevel(rs.wasNull() ? null : lvl);
        return v;
    }
}
