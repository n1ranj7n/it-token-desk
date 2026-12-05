"""Hand-laid-out UML diagrams drawn with matplotlib: use case, sequence, collaboration, activity."""
from pathlib import Path

from matplotlib.patches import Ellipse, FancyBboxPatch, Polygon, Rectangle, Circle

from draw import (AMBER, AMBER_BG, INDIGO, INDIGO_BG, INK, MUTED, TEAL, TEAL_BG, arrow, box, canvas, couple,
                  polyline, save, stick_figure)

OUT = Path(__file__).resolve().parent.parent / "png"


# ======================================================================= use case diagram
def use_case_diagram():
    fig, ax = canvas(23, 16, scale=0.5)
    ax.add_patch(FancyBboxPatch((3.6, 0.4), 14.5, 14.6, boxstyle="round,pad=0,rounding_size=0.25",
                                fc="#FAFAFA", ec=INK, lw=1.6, zorder=0))
    ax.text(10.85, 14.6, "IT Token Desk", ha="center", fontsize=14, fontweight="bold", color=INK)

    def uc(x, y, text, w=3.9, h=1.0, fc="white"):
        ax.add_patch(Ellipse((x, y), w, h, fc=fc, ec=TEAL, lw=1.5, zorder=3))
        ax.text(x, y, text, ha="center", va="center", fontsize=9.6, color=INK, zorder=4)
        return (x, y, w, h)

    def edge_pt(u, toward):
        import math
        x, y, w, h = u
        dx, dy = toward[0] - x, toward[1] - y
        t = 1 / math.sqrt((dx / (w / 2)) ** 2 + (dy / (h / 2)) ** 2)
        return (x + dx * t, y + dy * t)

    def assoc(actor_pt, u):
        p = edge_pt(u, actor_pt)
        ax.plot([actor_pt[0], p[0]], [actor_pt[1], p[1]], color=INK, lw=1.1, zorder=2)

    def rel(a, b, kind):
        pa, pb = edge_pt(a, (b[0], b[1])), edge_pt(b, (a[0], a[1]))
        arrow(ax, pa, pb, ls="--", style="-|>", ms=11, lw=1.0, color=INK)
        mx, my = (pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2
        ax.text(mx, my + 0.12, f"«{kind}»", ha="center", va="bottom", fontsize=8.5, color=INK, zorder=5,
                bbox=dict(fc="white", ec="none", pad=0.5))

    # actors
    user, emp, tech, mgr = (1.3, 12.3), (1.3, 7.6), (1.3, 2.2), (21.2, 6.6)
    stick_figure(ax, *user, "User", s=1.0)
    ax.text(user[0], user[1] - 0.45, "{abstract}", ha="center", va="top", fontsize=8, color=INK, style="italic")
    stick_figure(ax, *emp, "Employee")
    stick_figure(ax, *tech, "IT Technician")
    stick_figure(ax, *mgr, "IT Manager")
    # generalisation: one trunk with a single hollow triangle into User
    trunk_x = 0.25
    for a in (emp, tech):
        ax.plot([a[0] - 0.35, trunk_x], [a[1] + 0.75, a[1] + 0.75], color=INK, lw=1.1)
    ax.plot([trunk_x, trunk_x], [tech[1] + 0.75, user[1] + 0.75], color=INK, lw=1.1)
    ax.plot([mgr[0], mgr[0]], [mgr[1] + 1.25, 15.6], color=INK, lw=1.1)
    ax.plot([mgr[0], trunk_x], [15.6, 15.6], color=INK, lw=1.1)
    ax.plot([trunk_x, trunk_x], [15.6, user[1] + 0.75], color=INK, lw=1.1)
    arrow(ax, (trunk_x, user[1] + 0.75), (user[0] - 0.33, user[1] + 0.75), style="-|>", ms=16, lw=1.1)
    ax.add_patch(Polygon([(user[0] - 0.33, user[1] + 0.75), (user[0] - 0.55, user[1] + 0.87),
                          (user[0] - 0.55, user[1] + 0.63)], closed=True, fc="white", ec=INK, lw=1.1, zorder=6))
    ax.text(0.4, 15.75, "generalisation: every specific user is a User", fontsize=8.5, color=INK)

    login = uc(6.4, 13.5, "Login")
    comment = uc(6.4, 12.2, "Add Comment")
    for u in (login, comment):
        assoc((user[0] + 0.35, user[1] + 0.75), u)

    raise_ = uc(6.4, 10.6, "Raise Token", fc=TEAL_BG)
    track = uc(6.4, 9.4, "Track My Tokens")
    confirm = uc(6.4, 8.2, "Confirm Fix and Rate")
    reopen = uc(6.4, 7.0, "Reopen Token")
    cancel = uc(6.4, 5.8, "Cancel Token")
    for u in (raise_, track, confirm, reopen, cancel):
        assoc((emp[0] + 0.35, emp[1] + 0.75), u)

    queue = uc(6.4, 4.4, "View Work Queue")
    start = uc(6.4, 3.2, "Start / Resume Work")
    hold = uc(6.4, 2.0, "Put Token On Hold")
    resolve = uc(6.4, 0.95, "Resolve Token")
    for u in (queue, start, hold, resolve):
        assoc((tech[0] + 0.35, tech[1] + 0.75), u)

    prio = uc(11.1, 11.6, "Compute Priority\nand SLA Deadline", w=3.9, h=1.1)
    auto = uc(11.1, 10.0, "Auto-Assign\nTechnician", w=3.6, h=1.1)
    rel(raise_, prio, "include")
    rel(raise_, auto, "include")
    window = uc(11.1, 7.0, "Check Reopen\nWindow", w=3.6, h=1.1)
    rel(reopen, window, "include")

    assign = uc(15.6, 9.6, "Assign / Reassign\nToken", w=3.9, h=1.1)
    sla = uc(15.6, 7.6, "Run SLA Monitor")
    reports = uc(15.6, 5.6, "View Reports")
    users = uc(15.6, 3.6, "Manage Users")
    for u in (assign, sla, reports, users):
        assoc((mgr[0] - 0.35, mgr[1] + 0.75), u)
    esc = uc(10.6, 5.6, "Escalate Token", w=3.6)
    autoclose = uc(11.6, 4.0, "Auto-Close Token", w=3.6)
    unlock = uc(11.1, 1.9, "Unlock Account", w=3.6)
    rel(esc, sla, "extend")
    rel(autoclose, sla, "extend")
    rel(unlock, users, "extend")
    ax.text(17.8, 14.1, "«include»: always performed as part of the base use case\n"
                        "«extend»: performed only when its condition holds",
            ha="right", va="top", fontsize=8.5, color=MUTED)
    return save(fig, OUT / "16_use_case_diagram.png")


# ======================================================================= sequence diagrams
class Seq:
    def __init__(self, title, parts, width=None, step=0.62):
        self.parts = parts  # list of (key, label, is_actor)
        self.gap = 3.3
        self.scale = 0.42
        self.x = {k: 1.7 + i * self.gap for i, (k, _, _) in enumerate(parts)}
        self.width = 1.7 * 2 + (len(parts) - 1) * self.gap
        self.events = []
        self.title = title
        self.step = step

    def call(self, a, b, label):
        self.events.append(("call", a, b, label))

    def ret(self, a, b, label="", keep=False):
        self.events.append(("ret", a, b, label, keep))

    def self_(self, a, label):
        self.events.append(("self", a, label))

    def frame(self, kind, guard, a, b):
        self.events.append(("frame", kind, guard, a, b))

    def else_(self, guard):
        self.events.append(("else", guard))

    def end(self):
        self.events.append(("end",))

    def render(self, name):
        drop = {"call": 1.0, "ret": 0.8, "self": 1.15, "frame": 0.55, "else": 0.45, "end": 0.4}
        height = 3.0 + sum(drop[e[0]] for e in self.events) * self.step
        fig, ax = canvas(self.width, height, scale=self.scale)
        top = height - 1.2
        ax.text(0.3, height - 0.35, self.title, fontsize=12.5, fontweight="bold", color=INK, va="top")
        for k, label, actor in self.parts:
            x = self.x[k]
            if actor:
                stick_figure(ax, x, top - 0.55, label, s=0.55, fs=9.5)
                ytop = top - 1.05
            else:
                box(ax, x, top - 0.3, 3.05, 0.75, "", fc=INDIGO_BG, ec=INDIGO, lw=1.3)
                ax.text(x, top - 0.28, label, ha="center", va="center", fontsize=8.8, color=INK, zorder=5)
                hw = len(label) * 0.25 * 8.8 / 72 / self.scale
                ax.plot([x - hw, x + hw], [top - 0.52, top - 0.52], color=INK, lw=0.8, zorder=5)
                ytop = top - 0.62
            ax.plot([x, x], [ytop, 0.5], color="#94A3B8", lw=1.0, ls=(0, (4, 3)), zorder=1)
        y = top - 1.55
        active = {k: [] for k, _, _ in self.parts}
        frames = []
        num = 0

        def act_x(k, depth=None):
            d = len(active[k]) if depth is None else depth
            return self.x[k] + 0.09 * max(0, d - 1)

        for ev in self.events:
            kind = ev[0]
            if kind == "call":
                _, a, b, label = ev
                num += 1
                xa = act_x(a) + (0.09 if active[a] else 0)
                active[b].append(y)
                xb = act_x(b) - 0.09
                if self.x[b] < self.x[a]:
                    xa, xb = act_x(a) - 0.09, act_x(b) + 0.09
                arrow(ax, (xa, y), (xb, y), lw=1.1, ms=10, z=6)
                ax.text((xa + xb) / 2, y + 0.07, f"{num}: {label}", ha="center", va="bottom", fontsize=8.6, color=INK,
                        zorder=7, bbox=dict(fc="white", ec="none", pad=0.4))
                y -= self.step
            elif kind == "ret":
                _, a, b, label, keep = ev
                if keep:
                    xa = act_x(a)
                    xb = act_x(b) + (0.09 if self.x[b] < self.x[a] else -0.09)
                    xs = xa - 0.09 if self.x[b] < self.x[a] else xa + 0.09
                    arrow(ax, (xs, y), (xb, y), lw=1.0, ls="--", style="->", ms=10, z=6)
                    ax.text((xs + xb) / 2, y + 0.06, label, ha="center", va="bottom", fontsize=8.3, color=INK, zorder=7)
                    y -= self.step * 0.8
                    continue
                start = active[a].pop() if active[a] else y
                xa = self.x[a] + 0.09 * len(active[a])
                ax.add_patch(Rectangle((xa - 0.09, y), 0.18, start - y, fc="white", ec=INK, lw=1.0, zorder=5))
                xb = act_x(b) + (0.09 if self.x[b] < self.x[a] else -0.09)
                xs = xa - 0.09 if self.x[b] < self.x[a] else xa + 0.09
                arrow(ax, (xs, y), (xb, y), lw=1.0, ls="--", style="->", ms=10, z=6)
                if label:
                    ax.text((xs + xb) / 2, y + 0.06, label, ha="center", va="bottom", fontsize=8.3, color=INK, zorder=7,
                            bbox=dict(fc="white", ec="none", pad=0.4))
                y -= self.step * 0.8
            elif kind == "self":
                _, a, label = ev
                num += 1
                x0 = act_x(a) + 0.09
                ax.plot([x0, x0 + 0.55, x0 + 0.55], [y + 0.1, y + 0.1, y - 0.25], color=INK, lw=1.1, zorder=6)
                arrow(ax, (x0 + 0.55, y - 0.25), (x0 + 0.12, y - 0.25), lw=1.1, ms=9, z=6)
                ax.add_patch(Rectangle((x0, y - 0.38), 0.18, 0.3, fc="white", ec=INK, lw=1.0, zorder=7))
                ax.text(x0 + 0.65, y - 0.05, f"{num}: {label}", ha="left", va="center", fontsize=8.6, color=INK, zorder=7,
                        bbox=dict(fc="white", ec="none", pad=0.4))
                y -= self.step * 1.15
            elif kind == "frame":
                _, fk, guard, a, b = ev
                frames.append([fk, guard, a, b, y + 0.32, []])
                y -= self.step * 0.55
            elif kind == "else":
                frames[-1][5].append((y + 0.2, ev[1]))
                y -= self.step * 0.45
            elif kind == "end":
                fk, guard, a, b, ytop, elses = frames.pop()
                depth = len(frames)
                x1 = self.x[a] - 1.35 + depth * 0.15
                x2 = self.x[b] + 1.35 - depth * 0.15
                yb = y + 0.15
                ax.add_patch(Rectangle((x1, yb), x2 - x1, ytop - yb, fc="none", ec=AMBER, lw=1.2, zorder=4))
                ax.add_patch(Polygon([(x1, ytop), (x1 + 0.75, ytop), (x1 + 0.75, ytop - 0.2), (x1 + 0.62, ytop - 0.32),
                                      (x1, ytop - 0.32)], closed=True, fc=AMBER_BG, ec=AMBER, lw=1.0, zorder=5))
                ax.text(x1 + 0.08, ytop - 0.16, fk, fontsize=8.5, fontweight="bold", color=INK, va="center", zorder=6)
                ax.text(x1 + 0.85, ytop - 0.16, f"[{guard}]", fontsize=8.5, color=INK, va="center", zorder=6)
                for ye, g in elses:
                    ax.plot([x1, x2], [ye, ye], color=AMBER, lw=1.0, ls=(0, (5, 3)), zorder=4)
                    ax.text(x1 + 0.1, ye - 0.15, f"[{g}]", fontsize=8.5, color=INK, va="center", zorder=6)
                y -= self.step * 0.4
        return save(fig, OUT / name)


def seq_raise_token():
    s = Seq("Sequence diagram 1: Raise Token", [
        ("E", ":Employee", True), ("D", ":RaiseTokenDialog", False), ("S", ":TokenService", False),
        ("V", ":TokenValidator", False), ("P", ":PriorityCalculator", False), ("A", ":AssignmentEngine", False),
        ("DS", ":DataStore", False)], width=21.5)
    s.call("E", "D", "enter details, click Submit")
    s.call("D", "S", "raiseToken(user, title, desc, category, impact, urgency)")
    s.call("S", "V", "validate(title, desc, category, impact, urgency)")
    s.ret("V", "S", "errors")
    s.frame("alt", "errors not empty", "D", "DS")
    s.ret("S", "D", "throw ValidationException(errors)", keep=True)
    s.call("D", "E", "show errors in red")
    s.ret("E", "D")
    s.else_("input valid")
    s.call("S", "P", "computePriority(impact, urgency)")
    s.ret("P", "S", "priority")
    s.call("S", "P", "computeSlaDeadline(now, priority)")
    s.ret("P", "S", "slaDeadline")
    s.call("S", "DS", "lastTokenSequence(year)")
    s.ret("DS", "S", "n")
    s.self_("S", "new Token(\"TKN-yyyy-\" + (n+1))")
    s.call("S", "DS", "saveToken(token), addHistory(entry)")
    s.ret("DS", "S")
    s.call("S", "A", "selectTechnician(category, technicians, workload)")
    s.ret("A", "S", "technician or null")
    s.frame("opt", "technician != null", "S", "DS")
    s.call("S", "DS", "saveToken(status = ASSIGNED), addHistory(entry)")
    s.ret("DS", "S")
    s.end()
    s.ret("S", "D", "token")
    s.call("D", "E", "show token no, priority, SLA deadline")
    s.ret("E", "D")
    s.end()
    s.ret("D", "E")
    return s.render("19_sequence_raise_token.png")


def seq_resolve_close():
    s = Seq("Sequence diagram 2: Resolve, then Confirm or Reopen", [
        ("T", ":IT Technician", True), ("E", ":Employee", True), ("D", ":TokenDetailDialog", False),
        ("S", ":TokenService", False), ("W", ":WorkflowRules", False), ("DS", ":DataStore", False)], width=18.5)
    s.call("T", "D", "click Mark Resolved, enter note")
    s.call("D", "S", "resolve(tokenNo, technician, note)")
    s.call("S", "W", "isTransitionAllowed(IN_PROGRESS, RESOLVED, TECHNICIAN)")
    s.ret("W", "S", "true")
    s.self_("S", "checkOwnership(token, technician)")
    s.call("S", "DS", "saveToken(status = RESOLVED, resolvedAt = now)")
    s.ret("DS", "S")
    s.ret("S", "D")
    s.ret("D", "T", "status Resolved")
    s.frame("alt", "employee says it is fixed", "E", "DS")
    s.call("E", "D", "Confirm Fixed & Close, rating 4")
    s.call("D", "S", "confirmAndClose(tokenNo, employee, 4)")
    s.call("S", "W", "isTransitionAllowed(RESOLVED, CLOSED, EMPLOYEE)")
    s.ret("W", "S", "true")
    s.call("S", "DS", "saveToken(status = CLOSED, rating = 4)")
    s.ret("DS", "S")
    s.ret("S", "D")
    s.ret("D", "E", "status Closed")
    s.else_("still broken")
    s.call("E", "D", "Reopen, reason")
    s.call("D", "S", "reopen(tokenNo, employee, reason)")
    s.call("S", "W", "canReopen(token, now)")
    s.ret("W", "S", "true (within 7 days, < 2 reopens)")
    s.call("S", "DS", "saveToken(status = REOPENED, new deadline)")
    s.ret("DS", "S")
    s.ret("S", "D")
    s.ret("D", "E", "status Reopened")
    s.end()
    return s.render("20_sequence_resolve_close_reopen.png")


def seq_sla():
    s = Seq("Sequence diagram 3: Run SLA Monitor", [
        ("M", ":IT Manager", True), ("P", ":ManagerPanel", False), ("S", ":TokenService", False),
        ("W", ":WorkflowRules", False), ("C", ":PriorityCalculator", False), ("DS", ":DataStore", False)], width=18.5)
    s.call("M", "P", "click Run SLA Monitor")
    s.call("P", "S", "runSlaMonitor()")
    s.call("S", "DS", "getTokens()")
    s.ret("DS", "S", "tokens")
    s.frame("loop", "for each token t", "S", "DS")
    s.call("S", "W", "isSlaBreached(t, now)")
    s.ret("W", "S", "breached")
    s.frame("alt", "breached", "S", "DS")
    s.call("S", "C", "escalatePriority(t.priority)")
    s.ret("C", "S", "higher priority")
    s.call("S", "DS", "saveToken(escalated = true), addHistory()")
    s.ret("DS", "S")
    s.else_("not breached")
    s.call("S", "W", "shouldAutoClose(t, now)")
    s.ret("W", "S", "close")
    s.frame("opt", "close", "S", "DS")
    s.call("S", "DS", "saveToken(status = CLOSED), addHistory()")
    s.ret("DS", "S")
    s.end()
    s.end()
    s.end()
    s.ret("S", "P", "SlaMonitorResult(escalated, autoClosed)")
    s.call("P", "M", "show escalated and auto-closed token lists")
    s.ret("M", "P")
    s.ret("P", "M")
    return s.render("21_sequence_sla_monitor.png")


# ======================================================================= collaboration diagrams
def collab(name, title, objects, links, w=18, h=10, selfs=()):
    """objects: key -> (x, y, label, actor). links: list of (a, b, [(num_label, 'fwd'|'back')])."""
    sc = 0.6
    fig, ax = canvas(w, h, scale=sc)
    ax.text(0.3, h - 0.35, title, fontsize=12.5, fontweight="bold", color=INK, va="top")

    def anchor(k):
        x, y, _, actor = objects[k]
        return (x, y + (0.55 if actor else 0))

    for a, b, msgs in links:
        pa, pb = anchor(a), anchor(b)
        ax.plot([pa[0], pb[0]], [pa[1], pb[1]], color=INK, lw=1.2, zorder=1)
        for i, (lab, d) in enumerate(msgs):
            side = 1 if i % 2 == 0 else -1
            t = 0.5 if len(msgs) <= 2 else 0.3 + 0.4 * (i // 2) / max(1, (len(msgs) - 1) // 2)
            couple(ax, pa, pb, lab, d, kind="msg", t=t, side=side, gap=0.18, length=0.55, fs=8.4)
    for k, lab in selfs:
        x, y, _, _ = objects[k]
        from matplotlib.patches import Arc
        ax.add_patch(Arc((x - 0.85, y + 0.33), 0.9, 0.9, theta1=0, theta2=180, color=INK, lw=1.2, zorder=2))
        arrow(ax, (x - 1.55, y + 0.95), (x - 1.3, y + 1.05), ms=8, lw=1.0)
        ax.text(x - 1.4, y + 0.85, lab, fontsize=8.4, color=INK, va="bottom", ha="right")
    for k, (x, y, label, actor) in objects.items():
        if actor:
            stick_figure(ax, x, y - 0.1, label, s=0.6, fs=9.5)
        else:
            box(ax, x, y, 3.0, 0.75, "", fc=INDIGO_BG, ec=INDIGO, lw=1.3)
            ax.text(x, y + 0.03, label, ha="center", va="center", fontsize=9.3, color=INK, zorder=5)
            hw = len(label) * 0.25 * 9.3 / 72 / sc
            ax.plot([x - hw, x + hw], [y - 0.2, y - 0.2], color=INK, lw=0.8, zorder=5)
    return save(fig, OUT / name)


def collab_raise_token():
    objects = {
        "E": (1.5, 6.0, ":Employee", True), "D": (5.2, 6.4, ":RaiseTokenDialog", False),
        "S": (10.0, 6.4, ":TokenService", False), "V": (10.0, 9.0, ":TokenValidator", False),
        "P": (15.3, 8.3, ":PriorityCalculator", False), "A": (15.3, 4.4, ":AssignmentEngine", False),
        "DS": (10.0, 2.4, ":DataStore", False),
    }
    links = [
        ("E", "D", [("1: submit details", "fwd"), ("12: show token no", "back")]),
        ("D", "S", [("2: raiseToken(...)", "fwd")]),
        ("S", "V", [("3: validate(...)", "fwd")]),
        ("S", "P", [("5: computePriority(impact, urgency)", "fwd"), ("6: computeSlaDeadline(now, priority)", "fwd")]),
        ("S", "DS", [("7: lastTokenSequence(year)", "fwd"), ("9: saveToken(token), addHistory(entry)", "fwd"),
                     ("11: [technician found] saveToken(assigned)", "fwd")]),
        ("S", "A", [("10: selectTechnician(category, techs, workload)", "fwd")]),
    ]
    p = collab("22_collaboration_raise_token.png",
               "Collaboration diagram 1: Raise Token  (valid input; numbers match sequence diagram 1, message 4 is the error branch)",
               objects, links, w=19, h=10.2, selfs=[("S", "8: new Token(...)")])
    return p


def collab_sla():
    objects = {
        "M": (1.5, 5.4, ":IT Manager", True), "P": (5.4, 5.8, ":ManagerPanel", False),
        "S": (10.2, 5.8, ":TokenService", False), "W": (15.2, 8.0, ":WorkflowRules", False),
        "C": (15.2, 3.6, ":PriorityCalculator", False), "DS": (10.2, 2.0, ":DataStore", False),
    }
    links = [
        ("M", "P", [("1: Run SLA Monitor", "fwd"), ("9: show result", "back")]),
        ("P", "S", [("2: runSlaMonitor()", "fwd")]),
        ("S", "DS", [("3: getTokens()", "fwd"), ("6: [breached] saveToken, addHistory", "fwd"),
                     ("8: [close] saveToken(CLOSED), addHistory", "fwd")]),
        ("S", "W", [("4*: isSlaBreached(t, now)", "fwd"), ("7*: [not breached] shouldAutoClose(t, now)", "fwd")]),
        ("S", "C", [("5: [breached] escalatePriority(p)", "fwd")]),
    ]
    return collab("23_collaboration_sla_monitor.png",
                  "Collaboration diagram 2: Run SLA Monitor  (* = repeated for each token, [ ] = condition; numbers match sequence diagram 3)",
                  objects, links, w=19, h=9.6)


# ======================================================================= activity diagrams
class Activity:
    def __init__(self, title, lanes, w, h, lane_w=5.5, bottom=0.3, scale=1.0):
        self.fig, self.ax = canvas(w, h, scale=scale)
        self.nodes = {}
        self.lane_w = lane_w
        ax = self.ax
        ax.text(0.3, h - 0.3, title, fontsize=12.5, fontweight="bold", color=INK, va="top")
        top = h - 0.9
        for i, name in enumerate(lanes):
            x0 = 0.2 + i * lane_w
            ax.add_patch(Rectangle((x0, bottom), lane_w, top - bottom, fc="#F8FAFC" if i % 2 == 0 else "white",
                                   ec="#94A3B8", lw=1.0, zorder=0))
            ax.add_patch(Rectangle((x0, top - 0.6), lane_w, 0.6, fc="#E2E8F0", ec="#94A3B8", lw=1.0, zorder=0))
            ax.text(x0 + lane_w / 2, top - 0.3, name, ha="center", va="center", fontsize=10.5, fontweight="bold",
                    color=INK)
        self.lane_x = [0.2 + i * lane_w + lane_w / 2 for i in range(len(lanes))]

    def act(self, k, lane, y, text, w=2.6, h=0.72, dx=0.0, fs=9):
        x = self.lane_x[lane] + dx
        box(self.ax, x, y, w, h, text, fc=TEAL_BG, ec=TEAL, lw=1.3, fs=fs, rounded=0.2)
        self.nodes[k] = (x, y, w, h)

    def dec(self, k, lane, y, text="", dx=0.0, label_side="right", s=0.36):
        x = self.lane_x[lane] + dx
        self.ax.add_patch(Polygon([(x, y + s), (x + s, y), (x, y - s), (x - s, y)], closed=True, fc=AMBER_BG, ec=AMBER,
                                  lw=1.3, zorder=3))
        if text:
            if label_side == "right":
                self.ax.text(x + 0.18, y + s + 0.06, text, fontsize=8.4, color=INK, va="bottom", ha="left")
            else:
                self.ax.text(x - 0.18, y + s + 0.06, text, fontsize=8.4, color=INK, va="bottom", ha="right")
        self.nodes[k] = (x, y, 2 * s, 2 * s)

    def start(self, k, lane, y, dx=0.0):
        x = self.lane_x[lane] + dx
        self.ax.add_patch(Circle((x, y), 0.2, fc=INK, ec=INK, zorder=3))
        self.nodes[k] = (x, y, 0.4, 0.4)

    def end(self, k, lane, y, dx=0.0):
        x = self.lane_x[lane] + dx
        self.ax.add_patch(Circle((x, y), 0.24, fc="white", ec=INK, lw=1.4, zorder=3))
        self.ax.add_patch(Circle((x, y), 0.15, fc=INK, ec=INK, zorder=4))
        self.nodes[k] = (x, y, 0.48, 0.48)

    def bar(self, k, x1, x2, y):
        self.ax.add_patch(Rectangle((x1, y - 0.07), x2 - x1, 0.14, fc=INK, ec=INK, zorder=3))
        self.nodes[k] = ((x1 + x2) / 2, y, x2 - x1, 0.14)

    def port(self, k, side, off=0.0):
        x, y, w, h = self.nodes[k]
        return {"t": (x + off, y + h / 2), "b": (x + off, y - h / 2), "l": (x - w / 2, y + off),
                "r": (x + w / 2, y + off)}[side]

    def flow(self, a, b, pa="b", pb="t", via=(), label=None, lpos=0, oa=0.0, ob=0.0):
        p1, p2 = self.port(a, pa, oa), self.port(b, pb, ob)
        pts = [p1] + list(via) + [p2]
        polyline(self.ax, pts, lw=1.2, ms=11)
        if label:
            lx, ly = pts[lpos]
            nx, ny = pts[lpos + 1]
            if abs(nx - lx) > abs(ny - ly):
                self.ax.text(lx + (0.12 if nx > lx else -0.12), ly + 0.08, label, fontsize=8.4, color=INK,
                             ha="left" if nx > lx else "right", va="bottom")
            else:
                self.ax.text(lx + 0.1, ly - 0.12, label, fontsize=8.4, color=INK, ha="left", va="top")

    def save(self, name):
        return save(self.fig, OUT / name)


def activity_lifecycle():
    A = Activity("Activity diagram 1: life of a token (swimlanes)", ["Employee", "System", "IT Technician", "IT Manager"],
                 22.4, 33.6, bottom=4.4, scale=0.33)
    E, S, T, M = 0, 1, 2, 3
    W, H = 4.6, 1.15
    xE, xS, xT, xM = A.lane_x
    A.start("s", E, 31.9)
    A.act("fill", E, 30.5, "Fill in token details\nand submit", w=W, h=H)
    A.act("val", S, 28.9, "Validate details", w=W, h=H)
    A.dec("d1", S, 27.3, "valid?", s=0.45)
    A.act("fix", E, 27.3, "Correct the errors", w=W, h=H)
    A.act("prio", S, 25.7, "Compute priority and\nSLA deadline", w=W, h=H)
    A.act("save", S, 24.1, "Generate token number,\nsave token", w=W, h=H)
    A.bar("f1", xS - 2.5, xS + 2.5, 22.9)
    A.act("hist", S, 21.6, "Record\nhistory entry", w=2.5, h=H, dx=-1.38, fs=8.5)
    A.act("find", S, 21.6, "Find eligible\ntechnician", w=2.5, h=H, dx=1.38, fs=8.5)
    A.bar("j1", xS - 2.5, xS + 2.5, 20.3)
    A.dec("d2", S, 19.1, "technician found?", s=0.45)
    A.act("auto", S, 17.4, "Assign least-loaded\ntechnician", w=W, h=H)
    A.act("man", M, 19.1, "Assign technician\nmanually", w=W, h=H)
    A.act("work", T, 15.6, "Work on the issue\n(hold / resume if blocked)", w=W, h=H)
    A.act("res", T, 13.9, "Resolve with\nresolution note", w=W, h=H)
    A.act("check", E, 12.2, "Check the fix", w=W, h=H)
    A.dec("d4", E, 10.6, "fixed?", s=0.45, label_side="left")
    A.act("rate", E, 8.9, "Confirm and\nrate (1-5)", w=2.4, h=H, dx=-1.4, fs=8.5)
    A.act("reopen", E, 8.9, "Reopen with\nreason", w=2.4, h=H, dx=1.4, fs=8.5)
    A.act("close", S, 7.0, "Close token", w=W, h=H)
    A.end("e", S, 5.5)

    A.flow("s", "fill")
    A.flow("fill", "val", via=[(xE, 28.9)], pa="b", pb="l")
    A.flow("val", "d1")
    A.flow("d1", "fix", pa="l", pb="r", label="[no]")
    A.flow("fix", "fill", pa="l", pb="l", via=[(0.45, 27.3), (0.45, 30.5)])
    A.flow("d1", "prio", label="[yes]")
    A.flow("prio", "save")
    A.flow("save", "f1")
    A.flow("f1", "hist", pa="b", pb="t", oa=-1.38)
    A.flow("f1", "find", pa="b", pb="t", oa=1.38)
    A.flow("hist", "j1", pa="b", pb="t", ob=-1.38)
    A.flow("find", "j1", pa="b", pb="t", ob=1.38)
    A.flow("j1", "d2")
    A.flow("d2", "auto", label="[yes]")
    A.flow("d2", "man", pa="r", pb="l", label="[no]")
    A.flow("auto", "work", pa="b", pb="l", via=[(xS, 15.6)])
    A.flow("man", "work", pa="b", pb="r", via=[(xM, 15.6)])
    A.flow("work", "res")
    A.flow("res", "check", pa="b", pb="r", via=[(xT, 12.2)])
    A.flow("check", "d4")
    A.flow("d4", "rate", pa="l", pb="t", via=[(xE - 1.4, 10.6)], label="[yes]")
    A.flow("d4", "reopen", pa="r", pb="t", via=[(xE + 1.4, 10.6)], label="[no]")
    A.flow("reopen", "work", pa="b", pb="r", via=[(xE + 1.4, 7.85), (xT + 2.6, 7.85), (xT + 2.6, 15.6)])
    A.ax.text(xS - 2.3, 7.95, "[within 7 days and fewer than 2 reopens]", fontsize=8.2, color=INK, va="bottom")
    A.flow("rate", "close", pa="b", pb="l", via=[(xE - 1.4, 7.0)])
    A.flow("close", "e")
    return A.save("27_activity_token_lifecycle.png")


def activity_sla():
    A = Activity("Activity diagram 2: Run SLA Monitor", ["IT Manager", "System"], 13.4, 14.2, lane_w=6.5, bottom=2.7,
                 scale=0.57)
    M, S = 0, 1
    A.start("s", M, 12.6)
    A.act("click", M, 11.6, "Click Run SLA\nMonitor")
    A.act("fetch", S, 10.4, "Fetch all tokens")
    A.dec("more", S, 9.2, "more tokens?")
    A.act("next", S, 8.0, "Take next token")
    A.dec("br", S, 6.8, "deadline passed, clock\nrunning, not escalated?")
    A.act("esc", S, 5.5, "Raise priority one level,\nflag escalated, log history", w=3.3, h=0.85, dx=-1.4)
    A.dec("ac", S, 5.5, "resolved for\n72 h or more?", dx=1.7)
    A.act("cl", S, 4.1, "Close token,\nlog history", w=2.2, dx=1.7)
    A.act("show", M, 9.2, "See escalated and\nauto-closed lists")
    A.end("e", M, 7.9)
    A.flow("s", "click")
    A.flow("click", "fetch", pa="b", pb="l", via=[(A.lane_x[M], 10.4)])
    A.flow("fetch", "more")
    A.flow("more", "next", label="[yes]")
    A.flow("more", "show", pa="l", pb="r", label="[no]")
    A.flow("show", "e")
    A.flow("next", "br")
    A.flow("br", "esc", pa="l", pb="t", via=[(A.lane_x[S] - 1.4, 6.8)], label="[yes]")
    A.flow("br", "ac", pa="r", pb="t", via=[(A.lane_x[S] + 1.7, 6.8)], label="[no]")
    A.flow("ac", "cl", label="[yes]")
    xr = A.lane_x[S] + 3.0
    A.flow("ac", "more", pa="r", pb="r", via=[(xr, 5.5), (xr, 9.2)])
    A.ax.text(xr - 0.1, 5.6, "[no]", fontsize=8.4, ha="right", va="bottom", color=INK)
    A.flow("cl", "more", pa="b", pb="r", via=[(A.lane_x[S] + 1.7, 3.3), (xr, 3.3), (xr, 9.2)])
    A.flow("esc", "more", pa="b", pb="r", via=[(A.lane_x[S] - 1.4, 3.3), (xr, 3.3), (xr, 9.2)])
    return A.save("28_activity_sla_monitor.png")


if __name__ == "__main__":
    for f in (use_case_diagram, seq_raise_token, seq_resolve_close, seq_sla, collab_raise_token, collab_sla,
              activity_lifecycle, activity_sla):
        print(f())
