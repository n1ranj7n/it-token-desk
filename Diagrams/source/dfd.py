"""Draws the context diagram and all DFDs from spec.py with Graphviz (DeMarco/Yourdon notation:
bubbles = processes, rectangles = external entities, parallel lines = data stores)."""
import subprocess
from collections import OrderedDict
from pathlib import Path

import spec

OUT = Path(__file__).resolve().parent.parent / "png"
SRC = Path(__file__).resolve().parent / "dot"
OUT.mkdir(exist_ok=True)
SRC.mkdir(exist_ok=True)

FONT = "Liberation Serif"
P_FILL, P_LINE = "#E8F5F2", "#0F766E"
E_FILL, E_LINE = "#EEF2FF", "#3730A3"
S_LINE = "#7C2D12"
EDGE = "#334155"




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
    dot = dot.replace('fontname="Inter"', 'fontname="Liberation Serif"')
    return dot

def wrap(text, width=12):
    words, lines, cur = text.split(), [], ""
    for w in words:
        if cur and len(cur) + 1 + len(w) > width:
            lines.append(cur)
            cur = w
        else:
            cur = (cur + " " + w).strip()
    lines.append(cur)
    return "\\n".join(lines)


def node_id(name):
    return '"' + name.replace('"', "'").replace("\n", " ") + '"'


def process_node(pid, name, ghost=False, size=1.8):
    style = 'style="dashed"' if ghost else f'style="filled" fillcolor="{P_FILL}"'
    color = "#94A3B8" if ghost else P_LINE
    fc = "#64748B" if ghost else "#0F172A"
    label = f"{pid}\\n{wrap(name)}"
    return (f'{node_id(pid)} [shape=circle fixedsize=true width={size} label="{label}" {style} '
            f'color="{color}" penwidth=1.6 fontname="{FONT}" fontsize=15 fontcolor="{fc}"];')


def external_node(name):
    lab = name.replace("\n", "\\n")
    return (f'{node_id(name)} [shape=box style="filled" fillcolor="{E_FILL}" color="{E_LINE}" penwidth=1.6 '
            f'label="{lab}" fontname="{FONT} Bold" fontsize=16 margin="0.2,0.12"];')


def store_node(name):
    num, title = name.split(" ", 1)
    html = (f'<<TABLE BORDER="0" CELLBORDER="0" CELLSPACING="0"><TR>'
            f'<TD SIDES="TB" BORDER="2" COLOR="{S_LINE}" CELLPADDING="7"><FONT FACE="{FONT}" POINT-SIZE="15">'
            f'<B>{num}</B>  {title}</FONT></TD></TR></TABLE>>')
    return f'{node_id(name)} [shape=plain label={html}];'


def edges(flows):
    merged = OrderedDict()
    for s, d, label in flows:
        merged.setdefault((s, d), [])
        if label not in merged[(s, d)]:
            merged[(s, d)].append(label)
    out = []
    for (s, d), labels in merged.items():
        lab = "\\n".join(labels)
        out.append(f'{node_id(s)} -> {node_id(d)} [label="{lab}" fontname="{FONT}" fontsize=14 '
                   f'fontcolor="#1E293B" color="{EDGE}" arrowsize=0.7 penwidth=1.1];')
    return out


def render(name, body, graph_attrs, engine="dot"):
    dot = "digraph G {\n" + graph_attrs + "\n" + "\n".join(body) + "\n}\n"
    path = SRC / f"{name}.dot"
    path.write_text(dot)
    subprocess.run([engine, "-Tpng", "-Gdpi=170", str(path), "-o", str(OUT / f"{name}.png")], check=True)
    return OUT / f"{name}.png"


def context_diagram():
    body = [
        f'"0" [shape=circle fixedsize=true width=2.3 style="filled" fillcolor="{P_FILL}" color="{P_LINE}" '
        f'penwidth=2.2 label="0\\nIT Token Desk\\nSystem" fontname="{FONT} Bold" fontsize=18];',
    ]
    body += [external_node(e) for e in spec.EXTERNALS]
    body += edges(spec.CONTEXT)
    body.append(f'{{rank=same; {node_id(spec.EMP)}; }}')
    attrs = ('rankdir=LR; nodesep=0.9; ranksep=1.9; splines=true; pad=0.3; bgcolor="white";'
             f'labelloc="t"; fontname="{FONT}";')
    # Employee and Technician on the left, Manager on the right of the system bubble
    body = [b.replace(f'{node_id(spec.TECH)} -> "0"', f'{node_id(spec.TECH)} -> "0"') for b in body]
    body.append(f'{{rank=min; {node_id(spec.EMP)}; {node_id(spec.TECH)}; }}')
    body.append(f'{{rank=max; {node_id(spec.MGR)}; }}')
    return render("02_context_diagram_level0", body, attrs)


def level1():
    """Level 1 DFD. To keep it readable, external entities and the data stores D1, D3 and D4 are
    drawn once per bubble that uses them (DeMarco notation allows duplicate symbols; duplicates are
    marked with *). D2 Tokens is drawn once, in the middle, because it ties the bubbles together."""
    body = [process_node(pid, name) for pid, name in spec.L1_PROCESSES.items()]
    shared = {spec.D2}
    seen = {}
    flows = []
    copies = []

    def copy_of(name, pid):
        if name in spec.L1_PROCESSES or name in shared:
            return name
        key = f"{name}@{pid}"
        if key not in seen:
            seen[key] = sum(1 for k in seen if k.startswith(name + "@")) > 0
            copies.append((key, name, seen[key]))
        return key

    for s, d, label in spec.L1:
        pid = s if s in spec.L1_PROCESSES else d
        flows.append((copy_of(s, pid), copy_of(d, pid), label))
    for key, name, dup in copies:
        star = " *" if dup else ""
        if name in spec.STORES:
            num, title = name.split(" ", 1)
            html = (f'<<TABLE BORDER="0" CELLBORDER="0" CELLSPACING="0"><TR>'
                    f'<TD SIDES="TB" BORDER="2" COLOR="{S_LINE}" CELLPADDING="7"><FONT FACE="{FONT}" POINT-SIZE="15">'
                    f'<B>{num}</B>  {title}{star}</FONT></TD></TR></TABLE>>')
            body.append(f'{node_id(key)} [shape=plain label={html}];')
        else:
            body.append(f'{node_id(key)} [shape=box style="filled" fillcolor="{E_FILL}" color="{E_LINE}" '
                        f'penwidth=1.6 label="{name}{star}" fontname="{FONT} Bold" fontsize=16 margin="0.15,0.1"];')
    body.append(store_node(spec.D2))
    body += edges(flows)
    attrs = ('rankdir=LR; nodesep=0.25; ranksep=0.85; splines=true; pad=0.3;'
             f'label="* duplicate symbol: the same external entity or data store drawn again to avoid crossing lines";'
             f'labelloc="b"; fontname="{FONT}"; fontsize=15; fontcolor="#64748B";')
    return render("03_dfd_level1", body, attrs)


def level2(pid, index):
    d = spec.L2[pid]
    inner = d["processes"]
    nodes = set()
    for s, t, _ in d["flows"]:
        nodes.update([s, t])
    body = [process_node(p, n) for p, n in inner.items()]
    for n in nodes:
        if n in inner:
            continue
        if n in spec.STORES:
            body.append(store_node(n))
        elif n in spec.L1_PROCESSES:
            body.append(process_node(n, spec.L1_PROCESSES[n], ghost=True, size=1.55))
        else:
            body.append(external_node(n))
    body += edges(d["flows"])
    attrs = 'rankdir=LR; nodesep=0.35; ranksep=0.85; splines=true; pad=0.3;'
    slug = spec.L1_PROCESSES[pid].lower().replace(" ", "_")
    return render(f"{index:02d}_dfd_level2_{pid[0]}_{slug}", body, attrs)


if __name__ == "__main__":
    print(context_diagram())
    print(level1())
    for i, pid in enumerate(spec.L2, start=4):
        print(level2(pid, i))
