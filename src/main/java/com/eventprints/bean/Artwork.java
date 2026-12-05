package com.eventprints.bean;

import java.util.ArrayList;
import java.util.List;

/** A poster/certificate/etc. of an event. Holds all versions; latest = ready to print. */
public class Artwork {
    private int id;
    private int eventId;
    private String type;
    private String title;
    private String createdBy;
    private List<ArtworkVersion> versions = new ArrayList<>();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public List<ArtworkVersion> getVersions() { return versions; }
    public void setVersions(List<ArtworkVersion> versions) { this.versions = versions; }

    /** Ready to Print: the newest approved (or no-approval-needed) version that is not removed, or null. */
    public ArtworkVersion getLatest() {
        for (ArtworkVersion v : versions) {
            if (v.isPrintable()) return v;
        }
        return null;
    }

    /** Newest upload still waiting for approval, if it is newer than the print version. */
    public ArtworkVersion getPendingNewer() {
        for (ArtworkVersion v : versions) {
            if (v.isPrintable()) return null;
            if (v.isPending()) return v;
        }
        return null;
    }

    public String getTypeLabel() {
        if (type == null) return "";
        return type.charAt(0) + type.substring(1).toLowerCase();
    }
}
