#!/usr/bin/env python3
"""Generate all binary/texture and data assets for Astral Weave's custom monsters.

Only the Python standard library is required (no Pillow). The script owns the two custom
entity textures, their spawn-egg icons/model definitions, loot tables, the Overworld spawn
modifier and integration fragments for lang/biome spawners. It does not overwrite or merge
the existing lang files unless --merge-lang is explicitly passed.

Usage:
    python tools/generate_mobs.py
    python tools/generate_mobs.py --preview-dir C:/Temp/astral_mobs_preview
    python tools/generate_mobs.py --merge-lang   # optional, root integrator only
"""

from __future__ import annotations

import argparse
import json
import math
import struct
import zlib
from pathlib import Path
from typing import Callable, Iterable, Sequence

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/astralweave"
DATA = ROOT / "src/main/resources/data/astralweave"
FRAGMENTS = ROOT / "tools/mob_lang_fragments"

RGBA = tuple[int, int, int, int]
TRANSPARENT: RGBA = (0, 0, 0, 0)


# --------------------------------------------------------------------------------------
# Tiny deterministic RGBA canvas, PNG writer and preview helper
# --------------------------------------------------------------------------------------


class Canvas:
    def __init__(self, width: int, height: int, background: RGBA = TRANSPARENT) -> None:
        self.width = width
        self.height = height
        self.pixels: list[list[RGBA]] = [
            [background for _ in range(width)] for _ in range(height)
        ]

    def put(self, x: int, y: int, color: RGBA) -> None:
        if 0 <= x < self.width and 0 <= y < self.height:
            self.pixels[y][x] = color

    def put_local(self, origin_x: int, origin_y: int, x: int, y: int, color: RGBA) -> None:
        self.put(origin_x + x, origin_y + y, color)

    def blit(self, origin_x: int, origin_y: int, other: "Canvas") -> None:
        for y in range(other.height):
            for x in range(other.width):
                color = other.pixels[y][x]
                if color[3] != 0:
                    self.put(origin_x + x, origin_y + y, color)


def clamp(value: float, low: float = 0.0, high: float = 255.0) -> int:
    return int(round(max(low, min(high, value))))


def rgba(r: int, g: int, b: int, a: int = 255) -> RGBA:
    return (r, g, b, a)


def shade(color: RGBA, factor: float) -> RGBA:
    return (clamp(color[0] * factor), clamp(color[1] * factor), clamp(color[2] * factor), color[3])


def mix(first: RGBA, second: RGBA, amount: float) -> RGBA:
    amount = max(0.0, min(1.0, amount))
    return (
        clamp(first[0] + (second[0] - first[0]) * amount),
        clamp(first[1] + (second[1] - first[1]) * amount),
        clamp(first[2] + (second[2] - first[2]) * amount),
        clamp(first[3] + (second[3] - first[3]) * amount),
    )


def hash01(x: int, y: int, seed: int = 0) -> float:
    value = (x * 374761393 + y * 668265263 + seed * 1442695041 + 0x9E3779B9) & 0xFFFFFFFF
    value = ((value ^ (value >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((value ^ (value >> 16)) & 0xFFFFFF) / 16777215.0


def write_png(path: Path, canvas: Canvas) -> None:
    """Write a non-interlaced 8-bit RGBA PNG using zlib and struct only."""
    width, height = canvas.width, canvas.height
    raw = bytearray()
    for row in canvas.pixels:
        raw.append(0)  # filter type: None
        for r, g, b, a in row:
            raw.extend((clamp(r), clamp(g), clamp(b), clamp(a)))

    def chunk(kind: bytes, payload: bytes) -> bytes:
        return (
            struct.pack(">I", len(payload))
            + kind
            + payload
            + struct.pack(">I", zlib.crc32(kind + payload) & 0xFFFFFFFF)
        )

    png = bytearray(b"\x89PNG\r\n\x1a\n")
    png.extend(chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)))
    png.extend(chunk(b"IDAT", zlib.compress(bytes(raw), 9)))
    png.extend(chunk(b"IEND", b""))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(bytes(png))


def scaled(canvas: Canvas, factor: int) -> Canvas:
    result = Canvas(canvas.width * factor, canvas.height * factor)
    for y in range(canvas.height):
        for x in range(canvas.width):
            color = canvas.pixels[y][x]
            for dy in range(factor):
                for dx in range(factor):
                    result.put(x * factor + dx, y * factor + dy, color)
    return result


def write_json(path: Path, payload: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


# --------------------------------------------------------------------------------------
# Pixel drawing helpers (all coordinates local to a 32x32 atlas cell)
# --------------------------------------------------------------------------------------


def line(
    canvas: Canvas,
    ox: int,
    oy: int,
    x1: int,
    y1: int,
    x2: int,
    y2: int,
    color: RGBA,
) -> None:
    dx = abs(x2 - x1)
    sx = 1 if x1 < x2 else -1
    dy = -abs(y2 - y1)
    sy = 1 if y1 < y2 else -1
    error = dx + dy
    while True:
        canvas.put_local(ox, oy, x1, y1, color)
        if x1 == x2 and y1 == y2:
            break
        doubled = 2 * error
        if doubled >= dy:
            error += dy
            x1 += sx
        if doubled <= dx:
            error += dx
            y1 += sy


def star(canvas: Canvas, ox: int, oy: int, cx: int, cy: int, color: RGBA, arm: int = 2) -> None:
    for delta in range(-arm, arm + 1):
        canvas.put_local(ox, oy, cx + delta, cy, color)
        canvas.put_local(ox, oy, cx, cy + delta, color)
    if arm >= 3:
        for delta in (-1, 1):
            canvas.put_local(ox, oy, cx + delta, cy + delta, mix(color, (180, 236, 255, 255), 0.35))
    canvas.put_local(ox, oy, cx, cy, (255, 255, 255, 255))


def point_segment_distance(
    px: float, py: float, ax: float, ay: float, bx: float, by: float
) -> float:
    vx, vy = bx - ax, by - ay
    wx, wy = px - ax, py - ay
    length_sq = vx * vx + vy * vy
    t = 0.0 if length_sq == 0 else max(0.0, min(1.0, (wx * vx + wy * vy) / length_sq))
    dx, dy = px - (ax + t * vx), py - (ay + t * vy)
    return math.hypot(dx, dy)


def paint_cosmic_background(canvas: Canvas, seed: int) -> None:
    for y in range(canvas.height):
        for x in range(canvas.width):
            base = mix((7, 7, 23, 255), (12, 12, 36, 255), y / max(1, canvas.height - 1))
            rnd = hash01(x, y, seed)
            if rnd > 0.985:
                base = mix(base, (170, 206, 255, 255), 0.55)
            elif rnd > 0.965:
                base = mix(base, (92, 76, 153, 255), 0.45)
            canvas.put(x, y, base)


# --------------------------------------------------------------------------------------
# Astral Wraith atlas: eight 32x32 material cells on a 128x128 RGBA sheet
# --------------------------------------------------------------------------------------


def draw_wraith_cloth(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t, s = y / 31.0, x / 31.0
            wave = 0.5 + 0.5 * math.sin(x * 0.43 + y * 0.19)
            base = mix((24, 18, 58, 255), (47, 33, 96, 255), 0.3 + 0.47 * wave + 0.12 * s)
            base = mix(base, (88, 61, 148, 255), max(0.0, 1.0 - t) * 0.26)
            fold = math.sin((x - 4.0) * 0.55 + y * 0.10)
            base = shade(base, 0.92 + 0.10 * fold)
            c.put_local(ox, oy, x, y, base)
    # Silver-violet hems frame the robe.
    for x in range(32):
        c.put_local(ox, oy, x, 0, (164, 151, 217, 255))
        c.put_local(ox, oy, x, 1, (91, 77, 156, 255))
        c.put_local(ox, oy, x, 30, (74, 49, 132, 255))
        c.put_local(ox, oy, x, 31, (132, 114, 193, 255))
    # Etched constellation lines beneath the stars.
    thread = (72, 93, 154, 255)
    for x1, y1, x2, y2 in ((6, 7, 12, 12), (12, 12, 21, 9), (21, 9, 25, 20),
                            (25, 20, 23, 25), (23, 25, 17, 17), (17, 17, 12, 12),
                            (17, 17, 10, 23), (10, 23, 6, 27), (25, 20, 28, 23)):
        line(c, ox, oy, x1, y1, x2, y2, thread)
    sparkle = (201, 235, 255, 255)
    for cx, cy, arm in ((6, 7, 2), (12, 12, 1), (21, 9, 2), (25, 20, 2),
                        (23, 25, 1), (17, 17, 2), (10, 23, 1), (6, 27, 1), (28, 23, 1)):
        star(c, ox, oy, cx, cy, sparkle, arm)
    # The eight-pointed eclipse sigil on the chest.
    star(c, ox, oy, 16, 15, (190, 246, 255, 255), 4)
    rim = (110, 159, 216, 255)
    for dx, dy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        line(c, ox, oy, 16 + dx * 2, 15 + dy * 2, 16 + dx * 3, 15 + dy * 3, rim)


def draw_wraith_cloak(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t = y / 31.0
            wave = math.sin(x * 0.27 + y * 0.21) + 0.58 * math.sin(x * 0.52 - y * 0.36 + 0.8)
            base = mix((27, 21, 67, 255), (69, 41, 120, 255), 0.46 + 0.27 * wave + 0.12 * (1.0 - t))
            if wave > 0.68:
                base = mix(base, (63, 128, 166, 255), (wave - 0.68) * 0.72)
            if wave < -0.92:
                base = mix(base, (19, 16, 53, 255), 0.42)
            # Woven pin-lines running down the cloak.
            if x in (4, 5, 26, 27):
                base = mix(base, (136, 110, 185, 255), 0.24)
            c.put_local(ox, oy, x, y, base)
    for x in range(32):
        c.put_local(ox, oy, x, 0, (128, 111, 186, 255))
        c.put_local(ox, oy, x, 1, (69, 53, 126, 255))
        c.put_local(ox, oy, x, 30, (35, 31, 83, 255))
        c.put_local(ox, oy, x, 31, (99, 81, 153, 255))
    for cx, cy in ((5, 9), (8, 12), (23, 7), (26, 16), (24, 23), (7, 24), (14, 26), (18, 18), (11, 17)):
        if (cx + cy) % 3 == 0:
            star(c, ox, oy, cx, cy, (192, 220, 255, 255), 1)
        else:
            c.put_local(ox, oy, cx, cy, (152, 184, 234, 255))
            c.put_local(ox, oy, cx + 1, cy, (86, 96, 166, 255))
    # Rune lozenges stitched down the mantle.
    for cy in (8, 22):
        for dx, dy in ((0, -2), (-1, -1), (1, -1), (-2, 0), (2, 0), (-1, 1), (1, 1), (0, 2)):
            c.put_local(ox, oy, 16 + dx, cy + dy, (181, 163, 232, 255))


def draw_wraith_hood(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t = y / 31.0
            fold = math.sin((x - 15.5) * 0.23) * (0.25 + 0.6 * t)
            base = mix((81, 52, 135, 255), (30, 22, 72, 255), t ** 0.8)
            base = shade(base, 0.92 + 0.10 * fold + 0.06 * math.sin(x * 0.7 + y * 0.19))
            if y < 3:
                base = mix(base, (141, 112, 197, 255), (3 - y) * 0.20)
            if y > 28:
                base = mix(base, (35, 25, 88, 255), 0.35)
            c.put_local(ox, oy, x, y, base)
    for x in range(32):
        c.put_local(ox, oy, x, 0, (142, 115, 199, 255))
        c.put_local(ox, oy, x, 31, (88, 61, 146, 255))
    # Radiating folds from the crown to the lower cowl.
    for (x1, y1, x2, y2) in ((8, 2, 4, 25), (12, 2, 10, 28), (20, 2, 22, 28),
                             (24, 2, 28, 25), (16, 1, 16, 9)):
        line(c, ox, oy, x1, y1, x2, y2, (41, 29, 91, 255))
    for cx, cy in ((7, 8), (25, 10), (14, 20), (21, 23), (6, 22)):
        star(c, ox, oy, cx, cy, (179, 205, 251, 255), 1 if cx != 14 else 2)
    # Embroidered brow band on the upper cowl.
    for x in range(10, 22):
        c.put_local(ox, oy, x, 5, (205, 182, 239, 255))
    for dx, dy in ((0, -2), (-1, -1), (1, -1), (0, 0), (-1, 1), (1, 1), (0, 2)):
        c.put_local(ox, oy, 16 + dx, 8 + dy, (235, 216, 255, 255))


def draw_wraith_face(c: Canvas, ox: int, oy: int) -> None:
    # The void behind the cowl: nearly black with a faint cold nebula and tiny stars.
    for y in range(32):
        for x in range(32):
            base = mix((4, 6, 17, 255), (9, 25, 43, 255),
                       0.45 + 0.22 * math.sin(x * 0.19 + y * 0.13) + 0.14 * math.sin(y * 0.43))
            if hash01(x, y, 701) > 0.972:
                base = mix(base, (80, 142, 178, 255), 0.55)
            c.put_local(ox, oy, x, y, base)
    # Two slanted, softly glowing nebulous eyes.
    for y in range(32):
        for x in range(32):
            d_left = point_segment_distance(x, y, 4.5, 11.2, 13.0, 16.0)
            d_right = point_segment_distance(x, y, 26.5, 11.2, 18.0, 16.0)
            distance = min(d_left, d_right)
            if distance < 6.3:
                base = c.pixels[oy + y][ox + x]
                halo = (1.0 - distance / 6.3) ** 1.5
                if distance < 2.3:
                    c.put_local(ox, oy, x, y, (86, 235, 253, 255))
                elif distance < 1.15:
                    c.put_local(ox, oy, x, y, (243, 255, 255, 255))
                else:
                    c.put_local(ox, oy, x, y, mix(base, (45, 180, 224, 255), 0.25 + 0.68 * halo))
    # Bright pinpoints inside the slit pupils, three more stars drifting in the void below.
    for y in range(32):
        for x in range(32):
            d_left = point_segment_distance(x, y, 6.5, 12.4, 11.5, 15.2)
            d_right = point_segment_distance(x, y, 24.5, 12.4, 19.5, 15.2)
            if min(d_left, d_right) < 0.70:
                c.put_local(ox, oy, x, y, (249, 255, 255, 255))
    for cx, cy in ((5, 25), (15, 27), (25, 23), (21, 5), (9, 4)):
        star(c, ox, oy, cx, cy, (147, 211, 244, 255), 1)
    # A subtle raised rim keeps the black-glass face plate readable against the hood.
    for x in range(32):
        c.put_local(ox, oy, x, 0, (25, 35, 66, 255))
        c.put_local(ox, oy, x, 31, (17, 29, 54, 255))


def draw_wraith_wisp(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t = y / 31.0
            base = mix((23, 24, 67, 255), (31, 104, 144, 255), t ** 0.9)
            base = mix(base, (66, 188, 204, 255), max(0.0, (t - 0.48) / 0.52) * 0.74)
            ribbon = math.sin(x * 0.36 + y * 0.52 + math.sin(y * 0.38) * 1.7)
            if ribbon > 0.78:
                base = mix(base, (143, 229, 240, 255), (ribbon - 0.78) * 1.30)
            elif ribbon < -0.88:
                base = mix(base, (18, 39, 88, 255), 0.32)
            s = x / 31.0
            base = mix(base, (24, 100, 150, 255), 0.18 * math.sin(s * math.pi))
            c.put_local(ox, oy, x, y, base)
    for cx, cy in ((5, 5), (11, 9), (21, 6), (26, 12), (8, 17), (17, 15),
                   (24, 20), (13, 22), (6, 22)):
        star(c, ox, oy, cx, cy, (208, 242, 252, 255), 1)
    # Erode the lower edge into an irregular spectral fringe (alpha cutout).
    for x in range(32):
        tooth = 28 + ((x * 5 + 3) % 4)
        for y in range(24, 32):
            cut = y >= tooth
            if y >= 25 and (x * 7 + y * 3) % 17 == 0:
                cut = True
            if cut:
                c.put_local(ox, oy, x, y, TRANSPARENT)


def draw_wraith_scythe(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t = y / 31.0
            sheen = 0.5 + 0.5 * math.sin(x * 0.24 + y * 0.56)
            base = mix((195, 204, 234, 255), (91, 101, 162, 255), 0.22 + 0.65 * t + 0.10 * sheen)
            if (x + 2 * y) % 13 in (0, 1):
                base = mix(base, (234, 240, 255, 255), 0.48)
            if (x * 3 + y * 2) % 19 == 0:
                base = shade(base, 0.80)
            if hash01(x, y, 404) > 0.974:
                base = (241, 251, 255, 255)
            c.put_local(ox, oy, x, y, base)
    for x in range(32):
        c.put_local(ox, oy, x, 0, (239, 245, 255, 255))
        c.put_local(ox, oy, x, 1, (186, 202, 237, 255))
        c.put_local(ox, oy, x, 30, (72, 78, 132, 255))
        c.put_local(ox, oy, x, 31, (48, 54, 100, 255))
    # A star-metal grain and a few folded light bands running along the blade.
    for x in (3, 4, 27, 28):
        for y in range(3, 29):
            c.put_local(ox, oy, x, y, shade(c.pixels[oy + y][ox + x], 0.88))
    star(c, ox, oy, 16, 15, (190, 242, 255, 255), 3)


def draw_wraith_glow(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            distance = min(1.0, math.hypot(dx / 16.0, dy / 16.0))
            base = mix((251, 255, 255, 255), (117, 236, 255, 255), min(1.0, distance / 0.58))
            if distance > 0.50:
                base = mix((117, 236, 255, 255), (42, 110, 224, 255), (distance - 0.50) / 0.50)
            if abs(dx) + abs(dy) < 3.0:
                base = (252, 255, 255, 255)
            elif abs(dx) + abs(dy) < 7.0 and (int(abs(dx)) == int(abs(dy))):
                base = mix(base, (255, 255, 255, 255), 0.42)
            c.put_local(ox, oy, x, y, base)


def draw_wraith_hand(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t = y / 31.0
            wave = 0.5 + 0.5 * math.sin(x * 0.45 + y * 0.17)
            base = mix((207, 222, 255, 255), (120, 151, 218, 255), t * 0.88 + 0.05 * wave)
            if y in (10, 11, 22, 23):
                base = shade(base, 0.84)
            if y >= 26:
                base = mix(base, (211, 248, 255, 255), 0.45)
            if hash01(x, y, 88) > 0.975:
                base = (246, 253, 255, 255)
            c.put_local(ox, oy, x, y, base)


def build_wraith_atlas() -> Canvas:
    canvas = Canvas(128, 128)
    paint_cosmic_background(canvas, seed=11)
    cells: list[tuple[int, int, Callable[[Canvas, int, int], None]]] = [
        (0, 0, draw_wraith_cloth),
        (32, 0, draw_wraith_cloak),
        (64, 0, draw_wraith_hood),
        (96, 0, draw_wraith_face),
        (0, 32, draw_wraith_wisp),
        (32, 32, draw_wraith_scythe),
        (64, 32, draw_wraith_glow),
        (96, 32, draw_wraith_hand),
    ]
    for origin_x, origin_y, painter in cells:
        painter(canvas, origin_x, origin_y)
    return canvas


# --------------------------------------------------------------------------------------
# Star Crystal Golem atlas: eight 32x32 material cells on a 128x128 RGBA sheet
# --------------------------------------------------------------------------------------


def draw_golem_stone(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t = y / 31.0
            grain = (hash01(x // 2, y // 2, 13) - 0.5) * 0.48 + (hash01(x, y, 53) - 0.5) * 0.22
            base = mix((62, 67, 91, 255), (42, 47, 70, 255), t)
            base = shade(base, 1.0 + grain * 0.34)
            if y in (0, 1):
                base = mix(base, (89, 96, 126, 255), 0.25)
            if y in (30, 31):
                base = shade(base, 0.74)
            c.put_local(ox, oy, x, y, base)
    # Staggered masonry seams and shallow shadow gaps.
    for x in range(32):
        for sy in (10, 21):
            c.put_local(ox, oy, x, sy, (27, 31, 48, 255))
            c.put_local(ox, oy, x, sy + 1, mix(c.pixels[oy + sy + 1][ox + x], (104, 112, 144, 255), 0.30))
    for y in range(0, 10):
        c.put_local(ox, oy, 15, y, (28, 33, 50, 255))
    for y in range(11, 21):
        c.put_local(ox, oy, 7, y, (28, 33, 50, 255))
        c.put_local(ox, oy, 24, y, (28, 33, 50, 255))
    for y in range(22, 32):
        c.put_local(ox, oy, 17, y, (28, 33, 50, 255))
    # Fracture network with a one-pixel bevel and sparse mineral flecks.
    fractures = [
        (3, 4, 7, 7), (7, 7, 8, 11), (8, 11, 13, 14), (13, 14, 16, 18),
        (16, 18, 20, 19), (20, 19, 23, 23), (23, 23, 27, 25),
        (13, 14, 15, 10), (15, 10, 20, 8), (23, 23, 25, 29),
    ]
    for x1, y1, x2, y2 in fractures:
        line(c, ox, oy, x1, y1, x2, y2, (22, 26, 41, 255))
    for x1, y1, x2, y2 in fractures[:7]:
        line(c, ox, oy, x1 + 1, y1, x2 + 1, y2, (90, 98, 125, 255))
    for x, y in ((5, 17), (10, 6), (22, 4), (26, 15), (3, 27), (12, 27), (21, 28), (27, 8)):
        c.put_local(ox, oy, x, y, (126, 139, 168, 255))


def draw_golem_stone_light(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t = y / 31.0
            grain = (hash01(x // 2, y // 2, 37) - 0.5) * 0.36 + (hash01(x, y, 89) - 0.5) * 0.20
            base = mix((131, 143, 169, 255), (83, 95, 122, 255), t)
            strata = 0.5 + 0.5 * math.sin((x + 2 * y) * 0.31)
            base = shade(base, 0.95 + grain * 0.28 + 0.055 * strata)
            if y in (0, 1):
                base = mix(base, (172, 184, 207, 255), 0.25)
            if y in (30, 31):
                base = shade(base, 0.78)
            c.put_local(ox, oy, x, y, base)
    # Chiselled facets and bevel highlights.
    for coords in ((2, 9, 7, 3, 13, 7, 8, 9), (19, 22, 25, 17, 29, 20, 24, 24),
                   (6, 27, 10, 23, 17, 24, 13, 28), (20, 5, 24, 2, 28, 4, 24, 7)):
        x1, y1, x2, y2, x3, y3, x4, y4 = coords
        line(c, ox, oy, x1, y1, x2, y2, (166, 180, 203, 255))
        line(c, ox, oy, x2, y2, x3, y3, (147, 163, 188, 255))
        line(c, ox, oy, x3, y3, x4, y4, (74, 87, 113, 255))
        line(c, ox, oy, x4, y4, x1, y1, (86, 99, 127, 255))
    for x1, y1, x2, y2 in ((15, 0, 15, 6), (12, 6, 18, 7), (22, 13, 26, 14),
                            (2, 16, 8, 17), (10, 21, 15, 20), (17, 26, 22, 25)):
        line(c, ox, oy, x1, y1, x2, y2, (53, 64, 88, 255))
    for x, y in ((5, 13), (11, 10), (19, 11), (27, 27), (4, 20), (14, 29)):
        c.put_local(ox, oy, x, y, (186, 201, 224, 255))


def draw_golem_crystal(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t, s = y / 31.0, x / 31.0
            facet = 0.5 + 0.5 * math.sin((x * 0.24 + y * 0.31) * 3.1 + 0.7)
            base = mix((31, 33, 98, 255), (49, 143, 198, 255),
                       0.18 + 0.38 * s + 0.26 * (1.0 - t) + 0.14 * facet)
            diagonal = (x + y) % 13
            if diagonal == 0:
                base = (213, 248, 255, 255)
            elif diagonal == 1:
                base = mix(base, (164, 230, 255, 255), 0.55)
            elif diagonal == 2:
                base = shade(base, 0.62)
            counter = (x - y) % 19
            if counter == 0:
                base = mix(base, (141, 225, 247, 255), 0.42)
            elif counter == 1:
                base = shade(base, 0.74)
            if hash01(x, y, 707) > 0.978:
                base = (244, 254, 255, 255)
            c.put_local(ox, oy, x, y, base)
    # Deep blue bevels at the outer edge and a bright inclusion near the middle.
    for i in range(32):
        c.put_local(ox, oy, i, 0, (22, 27, 78, 255))
        c.put_local(ox, oy, i, 31, (21, 39, 104, 255))
        c.put_local(ox, oy, 0, i, (27, 32, 91, 255))
        c.put_local(ox, oy, 31, i, (24, 49, 119, 255))
    star(c, ox, oy, 17, 13, (207, 250, 255, 255), 3)


def draw_golem_glow(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            dx, dy = abs(x - 15.5), abs(y - 15.5)
            distance = min(1.0, (dx + dy) / 30.0)
            base = mix((252, 255, 255, 255), (119, 235, 255, 255), min(1.0, distance / 0.46))
            if distance > 0.42:
                base = mix((119, 235, 255, 255), (43, 114, 216, 255), (distance - 0.42) / 0.58)
            if (x + y) % 11 == 0:
                base = mix(base, (255, 255, 255, 255), 0.42)
            if (x - y) % 13 == 0:
                base = mix(base, (226, 251, 255, 255), 0.36)
            if dx + dy < 3.0:
                base = (254, 255, 255, 255)
            c.put_local(ox, oy, x, y, base)


def draw_golem_trim(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t, s = y / 31.0, x / 31.0
            brushed = 0.5 + 0.5 * math.sin(y * 0.92 + x * 0.15)
            base = mix((148, 144, 182, 255), (77, 77, 117, 255), 0.20 + 0.55 * t + 0.17 * s)
            base = shade(base, 0.92 + 0.13 * brushed)
            if y in (0, 1):
                base = mix(base, (205, 199, 235, 255), 0.35)
            if y in (30, 31):
                base = shade(base, 0.68)
            if x in (0, 1):
                base = mix(base, (178, 173, 213, 255), 0.25)
            c.put_local(ox, oy, x, y, base)
    # Engraved centre line and four star-metal rivets.
    for x in range(8, 24):
        c.put_local(ox, oy, x, 16, (54, 55, 91, 255))
        c.put_local(ox, oy, x, 17, (172, 166, 205, 255))
    for cx, cy in ((6, 6), (25, 6), (6, 25), (25, 25)):
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                distance = math.hypot(dx, dy)
                if distance <= 2.15:
                    color = (229, 197, 134, 255) if distance < 1.35 else (67, 61, 93, 255)
                    c.put_local(ox, oy, cx + dx, cy + dy, color)
        c.put_local(ox, oy, cx - 1, cy - 1, (255, 234, 180, 255))
    star(c, ox, oy, 16, 16, (224, 202, 148, 255), 2)


def draw_golem_face(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t = y / 31.0
            base = mix((5, 10, 22, 255), (11, 35, 50, 255), 0.30 + 0.55 * t)
            # Two polished reflection bands across the obsidian visor.
            for cx in (8.5, 23.0):
                reflection = max(0.0, 1.0 - abs(x - cx) / 3.1)
                reflection *= 0.5 + 0.5 * math.sin(y * 0.26 + cx)
                base = mix(base, (42, 108, 131, 255), reflection * 0.33)
            if hash01(x, y, 991) > 0.975:
                base = mix(base, (126, 197, 214, 255), 0.58)
            c.put_local(ox, oy, x, y, base)
    # A thin constellation etched across the lower glass.
    edge = (47, 91, 113, 255)
    for x1, y1, x2, y2 in ((7, 25, 12, 22), (12, 22, 17, 24), (17, 24, 23, 21), (23, 21, 26, 24)):
        line(c, ox, oy, x1, y1, x2, y2, edge)
    for cx, cy in ((7, 25), (12, 22), (17, 24), (23, 21), (26, 24)):
        star(c, ox, oy, cx, cy, (151, 219, 239, 255), 1)
    for i in range(32):
        c.put_local(ox, oy, i, 0, (23, 36, 58, 255))
        c.put_local(ox, oy, i, 31, (17, 36, 53, 255))


def draw_golem_plate(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            t, s = y / 31.0, x / 31.0
            base = mix((27, 29, 71, 255), (50, 52, 105, 255), 0.28 + 0.48 * (1.0 - t))
            sheen = 0.5 + 0.5 * math.sin((x * 0.34 + y * 0.28) * 1.9)
            base = shade(base, 0.90 + 0.17 * sheen - 0.12 * s)
            c.put_local(ox, oy, x, y, base)
    # Double enamel border: polished silver outside, muted gold inside.
    for i in range(32):
        for d, color in ((0, (151, 140, 184, 255)), (1, (92, 84, 138, 255)),
                         (3, (172, 143, 104, 255)), (4, (109, 92, 117, 255))):
            c.put_local(ox, oy, i, d, color)
            c.put_local(ox, oy, i, 31 - d, shade(color, 0.76))
            c.put_local(ox, oy, d, i, color)
            c.put_local(ox, oy, 31 - d, i, shade(color, 0.76))
    # Gold star-and-rings heraldry centered on the plate.
    gold = (245, 211, 133, 255)
    pale = (255, 241, 194, 255)
    for delta in range(-2, 3):
        for cx, cy in ((16 + delta, 16), (16, 16 + delta)):
            c.put_local(ox, oy, cx, cy, gold)
    for delta in range(-5, 6):
        c.put_local(ox, oy, 16 + delta, 16, gold if abs(delta) <= 4 else (111, 97, 150, 255))
        c.put_local(ox, oy, 16, 16 + delta, gold if abs(delta) <= 4 else (111, 97, 150, 255))
    for dx in (-2, -1, 1, 2):
        c.put_local(ox, oy, 16 + dx, 16 + dx, mix(gold, (112, 218, 243, 255), 0.34))
        c.put_local(ox, oy, 16 + dx, 16 - dx, mix(gold, (112, 218, 243, 255), 0.34))
    star(c, ox, oy, 16, 16, gold, 2)
    c.put_local(ox, oy, 16, 16, pale)
    for cx, cy in ((8, 8), (23, 8), (8, 23), (23, 23)):
        c.put_local(ox, oy, cx, cy, (121, 226, 247, 255))
        c.put_local(ox, oy, cx - 1, cy, (52, 139, 174, 255))
        c.put_local(ox, oy, cx + 1, cy, (52, 139, 174, 255))


def draw_golem_rune(c: Canvas, ox: int, oy: int) -> None:
    for y in range(32):
        for x in range(32):
            base = mix((6, 22, 38, 255), (12, 43, 55, 255), 0.35 + 0.45 * math.sin(y * 0.24 + x * 0.08))
            if y in (0, 1, 30, 31):
                base = (25, 74, 96, 255)
            if x in (0, 1, 30, 31):
                base = (20, 56, 80, 255)
            c.put_local(ox, oy, x, y, base)
    cyan = (104, 236, 250, 255)
    cyan_dim = (39, 117, 144, 255)
    gold = (255, 213, 126, 255)
    gold_dim = (135, 108, 67, 255)
    # Horizontal circuit spine.
    for x in range(3, 29):
        c.put_local(ox, oy, x, 15, gold_dim)
        c.put_local(ox, oy, x, 16, cyan_dim)
    # Four small lozenge nodes and a larger central star-node.
    for cx, color in ((5, cyan), (11, gold), (21, cyan), (27, gold)):
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                distance = abs(dx) + abs(dy)
                if distance <= 2:
                    c.put_local(ox, oy, cx + dx, 15 + dy, color if distance <= 1 else shade(color, 0.61))
        c.put_local(ox, oy, cx, 10, gold if color == cyan else cyan)
        c.put_local(ox, oy, cx, 21, cyan if color == gold else gold)
        c.put_local(ox, oy, cx, 11, shade(color, 0.55))
        c.put_local(ox, oy, cx, 20, shade(color, 0.55))
    for dy in range(-4, 5):
        for dx in range(-4, 5):
            distance = abs(dx) + abs(dy)
            if distance <= 4:
                color = (255, 244, 205, 255) if distance <= 1 else (
                    gold if distance <= 2 else ((160, 131, 79, 255) if distance <= 3 else gold_dim)
                )
                c.put_local(ox, oy, 16 + dx, 15 + dy, color)
    for dx, dy in ((-4, 0), (4, 0), (0, -4), (0, 4), (-3, -3), (3, -3), (-3, 3), (3, 3)):
        c.put_local(ox, oy, 16 + dx, 15 + dy, cyan if (dx + dy) % 2 else (255, 242, 193, 255))


def build_golem_atlas() -> Canvas:
    canvas = Canvas(128, 128)
    paint_cosmic_background(canvas, seed=29)
    cells: list[tuple[int, int, Callable[[Canvas, int, int], None]]] = [
        (0, 0, draw_golem_stone),
        (32, 0, draw_golem_stone_light),
        (64, 0, draw_golem_crystal),
        (96, 0, draw_golem_glow),
        (0, 32, draw_golem_trim),
        (32, 32, draw_golem_face),
        (64, 32, draw_golem_plate),
        (96, 32, draw_golem_rune),
    ]
    for origin_x, origin_y, painter in cells:
        painter(canvas, origin_x, origin_y)
    return canvas


# --------------------------------------------------------------------------------------
# Hand-pixelled 16x16 spawn egg icons (opaque pixels + transparent background)
# --------------------------------------------------------------------------------------


WRAITH_EGG_ART = [
    "................",
    "......OOOO......",
    "....OOPPPPOO....",
    "...OPPLLLLPPO...",
    "...OPLLLLLLPO...",
    "..OPPPLLPPPPPO..",
    "..OPPCCPPCCPPO..",
    ".OOPCCWPPCCWPPO.",
    ".OPPCCCPPCCCPPO.",
    ".OPPPPPPPPPPPPO.",
    ".OPGGCBBBBCGGPO.",
    ".OPPCCCCCCCCCPO.",
    "..OPPBCCCCBPPO..",
    "..ODPPBBBBPPPO..",
    "...OOPPPPPPOO...",
    ".....OOOOOO.....",
]

WRAITH_EGG_PALETTE: dict[str, RGBA] = {
    "O": (9, 7, 22, 255),
    "P": (56, 38, 110, 255),
    "L": (133, 108, 205, 255),
    "D": (31, 22, 66, 255),
    "C": (79, 229, 248, 255),
    "B": (29, 115, 172, 255),
    "W": (239, 254, 255, 255),
    "G": (255, 214, 126, 255),
}

GOLEM_EGG_ART = [
    "................",
    "......OOOO......",
    "....OOSSSSOO....",
    "...OSSLLLLSSO...",
    "...OSLCCCCLSO...",
    "..OSSLCCCCLSSO..",
    "..OSSCCCCCCSSO..",
    ".OSSSCCCCCCSSSO.",
    ".OSSGCCCCCCGSSO.",
    ".OSSGGCCCCGGSSO.",
    ".OSSSGCCCCGSSSO.",
    "OSSGGCCCCCCGGSSO",
    "OSSGGCCBBCCGGSSO",
    ".OSSSGGBBGGSSSO.",
    "..OODSSSSSSDOO..",
    "....OOOOOOOO....",
]

GOLEM_EGG_PALETTE: dict[str, RGBA] = {
    "O": (10, 13, 24, 255),
    "S": (82, 94, 124, 255),
    "L": (144, 158, 185, 255),
    "D": (47, 58, 83, 255),
    "C": (103, 226, 255, 255),
    "B": (43, 135, 192, 255),
    "G": (240, 190, 90, 255),
    "W": (239, 254, 255, 255),
}


def egg_icon(rows: Sequence[str], palette: dict[str, RGBA]) -> Canvas:
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError("Every spawn-egg art row must contain exactly 16 pixels")
    canvas = Canvas(16, 16)
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            if key == ".":
                continue
            if key not in palette:
                raise ValueError(f"Unknown spawn-egg palette key {key!r} at ({x}, {y})")
            canvas.put(x, y, palette[key])
    return canvas


# --------------------------------------------------------------------------------------
# JSON assets (item definitions/models, loot tables, lang fragments, spawning)
# --------------------------------------------------------------------------------------


def entity_loot_table(entity_id: str) -> dict[str, object]:
    main_items = {
        "astral_wraith": "astralweave:astral_fragment",
        "star_crystal_golem": "astralweave:astral_ingot",
    }
    bonus_items = {
        "astral_wraith": "minecraft:phantom_membrane",
        "star_crystal_golem": "minecraft:diamond",
    }
    return {
        "type": "minecraft:entity",
        "random_sequence": f"astralweave:entities/{entity_id}",
        "pools": [
            {
                "rolls": 1.0,
                "bonus_rolls": 0.0,
                "entries": [
                    {
                        "type": "minecraft:item",
                        "name": main_items[entity_id],
                        "functions": [
                            {
                                "function": "minecraft:set_count",
                                "add": False,
                                "count": {
                                    "type": "minecraft:uniform",
                                    "min": 1.0,
                                    "max": 2.0,
                                },
                            },
                            {
                                "function": "minecraft:enchanted_count_increase",
                                "enchantment": "minecraft:looting",
                                "count": {
                                    "type": "minecraft:uniform",
                                    "min": 0.0,
                                    "max": 1.0,
                                },
                            },
                        ],
                    }
                ],
            },
            {
                "rolls": 1.0,
                "bonus_rolls": 0.0,
                "conditions": [
                    {"condition": "minecraft:killed_by_player"},
                    {
                        "condition": "minecraft:random_chance_with_enchanted_bonus",
                        "enchantment": "minecraft:looting",
                        "unenchanted_chance": 0.025,
                        "enchanted_chance": {
                            "type": "minecraft:linear",
                            "base": 0.035,
                            "per_level_above_first": 0.01,
                        },
                    },
                ],
                "entries": [
                    {
                        "type": "minecraft:item",
                        "name": bonus_items[entity_id],
                    }
                ],
            },
        ],
    }


SPAWNERS = [
    {
        "type": "astralweave:astral_wraith",
        "weight": 18,
        "minCount": 1,
        "maxCount": 3,
    },
    {
        "type": "astralweave:star_crystal_golem",
        "weight": 6,
        "minCount": 1,
        "maxCount": 1,
    },
]

LANG_EN = {
    "entity.astralweave.astral_wraith": "Astral Wraith",
    "item.astralweave.astral_wraith_spawn_egg": "Astral Wraith Spawn Egg",
    "entity.astralweave.star_crystal_golem": "Star Crystal Golem",
    "item.astralweave.star_crystal_golem_spawn_egg": "Star Crystal Golem Spawn Egg",
}

LANG_ZH = {
    "entity.astralweave.astral_wraith": "星蚀游魂",
    "item.astralweave.astral_wraith_spawn_egg": "星蚀游魂刷怪蛋",
    "entity.astralweave.star_crystal_golem": "星晶魔像",
    "item.astralweave.star_crystal_golem_spawn_egg": "星晶魔像刷怪蛋",
}


def merge_lang_files() -> list[Path]:
    """Update only the four mob keys in the existing language files (explicit opt-in)."""
    changed: list[Path] = []
    for language, updates in (("en_us", LANG_EN), ("zh_cn", LANG_ZH)):
        path = ASSETS / "lang" / f"{language}.json"
        existing: dict[str, object] = {}
        if path.exists():
            existing = json.loads(path.read_text(encoding="utf-8"))
        existing.update(updates)
        write_json(path, existing)
        changed.append(path)
    return changed


def generate(preview_dir: Path | None = None, merge_lang: bool = False) -> list[Path]:
    generated: list[Path] = []

    # --- textures ---
    wraith_atlas = build_wraith_atlas()
    golem_atlas = build_golem_atlas()
    wraith_path = ASSETS / "textures/entity/astral_wraith.png"
    golem_path = ASSETS / "textures/entity/star_crystal_golem.png"
    write_png(wraith_path, wraith_atlas)
    write_png(golem_path, golem_atlas)
    generated.extend((wraith_path, golem_path))

    wraith_egg = egg_icon(WRAITH_EGG_ART, WRAITH_EGG_PALETTE)
    golem_egg = egg_icon(GOLEM_EGG_ART, GOLEM_EGG_PALETTE)
    for entity_id, icon in (("astral_wraith", wraith_egg), ("star_crystal_golem", golem_egg)):
        egg_id = f"{entity_id}_spawn_egg"
        icon_path = ASSETS / f"textures/item/{egg_id}.png"
        item_definition = ASSETS / f"items/{egg_id}.json"
        item_model = ASSETS / f"models/item/{egg_id}.json"
        write_png(icon_path, icon)
        write_json(
            item_definition,
            {"model": {"type": "minecraft:model", "model": f"astralweave:item/{egg_id}"}},
        )
        write_json(
            item_model,
            {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"astralweave:item/{egg_id}"},
            },
        )
        generated.extend((icon_path, item_definition, item_model))

    # --- entity loot tables ---
    for entity_id in ("astral_wraith", "star_crystal_golem"):
        loot_path = DATA / f"loot_table/entities/{entity_id}.json"
        write_json(loot_path, entity_loot_table(entity_id))
        generated.append(loot_path)

    # --- Overworld natural spawning (new file, two Monster spawn entries) ---
    modifier_path = DATA / "neoforge/biome_modifier/add_astral_mobs.json"
    write_json(
        modifier_path,
        {
            "type": "neoforge:add_spawns",
            "biomes": "#minecraft:is_overworld",
            "spawners": SPAWNERS,
        },
    )
    generated.append(modifier_path)

    # --- integration fragments for root-owned language files / dimension biomes ---
    en_fragment = FRAGMENTS / "en_us.fragment.json"
    zh_fragment = FRAGMENTS / "zh_cn.fragment.json"
    spawner_fragment = FRAGMENTS / "dimension_monster_spawners.fragment.json"
    write_json(en_fragment, LANG_EN)
    write_json(zh_fragment, LANG_ZH)
    write_json(spawner_fragment, SPAWNERS)
    generated.extend((en_fragment, zh_fragment, spawner_fragment))

    if merge_lang:
        generated.extend(merge_lang_files())

    if preview_dir is not None:
        preview_dir.mkdir(parents=True, exist_ok=True)
        write_png(preview_dir / "astral_wraith_atlas_x4.png", scaled(wraith_atlas, 4))
        write_png(preview_dir / "star_crystal_golem_atlas_x4.png", scaled(golem_atlas, 4))
        write_png(preview_dir / "astral_wraith_spawn_egg_x12.png", scaled(wraith_egg, 12))
        write_png(preview_dir / "star_crystal_golem_spawn_egg_x12.png", scaled(golem_egg, 12))
    return generated


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--preview-dir", type=Path, default=None, help="optional folder for enlarged inspection PNGs")
    parser.add_argument(
        "--merge-lang",
        action="store_true",
        help="also merge only the four mob keys into existing assets/astralweave/lang files",
    )
    args = parser.parse_args()
    outputs = generate(args.preview_dir, args.merge_lang)
    print(f"Generated {len(outputs)} files for astralweave:astral_wraith and astralweave:star_crystal_golem:")
    for path in outputs:
        try:
            label = path.relative_to(ROOT).as_posix()
        except ValueError:
            label = str(path)
        print(f"  {label}")
    if not args.merge_lang:
        print("Lang files untouched; merge the two fragment JSON objects into en_us.json / zh_cn.json.")
    if args.preview_dir is not None:
        print(f"Preview images written to {args.preview_dir}")


if __name__ == "__main__":
    main()
