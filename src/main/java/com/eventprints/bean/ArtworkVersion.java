package com.eventprints.bean;

import com.eventprints.util.Fmt;

import java.time.LocalDateTime;

public class ArtworkVersion {
    private int id;
    private int artworkId;
    private int versionNo;
    private String originalName;
    private String storedName;
    private String contentType;
    private long sizeBytes;
    private String sha256;
    private String remarks;
    private String uploadedBy;
    private LocalDateTime uploadedAt;
    private boolean deleted;
    private String deletedBy;
    private LocalDateTime deletedAt;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getArtworkId() { return artworkId; }
    public void setArtworkId(int artworkId) { this.artworkId = artworkId; }
    public int getVersionNo() { return versionNo; }
    public void setVersionNo(int versionNo) { this.versionNo = versionNo; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public String getDeletedBy() { return deletedBy; }
    public void setDeletedBy(String deletedBy) { this.deletedBy = deletedBy; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }

    public String getUploadedAtDisplay() { return Fmt.dateTime(uploadedAt); }
    public String getDeletedAtDisplay() { return Fmt.dateTime(deletedAt); }
    public String getSizeDisplay() { return Fmt.size(sizeBytes); }

    /** Only PNG/JPEG are shown as thumbnails; PDFs open in a new tab. */
    public boolean isImage() {
        return "image/png".equals(contentType) || "image/jpeg".equals(contentType);
    }

    public boolean isPreviewable() {
        return isImage() || "application/pdf".equals(contentType);
    }
}
