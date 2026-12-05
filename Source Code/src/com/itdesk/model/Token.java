package com.itdesk.model;

import java.time.LocalDateTime;

/** A support request ("token") raised by an employee and worked on by the IT team. */
public class Token {
    private final String tokenNo;
    private final String title;
    private final String description;
    private final Category category;
    private final Department department;
    private final String raisedBy;
    private final int impact;
    private final int urgency;
    private final LocalDateTime createdAt;

    private Priority priority;
    private TokenStatus status = TokenStatus.NEW;
    private String assignedTo;
    private LocalDateTime slaDeadline;
    private LocalDateTime resolvedAt;
    private LocalDateTime closedAt;
    private boolean escalated;
    private String resolutionNote;
    private String holdReason;
    private int rating;
    private int reopenCount;

    public Token(String tokenNo, String title, String description, Category category,
                 Department department, String raisedBy, int impact, int urgency,
                 LocalDateTime createdAt) {
        this.tokenNo = tokenNo;
        this.title = title;
        this.description = description;
        this.category = category;
        this.department = department;
        this.raisedBy = raisedBy;
        this.impact = impact;
        this.urgency = urgency;
        this.createdAt = createdAt;
    }

    public String getTokenNo() { return tokenNo; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public Department getDepartment() { return department; }
    public String getRaisedBy() { return raisedBy; }
    public int getImpact() { return impact; }
    public int getUrgency() { return urgency; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public TokenStatus getStatus() { return status; }
    public void setStatus(TokenStatus status) { this.status = status; }
    public String getAssignedTo() { return assignedTo; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
    public LocalDateTime getSlaDeadline() { return slaDeadline; }
    public void setSlaDeadline(LocalDateTime slaDeadline) { this.slaDeadline = slaDeadline; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    public boolean isEscalated() { return escalated; }
    public void setEscalated(boolean escalated) { this.escalated = escalated; }
    public String getResolutionNote() { return resolutionNote; }
    public void setResolutionNote(String resolutionNote) { this.resolutionNote = resolutionNote; }
    public String getHoldReason() { return holdReason; }
    public void setHoldReason(String holdReason) { this.holdReason = holdReason; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public int getReopenCount() { return reopenCount; }
    public void setReopenCount(int reopenCount) { this.reopenCount = reopenCount; }

    /** True if the SLA clock is running and the deadline has passed. */
    public boolean isOverdue(LocalDateTime now) {
        return status.isSlaClockRunning() && slaDeadline != null && now.isAfter(slaDeadline);
    }

    /** True if the token was resolved on or before its SLA deadline. */
    public boolean wasResolvedWithinSla() {
        return resolvedAt != null && slaDeadline != null && !resolvedAt.isAfter(slaDeadline);
    }

    @Override
    public String toString() { return tokenNo + " - " + title; }
}
