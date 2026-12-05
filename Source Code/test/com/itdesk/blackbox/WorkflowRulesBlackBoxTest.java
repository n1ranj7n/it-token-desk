package com.itdesk.blackbox;

import com.itdesk.logic.WorkflowRules;
import com.itdesk.model.Role;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.support.Fixtures;
import com.itdesk.support.TestCase;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Black-box tests of the token workflow rules: the reopen window (7 days = 168 hours,
 * at most 2 reopens) and the role-based transition table from the state chart.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class WorkflowRulesBlackBoxTest {

    /** A token resolved at T0; tests pass "now" = T0 + n hours. */
    private static Token resolvedToken(int reopenCount) {
        Token t = Fixtures.token("TKN-2026-0001");
        t.setStatus(TokenStatus.RESOLVED);
        t.setResolvedAt(Fixtures.T0);
        t.setReopenCount(reopenCount);
        return t;
    }

    @Test
    @TestCase(id = "BB-29", technique = "Boundary value (reopen window max-1)", input = "resolved 167 h ago, reopened 0 times", expected = "Can reopen")
    public void bb29_reopenAt167h() {
        assertTrue(WorkflowRules.canReopen(resolvedToken(0), Fixtures.T0.plusHours(167)));
    }

    @Test
    @TestCase(id = "BB-30", technique = "Boundary value (reopen window max)", input = "resolved exactly 168 h (7 days) ago", expected = "Can reopen")
    public void bb30_reopenAt168h() {
        assertTrue(WorkflowRules.canReopen(resolvedToken(0), Fixtures.T0.plusHours(168)));
    }

    @Test
    @TestCase(id = "BB-31", technique = "Boundary value (reopen window max+1)", input = "resolved 169 h ago", expected = "Cannot reopen")
    public void bb31_reopenAt169h() {
        assertFalse(WorkflowRules.canReopen(resolvedToken(0), Fixtures.T0.plusHours(169)));
    }

    @Test
    @TestCase(id = "BB-32", technique = "Boundary value (reopen count)", input = "reopened 1 time, then 2 times", expected = "Can reopen, then cannot")
    public void bb32_reopenCountLimit() {
        assertTrue(WorkflowRules.canReopen(resolvedToken(1), Fixtures.T0.plusHours(1)));
        assertFalse(WorkflowRules.canReopen(resolvedToken(2), Fixtures.T0.plusHours(1)));
    }

    @Test
    @TestCase(id = "BB-33", technique = "Equivalence class (valid transition)", input = "Employee: New -> Cancelled", expected = "Allowed")
    public void bb33_employeeMayCancelNew() {
        assertTrue(WorkflowRules.isTransitionAllowed(TokenStatus.NEW, TokenStatus.CANCELLED, Role.EMPLOYEE));
    }

    @Test
    @TestCase(id = "BB-34", technique = "Equivalence class (wrong role)", input = "Technician: New -> Cancelled", expected = "Not allowed")
    public void bb34_technicianMayNotCancel() {
        assertFalse(WorkflowRules.isTransitionAllowed(TokenStatus.NEW, TokenStatus.CANCELLED, Role.TECHNICIAN));
    }

    @Test
    @TestCase(id = "BB-35", technique = "Equivalence class (wrong role)", input = "Technician: Resolved -> Closed", expected = "Not allowed (only the employee confirms)")
    public void bb35_technicianMayNotClose() {
        assertFalse(WorkflowRules.isTransitionAllowed(TokenStatus.RESOLVED, TokenStatus.CLOSED, Role.TECHNICIAN));
        assertTrue(WorkflowRules.isTransitionAllowed(TokenStatus.RESOLVED, TokenStatus.CLOSED, Role.EMPLOYEE));
    }

    @Test
    @TestCase(id = "BB-36", technique = "Equivalence class (skipped state)", input = "Technician: Assigned -> Resolved", expected = "Not allowed (must start work first)")
    public void bb36_cannotSkipInProgress() {
        assertFalse(WorkflowRules.isTransitionAllowed(TokenStatus.ASSIGNED, TokenStatus.RESOLVED, Role.TECHNICIAN));
    }

    @Test
    @TestCase(id = "BB-37", technique = "Equivalence class (final state)", input = "any role: Closed -> any status", expected = "Nothing allowed")
    public void bb37_closedIsFinal() {
        for (Role r : Role.values()) {
            assertTrue(WorkflowRules.allowedTargets(TokenStatus.CLOSED, r).isEmpty());
            assertTrue(WorkflowRules.allowedTargets(TokenStatus.CANCELLED, r).isEmpty());
        }
    }
}
