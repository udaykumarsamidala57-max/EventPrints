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

    /** Latest non-deleted version (versions are sorted newest first), or null. */
    public ArtworkVersion getLatest() {
        for (ArtworkVersion v : versions) {
            if (!v.isDeleted()) return v;
        }
        return null;
    }

    public String getTypeLabel() {
        if (type == null) return "";
        return type.charAt(0) + type.substring(1).toLowerCase();
    }
}
