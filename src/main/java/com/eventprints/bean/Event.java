package com.eventprints.bean;

import com.eventprints.util.Fmt;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Event {
    private int id;
    private String name;
    private LocalDate eventDate;
    private String venue;
    private String description;
    private String status;
    private String createdBy;
    private LocalDateTime createdAt;
    private int posterCount;
    private int certificateCount;
    private int otherCount;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public int getPosterCount() { return posterCount; }
    public void setPosterCount(int posterCount) { this.posterCount = posterCount; }
    public int getCertificateCount() { return certificateCount; }
    public void setCertificateCount(int certificateCount) { this.certificateCount = certificateCount; }
    public int getOtherCount() { return otherCount; }
    public void setOtherCount(int otherCount) { this.otherCount = otherCount; }

    public String getEventDateDisplay() { return Fmt.date(eventDate); }
    /** yyyy-MM-dd for the HTML date input. */
    public String getEventDateIso() { return eventDate == null ? "" : eventDate.toString(); }
}
