package com.itdesk.blackbox;

import com.itdesk.logic.PriorityCalculator;
import com.itdesk.model.Priority;
import com.itdesk.support.TestCase;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

/**
 * Black-box tests for the priority and SLA algorithm, designed from the specification only.
 * Equivalence classes for impact and urgency: invalid (< 1), valid (1..3), invalid (> 3).
 * Output classes: P1 (score 9), P2 (score 6), P3 (score 3..4), P4 (score 1..2).
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class PriorityCalculatorBlackBoxTest {

    @Test
    @TestCase(id = "BB-01", technique = "Equivalence class (output P1)", input = "impact=3, urgency=3", expected = "P1 Critical")
    public void bb01_highHighIsCritical() {
        assertEquals(Priority.P1, PriorityCalculator.computePriority(3, 3));
    }

    @Test
    @TestCase(id = "BB-02", technique = "Equivalence class (output P2)", input = "impact=2, urgency=3", expected = "P2 High")
    public void bb02_mediumHighIsHigh() {
        assertEquals(Priority.P2, PriorityCalculator.computePriority(2, 3));
    }

    @Test
    @TestCase(id = "BB-03", technique = "Equivalence class (output P3)", input = "impact=2, urgency=2", expected = "P3 Medium")
    public void bb03_mediumMediumIsMedium() {
        assertEquals(Priority.P3, PriorityCalculator.computePriority(2, 2));
    }

    @Test
    @TestCase(id = "BB-04", technique = "Boundary value (score 3, lowest P3)", input = "impact=1, urgency=3", expected = "P3 Medium")
    public void bb04_scoreThreeIsMedium() {
        assertEquals(Priority.P3, PriorityCalculator.computePriority(1, 3));
    }

    @Test
    @TestCase(id = "BB-05", technique = "Boundary value (score 2, highest P4)", input = "impact=1, urgency=2", expected = "P4 Low")
    public void bb05_scoreTwoIsLow() {
        assertEquals(Priority.P4, PriorityCalculator.computePriority(1, 2));
    }

    @Test
    @TestCase(id = "BB-06", technique = "Equivalence class (output P4)", input = "impact=1, urgency=1", expected = "P4 Low")
    public void bb06_lowLowIsLow() {
        assertEquals(Priority.P4, PriorityCalculator.computePriority(1, 1));
    }

    @Test(expected = IllegalArgumentException.class)
    @TestCase(id = "BB-07", technique = "Boundary value (impact min-1)", input = "impact=0, urgency=2", expected = "IllegalArgumentException")
    public void bb07_impactZeroRejected() {
        PriorityCalculator.computePriority(0, 2);
    }

    @Test
    @TestCase(id = "BB-08", technique = "Boundary value (impact min)", input = "impact=1, urgency=2", expected = "P4 Low")
    public void bb08_impactOneAccepted() {
        assertEquals(Priority.P4, PriorityCalculator.computePriority(1, 2));
    }

    @Test
    @TestCase(id = "BB-09", technique = "Boundary value (impact max)", input = "impact=3, urgency=2", expected = "P2 High")
    public void bb09_impactThreeAccepted() {
        assertEquals(Priority.P2, PriorityCalculator.computePriority(3, 2));
    }

    @Test(expected = IllegalArgumentException.class)
    @TestCase(id = "BB-10", technique = "Boundary value (impact max+1)", input = "impact=4, urgency=2", expected = "IllegalArgumentException")
    public void bb10_impactFourRejected() {
        PriorityCalculator.computePriority(4, 2);
    }

    @Test(expected = IllegalArgumentException.class)
    @TestCase(id = "BB-11", technique = "Boundary value (urgency min-1)", input = "impact=2, urgency=0", expected = "IllegalArgumentException")
    public void bb11_urgencyZeroRejected() {
        PriorityCalculator.computePriority(2, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    @TestCase(id = "BB-12", technique = "Boundary value (urgency max+1)", input = "impact=2, urgency=4", expected = "IllegalArgumentException")
    public void bb12_urgencyFourRejected() {
        PriorityCalculator.computePriority(2, 4);
    }

    @Test
    @TestCase(id = "BB-13", technique = "Equivalence class (SLA for P1)", input = "created 19-Oct 10:00, P1",
            expected = "deadline 19-Oct 14:00")
    public void bb13_p1DeadlineFourHours() {
        LocalDateTime created = LocalDateTime.of(2026, 10, 19, 10, 0);
        assertEquals(LocalDateTime.of(2026, 10, 19, 14, 0), PriorityCalculator.computeSlaDeadline(created, Priority.P1));
    }

    @Test
    @TestCase(id = "BB-14", technique = "Boundary value (deadline crosses month end)", input = "created 31-Oct 20:00, P4",
            expected = "deadline 02-Nov 20:00")
    public void bb14_p4DeadlineCrossesMonth() {
        LocalDateTime created = LocalDateTime.of(2026, 10, 31, 20, 0);
        assertEquals(LocalDateTime.of(2026, 11, 2, 20, 0), PriorityCalculator.computeSlaDeadline(created, Priority.P4));
    }

    @Test
    @TestCase(id = "BB-15", technique = "Equivalence class (escalation)", input = "escalate P4, P3, P2, P1",
            expected = "P3, P2, P1, P1")
    public void bb15_escalationRaisesOneLevel() {
        assertEquals(Priority.P3, PriorityCalculator.escalatePriority(Priority.P4));
        assertEquals(Priority.P2, PriorityCalculator.escalatePriority(Priority.P3));
        assertEquals(Priority.P1, PriorityCalculator.escalatePriority(Priority.P2));
        assertEquals(Priority.P1, PriorityCalculator.escalatePriority(Priority.P1));
    }
}
