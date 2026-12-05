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
    private String approvalStatus = "NOT_REQUIRED";   // NOT_REQUIRED, PENDING, APPROVED, REJECTED
    private Integer currentLevel;
    private java.util.List<Approval> approvals = new java.util.ArrayList<>();
    /** Set for the signed-in user: may approve/reject this version now. */
    private boolean myTurn;
    /** Global user: may approve all remaining levels at once. */
    private boolean canBypass;
    private int levelsTotal;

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

    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }
    public Integer getCurrentLevel() { return currentLevel; }
    public void setCurrentLevel(Integer currentLevel) { this.currentLevel = currentLevel; }
    public java.util.List<Approval> getApprovals() { return approvals; }
    public void setApprovals(java.util.List<Approval> approvals) { this.approvals = approvals; }
    public boolean isCanBypass() { return canBypass; }
    public void setCanBypass(boolean canBypass) { this.canBypass = canBypass; }
    public int getLevelsTotal() { return levelsTotal; }
    public void setLevelsTotal(int levelsTotal) { this.levelsTotal = levelsTotal; }
    /** Levels approved so far (all of them once approved). */
    public int getLevelsDone() {
        if ("APPROVED".equals(approvalStatus)) return levelsTotal;
        java.util.Set<Integer> done = new java.util.HashSet<>();
        for (Approval a : approvals) if ("APPROVED".equals(a.getAction())) done.add(a.getLevelNo());
        return Math.min(done.size(), levelsTotal);
    }
    /** File name with the approval state in front, e.g. "PENDING - poster.pdf". */
    public String getStatusFileName() {
        String p = statusPrefix();
        return p == null ? originalName : p + " - " + originalName;
    }
    public String statusPrefix() {
        if (deleted) return "REMOVED";
        return switch (approvalStatus == null ? "" : approvalStatus) {
            case "PENDING" -> "PENDING";
            case "APPROVED" -> "APPROVED";
            case "REJECTED" -> "REJECTED";
            default -> null;
        };
    }
    public boolean isMyTurn() { return myTurn; }
    public void setMyTurn(boolean myTurn) { this.myTurn = myTurn; }

    /** Approved, or uploaded when the event had no approval flow. */
    public boolean isPrintable() {
        return !deleted && ("APPROVED".equals(approvalStatus) || "NOT_REQUIRED".equals(approvalStatus));
    }
    public boolean isPending() { return !deleted && "PENDING".equals(approvalStatus); }
    public boolean isRejected() { return "REJECTED".equals(approvalStatus); }

    public String getStatusLabel() {
        if (deleted) return "Removed";
        return switch (approvalStatus == null ? "" : approvalStatus) {
            case "PENDING" -> "Pending L" + currentLevel + (levelsTotal > 0 ? " (" + getLevelsDone() + " of " + levelsTotal + " approved)" : "");
            case "APPROVED" -> levelsTotal > 0 ? "Approved (" + levelsTotal + " of " + levelsTotal + ")" : "Approved";
            case "REJECTED" -> "Rejected";
            default -> "No approval needed";
        };
    }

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
