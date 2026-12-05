package com.itdesk.model;

import java.time.LocalDateTime;

/** One line of a token's audit trail: who changed its status, when, and why. */
public class HistoryEntry {
    private final String tokenNo;
    private final LocalDateTime timestamp;
    private final String actorId;
    private final TokenStatus fromStatus;
    private final TokenStatus toStatus;
    private final String remark;

    public HistoryEntry(String tokenNo, LocalDateTime timestamp, String actorId,
                        TokenStatus fromStatus, TokenStatus toStatus, String remark) {
        this.tokenNo = tokenNo;
        this.timestamp = timestamp;
        this.actorId = actorId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.remark = remark;
    }

    public String getTokenNo() { return tokenNo; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getActorId() { return actorId; }
    public TokenStatus getFromStatus() { return fromStatus; }
    public TokenStatus getToStatus() { return toStatus; }
    public String getRemark() { return remark; }
}
