"""Graphviz-drawn diagrams: life cycle model, functional decomposition, class diagrams,
state chart diagrams and the control flow graphs used for white-box testing."""
import subprocess
from pathlib import Path

import spec

OUT = Path(__file__).resolve().parent.parent / "png"
SRC = Path(__file__).resolve().parent / "dot"
FONT = "Liberation Serif"
CLASS_PT = 12
INK = "#1E293B"




def black_text(dot):
    """Document rule: every word in a diagram is black (shapes and lines may keep their colours)."""
    import re as _re
    dot = _re.sub(r'fontcolor="#[0-9A-Fa-f]{6}"', 'fontcolor="black"', dot)
    dot = dot.replace("fontcolor=white", "fontcolor=black")
    return dot

def monochrome(dot):
    """Document rule: black only, Times-style font. Fills become white, every line and text black."""
    import re as _re
    dot = _re.sub(r'(fillcolor|BGCOLOR)="#[0-9A-Fa-f]{6}"', r'\1="white"', dot)
    dot = _re.sub(r'(fontcolor|color|COLOR)="#[0-9A-Fa-f]{6}"', r'\1="black"', dot)
    dot = dot.replace("fontcolor=white", "fontcolor=black")
    dot = dot.replace('"Liberation Serif Bold"', '"Liberation Serif Bold"').replace('FACE="Inter"', 'FACE="Liberation Serif"')
    dot = dot.replace('fontname="Liberation Serif"', 'fontname="Liberation Serif"')
    return dot

def render(name, dot, engine="dot", dpi=170):
    p = SRC / f"{name}.dot"
    p.write_text(dot)
    subprocess.run([engine, "-Tpng", f"-Gdpi={dpi}", str(p), "-o", str(OUT / f"{name}.png")], check=True)
    return OUT / f"{name}.png"


# ------------------------------------------------------------------ life cycle model
def lifecycle():
    phases = [
        ("Feasibility Study", "Feasibility note\n(problem, scope, cost)"),
        ("Requirements Analysis\nand Specification", "SRS document"),
        ("Design", "DFDs, structure charts,\nUML diagrams"),
        ("Coding and\nUnit Testing", "Java source code,\nJUnit tests"),
        ("Integration and\nSystem Testing", "Test report,\nworking GUI"),
        ("Maintenance", "Change requests,\nnew versions"),
    ]
    lines = ['digraph G { graph [splines=true pad=0.4 outputorder=edgesfirst];',
             f'node [fontname="{FONT}" fontsize=16];', f'edge [fontname="{FONT}" fontsize=13];']
    for i, (name, out) in enumerate(phases):
        x, y = i * 3.05, -i * 1.35
        lab = name.replace("\n", "\\n")
        lines.append(f'p{i} [shape=box style="rounded,filled" fillcolor="#E8F5F2" color="#0F766E" penwidth=1.8 '
                     f'width=2.85 height=0.95 fixedsize=true label="{lab}" pos="{x},{y}!"];')
        o = out.replace("\n", "\\n")
        lines.append(f'o{i} [shape=note style=filled fillcolor="#FFF7ED" color="#9A3412" fontsize=13 '
                     f'label="{o}" pos="{x + 0.7},{y - 1.05}!" width=2.3 height=0.6];')
        lines.append(f'p{i} -> o{i} [style=dotted arrowhead=none color="#9A3412"];')
        if i:
            lines.append(f'p{i - 1} -> p{i} [color="{INK}" penwidth=1.6];')
    for i in range(1, 5):
        lines.append(f'p{i} -> p{i - 1} [style=dashed color="#B91C1C" penwidth=1.3 constraint=false '
                     f'tailport=n headport=e];')
    lines.append('legend [shape=plaintext fontsize=14 fontcolor="#475569" pos="11.6,0.3!" '
                 'label="solid arrow: phase order\\nred dashed arrow: feedback path (errors found in a later phase\\n'
                 'are corrected in the phase where they were made)"];')
    lines.append("}")
    return render("01_lifecycle_iterative_waterfall", "\n".join(lines), engine="neato")


# ------------------------------------------------------------------ functional decomposition
def decomposition():
    lines = ['digraph G { rankdir=LR; nodesep=0.06; ranksep=0.55; pad=0.2; splines=ortho;',
             f'node [fontname="{FONT}" fontsize=12 shape=box style="rounded,filled" height=0.3 margin="0.1,0.03"];', 'edge [arrowhead=none color="#475569"];',
             'root [label="IT Token Desk\\n(whole system)" fillcolor="#CCEBE6" fontcolor=black color="#0F766E" penwidth=2 fontsize=13 '
             'fontname="Liberation Serif Bold" height=0.9];']
    for pid, name in spec.L1_PROCESSES.items():
        lines.append(f'"{pid}" [label="{pid}  {name}" fillcolor="#E8F5F2" color="#0F766E" width=2.4 fontsize=13];')
        lines.append(f'root -> "{pid}";')
        for sid, sname in spec.L2[pid]["processes"].items():
            lines.append(f'"{sid}" [label="{sid}  {sname}" fillcolor="#F8FAFC" color="#94A3B8" fontsize=12 width=2.9];')
            lines.append(f'"{pid}" -> "{sid}";')
    lines.append("}")
    return render("00_functional_decomposition", "\n".join(lines))


# ------------------------------------------------------------------ class diagrams
def cls(name, attrs, ops, stereo=None, abstract=False, fill="#FFFFFF", head="#E8F5F2"):
    def esc(s):
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    title = f'<I>{esc(name)}</I>' if abstract else f'<B>{esc(name)}</B>'
    st = f'<FONT POINT-SIZE="9">«{stereo}»</FONT><BR/>' if stereo else ""
    F = f'<FONT FACE="{FONT}" POINT-SIZE="{CLASS_PT}">'
    rows = [f'<TR><TD BGCOLOR="{head}" CELLPADDING="5">{F}{st}{title}</FONT></TD></TR>']
    if attrs is not None:
        a = "<BR ALIGN=\"LEFT\"/>".join(esc(x) for x in attrs) + ('<BR ALIGN="LEFT"/>' if attrs else "")
        rows.append(f'<TR><TD ALIGN="LEFT" BALIGN="LEFT" CELLPADDING="4">{F}{a or " "}</FONT></TD></TR>')
    if ops is not None:
        o = "<BR ALIGN=\"LEFT\"/>".join(esc(x) for x in ops) + ('<BR ALIGN="LEFT"/>' if ops else "")
        rows.append(f'<TR><TD ALIGN="LEFT" BALIGN="LEFT" CELLPADDING="4">{F}{o or " "}</FONT></TD></TR>')
    return (f'"{name}" [shape=plain label=<<TABLE BORDER="1" CELLBORDER="1" CELLSPACING="0" COLOR="{INK}" '
            f'BGCOLOR="{fill}">' + "".join(rows) + "</TABLE>>];")


def domain_class_diagram():
    L = ['digraph G { rankdir=BT; nodesep=0.5; ranksep=0.9; pad=0.3; splines=true;',
         f'edge [fontname="{FONT}" fontsize=9.5 color="{INK}"];']
    L.append(cls("User", ["- userId : String", "- name : String", "- department : Department", "- passwordHash : String",
                          "- salt : String", "- failedAttempts : int", "- locked : boolean", "- active : boolean"],
                  ["+ getRole() : Role  {abstract}", "+ recordFailedLogin() : int", "+ resetFailedLogins() : void",
                   "+ lock() : void", "+ unlock() : void"], abstract=True))
    L.append(cls("Employee", [], ["+ getRole() : Role"]))
    L.append(cls("Technician", ["- skills : Set<Category>"],
                 ["+ getRole() : Role", "+ hasSkill(c : Category) : boolean"]))
    L.append(cls("ITManager", [], ["+ getRole() : Role"]))
    L.append(cls("Token", ["- tokenNo : String", "- title : String", "- description : String", "- category : Category",
                           "- department : Department", "- impact : int", "- urgency : int", "- priority : Priority",
                           "- status : TokenStatus", "- createdAt : LocalDateTime", "- slaDeadline : LocalDateTime",
                           "- resolvedAt : LocalDateTime", "- escalated : boolean", "- resolutionNote : String",
                           "- rating : int", "- reopenCount : int"],
                 ["+ isOverdue(now : LocalDateTime) : boolean", "+ wasResolvedWithinSla() : boolean"]))
    L.append(cls("Comment", ["- text : String", "- timestamp : LocalDateTime"], []))
    L.append(cls("HistoryEntry", ["- timestamp : LocalDateTime", "- fromStatus : TokenStatus",
                                  "- toStatus : TokenStatus", "- remark : String"], []))
    gen = 'arrowhead=onormal arrowsize=1.3'
    L += [f'Employee -> User [{gen}];', f'Technician -> User [{gen}];', f'ITManager -> User [{gen}];']
    L.append('Token -> Employee [dir=none label="  raises  " taillabel="0..*" headlabel="1" labeldistance=1.8];')
    L.append('Token -> Technician [dir=none label="  is assigned to  " taillabel="0..*" headlabel="0..1" labeldistance=1.8];')
    L.append('Comment -> Token [dir=back arrowtail=diamond arrowsize=1.3 taillabel="1" headlabel="0..*" '
             'labeldistance=1.8 headport=s tailport=n];'.replace("dir=back arrowtail=diamond", "dir=both arrowhead=diamond arrowtail=none")
             .replace('taillabel="1" headlabel="0..*"', 'taillabel="0..*" headlabel="1"'))
    L.append('HistoryEntry -> Token [dir=both arrowhead=diamond arrowtail=none arrowsize=1.3 taillabel="1..*" '
             'headlabel="1" labeldistance=1.8];')
    L.append('Comment -> User [dir=none label="  written by  " taillabel="0..*" headlabel="1" labeldistance=1.8 constraint=false];')
    L.append("}")
    return render("14_class_diagram_domain", "\n".join(L))


def enum_diagram():
    L = ['digraph G { rankdir=LR; nodesep=0.3; pad=0.2;', f'edge [style=invis];']
    enum_fill = "#F8FAFC"
    L.append(cls("Priority", ["P1 (4 h)", "P2 (8 h)", "P3 (24 h)", "P4 (48 h)"],
                 ["+ getSlaHours() : int", "+ isHigherThan(p : Priority) : boolean"], stereo="enumeration", head="#FFF7ED", fill=enum_fill))
    L.append(cls("TokenStatus", ["NEW", "ASSIGNED", "IN_PROGRESS", "ON_HOLD", "RESOLVED", "REOPENED", "CLOSED", "CANCELLED"],
                 ["+ isFinal() : boolean", "+ isActiveWork() : boolean"], stereo="enumeration", head="#FFF7ED", fill=enum_fill))
    L.append(cls("Category", ["HARDWARE", "SOFTWARE", "NETWORK", "ACCOUNT_ACCESS", "EMAIL", "PRINTER", "OTHER"], None,
                 stereo="enumeration", head="#FFF7ED", fill=enum_fill))
    L.append(cls("Role", ["EMPLOYEE", "TECHNICIAN", "IT_MANAGER", "SYSTEM"], None, stereo="enumeration", head="#FFF7ED", fill=enum_fill))
    L.append(cls("Department", ["HR", "SALES", "FINANCE", "OPERATIONS", "MARKETING", "IT"], None, stereo="enumeration",
                 head="#FFF7ED", fill=enum_fill))
    L.append('Priority -> TokenStatus -> Category -> Role -> Department;')
    L.append("}")
    return render("14b_enumerations", "\n".join(L))


def design_class_diagram():
    L = ['digraph G { rankdir=LR; nodesep=0.25; ranksep=0.9; pad=0.3; splines=true; compound=true;',
         f'edge [fontname="{FONT}" fontsize=12 color="{INK}"];', f'graph [fontname="Liberation Serif Bold" fontsize=14];']

    def pkg(name, label, body):
        L.append(f'subgraph cluster_{name} {{ label="{label}"; labeljust=l; style="rounded,dashed"; color="#94A3B8"; '
                 f'fontcolor="black";')
        L.extend(body)
        L.append("}")

    pkg("service", "package service  (application logic, one method per transaction)", [
        cls("AuthService", ["- store : DataStore"], ["+ login(userId, password) : LoginResult"]),
        cls("TokenService", ["- store : DataStore", "- clock : Clock"],
            ["+ raiseToken(raiser, title, desc, category, impact, urgency) : Token",
             "+ autoAssign(t : Token) : Optional<Technician>", "+ assignToken(tokenNo, techId, manager) : void",
             "+ startWork(tokenNo, tech) : void", "+ putOnHold(tokenNo, tech, reason) : void",
             "+ resolve(tokenNo, tech, note) : void", "+ confirmAndClose(tokenNo, emp, rating) : void",
             "+ reopen(tokenNo, emp, reason) : void", "+ cancel(tokenNo, emp, reason) : void",
             "+ addComment(tokenNo, user, text) : void", "+ runSlaMonitor() : SlaMonitorResult"]),
        cls("UserService", ["- store : DataStore"], ["+ createUser(role, id, name, dept, pwd, skills) : User",
                                                    "+ unlock(userId) : void", "+ setActive(userId, active, mgr) : void"]),
    ])
    pkg("logic", "package logic  (pure business rules, no I/O)", [
        cls("PriorityCalculator", None, ["+ computePriority(impact, urgency) : Priority",
                                         "+ computeSlaDeadline(created, p) : LocalDateTime",
                                         "+ escalatePriority(p) : Priority"], stereo="utility"),
        cls("TokenValidator", None, ["+ validate(title, desc, cat, imp, urg) : List<String>",
                                     "+ isValidComment(text) : boolean", "+ isValidRating(r) : boolean"], stereo="utility"),
        cls("AssignmentEngine", None, ["+ selectTechnician(cat, techs, workload) : Technician",
                                       "+ isEligible(t, cat) : boolean"], stereo="utility"),
        cls("WorkflowRules", None, ["+ isTransitionAllowed(from, to, role) : boolean", "+ canReopen(t, now) : boolean",
                                    "+ shouldAutoClose(t, now) : boolean", "+ isSlaBreached(t, now) : boolean"], stereo="utility"),
        cls("ReportGenerator", None, ["+ countByStatus(tokens) : Map", "+ slaCompliancePercent(tokens) : double",
                                      "+ technicianSummaries(tokens, techs) : List"], stereo="utility"),
    ])
    pkg("data", "package data  (persistence)", [
        cls("DataStore", None, ["+ findUser(id) : Optional<User>", "+ saveUser(u : User)", "+ getTokens() : List<Token>",
                                "+ saveToken(t : Token)", "+ lastTokenSequence(year) : int", "+ addHistory(h)",
                                "+ addComment(c)"], stereo="interface", head="#EEF2FF"),
        cls("InMemoryDataStore", None, None), cls("FileDataStore", ["- dir : Path"], ["- load() : void"]),
    ])
    gen = 'arrowhead=onormal arrowsize=1.2'
    real = 'arrowhead=onormal arrowsize=1.2 style=dashed'
    dep = 'style=dashed arrowhead=vee'
    L += [f'InMemoryDataStore -> DataStore [{real} label=" realises"];', f'FileDataStore -> InMemoryDataStore [{gen}];',
          'AuthService -> DataStore [arrowhead=vee label=" 1"];', 'TokenService -> DataStore [arrowhead=vee label=" 1"];',
          'UserService -> DataStore [arrowhead=vee label=" 1"];',
          f'TokenService -> PriorityCalculator [{dep}];', f'TokenService -> TokenValidator [{dep}];',
          f'TokenService -> AssignmentEngine [{dep}];', f'TokenService -> WorkflowRules [{dep}];',
          ]
    L.append("}")
    return render("15_class_diagram_design", "\n".join(L))


def ui_class_diagram():
    L = ['digraph G { rankdir=TB; nodesep=0.45; ranksep=0.7; pad=0.3; splines=true; compound=true;',
         f'edge [fontname="{FONT}" fontsize=12 color="{INK}"];', 'graph [fontname="Liberation Serif Bold" fontsize=14];']

    def pkg(name, label, body):
        L.append(f'subgraph cluster_{name} {{ label="{label}"; labeljust=l; style="rounded,dashed"; color="#94A3B8"; '
                 f'fontcolor="black";')
        L.extend(body)
        L.append("}")

    pkg("ui", "package ui  (Swing screens)", [
        cls("LoginFrame", None, ["- doLogin() : void"]),
        cls("MainFrame", None, None),
        cls("DashboardPanel", None, ["+ refresh() : void  {abstract}", "+ openToken(t : Token)"], abstract=True),
        cls("EmployeePanel", None, None), cls("TechnicianPanel", None, None), cls("ManagerPanel", None, None),
        cls("RaiseTokenDialog", None, ["- submit() : void"]), cls("TokenDetailDialog", None, ["- actions(t : Token)"]),
        cls("AppContext", ["+ auth : AuthService", "+ tokens : TokenService", "+ users : UserService"], None),
    ])
    L.append(cls("TokenService", None, ["(see Figure: design class diagram)"], stereo="service"))
    L.append(cls("ReportGenerator", None, None, stereo="utility"))
    gen = 'arrowhead=onormal arrowsize=1.2'
    dep = 'style=dashed arrowhead=vee'
    L += [f'EmployeePanel -> DashboardPanel [{gen}];', f'TechnicianPanel -> DashboardPanel [{gen}];',
          'LoginFrame -> MainFrame [arrowhead=vee label=" opens"];', 'MainFrame -> DashboardPanel [arrowhead=vee label=" shows"];',
          'MainFrame -> ManagerPanel [arrowhead=vee];',
          'DashboardPanel -> TokenDetailDialog [arrowhead=vee label=" opens"];',
          'EmployeePanel -> RaiseTokenDialog [arrowhead=vee label=" opens"];',
          'LoginFrame -> AppContext [arrowhead=vee label=" uses"];', 'AppContext -> TokenService [arrowhead=vee];',
          f'ManagerPanel -> ReportGenerator [{dep} label=" «use»"];']
    L.append("}")
    return render("15b_class_diagram_ui", "\n".join(L))


# ------------------------------------------------------------------ state charts
STATE = (f'shape=box style="rounded,filled" fillcolor="#E8F5F2" color="#0F766E" penwidth=1.6 fontname="Liberation Serif Bold" '
         f'fontsize=11 width=1.5 height=0.55')


def token_state_chart():
    L = ['digraph G { rankdir=TB; nodesep=0.7; ranksep=0.75; pad=0.35; compound=true; splines=true;',
         f'edge [fontname="{FONT}" fontsize=9.3 color="{INK}" arrowsize=0.8];',
         'start [shape=circle style=filled fillcolor="#1E293B" width=0.25 label="" fixedsize=true];',
         'end1 [shape=doublecircle style=filled fillcolor="#1E293B" color="#1E293B" width=0.2 label="" fixedsize=true];',
         'end2 [shape=doublecircle style=filled fillcolor="#1E293B" color="#1E293B" width=0.2 label="" fixedsize=true];']
    L.append('subgraph cluster_open { label="SLA clock running\\ninternal transition:  slaCheck [now > deadline and not escalated]\\n'
             '/ escalated = true, priority raised one level"; labeljust=l; '
             'style="rounded,dashed"; color="#B91C1C"; fontcolor="#B91C1C"; fontname="Liberation Serif"; fontsize=10;')
    for s in ("New", "Assigned", "In Progress", "Reopened"):
        L.append(f'"{s}" [{STATE}];')
    L.append("}")
    L.append(f'"On Hold" [{STATE} fillcolor="#FFF7ED" color="#9A3412"];')
    L.append(f'"Resolved" [{STATE} fillcolor="#ECFDF5" color="#15803D"];')
    L.append(f'"Closed" [{STATE} fillcolor="#F1F5F9" color="#475569"];')
    L.append(f'"Cancelled" [{STATE} fillcolor="#F1F5F9" color="#475569"];')
    e = [
        ('start', 'New', 'raiseToken() / compute priority,\\nset SLA deadline'),
        ('New', 'Assigned', 'autoAssign [eligible technician]\\n| assignToken() by manager'),
        ('New', 'Cancelled', 'cancel() by employee'),
        ('Assigned', 'In Progress', 'startWork()'),
        ('Assigned', 'Cancelled', 'cancel()'),
        ('In Progress', 'On Hold', 'putOnHold(reason)'),
        ('On Hold', 'In Progress', 'resume'),
        ('In Progress', 'Resolved', 'resolve(note) /\\nresolvedAt = now'),
        ('Resolved', 'Reopened', 'reopen(reason)\\n[within 7 days and\\nreopenCount < 2] /\\nreopenCount++,\\nnew deadline'),
        ('Reopened', 'In Progress', 'startWork()'),
        ('Resolved', 'Closed', 'confirmAndClose(rating)\\n| after(72 h) [no reply]'),
        ('Closed', 'end1', ''), ('Cancelled', 'end2', ''),
    ]
    for a, b, lab in e:
        L.append(f'"{a}" -> "{b}" [label="{lab}"];')
    L.append('"Assigned" -> "Assigned" [label="reassign()"];')
    L.append('note [shape=note style=filled fillcolor="#FFF7ED" color="#9A3412" fontname="Liberation Serif" fontsize=9.5 '
             'label="reassign() by the IT Manager is also\\nallowed from In Progress, On Hold\\nand Reopened (back to Assigned)"];')
    L.append('"Assigned" -> note [style=dotted arrowhead=none color="#9A3412"];')
    L.append('{rank=same; "Closed"; "Cancelled";}')
    L.append("}")
    return render("17_state_chart_token", "\n".join(L))


def account_state_chart():
    L = ['digraph G { rankdir=LR; nodesep=0.8; ranksep=1.3; pad=0.35;',
         f'edge [fontname="{FONT}" fontsize=9.5 color="{INK}" arrowsize=0.8];',
         'start [shape=circle style=filled fillcolor="#1E293B" width=0.25 label="" fixedsize=true];',
         f'Active [{STATE}];', f'Locked [{STATE} fillcolor="#FEF2F2" color="#B91C1C"];',
         f'Deactivated [{STATE} fillcolor="#F1F5F9" color="#475569"];',
         'start -> Active [label="createUser() /\\nhash password"];',
         'Active -> Active [label="wrong password [attempts < 3] / attempts++\\n| correct password / attempts = 0"];',
         'Active -> Locked [label="wrong password\\n[attempts = 3] / lock()"];',
         'Locked -> Active [label="unlock() by IT Manager /\\nattempts = 0"];',
         'Active -> Deactivated [label="deactivate()"];', 'Deactivated -> Active [label="activate()"];',
         'Locked -> Deactivated [label="deactivate()"];', "}"]
    return render("18_state_chart_user_account", "\n".join(L))


# ------------------------------------------------------------------ control flow graphs
def cfg(name, title, nodes, edges, note):
    L = ['digraph G { rankdir=TB; nodesep=0.45; ranksep=0.42; pad=0.3; splines=true;',
         f'label="{title}\\n{note}"; labelloc=t; fontname="Liberation Serif Bold"; fontsize=12;',
         f'node [shape=circle fixedsize=true width=0.48 fontname="Liberation Serif Bold" fontsize=12 style=filled '
         f'fillcolor="#E8F5F2" color="#0F766E" penwidth=1.5];',
         f'edge [fontname="{FONT}" fontsize=9.5 color="{INK}" arrowsize=0.75];']
    for n, kind in nodes:
        extra = ' shape=diamond width=0.62 height=0.62 fillcolor="#FFF7ED" color="#9A3412"' if kind == "d" else ""
        extra = ' shape=doublecircle width=0.42 fillcolor="#F1F5F9" color="#475569"' if kind == "e" else extra
        L.append(f'"{n}" [label="{n}"{extra}];')
    for e in edges:
        a, b = e[0], e[1]
        lab = e[2] if len(e) > 2 else ""
        extra = e[3] if len(e) > 3 else ""
        L.append(f'"{a}" -> "{b}" [xlabel="{lab}" {extra}];')
    L.append("}")
    return render(name, "\n".join(L))


def cfgs():
    out = []
    out.append(cfg("24_cfg_selectTechnician", "CFG of AssignmentEngine.selectTechnician()",
                   [("1", "n"), ("2", "d"), ("3", "d"), ("4", "n"), ("5", "d"), ("6", "d"), ("7", "n"), ("8", "e")],
                   [("1", "2"), ("2", "3", "T"), ("2", "8", "F"), ("3", "2", "T", "constraint=false"), ("3", "4", "F"),
                    ("4", "5"), ("5", "2", "T", "constraint=false"), ("5", "6", "F"), ("6", "7", "T"),
                    ("6", "2", "F", "constraint=false"), ("7", "2", "", "constraint=false")],
                   "N = 8, E = 11, V(G) = E - N + 2 = 5"))
    out.append(cfg("25_cfg_canReopen", "CFG of WorkflowRules.canReopen()",
                   [("1", "d"), ("2", "n"), ("3", "d"), ("4", "n"), ("5", "d"), ("6", "n"), ("7", "n"), ("8", "e")],
                   [("1", "2", "T"), ("1", "3", "F"), ("3", "4", "T"), ("3", "5", "F"), ("5", "6", "T"), ("5", "7", "F"),
                    ("2", "8"), ("4", "8"), ("6", "8"), ("7", "8")],
                   "N = 8, E = 10, V(G) = E - N + 2 = 4"))
    out.append(cfg("26_cfg_login", "CFG of AuthService.login()",
                   [("1", "n"), ("2", "d"), ("3", "n"), ("4", "d"), ("5", "n"), ("6", "d"), ("7", "n"), ("8", "d"),
                    ("9", "d"), ("10", "n"), ("11", "n"), ("12", "n"), ("13", "e")],
                   [("1", "2"), ("2", "3", "T"), ("2", "4", "F"), ("4", "5", "T"), ("4", "6", "F"), ("6", "7", "T"),
                    ("6", "8", "F"), ("8", "9", "T"), ("8", "12", "F"), ("9", "10", "T"), ("9", "11", "F"),
                    ("3", "13"), ("5", "13"), ("7", "13"), ("10", "13"), ("11", "13"), ("12", "13")],
                   "N = 13, E = 17, V(G) = E - N + 2 = 6"))
    return out


if __name__ == "__main__":
    for f in (lifecycle, decomposition, domain_class_diagram, enum_diagram, design_class_diagram, ui_class_diagram, token_state_chart,
              account_state_chart):
        print(f())
    for p in cfgs():
        print(p)
