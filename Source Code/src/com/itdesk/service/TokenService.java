package com.itdesk.service;

import com.itdesk.data.DataStore;
import com.itdesk.logic.AssignmentEngine;
import com.itdesk.logic.PriorityCalculator;
import com.itdesk.logic.TokenValidator;
import com.itdesk.logic.ValidationException;
import com.itdesk.logic.WorkflowRules;
import com.itdesk.model.Category;
import com.itdesk.model.Comment;
import com.itdesk.model.HistoryEntry;
import com.itdesk.model.Priority;
import com.itdesk.model.Role;
import com.itdesk.model.Technician;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.model.User;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Application service for everything that happens to a token.
 * DFD processes: 2.0 Raise Token, 3.0 Assign Token, 4.0 Process Token, 5.0 Monitor SLA.
 * Each public method is one transaction the GUI can request.
 */
public class TokenService {
    public static final String SYSTEM_ID = "system";

    private final DataStore store;
    private final Clock clock;

    public TokenService(DataStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public LocalDateTime now() { return LocalDateTime.now(clock).withNano(0); }

    // ------------------------------------------------------------------ 2.0 Raise Token

    public Token raiseToken(User raiser, String title, String description, Category category,
                            int impact, int urgency) {
        List<String> errors = TokenValidator.validate(title, description, category, impact, urgency);  // 2.1
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Priority priority = PriorityCalculator.computePriority(impact, urgency);                      // 2.2
        LocalDateTime createdAt = now();
        LocalDateTime deadline = PriorityCalculator.computeSlaDeadline(createdAt, priority);          // 2.3
        String tokenNo = generateTokenNo(createdAt.getYear());                                        // 2.4
        Token token = new Token(tokenNo, title.trim(), description.trim(), category,
                raiser.getDepartment(), raiser.getUserId(), impact, urgency, createdAt);
        token.setPriority(priority);
        token.setSlaDeadline(deadline);
        token.setStatus(TokenStatus.NEW);
        store.saveToken(token);                                                                       // 2.5
        record(token, raiser.getUserId(), null, TokenStatus.NEW,
                "Token raised with priority " + priority.name() + " (impact " + impact + " x urgency " + urgency + ")");
        autoAssign(token);                                                                            // 3.0
        return token;
    }

    public String generateTokenNo(int year) {
        return String.format("TKN-%d-%04d", year, store.lastTokenSequence(year) + 1);
    }

    // ------------------------------------------------------------------ 3.0 Assign Token

    /** Tries to auto-assign a NEW token. Returns the chosen technician, if any. */
    public Optional<Technician> autoAssign(Token token) {
        Technician tech = AssignmentEngine.selectTechnician(token.getCategory(), technicians(), workload());
        if (tech == null) {
            record(token, SYSTEM_ID, token.getStatus(), token.getStatus(),
                    "No eligible technician available. Waiting for IT Manager to assign");
            return Optional.empty();
        }
        applyAssignment(token, tech, SYSTEM_ID, "Auto-assigned to " + tech.getName()
                + " (skill match, lowest workload)");
        return Optional.of(tech);
    }

    /** Manual assignment or reassignment by the IT Manager. */
    public void assignToken(String tokenNo, String technicianId, User manager) {
        Token token = requireToken(tokenNo);
        requireRole(manager, Role.IT_MANAGER);
        if (!WorkflowRules.isTransitionAllowed(token.getStatus(), TokenStatus.ASSIGNED, Role.IT_MANAGER)) {
            throw new ValidationException("A token that is " + token.getStatus().getLabel() + " cannot be assigned");
        }
        User u = store.findUser(technicianId).orElse(null);
        if (!(u instanceof Technician)) {
            throw new ValidationException("Select a technician");
        }
        Technician tech = (Technician) u;
        if (!tech.isActive() || tech.isLocked()) {
            throw new ValidationException(tech.getName() + " is not available");
        }
        if (tech.getUserId().equals(token.getAssignedTo())) {
            throw new ValidationException("Token is already assigned to " + tech.getName());
        }
        String verb = token.getAssignedTo() == null ? "Assigned" : "Reassigned";
        applyAssignment(token, tech, manager.getUserId(), verb + " to " + tech.getName() + " by IT Manager");
    }

    private void applyAssignment(Token token, Technician tech, String actorId, String remark) {
        TokenStatus from = token.getStatus();
        token.setAssignedTo(tech.getUserId());
        token.setStatus(TokenStatus.ASSIGNED);
        store.saveToken(token);
        record(token, actorId, from, TokenStatus.ASSIGNED, remark);
    }

    // ------------------------------------------------------------------ 4.0 Process Token

    public void startWork(String tokenNo, User technician) {
        Token token = requireToken(tokenNo);
        token.setHoldReason(null);
        changeStatus(token, TokenStatus.IN_PROGRESS, technician, "Work started");
    }

    public void putOnHold(String tokenNo, User technician, String reason) {
        if (!TokenValidator.isValidComment(reason)) {
            throw new ValidationException("Give a reason for putting the token on hold");
        }
        Token token = requireToken(tokenNo);
        changeStatus(token, TokenStatus.ON_HOLD, technician, "On hold: " + reason.trim());
        token.setHoldReason(reason.trim());
        store.saveToken(token);
    }

    public void resolve(String tokenNo, User technician, String resolutionNote) {
        if (!TokenValidator.isValidComment(resolutionNote)) {
            throw new ValidationException("Describe how the issue was resolved");
        }
        Token token = requireToken(tokenNo);
        changeStatus(token, TokenStatus.RESOLVED, technician, "Resolved: " + resolutionNote.trim());
        token.setResolvedAt(now());
        token.setResolutionNote(resolutionNote.trim());
        store.saveToken(token);
    }

    public void confirmAndClose(String tokenNo, User employee, int rating) {
        if (!TokenValidator.isValidRating(rating)) {
            throw new ValidationException("Rating must be between 1 and 5");
        }
        Token token = requireToken(tokenNo);
        changeStatus(token, TokenStatus.CLOSED, employee, "Resolution confirmed, rated " + rating + "/5");
        token.setRating(rating);
        token.setClosedAt(now());
        store.saveToken(token);
    }

    public void reopen(String tokenNo, User employee, String reason) {
        if (!TokenValidator.isValidComment(reason)) {
            throw new ValidationException("Say why the token is being reopened");
        }
        Token token = requireToken(tokenNo);
        if (!WorkflowRules.canReopen(token, now())) {
            throw new ValidationException("This token can no longer be reopened (only within "
                    + WorkflowRules.REOPEN_WINDOW_DAYS + " days of resolution, at most "
                    + WorkflowRules.MAX_REOPENS + " times). Raise a new token instead.");
        }
        changeStatus(token, TokenStatus.REOPENED, employee, "Reopened: " + reason.trim());
        token.setReopenCount(token.getReopenCount() + 1);
        token.setResolvedAt(null);
        token.setResolutionNote(null);
        token.setEscalated(false);
        token.setSlaDeadline(PriorityCalculator.computeSlaDeadline(now(), token.getPriority()));
        store.saveToken(token);
    }

    public void cancel(String tokenNo, User employee, String reason) {
        Token token = requireToken(tokenNo);
        String why = reason == null || reason.trim().isEmpty() ? "No longer needed" : reason.trim();
        changeStatus(token, TokenStatus.CANCELLED, employee, "Cancelled: " + why);
        token.setClosedAt(now());
        store.saveToken(token);
    }

    public void addComment(String tokenNo, User author, String text) {
        if (!TokenValidator.isValidComment(text)) {
            throw new ValidationException("Comment must be 1 to " + TokenValidator.COMMENT_MAX + " characters");
        }
        Token token = requireToken(tokenNo);
        checkOwnership(token, author);
        store.addComment(new Comment(tokenNo, author.getUserId(), text.trim(), now()));
    }

    /** 4.1 Validate Transition + 4.2 Update Status. */
    private void changeStatus(Token token, TokenStatus to, User actor, String remark) {
        TokenStatus from = token.getStatus();
        if (!WorkflowRules.isTransitionAllowed(from, to, actor.getRole())) {
            throw new ValidationException("A " + actor.getRole().getLabel() + " cannot move a token from "
                    + from.getLabel() + " to " + to.getLabel());
        }
        checkOwnership(token, actor);
        token.setStatus(to);
        store.saveToken(token);
        record(token, actor.getUserId(), from, to, remark);
    }

    private void checkOwnership(Token token, User actor) {
        if (actor.getRole() == Role.EMPLOYEE && !actor.getUserId().equals(token.getRaisedBy())) {
            throw new ValidationException("You can only act on tokens you raised");
        }
        if (actor.getRole() == Role.TECHNICIAN && !actor.getUserId().equals(token.getAssignedTo())) {
            throw new ValidationException("This token is not assigned to you");
        }
    }

    // ------------------------------------------------------------------ 5.0 Monitor SLA

    /** Escalates breached tokens and auto-closes old resolved ones. */
    public SlaMonitorResult runSlaMonitor() {
        LocalDateTime now = now();
        List<String> escalated = new ArrayList<>();
        List<String> autoClosed = new ArrayList<>();
        for (Token t : store.getTokens()) {
            if (WorkflowRules.isSlaBreached(t, now)) {                                     // 5.2
                Priority old = t.getPriority();
                t.setEscalated(true);                                                      // 5.3
                t.setPriority(PriorityCalculator.escalatePriority(old));
                store.saveToken(t);
                record(t, SYSTEM_ID, t.getStatus(), t.getStatus(), "SLA breached (due "
                        + t.getSlaDeadline() + "). Escalated, priority " + old.name() + " -> " + t.getPriority().name());
                escalated.add(t.getTokenNo());
            } else if (WorkflowRules.shouldAutoClose(t, now)) {                           // 5.4
                t.setStatus(TokenStatus.CLOSED);
                t.setClosedAt(now);
                store.saveToken(t);
                record(t, SYSTEM_ID, TokenStatus.RESOLVED, TokenStatus.CLOSED,
                        "Auto-closed: no response " + WorkflowRules.AUTO_CLOSE_DAYS + " days after resolution");
                autoClosed.add(t.getTokenNo());
            }
        }
        return new SlaMonitorResult(escalated, autoClosed);
    }

    public static final class SlaMonitorResult {
        public final List<String> escalated;
        public final List<String> autoClosed;

        SlaMonitorResult(List<String> escalated, List<String> autoClosed) {
            this.escalated = escalated;
            this.autoClosed = autoClosed;
        }
    }

    // ------------------------------------------------------------------ queries

    public List<Token> allTokens() {
        List<Token> list = store.getTokens();
        list.sort(Comparator.comparing(Token::getCreatedAt).reversed());
        return list;
    }

    public List<Token> tokensRaisedBy(String userId) {
        List<Token> list = new ArrayList<>();
        for (Token t : allTokens()) {
            if (t.getRaisedBy().equals(userId)) {
                list.add(t);
            }
        }
        return list;
    }

    /** A technician's queue: most urgent first, then earliest deadline. */
    public List<Token> tokensAssignedTo(String technicianId) {
        List<Token> list = new ArrayList<>();
        for (Token t : store.getTokens()) {
            if (technicianId.equals(t.getAssignedTo())) {
                list.add(t);
            }
        }
        list.sort(Comparator.comparing((Token t) -> t.getStatus().isFinal() || t.getStatus() == TokenStatus.RESOLVED)
                .thenComparing(t -> t.getPriority().getRank())
                .thenComparing(Token::getSlaDeadline));
        return list;
    }

    public List<Technician> technicians() {
        List<Technician> list = new ArrayList<>();
        for (User u : store.getUsers()) {
            if (u instanceof Technician) {
                list.add((Technician) u);
            }
        }
        return list;
    }

    /** Active token count per technician. */
    public Map<String, Integer> workload() {
        Map<String, Integer> load = new HashMap<>();
        for (Token t : store.getTokens()) {
            if (t.getAssignedTo() != null && t.getStatus().isActiveWork()) {
                load.merge(t.getAssignedTo(), 1, Integer::sum);
            }
        }
        return load;
    }

    public Optional<Token> findToken(String tokenNo) { return store.findToken(tokenNo); }

    public List<HistoryEntry> history(String tokenNo) { return store.getHistory(tokenNo); }

    public List<Comment> comments(String tokenNo) { return store.getComments(tokenNo); }

    public String userName(String userId) {
        if (userId == null) {
            return "-";
        }
        if (SYSTEM_ID.equals(userId)) {
            return "System";
        }
        return store.findUser(userId).map(User::getName).orElse(userId);
    }

    // ------------------------------------------------------------------ helpers

    private Token requireToken(String tokenNo) {
        return store.findToken(tokenNo).orElseThrow(() -> new ValidationException("No token " + tokenNo));
    }

    private static void requireRole(User user, Role role) {
        if (user.getRole() != role) {
            throw new ValidationException("Only the " + role.getLabel() + " can do this");
        }
    }

    private void record(Token token, String actorId, TokenStatus from, TokenStatus to, String remark) {
        store.addHistory(new HistoryEntry(token.getTokenNo(), now(), actorId, from, to, remark));
    }
}
