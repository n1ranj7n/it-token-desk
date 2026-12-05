package com.itdesk.model;

/** States in the life of a token (see the state chart diagram in the documentation). */
public enum TokenStatus {
    NEW("New"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    ON_HOLD("On Hold"),
    RESOLVED("Resolved"),
    REOPENED("Reopened"),
    CLOSED("Closed"),
    CANCELLED("Cancelled");

    private final String label;

    TokenStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Final states: nothing more can happen to the token. */
    public boolean isFinal() { return this == CLOSED || this == CANCELLED; }

    /** States in which the token occupies a technician (counts towards workload). */
    public boolean isActiveWork() {
        return this == ASSIGNED || this == IN_PROGRESS || this == ON_HOLD || this == REOPENED;
    }

    /** States in which SLA breaches are checked. ON_HOLD suspends the check (waiting on someone else). */
    public boolean isSlaClockRunning() {
        return this == NEW || this == ASSIGNED || this == IN_PROGRESS || this == REOPENED;
    }

    @Override
    public String toString() { return label; }
}
