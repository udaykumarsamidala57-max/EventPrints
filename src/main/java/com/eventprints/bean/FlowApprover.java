package com.eventprints.bean;

/** An approver at one level of an event's approval flow. */
public class FlowApprover {
    private int id;
    private int eventId;
    private int levelNo;
    private String username;
    private String displayName;
    private String userType;   // ADMIN or STAFF

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }
    public int getLevelNo() { return levelNo; }
    public void setLevelNo(int levelNo) { this.levelNo = levelNo; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getUserType() { return userType; }
    public void setUserType(String userType) { this.userType = userType; }
    public String getUserTypeLabel() { return "STAFF".equals(userType) ? "PHRMS staff" : "Admin"; }
}
