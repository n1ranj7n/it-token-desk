package com.itdesk.logic;

import com.itdesk.model.Category;
import com.itdesk.model.Department;
import com.itdesk.model.Technician;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Computes the statistics shown on the IT Manager's Reports tab. Pure functions over a token list. */
public final class ReportGenerator {

    private ReportGenerator() { }

    public static Map<TokenStatus, Integer> countByStatus(List<Token> tokens) {
        Map<TokenStatus, Integer> counts = new EnumMap<>(TokenStatus.class);
        for (TokenStatus s : TokenStatus.values()) {
            counts.put(s, 0);
        }
        for (Token t : tokens) {
            counts.merge(t.getStatus(), 1, Integer::sum);
        }
        return counts;
    }

    public static Map<Department, Integer> countByDepartment(List<Token> tokens) {
        Map<Department, Integer> counts = new EnumMap<>(Department.class);
        for (Department d : Department.values()) {
            counts.put(d, 0);
        }
        for (Token t : tokens) {
            counts.merge(t.getDepartment(), 1, Integer::sum);
        }
        return counts;
    }

    public static Map<Category, Integer> countByCategory(List<Token> tokens) {
        Map<Category, Integer> counts = new EnumMap<>(Category.class);
        for (Category c : Category.values()) {
            counts.put(c, 0);
        }
        for (Token t : tokens) {
            counts.merge(t.getCategory(), 1, Integer::sum);
        }
        return counts;
    }

    /** Percentage of resolved tokens that met their SLA. Returns -1 when nothing has been resolved yet. */
    public static double slaCompliancePercent(List<Token> tokens) {
        int resolved = 0;
        int withinSla = 0;
        for (Token t : tokens) {
            if (t.getResolvedAt() != null) {
                resolved++;
                if (t.wasResolvedWithinSla()) {
                    withinSla++;
                }
            }
        }
        if (resolved == 0) {
            return -1;
        }
        return 100.0 * withinSla / resolved;
    }

    /** Mean hours from creation to resolution over resolved tokens. Returns -1 when none resolved. */
    public static double averageResolutionHours(List<Token> tokens) {
        long totalMinutes = 0;
        int resolved = 0;
        for (Token t : tokens) {
            if (t.getResolvedAt() != null) {
                totalMinutes += Duration.between(t.getCreatedAt(), t.getResolvedAt()).toMinutes();
                resolved++;
            }
        }
        if (resolved == 0) {
            return -1;
        }
        return totalMinutes / 60.0 / resolved;
    }

    public static int countOpen(List<Token> tokens) {
        int n = 0;
        for (Token t : tokens) {
            if (!t.getStatus().isFinal() && t.getStatus() != TokenStatus.RESOLVED) {
                n++;
            }
        }
        return n;
    }

    public static int countEscalated(List<Token> tokens) {
        int n = 0;
        for (Token t : tokens) {
            if (t.isEscalated()) {
                n++;
            }
        }
        return n;
    }

    /** One row of the technician workload table. */
    public static final class TechnicianSummary {
        public final Technician technician;
        public final int activeTokens;
        public final int resolvedTokens;
        public final double averageRating;

        TechnicianSummary(Technician technician, int activeTokens, int resolvedTokens, double averageRating) {
            this.technician = technician;
            this.activeTokens = activeTokens;
            this.resolvedTokens = resolvedTokens;
            this.averageRating = averageRating;
        }
    }

    public static List<TechnicianSummary> technicianSummaries(List<Token> tokens, List<Technician> technicians) {
        List<TechnicianSummary> rows = new ArrayList<>();
        for (Technician tech : technicians) {
            int active = 0;
            int resolved = 0;
            int ratingSum = 0;
            int rated = 0;
            for (Token t : tokens) {
                if (!tech.getUserId().equals(t.getAssignedTo())) {
                    continue;
                }
                if (t.getStatus().isActiveWork()) {
                    active++;
                }
                if (t.getResolvedAt() != null) {
                    resolved++;
                }
                if (t.getRating() > 0) {
                    ratingSum += t.getRating();
                    rated++;
                }
            }
            rows.add(new TechnicianSummary(tech, active, resolved, rated == 0 ? 0 : (double) ratingSum / rated));
        }
        return rows;
    }
}
