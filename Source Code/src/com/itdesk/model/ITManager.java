package com.itdesk.model;

/** Head of the IT helpdesk: assigns tokens, monitors SLAs, views reports and manages users. */
public class ITManager extends User {
    public ITManager(String userId, String name) {
        super(userId, name, Department.IT);
    }

    @Override
    public Role getRole() { return Role.IT_MANAGER; }
}
