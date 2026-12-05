package com.itdesk.whitebox;

import com.itdesk.data.InMemoryDataStore;
import com.itdesk.logic.MutableClock;
import com.itdesk.logic.ValidationException;
import com.itdesk.model.Category;
import com.itdesk.model.Priority;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.model.User;
import com.itdesk.service.TokenService;
import com.itdesk.support.Fixtures;
import com.itdesk.support.TestCase;
import org.junit.Before;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Unit tests of TokenService covering the branches of its methods that connect the modules:
 * auto-assignment, ownership checks, illegal transitions and the full life cycle.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class TokenServiceFlowTest {
    private InMemoryDataStore store;
    private MutableClock clock;
    private TokenService svc;
    private User emp1;
    private User emp2;
    private User mgr;

    @Before
    public void setUp() {
        store = Fixtures.store();
        clock = Fixtures.clock();
        svc = new TokenService(store, clock);
        emp1 = store.findUser("emp01").get();
        emp2 = store.findUser("emp02").get();
        mgr = store.findUser("mgr01").get();
    }

    @Test
    @TestCase(id = "UT-01", technique = "Branch: raiseToken() valid input", input = "emp01 raises NETWORK token, impact 3, urgency 3",
            expected = "TKN-2026-0001, P1, deadline +4 h, auto-assigned to tech01")
    public void ut01_raiseAndAutoAssign() {
        Token t = svc.raiseToken(emp1, "VPN down for team", "VPN fails for the whole HR team.", Category.NETWORK, 3, 3);
        assertEquals("TKN-2026-0001", t.getTokenNo());
        assertEquals(Priority.P1, t.getPriority());
        assertEquals(Fixtures.T0.plusHours(4), t.getSlaDeadline());
        assertEquals(TokenStatus.ASSIGNED, t.getStatus());
        assertEquals("tech01", t.getAssignedTo());
    }

    @Test
    @TestCase(id = "UT-02", technique = "Branch: raiseToken() invalid input", input = "title 'Hi', description 'short'",
            expected = "ValidationException, nothing stored")
    public void ut02_invalidNotStored() {
        try {
            svc.raiseToken(emp1, "Hi", "short", Category.NETWORK, 2, 2);
            fail("Expected ValidationException");
        } catch (ValidationException expected) {
            assertEquals(2, expected.getErrors().size());
        }
        assertTrue(store.getTokens().isEmpty());
    }

    @Test
    @TestCase(id = "UT-03", technique = "Branch: autoAssign() no eligible technician", input = "category OTHER (no technician has it)",
            expected = "status stays New, unassigned")
    public void ut03_noEligibleTechnician() {
        Token t = svc.raiseToken(emp1, "Projector broken", "Projector in room B does not turn on.", Category.OTHER, 2, 2);
        assertEquals(TokenStatus.NEW, t.getStatus());
        assertNull(t.getAssignedTo());
    }

    @Test
    @TestCase(id = "UT-04", technique = "Branch: second token goes to less-loaded technician", input = "two NETWORK tokens in a row",
            expected = "first to tech01, second to tech02")
    public void ut04_loadBalancing() {
        Token a = svc.raiseToken(emp1, "Wi-Fi drops", "Wi-Fi drops every few minutes.", Category.NETWORK, 1, 1);
        Token b = svc.raiseToken(emp1, "LAN port dead", "The LAN port at desk 12 is dead.", Category.NETWORK, 1, 1);
        assertEquals("tech01", a.getAssignedTo());
        assertEquals("tech02", b.getAssignedTo());
    }

    @Test
    @TestCase(id = "UT-05", technique = "Branch: checkOwnership() employee", input = "emp02 tries to cancel emp01's token",
            expected = "ValidationException, status unchanged")
    public void ut05_otherEmployeeBlocked() {
        Token t = svc.raiseToken(emp1, "Wi-Fi drops", "Wi-Fi drops every few minutes.", Category.NETWORK, 1, 1);
        try {
            svc.cancel(t.getTokenNo(), emp2, "not mine");
            fail("Expected ValidationException");
        } catch (ValidationException expected) {
            assertTrue(expected.getMessage().contains("raised"));
        }
        assertEquals(TokenStatus.ASSIGNED, t.getStatus());
    }

    @Test
    @TestCase(id = "UT-06", technique = "Branch: checkOwnership() technician", input = "tech02 tries to start work on tech01's token",
            expected = "ValidationException")
    public void ut06_otherTechnicianBlocked() {
        Token t = svc.raiseToken(emp1, "Wi-Fi drops", "Wi-Fi drops every few minutes.", Category.NETWORK, 1, 1);
        try {
            svc.startWork(t.getTokenNo(), store.findUser("tech02").get());
            fail("Expected ValidationException");
        } catch (ValidationException expected) {
            assertTrue(expected.getMessage().contains("not assigned to you"));
        }
        assertEquals(TokenStatus.ASSIGNED, t.getStatus());
    }

    @Test
    @TestCase(id = "UT-07", technique = "Full life cycle (state chart path)",
            input = "raise, start, resolve, reopen, start, resolve, confirm with rating 4",
            expected = "Closed, reopenCount 1, rating 4, 8 history entries")
    public void ut07_fullLifeCycle() {
        Token t = svc.raiseToken(emp1, "Laptop slow", "Laptop takes 10 minutes to boot.", Category.HARDWARE, 1, 2);
        User tech = store.findUser(t.getAssignedTo()).get();
        clock.advanceHours(1);
        svc.startWork(t.getTokenNo(), tech);
        clock.advanceHours(2);
        svc.resolve(t.getTokenNo(), tech, "Disabled startup apps");
        clock.advanceHours(5);
        svc.reopen(t.getTokenNo(), emp1, "Still slow");
        svc.startWork(t.getTokenNo(), tech);
        svc.resolve(t.getTokenNo(), tech, "Replaced HDD with SSD");
        svc.confirmAndClose(t.getTokenNo(), emp1, 4);
        assertEquals(TokenStatus.CLOSED, t.getStatus());
        assertEquals(1, t.getReopenCount());
        assertEquals(4, t.getRating());
        assertEquals(8, svc.history(t.getTokenNo()).size());
    }

    @Test
    @TestCase(id = "UT-08", technique = "Branch: assignToken() manual reassignment", input = "manager reassigns tech01's token to tech02",
            expected = "assigned to tech02, status Assigned")
    public void ut08_managerReassigns() {
        Token t = svc.raiseToken(emp1, "Wi-Fi drops", "Wi-Fi drops every few minutes.", Category.NETWORK, 1, 1);
        svc.startWork(t.getTokenNo(), store.findUser("tech01").get());
        svc.assignToken(t.getTokenNo(), "tech02", mgr);
        assertEquals("tech02", t.getAssignedTo());
        assertEquals(TokenStatus.ASSIGNED, t.getStatus());
    }
}
