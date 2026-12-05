package com.eventprints.bean;

/** An Office Central login (admin user or PHRMS staff login) that can be added to an approval flow. */
public record DirectoryUser(String username, String name, String type) {
    public String getUsername() { return username; }
    public String getName() { return name; }
    public String getType() { return type; }
    public String getTypeLabel() { return "STAFF".equals(type) ? "PHRMS staff" : "Admin"; }
}
