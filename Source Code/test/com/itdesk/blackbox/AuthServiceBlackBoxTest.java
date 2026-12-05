package com.itdesk.blackbox;

import com.itdesk.data.InMemoryDataStore;
import com.itdesk.service.AuthService;
import com.itdesk.support.Fixtures;
import com.itdesk.support.TestCase;
import org.junit.Before;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Black-box tests of login: valid and invalid credentials, and the 3-attempt lockout boundary. */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class AuthServiceBlackBoxTest {
    private InMemoryDataStore store;
    private AuthService auth;

    @Before
    public void setUp() {
        store = Fixtures.store();
        auth = new AuthService(store);
    }

    @Test
    @TestCase(id = "BB-38", technique = "Equivalence class (valid)", input = "emp01 / correct password", expected = "Login succeeds")
    public void bb38_validLogin() {
        assertTrue(auth.login("emp01", Fixtures.PASSWORD).isSuccess());
    }

    @Test
    @TestCase(id = "BB-39", technique = "Equivalence class (case of user ID)", input = "EMP01 / correct password", expected = "Login succeeds (IDs are case-insensitive)")
    public void bb39_userIdCaseInsensitive() {
        assertTrue(auth.login("EMP01", Fixtures.PASSWORD).isSuccess());
    }

    @Test
    @TestCase(id = "BB-40", technique = "Equivalence class (invalid user)", input = "nobody / any password", expected = "Rejected: unknown user")
    public void bb40_unknownUser() {
        assertFalse(auth.login("nobody", "x").isSuccess());
    }

    @Test
    @TestCase(id = "BB-41", technique = "Boundary value (attempts max-1)", input = "2 wrong passwords, then the correct one", expected = "Not locked, 3rd login succeeds")
    public void bb41_twoFailuresDoNotLock() {
        auth.login("emp01", "wrong");
        auth.login("emp01", "wrong");
        assertFalse(store.findUser("emp01").get().isLocked());
        assertTrue(auth.login("emp01", Fixtures.PASSWORD).isSuccess());
        assertEquals(0, store.findUser("emp01").get().getFailedAttempts());
    }

    @Test
    @TestCase(id = "BB-42", technique = "Boundary value (attempts max)", input = "3 wrong passwords, then the correct one", expected = "Locked, correct password rejected")
    public void bb42_threeFailuresLock() {
        auth.login("emp01", "wrong");
        auth.login("emp01", "wrong");
        AuthService.LoginResult third = auth.login("emp01", "wrong");
        assertTrue(third.getMessage().contains("locked"));
        assertTrue(store.findUser("emp01").get().isLocked());
        assertFalse(auth.login("emp01", Fixtures.PASSWORD).isSuccess());
    }

    @Test
    @TestCase(id = "BB-43", technique = "Equivalence class (deactivated account)", input = "deactivated user / correct password", expected = "Rejected: deactivated")
    public void bb43_deactivatedRejected() {
        store.findUser("emp02").get().setActive(false);
        assertFalse(auth.login("emp02", Fixtures.PASSWORD).isSuccess());
    }
}
