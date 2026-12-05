package com.itdesk.logic;

import com.itdesk.model.Category;
import com.itdesk.model.Technician;

import java.util.List;
import java.util.Map;

/**
 * Chooses which technician should receive a new token.
 *
 * Rule: among technicians who are active, not locked and skilled in the token's category,
 * and who have fewer than MAX_ACTIVE_TOKENS tokens in hand, pick the one with the lowest
 * workload. Ties go to the technician with the alphabetically smaller user ID.
 * If nobody qualifies, null is returned and the token waits in the manager's queue.
 *
 * selectTechnician() is one of the white-box test targets (see the CFG in the documentation).
 */
public final class AssignmentEngine {
    public static final int MAX_ACTIVE_TOKENS = 5;

    private AssignmentEngine() { }

    public static Technician selectTechnician(Category category, List<Technician> technicians,
                                              Map<String, Integer> workload) {
        Technician best = null;                                              // node 1
        int bestLoad = Integer.MAX_VALUE;                                    // node 1
        for (Technician t : technicians) {                                   // node 2
            if (!isEligible(t, category)) {                                  // node 3
                continue;
            }
            int load = workload.getOrDefault(t.getUserId(), 0);              // node 4
            if (load >= MAX_ACTIVE_TOKENS) {                                 // node 5
                continue;
            }
            if (load < bestLoad                                              // node 6
                    || (load == bestLoad && t.getUserId().compareTo(best.getUserId()) < 0)) {
                best = t;                                                    // node 7
                bestLoad = load;
            }
        }
        return best;                                                         // node 8
    }

    public static boolean isEligible(Technician t, Category category) {
        return t.isActive() && !t.isLocked() && t.hasSkill(category);
    }
}
