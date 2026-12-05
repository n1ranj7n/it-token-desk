package com.itdesk.model;

/** The kinds of actor that can act on a token. SYSTEM is used for automatic actions. */
public enum Role {
    EMPLOYEE("Employee"),
    TECHNICIAN("IT Technician"),
    IT_MANAGER("IT Manager"),
    SYSTEM("System");

    private final String label;

    Role(String label) { this.label = label; }

    public String getLabel() { return label; }

    @Override
    public String toString() { return label; }
}
