package com.itdesk.model;

/**
 * Token priority. Each level carries its SLA (service level agreement) resolution time in hours.
 * Rank 1 is the most urgent.
 */
public enum Priority {
    P1("Critical", 1, 4),
    P2("High", 2, 8),
    P3("Medium", 3, 24),
    P4("Low", 4, 48);

    private final String label;
    private final int rank;
    private final int slaHours;

    Priority(String label, int rank, int slaHours) {
        this.label = label;
        this.rank = rank;
        this.slaHours = slaHours;
    }

    public String getLabel() { return label; }

    public int getRank() { return rank; }

    public int getSlaHours() { return slaHours; }

    /** True if this priority is more urgent than the other one. */
    public boolean isHigherThan(Priority other) { return this.rank < other.rank; }

    @Override
    public String toString() { return name() + " - " + label; }
}
