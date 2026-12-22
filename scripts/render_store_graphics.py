#!/usr/bin/env python3
"""Render Pure Nothing 3.0 Play Store feature graphic and 8 phone showcase PNGs.

Uses an ephemeral localhost HTTP server mounted at the repository root plus
headless Google Chrome at 2x scale, then downscales with Pillow LANCZOS to
exact RGB PNG outputs required by Google Play Console.
"""

from __future__ import annotations

import functools
import http.server
import math
import os
import shutil
import socketserver
import subprocess
import tempfile
import threading
from pathlib import Path

from PIL import Image

REPO_ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = REPO_ROOT / "fastlane" / "metadata" / "android" / "en-US" / "images"
SHOTS_OUT = OUT_DIR / "phoneScreenshots"
CHROME = shutil.which("google-chrome") or shutil.which("chromium")

# Old raw captures superseded by the Pure Nothing 3.0 showcase set.
STALE_SHOTS = [
    "01_automation_list.png",
    "02_settings.png",
    "04_settings_theme_backup.png",
    "05_automation_detail.png",
    "06_automation_detail_actions.png",
    "07_automation_builder.png",
    "08_automation_templates.png",
    "09_execution_log.png",
]


def logo_star_svg(size: int = 36, color: str = "#D71921") -> str:
    # Exact 13-dot diamond star geometry from art/logo.svg
    pts = [
        (54, 40), (47, 47), (54, 47), (61, 47),
        (40, 54), (47, 54), (54, 54), (61, 54), (68, 54),
        (47, 61), (54, 61), (61, 61), (54, 68),
    ]
    circles = "".join(f'<circle cx="{x}" cy="{y}" r="3.1" fill="{color}"/>' for x, y in pts)
    return (
        f'<svg width="{size}" height="{size}" viewBox="30 30 48 48" '
        f'xmlns="http://www.w3.org/2000/svg" aria-hidden="true">{circles}</svg>'
    )


def glyph_ring_svg(size: int = 860, dark: bool = True) -> str:
    """Precision circular 25x25 dot-matrix & Nothing stripe schematic."""
    cx = cy = size / 2
    step = size / 29.0
    off = "rgba(255,255,255,0.09)" if dark else "rgba(17,17,20,0.08)"
    on = "rgba(255,255,255,0.82)" if dark else "rgba(17,17,20,0.65)"
    dots = []
    # Faint circular matrix background
    for r in range(-12, 13):
        for c in range(-12, 13):
            dist = math.hypot(c, r)
            if dist > 12.2:
                continue
            x = cx + c * step
            y = cy + r * step
            if 9.5 <= dist <= 10.6:
                angle = (math.degrees(math.atan2(r, c)) + 360) % 360
                if 288 < angle < 342:
                    continue
                dots.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{step * 0.24:.1f}" fill="{on}"/>')
            elif 11.4 <= dist <= 12.0:
                dots.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{step * 0.14:.1f}" fill="{off}"/>')
            elif abs(c - 7) <= 0 and -9 <= r <= -6:
                dots.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{step * 0.27:.1f}" fill="#D71921"/>')
    # Outer Zone arcs
    r_arc = size * 0.46
    arcs = (
        f'<circle cx="{cx:.1f}" cy="{cy:.1f}" r="{r_arc:.1f}" fill="none" '
        f'stroke="{"rgba(255,255,255,0.14)" if dark else "rgba(17,17,20,0.12)"}" '
        f'stroke-width="2" stroke-dasharray="14 10"/>'
    )
    return (
        f'<svg width="{size}" height="{size}" viewBox="0 0 {size} {size}" '
        f'xmlns="http://www.w3.org/2000/svg">{arcs}{"".join(dots)}</svg>'
    )


def ruler_svg(width: int = 440, height: int = 92, active_pct: int = 50) -> str:
    """21-tick Ultra Dim ruler mirroring Studio Controls."""
    pad_x = 18
    usable = width - pad_x * 2
    ticks = []
    for i in range(21):
        pct = i * (75 / 20)
        x = pad_x + (usable * i / 20)
        is_major = i % 5 == 0
        is_mid = i % 2 == 0
        h = 34 if is_major else (20 if is_mid else 12)
        y2 = 56
        y1 = y2 - h
        is_active = abs(pct - active_pct) < 2.0
        if is_active:
            ticks.append(
                f'<line x1="{x:.1f}" y1="10" x2="{x:.1f}" y2="{y2}" '
                f'stroke="#D71921" stroke-width="4.5" stroke-linecap="round"/>'
                f'<circle cx="{x:.1f}" cy="10" r="6" fill="#D71921"/>'
            )
        else:
            col = "rgba(255,255,255,0.72)" if is_major else "rgba(255,255,255,0.28)"
            sw = 2.6 if is_major else 1.8
            ticks.append(
                f'<line x1="{x:.1f}" y1="{y1}" x2="{x:.1f}" y2="{y2}" '
                f'stroke="{col}" stroke-width="{sw}" stroke-linecap="round"/>'
            )
    labels = "".join(
        f'<text x="{pad_x + usable * idx / 3:.1f}" y="80" fill="rgba(148,148,156,0.9)" '
        f'font-family="Space Mono, monospace" font-size="14" text-anchor="middle">{lbl}</text>'
        for idx, lbl in enumerate(["0", "25", "50", "75"])
    )
    return f'<svg width="{width}" height="{height}" viewBox="0 0 {width} {height}" xmlns="http://www.w3.org/2000/svg">{"".join(ticks)}{labels}</svg>'


def common_css(base_url: str) -> str:
    return f"""
@font-face {{
  font-family: "Doto";
  src: url("{base_url}/ui/src/main/res/font/doto.ttf") format("truetype");
  font-weight: 400 900;
  font-display: block;
}}
@font-face {{
  font-family: "Space Grotesk";
  src: url("{base_url}/ui/src/main/res/font/space_grotesk.ttf") format("truetype");
  font-weight: 400 700;
  font-display: block;
}}
@font-face {{
  font-family: "Space Mono";
  src: url("{base_url}/ui/src/main/res/font/space_mono_regular.ttf") format("truetype");
  font-weight: 400;
  font-display: block;
}}
@font-face {{
  font-family: "Space Mono";
  src: url("{base_url}/ui/src/main/res/font/space_mono_bold.ttf") format("truetype");
  font-weight: 700;
  font-display: block;
}}

:root {{
  --bg: #000000;
  --surface: #111114;
  --surface-hi: #1A1A1F;
  --ink: #FFFFFF;
  --muted: #94949C;
  --line: rgba(255,255,255,0.10);
  --line-hi: rgba(255,255,255,0.20);
  --red: #D71921;
  --green: #38B268;
  --amber: #E0A82E;
  --paper: #F3F3EF;
  --paper-card: #FFFFFF;
  --paper-sub: #EAEAE4;
  --paper-ink: #111114;
  --paper-muted: #62626A;
  --paper-line: rgba(17,17,20,0.12);
}}

* {{ box-sizing: border-box; margin: 0; padding: 0; }}
html, body {{
  width: 100%; height: 100%; overflow: hidden;
  font-family: "Space Grotesk", sans-serif;
  -webkit-font-smoothing: antialiased;
}}

.canvas {{
  position: relative;
  overflow: hidden;
}}

.canvas-dark {{
  background:
    radial-gradient(circle at 82% 20%, rgba(215,25,33,0.09), transparent 44%),
    radial-gradient(circle at 18% 82%, rgba(255,255,255,0.045), transparent 46%),
    #000000;
  color: #FFFFFF;
}}

.canvas-light {{
  background:
    radial-gradient(circle at 85% 18%, rgba(215,25,33,0.06), transparent 42%),
    radial-gradient(circle at 12% 85%, rgba(17,17,20,0.04), transparent 46%),
    #F3F3EF;
  color: #111114;
}}

.dotgrid-dark {{
  position: absolute; inset: 0; pointer-events: none;
  background-image: radial-gradient(rgba(255,255,255,0.11) 1.4px, transparent 1.6px);
  background-size: 28px 28px;
  -webkit-mask-image: radial-gradient(ellipse 92% 76% at 50% 44%, #000 30%, rgba(0,0,0,0.18) 80%, transparent 100%);
}}

.dotgrid-light {{
  position: absolute; inset: 0; pointer-events: none;
  background-image: radial-gradient(rgba(17,17,20,0.11) 1.4px, transparent 1.6px);
  background-size: 28px 28px;
  -webkit-mask-image: radial-gradient(ellipse 92% 76% at 50% 44%, #000 30%, rgba(0,0,0,0.18) 80%, transparent 100%);
}}

.mono {{
  font-family: "Space Mono", monospace;
  letter-spacing: 0.11em;
  text-transform: uppercase;
}}

.doto {{
  font-family: "Doto", monospace;
  font-weight: 700;
  font-variation-settings: "ROND" 100;
  font-variant-numeric: tabular-nums;
}}

.eyebrow {{
  display: inline-flex;
  align-items: center;
  gap: 12px;
  font-family: "Space Mono", monospace;
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: #B4B4BC;
}}
.eyebrow-light {{ color: #4E4E56; }}
.dot-red {{
  width: 11px; height: 11px; border-radius: 999px;
  background: #D71921; display: inline-block; flex-shrink: 0;
  box-shadow: 0 0 12px rgba(215,25,33,0.65);
}}
.dot-green {{
  width: 10px; height: 10px; border-radius: 999px;
  background: #38B268; display: inline-block; flex-shrink: 0;
  box-shadow: 0 0 10px rgba(56,178,104,0.55);
}}
.dot-amber {{
  width: 10px; height: 10px; border-radius: 999px;
  background: #E0A82E; display: inline-block; flex-shrink: 0;
  box-shadow: 0 0 10px rgba(224,168,46,0.55);
}}

/* Industrial Nothing-style phone bezel */
.phone {{
  position: relative;
  border-radius: 56px;
  padding: 13px;
  background: linear-gradient(155deg, #3A3A42 0%, #1B1B20 26%, #0D0D10 72%, #2A2A31 100%);
  box-shadow:
    0 46px 100px rgba(0,0,0,0.82),
    0 12px 30px rgba(0,0,0,0.65),
    inset 0 1px 1px rgba(255,255,255,0.28),
    inset 0 -1px 1px rgba(255,255,255,0.10);
}}
.phone-light-shadow {{
  box-shadow:
    0 38px 80px rgba(17,17,20,0.24),
    0 10px 24px rgba(17,17,20,0.14),
    inset 0 1px 1px rgba(255,255,255,0.30);
}}
.phone::before {{
  content: "";
  position: absolute;
  left: -4px; top: 18%;
  width: 4px; height: 58px;
  border-radius: 3px 0 0 3px;
  background: linear-gradient(180deg, #3B3B44, #18181C);
}}
.phone::after {{
  content: "";
  position: absolute;
  right: -4px; top: 24%;
  width: 4px; height: 86px;
  border-radius: 0 3px 3px 0;
  background: linear-gradient(180deg, #3B3B44, #18181C);
}}
.phone-screen {{
  position: relative;
  overflow: hidden;
  border-radius: 44px;
  background: #000;
  border: 1.5px solid rgba(255,255,255,0.08);
}}
.phone-screen img {{
  display: block;
  width: 100%;
  height: auto;
}}
.phone-punch {{
  position: absolute;
  top: 16px; left: 50%;
  transform: translateX(-50%);
  width: 16px; height: 16px;
  border-radius: 999px;
  background: #000;
  border: 1.5px solid rgba(255,255,255,0.10);
  z-index: 4;
}}

/* Floating hardware callout */
.callout {{
  position: absolute;
  background: rgba(17,17,20,0.92);
  border: 1.5px solid rgba(255,255,255,0.16);
  border-radius: 24px;
  padding: 20px 24px;
  box-shadow: 0 28px 60px rgba(0,0,0,0.72), inset 0 1px 0 rgba(255,255,255,0.12);
  backdrop-filter: blur(18px);
  z-index: 6;
}}
.callout-paper {{
  background: rgba(255,255,255,0.95);
  border: 1.5px solid rgba(17,17,20,0.14);
  color: #111114;
  box-shadow: 0 24px 52px rgba(17,17,20,0.16);
}}
.callout-inv {{
  background: #111114;
  border: 1.5px solid rgba(17,17,20,0.22);
  color: #FFFFFF;
  box-shadow: 0 28px 56px rgba(17,17,20,0.24);
}}

.chip {{
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 10px 18px;
  border-radius: 999px;
  font-family: "Space Mono", monospace;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.11em;
  text-transform: uppercase;
  border: 1px solid rgba(255,255,255,0.18);
  background: rgba(26,26,31,0.92);
  color: #FFFFFF;
  white-space: nowrap;
}}
.chip-green {{
  background: rgba(56,178,104,0.16);
  border-color: rgba(56,178,104,0.45);
  color: #6CE29A;
}}
.chip-amber {{
  background: rgba(224,168,46,0.16);
  border-color: rgba(224,168,46,0.45);
  color: #F4C861;
}}
.chip-red {{
  background: rgba(215,25,33,0.18);
  border-color: rgba(215,25,33,0.48);
  color: #FF7B80;
}}
.chip-white {{
  background: #FFFFFF;
  color: #09090B;
  border-color: #FFFFFF;
}}

/* Slide header & footer */
.slide-head {{
  position: relative;
  z-index: 5;
  padding: 84px 72px 0;
  text-align: center;
}}
.slide-title {{
  margin-top: 24px;
  font-family: "Space Grotesk", sans-serif;
  font-weight: 700;
  font-size: 74px;
  line-height: 0.98;
  letter-spacing: -0.035em;
  text-transform: uppercase;
}}
.slide-title .accent-doto {{
  font-family: "Doto", monospace;
  font-variation-settings: "ROND" 100;
  font-weight: 700;
  letter-spacing: -0.01em;
}}
.slide-sub {{
  margin: 22px auto 0;
  max-width: 820px;
  font-size: 31px;
  line-height: 1.32;
  color: #A0A0A9;
  font-weight: 400;
}}
.slide-sub-light {{ color: #54545D; }}

.bottom-strip {{
  position: absolute;
  left: 64px; right: 64px; bottom: 52px;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  z-index: 8;
}}
.strip-cell {{
  background: rgba(17,17,20,0.92);
  border: 1.5px solid rgba(255,255,255,0.12);
  border-radius: 20px;
  padding: 18px 20px;
  text-align: center;
  backdrop-filter: blur(12px);
}}
.strip-cell-light {{
  background: rgba(255,255,255,0.94);
  border: 1.5px solid rgba(17,17,20,0.12);
}}
.strip-k {{
  font-family: "Space Mono", monospace;
  font-size: 14px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: #8C8C96;
}}
.strip-k-light {{ color: #62626A; }}
.strip-v {{
  margin-top: 6px;
  font-family: "Space Grotesk", sans-serif;
  font-size: 21px;
  font-weight: 700;
  color: #FFFFFF;
  letter-spacing: -0.01em;
}}
.strip-v-light {{ color: #111114; }}
.strip-v.doto-val {{
  font-family: "Doto", monospace;
  font-size: 28px;
  font-variation-settings: "ROND" 100;
  letter-spacing: 0.01em;
}}

/* Corner registration ticks */
.tick {{
  position: absolute;
  width: 24px; height: 24px;
  border-color: rgba(255,255,255,0.20);
  border-style: solid;
  z-index: 3;
}}
.tick-tl {{ top: 34px; left: 34px; border-width: 1.5px 0 0 1.5px; }}
.tick-tr {{ top: 34px; right: 34px; border-width: 1.5px 1.5px 0 0; }}
.tick-bl {{ bottom: 30px; left: 34px; border-width: 0 0 1.5px 1.5px; }}
.tick-br {{ bottom: 30px; right: 34px; border-width: 0 1.5px 1.5px 0; }}
.tick-light {{ border-color: rgba(17,17,20,0.18); }}
"""


def html_doc(width: int, height: int, base_url: str, extra_css: str, body: str) -> str:
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<style>
{common_css(base_url)}
.canvas {{ width: {width}px; height: {height}px; }}
{extra_css}
</style>
</head>
<body>
{body}
</body>
</html>
"""


def phone_block(img_url: str, width: int, extra_cls: str = "", style: str = "", screen_height: int | None = None) -> str:
    sh = f"height:{screen_height}px;" if screen_height else ""
    return f"""
<div class="phone {extra_cls}" style="width:{width}px;{style}">
  <div class="phone-screen" style="{sh}">
    <div class="phone-punch"></div>
    <img src="{img_url}" alt="">
  </div>
</div>"""


def build_pages(b: str) -> list[tuple[Path, int, int, str]]:
    v2 = f"{b}/.cache/samsung-review-final/v2"
    qa = f"{b}/.cache/samsung-release-qa"
    pages: list[tuple[Path, int, int, str]] = []

    # ── Feature Graphic (1024 x 500) ─────────────────────────────────────────
    fg_css = """
    .fg-ring { position: absolute; right: -120px; top: -150px; opacity: 0.42; pointer-events: none; z-index: 1; }
    .fg-left {
      position: absolute; left: 54px; top: 0; bottom: 0; width: 492px;
      display: flex; flex-direction: column; justify-content: center; z-index: 6;
    }
    .fg-brand-row { display: flex; align-items: center; gap: 10px; margin-bottom: 18px; }
    .fg-ver {
      font-family: "Space Mono", monospace; font-size: 11.5px; font-weight: 700;
      letter-spacing: 0.14em; color: #B4B4BC; text-transform: uppercase;
    }
    .fg-title {
      font-family: "Doto", monospace; font-weight: 700;
      font-variation-settings: "ROND" 100;
      font-size: 72px; line-height: 0.90; letter-spacing: -0.02em; color: #FFFFFF;
    }
    .fg-sub {
      margin-top: 16px; font-size: 19px; line-height: 1.32; color: #A6A6B0;
      max-width: 440px; font-weight: 500;
    }
    .fg-pills { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 22px; }
    .fg-pill {
      padding: 7px 12px; border-radius: 999px;
      font-family: "Space Mono", monospace; font-size: 10.5px; font-weight: 700;
      letter-spacing: 0.10em; text-transform: uppercase;
      background: #141418; border: 1px solid rgba(255,255,255,0.16); color: #FFFFFF;
    }
    .fg-pill-red { border-color: rgba(215,25,33,0.55); background: rgba(215,25,33,0.14); color: #FF7B80; }
    .fg-flow-chip {
      position: absolute; right: 24px; top: 18px; z-index: 9;
      display: inline-flex; align-items: center; gap: 7px;
      padding: 7px 13px; border-radius: 999px;
      background: rgba(17,17,20,0.94); border: 1px solid rgba(255,255,255,0.18);
      font-family: "Space Mono", monospace; font-size: 9.5px; font-weight: 700;
      letter-spacing: 0.10em; color: #E4E4EA;
      box-shadow: 0 12px 28px rgba(0,0,0,0.65);
    }
    .fg-paper-card {
      position: absolute; right: 24px; bottom: 20px; width: 146px; height: 126px;
      border-radius: 16px; overflow: hidden; z-index: 9;
      border: 2px solid #FFFFFF;
      box-shadow: 0 16px 36px rgba(0,0,0,0.75);
      background: #F3F3EF;
    }
    .fg-paper-card img { width: 100%; height: auto; display: block; margin-top: -16px; }
    .fg-paper-tag {
      position: absolute; right: 8px; top: 8px;
      padding: 2px 7px; border-radius: 999px;
      background: #111114; color: #FFFFFF;
      font-family: "Space Mono", monospace; font-size: 7.5px; font-weight: 700; letter-spacing: 0.08em;
      box-shadow: 0 4px 10px rgba(0,0,0,0.35);
    }
    .fg-phone-wrap .phone { border-radius: 28px; padding: 6px; }
    .fg-phone-wrap .phone-screen { border-radius: 22px; }
    .fg-phone-wrap .phone-punch { width: 7px; height: 7px; top: 8px; }
    .fg-phone-wrap .phone::before, .fg-phone-wrap .phone::after { display: none; }
    .tick-fg { width: 14px; height: 14px; }
    """
    fg_body = f"""
    <div class="canvas canvas-dark">
      <div class="dotgrid-dark"></div>
      <div class="tick tick-tl tick-fg"></div><div class="tick tick-tr tick-fg"></div>
      <div class="tick tick-bl tick-fg"></div><div class="tick tick-br tick-fg"></div>
      <div class="fg-ring">{glyph_ring_svg(640, dark=True)}</div>
      <div class="fg-left">
        <div class="fg-brand-row">
          {logo_star_svg(28)}
          <span class="fg-ver">v0.20 &middot; Pure Nothing 3.0</span>
        </div>
        <div class="fg-title">NOTHING<br>MODES</div>
        <div class="fg-sub">Modes, Routines, Visual Flow &amp; Glyph Control</div>
        <div class="fg-pills">
          <span class="fg-pill">32 Triggers</span>
          <span class="fg-pill">89 Actions</span>
          <span class="fg-pill fg-pill-red">Offline &middot; GPL-3.0</span>
        </div>
      </div>
      <div class="fg-flow-chip">
        <span class="dot-red" style="width:6px;height:6px"></span>WHEN
        <span style="color:#62626A">&rarr;</span>
        <span class="dot-green" style="width:6px;height:6px"></span>ONLY IF
        <span style="color:#62626A">&rarr;</span>
        THEN
      </div>
      <div class="fg-phone-wrap">
        {phone_block(f"{v2}/06-flow-sim-dark.png", 206, style="position:absolute;right:248px;top:64px;transform:rotate(-7deg);z-index:4;")}
        {phone_block(f"{v2}/01-home-dark.png", 224, style="position:absolute;right:84px;top:36px;transform:rotate(3deg);z-index:7;")}
      </div>
      <div class="fg-paper-card">
        <img src="{v2}/16-home-light.png" alt="">
        <span class="fg-paper-tag">WARM PAPER</span>
      </div>
    </div>
    """
    pages.append((OUT_DIR / "featureGraphic.png", 1024, 500, html_doc(1024, 500, b, fg_css, fg_body)))

    # ── Slide 01: Modes & Routines Hero ──────────────────────────────────────
    s1_css = """
    .s1-phone { position: absolute; left: 68px; top: 438px; transform: rotate(-1.8deg); z-index: 4; }
    .s1-trace { position: absolute; inset: 0; z-index: 5; pointer-events: none; }
    .s1-card-right { right: 50px; top: 760px; width: 326px; }
    .s1-card-right-2 { right: 50px; top: 1070px; width: 326px; }
    """
    s1_body = f"""
    <div class="canvas canvas-dark">
      <div class="dotgrid-dark"></div>
      <div class="tick tick-tl"></div><div class="tick tick-tr"></div>
      <div class="tick tick-bl"></div><div class="tick tick-br"></div>
      <div class="slide-head">
        <span class="eyebrow"><span class="dot-red"></span>01 / MODES &amp; ROUTINES</span>
        <h1 class="slide-title">EVERY STATE.<br><span class="accent-doto">AUTOMATED.</span></h1>
        <p class="slide-sub">Persistent modes apply changes and cleanly revert every setting on exit.</p>
      </div>
      <div class="s1-phone">
        {phone_block(f"{v2}/01-home-dark.png", 584)}
      </div>
      <svg class="s1-trace" viewBox="0 0 1080 1920" xmlns="http://www.w3.org/2000/svg">
        <polyline points="622,846 704,846" fill="none" stroke="rgba(215,25,33,0.88)" stroke-width="2.5"/>
        <circle cx="622" cy="846" r="7" fill="#D71921"/>
        <circle cx="704" cy="846" r="4.5" fill="#FFFFFF"/>
        <polyline points="646,1148 704,1148" fill="none" stroke="rgba(56,178,104,0.80)" stroke-width="2" stroke-dasharray="6 5"/>
        <circle cx="646" cy="1148" r="5" fill="#38B268"/>
      </svg>
      <div class="callout s1-card-right">
        <div class="mono" style="font-size:13px;color:#6CE29A;font-weight:700;display:flex;align-items:center;gap:8px;">
          <span class="dot-green"></span>AUTO-REVERT
        </div>
        <div class="doto" style="font-size:52px;line-height:1;margin-top:10px;color:#FFFFFF;">4</div>
        <div style="font-size:20px;line-height:1.3;color:#B8B8C2;margin-top:6px;font-weight:500;">Settings snapshotted &amp; restored on end.</div>
      </div>
      <div class="callout s1-card-right-2">
        <div class="mono" style="font-size:13px;color:#F4C861;font-weight:700;display:flex;align-items:center;gap:8px;">
          <span class="dot-amber"></span>ACTIVE NOW
        </div>
        <div class="doto" style="font-size:38px;line-height:1.05;margin-top:10px;color:#FFFFFF;">8:24</div>
        <div style="font-size:19px;line-height:1.3;color:#B8B8C2;margin-top:6px;font-weight:500;">Pause, extend, or restore cleanly from one tap.</div>
      </div>
      <div class="bottom-strip">
        <div class="strip-cell"><div class="strip-k">Priority</div><div class="strip-v doto-val">P10</div></div>
        <div class="strip-cell"><div class="strip-k">Conflicts</div><div class="strip-v">Safe Ordering</div></div>
        <div class="strip-cell"><div class="strip-k">Restore</div><div class="strip-v">Read-Back Verified</div></div>
      </div>
    </div>
    """
    pages.append((SHOTS_OUT / "01_modes_hero.png", 1080, 1920, html_doc(1080, 1920, b, s1_css, s1_body)))

    # ── Slide 02: Visual Flow Simulator ──────────────────────────────────────
    s2_css = """
    .s2-phone { position: absolute; left: 280px; top: 446px; z-index: 4; }
    .s2-trace { position: absolute; inset: 0; z-index: 5; pointer-events: none; }
    .s2-node-1 { left: 26px; top: 716px; width: 222px; padding: 16px 18px; }
    .s2-node-2 { left: 26px; top: 924px; width: 222px; padding: 16px 18px; border-color: rgba(56,178,104,0.48); }
    .s2-node-3 { right: 26px; top: 980px; width: 222px; padding: 16px 18px; border: 1.5px dashed rgba(224,168,46,0.75); }
    """
    s2_body = f"""
    <div class="canvas canvas-dark">
      <div class="dotgrid-dark"></div>
      <div class="tick tick-tl"></div><div class="tick tick-tr"></div>
      <div class="tick tick-bl"></div><div class="tick tick-br"></div>
      <div class="slide-head">
        <span class="eyebrow"><span class="dot-red"></span>02 / VISUAL FLOW</span>
        <h1 class="slide-title">SIMULATE BEFORE<br>IT <span class="accent-doto">FIRES.</span></h1>
        <p class="slide-sub">Test triggers, branch gates, and restore loops live with zero side effects.</p>
      </div>
      <div class="s2-phone">
        {phone_block(f"{v2}/06-flow-sim-dark.png", 520)}
      </div>
      <svg class="s2-trace" viewBox="0 0 1080 1920" xmlns="http://www.w3.org/2000/svg">
        <polyline points="248,766 284,766" fill="none" stroke="rgba(215,25,33,0.9)" stroke-width="2.5"/>
        <circle cx="284" cy="766" r="5.5" fill="#D71921"/>
        <polyline points="248,974 284,974" fill="none" stroke="rgba(56,178,104,0.9)" stroke-width="2.5"/>
        <circle cx="284" cy="974" r="5.5" fill="#38B268"/>
        <polyline points="796,1030 832,1030" fill="none" stroke="rgba(224,168,46,0.9)" stroke-width="2.5" stroke-dasharray="7 5"/>
        <circle cx="796" cy="1030" r="5.5" fill="#E0A82E"/>
      </svg>
      <div class="callout s2-node-1">
        <div class="mono" style="font-size:12px;color:#FF7B80;font-weight:700;display:flex;align-items:center;gap:7px;"><span class="dot-red" style="width:8px;height:8px"></span>WHEN</div>
        <div class="doto" style="font-size:21px;margin-top:8px;white-space:nowrap;">06:00-18:00</div>
      </div>
      <div class="callout s2-node-2">
        <div class="mono" style="font-size:12px;color:#6CE29A;font-weight:700;display:flex;align-items:center;gap:7px;"><span class="dot-green" style="width:8px;height:8px"></span>TRUE</div>
        <div style="font-size:19px;font-weight:600;margin-top:8px;">Wi-Fi Home</div>
      </div>
      <div class="callout s2-node-3">
        <div class="mono" style="font-size:12px;color:#F4C861;font-weight:700;display:flex;align-items:center;gap:7px;"><span class="dot-amber" style="width:8px;height:8px"></span>SKIP</div>
        <div style="font-size:19px;font-weight:600;margin-top:8px;">IF BAT &lt; 30%</div>
      </div>
      <div class="bottom-strip">
        <div class="strip-cell"><div class="strip-k">Simulator</div><div class="strip-v">Live Dry-Run</div></div>
        <div class="strip-cell"><div class="strip-k">Logic</div><div class="strip-v">Per-Action Gates</div></div>
        <div class="strip-cell"><div class="strip-k">Exit Path</div><div class="strip-v">Restore Loop</div></div>
      </div>
    </div>
    """
    pages.append((SHOTS_OUT / "02_visual_flow.png", 1080, 1920, html_doc(1080, 1920, b, s2_css, s2_body)))

    # ── Slide 03: Builder & Action Catalog ───────────────────────────────────
    s3_css = """
    .s3-back { position: absolute; right: 44px; top: 470px; transform: rotate(4.2deg); z-index: 3; opacity: 0.94; }
    .s3-front { position: absolute; left: 56px; top: 432px; transform: rotate(-1.8deg); z-index: 6; }
    .s3-chips {
      position: absolute; left: 64px; right: 64px; bottom: 184px;
      display: flex; justify-content: center; gap: 14px; flex-wrap: nowrap; z-index: 9;
    }
    """
    s3_body = f"""
    <div class="canvas canvas-dark">
      <div class="dotgrid-dark"></div>
      <div class="tick tick-tl"></div><div class="tick tick-tr"></div>
      <div class="tick tick-bl"></div><div class="tick tick-br"></div>
      <div class="slide-head">
        <span class="eyebrow"><span class="dot-red"></span>03 / EXPLICIT BUILDER</span>
        <h1 class="slide-title">WHEN. ONLY IF.<br><span class="accent-doto">THEN.</span></h1>
        <p class="slide-sub">Deterministic triggers, nested conditions, and 89 actions. Zero guesswork.</p>
      </div>
      <div class="s3-back">
        {phone_block(f"{v2}/08-catalog-dark.png", 492)}
      </div>
      <div class="s3-front">
        {phone_block(f"{v2}/07-builder-dark.png", 536)}
      </div>
      <div class="s3-chips">
        <span class="chip chip-amber"><span class="dot-amber"></span>Shizuku Optional</span>
        <span class="chip chip-green"><span class="dot-green"></span>Reversible</span>
        <span class="chip">Per-Step Guards</span>
      </div>
      <div class="bottom-strip">
        <div class="strip-cell"><div class="strip-k">Triggers</div><div class="strip-v doto-val">32</div></div>
        <div class="strip-cell"><div class="strip-k">Conditions</div><div class="strip-v doto-val">36+</div></div>
        <div class="strip-cell"><div class="strip-k">Actions</div><div class="strip-v doto-val">89</div></div>
      </div>
    </div>
    """
    pages.append((SHOTS_OUT / "03_builder_logic.png", 1080, 1920, html_doc(1080, 1920, b, s3_css, s3_body)))

    # ── Slide 04: Quick Deck & Ultra Dim ─────────────────────────────────────
    s4_css = """
    .s4-back { position: absolute; right: 26px; top: 486px; transform: rotate(4deg); z-index: 3; opacity: 0.90; }
    .s4-front { position: absolute; left: 56px; top: 438px; transform: rotate(-1.5deg); z-index: 5; }
    .s4-zoom { right: 52px; bottom: 214px; width: 492px; padding: 26px 28px; z-index: 9; }
    .s4-pause-row { display: flex; align-items: center; justify-content: space-between; margin-top: 16px; }
    """
    s4_body = f"""
    <div class="canvas canvas-dark">
      <div class="dotgrid-dark"></div>
      <div class="tick tick-tl"></div><div class="tick tick-tr"></div>
      <div class="tick tick-bl"></div><div class="tick tick-br"></div>
      <div class="slide-head">
        <span class="eyebrow"><span class="dot-red"></span>04 / UNIVERSAL CONTROL</span>
        <h1 class="slide-title">QUICK DECK &amp;<br><span class="accent-doto">ULTRA DIM.</span></h1>
        <p class="slide-sub">Dot-matrix dimmer, shade auto-repost, and one-tap Quick Settings tiles.</p>
      </div>
      <div class="s4-back">
        {phone_block(f"{v2}/03-quick-deck-dark.png", 448)}
      </div>
      <div class="s4-front">
        {phone_block(f"{qa}/05-ultradim-live.png", 554)}
      </div>
      <div class="callout s4-zoom">
        <div style="display:flex;align-items:center;justify-content:space-between;">
          <div class="doto" style="font-size:56px;line-height:1;">50%</div>
          <span class="chip chip-green" style="font-size:12px;padding:7px 12px;"><span class="dot-green" style="width:7px;height:7px"></span>Swipe-Repost On</span>
        </div>
        <div style="margin-top:12px;">{ruler_svg(432, 88, 50)}</div>
        <div class="s4-pause-row">
          <span class="mono" style="font-size:13px;color:#94949C;">Timed Pause</span>
          <div style="display:flex;gap:10px;">
            <span class="chip" style="font-size:14px;padding:7px 16px;">+5m</span>
            <span class="chip" style="font-size:14px;padding:7px 16px;">+15m</span>
          </div>
        </div>
      </div>
      <div class="bottom-strip">
        <div class="strip-cell"><div class="strip-k">Overlay</div><div class="strip-v">Below Min Dim</div></div>
        <div class="strip-cell"><div class="strip-k">Notification</div><div class="strip-v">Auto-Repost</div></div>
        <div class="strip-cell"><div class="strip-k">System</div><div class="strip-v">QS Tiles</div></div>
      </div>
    </div>
    """
    pages.append((SHOTS_OUT / "04_quick_deck_ultradim.png", 1080, 1920, html_doc(1080, 1920, b, s4_css, s4_body)))

    # ── Slide 05: Glyph Studio ───────────────────────────────────────────────
    s5_css = """
    .s5-ring { position: absolute; left: 50%; top: 530px; transform: translateX(-50%); z-index: 2; opacity: 0.92; pointer-events: none; }
    .s5-phone { position: absolute; left: 50%; top: 454px; transform: translateX(-50%); z-index: 5; }
    .s5-tag-l { left: 48px; top: 690px; padding: 14px 20px; }
    .s5-tag-r { right: 48px; top: 820px; padding: 14px 20px; }
    """
    s5_body = f"""
    <div class="canvas canvas-dark">
      <div class="dotgrid-dark"></div>
      <div class="tick tick-tl"></div><div class="tick tick-tr"></div>
      <div class="tick tick-bl"></div><div class="tick tick-br"></div>
      <div class="slide-head">
        <span class="eyebrow"><span class="dot-red"></span>05 / GLYPH STUDIO</span>
        <h1 class="slide-title">LIGHT AS AN<br><span class="accent-doto">OUTPUT.</span></h1>
        <p class="slide-sub">Paint 25x25 &amp; 13x13 matrix frames and tune rear Light-Stripe Zones A-E.</p>
      </div>
      <div class="s5-ring">{glyph_ring_svg(980, dark=True)}</div>
      <div class="s5-phone">
        {phone_block(f"{v2}/10-studio-glyph-dark.png", 554)}
      </div>
      <div class="callout s5-tag-l">
        <div class="mono" style="font-size:13px;color:#FF7B80;font-weight:700;">MATRIX</div>
        <div class="doto" style="font-size:28px;margin-top:4px;">F1-F3</div>
      </div>
      <div class="callout s5-tag-r">
        <div class="mono" style="font-size:13px;color:#B4B4BC;font-weight:700;">STRIPE</div>
        <div class="doto" style="font-size:28px;margin-top:4px;">ZONES A-E</div>
      </div>
      <div class="bottom-strip">
        <div class="strip-cell"><div class="strip-k">Phone (3)</div><div class="strip-v doto-val">25x25</div></div>
        <div class="strip-cell"><div class="strip-k">4a Pro</div><div class="strip-v doto-val">13x13</div></div>
        <div class="strip-cell"><div class="strip-k">Stripe Hardware</div><div class="strip-v">Zones A-E</div></div>
      </div>
    </div>
    """
    pages.append((SHOTS_OUT / "05_glyph_studio.png", 1080, 1920, html_doc(1080, 1920, b, s5_css, s5_body)))

    # ── Slide 06: OLED Dark / Warm Paper Dual-Theme Split ────────────────────
    s6_css = """
    .s6-half-l { position: absolute; left: 0; top: 0; width: 540px; height: 1920px; background: #000000; z-index: 1; }
    .s6-half-r { position: absolute; right: 0; top: 0; width: 540px; height: 1920px; background: #F3F3EF; z-index: 1; }
    .s6-dg-l { position: absolute; left: 0; top: 0; width: 540px; height: 1920px; background-image: radial-gradient(rgba(255,255,255,0.10) 1.3px, transparent 1.5px); background-size: 28px 28px; z-index: 2; }
    .s6-dg-r { position: absolute; right: 0; top: 0; width: 540px; height: 1920px; background-image: radial-gradient(rgba(17,17,20,0.10) 1.3px, transparent 1.5px); background-size: 28px 28px; z-index: 2; }
    .s6-seam { position: absolute; left: 539px; top: 0; width: 2px; height: 1920px; background: rgba(215,25,33,0.45); z-index: 3; }
    .s6-head-l { position: absolute; left: 40px; top: 88px; width: 460px; text-align: right; color: #FFFFFF; z-index: 6; }
    .s6-head-r { position: absolute; right: 40px; top: 88px; width: 460px; text-align: left; color: #111114; z-index: 6; }
    .s6-h { font-size: 74px; font-weight: 700; line-height: 0.96; letter-spacing: -0.035em; text-transform: uppercase; margin-top: 18px; }
    .s6-sub-pill {
      position: absolute; left: 50%; top: 320px; transform: translateX(-50%); z-index: 8;
      padding: 13px 26px; border-radius: 999px;
      background: #141418; border: 1.5px solid rgba(255,255,255,0.20); color: #FFFFFF;
      font-size: 22px; font-weight: 500; white-space: nowrap;
      box-shadow: 0 18px 40px rgba(0,0,0,0.35);
    }
    .s6-phone-l { position: absolute; left: 46px; top: 432px; z-index: 5; }
    .s6-phone-r { position: absolute; right: 46px; top: 432px; z-index: 5; }
    .s6-widgets {
      position: absolute; left: 50%; bottom: 68px; transform: translateX(-50%);
      display: flex; gap: 22px; z-index: 9;
    }
    .glance-mini {
      width: 392px; border-radius: 30px; padding: 20px;
      display: flex; flex-direction: column; gap: 11px;
    }
    .glance-dark {
      background: #111114; border: 1.5px solid rgba(255,255,255,0.16); color: #F5F5F7;
      box-shadow: 0 26px 56px rgba(0,0,0,0.72);
    }
    .glance-light {
      background: #FFFFFF; border: 1.5px solid rgba(17,17,20,0.14); color: #111113;
      box-shadow: 0 26px 56px rgba(17,17,20,0.22);
    }
    .glance-hdr {
      font-family: "Space Mono", monospace; font-size: 14px; font-weight: 700;
      letter-spacing: 0.14em; color: #D71921; display: flex; justify-content: space-between;
    }
    .glance-row {
      border-radius: 16px; padding: 13px 16px;
      display: flex; align-items: center; justify-content: space-between;
      font-size: 18px; font-weight: 600;
    }
    .glance-row-dark { background: #1B1B20; }
    .glance-row-light { background: #EBEAE4; }
    .glance-run {
      padding: 5px 12px; border-radius: 999px;
      font-family: "Space Mono", monospace; font-size: 11px; font-weight: 700;
      background: #D71921; color: #FFFFFF; letter-spacing: 0.08em;
    }
    """
    s6_body = f"""
    <div class="canvas">
      <div class="s6-half-l"></div><div class="s6-dg-l"></div>
      <div class="s6-half-r"></div><div class="s6-dg-r"></div>
      <div class="s6-seam"></div>
      <div class="tick tick-tl"></div><div class="tick tick-tr tick-light"></div>
      <div class="tick tick-bl"></div><div class="tick tick-br tick-light"></div>
      <div class="s6-head-l">
        <span class="mono" style="font-size:17px;color:#A6A6B0;font-weight:700;">06 / THEME</span>
        <div class="s6-h">OLED<br><span class="doto" style="font-size:74px;">DARK.</span></div>
      </div>
      <div class="s6-head-r">
        <span class="mono" style="font-size:17px;color:#54545D;font-weight:700;">DUAL MODE</span>
        <div class="s6-h">WARM<br><span class="doto" style="font-size:74px;">PAPER.</span></div>
      </div>
      <div class="s6-sub-pill">Pure Nothing 3.0 &amp; theme-aware Glance home widgets</div>
      <div class="s6-phone-l">{phone_block(f"{v2}/04-detail-dark.png", 446)}</div>
      <div class="s6-phone-r">{phone_block(f"{v2}/16-home-light.png", 446, extra_cls="phone-light-shadow")}</div>
      <div class="s6-widgets">
        <div class="glance-mini glance-dark">
          <div class="glance-hdr"><span>NOTHING MODES</span><span style="color:#8E8E95;">2x2 DARK</span></div>
          <div class="glance-row glance-row-dark"><span>Sleep</span><span class="glance-run">ACTIVE</span></div>
          <div class="glance-row glance-row-dark"><span>Car Audio</span><span class="glance-run" style="background:#2A2A32;">RUN</span></div>
        </div>
        <div class="glance-mini glance-light">
          <div class="glance-hdr"><span>NOTHING MODES</span><span style="color:#5A5A60;">2x2 LIGHT</span></div>
          <div class="glance-row glance-row-light"><span>Sleep</span><span class="glance-run">ACTIVE</span></div>
          <div class="glance-row glance-row-light"><span>Car Audio</span><span class="glance-run" style="background:#111114;">RUN</span></div>
        </div>
      </div>
    </div>
    """
    pages.append((SHOTS_OUT / "06_oled_and_paper.png", 1080, 1920, html_doc(1080, 1920, b, s6_css, s6_body)))

    # ── Slide 07: Honest Telemetry (Warm Paper Light) ────────────────────────
    s7_css = """
    .s7-phone { position: absolute; left: 60px; top: 438px; transform: rotate(-1.5deg); z-index: 4; }
    .s7-stat { right: 54px; top: 560px; width: 400px; padding: 26px 28px; z-index: 8; }
    .s7-inset {
      position: absolute; right: 54px; bottom: 204px; width: 416px;
      border-radius: 28px; overflow: hidden; z-index: 7;
      border: 2px solid #111114; background: #000000;
      box-shadow: 0 32px 66px rgba(17,17,20,0.28);
    }
    .s7-inset-head {
      display: flex; align-items: center; justify-content: space-between;
      padding: 13px 18px; background: #111114;
      border-bottom: 1px solid rgba(255,255,255,0.10);
      font-family: "Space Mono", monospace; font-size: 12px; font-weight: 700;
      letter-spacing: 0.12em; color: #FFFFFF;
    }
    .s7-inset-crop { width: 100%; height: 420px; overflow: hidden; background: #000; }
    .s7-inset-crop img { width: 100%; height: auto; display: block; margin-top: -42px; }
    """
    s7_body = f"""
    <div class="canvas canvas-light">
      <div class="dotgrid-light"></div>
      <div class="tick tick-tl tick-light"></div><div class="tick tick-tr tick-light"></div>
      <div class="tick tick-bl tick-light"></div><div class="tick tick-br tick-light"></div>
      <div class="slide-head">
        <span class="eyebrow eyebrow-light"><span class="dot-red"></span>07 / HONEST TELEMETRY</span>
        <h1 class="slide-title" style="color:#111114;">EVERY RUN,<br><span class="accent-doto">AUDITED.</span></h1>
        <p class="slide-sub slide-sub-light">Live fire diagnostics, execution history, and calm duplicate handling.</p>
      </div>
      <div class="s7-phone">
        {phone_block(f"{v2}/17-detail-light.png", 548, extra_cls="phone-light-shadow")}
      </div>
      <div class="callout callout-inv s7-stat">
        <div class="mono" style="font-size:13px;color:#6CE29A;font-weight:700;display:flex;align-items:center;gap:8px;"><span class="dot-green"></span>RELIABILITY</div>
        <div class="doto" style="font-size:62px;line-height:1;margin-top:8px;color:#FFFFFF;">100.0%</div>
        <div style="font-size:19px;color:#B8B8C2;margin-top:8px;">115ms avg &middot; 3 settings verified</div>
      </div>
      <div class="s7-inset">
        <div class="s7-inset-head"><span>EXECUTION HISTOGRAM</span><span style="color:#FF7B80;">LIVE</span></div>
        <div class="s7-inset-crop">
          <img src="{v2}/12-activity-exec-dark.png" alt="">
        </div>
      </div>
      <div class="bottom-strip">
        <div class="strip-cell strip-cell-light"><div class="strip-k strip-k-light">Preflight</div><div class="strip-v strip-v-light">Will It Fire Now?</div></div>
        <div class="strip-cell strip-cell-light"><div class="strip-k strip-k-light">Audit</div><div class="strip-v strip-v-light">Per-Run Log</div></div>
        <div class="strip-cell strip-cell-light"><div class="strip-k strip-k-light">Dedupe</div><div class="strip-v strip-v-light">Calm Edges</div></div>
      </div>
    </div>
    """
    pages.append((SHOTS_OUT / "07_activity_audit.png", 1080, 1920, html_doc(1080, 1920, b, s7_css, s7_body)))

    # ── Slide 08: Privacy, Variables & AES-256-GCM Backups ───────────────────
    s8_css = """
    .s8-phone { position: absolute; left: 60px; top: 438px; transform: rotate(-1.5deg); z-index: 4; }
    .s8-vars { right: 50px; top: 690px; width: 416px; padding: 24px 26px; z-index: 8; }
    .s8-code {
      margin-top: 14px; padding: 14px 16px; border-radius: 14px;
      background: #0A0A0C; border: 1px solid rgba(255,255,255,0.12);
      font-family: "Space Mono", monospace; font-size: 16px; color: #E4E4EA;
      display: flex; justify-content: space-between;
    }
    .s8-mini-shot {
      position: absolute; right: 50px; bottom: 204px; width: 416px; height: 422px;
      border-radius: 26px; overflow: hidden; z-index: 7;
      border: 1.5px solid rgba(255,255,255,0.18); background: #141418;
      box-shadow: 0 28px 56px rgba(0,0,0,0.72);
    }
    .s8-mini-shot img { width: 100%; height: auto; display: block; margin-top: -392px; }
    """
    s8_body = f"""
    <div class="canvas canvas-dark">
      <div class="dotgrid-dark"></div>
      <div class="tick tick-tl"></div><div class="tick tick-tr"></div>
      <div class="tick tick-bl"></div><div class="tick tick-br"></div>
      <div class="slide-head">
        <span class="eyebrow"><span class="dot-red"></span>08 / PRIVACY &amp; BACKUP</span>
        <h1 class="slide-title">OFFLINE. PRIVATE.<br><span class="accent-doto">OPEN.</span></h1>
        <p class="slide-sub">No cloud, encrypted backups, user variables,<br>and GPL-3.0 source.</p>
      </div>
      <div class="s8-phone">
        {phone_block(f"{qa}/08-release-r8-settings.png", 554)}
      </div>
      <div class="callout s8-vars">
        <div style="display:flex;align-items:center;justify-content:space-between;">
          <span class="mono" style="font-size:13px;color:#6CE29A;font-weight:700;">AES-256-GCM</span>
          <span class="chip" style="font-size:11px;padding:5px 11px;">ENCRYPTED</span>
        </div>
        <div style="font-size:24px;font-weight:700;margin-top:12px;">Variables &amp; Backup</div>
        <div style="font-size:17px;color:#9A9AA4;margin-top:4px;">Portable JSON with passphrase protection.</div>
        <div class="s8-code">
          <span style="color:#FF7B80;">{{var_home_note}}</span>
          <span style="color:#6CE29A;">ready</span>
        </div>
      </div>
      <div class="s8-mini-shot">
        <img src="{qa}/06-variables-live.png" alt="">
      </div>
      <div class="bottom-strip">
        <div class="strip-cell"><div class="strip-k">Network</div><div class="strip-v">Zero Cloud</div></div>
        <div class="strip-cell"><div class="strip-k">Telemetry</div><div class="strip-v">Zero Trackers</div></div>
        <div class="strip-cell"><div class="strip-k">License</div><div class="strip-v doto-val">GPL-3.0</div></div>
      </div>
    </div>
    """
    pages.append((SHOTS_OUT / "08_private_open_source.png", 1080, 1920, html_doc(1080, 1920, b, s8_css, s8_body)))

    return pages


def render_page(url: str, width: int, height: int, out_path: Path, scale: int = 2) -> None:
    assert CHROME is not None, "google-chrome or chromium not found"
    with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as tf:
        raw_path = Path(tf.name)
    try:
        cmd = [
            CHROME,
            "--headless=new",
            "--no-sandbox",
            "--disable-gpu-sandbox",
            "--hide-scrollbars",
            f"--window-size={width},{height}",
            f"--force-device-scale-factor={scale}",
            "--virtual-time-budget=4000",
            "--run-all-compositor-stages-before-draw",
            f"--screenshot={raw_path}",
            url,
        ]
        res = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
        if res.returncode != 0 or not raw_path.exists() or raw_path.stat().st_size == 0:
            raise RuntimeError(f"Chrome failed for {out_path.name}: rc={res.returncode} {res.stderr[-400:]}")
        with Image.open(raw_path) as im:
            im = im.convert("RGB")
            if im.size != (width, height):
                im = im.resize((width, height), Image.Resampling.LANCZOS)
            out_path.parent.mkdir(parents=True, exist_ok=True)
            im.save(out_path, format="PNG", optimize=True, compress_level=9)
        size_mb = out_path.stat().st_size / (1024 * 1024)
        assert size_mb < 15.0, f"{out_path.name} exceeds 15 MB: {size_mb:.2f} MB"
        with Image.open(out_path) as check:
            assert check.size == (width, height), f"{out_path.name} bad size: {check.size}"
            assert check.mode == "RGB", f"{out_path.name} bad mode: {check.mode}"
        print(f"OK {out_path.relative_to(REPO_ROOT)} -> {width}x{height} RGB ({out_path.stat().st_size // 1024} KB)")
    finally:
        raw_path.unlink(missing_ok=True)


def main() -> None:
    if not CHROME:
        raise SystemExit("google-chrome or chromium is required")
    for name in STALE_SHOTS:
        stale = SHOTS_OUT / name
        if stale.exists():
            stale.unlink()
            print(f"Removed stale {stale.relative_to(REPO_ROOT)}")

    handler = functools.partial(http.server.SimpleHTTPRequestHandler, directory=str(REPO_ROOT))

    class QuietHandler(http.server.SimpleHTTPRequestHandler):
        def __init__(self, *args, **kwargs):
            super().__init__(*args, directory=str(REPO_ROOT), **kwargs)
        def log_message(self, format, *args):
            pass

    with tempfile.TemporaryDirectory(prefix="nm-store-html-") as tmpdir:
        tmp = Path(tmpdir)
        with socketserver.TCPServer(("127.0.0.1", 0), QuietHandler) as httpd:
            port = httpd.server_address[1]
            thread = threading.Thread(target=httpd.serve_forever, daemon=True)
            thread.start()
            base_url = f"http://127.0.0.1:{port}"
            try:
                pages = build_pages(base_url)
                # Write HTML under repo-local temp dir so HTTP server can serve it directly
                html_dir = REPO_ROOT / ".cache" / "store-gen-html"
                html_dir.mkdir(parents=True, exist_ok=True)
                try:
                    for out_path, w, h, content in pages:
                        hf = html_dir / f"{out_path.stem}.html"
                        hf.write_text(content, encoding="utf-8")
                        render_page(f"{base_url}/.cache/store-gen-html/{hf.name}", w, h, out_path, scale=2)
                finally:
                    shutil.rmtree(html_dir, ignore_errors=True)
            finally:
                httpd.shutdown()
        _ = tmp  # explicit silence


if __name__ == "__main__":
    main()
