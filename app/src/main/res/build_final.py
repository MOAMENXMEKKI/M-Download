#!/usr/bin/env python3
"""M Download - final launcher icon: adaptive layers, mipmaps, anydpi-v26 XML."""
import os, subprocess, shutil
import numpy as np
from PIL import Image, ImageDraw

ROOT = "/downloads/m-download-icon"
RES  = os.path.join(ROOT, "res")
PREV = os.path.join(ROOT, "preview")
SRC  = os.path.join(ROOT, "src")
for d in (RES, PREV, SRC): os.makedirs(d, exist_ok=True)

GROUND = "#0A5C46"          # deep green ground
INK    = "#FFFFFF"          # white arrow + white M

# ---- geometry on the 1024 canvas (108dp adaptive layer) -------------------
# safe circle: centre (512,512), r = 313  (66dp of 108dp)
M_TOP, M_W, M_H, M_T = 220, 150, 118, 34
M_VD = M_TOP + M_H * 0.74
M_X0, M_X1 = 512 - M_W/2 + M_T/2, 512 + M_W/2 - M_T/2
M_Y0, M_Y1 = M_TOP + M_T/2, M_TOP + M_H

ARROW = "M 422 382 H 602 V 561 H 755 L 512 804 L 269 561 H 422 Z"
A_STROKE = 16

M_PATH = (f"M {M_X0:.1f} {M_Y1:.1f} L {M_X0:.1f} {M_Y0:.1f} "
          f"L 512.0 {M_VD:.1f} L {M_X1:.1f} {M_Y0:.1f} L {M_X1:.1f} {M_Y1:.1f}")

def svg_file(name, body):
    head = ('<svg xmlns="http://www.w3.org/2000/svg" width="2048" height="2048" '
            'viewBox="0 0 1024 1024">')
    p = os.path.join(SRC, name)
    open(p, "w").write(head + body + "</svg>")
    return p

def arrow_svg(colour):
    return (f'<path d="{ARROW}" fill="{colour}" stroke="{colour}" '
            f'stroke-width="{A_STROKE}" stroke-linejoin="round"/>')

def m_svg(colour):
    return (f'<path d="{M_PATH}" fill="none" stroke="{colour}" '
            f'stroke-width="{M_T}" stroke-linecap="butt" stroke-linejoin="round"/>')

fg_svg = svg_file("fg.svg", arrow_svg(INK) + m_svg(INK))
flat_svg = svg_file("flat.svg",
                    f'<rect width="1024" height="1024" fill="{GROUND}"/>' + arrow_svg(INK) + m_svg(INK))
mono_svg = svg_file("mono.svg", arrow_svg("#000000") + m_svg("#000000"))

def render(svg, out, size=2048):
    subprocess.run(["magick", "-background", "none", svg,
                    "-resize", f"{size}x{size}", "PNG32:" + out], check=True)
    return Image.open(out).convert("RGBA")

flat = render(flat_svg, os.path.join(PREV, "_flat2048.png")).resize((1024, 1024), Image.LANCZOS)
fg   = render(fg_svg,   os.path.join(PREV, "_fg2048.png")).resize((1024, 1024), Image.LANCZOS)

# ---- safe-zone measurement -------------------------------------------------
a = np.array(fg)[:, :, 3]
ys, xs = np.nonzero(a > 8)
r = float(np.hypot(xs - 511.5, ys - 511.5).max())
print(f"foreground max radius from centre: {r:.1f} px  (safe limit 313)")
print(f"bounds x {xs.min()}..{xs.max()}   y {ys.min()}..{ys.max()}")

# ---- vector drawables ------------------------------------------------------
VEC = ('<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
       '    android:width="108dp"\n'
       '    android:height="108dp"\n'
       '    android:viewportWidth="1024"\n'
       '    android:viewportHeight="1024">\n'
       '    <path\n'
       '        android:fillColor="{c}"\n'
       '        android:strokeColor="{c}"\n'
       '        android:strokeWidth="{sw}"\n'
       '        android:strokeLineJoin="round"\n'
       '        android:pathData="{arrow}" />\n'
       '    <path\n'
       '        android:fillColor="#00000000"\n'
       '        android:strokeColor="{c}"\n'
       '        android:strokeWidth="{mw}"\n'
       '        android:strokeLineCap="butt"\n'
       '        android:strokeLineJoin="round"\n'
       '        android:pathData="{m}" />\n'
       '</vector>\n')

def vector(colour):
    return VEC.format(c=colour, sw=A_STROKE, arrow=ARROW, mw=M_T, m=M_PATH)

os.makedirs(os.path.join(RES, "drawable"), exist_ok=True)
open(os.path.join(RES, "drawable", "ic_launcher_foreground.xml"), "w").write(vector(INK))
open(os.path.join(RES, "drawable", "ic_launcher_monochrome.xml"), "w").write(vector("#000000"))

os.makedirs(os.path.join(RES, "values"), exist_ok=True)
open(os.path.join(RES, "values", "ic_launcher_background.xml"), "w").write(
    '<?xml version="1.0" encoding="utf-8"?>\n'
    '<resources>\n'
    f'    <color name="ic_launcher_background">{GROUND}</color>\n'
    '</resources>\n')

ANYDPI = ('<?xml version="1.0" encoding="utf-8"?>\n'
          '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
          '    <background android:drawable="@color/ic_launcher_background" />\n'
          '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
          '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
          '</adaptive-icon>\n')
os.makedirs(os.path.join(RES, "mipmap-anydpi-v26"), exist_ok=True)
for n in ("ic_launcher", "ic_launcher_round"):
    open(os.path.join(RES, "mipmap-anydpi-v26", n + ".xml"), "w").write(ANYDPI)

# ---- legacy mipmaps --------------------------------------------------------
def circle_mask(size, ss=8):
    Sz = size * ss
    m = Image.new("L", (Sz, Sz), 0)
    ImageDraw.Draw(m).ellipse([0, 0, Sz - 1, Sz - 1], fill=255)
    return m.resize((size, size), Image.LANCZOS)

DENS = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for dens, px in DENS.items():
    d = os.path.join(RES, "mipmap-" + dens); os.makedirs(d, exist_ok=True)
    sq = flat.resize((px, px), Image.LANCZOS)
    sq.convert("RGB").save(os.path.join(d, "ic_launcher.png"), optimize=True)
    rd = flat.resize((px, px), Image.LANCZOS)
    rd.putalpha(circle_mask(px))
    rd.save(os.path.join(d, "ic_launcher_round.png"), optimize=True)
    print(f"{dens:8s} {px:3d}px  ic_launcher.png + ic_launcher_round.png")

# ---- previews --------------------------------------------------------------
flat.save(os.path.join(PREV, "icon-1024.png"))
for s in (192, 48):
    flat.resize((s, s), Image.LANCZOS).save(os.path.join(PREV, f"icon-{s}.png"))
print("done")
