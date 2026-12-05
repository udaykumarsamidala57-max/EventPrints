package com.eventprints.dao;

import com.eventprints.bean.DirectoryUser;
import com.eventprints.util.DB;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * READ ONLY list of Office Central logins from the Office Central login database (inventory.users on the same MySQL
 * server): admin users and PHRMS staff logins (role "Staff"). Switched-off logins are left out.
 */
public class UserDirectoryDAO {

    private static String db() {
        String v = System.getenv("DB_NAME_INVENTORY");
        v = v == null || v.isBlank() ? "inventory" : v.trim();
        if (!v.matches("[A-Za-z0-9_]{1,64}")) throw new IllegalStateException("Invalid DB_NAME_INVENTORY");
        return v;
    }

    public List<DirectoryUser> all() throws SQLException {
        String db = db();
        try (Connection c = DB.get()) {
            boolean active = hasColumn(c, db, "is_active");
            String sql = "SELECT username, employee_name, role FROM `" + db + "`.users"
                    + (active ? " WHERE is_active = 1" : "") + " ORDER BY COALESCE(NULLIF(TRIM(employee_name), ''), username)";
            List<DirectoryUser> out = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
            return out;
        }
    }

    /** One active login by exact username, or null. */
    public DirectoryUser find(String username) throws SQLException {
        if (username == null || username.isBlank()) return null;
        String db = db();
        try (Connection c = DB.get()) {
            boolean active = hasColumn(c, db, "is_active");
            try (PreparedStatement ps = c.prepareStatement("SELECT username, employee_name, role FROM `" + db
                    + "`.users WHERE username = ?" + (active ? " AND is_active = 1" : ""))) {
                ps.setString(1, username.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? map(rs) : null;
                }
            }
        }
    }

    private static DirectoryUser map(ResultSet rs) throws SQLException {
        String u = rs.getString(1), n = rs.getString(2), r = rs.getString(3);
        String type = r != null && "staff".equals(r.trim().toLowerCase(Locale.ROOT)) ? "STAFF" : "ADMIN";
        return new DirectoryUser(u, n == null || n.isBlank() ? u : n.trim(), type);
    }

    private static boolean hasColumn(Connection c, String db, String col) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'users' AND COLUMN_NAME = ?")) {
            ps.setString(1, db);
            ps.setString(2, col);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }
}
