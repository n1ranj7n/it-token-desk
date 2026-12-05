package com.itdesk.blackbox;

import com.itdesk.data.InMemoryDataStore;
import com.itdesk.logic.MutableClock;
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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Black-box tests of the SLA monitor at its time boundaries:
 * escalation happens only strictly after the deadline; auto-close after exactly 72 hours resolved.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class SlaMonitorBlackBoxTest {
    private InMemoryDataStore store;
    private MutableClock clock;
    private TokenService svc;
    private User emp;

    @Before
    public void setUp() {
        store = Fixtures.store();
        clock = Fixtures.clock();
        svc = new TokenService(store, clock);
        emp = store.findUser("emp01").get();
    }

    /** Raises a P3 token (SLA 24 h), auto-assigned to tech01. */
    private Token raiseP3() {
        return svc.raiseToken(emp, "Mouse not working", "The USB mouse is not detected on any port.", Category.HARDWARE, 2, 2);
    }

    @Test
    @TestCase(id = "BB-44", technique = "Boundary value (at deadline)", input = "P3 token, monitor runs exactly 24 h after creation", expected = "Not escalated")
    public void bb44_atDeadlineNotEscalated() {
        Token t = raiseP3();
        clock.advanceHours(24);
        assertTrue(svc.runSlaMonitor().escalated.isEmpty());
        assertFalse(t.isEscalated());
    }

    @Test
    @TestCase(id = "BB-45", technique = "Boundary value (just after deadline)", input = "P3 token, monitor runs 24 h 1 min after creation",
            expected = "Escalated, priority raised to P2")
    public void bb45_afterDeadlineEscalated() {
        Token t = raiseP3();
        clock.set(Fixtures.T0.plusHours(24).plusMinutes(1));
        assertEquals(1, svc.runSlaMonitor().escalated.size());
        assertTrue(t.isEscalated());
        assertEquals(Priority.P2, t.getPriority());
    }

    @Test
    @TestCase(id = "BB-46", technique = "Equivalence class (on hold)", input = "token On Hold, 30 h after creation", expected = "Not escalated while on hold")
    public void bb46_onHoldNotEscalated() {
        Token t = raiseP3();
        User tech = store.findUser(t.getAssignedTo()).get();
        svc.startWork(t.getTokenNo(), tech);
        svc.putOnHold(t.getTokenNo(), tech, "Waiting for a new mouse");
        clock.advanceHours(30);
        assertTrue(svc.runSlaMonitor().escalated.isEmpty());
    }

    @Test
    @TestCase(id = "BB-47", technique = "Equivalence class (no double escalation)", input = "monitor run twice after the deadline", expected = "Escalated once only")
    public void bb47_escalatedOnce() {
        raiseP3();
        clock.advanceHours(30);
        assertEquals(1, svc.runSlaMonitor().escalated.size());
        assertEquals(0, svc.runSlaMonitor().escalated.size());
    }

    @Test
    @TestCase(id = "BB-48", technique = "Boundary value (auto-close)", input = "resolved 71 h ago, then 72 h ago", expected = "Stays Resolved, then auto-closed")
    public void bb48_autoCloseBoundary() {
        Token t = raiseP3();
        User tech = store.findUser(t.getAssignedTo()).get();
        svc.startWork(t.getTokenNo(), tech);
        svc.resolve(t.getTokenNo(), tech, "Replaced the mouse");
        clock.advanceHours(71);
        assertTrue(svc.runSlaMonitor().autoClosed.isEmpty());
        assertEquals(TokenStatus.RESOLVED, t.getStatus());
        clock.advanceHours(1);
        assertEquals(1, svc.runSlaMonitor().autoClosed.size());
        assertEquals(TokenStatus.CLOSED, t.getStatus());
    }
}
