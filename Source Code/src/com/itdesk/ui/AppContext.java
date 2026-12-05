package com.itdesk.ui;

import com.itdesk.data.DataStore;
import com.itdesk.service.AuthService;
import com.itdesk.service.TokenService;
import com.itdesk.service.UserService;

import java.time.Clock;

/** Holds the services shared by all screens. */
public class AppContext {
    public final DataStore store;
    public final AuthService auth;
    public final TokenService tokens;
    public final UserService users;

    public AppContext(DataStore store, Clock clock) {
        this.store = store;
        this.auth = new AuthService(store);
        this.tokens = new TokenService(store, clock);
        this.users = new UserService(store);
    }
}
