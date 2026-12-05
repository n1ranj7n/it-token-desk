"""Single source of truth for the structured-analysis model (DFDs + data dictionary).

The DFD drawings and the data dictionary table in the report are both generated from this file,
and check_consistency() verifies that every data flow on every DFD is defined in the dictionary
and that each level-2 diagram balances with its parent bubble on level 1.
"""

EMP, TECH, MGR = "Employee", "IT Technician", "IT Manager"
D1, D2, D3, D4 = "D1 Users", "D2 Tokens", "D3 Token History", "D4 Comments"
EXTERNALS = [EMP, TECH, MGR]
STORES = [D1, D2, D3, D4]

# ---------------------------------------------------------------- context diagram (level 0)
CONTEXT = [
    (EMP, "0", "login-credentials"), (EMP, "0", "token-details"), (EMP, "0", "token-action"), (EMP, "0", "comment"),
    ("0", EMP, "login-status"), ("0", EMP, "token-confirmation"), ("0", EMP, "token-status"),
    (TECH, "0", "login-credentials"), (TECH, "0", "status-update"), (TECH, "0", "comment"),
    ("0", TECH, "login-status"), ("0", TECH, "work-queue"), ("0", TECH, "token-status"),
    (MGR, "0", "login-credentials"), (MGR, "0", "assignment-request"), (MGR, "0", "sla-check-request"),
    (MGR, "0", "report-request"), (MGR, "0", "user-request"),
    ("0", MGR, "login-status"), ("0", MGR, "sla-monitor-result"), ("0", MGR, "management-report"),
    ("0", MGR, "user-response"),
]

# ---------------------------------------------------------------- level 1
L1_PROCESSES = {
    "1.0": "Authenticate User",
    "2.0": "Raise Token",
    "3.0": "Assign Token",
    "4.0": "Process Token",
    "5.0": "Monitor SLA",
    "6.0": "Generate Reports",
    "7.0": "Manage Users",
}

L1 = [
    (EMP, "1.0", "login-credentials"), (TECH, "1.0", "login-credentials"), (MGR, "1.0", "login-credentials"),
    ("1.0", EMP, "login-status"), ("1.0", TECH, "login-status"), ("1.0", MGR, "login-status"),
    (D1, "1.0", "user-record"), ("1.0", D1, "login-attempt-update"),

    (EMP, "2.0", "token-details"), ("2.0", EMP, "token-confirmation"),
    (D1, "2.0", "user-record"), (D2, "2.0", "last-token-no"),
    ("2.0", D2, "token-record"), ("2.0", D3, "history-entry"), ("2.0", "3.0", "new-token"),

    (D1, "3.0", "technician-records"), (D2, "3.0", "open-tokens"), (MGR, "3.0", "assignment-request"),
    ("3.0", D2, "assignment"), ("3.0", D3, "history-entry"), ("3.0", TECH, "work-queue"),

    (TECH, "4.0", "status-update"), (EMP, "4.0", "token-action"),
    (EMP, "4.0", "comment"), (TECH, "4.0", "comment"),
    (D2, "4.0", "token-record"), ("4.0", D2, "token-update"), ("4.0", D3, "history-entry"),
    ("4.0", D4, "comment-record"), ("4.0", EMP, "token-status"), ("4.0", TECH, "token-status"),

    (MGR, "5.0", "sla-check-request"), (D2, "5.0", "open-tokens"),
    ("5.0", D2, "sla-update"), ("5.0", D3, "history-entry"), ("5.0", MGR, "sla-monitor-result"),

    (MGR, "6.0", "report-request"), (D2, "6.0", "all-tokens"), (D1, "6.0", "technician-records"),
    ("6.0", MGR, "management-report"),

    (MGR, "7.0", "user-request"), (D1, "7.0", "user-record"), ("7.0", D1, "account-update"),
    ("7.0", MGR, "user-response"),
]

# ---------------------------------------------------------------- level 2 (one per level-1 bubble)
USER = "Employee / IT Technician /\nIT Manager"

L2 = {
    "1.0": {
        "processes": {"1.1": "Find User Account", "1.2": "Check Account State", "1.3": "Verify Password",
                      "1.4": "Update Failed Attempts", "1.5": "Report Login Result"},
        "flows": [
            (USER, "1.1", "login-credentials"), (D1, "1.1", "user-record"),
            ("1.1", "1.2", "account-found"), ("1.1", "1.5", "login-error"),
            ("1.2", "1.3", "active-account"), ("1.2", "1.5", "login-error"),
            ("1.3", "1.4", "password-mismatch"), ("1.3", "1.5", "verified-user"),
            ("1.4", D1, "login-attempt-update"), ("1.4", "1.5", "login-error"),
            ("1.5", D1, "login-attempt-update"), ("1.5", USER, "login-status"),
        ],
    },
    "2.0": {
        "processes": {"2.1": "Validate Token Details", "2.2": "Compute Priority", "2.3": "Compute SLA Deadline",
                      "2.4": "Generate Token Number", "2.5": "Store Token"},
        "flows": [
            (EMP, "2.1", "token-details"), ("2.1", EMP, "validation-errors"),
            ("2.1", "2.2", "impact + urgency"), ("2.1", "2.5", "valid-token-details"),
            ("2.2", "2.3", "priority"), ("2.2", "2.5", "priority"),
            ("2.3", "2.5", "sla-deadline"),
            (D2, "2.4", "last-token-no"), ("2.4", "2.5", "token-no"),
            (D1, "2.5", "user-record"),
            ("2.5", D2, "token-record"), ("2.5", D3, "history-entry"),
            ("2.5", "3.0", "new-token"), ("2.5", EMP, "token-acknowledgement"),
        ],
    },
    "3.0": {
        "processes": {"3.1": "Find Eligible Technicians", "3.2": "Compute Workload",
                      "3.3": "Select Least-Loaded Technician", "3.4": "Record Assignment"},
        "flows": [
            ("2.0", "3.1", "new-token"), (D1, "3.1", "technician-records"),
            ("3.1", "3.3", "eligible-technicians"),
            (D2, "3.2", "open-tokens"), ("3.2", "3.3", "workload-list"),
            ("3.3", "3.4", "selected-technician"),
            (MGR, "3.4", "assignment-request"),
            ("3.4", D2, "assignment"), ("3.4", D3, "history-entry"), ("3.4", TECH, "work-queue"),
        ],
    },
    "4.0": {
        "processes": {"4.1": "Check Permission", "4.2": "Check Reopen Window",
                      "4.3": "Update Token Status", "4.4": "Record Comment"},
        "flows": [
            (TECH, "4.1", "status-update"), (EMP, "4.1", "token-action"), (D2, "4.1", "token-record"),
            ("4.1", "4.2", "reopen-request"), ("4.1", "4.3", "permitted-action"),
            (D2, "4.2", "token-record"), ("4.2", "4.3", "permitted-action"),
            ("4.3", D2, "token-update"), ("4.3", D3, "history-entry"),
            ("4.3", EMP, "token-status"), ("4.3", TECH, "token-status"),
            (EMP, "4.4", "comment"), (TECH, "4.4", "comment"), ("4.4", D4, "comment-record"),
        ],
    },
    "5.0": {
        "processes": {"5.1": "Fetch Open Tokens", "5.2": "Check SLA Breach", "5.3": "Escalate Token",
                      "5.4": "Auto-Close Resolved Tokens", "5.5": "Summarise Result"},
        "flows": [
            (MGR, "5.1", "sla-check-request"), (D2, "5.1", "open-tokens"),
            ("5.1", "5.2", "running-tokens"), ("5.1", "5.4", "resolved-tokens"),
            ("5.2", "5.3", "breached-tokens"),
            ("5.3", D2, "escalation-update"), ("5.3", D3, "history-entry"), ("5.3", "5.5", "escalated-list"),
            ("5.4", D2, "closure-update"), ("5.4", D3, "history-entry"), ("5.4", "5.5", "closed-list"),
            ("5.5", MGR, "sla-monitor-result"),
        ],
    },
    "6.0": {
        "processes": {"6.1": "Fetch Tokens", "6.2": "Compute Statistics",
                      "6.3": "Compute Technician Workload", "6.4": "Format Report"},
        "flows": [
            (MGR, "6.1", "report-request"), (D2, "6.1", "all-tokens"),
            ("6.1", "6.2", "all-tokens"), ("6.1", "6.3", "all-tokens"),
            (D1, "6.3", "technician-records"),
            ("6.2", "6.4", "token-statistics"), ("6.3", "6.4", "workload-summary"),
            ("6.4", MGR, "management-report"),
        ],
    },
    "7.0": {
        "processes": {"7.1": "Validate User Details", "7.2": "Create Account",
                      "7.3": "Change Account State", "7.4": "List Users"},
        "flows": [
            (MGR, "7.1", "user-details"), (D1, "7.1", "user-record"),
            ("7.1", "7.2", "valid-user-details"), ("7.1", MGR, "validation-errors"),
            ("7.2", D1, "account-update"),
            (MGR, "7.3", "account-command"), ("7.3", D1, "account-update"),
            (D1, "7.4", "user-record"), ("7.4", MGR, "user-response"),
        ],
    },
}

# For balancing: a level-2 flow may be a component of a level-1 flow (defined by a selection
# or composition in the data dictionary).
COMPONENT_OF = {
    "validation-errors": ["token-confirmation", "user-response"],
    "token-acknowledgement": ["token-confirmation"],
    "user-details": ["user-request"],
    "account-command": ["user-request"],
    "escalation-update": ["sla-update"],
    "closure-update": ["sla-update"],
}

# ---------------------------------------------------------------- data dictionary
# Notation (Rajib Mall): + composed of, [a | b] selection, {x} iteration, (x) optional, /* */ comment
DD = [
    ("login-credentials", "user-id + password", "Entered on the login screen"),
    ("user-id", "{lowercase-letter | digit}*", "3-15 characters, starts with a letter, e.g. emp01"),
    ("password", "{character}*", "At least 6 characters; never stored in plain text"),
    ("login-status", "[login-success + role-dashboard | login-error]", "Result shown on the login screen"),
    ("login-error", "[unknown-user | account-deactivated | account-locked | incorrect-password + attempts-left]", ""),
    ("account-found", "user-record + password", "Internal to 1.0"),
    ("active-account", "user-record + password", "Account that is active and not locked"),
    ("password-mismatch", "user-id", "Triggers the failed-attempt counter"),
    ("verified-user", "user-record", ""),
    ("login-attempt-update", "user-id + failed-attempts + locked", "Written to D1"),
    ("user-record", "user-id + name + role + department + password-hash + salt + failed-attempts + locked + active + (skills)", "One row of D1 Users"),
    ("role", "[EMPLOYEE | TECHNICIAN | IT_MANAGER]", ""),
    ("department", "[HR | SALES | FINANCE | OPERATIONS | MARKETING | IT]", ""),
    ("skills", "{category}", "Only for technicians"),
    ("token-details", "title + description + category + impact + urgency + raiser-id", "Entered on the Raise Token form"),
    ("title", "{character}*", "5-100 characters after trimming"),
    ("description", "{character}*", "10-1000 characters after trimming"),
    ("category", "[HARDWARE | SOFTWARE | NETWORK | ACCOUNT_ACCESS | EMAIL | PRINTER | OTHER]", ""),
    ("impact", "[1 | 2 | 3]", "1 = only me, 2 = my team, 3 = whole department"),
    ("urgency", "[1 | 2 | 3]", "1 = can wait, 2 = soon, 3 = work has stopped"),
    ("impact + urgency", "impact + urgency", "Passed from 2.1 to 2.2"),
    ("valid-token-details", "token-details", "token-details that passed validation"),
    ("validation-errors", "{error-message}", "Shown in red on the form"),
    ("priority", "[P1 | P2 | P3 | P4]", "From score = impact x urgency: 9 P1, 6 P2, 3-4 P3, 1-2 P4"),
    ("sla-deadline", "date + time", "created-at + 4 / 8 / 24 / 48 hours for P1 / P2 / P3 / P4"),
    ("last-token-no", "token-no", "Highest number used this year"),
    ("token-no", "\"TKN-\" + year + \"-\" + sequence", "e.g. TKN-2026-0007"),
    ("token-record", "token-no + title + description + category + department + raiser-id + impact + urgency + created-at + priority + status + (assigned-to) + sla-deadline + (resolved-at) + (closed-at) + escalated + (resolution-note) + (hold-reason) + rating + reopen-count", "One row of D2 Tokens"),
    ("status", "[NEW | ASSIGNED | IN_PROGRESS | ON_HOLD | RESOLVED | REOPENED | CLOSED | CANCELLED]", "See the state chart"),
    ("token-confirmation", "[token-acknowledgement | validation-errors]", "Reply to the employee after Raise Token"),
    ("token-acknowledgement", "token-no + priority + sla-deadline + (assigned-to)", ""),
    ("new-token", "token-no + category", "Hands the token to 3.0 for auto-assignment"),
    ("history-entry", "token-no + timestamp + actor-id + (from-status) + to-status + remark", "One row of D3 Token History"),
    ("technician-records", "{user-record}", "Users whose role is TECHNICIAN"),
    ("open-tokens", "{token-record}", "Tokens whose status is not Closed or Cancelled"),
    ("eligible-technicians", "{user-record}", "Active, unlocked and skilled in the token's category"),
    ("workload-list", "{user-id + active-token-count}", "Active = Assigned, In Progress, On Hold, Reopened"),
    ("selected-technician", "[user-id | none]", "none: the token waits for the IT Manager"),
    ("assignment-request", "token-no + technician-id", "Manual assignment or reassignment"),
    ("assignment", "token-no + assigned-to + status", "Status becomes ASSIGNED"),
    ("work-queue", "{token-record}", "Technician's tokens sorted by priority, then deadline"),
    ("status-update", "token-no + [start-work | put-on-hold + hold-reason | resolve + resolution-note]", "From the technician"),
    ("token-action", "token-no + [confirm-close + rating | reopen + reason | cancel + (reason)]", "From the employee"),
    ("rating", "[1 | 2 | 3 | 4 | 5]", ""),
    ("reopen-request", "token-no + reason", "Only allowed within 7 days, at most twice"),
    ("permitted-action", "token-no + new-status + remark", "An action that passed all checks"),
    ("token-update", "token-no + status + (resolved-at) + (resolution-note) + (rating) + (closed-at) + (reopen-count)", "Written to D2"),
    ("token-status", "[token-record | rejection-message]", "Shown in the token window"),
    ("comment", "token-no + author-id + text", "text: 1-500 characters"),
    ("comment-record", "token-no + author-id + text + timestamp", "One row of D4 Comments"),
    ("sla-check-request", "/* button press: Run SLA Monitor */", ""),
    ("running-tokens", "{token-record}", "Status New, Assigned, In Progress or Reopened"),
    ("resolved-tokens", "{token-record}", "Status Resolved"),
    ("breached-tokens", "{token-record}", "now > sla-deadline and not already escalated"),
    ("sla-update", "[escalation-update | closure-update]", "Written to D2 by 5.0"),
    ("escalation-update", "token-no + escalated + priority", "Priority raised by one level"),
    ("closure-update", "token-no + status + closed-at", "Status becomes CLOSED after 72 h resolved"),
    ("escalated-list", "{token-no}", ""),
    ("closed-list", "{token-no}", ""),
    ("sla-monitor-result", "escalated-list + closed-list", "Shown to the IT Manager"),
    ("report-request", "/* opening the Reports tab or pressing Refresh */", ""),
    ("all-tokens", "{token-record}", ""),
    ("token-statistics", "count-by-status + count-by-department + count-by-category + sla-compliance-percent + average-resolution-hours + escalated-count", ""),
    ("workload-summary", "{technician-name + skills + active-tokens + resolved-tokens + average-rating}", ""),
    ("management-report", "token-statistics + workload-summary", "Reports tab"),
    ("user-request", "[user-details | account-command]", ""),
    ("user-details", "role + user-id + name + department + password + (skills)", "Add User form"),
    ("valid-user-details", "user-details", "Passed validation"),
    ("account-command", "user-id + [unlock | activate | deactivate]", ""),
    ("account-update", "user-record", "Written to D1"),
    ("user-response", "[{user-record} | validation-errors]", "Users tab"),
    # data stores
    ("D1 Users", "{user-record}", "File users.tsv"),
    ("D2 Tokens", "{token-record}", "File tokens.tsv"),
    ("D3 Token History", "{history-entry}", "File history.tsv (audit trail)"),
    ("D4 Comments", "{comment-record}", "File comments.tsv"),
]

STORE_NAMES = set(STORES)


def dd_names():
    return {n for n, _, _ in DD}


def check_consistency():
    problems = []
    names = dd_names()
    all_flows = CONTEXT + L1 + [f for d in L2.values() for f in d["flows"]]
    for s, d, label in all_flows:
        if label not in names:
            problems.append(f"flow '{label}' ({s} -> {d}) missing from data dictionary")
    # context <-> level 1 balancing (external flows only)
    ctx = {(s if s != "0" else "SYS", d if d != "0" else "SYS", l) for s, d, l in CONTEXT}
    l1ext = set()
    for s, d, l in L1:
        if s in EXTERNALS:
            l1ext.add((s, "SYS", l))
        if d in EXTERNALS:
            l1ext.add(("SYS", d, l))
    if ctx != l1ext:
        problems.append(f"context/L1 imbalance: only in context {ctx - l1ext}, only in L1 {l1ext - ctx}")
    # level 1 <-> level 2 balancing per bubble
    for pid, d in L2.items():
        parent_in = {l for s, t, l in L1 if t == pid}
        parent_out = {l for s, t, l in L1 if s == pid}
        inner = set(d["processes"])
        child_in = {l for s, t, l in d["flows"] if t in inner and s not in inner}
        child_out = {l for s, t, l in d["flows"] if s in inner and t not in inner}

        parent_all = parent_in | parent_out

        def lift(labels):
            out = set()
            for l in labels:
                if l in parent_all:
                    out.add(l)
                else:
                    out.update(c for c in COMPONENT_OF.get(l, [l]) if c in parent_all or l not in COMPONENT_OF)
            return out
        ci, co = lift(child_in), lift(child_out)
        if ci != parent_in:
            problems.append(f"{pid} inputs differ: parent {sorted(parent_in)} child {sorted(ci)}")
        if co != parent_out:
            problems.append(f"{pid} outputs differ: parent {sorted(parent_out)} child {sorted(co)}")
    return problems


if __name__ == "__main__":
    p = check_consistency()
    print("\n".join(p) if p else "Consistent: all flows defined, all levels balanced")
