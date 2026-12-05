package com.itdesk.model;

/** Departments of the (fictional) company Vertex Solutions Pvt. Ltd. */
public enum Department {
    HR("Human Resources"),
    SALES("Sales"),
    FINANCE("Finance"),
    OPERATIONS("Operations"),
    MARKETING("Marketing"),
    IT("Information Technology");

    private final String label;

    Department(String label) { this.label = label; }

    public String getLabel() { return label; }

    @Override
    public String toString() { return label; }
}
