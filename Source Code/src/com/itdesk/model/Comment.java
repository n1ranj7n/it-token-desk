package com.itdesk.model;

import java.time.LocalDateTime;

/** A note added to a token by the employee, technician or manager. */
public class Comment {
    private final String tokenNo;
    private final String authorId;
    private final String text;
    private final LocalDateTime timestamp;

    public Comment(String tokenNo, String authorId, String text, LocalDateTime timestamp) {
        this.tokenNo = tokenNo;
        this.authorId = authorId;
        this.text = text;
        this.timestamp = timestamp;
    }

    public String getTokenNo() { return tokenNo; }
    public String getAuthorId() { return authorId; }
    public String getText() { return text; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
