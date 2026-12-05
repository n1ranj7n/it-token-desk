package com.itdesk.model;

/** Problem categories a token can be raised under. Technicians are skilled in one or more. */
public enum Category {
    HARDWARE("Hardware"),
    SOFTWARE("Software / Application"),
    NETWORK("Network / Internet"),
    ACCOUNT_ACCESS("Account & Access"),
    EMAIL("Email"),
    PRINTER("Printer / Scanner"),
    OTHER("Other");

    private final String label;

    Category(String label) { this.label = label; }

    public String getLabel() { return label; }

    @Override
    public String toString() { return label; }
}
