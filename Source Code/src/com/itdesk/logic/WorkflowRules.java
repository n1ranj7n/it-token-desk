package com.itdesk.logic;

import com.itdesk.model.Role;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.itdesk.model.TokenStatus.*;

/**
 * The token state machine: which status changes are allowed, and by whom.
 * This table is the code form of the state chart diagram.
 */
public final class WorkflowRules {
    public static final int REOPEN_WINDOW_DAYS = 7;
    public static final int MAX_REOPENS = 2;
    public static final int AUTO_CLOSE_DAYS = 3;

    private static final Map<TokenStatus, Map<TokenStatus, Set<Role>>> TRANSITIONS =
            new EnumMap<>(TokenStatus.class);

    static {
        allow(NEW, ASSIGNED, Role.SYSTEM, Role.IT_MANAGER);
        allow(NEW, CANCELLED, Role.EMPLOYEE);
        allow(ASSIGNED, ASSIGNED, Role.IT_MANAGER);            // reassign
        allow(ASSIGNED, IN_PROGRESS, Role.TECHNICIAN);
        allow(ASSIGNED, CANCELLED, Role.EMPLOYEE);
        allow(IN_PROGRESS, ON_HOLD, Role.TECHNICIAN);
        allow(IN_PROGRESS, RESOLVED, Role.TECHNICIAN);
        allow(IN_PROGRESS, ASSIGNED, Role.IT_MANAGER);         // reassign
        allow(ON_HOLD, IN_PROGRESS, Role.TECHNICIAN);
        allow(ON_HOLD, ASSIGNED, Role.IT_MANAGER);             // reassign
        allow(RESOLVED, CLOSED, Role.EMPLOYEE, Role.SYSTEM);   // confirm, or auto-close
        allow(RESOLVED, REOPENED, Role.EMPLOYEE);
        allow(REOPENED, IN_PROGRESS, Role.TECHNICIAN);
        allow(REOPENED, ASSIGNED, Role.IT_MANAGER);            // reassign
    }

    private WorkflowRules() { }

    private static void allow(TokenStatus from, TokenStatus to, Role... roles) {
        Set<Role> set = EnumSet.noneOf(Role.class);
        for (Role r : roles) {
            set.add(r);
        }
        TRANSITIONS.computeIfAbsent(from, k -> new EnumMap<>(TokenStatus.class)).put(to, set);
    }

    public static boolean isTransitionAllowed(TokenStatus from, TokenStatus to, Role role) {
        Map<TokenStatus, Set<Role>> targets = TRANSITIONS.get(from);
        if (targets == null) {
            return false;
        }
        Set<Role> roles = targets.get(to);
        return roles != null && roles.contains(role);
    }

    /** All statuses this role may move a token to from its current status. */
    public static Set<TokenStatus> allowedTargets(TokenStatus from, Role role) {
        Set<TokenStatus> result = EnumSet.noneOf(TokenStatus.class);
        Map<TokenStatus, Set<Role>> targets = TRANSITIONS.get(from);
        if (targets != null) {
            for (Map.Entry<TokenStatus, Set<Role>> e : targets.entrySet()) {
                if (e.getValue().contains(role)) {
                    result.add(e.getKey());
                }
            }
        }
        return result;
    }

    /**
     * A resolved token may be reopened by its employee within 7 days of resolution,
     * at most twice. White-box test target (see the CFG in the documentation).
     */
    public static boolean canReopen(Token token, LocalDateTime now) {
        if (token.getStatus() != RESOLVED) {                                   // node 1
            return false;                                                      // node 2
        }
        if (token.getReopenCount() >= MAX_REOPENS) {                           // node 3
            return false;                                                      // node 4
        }
        long hours = Duration.between(token.getResolvedAt(), now).toHours();   // node 5
        if (hours <= REOPEN_WINDOW_DAYS * 24L) {                               // node 5
            return true;                                                       // node 6
        }
        return false;                                                          // node 7
    }

    /** A resolved token closes automatically once AUTO_CLOSE_DAYS have passed without a reopen. */
    public static boolean shouldAutoClose(Token token, LocalDateTime now) {
        return token.getStatus() == RESOLVED
                && token.getResolvedAt() != null
                && Duration.between(token.getResolvedAt(), now).toHours() >= AUTO_CLOSE_DAYS * 24L;
    }

    /** SLA is breached when the clock is running, the deadline has passed and it was not already escalated. */
    public static boolean isSlaBreached(Token token, LocalDateTime now) {
        return !token.isEscalated() && token.isOverdue(now);
    }
}
