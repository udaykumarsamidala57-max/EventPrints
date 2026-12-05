package com.eventprints.dao;

import com.eventprints.bean.Event;
import com.eventprints.util.DB;
import com.eventprints.util.Fmt;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class EventDAO {

    private static final String COUNTS =
            " (SELECT COUNT(*) FROM ep_artworks a WHERE a.event_id = e.id AND a.type = 'POSTER') AS posters," +
            " (SELECT COUNT(*) FROM ep_artworks a WHERE a.event_id = e.id AND a.type = 'CERTIFICATE') AS certs," +
            " (SELECT COUNT(*) FROM ep_artworks a WHERE a.event_id = e.id AND a.type NOT IN ('POSTER','CERTIFICATE')) AS others ";

    /** @param status ACTIVE, ARCHIVED or null for all */
    public List<Event> list(String search, String status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT e.*," + COUNTS + "FROM ep_events e WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (search != null) {
            sql.append(" AND (e.name LIKE ? OR e.venue LIKE ?)");
            String like = "%" + escapeLike(search) + "%";
            args.add(like);
            args.add(like);
        }
        if (status != null) {
            sql.append(" AND e.status = ?");
            args.add(status);
        }
        sql.append(" ORDER BY e.event_date IS NULL, e.event_date DESC, e.id DESC LIMIT 500");

        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) ps.setObject(i + 1, args.get(i));
            List<Event> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Event e = map(rs);
                    e.setPosterCount(rs.getInt("posters"));
                    e.setCertificateCount(rs.getInt("certs"));
                    e.setOtherCount(rs.getInt("others"));
                    out.add(e);
                }
            }
            return out;
        }
    }

    public Event get(int id) throws SQLException {
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ep_events WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int insert(Event e, String user) throws SQLException {
        String sql = "INSERT INTO ep_events (name, event_date, venue, description, status, created_by, created_at)"
                   + " VALUES (?,?,?,?, 'ACTIVE', ?, ?)";
        try (Connection c = DB.get();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, e.getName());
            ps.setObject(2, e.getEventDate());
            ps.setString(3, e.getVenue());
            ps.setString(4, e.getDescription());
            ps.setString(5, user);
            ps.setObject(6, Fmt.nowIst());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public boolean update(Event e, String user) throws SQLException {
        String sql = "UPDATE ep_events SET name=?, event_date=?, venue=?, description=?, updated_by=?, updated_at=? WHERE id=?";
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, e.getName());
            ps.setObject(2, e.getEventDate());
            ps.setString(3, e.getVenue());
            ps.setString(4, e.getDescription());
            ps.setString(5, user);
            ps.setObject(6, Fmt.nowIst());
            ps.setInt(7, e.getId());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean setStatus(int id, String status, String user) throws SQLException {
        String sql = "UPDATE ep_events SET status=?, updated_by=?, updated_at=? WHERE id=?";
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, user);
            ps.setObject(3, Fmt.nowIst());
            ps.setInt(4, id);
            return ps.executeUpdate() == 1;
        }
    }

    private static Event map(ResultSet rs) throws SQLException {
        Event e = new Event();
        e.setId(rs.getInt("id"));
        e.setName(rs.getString("name"));
        e.setEventDate(rs.getObject("event_date", LocalDate.class));
        e.setVenue(rs.getString("venue"));
        e.setDescription(rs.getString("description"));
        e.setStatus(rs.getString("status"));
        e.setCreatedBy(rs.getString("created_by"));
        e.setCreatedAt(rs.getObject("created_at", java.time.LocalDateTime.class));
        return e;
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
