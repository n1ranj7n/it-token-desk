package com.itdesk.service;

import com.itdesk.data.DataStore;
import com.itdesk.logic.PasswordHasher;
import com.itdesk.model.User;

/**
 * DFD process 1.0 Authenticate User.
 * Checks the user ID and password, counts consecutive failures and locks the account
 * after MAX_FAILED_ATTEMPTS wrong passwords.
 */
public class AuthService {
    public static final int MAX_FAILED_ATTEMPTS = 3;

    private final DataStore store;

    public AuthService(DataStore store) {
        this.store = store;
    }

    /** White-box test target (see the CFG in the documentation). */
    public LoginResult login(String userId, String password) {
        User user = store.findUser(userId).orElse(null);                         // node 1
        if (user == null) {                                                      // node 2
            return LoginResult.failure("Unknown user ID");                       // node 3
        }
        if (!user.isActive()) {                                                  // node 4
            return LoginResult.failure("This account has been deactivated");     // node 5
        }
        if (user.isLocked()) {                                                   // node 6
            return LoginResult.failure("Account locked. Contact the IT Manager"); // node 7
        }
        String hash = PasswordHasher.hash(password == null ? "" : password, user.getSalt());
        if (!hash.equals(user.getPasswordHash())) {                              // node 8
            int attempts = user.recordFailedLogin();                             // node 9
            if (attempts >= MAX_FAILED_ATTEMPTS) {                               // node 9
                user.lock();                                                     // node 10
                store.saveUser(user);
                return LoginResult.failure("Account locked after " + MAX_FAILED_ATTEMPTS
                        + " wrong passwords. Contact the IT Manager");
            }
            store.saveUser(user);                                                // node 11
            int left = MAX_FAILED_ATTEMPTS - attempts;
            return LoginResult.failure("Incorrect password. " + left + " attempt(s) left");
        }
        user.resetFailedLogins();                                                // node 12
        store.saveUser(user);
        return LoginResult.success(user);
    }

    /** Outcome of a login attempt. */
    public static final class LoginResult {
        private final boolean success;
        private final User user;
        private final String message;

        private LoginResult(boolean success, User user, String message) {
            this.success = success;
            this.user = user;
            this.message = message;
        }

        static LoginResult success(User user) { return new LoginResult(true, user, "Welcome " + user.getName()); }

        static LoginResult failure(String message) { return new LoginResult(false, null, message); }

        public boolean isSuccess() { return success; }

        public User getUser() { return user; }

        public String getMessage() { return message; }
    }
}
