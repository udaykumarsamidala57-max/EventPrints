package com.eventprints.bean;

import com.eventprints.util.Fmt;

import java.time.LocalDateTime;

/** A version waiting for the signed-in user's approval. */
public class PendingItem {
    private int versionId, versionNo, level, eventId, artworkId;
    private String eventName, title, type, originalName, contentType, remarks, uploadedBy;
    private long sizeBytes;
    private LocalDateTime uploadedAt;
    private int levelsTotal, levelsDone;
    public int getLevelsTotal() { return levelsTotal; }
    public void setLevelsTotal(int v) { levelsTotal = v; }
    public int getLevelsDone() { return levelsDone; }
    public void setLevelsDone(int v) { levelsDone = v; }
    public String getPendingFileName() { return "PENDING - " + originalName; }

    public int getVersionId() { return versionId; }
    public void setVersionId(int v) { versionId = v; }
    public int getVersionNo() { return versionNo; }
    public void setVersionNo(int v) { versionNo = v; }
    public int getLevel() { return level; }
    public void setLevel(int v) { level = v; }
    public int getEventId() { return eventId; }
    public void setEventId(int v) { eventId = v; }
    public int getArtworkId() { return artworkId; }
    public void setArtworkId(int v) { artworkId = v; }
    public String getEventName() { return eventName; }
    public void setEventName(String v) { eventName = v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { title = v; }
    public String getType() { return type; }
    public void setType(String v) { type = v; }
    public String getTypeLabel() { return type == null ? "" : type.charAt(0) + type.substring(1).toLowerCase(); }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String v) { originalName = v; }
    public String getContentType() { return contentType; }
    public void setContentType(String v) { contentType = v; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String v) { remarks = v; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String v) { uploadedBy = v; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long v) { sizeBytes = v; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime v) { uploadedAt = v; }
    public String getUploadedAtDisplay() { return Fmt.dateTime(uploadedAt); }
    public String getSizeDisplay() { return Fmt.size(sizeBytes); }
    public boolean isImage() { return "image/png".equals(contentType) || "image/jpeg".equals(contentType); }
    public boolean isPreviewable() { return isImage() || "application/pdf".equals(contentType); }
}
