"""Builds the README's images into .github/readme/ as self-contained SVG.

Text is converted to outlines from the app's own font (Roboto Flex, OFL), so the images look the same on
every machine. Feature icons are Material Symbols Rounded (Apache-2.0), pinned to the commit the app
uses. Animations are CSS inside each SVG; they stop for readers who ask for reduced motion, and the
still frame is the finished picture.

Usage (needs fontTools):
    python3 -m pip install fonttools
    python3 scripts/readme/build_readme_assets.py
"""
import os
import re
import urllib.request

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

ROOT = os.path.normpath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, ".github", "readme")
FONT = os.path.join(ROOT, "app/src/main/res/font/roboto_flex.ttf")
SYMBOLS = "https://raw.githubusercontent.com/google/material-design-icons/bd8cb85bd4bad964fe6918f79665bb40c3a8efef/symbols/web"

# The app's palette (ui/design/color/BrandSchemes.kt and KalColors.kt).
LIGHT = dict(bg="#FFF8F5", card="#FFE9DF", ink="#211A16", muted="#554339", line="#DBC2B4", primary="#A63B00", soft="#FFCCB8", accent="#006781", on_primary="#FFFFFF")
DARK = dict(bg="#19120E", card="#211A16", ink="#EEE0D9", muted="#DBC2B4", line="#554339", primary="#FFB599", soft="#7F2B00", accent="#59B7D8", on_primary="#19120E")
ICON_BG, ICON_FG = "#FFCCB8", "#7F2B00"

_fonts = {}


def font(weight):
    if weight not in _fonts:
        _fonts[weight] = instantiateVariableFont(TTFont(FONT), {"wght": weight})
    return _fonts[weight]


def text_path(text, x, y, size, weight=400, anchor="start", tracking=0.0):
    """Outline of one line of text with its baseline at y. Returns (path data, width)."""
    f = font(weight)
    upm = f["head"].unitsPerEm
    cmap, glyphs, hmtx = f.getBestCmap(), f.getGlyphSet(), f["hmtx"]
    scale = size / upm
    names = [cmap.get(ord(c), ".notdef") for c in text]
    width = sum(hmtx[n][0] for n in names) * scale + tracking * size * max(len(names) - 1, 0)
    cx = x - width / 2 if anchor == "middle" else x - width if anchor == "end" else x
    pen = SVGPathPen(glyphs, ntos=lambda v: f"{v:.1f}".rstrip("0").rstrip("."))
    for n in names:
        glyphs[n].draw(TransformPen(pen, (scale, 0, 0, -scale, cx, y)))
        cx += hmtx[n][0] * scale + tracking * size
    return pen.getCommands(), width


def write(name, svg):
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name), "w") as fh:
        fh.write(svg)
    print("wrote", name, len(svg), "bytes")


REDUCED = "@media (prefers-reduced-motion: reduce){*{animation:none!important}}"

# The brand mark (docs/ux.md) on the launcher icon's 108-unit grid: three treads and the stone's seat on each.
TREADS = [(30.9, 60.8), (46.9, 53.3), (62.9, 45.8)]
SEATS = [(x + 7.1, top - 4.6) for x, top in TREADS]


def climb_icon(px, x, y):
    """The animated launcher icon, px wide, with its top-left corner at (x, y)."""
    s = px / 72
    cols = "".join(
        f'<rect class="col c{i}" x="{cx}" y="{top}" width="14.2" height="{71.4 - top:.1f}" rx="2.3" fill="{ICON_FG}"/>'
        for i, (cx, top) in enumerate(TREADS))
    top_x, top_y = SEATS[-1]
    return (f'<g transform="translate({x} {y}) scale({s:.4f}) translate(-18 -18)">'
            f'<rect x="18" y="18" width="72" height="72" rx="20" fill="{ICON_BG}"/>{cols}'
            f'<circle class="glow" cx="{top_x:.1f}" cy="{top_y:.1f}" r="4.6" fill="{ICON_FG}"/>'
            f'<circle class="mark" cx="{top_x:.1f}" cy="{top_y:.1f}" r="4.6" fill="{ICON_FG}"/></g>')


def climb_css():
    # Treads rise once. The stone then hops up the steps on a loop, rests on top, and starts again.
    rise = "".join(f".c{i}{{animation:rise .7s cubic-bezier(.34,1.56,.64,1) {0.15 * i:.2f}s both}}" for i in range(len(TREADS)))
    tx, ty = SEATS[-1]
    frames, t = [], 0.0
    stops = [(0, 0), (9, 0)]
    for i in range(1, len(SEATS)):
        stops += [(9 + 10 * i - 5, i - 0.5), (9 + 10 * i, i)]
    keys = []
    for pct, pos in stops:
        lo, hi = int(pos), min(int(pos) + 1, len(SEATS) - 1)
        if pos == int(pos):
            sx, sy = SEATS[int(pos)]
            lift = 0
        else:
            (ax, ay), (bx, by) = SEATS[lo], SEATS[hi]
            sx, sy, lift = (ax + bx) / 2, (ay + by) / 2, 7
        keys.append(f"{pct}%{{transform:translate({sx - tx:.1f}px,{sy - ty - lift:.1f}px);opacity:1}}")
    keys += ["78%{transform:none;opacity:1}", "86%{transform:none;opacity:0}",
             f"87%{{transform:translate({SEATS[0][0] - tx:.1f}px,{SEATS[0][1] - ty:.1f}px);opacity:0}}",
             f"100%{{transform:translate({SEATS[0][0] - tx:.1f}px,{SEATS[0][1] - ty:.1f}px);opacity:1}}"]
    return ("@keyframes rise{from{transform:scaleY(0)}to{transform:scaleY(1)}}"
            ".col{transform-box:fill-box;transform-origin:50% 100%}" + rise +
            "@keyframes hop{" + "".join(keys) + "}"
            ".mark{animation:hop 6s ease-in-out .9s infinite both}"
            "@keyframes glow{0%,40%{opacity:0;transform:scale(1)}48%{opacity:.55;transform:scale(1)}70%{opacity:0;transform:scale(3.2)}100%{opacity:0}}"
            ".glow{transform-box:fill-box;transform-origin:50% 50%;opacity:0;animation:glow 6s ease-out .9s infinite}")


def banner(theme, name):
    c = LIGHT if theme == "light" else DARK
    w, h = 1280, 400
    word, ww = text_path("Kalimory", 400, 205, 128, 700, tracking=-0.02)
    tag, _ = text_path("Calm, offline bodyweight training.", 404, 268, 36, 400)
    note, _ = text_path("Plan it. Run it. Remember it.", 404, 318, 26, 500)
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}" role="img" aria-label="Kalimory: calm, offline bodyweight training">'
           f'<style>{climb_css()}{REDUCED}</style>'
           f'<rect width="{w}" height="{h}" rx="36" fill="{c["card"]}"/>'
           f'<rect x="1" y="1" width="{w - 2}" height="{h - 2}" rx="35" fill="none" stroke="{c["line"]}" stroke-width="2"/>'
           f'<clipPath id="card"><rect width="{w}" height="{h}" rx="36"/></clipPath>'
           f'<path clip-path="url(#card)" d="M960 400V336H1040V272H1120V208H1200V144H1280V400Z" fill="{c["line"]}" opacity=".35"/>'
           f'{climb_icon(240, 96, 80)}'
           f'<path d="{word}" fill="{c["ink"]}"/><path d="{tag}" fill="{c["muted"]}"/><path d="{note}" fill="{c["primary"]}"/>'
           f'</svg>')
    write(name, svg)


FEATURES = ["today", "timer", "stairs", "insights", "download", "palette"]


def feature_icons():
    for n in FEATURES:
        raw = urllib.request.urlopen(f"{SYMBOLS}/{n}/materialsymbolsrounded/{n}_24px.svg").read().decode()
        d = re.search(r' d="([^"]+)"', raw).group(1)
        # Most symbols draw on a 960-unit grid shifted up by 960; some older ones on a plain 24-unit
        # grid with no viewBox. Fit either into the 32-unit centre of the tile.
        vb = re.search(r'viewBox="([^"]+)"', raw)
        minx, miny, vw, _ = (float(v) for v in vb.group(1).split()) if vb else (0.0, 0.0, 24.0, 24.0)
        k = 32 / vw
        svg = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64">'
               f'<rect width="64" height="64" rx="20" fill="{ICON_BG}"/>'
               f'<g transform="translate({16 - minx * k:g} {16 - miny * k:g}) scale({k:.5f})"><path d="{d}" fill="{ICON_FG}"/></g></svg>')
        write(f"icon-{n}.svg", svg)


if __name__ == "__main__":
    banner("light", "banner-light.svg")
    banner("dark", "banner-dark.svg")
    feature_icons()
