"""Small matplotlib helpers shared by the hand-laid-out diagrams
(structure charts, use case, sequence, collaboration and activity diagrams)."""
import math

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402
from matplotlib import font_manager  # noqa: E402
from matplotlib.patches import Circle, FancyArrowPatch, FancyBboxPatch, Polygon, Rectangle, Ellipse  # noqa: E402,F401

for f in font_manager.findSystemFonts():
    if "LiberationSerif" in f.replace(" ", "") or "Liberation Serif" in f:
        try:
            font_manager.fontManager.addfont(f)
        except Exception:
            pass
plt.rcParams["font.family"] = ["Liberation Serif", "DejaVu Serif"]

INK = "#000000"
MUTED = "#000000"
TEAL = "#0F766E"
TEAL_BG = "#E8F5F2"
INDIGO = "#3730A3"
INDIGO_BG = "#EEF2FF"
AMBER_BG = "#FFF7ED"
AMBER = "#9A3412"


def canvas(w, h, scale=1.0):
    fig = plt.figure(figsize=(w * scale, h * scale))
    ax = fig.add_axes([0, 0, 1, 1])
    ax.set_xlim(0, w)
    ax.set_ylim(0, h)
    ax.set_aspect("equal")
    ax.axis("off")
    return fig, ax


def save(fig, path, dpi=200):
    fig.savefig(path, dpi=dpi, facecolor="white")
    plt.close(fig)
    trim(path)
    return path


def trim(path, margin=40):
    """Crop surplus white space around a saved PNG."""
    from PIL import Image, ImageChops
    im = Image.open(path).convert("RGB")
    bg = Image.new("RGB", im.size, (255, 255, 255))
    bbox = ImageChops.difference(im, bg).getbbox()
    if bbox:
        l, t, r, b = bbox
        im.crop((max(0, l - margin), max(0, t - margin), min(im.width, r + margin), min(im.height, b + margin))).save(path)


def box(ax, x, y, w, h, text, fc="white", ec=INK, lw=1.4, fs=10, bold=False, rounded=0.0, color=INK, style="-"):
    """Rectangle centred at (x, y)."""
    if rounded:
        p = FancyBboxPatch((x - w / 2, y - h / 2), w, h, boxstyle=f"round,pad=0,rounding_size={rounded}",
                           fc=fc, ec=ec, lw=lw, ls=style, zorder=3)
    else:
        p = Rectangle((x - w / 2, y - h / 2), w, h, fc=fc, ec=ec, lw=lw, ls=style, zorder=3)
    ax.add_patch(p)
    if text:
        ax.text(x, y, text, ha="center", va="center", fontsize=fs, color=color,
                fontweight="bold" if bold else "normal", zorder=4, linespacing=1.25)
    return p


def arrow(ax, p1, p2, color=INK, lw=1.2, style="-|>", ls="-", ms=12, z=2, shrinkA=0, shrinkB=0, conn=None):
    a = FancyArrowPatch(p1, p2, arrowstyle=style, mutation_scale=ms, color=color, lw=lw, linestyle=ls,
                        shrinkA=shrinkA, shrinkB=shrinkB, zorder=z,
                        connectionstyle=conn or "arc3,rad=0")
    ax.add_patch(a)
    return a


def polyline(ax, pts, color=INK, lw=1.2, ls="-", head=True, ms=12, z=2):
    for i in range(len(pts) - 2):
        ax.plot([pts[i][0], pts[i + 1][0]], [pts[i][1], pts[i + 1][1]], color=color, lw=lw, ls=ls, zorder=z,
                solid_capstyle="butt")
    arrow(ax, pts[-2], pts[-1], color=color, lw=lw, ls=ls, style="-|>" if head else "-", ms=ms, z=z)


def couple(ax, p1, p2, label, direction, kind="data", t=0.5, side=1, gap=0.22, length=0.5, fs=8.5,
           color=INK, label_side=None):
    """Draws a structure-chart couple (or a collaboration message) next to the line p1->p2.

    direction: 'fwd' = arrow points from p1 towards p2, 'back' = from p2 towards p1.
    kind: 'data' (open circle tail), 'control' (filled circle tail) or 'msg' (no circle).
    """
    (x1, y1), (x2, y2) = p1, p2
    dx, dy = x2 - x1, y2 - y1
    L = math.hypot(dx, dy) or 1
    ux, uy = dx / L, dy / L
    nx, ny = -uy * side, ux * side
    cx, cy = x1 + dx * t + nx * gap, y1 + dy * t + ny * gap
    sgn = 1 if direction == "fwd" else -1
    tail = (cx - ux * sgn * length / 2, cy - uy * sgn * length / 2)
    head = (cx + ux * sgn * length / 2, cy + uy * sgn * length / 2)
    arrow(ax, tail, head, color=color, lw=1.0, ms=8, z=5)
    if kind in ("data", "control"):
        ax.add_patch(Circle(tail, 0.055, fc="white" if kind == "data" else color, ec=color, lw=1.0, zorder=6))
    ls = label_side if label_side is not None else side
    lx, ly = cx + (-uy * ls) * 0.14, cy + (ux * ls) * 0.14
    ha = "left" if (-uy * ls) > 0.3 else "right" if (-uy * ls) < -0.3 else "center"
    va = "bottom" if (ux * ls) > 0.3 else "top" if (ux * ls) < -0.3 else "center"
    ax.text(lx, ly, label, fontsize=fs, color=color, ha=ha, va=va, zorder=6)


def stick_figure(ax, x, y, name, s=1.0, fs=10):
    """UML actor centred horizontally at x, feet at y."""
    head_r = 0.16 * s
    ax.add_patch(Circle((x, y + 1.05 * s), head_r, fc="white", ec=INK, lw=1.4, zorder=3))
    ax.plot([x, x], [y + 0.89 * s, y + 0.45 * s], color=INK, lw=1.4, zorder=3)
    ax.plot([x - 0.3 * s, x + 0.3 * s], [y + 0.75 * s, y + 0.75 * s], color=INK, lw=1.4, zorder=3)
    ax.plot([x, x - 0.25 * s], [y + 0.45 * s, y + 0.05 * s], color=INK, lw=1.4, zorder=3)
    ax.plot([x, x + 0.25 * s], [y + 0.45 * s, y + 0.05 * s], color=INK, lw=1.4, zorder=3)
    ax.text(x, y - 0.1 * s, name, ha="center", va="top", fontsize=fs, fontweight="bold", color=INK)
