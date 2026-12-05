package com.itdesk.whitebox;

import com.itdesk.logic.WorkflowRules;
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
 * White-box tests for WorkflowRules.canReopen().
 * CFG: 8 nodes (7 + exit), 10 edges, V(G) = 10 - 8 + 2 = 4, so 4 independent paths.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class CanReopenWhiteBoxTest {

    private static Token token(TokenStatus status, int reopenCount) {
        Token t = Fixtures.token("TKN-2026-0001");
        t.setStatus(status);
        t.setResolvedAt(Fixtures.T0);
        t.setReopenCount(reopenCount);
        return t;
    }

    @Test
    @TestCase(id = "WB-10", technique = "Path 1: 1-2-8", input = "status In Progress", expected = "false (node 1 true)")
    public void wb10_notResolved() {
        assertFalse(WorkflowRules.canReopen(token(TokenStatus.IN_PROGRESS, 0), Fixtures.T0.plusHours(1)));
    }

    @Test
    @TestCase(id = "WB-11", technique = "Path 2: 1-3-4-8", input = "Resolved, reopenCount = 2", expected = "false (node 3 true)")
    public void wb11_tooManyReopens() {
        assertFalse(WorkflowRules.canReopen(token(TokenStatus.RESOLVED, 2), Fixtures.T0.plusHours(1)));
    }

    @Test
    @TestCase(id = "WB-12", technique = "Path 3: 1-3-5-6-8", input = "Resolved, reopenCount = 0, 24 h later", expected = "true (node 5 true)")
    public void wb12_withinWindow() {
        assertTrue(WorkflowRules.canReopen(token(TokenStatus.RESOLVED, 0), Fixtures.T0.plusHours(24)));
    }

    @Test
    @TestCase(id = "WB-13", technique = "Path 4: 1-3-5-7-8", input = "Resolved, reopenCount = 0, 200 h later", expected = "false (node 5 false)")
    public void wb13_outsideWindow() {
        assertFalse(WorkflowRules.canReopen(token(TokenStatus.RESOLVED, 0), Fixtures.T0.plusHours(200)));
    }
}
