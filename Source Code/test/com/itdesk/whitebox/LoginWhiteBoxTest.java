package com.itdesk.whitebox;

import com.itdesk.data.InMemoryDataStore;
import com.itdesk.model.User;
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

/**
 * White-box tests for AuthService.login().
 * CFG: 13 nodes (12 + exit), 17 edges, V(G) = 17 - 13 + 2 = 6, so 6 independent paths.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class LoginWhiteBoxTest {
    private InMemoryDataStore store;
    private AuthService auth;
    private User emp;

    @Before
    public void setUp() {
        store = Fixtures.store();
        auth = new AuthService(store);
        emp = store.findUser("emp01").get();
    }

    @Test
    @TestCase(id = "WB-14", technique = "Path 1: 1-2-3-13", input = "user ID 'ghost' (not in store)", expected = "failure: Unknown user ID")
    public void wb14_unknownUser() {
        assertEquals("Unknown user ID", auth.login("ghost", "x").getMessage());
    }

    @Test
    @TestCase(id = "WB-15", technique = "Path 2: 1-2-4-5-13", input = "deactivated emp01", expected = "failure: deactivated")
    public void wb15_inactive() {
        emp.setActive(false);
        assertTrue(auth.login("emp01", Fixtures.PASSWORD).getMessage().contains("deactivated"));
    }

    @Test
    @TestCase(id = "WB-16", technique = "Path 3: 1-2-4-6-7-13", input = "locked emp01, correct password", expected = "failure: Account locked")
    public void wb16_locked() {
        emp.lock();
        assertTrue(auth.login("emp01", Fixtures.PASSWORD).getMessage().startsWith("Account locked"));
    }

    @Test
    @TestCase(id = "WB-17", technique = "Path 4: 1-2-4-6-8-9-11-13", input = "wrong password, first attempt", expected = "failure: 2 attempt(s) left")
    public void wb17_wrongPasswordFirstTime() {
        AuthService.LoginResult r = auth.login("emp01", "wrong");
        assertFalse(r.isSuccess());
        assertTrue(r.getMessage().contains("2 attempt(s) left"));
        assertEquals(1, emp.getFailedAttempts());
    }

    @Test
    @TestCase(id = "WB-18", technique = "Path 5: 1-2-4-6-8-9-10-13", input = "wrong password, third attempt", expected = "failure: account locked")
    public void wb18_wrongPasswordLocks() {
        emp.setFailedAttempts(2);
        AuthService.LoginResult r = auth.login("emp01", "wrong");
        assertTrue(r.getMessage().contains("locked"));
        assertTrue(emp.isLocked());
    }

    @Test
    @TestCase(id = "WB-19", technique = "Path 6: 1-2-4-6-8-12-13", input = "correct password after 1 failure", expected = "success, failure count reset to 0")
    public void wb19_success() {
        emp.setFailedAttempts(1);
        AuthService.LoginResult r = auth.login("emp01", Fixtures.PASSWORD);
        assertTrue(r.isSuccess());
        assertEquals(0, emp.getFailedAttempts());
    }
}
