package com.itdesk.service;

import com.itdesk.data.DataStore;
import com.itdesk.logic.PasswordHasher;
import com.itdesk.logic.ValidationException;
import com.itdesk.model.Category;
import com.itdesk.model.Department;
import com.itdesk.model.Employee;
import com.itdesk.model.ITManager;
import com.itdesk.model.Role;
import com.itdesk.model.Technician;
import com.itdesk.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** DFD process 7.0 Manage Users: create accounts, unlock, activate and deactivate. */
public class UserService {
    public static final int PASSWORD_MIN = 6;
    private static final Pattern USER_ID = Pattern.compile("[a-z][a-z0-9]{2,14}");

    private final DataStore store;

    public UserService(DataStore store) {
        this.store = store;
    }

    public User createUser(Role role, String userId, String name, Department department,
                           String password, Set<Category> skills) {
        List<String> errors = new ArrayList<>();
        String id = userId == null ? "" : userId.trim().toLowerCase();
        if (!USER_ID.matcher(id).matches()) {
            errors.add("User ID must be 3-15 letters/digits and start with a letter");
        } else if (store.findUser(id).isPresent()) {
            errors.add("User ID '" + id + "' already exists");
        }
        if (name == null || name.trim().length() < 2) {
            errors.add("Enter the full name");
        }
        if (password == null || password.length() < PASSWORD_MIN) {
            errors.add("Password must be at least " + PASSWORD_MIN + " characters");
        }
        if (role == Role.TECHNICIAN && (skills == null || skills.isEmpty())) {
            errors.add("A technician needs at least one skill category");
        }
        if (role == Role.EMPLOYEE && department == null) {
            errors.add("Select a department");
        }
        if (role == null || role == Role.SYSTEM) {
            errors.add("Select a valid role");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        User user;
        if (role == Role.TECHNICIAN) {
            user = new Technician(id, name.trim(), skills);
        } else if (role == Role.IT_MANAGER) {
            user = new ITManager(id, name.trim());
        } else {
            user = new Employee(id, name.trim(), department);
        }
        String salt = PasswordHasher.newSalt();
        user.setCredentials(PasswordHasher.hash(password, salt), salt);
        store.saveUser(user);
        return user;
    }

    public void unlock(String userId) {
        User u = require(userId);
        u.unlock();
        store.saveUser(u);
    }

    public void setActive(String userId, boolean active, User actingManager) {
        User u = require(userId);
        if (u.getUserId().equals(actingManager.getUserId()) && !active) {
            throw new ValidationException("You cannot deactivate your own account");
        }
        u.setActive(active);
        store.saveUser(u);
    }

    public List<User> allUsers() { return store.getUsers(); }

    private User require(String userId) {
        return store.findUser(userId).orElseThrow(() -> new ValidationException("No such user: " + userId));
    }
}
