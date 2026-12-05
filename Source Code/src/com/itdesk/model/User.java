package com.itdesk.model;

/**
 * Abstract base class for everyone who can log in.
 * Subclasses: Employee, Technician, ITManager.
 */
public abstract class User {
    private final String userId;
    private String name;
    private Department department;
    private String passwordHash;
    private String salt;
    private int failedAttempts;
    private boolean locked;
    private boolean active = true;

    protected User(String userId, String name, Department department) {
        this.userId = userId;
        this.name = name;
        this.department = department;
    }

    public abstract Role getRole();

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public String getPasswordHash() { return passwordHash; }
    public String getSalt() { return salt; }

    public void setCredentials(String passwordHash, String salt) {
        this.passwordHash = passwordHash;
        this.salt = salt;
    }

    public int getFailedAttempts() { return failedAttempts; }
    public void setFailedAttempts(int failedAttempts) { this.failedAttempts = failedAttempts; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    /** Records one failed login and returns the new number of consecutive failures. */
    public int recordFailedLogin() { return ++failedAttempts; }

    public void resetFailedLogins() { failedAttempts = 0; }

    public void lock() { locked = true; }

    public void unlock() {
        locked = false;
        failedAttempts = 0;
    }

    @Override
    public String toString() { return name + " (" + userId + ")"; }
}
