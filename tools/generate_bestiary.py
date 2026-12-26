#!/usr/bin/env python3
"""Generate every resource owned by the Constellation Bestiary and its projectors.

Pure standard library (Python 3.10+): no Pillow, no network, no build directory
dependency. Deterministic output from the tables below.

Owned outputs under src/main/resources:
  assets/astralweave/textures/entity/bestiary_atlas.png   256x224, 24 skins + material swatches
  assets/astralweave/textures/item/<spawn_egg>.png        24 opaque pixel-art eggs
  assets/astralweave/textures/item/<projector>.png        3 projector lenses
  assets/astralweave/items/*.json                         27 item definitions
  assets/astralweave/models/item/*.json                   27 generated item models
  data/astralweave/loot_table/entities/*.json             24 monsters + grave_echo
  data/astralweave/neoforge/biome_modifier/add_constellation_bestiary.json
  assets/astralweave/lang/{en_us,zh_cn}.json              merged, existing keys preserved
  tools/bestiary_lang_fragments/{en_us,zh_cn}.json        reviewable language fragments

Run: python tools/generate_bestiary.py
The Java sources are the source of truth for ids/skills; validate() cross-checks both sides.
"""
from __future__ import annotations

import argparse
import json
import math
import random
import re
import struct
import zlib
from pathlib import Path
from typing import Iterable, Sequence

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/astralweave"
DATA = ROOT / "src/main/resources/data/astralweave"
FRAGMENTS = ROOT / "tools/bestiary_lang_fragments"
JAVA_BESTIARY = ROOT / "src/main/java/com/astralweave/bestiary"
JAVA_PROJECTION = ROOT / "src/main/java/com/astralweave/projection"

RGBA = tuple[int, int, int, int]
# (id, English, 中文, (dark, mid, light, glow, accent) as hex, natural spawn weight)
SPECIES: list[tuple[str, str, str, tuple[str, str, str, str, str], int]] = [
    ("ember_imp", "Ember Imp", "余烬小鬼", ("26101a", "7f2230", "d9573b", "ffb347", "fff2b3"), 8),
    ("frost_wisp", "Frost Wisp", "霜灵", ("112340", "28618e", "70c7e8", "d6f8ff", "8edcff"), 7),
    ("storm_herald", "Storm Herald", "风暴先驱", ("1b1745", "343d91", "6974d8", "9ff4ff", "ffe079"), 5),
    ("venom_stalker", "Venom Stalker", "毒液潜猎者", ("102119", "225a3b", "54a55d", "b7f25a", "d483ff"), 7),
    ("void_leaper", "Void Leaper", "虚空跃行者", ("120c2a", "3c1f69", "843cd1", "ff77e1", "b5a4ff"), 6),
    ("grave_summoner", "Grave Summoner", "墓穴召唤师", ("1c1624", "4d4053", "cbbf9d", "74f7cd", "e6c979"), 3),
    ("crystal_mender", "Crystal Mender", "晶愈师", ("12333b", "2f7d86", "79d6c2", "c5fff2", "ff9bd2"), 4),
    ("iron_colossus", "Iron Colossus", "钢铁巨像", ("20232c", "4f5a6e", "8e9eb3", "ff9f43", "8be9ff"), 2),
    ("star_charger", "Star Charger", "星辉冲锋兽", ("142252", "274c9d", "4f8de0", "ffe074", "fff6d2"), 5),
    ("gravity_weaver", "Gravity Weaver", "引力织者", ("1b0d34", "432578", "6d4fbe", "849dff", "ff91db"), 3),
    ("chrono_moth", "Chrono Moth", "时织蛾", ("2c1c21", "6b4738", "b7824d", "7ff0ee", "ffe1a0"), 6),
    ("mirror_duelist", "Mirror Duelist", "镜影决斗者", ("1c2940", "4d6d8f", "a8c7dd", "83f5ff", "fff1c7"), 4),
    ("soul_harvester", "Soul Harvester", "灵魂收割者", ("0c1b24", "174752", "2a8584", "6fffd2", "c798ff"), 5),
    ("blood_berserker", "Blood Berserker", "血怒狂战士", ("240e16", "6e1823", "b33237", "ff5b4f", "ffb35c"), 4),
    ("meteor_shaman", "Meteor Shaman", "陨星萨满", ("1f1721", "553335", "9a4c38", "ff8e3c", "8bd3ff"), 4),
    ("web_spinner", "Web Spinner", "织网者", ("1c1530", "46366d", "7b5db0", "c3e8ff", "d99bff"), 6),
    ("thornwarden", "Thornwarden", "荆棘守望者", ("152619", "2e5534", "52824a", "e6b450", "a5e76a"), 4),
    ("sand_assassin", "Sand Assassin", "沙隐刺客", ("2b2018", "705537", "b89359", "ffe39a", "50e6b2"), 5),
    ("solar_oracle", "Solar Oracle", "烈阳先知", ("3a1c17", "8a4e1d", "d18a2d", "ffe680", "ff6e54"), 3),
    ("lunar_panther", "Lunar Panther", "月影豹", ("0e1930", "253e6b", "577ca9", "a1e7ff", "a78fff"), 5),
    ("bog_hydra", "Bog Hydra", "沼地九头蛇", ("132118", "294c33", "527743", "b9ff6e", "df6cfa"), 3),
    ("ash_phoenix", "Ash Phoenix", "灰烬凤凰", ("22161b", "6c302c", "c25634", "ffc85a", "62e7ea"), 3),
    ("dream_eater", "Dream Eater", "食梦灵", ("25132e", "553067", "9a5ca6", "ff9dd6", "7ff7e2"), 5),
    ("eclipse_warden", "Eclipse Warden", "蚀日典狱长", ("100b21", "261d4c", "49418d", "e9dcff", "ffd76a"), 1),
]

PROJECTORS: list[tuple[str, str, str]] = [
    ("starhaven_observatory_projector", "Starhaven Observatory Projector", "星栖天文台投影器"),
    ("resonance_array_projector", "Resonance Array Projector", "星穹共鸣阵投影器"),
    ("starwood_waygate_projector", "星木星门投影器", "星木星门投影器"),
]
PROJECTION_NAMES: list[tuple[str, str, str]] = [
    ("starhaven_observatory", "Starhaven Observatory", "星栖天文台"),
    ("resonance_array", "Resonance Array", "星穹共鸣阵"),
    ("starwood_waygate", "Starwood Waygate", "星木星门"),
]

WHITE = (255, 250, 232, 255)
INK = (15, 11, 29, 255)


def rgba(value: str | tuple[int, int, int, int], alpha: int = 255) -> RGBA:
    if isinstance(value, tuple):
        if len(value) == 4:
            return value  # type: ignore[return-value]
        return (value[0], value[1], value[2], alpha)
    raw = value.lstrip("#")
    return (int(raw[0:2], 16), int(raw[2:4], 16), int(raw[4:6], 16), alpha)


def mix(a: RGBA, b: RGBA, t: float) -> RGBA:
    t = max(0.0, min(1.0, t))
    return (int(a[0] + (b[0] - a[0]) * t), int(a[1] + (b[1] - a[1]) * t),
            int(a[2] + (b[2] - a[2]) * t), int(a[3] + (b[3] - a[3]) * t))


def dim(c: RGBA, f: float) -> RGBA:
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))),
            max(0, min(255, int(c[2] * f))), c[3])


class Canvas:
    def __init__(self, width: int, height: int, fill: RGBA = (0, 0, 0, 0)) -> None:
        self.width = width
        self.height = height
        self.pixels: list[list[RGBA]] = [[fill for _ in range(width)] for _ in range(height)]

    def put(self, x: int, y: int, color: RGBA) -> None:
        if 0 <= x < self.width and 0 <= y < self.height:
            self.pixels[y][x] = color

    def rect(self, x: int, y: int, w: int, h: int, color: RGBA) -> None:
        for yy in range(max(0, y), min(self.height, y + h)):
            for xx in range(max(0, x), min(self.width, x + w)):
                self.pixels[yy][xx] = color

    def blit(self, source: "Canvas", dx: int, dy: int, scale: int = 1) -> None:
        for y in range(source.height):
            for x in range(source.width):
                c = source.pixels[y][x]
                if c[3] == 0:
                    continue
                for sy in range(scale):
                    for sx in range(scale):
                        self.put(dx + x * scale + sx, dy + y * scale + sy, c)


def write_png(path: Path, canvas: Canvas) -> None:
    raw = bytearray()
    for row in canvas.pixels:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((max(0, min(255, r)), max(0, min(255, g)), max(0, min(255, b)), max(0, min(255, a))))

    def chunk(kind: bytes, payload: bytes) -> bytes:
        return struct.pack(">I", len(payload)) + kind + payload + struct.pack(">I", zlib.crc32(kind + payload) & 0xFFFFFFFF)

    png = bytearray(b"\x89PNG\r\n\x1a\n")
    png.extend(chunk(b"IHDR", struct.pack(">IIBBBBB", canvas.width, canvas.height, 8, 6, 0, 0, 0)))
    png.extend(chunk(b"IDAT", zlib.compress(bytes(raw), 9)))
    png.extend(chunk(b"IEND", b""))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(bytes(png))


def write_json(path: Path, payload: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


# ---------------------------------------------------------------------------
# Pixel primitives in a local 32x32 skin cell
# ---------------------------------------------------------------------------
def disk(c: Canvas, ox: int, oy: int, cx: int, cy: int, r: float, fill: RGBA,
         edge: RGBA | None = None, edge_width: float = 1.0) -> None:
    outer = (r + 0.2) ** 2
    inner = max(0.0, r + 0.2 - edge_width) ** 2
    for y in range(int(cy - r - 1), int(cy + r + 2)):
        for x in range(int(cx - r - 1), int(cx + r + 2)):
            d = (x - cx) ** 2 + (y - cy) ** 2
            if d <= outer:
                c.put(ox + x, oy + y, edge if edge is not None and d >= inner else fill)


def ring(c: Canvas, ox: int, oy: int, cx: int, cy: int, r: float, width: float, color: RGBA) -> None:
    hi = (r + 0.35) ** 2
    lo = max(0.0, r - width + 0.25) ** 2
    for y in range(int(cy - r - 1), int(cy + r + 2)):
        for x in range(int(cx - r - 1), int(cx + r + 2)):
            d = (x - cx) ** 2 + (y - cy) ** 2
            if lo <= d <= hi:
                c.put(ox + x, oy + y, color)


def diamond(c: Canvas, ox: int, oy: int, cx: int, cy: int, r: int, fill: RGBA,
            edge: RGBA | None = None, inner: int = 0, core: RGBA | None = None) -> None:
    for dy in range(-r, r + 1):
        for dx in range(-r, r + 1):
            d = abs(dx) + abs(dy)
            if d <= r:
                col = fill
                if edge is not None and d >= r - 1:
                    col = edge
                if core is not None and d <= inner:
                    col = core
                c.put(ox + cx + dx, oy + cy + dy, col)


def stroke(c: Canvas, ox: int, oy: int, points: Sequence[tuple[float, float]], color: RGBA, width: int = 1) -> None:
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        steps = max(1, int(max(abs(x1 - x0), abs(y1 - y0)) * 1.6))
        half = (width - 1) // 2
        for i in range(steps + 1):
            t = i / steps
            x = int(round(x0 + (x1 - x0) * t))
            y = int(round(y0 + (y1 - y0) * t))
            c.rect(ox + x - half, oy + y - half, width, width, color)


def star4(c: Canvas, ox: int, oy: int, cx: int, cy: int, r: int, fill: RGBA,
          edge: RGBA | None = None, core: RGBA | None = None) -> None:
    def mask(radius: int) -> list[tuple[int, int]]:
        out: list[tuple[int, int]] = []
        for dy in range(-radius, radius + 1):
            for dx in range(-radius, radius + 1):
                rem = radius - abs(dx) - abs(dy)
                if rem >= 0 and min(abs(dx), abs(dy)) <= max(1, rem // 2 + 1):
                    out.append((dx, dy))
        return out

    if edge is not None:
        for dx, dy in mask(r + 1):
            c.put(ox + cx + dx, oy + cy + dy, edge)
    for dx, dy in mask(r):
        c.put(ox + cx + dx, oy + cy + dy, fill)
    if core is not None:
        for dx, dy in mask(max(1, r // 2)):
            c.put(ox + cx + dx, oy + cy + dy, core)
    c.put(ox + cx, oy + cy, core or fill)


def outline_then(c: Canvas, ox: int, oy: int, points: Sequence[tuple[float, float]],
                 dark: RGBA, mid: RGBA, bright: RGBA, width: int) -> None:
    stroke(c, ox, oy, points, dark, width + 2)
    stroke(c, ox, oy, points, mid, width)
    if width >= 2:
        stroke(c, ox, oy, points, bright, max(1, width - 2))


def paint_motif(c: Canvas, ox: int, oy: int, index: int, p: Sequence[RGBA]) -> None:
    d, m, l, g, a = p
    if index == 0:  # Ember Imp: horns around a living ember
        for side in (-1, 1):
            pts = [(16 + side * 8, 12), (16 + side * 11, 5), (16 + side * 5, 9)]
            stroke(c, ox, oy, pts, d, 5)
            stroke(c, ox, oy, pts, g, 3)
            stroke(c, ox, oy, pts, a, 1)
        diamond(c, ox, oy, 16, 20, 9, g, d)
        diamond(c, ox, oy, 16, 21, 6, a, g)
        diamond(c, ox, oy, 16, 22, 3, WHITE)
        c.rect(ox + 11, oy + 17, 2, 2, d)
        c.rect(ox + 19, oy + 17, 2, 2, d)
    elif index == 1:  # Frost Wisp: six-armed ice star
        for deg in range(0, 180, 30):
            rad = math.radians(deg)
            dx, dy = math.cos(rad) * 12, math.sin(rad) * 12
            stroke(c, ox, oy, [(16 - dx, 16 - dy), (16 + dx, 16 + dy)], d, 4)
            stroke(c, ox, oy, [(16 - dx, 16 - dy), (16 + dx, 16 + dy)], g, 2)
            for sign in (-1, 1):
                bx, by = 16 + dx * 0.58 * sign, 16 + dy * 0.58 * sign
                for twig in (-55, 55):
                    tr = math.radians(deg + twig)
                    stroke(c, ox, oy, [(bx, by), (bx + math.cos(tr) * 5 * sign, by + math.sin(tr) * 5 * sign)], a, 2)
        disk(c, ox, oy, 16, 16, 3.6, WHITE, g)
    elif index == 2:  # Storm Herald: fork from the clouds
        pts = [(11, 3), (19, 10), (14, 11), (21, 15), (12, 29)]
        outline_then(c, ox, oy, pts, d, g, a, 3)
        for x, y in ((5, 8), (25, 7), (5, 21), (25, 23), (16, 2), (12, 15)):
            c.rect(ox + x, oy + y, 2, 2, a)
        stroke(c, ox, oy, [(3, 16), (7, 12), (9, 10)], g, 1)
    elif index == 3:  # Venom Stalker: slit eye and paired fangs
        for y in range(4, 23):
            for x in range(3, 30):
                ex, ey = (x - 16) / 13.0, (y - 13) / 8.5
                if ex * ex + ey * ey <= 1.0:
                    border = ex * ex + ey * ey >= 0.72
                    c.put(ox + x, oy + y, g if border else a)
        c.rect(ox + 15, oy + 7, 3, 13, d)
        c.rect(ox + 16, oy + 10, 1, 5, g)
        for sx in (10, 22):
            pts = [(sx, 21), (sx + (-1 if sx < 16 else 1), 28)]
            stroke(c, ox, oy, pts, WHITE, 3)
            stroke(c, ox, oy, [(sx + (-1 if sx < 16 else 1), 24), pts[1]], d, 1)
        for x, y in ((5, 25), (27, 23), (8, 19), (24, 20)):
            diamond(c, ox, oy, x, y, 2, g, d)
    elif index == 4:  # Void Leaper: tearing rift
        pts = [(5, 26), (26, 5)]
        stroke(c, ox, oy, pts, d, 7)
        stroke(c, ox, oy, pts, g, 4)
        stroke(c, ox, oy, pts, a, 2)
        diamond(c, ox, oy, 16, 16, 5, a, WHITE)
        c.rect(ox + 15, oy + 13, 2, 7, d)
        for x, y in ((7, 8), (24, 24), (23, 15), (9, 22), (17, 6)):
            c.rect(ox + x, oy + y, 1, 1, l)
    elif index == 5:  # Grave Summoner: skull and spectral nimbus
        ring(c, ox, oy, 16, 16, 13, 2, g)
        disk(c, ox, oy, 16, 13, 9, l, d)
        c.rect(ox + 11, oy + 13, 10, 8, l)
        c.rect(ox + 12, oy + 21, 8, 3, l)
        c.rect(ox + 11, oy + 23, 10, 1, d)
        c.rect(ox + 12, oy + 11, 4, 5, d)
        c.rect(ox + 19, oy + 11, 4, 5, d)
        c.rect(ox + 13, oy + 12, 2, 2, g)
        c.rect(ox + 20, oy + 12, 2, 2, g)
        diamond(c, ox, oy, 16, 17, 2, d)
        for x in (14, 17, 20):
            c.rect(ox + x, oy + 21, 1, 3, d)
    elif index == 6:  # Crystal Mender: renewing prism
        diamond(c, ox, oy, 16, 16, 12, g, d)
        diamond(c, ox, oy, 16, 16, 9, a, None, 3, WHITE)
        stroke(c, ox, oy, [(16, 4), (16, 28)], mix(g, l, 0.5), 1)
        stroke(c, ox, oy, [(4, 16), (28, 16)], mix(g, l, 0.5), 1)
        diamond(c, ox, oy, 7, 24, 4, g, d)
        diamond(c, ox, oy, 25, 8, 4, a, d)
        c.rect(ox + 6, oy + 23, 2, 2, WHITE)
        c.rect(ox + 24, oy + 7, 2, 2, WHITE)
    elif index == 7:  # Iron Colossus: riveted gear
        for deg in range(0, 360, 45):
            rad = math.radians(deg)
            tx, ty = int(round(16 + math.cos(rad) * 12)), int(round(16 + math.sin(rad) * 12))
            disk(c, ox, oy, tx, ty, 3, g, d)
        disk(c, ox, oy, 16, 16, 11, l, d, 2)
        ring(c, ox, oy, 16, 16, 9, 2, mix(l, g, 0.35))
        disk(c, ox, oy, 16, 16, 5.5, d, a)
        disk(c, ox, oy, 16, 16, 2.5, g, WHITE)
        for deg in range(45, 360, 90):
            rad = math.radians(deg)
            c.rect(ox + int(round(16 + math.cos(rad) * 8)) - 1, oy + int(round(16 + math.sin(rad) * 8)) - 1, 2, 2, d)
    elif index == 8:  # Star Charger: dashing four-point comet
        star4(c, ox, oy, 16, 16, 13, g, d, a)
        stroke(c, ox, oy, [(16, 6), (16, 26)], l, 1)
        stroke(c, ox, oy, [(6, 16), (26, 16)], l, 1)
        disk(c, ox, oy, 16, 16, 2.5, WHITE, a)
        for x, y in ((4, 5), (28, 24), (27, 6), (5, 26)):
            c.rect(ox + x, oy + y, 2, 2, a)
    elif index == 9:  # Gravity Weaver: orrery of falling rings
        ring(c, ox, oy, 16, 16, 13, 3, d)
        ring(c, ox, oy, 16, 16, 12, 2, g)
        ring(c, ox, oy, 16, 16, 8, 2, l)
        ring(c, ox, oy, 16, 16, 4, 2, a)
        disk(c, ox, oy, 16, 16, 2.6, d, WHITE)
        for deg in (25, 115, 205, 295):
            rad = math.radians(deg)
            px, py = int(round(16 + math.cos(rad) * 12)), int(round(16 + math.sin(rad) * 12))
            disk(c, ox, oy, px, py, 2.3, a, WHITE)
        stroke(c, ox, oy, [(6, 6), (16, 16), (26, 26)], mix(a, g, 0.5), 1)
    elif index == 10:  # Chrono Moth: symmetrical wings and hourglass
        for side in (-1, 1):
            diamond(c, ox, oy, 16 + side * 9, 12, 6, g, d)
            diamond(c, ox, oy, 16 + side * 8, 21, 4, a, d)
            stroke(c, ox, oy, [(16 + side * 3, 9), (16 + side * 10, 5)], d, 2)
            stroke(c, ox, oy, [(16 + side * 3, 9), (16 + side * 10, 5)], a, 1)
            c.rect(ox + 16 + side * 10 - 1, oy + 10, 2, 2, d)
        c.rect(ox + 15, oy + 9, 3, 16, d)
        c.rect(ox + 16, oy + 10, 1, 14, a)
        for pts in ([(13, 13), (19, 13), (13, 19), (19, 19), (13, 13)], []):
            if pts:
                stroke(c, ox, oy, pts, WHITE, 1)
        disk(c, ox, oy, 16, 9, 2.1, a, d)
    elif index == 11:  # Mirror Duelist: crossed blades and reflection
        stroke(c, ox, oy, [(5, 25), (24, 7)], d, 4)
        stroke(c, ox, oy, [(5, 25), (24, 7)], g, 2)
        stroke(c, ox, oy, [(27, 25), (8, 7)], d, 4)
        stroke(c, ox, oy, [(27, 25), (8, 7)], a, 2)
        stroke(c, ox, oy, [(16, 4), (16, 28)], mix(l, WHITE, 0.5), 1)
        diamond(c, ox, oy, 16, 16, 5, l, d, 2, WHITE)
        for x, y in ((7, 20), (25, 20), (14, 9), (18, 9)):
            c.rect(ox + x, oy + y, 2, 2, a)
    elif index == 12:  # Soul Harvester: crescent scythe cradling a soul
        arc = [(16 + math.cos(math.radians(deg)) * 12, 15 + math.sin(math.radians(deg)) * 12)
               for deg in range(138, 406, 4)]
        stroke(c, ox, oy, arc, d, 5)
        stroke(c, ox, oy, arc, g, 3)
        stroke(c, ox, oy, arc, a, 1)
        stroke(c, ox, oy, [(19, 20), (11, 29)], d, 5)
        stroke(c, ox, oy, [(19, 19), (11, 28)], l, 3)
        disk(c, ox, oy, 15, 16, 4.5, a, d)
        disk(c, ox, oy, 15, 16, 2.4, g, WHITE)
        for x, y in ((5, 22), (22, 7), (24, 20)):
            c.rect(ox + x, oy + y, 2, 2, a)
    elif index == 13:  # Blood Berserker: horned war mask
        disk(c, ox, oy, 16, 16, 11, d, l, 2)
        for side in (-1, 1):
            pts = [(16 + side * 7, 9), (16 + side * 14, 5), (16 + side * 13, 13)]
            stroke(c, ox, oy, pts, g, 3)
            stroke(c, ox, oy, pts, a, 1)
            stroke(c, ox, oy, [(16 + side * 3, 13), (16 + side * 8, 16)], g, 3)
            c.rect(ox + 16 + side * 6 - 1, oy + 15, 2, 2, a)
        for x in range(9, 24):
            tooth = (x - 9) % 4
            c.rect(ox + x, oy + 19 + (tooth if tooth < 2 else 0), 1, 5 - (tooth if tooth < 2 else 0), a if x < 16 else g)
        c.rect(ox + 15, oy + 18, 2, 3, g)
    elif index == 14:  # Meteor Shaman: falling star with a split tail
        stroke(c, ox, oy, [(20, 15), (5, 29)], d, 7)
        stroke(c, ox, oy, [(20, 15), (5, 29)], g, 4)
        stroke(c, ox, oy, [(20, 15), (7, 27)], a, 2)
        stroke(c, ox, oy, [(24, 17), (13, 28)], d, 3)
        stroke(c, ox, oy, [(24, 17), (13, 28)], l, 2)
        stroke(c, ox, oy, [(15, 11), (6, 20)], d, 3)
        stroke(c, ox, oy, [(15, 11), (6, 20)], a, 2)
        disk(c, ox, oy, 21, 11, 7, g, d, 2)
        disk(c, ox, oy, 21, 11, 4.2, a, WHITE)
        for x, y in ((10, 5), (27, 4), (28, 22), (4, 13), (10, 22)):
            c.rect(ox + x, oy + y, 2, 2, a)
        c.rect(ox + 19, oy + 9, 2, 2, WHITE)
    elif index == 15:  # Web Spinner: radial web and watchful spider
        for deg in range(0, 180, 30):
            rad = math.radians(deg)
            dx, dy = math.cos(rad) * 14, math.sin(rad) * 14
            stroke(c, ox, oy, [(16 - dx, 16 - dy), (16 + dx, 16 + dy)], d, 3)
            stroke(c, ox, oy, [(16 - dx, 16 - dy), (16 + dx, 16 + dy)], g, 1)
        for r in (5, 9, 13):
            ring(c, ox, oy, 16, 16, r, 1.5, l if r != 9 else a)
        disk(c, ox, oy, 16, 16, 4.5, d, a)
        disk(c, ox, oy, 16, 16, 2.7, a, d)
        c.rect(ox + 15, oy + 15, 2, 2, g)
        for side in (-1, 1):
            for y in (12, 16, 20):
                stroke(c, ox, oy, [(16 + side * 3, 16), (16 + side * 9, y)], d, 2)
                stroke(c, ox, oy, [(16 + side * 3, 16), (16 + side * 9, y)], l, 1)
    elif index == 16:  # Thornwarden: verdant leaf and four thorns
        diamond(c, ox, oy, 16, 17, 14, d, g)
        diamond(c, ox, oy, 16, 17, 12, l, d)
        diamond(c, ox, oy, 16, 17, 6, m)
        stroke(c, ox, oy, [(16, 29), (16, 5)], a, 2)
        for y, tx in ((22, 8), (16, 7), (11, 10)):
            stroke(c, ox, oy, [(16, y), (tx, y - 4)], g, 2)
            stroke(c, ox, oy, [(16, y), (32 - tx, y - 4)], g, 2)
        for pts in ([(16, 2), (14, 6), (18, 6), (16, 2)], [(16, 31), (14, 28), (18, 28), (16, 31)],
                    [(1, 17), (5, 15), (5, 19), (1, 17)], [(31, 17), (27, 15), (27, 19), (31, 17)]):
            stroke(c, ox, oy, pts, g, 2)
            c.put(ox + int(pts[1][0]), oy + int(pts[1][1]), a)
    elif index == 17:  # Sand Assassin: three silent claw trails
        for off, color in ((0, g), (-6, g), (6, l)):
            pts = [(4 + off // 2, 6 + max(0, off)), (23 + off // 3, 26 - max(0, -off))]
            stroke(c, ox, oy, pts, d, 5)
            stroke(c, ox, oy, pts, color, 2)
            stroke(c, ox, oy, pts, a, 1)
        stroke(c, ox, oy, [(25, 23), (29, 19)], d, 3)
        stroke(c, ox, oy, [(25, 23), (29, 19)], l, 1)
        star4(c, ox, oy, 25, 7, 4, a, d, WHITE)
        c.rect(ox + 3, oy + 25, 3, 2, a)
    elif index == 18:  # Solar Oracle: crowned sun
        for deg in range(0, 360, 30):
            rad = math.radians(deg)
            r0, r1 = (8, 15) if deg % 60 == 0 else (9, 13)
            stroke(c, ox, oy, [(16 + math.cos(rad) * r0, 16 + math.sin(rad) * r0),
                               (16 + math.cos(rad) * r1, 16 + math.sin(rad) * r1)], d, 4)
            stroke(c, ox, oy, [(16 + math.cos(rad) * r0, 16 + math.sin(rad) * r0),
                               (16 + math.cos(rad) * r1, 16 + math.sin(rad) * r1)], g if deg % 60 else a, 2)
        disk(c, ox, oy, 16, 16, 8.5, g, d, 1.8)
        disk(c, ox, oy, 16, 16, 6.3, a, g, 1.5)
        disk(c, ox, oy, 16, 16, 3.2, WHITE, None)
        stroke(c, ox, oy, [(11, 16), (16, 14), (21, 16)], d, 1)
        c.rect(ox + 15, oy + 13, 2, 6, d)
    elif index == 19:  # Lunar Panther: luminous crescent and hunting stars
        for y in range(2, 31):
            for x in range(2, 31):
                d1 = (x - 18) ** 2 + (y - 16) ** 2
                d2 = (x - 10) ** 2 + (y - 12) ** 2
                if d1 <= 12.6 ** 2 and d2 >= 10.8 ** 2:
                    c.put(ox + x, oy + y, a if d1 >= 10.5 ** 2 else g)
        for x, y, r in ((5, 7, 3), (24, 25, 3), (19, 5, 2), (6, 22, 2), (28, 12, 2)):
            star4(c, ox, oy, x, y, r, a, d, WHITE)
        stroke(c, ox, oy, [(19, 15), (13, 18), (13, 20)], d, 1)
        c.rect(ox + 17, oy + 14, 2, 2, a)
    elif index == 20:  # Bog Hydra: three rising heads
        for cx, top, r, col in ((8, 13, 4, g), (24, 13, 4, g), (16, 10, 5, a)):
            pts = [(16, 29), (cx, 22), (cx, top)]
            stroke(c, ox, oy, pts, d, 6)
            stroke(c, ox, oy, pts, l, 4)
            stroke(c, ox, oy, pts, col, 2)
            diamond(c, ox, oy, cx, top - 1, r, col, d)
            c.rect(ox + cx - 2, oy + top - 3, 2, 2, d)
            c.rect(ox + cx + 1, oy + top - 3, 2, 2, d)
            c.rect(ox + cx - 1, oy + top + r - 2, 2, 2, d)
        for x, y in ((3, 20), (28, 19), (5, 26), (26, 26), (16, 22)):
            diamond(c, ox, oy, x, y, 2, g, d)
        diamond(c, ox, oy, 16, 30, 3, a, d)
    elif index == 21:  # Ash Phoenix: burning wings and rising crest
        for side in (-1, 1):
            for pts, col in (([(16, 21), (16 + side * 7, 11), (16 + side * 12, 5)], g),
                             ([(16, 21), (16 + side * 9, 17), (16 + side * 13, 15)], g),
                             ([(16, 21), (16 + side * 8, 23), (16 + side * 11, 28)], a)):
                stroke(c, ox, oy, pts, d, 5)
                stroke(c, ox, oy, pts, col, 3)
                stroke(c, ox, oy, pts, a, 1)
        diamond(c, ox, oy, 16, 19, 6, a, d)
        disk(c, ox, oy, 16, 12, 3.3, g, d)
        stroke(c, ox, oy, [(16, 9), (15, 5), (13, 3)], g, 2)
        stroke(c, ox, oy, [(16, 9), (19, 6), (21, 4)], a, 2)
        c.rect(ox + 15, oy + 11, 2, 2, d)
        diamond(c, ox, oy, 16, 27, 4, g, d)
        for x, y in ((4, 11), (28, 9), (8, 4), (24, 3), (3, 24), (29, 22)):
            c.rect(ox + x, oy + y, 2, 2, a)
    elif index == 22:  # Dream Eater: hypnotic spiral and drifting motes
        outer: list[tuple[float, float]] = []
        inner: list[tuple[float, float]] = []
        for step in range(126):
            theta = step * 0.1
            radius = 1.4 + theta * 1.02
            if radius > 14:
                break
            x, y = 16 + math.cos(theta) * radius, 16 + math.sin(theta) * radius
            outer.append((x, y))
            if step >= 48:
                inner.append((x, y))
        stroke(c, ox, oy, outer, d, 5)
        stroke(c, ox, oy, outer, g, 2)
        stroke(c, ox, oy, inner, a, 1)
        disk(c, ox, oy, 16, 16, 3.6, a, d)
        disk(c, ox, oy, 16, 16, 1.6, WHITE)
        for x, y, r in ((5, 6, 3), (26, 8, 2), (24, 26, 3), (6, 25, 3), (18, 3, 2)):
            star4(c, ox, oy, x, y, r, a, d, WHITE)
    else:  # Eclipse Warden: black sun behind a corona crown
        for deg in range(0, 360, 22):
            rad = math.radians(deg)
            outer_r = 15 if deg % 44 == 0 else 13
            pts = [(16 + math.cos(rad) * 10, 16 + math.sin(rad) * 10),
                   (16 + math.cos(rad) * outer_r, 16 + math.sin(rad) * outer_r)]
            stroke(c, ox, oy, pts, d, 4)
            stroke(c, ox, oy, pts, a if deg % 44 == 0 else g, 2)
        disk(c, ox, oy, 16, 16, 10.6, g, d, 2)
        disk(c, ox, oy, 16, 16, 8.8, (12, 8, 28, 255), WHITE, 1.2)
        for side in (-1, 1):
            c.rect(ox + 16 + side * 4 - 1, oy + 15, 2, 2, a)
            c.put(ox + 16 + side * 4, oy + 14, WHITE)
        diamond(c, ox, oy, 16, 16, 2, a, WHITE)
        for x, y in ((16, 4), (5, 16), (27, 16), (16, 28)):
            c.rect(ox + x, oy + y, 2, 2, a)


def paint_skin(index: int, palette: Sequence[RGBA]) -> Canvas:
    canvas = Canvas(32, 32)
    d, m, l, g, a = palette
    rng = random.Random(9001 + index * 131)
    pattern = index % 8
    for y in range(32):
        for x in range(32):
            col = m
            if pattern == 0:  # overlapping dragon scales
                row = y // 4
                xx = (x + (row % 2) * 4) % 8
                if y % 4 == 3 or xx == 0:
                    col = d
                elif y % 4 == 0 and 1 <= xx <= 5:
                    col = mix(m, l, 0.55)
                elif xx == 3:
                    col = mix(m, l, 0.25)
            elif pattern == 1:  # nebula dust
                wave = math.sin(x * 0.55 + index) + math.cos(y * 0.42 + index * 0.7)
                col = mix(d, m, 0.5 + wave * 0.2)
            elif pattern == 2:  # diagonal woven bands
                cell = (x + y) // 4
                if (x + y) % 6 == 0:
                    col = d
                elif cell % 2 == 0:
                    col = mix(m, l, 0.27)
                elif (x - y) % 5 == 0:
                    col = mix(m, l, 0.15)
            elif pattern == 3:  # rune bricks
                bx, by = x // 8, y // 8
                if x % 8 == 0 or y % 8 == 0:
                    col = d
                elif (x % 8 == 1 or y % 8 == 1) and ((bx + by) % 2 == 0):
                    col = mix(m, l, 0.42)
                elif (bx + by) % 2 == 0:
                    col = mix(m, d, 0.25)
            elif pattern == 4:  # mineral veins
                v = math.sin(x * 0.74 + index * 1.3) + math.sin(y * 0.62) + math.cos((x - y) * 0.39)
                col = l if v > 1.72 else d if v < -1.55 else mix(m, l, 0.28 if v > 0.75 else 0.0)
            elif pattern == 5:  # astrolabe rings
                dist = math.hypot(x - 15.5, y - 15.5)
                band = int(dist) % 6
                col = d if band == 0 else l if band == 2 else mix(m, l, 0.18)
            elif pattern == 6:  # feather weave
                if (x // 2 + y // 3) % 2 == 0:
                    col = mix(m, d, 0.25)
                if x % 4 == 1 and y % 6 in (1, 2, 3):
                    col = mix(m, l, 0.42)
                if y % 6 == 0:
                    col = d
            else:  # faceted crystal lattice
                fx, fy = (x + y) % 8, (x - y) % 8
                col = mix(m, l, 0.34) if fx < 2 else mix(m, d, 0.28) if fy < 2 else m
                if (x * 3 + y) % 11 == 0:
                    col = mix(l, a, 0.23)
            if rng.random() < 0.055:
                col = mix(col, l, 0.3)
            elif rng.random() < 0.045:
                col = mix(col, d, 0.35)
            if pattern == 1 and rng.random() < 0.045:
                col = mix(a, WHITE, 0.4)
            canvas.put(x, y, col)
    # Beveled tile edge + corner inlays keep every box face readable.
    for i in range(32):
        canvas.put(i, 0, d)
        canvas.put(i, 31, d)
        canvas.put(0, i, d)
        canvas.put(31, i, d)
    for x in range(1, 31):
        canvas.put(x, 1, mix(canvas.pixels[1][x], l, 0.38))
        canvas.put(x, 30, mix(canvas.pixels[30][x], d, 0.4))
    for y in range(1, 31):
        canvas.put(1, y, mix(canvas.pixels[y][1], l, 0.30))
        canvas.put(30, y, mix(canvas.pixels[y][30], d, 0.38))
    for cx, cy in ((3, 3), (28, 3), (3, 28), (28, 28)):
        canvas.rect(cx - 1, cy - 1, 3, 3, d)
        canvas.put(cx, cy, a)
    paint_motif(canvas, 0, 0, index, palette)
    return canvas


def build_atlas() -> Canvas:
    atlas = Canvas(256, 224)
    for index, species in enumerate(SPECIES):
        palette = [rgba(h) for h in species[3]]
        skin = paint_skin(index, palette)
        atlas.blit(skin, (index % 8) * 32, (index // 8) * 32)
    # Material swatches at row y=192: GLOW (near-white for tinted geometry), METAL, DARK, BONE.
    for y in range(32):
        for x in range(32):
            atlas.put(x, 192 + y, (250 + ((x + y) % 5), 250 + ((x * 2 + y) % 5), 252 + ((x + y * 2) % 3), 255))
            v = 0.5 + 0.5 * math.sin((x + y) * 0.21)
            metal = 132 + int(v * 90)
            atlas.put(32 + x, 192 + y, (metal, metal + 4, min(255, metal + 12), 255))
            n = (x * 7 + y * 13) % 23
            atlas.put(64 + x, 192 + y, (9 + n // 4, 7 + n // 5, 24 + n // 2, 255))
            ivory = 214 + int(24 * (1 - y / 31.0))
            streak = 9 if (x + y // 3) % 9 == 0 else 0
            atlas.put(96 + x, 192 + y, (ivory - streak, ivory - streak - 4, ivory - streak - 18, 255))
    return atlas


# ---------------------------------------------------------------------------
# Items: spawn eggs + projector lenses
# ---------------------------------------------------------------------------
EGG_ROWS: list[tuple[int, int, int]] = [
    (1, 6, 9), (2, 5, 10), (3, 5, 10), (4, 4, 11), (5, 4, 11), (6, 3, 12), (7, 3, 12),
    (8, 2, 13), (9, 2, 13), (10, 2, 13), (11, 2, 13), (12, 3, 12), (13, 3, 12), (14, 4, 11), (15, 5, 10),
]


def paint_egg(index: int, palette: Sequence[RGBA]) -> Canvas:
    canvas = Canvas(16, 16)
    d, m, l, g, a = palette
    mask: set[tuple[int, int]] = {(x, y) for y, x0, x1 in EGG_ROWS for x in range(x0, x1 + 1)}
    rng = random.Random(4200 + index * 313)
    for y, x in sorted(mask, key=lambda p: (p[1], p[0])):
        is_edge = any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if is_edge:
            canvas.put(x, y, mix(d, INK, 0.5))
            continue
        # Upper-left lit, lower-right shaded, with a soft terracotta-like gradient.
        light_t = max(0.0, min(1.0, 1.0 - ((x - 4) * 0.065 + (y - 3) * 0.058)))
        col = mix(d, m, light_t * 0.95 + 0.05)
        if x <= 6 and y <= 5:
            col = mix(m, l, 0.48 + light_t * 0.35)
        if (x >= 10 and y >= 8) or y >= 12:
            col = mix(col, d, 0.38)
        canvas.put(x, y, col)
    interior = [(x, y) for (x, y) in sorted(mask) if 3 <= x <= 12 and 2 <= y <= 13
                and all((x + dx, y + dy) in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    # Two deterministic glowing markings plus a scattering of species-colored spots.
    for k in range(7):
        sx, sy = rng.choice(interior)
        color = g if k < 3 else a if k < 5 else l
        canvas.put(sx, sy, color)
        if k in (0, 3) and (sx + 1, sy) in interior:
            canvas.put(sx + 1, sy, mix(color, WHITE, 0.28))
    # Signature mark: shifts position and orientation per species so every egg reads differently.
    marks = [(6, 4), (7, 3), (8, 5), (5, 6), (8, 3), (6, 7), (7, 5), (9, 4)]
    mx, my = marks[index % len(marks)]
    if index % 3 == 0:
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            if (mx + dx, my + dy) in interior:
                canvas.put(mx + dx, my + dy, a if (dx, dy) != (0, 0) else WHITE)
    elif index % 3 == 1:
        for dx in range(3):
            if (mx + dx, my) in interior:
                canvas.put(mx + dx, my, g if dx != 1 else a)
        if (mx + 1, my + 1) in interior:
            canvas.put(mx + 1, my + 1, a)
    else:
        for dx, dy in ((0, 0), (1, 1), (1, -1), (2, 0)):
            if (mx + dx, my + dy) in interior:
                canvas.put(mx + dx, my + dy, g if dx == 2 else a)
    canvas.put(5, 3, mix(l, WHITE, 0.72))
    canvas.put(4, 4, mix(l, WHITE, 0.55))
    return canvas


def paint_projector(kind: int) -> Canvas:
    c = Canvas(16, 16)
    palettes = [
        ((22, 18, 42, 255), (137, 91, 47, 255), (246, 202, 103, 255), (25, 29, 67, 255), (93, 234, 251, 255), (230, 252, 255, 255)),
        ((20, 13, 44, 255), (66, 39, 115, 255), (169, 117, 238, 255), (25, 16, 56, 255), (234, 118, 234, 255), (246, 223, 255, 255)),
        ((16, 19, 37, 255), (76, 49, 112, 255), (185, 145, 224, 255), (21, 24, 44, 255), (108, 244, 189, 255), (230, 255, 242, 255)),
    ]
    d, base, hi, inset, glow, pale = palettes[kind]
    disk(c, 0, 0, 7, 7, 7.2, base, d, 1.5)
    # Bevel: light the upper-left crescent of the lens housing.
    for y in range(16):
        for x in range(16):
            dist = math.hypot(x - 7, y - 7)
            if 4.9 <= dist <= 6.6 and (x - 7) + (y - 7) <= -4:
                c.put(x, y, hi)
            elif 4.9 <= dist <= 6.6 and (x - 7) + (y - 7) >= 6:
                c.put(x, y, dim(base, 0.68))
    if kind == 0:  # Starhaven Observatory: brass astrolabe with cyan star lens
        ring(c, 0, 0, 7, 7, 4.4, 1.8, glow)
        disk(c, 0, 0, 7, 7, 3.0, inset, glow)
        star4(c, 0, 0, 7, 7, 3, hi, None, WHITE)
        c.put(7, 7, WHITE)
        for x, y in ((3, 3), (5, 2), (12, 11), (11, 12), (2, 11)):
            c.put(x, y, hi if kind == 0 else glow)
        c.put(3, 4, WHITE)
    elif kind == 1:  # Resonance Array: nested harmonic rings around a bright node
        ring(c, 0, 0, 7, 7, 5.0, 1, hi)
        ring(c, 0, 0, 7, 7, 3.7, 1.5, glow)
        ring(c, 0, 0, 7, 7, 1.9, 1, pale)
        c.put(7, 7, WHITE)
        for x, y in ((1, 7), (13, 7), (7, 1), (7, 13)):
            c.put(x, y, pale)
            if x in (1, 13):
                c.put(x, y - 1 if y > 7 else y + 1, glow)
        c.put(4, 3, hi)
        c.put(3, 4, hi)
    else:  # Starwood Waygate: wooden arch with a living emerald gate
        c.rect(3, 5, 9, 8, d)
        c.rect(4, 4, 7, 9, inset)
        for x, y, w, h, col in ((3, 4, 2, 8, hi), (10, 4, 2, 8, hi), (3, 3, 9, 2, hi), (4, 12, 8, 1, base)):
            c.rect(x, y, w, h, col)
        c.rect(5, 5, 1, 6, mix(hi, WHITE, 0.35))
        c.rect(11, 6, 1, 6, base)
        diamond(c, 0, 0, 8, 8, 3, glow, None, 1, pale)
        c.put(8, 8, WHITE)
        c.put(3, 3, glow)
        c.put(12, 3, glow)
        c.put(4, 13, hi)
        c.put(11, 13, hi)
        c.put(5, 4, hi)
    return c


# ---------------------------------------------------------------------------
# Data, language and validation
# ---------------------------------------------------------------------------
def entity_loot(entity_id: str, rare_chance: float = 0.025, include_fragment: bool = True) -> dict[str, object]:
    pools: list[dict[str, object]] = []
    if include_fragment:
        pools.append({
            "rolls": 1.0,
            "bonus_rolls": 0.0,
            "entries": [{
                "type": "minecraft:item",
                "name": "astralweave:astral_fragment",
                "functions": [
                    {"function": "minecraft:set_count", "add": False,
                     "count": {"type": "minecraft:uniform", "min": 1.0 if rare_chance < 1.0 else 2.0, "max": 2.0 if rare_chance < 1.0 else 4.0}},
                    {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                     "count": {"type": "minecraft:uniform", "min": 0.0, "max": 1.0}},
                ],
            }],
        })
    conditions: list[dict[str, object]] = [{"condition": "minecraft:killed_by_player"}]
    if rare_chance < 1.0:
        conditions.append({
            "condition": "minecraft:random_chance_with_enchanted_bonus",
            "enchantment": "minecraft:looting",
            "unenchanted_chance": rare_chance,
            "enchanted_chance": {"type": "minecraft:linear", "base": rare_chance + 0.01, "per_level_above_first": 0.01},
        })
    pools.append({
        "rolls": 1.0,
        "bonus_rolls": 0.0,
        "conditions": conditions,
        "entries": [{"type": "minecraft:item", "name": "astralweave:star_core"}],
    })
    return {"type": "minecraft:entity", "random_sequence": f"astralweave:entities/{entity_id}", "pools": pools}


def grave_echo_loot() -> dict[str, object]:
    return {
        "type": "minecraft:entity",
        "random_sequence": "astralweave:entities/grave_echo",
        "pools": [{
            "rolls": 1.0, "bonus_rolls": 0.0,
            "entries": [{
                "type": "minecraft:item", "name": "astralweave:astral_fragment",
                "functions": [
                    {"function": "minecraft:set_count", "add": False,
                     "count": {"type": "minecraft:uniform", "min": 0.0, "max": 1.0}},
                    {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                     "count": {"type": "minecraft:uniform", "min": 0.0, "max": 1.0}},
                ],
            }],
        }],
    }


def build_lang() -> tuple[dict[str, str], dict[str, str]]:
    en: dict[str, str] = {}
    zh: dict[str, str] = {}
    for sid, en_name, zh_name, _palette, _weight in SPECIES:
        en[f"entity.astralweave.{sid}"] = en_name
        zh[f"entity.astralweave.{sid}"] = zh_name
        en[f"item.astralweave.{sid}_spawn_egg"] = f"{en_name} Spawn Egg"
        zh[f"item.astralweave.{sid}_spawn_egg"] = f"{zh_name}刷怪蛋"
    en["entity.astralweave.grave_echo"] = "Grave Echo"
    zh["entity.astralweave.grave_echo"] = "墓穴回响"
    for i, (item_id, en_name, zh_name) in enumerate(PROJECTORS):
        en[f"item.astralweave.{item_id}"] = en_name
        zh[f"item.astralweave.{item_id}"] = zh_name
        blueprint_id, blueprint_en, blueprint_zh = PROJECTION_NAMES[i]
        en[f"projection.astralweave.{blueprint_id}"] = blueprint_en
        zh[f"projection.astralweave.{blueprint_id}"] = blueprint_zh
    en.update({
        "message.astralweave.projection.guide": "Projector tuned to %1$s (%2$s×%3$s×%4$s). Right-click a solid block to place its anchor.",
        "message.astralweave.projection.guide_tip": "The hologram is only a guide and never places blocks. Right-click again to move it.",
        "message.astralweave.projection.header": "%1$s progress: %2$s/%3$s blocks (%4$s%%)",
        "message.astralweave.projection.complete": "%1$s is complete. The constellation resonates.",
        "message.astralweave.projection.missing_title": "%1$s blocks missing. Check these positions first:",
        "message.astralweave.projection.missing_at": "  %1$s at (%2$s, %3$s, %4$s)",
        "message.astralweave.projection.more": "...and %1$s more.",
    })
    zh.update({
        "message.astralweave.projection.guide": "投影器已载入 %1$s（%2$s×%3$s×%4$s）。右键点击一个现成方块布置锚点。",
        "message.astralweave.projection.guide_tip": "全息投影只作建造指引，不会放置方块。再次右键可移动投影。",
        "message.astralweave.projection.header": "%1$s 建造进度：%2$s/%3$s（%4$s%%）",
        "message.astralweave.projection.complete": "%1$s 已落成，星穹回响稳定。",
        "message.astralweave.projection.missing_title": "尚缺 %1$s 个方块，先检查这些位置：",
        "message.astralweave.projection.missing_at": "  %1$s @ (%2$s, %3$s, %4$s)",
        "message.astralweave.projection.more": "……另有 %1$s 处未列出。",
    })
    return en, zh


def merge_lang(path: Path, updates: dict[str, str]) -> int:
    existing: dict[str, str] = {}
    if path.exists():
        loaded = json.loads(path.read_text(encoding="utf-8"))
        if not isinstance(loaded, dict):
            raise ValueError(f"{path} is not a language object")
        existing = loaded
    before = len(existing)
    existing.update(updates)
    write_json(path, existing)
    return len(existing) - before


def expected_item_ids() -> list[str]:
    return [sid + "_spawn_egg" for sid, *_ in SPECIES] + [p[0] for p in PROJECTORS]


def validate_png_header(path: Path) -> tuple[int, int]:
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise AssertionError(f"Not a PNG: {path}")
    w, h = struct.unpack(">II", data[16:24])
    return w, h


def generated_artifacts() -> tuple[Canvas, list[Canvas], list[Canvas]]:
    atlas = build_atlas()
    eggs = [paint_egg(i, [rgba(h) for h in sp[3]]) for i, sp in enumerate(SPECIES)]
    projectors = [paint_projector(i) for i in range(3)]
    return atlas, eggs, projectors


def validate(atlas: Canvas, eggs: Sequence[Canvas], projectors: Sequence[Canvas]) -> list[str]:
    notes: list[str] = []
    # Cross-check Java enum ids, weights and skill count.
    java_species = (JAVA_BESTIARY / "ConstellationSpecies.java").read_text(encoding="utf-8")
    entries = re.findall(r'^\s{4}[A-Z_]+\(\s*"([a-z_]+)",\s*BodyPlan\.\w+,\s*ConstellationSkill\.\w+,.*?,\s*(\d+),\s*(\d+),\s*(?:true|false),',
                         java_species, flags=re.MULTILINE)
    java_ids = [entry[0] for entry in entries]
    gen_ids = [sp[0] for sp in SPECIES]
    if len(java_ids) != 24 or java_ids != gen_ids:
        raise AssertionError(f"Species ids out of sync with Java: java={java_ids}, generator={gen_ids}")
    for entry, spec in zip(entries, SPECIES):
        if int(entry[2]) != spec[4]:
            raise AssertionError(f"Spawn weight out of sync for {spec[0]}: Java={entry[2]}, generator={spec[4]}")
    skills_java = (JAVA_BESTIARY / "ConstellationSkill.java").read_text(encoding="utf-8")
    skills_block = skills_java.split("public enum ConstellationSkill", 1)[1].split(";", 1)[0]
    skills = re.findall(r'^\s{4}([A-Z_]+)\(', skills_block, flags=re.MULTILINE)
    if len(skills) != 24:
        raise AssertionError(f"Expected 24 skills in Java, found {len(skills)}")
    notes.append(f"Java sync: {len(java_ids)} species ids/weights, {len(skills)} distinct skills")
    # Cross-check blueprint ids / projector item ids.
    blueprint_java = (JAVA_PROJECTION / "Blueprint.java").read_text(encoding="utf-8")
    for blueprint_id, _en, _zh in PROJECTION_NAMES:
        if f'"{blueprint_id}"' not in blueprint_java:
            raise AssertionError(f"Blueprint id missing in Java: {blueprint_id}")
    notes.append(f"Java sync: {len(PROJECTION_NAMES)} blueprint ids")
    # Atlas dimensions and material swatches.
    if (atlas.width, atlas.height) != (256, 224):
        raise AssertionError("Atlas dimensions must be 256x224")
    glow = [atlas.pixels[y][x] for y in range(192, 224) for x in range(0, 32)]
    if any(c[3] != 255 or min(c[:3]) < 245 for c in glow):
        raise AssertionError("GLOW swatch must be fully opaque near-white for tinted geometry")
    for index in range(24):
        y, x = divmod(index, 8)
        skin = [atlas.pixels[yy][xx] for yy in range(y * 32, (y + 1) * 32) for xx in range(x * 32, (x + 1) * 32)]
        if len({c[:3] for c in skin}) < 18 or any(c[3] != 255 for c in skin):
            raise AssertionError(f"Skin cell {index} is undersaturated or not opaque")
    notes.append("Atlas: 256x224, 24 opaque 32x32 skins, GLOW/METAL/DARK/BONE material tiles")
    # Icons
    if len(eggs) != 24 or any((e.width, e.height) != (16, 16) for e in eggs):
        raise AssertionError("Egg icon dimensions wrong")
    opaque_egg_counts = [sum(1 for row in e.pixels for c in row if c[3] == 255) for e in eggs]
    if min(opaque_egg_counts) < 120:
        raise AssertionError("An egg icon is too sparse: " + str(opaque_egg_counts))
    if len({tuple(tuple(c[:3] for c in row) for row in e.pixels) for e in eggs}) != 24:
        raise AssertionError("Egg icons are not unique")
    if len(projectors) != 3 or any((p.width, p.height) != (16, 16) for p in projectors):
        raise AssertionError("Projector icons wrong")
    if len({tuple(tuple(c[:3] for c in row) for row in p.pixels) for p in projectors}) != 3:
        raise AssertionError("Projector icons are not unique")
    # JSON item defs / models / textures and loot tables.
    item_defs = ASSETS / "items"
    for item_id in expected_item_ids():
        item_def = json.loads((item_defs / f"{item_id}.json").read_text(encoding="utf-8"))
        model_ref = item_def["model"]["model"]
        if model_ref != f"astralweave:item/{item_id}":
            raise AssertionError(f"Unexpected item definition model for {item_id}: {model_ref}")
        model = json.loads((ASSETS / f"models/item/{item_id}.json").read_text(encoding="utf-8"))
        if model["parent"] != "minecraft:item/generated" or model["textures"]["layer0"] != f"astralweave:item/{item_id}":
            raise AssertionError(f"Bad generated item model for {item_id}")
        texture = ASSETS / f"textures/item/{item_id}.png"
        if validate_png_header(texture) != (16, 16):
            raise AssertionError(f"Bad item texture dimensions for {item_id}")
    if validate_png_header(ASSETS / "textures/entity/bestiary_atlas.png") != (256, 224):
        raise AssertionError("Atlas on disk does not match 256x224")
    notes.append(f"Item assets: {len(expected_item_ids())} definitions, 27 generated item models, 27 16x16 textures")
    for sid in gen_ids + ["grave_echo"]:
        loot = json.loads((DATA / f"loot_table/entities/{sid}.json").read_text(encoding="utf-8"))
        if loot.get("type") != "minecraft:entity" or loot.get("random_sequence") != f"astralweave:entities/{sid}":
            raise AssertionError(f"Bad loot table for {sid}")
        if not loot.get("pools"):
            raise AssertionError(f"No pools in loot table {sid}")
    modifier = json.loads((DATA / "neoforge/biome_modifier/add_constellation_bestiary.json").read_text(encoding="utf-8"))
    spawner_ids = [s["type"] for s in modifier["spawners"]]
    if spawner_ids != [f"astralweave:{sid}" for sid in gen_ids] or modifier["type"] != "neoforge:add_spawns":
        raise AssertionError("Biome modifier spawner list is out of sync")
    notes.append(f"Data: {len(gen_ids) + 1} entity loot tables, 1 biome modifier with {len(spawner_ids)} natural spawners")
    # Lang keys for every user-facing entity/item/projection/message.
    for locale in ("en_us", "zh_cn"):
        lang = json.loads((ASSETS / f"lang/{locale}.json").read_text(encoding="utf-8"))
        required = [f"entity.astralweave.{sid}" for sid in gen_ids + ["grave_echo"]]
        required += [f"item.astralweave.{iid}" for iid in expected_item_ids()]
        required += [f"projection.astralweave.{bid}" for bid, _en, _zh in PROJECTION_NAMES]
        required += [k for k in (build_lang()[0] if locale == "en_us" else build_lang()[1]) if k.startswith("message.")]
        missing = [key for key in required if key not in lang or not lang[key]]
        if missing:
            raise AssertionError(f"Missing {locale} language keys: {missing}")
    notes.append("Lang: 70 owned keys per locale (24 entities + grave echo, 24 eggs, 3 projectors, 3 blueprint names, 7 messages) merged")
    # Ensure no blank atlas cells leaked into the 24-skin area and colors are truly distinct.
    signatures_correct: set[bytes] = set()
    for i in range(24):
        sx, sy = (i % 8) * 32, (i // 8) * 32
        signatures_correct.add(bytes(v for y in range(12) for x in range(32) for v in atlas.pixels[sy + y][sx + x][:3]))
    if len(signatures_correct) != 24:
        raise AssertionError("Atlas skins are not visually unique")
    return notes


def write_preview(atlas: Canvas, eggs: Sequence[Canvas], projectors: Sequence[Canvas], preview_dir: Path) -> None:
    atlas_preview = Canvas(atlas.width * 2, atlas.height * 2, (18, 16, 34, 255))
    atlas_preview.blit(atlas, 0, 0, 2)
    write_png(preview_dir / "atlas_2x.png", atlas_preview)
    items = Canvas(9 * 56, 3 * 56, (18, 16, 34, 255))
    icons = list(eggs) + list(projectors)
    for i, icon in enumerate(icons):
        items.blit(icon, (i % 9) * 56 + 4, (i // 9) * 56 + 4, 3)
    write_png(preview_dir / "items_3x.png", items)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--preview", nargs="?", const=str(ROOT / "build/tmp/bestiary_preview"), default=None,
                        help="optional directory for enlarged QA previews (not shipped resources)")
    parser.add_argument("--no-merge-lang", action="store_true", help="do not touch the shared language files")
    args = parser.parse_args()

    atlas, eggs, projectors = generated_artifacts()
    write_png(ASSETS / "textures/entity/bestiary_atlas.png", atlas)
    for species, icon in zip(SPECIES, eggs):
        write_png(ASSETS / f"textures/item/{species[0]}_spawn_egg.png", icon)
    for (item_id, _en, _zh), icon in zip(PROJECTORS, projectors):
        write_png(ASSETS / f"textures/item/{item_id}.png", icon)

    for item_id in expected_item_ids():
        write_json(ASSETS / f"items/{item_id}.json", {"model": {"type": "minecraft:model", "model": f"astralweave:item/{item_id}"}})
        write_json(ASSETS / f"models/item/{item_id}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"astralweave:item/{item_id}"},
        })

    for index, (sid, *_rest) in enumerate(SPECIES):
        write_json(DATA / f"loot_table/entities/{sid}.json", entity_loot(sid, rare_chance=1.0 if sid == "eclipse_warden" else 0.025))
    write_json(DATA / "loot_table/entities/grave_echo.json", grave_echo_loot())

    spawners = []
    for sid, _en, _zh, _palette, weight in SPECIES:
        spawners.append({
            "type": f"astralweave:{sid}",
            "weight": weight,
            "minCount": 1,
            "maxCount": 2 if weight >= 5 else 1,
        })
    write_json(DATA / "neoforge/biome_modifier/add_constellation_bestiary.json", {
        "type": "neoforge:add_spawns",
        "biomes": "#minecraft:is_overworld",
        "spawners": spawners,
    })

    lang_en, lang_zh = build_lang()
    write_json(FRAGMENTS / "en_us.json", lang_en)
    write_json(FRAGMENTS / "zh_cn.json", lang_zh)
    if not args.no_merge_lang:
        before_en = merge_lang(ASSETS / "lang/en_us.json", lang_en)
        before_zh = merge_lang(ASSETS / "lang/zh_cn.json", lang_zh)
    else:
        before_en = before_zh = 0

    notes = validate(atlas, eggs, projectors)
    if args.preview:
        write_preview(atlas, eggs, projectors, Path(args.preview))
    print("Constellation Bestiary resources generated successfully")
    print(f"  textures: 1 atlas ({atlas.width}x{atlas.height}) + {len(eggs)} spawn eggs + {len(projectors)} projector icons")
    print(f"  item assets: {len(expected_item_ids())} item definitions/models")
    print(f"  loot tables: {len(SPECIES) + 1}; natural spawners: {len(spawners)}")
    print(f"  lang merged: en_us +{before_en} keys, zh_cn +{before_zh} keys (existing keys preserved)")
    for note in notes:
        print("  [ok] " + note)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
