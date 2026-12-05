"""Structure charts (Structured Design): transaction analysis for the whole system,
transform analysis for Raise Token, and Monitor SLA (iteration and control couples)."""
from pathlib import Path

from matplotlib.patches import Arc, Polygon

from draw import INK, MUTED, TEAL, TEAL_BG, arrow, box, canvas, couple, save

OUT = Path(__file__).resolve().parent.parent / "png"
BW, BH = 2.75, 0.85


def module(ax, x, y, name, lib=False, highlight=False, w=BW):
    box(ax, x, y, w, BH, name, fc=TEAL_BG if highlight else "white", ec=TEAL if highlight else INK, fs=9.5,
        bold=highlight)
    if lib:
        for dx in (-w / 2 + 0.12, w / 2 - 0.12):
            ax.plot([x + dx, x + dx], [y - BH / 2, y + BH / 2], color=INK, lw=1.2, zorder=4)


def call(ax, parent, child, couples=(), start=None):
    """Single straight call line (used where parent and child are vertically aligned)."""
    fan(ax, parent, [(child, couples)])


def fan(ax, parent, children, bus_gap=0.55, sel=False, iterate=False, left_edge=None):
    """Draws calls from parent to children in org-chart style: down to a bus, across, down to each
    child. Couples sit beside each child's vertical drop. couples: (label, 'down'|'up', kind[, side])."""
    px, py = parent
    top = py - BH / 2
    bus = top - bus_gap
    xs = [c[0][0] for c in children]
    start = (px, top)
    if left_edge is not None:
        # leave the parent from its left side and run a bus at the parent's own height
        bus = py
        ax.plot([min(xs), left_edge], [bus, bus], color=INK, lw=1.2, zorder=2)
        for (cx, cy), cps in children:
            p1, p2 = (cx, bus), (cx, cy + BH / 2)
            arrow(ax, p1, p2, lw=1.2, ms=11)
            rights = [c for c in cps if (c[3] if len(c) > 3 else 1) == 1]
            lefts = [c for c in cps if (c[3] if len(c) > 3 else 1) == -1]
            for group, side, ts in ((rights, 1, (0.45, 0.72, 0.9)), (lefts, -1, (0.72, 0.9, 0.45))):
                for i, c in enumerate(group):
                    couple(ax, p1, p2, c[0], "fwd" if c[1] == "down" else "back", kind=c[2], t=ts[i % 3],
                           side=side, gap=0.17, length=0.36)
        return
    if sel:
        d_end = diamond(ax, px, top)
        start = d_end
    ax.plot([start[0], start[0]], [start[1], bus], color=INK, lw=1.2, zorder=2)
    if len(children) > 1 or xs[0] != px:
        ax.plot([min(xs + [px]), max(xs + [px])], [bus, bus], color=INK, lw=1.2, zorder=2)
    if iterate:
        loop(ax, px, bus + 0.05, w=1.3)
    for (cx, cy), cps in children:
        p1, p2 = (cx, bus), (cx, cy + BH / 2)
        arrow(ax, p1, p2, lw=1.2, ms=11)
        rights = [c for c in cps if (c[3] if len(c) > 3 else 1) == 1]
        lefts = [c for c in cps if (c[3] if len(c) > 3 else 1) == -1]
        for group, side, ts in ((rights, 1, (0.28, 0.62, 0.9)), (lefts, -1, (0.62, 0.9, 0.28))):
            for i, c in enumerate(group):
                couple(ax, p1, p2, c[0], "fwd" if c[1] == "down" else "back", kind=c[2], t=ts[i % 3],
                       side=side, gap=0.17, length=0.36)


def diamond(ax, x, y, s=0.17):
    ax.add_patch(Polygon([(x, y), (x + s, y - s), (x, y - 2 * s), (x - s, y - s)], closed=True,
                         fc="white", ec=INK, lw=1.2, zorder=5))
    return (x, y - 2 * s)


def loop(ax, x, y, w=1.8):
    ax.add_patch(Arc((x, y), w, 0.55, theta1=200, theta2=340, color=INK, lw=1.2, zorder=5))
    arrow(ax, (x + w / 2 * 0.94 - 0.03, y - 0.1), (x + w / 2 * 0.94 + 0.03, y - 0.07), ms=9)


def legend(ax, x, y):
    ax.text(x, y, "Legend", fontsize=9, fontweight="bold", color=INK)
    couple(ax, (x, y - 0.3), (x + 1, y - 0.3), "", "fwd", kind="data", side=1, gap=0, length=0.42)
    ax.text(x + 0.9, y - 0.33, "data couple", fontsize=8.5, color=INK, va="center")
    couple(ax, (x, y - 0.65), (x + 1, y - 0.65), "", "fwd", kind="control", side=1, gap=0, length=0.42)
    ax.text(x + 0.9, y - 0.68, "control couple (flag)", fontsize=8.5, color=INK, va="center")
    box(ax, x + 0.35, y - 1.1, 0.7, 0.3, "", fs=7)
    for dx in (-0.25, 0.25):
        ax.plot([x + 0.35 + dx, x + 0.35 + dx], [y - 1.25, y - 0.95], color=INK, lw=1, zorder=5)
    ax.text(x + 0.9, y - 1.1, "library (predefined) module", fontsize=8.5, color=INK, va="center")
    diamond(ax, x + 0.35, y - 1.38, s=0.11)
    ax.text(x + 0.9, y - 1.5, "selection (transaction centre)", fontsize=8.5, color=INK, va="center")
    ax.add_patch(Arc((x + 0.35, y - 1.85), 0.7, 0.3, theta1=200, theta2=340, color=INK, lw=1.1))
    ax.text(x + 0.9, y - 1.95, "iteration (repeated call)", fontsize=8.5, color=INK, va="center")


def transaction_chart():
    fig, ax = canvas(26, 11, scale=0.46)
    root = (13.0, 10.0)
    module(ax, *root, "IT Token Desk\n(Main)", highlight=True, w=2.6)
    y1 = 7.2
    auth, cmd = (2.2, y1), (5.4, y1)
    trans = [((8.6, y1), "Raise Token", [("token-details", "down", "data", 1), ("token-confirmation", "up", "data", -1)]),
             ((11.8, y1), "Assign Token", [("token-no,\ntechnician-id", "down", "data", 1)]),
             ((15.0, y1), "Process Token", [("token-no, action", "down", "data", 1), ("token-status", "up", "data", -1)]),
             ((18.2, y1), "Monitor SLA", [("sla-monitor-result", "up", "data", 1)]),
             ((21.4, y1), "Generate Reports", [("management-report", "up", "data", 1)]),
             ((24.3, y1), "Manage Users", [("user-request", "down", "data", 1), ("user-response", "up", "data", -1)])]
    module(ax, *auth, "Authenticate User")
    module(ax, *cmd, "Get User Command")
    for pos, name, _ in trans:
        module(ax, *pos, name)
    # afferent calls go to a separate bus on the left; the transaction modules hang off the selection diamond
    fan(ax, root, [(auth, [("login-credentials", "down", "data", 1), ("user-record", "up", "data", -1),
                                              ("login-ok", "up", "control", 1)]),
                                       (cmd, [("role", "down", "data", 1), ("command", "up", "data", -1)])],
        left_edge=root[0] - 1.3)
    fan(ax, root, [(p, c) for p, _, c in trans], bus_gap=0.6, sel=True)

    y2 = 3.9
    fp, vp, up = (1.6, y2), (4.8, y2), (8.0, y2)
    module(ax, *fp, "Find User Account")
    module(ax, *vp, "Verify Password")
    module(ax, *up, "Update Failed\nAttempts")
    fan(ax, auth, [(fp, [("user-id", "down", "data", 1), ("user-record", "up", "data", -1)]),
                   (vp, [("password,\nuser-record", "down", "data", 1), ("match", "up", "control", -1)]),
                   (up, [("user-record", "down", "data", 1), ("locked", "up", "control", -1)])])
    y3 = 1.1
    module(ax, 1.6, y3, "DataStore", lib=True)
    module(ax, 4.8, y3, "PasswordHasher", lib=True)
    call(ax, fp, (1.6, y3), [("user-id", "down", "data", 1), ("user-record", "up", "data", -1)])
    call(ax, vp, (4.8, y3), [("password, salt", "down", "data", 1), ("hash", "up", "data", -1)])

    ax.text(0.3, 10.65, "Structure chart 1: overall system (transaction analysis)", fontsize=13, fontweight="bold", color=INK)
    ax.text(10.0, 4.6, "The command chosen on the dashboard selects one transaction module\n(diamond = transaction "
                       "centre). Authenticate User is factored here;\nRaise Token and Monitor SLA are factored on charts 2 and 3.",
            fontsize=10, color=MUTED, va="top", linespacing=1.5)
    legend(ax, 20.5, 3.6)
    return save(fig, OUT / "11_structure_chart_transaction_analysis.png")


def transform_chart():
    fig, ax = canvas(26, 11, scale=0.46)
    root = (12.5, 10.0)
    module(ax, *root, "Raise Token", highlight=True)
    y1 = 7.2
    aff = (3.0, y1)
    c1, c2, c3 = (8.6, y1), (11.8, y1), (15.0, y1)
    e1, e2, e3 = (18.4, y1), (21.6, y1), (24.6, y1)
    for p, n in ((aff, "Get Valid\nToken Details"), (c1, "Compute Priority"), (c2, "Compute SLA\nDeadline"),
                 (c3, "Generate Token\nNumber"), (e1, "Store Token"), (e2, "Auto-Assign\nToken"),
                 (e3, "Display\nConfirmation")):
        module(ax, *p, n, w=2.75 if p != e3 else 2.5)
    fan(ax, root, [
        (aff, [("valid-token-details", "up", "data", 1), ("valid", "up", "control", -1)]),
        (c1, [("impact, urgency", "down", "data", 1), ("priority", "up", "data", -1)]),
        (c2, [("created-at, priority", "down", "data", 1), ("sla-deadline", "up", "data", -1)]),
        (c3, [("year", "down", "data", 1), ("token-no", "up", "data", -1)]),
        (e1, [("token-record", "down", "data", 1)]),
        (e2, [("token-no, category", "down", "data", 1), ("technician-id", "up", "data", -1)]),
        (e3, [("token-acknowledgement", "down", "data", -1)]),
    ])
    y2 = 3.9
    rd, vd = (1.6, y2), (4.8, y2)
    module(ax, *rd, "Read Token Details")
    module(ax, *vd, "Validate Token\nDetails")
    fan(ax, aff, [(rd, [("token-details", "up", "data", 1)]),
                  (vd, [("token-details", "down", "data", 1), ("errors", "up", "data", -1), ("valid", "up", "control", 1)])])
    wt, wh, st = (17.0, y2), (20.2, y2), (23.4, y2)
    module(ax, *wt, "Write Token\nRecord")
    module(ax, *wh, "Record History")
    module(ax, *st, "Select Technician")
    fan(ax, e1, [(wt, [("token-record", "down", "data", 1)]), (wh, [("history-entry", "down", "data", 1)])])
    call(ax, e2, (21.6, y2 + 0.0) if False else st, [("category, technicians,\nworkload", "down", "data", 1),
                                                    ("technician", "up", "data", -1)])
    module(ax, 18.6, 1.1, "DataStore", lib=True)
    fan(ax, wt, [((18.6, 1.1), [("token-record", "down", "data", 1)])])
    fan(ax, wh, [((18.6, 1.1), [])])

    for x, lbl in ((3.3, "AFFERENT BRANCH (input)"), (11.7, "CENTRAL TRANSFORM (processing)"), (22.5, "EFFERENT BRANCH (output)")):
        ax.text(x, 0.3, lbl, ha="center", fontsize=9, color=INK, fontweight="bold")
    ax.plot([6.6, 6.6], [0.6, 8.5], color="#CBD5E1", lw=1, ls="--", zorder=0)
    ax.plot([16.75, 16.75], [5.2, 8.5], color="#CBD5E1", lw=1, ls="--", zorder=0)
    ax.text(0.3, 10.65, "Structure chart 2: Raise Token (transform analysis of DFD 2.0)", fontsize=13,
            fontweight="bold", color=INK)
    legend(ax, 8.5, 3.0)
    return save(fig, OUT / "12_structure_chart_raise_token_transform.png")


def sla_chart():
    fig, ax = canvas(17, 8.2, scale=0.62)
    root = (8.5, 7.1)
    module(ax, *root, "Monitor SLA", highlight=True)
    y1 = 4.4
    f, e, a, s = (2.0, y1), (6.2, y1), (10.6, y1), (14.8, y1)
    module(ax, *f, "Fetch Open Tokens")
    module(ax, *e, "Check SLA Breach")
    module(ax, *a, "Check Auto-Close")
    module(ax, *s, "Display Result")
    fan(ax, root, [(f, [("tokens", "up", "data", 1)]),
                   (e, [("token, now", "down", "data", 1), ("breached", "up", "control", -1)]),
                   (a, [("token, now", "down", "data", 1), ("close", "up", "control", -1)]),
                   (s, [("escalated-list,\nclosed-list", "down", "data", 1)])], iterate=True)
    module(ax, 6.2, 1.4, "Escalate Token")
    module(ax, 10.6, 1.4, "Close Token")
    call(ax, e, (6.2, 1.4), [("token", "down", "data", 1)])
    call(ax, a, (10.6, 1.4), [("token", "down", "data", 1)])
    ax.text(0.3, 7.85, "Structure chart 3: Monitor SLA (the curved arrow = repeated for every token; flags returned)",
            fontsize=13, fontweight="bold", color=INK)
    return save(fig, OUT / "13_structure_chart_monitor_sla.png")


if __name__ == "__main__":
    print(transaction_chart())
    print(transform_chart())
    print(sla_chart())
