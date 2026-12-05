package com.itdesk.whitebox;

import com.itdesk.logic.AssignmentEngine;
import com.itdesk.model.Category;
import com.itdesk.model.Technician;
import com.itdesk.support.TestCase;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static com.itdesk.support.Fixtures.tech;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * White-box tests for AssignmentEngine.selectTechnician().
 * CFG: 8 nodes, 11 edges, V(G) = 11 - 8 + 2 = 5, so 5 independent paths (WB-01 to WB-05).
 * WB-06 to WB-08 add multiple condition coverage for the compound decision at node 6:
 *   (A) load < bestLoad  ||  ((B) load == bestLoad  &&  (C) id < best.id)
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class AssignmentEngineWhiteBoxTest {
    private static final Category NET = Category.NETWORK;

    private static Map<String, Integer> load(Object... pairs) {
        Map<String, Integer> m = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            m.put((String) pairs[i], (Integer) pairs[i + 1]);
        }
        return m;
    }

    @Test
    @TestCase(id = "WB-01", technique = "Path 1: 1-2-8", input = "empty technician list", expected = "null (no one to assign)")
    public void wb01_emptyList() {
        assertNull(AssignmentEngine.selectTechnician(NET, Collections.emptyList(), load()));
    }

    @Test
    @TestCase(id = "WB-02", technique = "Path 2: 1-2-3-2-8", input = "one technician without the NETWORK skill", expected = "null (node 3 true: not eligible)")
    public void wb02_notEligible() {
        assertNull(AssignmentEngine.selectTechnician(NET, Collections.singletonList(tech("t1", Category.EMAIL)), load()));
    }

    @Test
    @TestCase(id = "WB-03", technique = "Path 3: 1-2-3-4-5-2-8", input = "one skilled technician with 5 active tokens", expected = "null (node 5 true: at capacity)")
    public void wb03_atCapacity() {
        assertNull(AssignmentEngine.selectTechnician(NET, Collections.singletonList(tech("t1", NET)), load("t1", 5)));
    }

    @Test
    @TestCase(id = "WB-04", technique = "Path 4: 1-2-3-4-5-6-7-2-8", input = "one skilled technician with 4 active tokens", expected = "that technician (node 6 true)")
    public void wb04_singleCandidate() {
        Technician t1 = tech("t1", NET);
        assertSame(t1, AssignmentEngine.selectTechnician(NET, Collections.singletonList(t1), load("t1", 4)));
    }

    @Test
    @TestCase(id = "WB-05", technique = "Path 5: 1-2-3-4-5-6-7-2-3-4-5-6-2-8", input = "t1 load 1, t2 load 3 (both skilled)",
            expected = "t1 (node 6 false for t2)")
    public void wb05_secondNotBetter() {
        Technician t1 = tech("t1", NET);
        Technician t2 = tech("t2", NET);
        assertSame(t1, AssignmentEngine.selectTechnician(NET, Arrays.asList(t1, t2), load("t1", 1, "t2", 3)));
    }

    @Test
    @TestCase(id = "WB-06", technique = "Condition coverage: A=T", input = "t1 load 3, t2 load 1", expected = "t2 (lower load wins)")
    public void wb06_lowerLoadWins() {
        Technician t1 = tech("t1", NET);
        Technician t2 = tech("t2", NET);
        assertSame(t2, AssignmentEngine.selectTechnician(NET, Arrays.asList(t1, t2), load("t1", 3, "t2", 1)));
    }

    @Test
    @TestCase(id = "WB-07", technique = "Condition coverage: A=F, B=T, C=T", input = "listed t2 then t1, both load 2", expected = "t1 (tie, smaller ID wins)")
    public void wb07_tieSmallerIdWins() {
        Technician t1 = tech("t1", NET);
        Technician t2 = tech("t2", NET);
        assertSame(t1, AssignmentEngine.selectTechnician(NET, Arrays.asList(t2, t1), load("t1", 2, "t2", 2)));
    }

    @Test
    @TestCase(id = "WB-08", technique = "Condition coverage: A=F, B=T, C=F", input = "listed t1 then t2, both load 2", expected = "t1 (tie, larger ID loses)")
    public void wb08_tieLargerIdLoses() {
        Technician t1 = tech("t1", NET);
        Technician t2 = tech("t2", NET);
        assertSame(t1, AssignmentEngine.selectTechnician(NET, Arrays.asList(t1, t2), load("t1", 2, "t2", 2)));
    }

    @Test
    @TestCase(id = "WB-09", technique = "Branch coverage of isEligible()", input = "skilled but deactivated t1; skilled but locked t2; skilled t3",
            expected = "t3")
    public void wb09_inactiveAndLockedSkipped() {
        Technician t1 = tech("t1", NET);
        t1.setActive(false);
        Technician t2 = tech("t2", NET);
        t2.lock();
        Technician t3 = tech("t3", NET);
        assertSame(t3, AssignmentEngine.selectTechnician(NET, Arrays.asList(t1, t2, t3), load()));
    }
}
