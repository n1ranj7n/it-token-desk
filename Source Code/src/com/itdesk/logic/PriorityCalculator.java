package com.itdesk.logic;

import com.itdesk.model.Priority;

import java.time.LocalDateTime;

/**
 * Computes a token's priority and its SLA deadline.
 *
 * Priority score = impact x urgency, where impact and urgency are each 1 (Low), 2 (Medium) or 3 (High).
 *   score 9      -> P1 Critical (SLA 4 h)
 *   score 6      -> P2 High     (SLA 8 h)
 *   score 3 or 4 -> P3 Medium   (SLA 24 h)
 *   score 1 or 2 -> P4 Low      (SLA 48 h)
 *
 * Cohesion: functional (every method serves one job, priority/SLA calculation).
 * Coupling: data coupling only (takes and returns elementary values).
 */
public final class PriorityCalculator {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 3;

    private PriorityCalculator() { }

    public static Priority computePriority(int impact, int urgency) {
        if (impact < MIN_LEVEL || impact > MAX_LEVEL || urgency < MIN_LEVEL || urgency > MAX_LEVEL) {
            throw new IllegalArgumentException("Impact and urgency must each be between 1 and 3");
        }
        int score = impact * urgency;
        if (score >= 9) {
            return Priority.P1;
        }
        if (score >= 6) {
            return Priority.P2;
        }
        if (score >= 3) {
            return Priority.P3;
        }
        return Priority.P4;
    }

    public static LocalDateTime computeSlaDeadline(LocalDateTime createdAt, Priority priority) {
        if (createdAt == null || priority == null) {
            throw new IllegalArgumentException("Creation time and priority are required");
        }
        return createdAt.plusHours(priority.getSlaHours());
    }

    /** Raises a priority by one level when a token is escalated. P1 stays P1. */
    public static Priority escalatePriority(Priority priority) {
        switch (priority) {
            case P4: return Priority.P3;
            case P3: return Priority.P2;
            default: return Priority.P1;
        }
    }
}
