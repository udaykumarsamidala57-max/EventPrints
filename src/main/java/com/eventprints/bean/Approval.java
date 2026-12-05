package com.eventprints.bean;

import com.eventprints.util.Fmt;

import java.time.LocalDateTime;

/** One approve / reject action on a version. */
public class Approval {
    private int versionId;
    private int levelNo;
    private String action;
    private String username;
    private String displayName;
    private String remarks;
    private LocalDateTime actedAt;
    private boolean bypass;

    public boolean isBypass() { return bypass; }
    public void setBypass(boolean bypass) { this.bypass = bypass; }

    public int getVersionId() { return versionId; }
    public void setVersionId(int versionId) { this.versionId = versionId; }
    public int getLevelNo() { return levelNo; }
    public void setLevelNo(int levelNo) { this.levelNo = levelNo; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public LocalDateTime getActedAt() { return actedAt; }
    public void setActedAt(LocalDateTime actedAt) { this.actedAt = actedAt; }
    public String getActedAtDisplay() { return Fmt.dateTime(actedAt); }
}
