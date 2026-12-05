package com.itdesk.model;

/** A staff member of any department who raises tokens. */
public class Employee extends User {
    public Employee(String userId, String name, Department department) {
        super(userId, name, department);
    }

    @Override
    public Role getRole() { return Role.EMPLOYEE; }
}
