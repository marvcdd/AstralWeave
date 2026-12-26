#!/usr/bin/env python3
"""Generate every Starwood (星穹木) asset and data file using only the stdlib.

Run from anywhere with the system Python:
    python tools/generate_starwood.py

The generator owns the astralweave:starwood_* resources, the Starwood sign
atlas sprite, and astralweave:starwood_logs tags.  Vanilla tags and language
files are merged in place (existing keys are preserved).  It deliberately never
edits Java sources or existing top-level generators.
"""

from __future__ import annotations

import json
import math
import random
import struct
import zlib
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src" / "main" / "resources"
AW_ASSETS = RES / "assets" / "astralweave"
AW_DATA = RES / "data" / "astralweave"
MC_TAGS_BLOCK = RES / "data" / "minecraft" / "tags" / "block"
MC_TAGS_ITEM = RES / "data" / "minecraft" / "tags" / "item"
NS = "astralweave"
WOOD = "starwood"
TAB = "itemGroup.astralweave.starwood"

TAU = math.tau
RGB = tuple[int, int, int]


# ---------------------------------------------------------------------------
# Pure-stdlib PNG writer and shared palette helpers
# ---------------------------------------------------------------------------


def _chunk(kind: bytes, data: bytes) -> bytes:
    crc = zlib.crc32(kind + data) & 0xFFFFFFFF
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", crc)


def save_png(path: Path, rows: list[list[RGB | tuple[int, int, int, int]]]) -> None:
    """Write an 8-bit RGBA non-interlaced PNG from row-major pixels."""
    height = len(rows)
    width = len(rows[0])
    raw = bytearray()
    for row in rows:
        if len(row) != width:
            raise ValueError(f"ragged pixel row in {path}")
        raw.append(0)  # filter type: None
        for px in row:
            if len(px) == 3:
                raw.extend((px[0], px[1], px[2], 255))
            else:
                raw.extend(px)
    png = b"\x89PNG\r\n\x1a\n"
    png += _chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += _chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += _chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def rng(seed: int, x: int, y: int) -> float:
    """Stable unit random for one pixel, independent of Python hash seeding."""
    return random.Random(seed * 100003 + y * 1009 + x * 9176 + 17).random()


def blank(w: int, h: int) -> list[list[tuple[int, int, int, int] | None]]:
    return [[None for _ in range(w)] for _ in range(h)]


def put(grid, x: int, y: int, color) -> None:
    if 0 <= y < len(grid) and 0 <= x < len(grid[0]):
        grid[y][x] = color


def opaque(grid):
    return [[(0, 0, 0, 0) if px is None else (*px[:3], 255) for px in row] for row in grid]


# BARK[0..5] = deep groove .. ridge highlight, BARK[6] = nebula-cyan glint.
BARK = [(20, 13, 42), (37, 23, 69), (54, 34, 93), (76, 49, 124), (106, 74, 161), (153, 126, 208), (103, 211, 233)]
STRIPPED = [(51, 34, 81), (75, 51, 112), (97, 69, 138), (122, 93, 164), (152, 127, 193), (202, 180, 235), (113, 215, 233)]
TOP_CORE = [(31, 20, 61), (52, 34, 88), (74, 50, 118), (99, 72, 149), (132, 104, 186), (180, 160, 229), (110, 214, 235)]
# PLANKS[0] seam, 1..5 wood shades, 6 lilac highlight, 7 cyan inlay.
PLANKS = [(23, 14, 45), (45, 29, 78), (66, 43, 109), (84, 57, 134), (106, 77, 158), (146, 117, 197), (189, 169, 239), (94, 204, 226)]
# LEAVES[0..8] = midnight, indigo, purple, violet, cyan, lavender, starlight.
LEAVES = [(12, 16, 43), (22, 28, 70), (35, 39, 95), (52, 46, 127), (78, 61, 158), (64, 137, 184), (111, 216, 232), (161, 138, 229), (233, 244, 255)]


def _bark_pixel(x: int, y: int, seed: int, stripped: bool) -> RGB:
    pal = STRIPPED if stripped else BARK
    phase = TAU * (x * 3 / 16) + 0.92 * math.sin(TAU * (y * 2 / 16) + x * 0.21) + 0.43 * math.sin(TAU * (y * 3 / 16) + x * 0.09 + 1.3)
    ridge = abs(math.sin(phase))
    n = rng(seed, x, y)
    if stripped:
        v = 0.60 * ridge + 0.23 * n + 0.17 * math.sin(TAU * y / 16 + 0.42 * x)
        if v < 0.10:
            idx = 0
        elif v < 0.34:
            idx = 1
        elif v < 0.55:
            idx = 2
        elif v < 0.72:
            idx = 3
        elif v < 0.86:
            idx = 4
        else:
            idx = 5
    else:
        v = 0.71 * ridge + 0.21 * n + 0.08 * math.sin(TAU * y / 16 + 1.3 * x)
        if v < 0.18:
            idx = 0
        elif v < 0.42:
            idx = 1
        elif v < 0.64:
            idx = 2
        elif v < 0.81:
            idx = 3
        elif v < 0.92:
            idx = 4
        else:
            idx = 5
    return pal[idx]


def make_bark(seed: int, stripped: bool = False) -> list[list[RGB]]:
    rows = [[_bark_pixel(x, y, seed, stripped) for x in range(16)] for y in range(16)]
    glints = {
        False: {(4, 5): 6, (5, 4): 5, (11, 11): 6, (12, 10): 5, (13, 2): 5},
        True: {(3, 6): 5, (4, 6): 2, (10, 9): 6, (11, 8): 4, (13, 3): 5},
    }[stripped]
    pal = STRIPPED if stripped else BARK
    for (x, y), idx in glints.items():
        rows[y][x] = pal[idx]
    return rows


def make_log_top(seed: int, stripped: bool = False) -> list[list[RGB]]:
    pal = STRIPPED if stripped else TOP_CORE
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                row.append(_bark_pixel(x, y, seed, stripped))
                continue
            dx, dy = x - 7.5, y - 7.5
            dist = math.hypot(dx, dy)
            if dist < 1.05:
                c = pal[6]  # hearth-star in the heartwood
            elif dist < 1.65:
                c = pal[5]
            elif dist > 6.15:
                c = pal[0]
            else:
                ring = math.sin(dist * 2.9 + 0.35 * math.sin(math.atan2(dy, dx) * 2.0))
                v = ring + (rng(seed, x, y) - 0.5) * 0.58
                if v < -0.58:
                    idx = 1
                elif v < -0.15:
                    idx = 2
                elif v < 0.32:
                    idx = 3
                elif v < 0.69:
                    idx = 4
                else:
                    idx = 5
                c = pal[idx]
            row.append(c)
        rows.append(row)
    return rows


def make_planks(seed: int) -> list[list[RGB]]:
    joints = {0: 10, 1: 3, 2: 13, 3: 6}
    boards = {0: 0, 1: 1, 2: -1, 3: 0}
    rows = []
    for y in range(16):
        board, l = divmod(y, 4)
        row = []
        for x in range(16):
            if l == 3 or x == joints[board]:
                row.append(PLANKS[0])
                continue
            grain = math.sin(TAU * (x / 16 * 1.0 + y * 0.37 + board * 0.31))
            n = rng(seed, x, y) - 0.5
            edge = -1 if x in (0, 15) else 0
            if l == 0:
                shade = 2.2 + boards[board] + 0.55 * grain + 0.5 * n + edge * 0.8
            elif l == 1:
                shade = 3.0 + boards[board] + 0.75 * grain + 0.65 * n + edge
            else:
                shade = 1.9 + boards[board] + 0.65 * grain + 0.75 * n + edge
            # Occasionally glow along a grain line; keeps most pixels calm.
            if l == 1 and rng(seed + 77, x, y) > 0.945:
                shade += 2.0
            idx = max(1, min(6, int(round(shade))))
            row.append(PLANKS[idx])
        rows.append(row)
    accents = {
        (2, 1): 7, (11, 5): 6, (12, 6): 5, (5, 9): 6, (14, 13): 7, (4, 14): 5,
    }
    for (x, y), idx in accents.items():
        if rows[y][x] != PLANKS[0]:
            rows[y][x] = PLANKS[idx]
    return rows


def make_leaves(seed: int) -> list[list[tuple[int, int, int, int]]]:
    holes: set[tuple[int, int]] = set()
    for y in range(1, 15):
        for x in range(1, 15):
            f = (
                math.sin(TAU * (x * 2 + y) / 16 + 0.3)
                + 0.9 * math.sin(TAU * (x - y * 2) / 16 + 0.7)
                + 0.55 * math.sin(TAU * (x * 3 + y * 2) / 16 + 1.9)
            )
            if f < -1.62:
                holes.add((x, y))
    stars = {(4, 5), (3, 5), (5, 5), (4, 4), (4, 6), (11, 10), (10, 10), (12, 10), (11, 9), (11, 11), (13, 3), (12, 3), (14, 3), (13, 2), (13, 4), (6, 13), (5, 13), (7, 13)}
    holes -= stars
    rows: list[list[tuple[int, int, int, int]]] = []
    for y in range(16):
        row: list[tuple[int, int, int, int]] = []
        for x in range(16):
            if (x, y) in holes:
                row.append((0, 0, 0, 0))
                continue
            wave = (
                0.44 * math.sin(TAU * (x * 2 + y) / 16 + 0.6)
                + 0.30 * math.sin(TAU * (x - y * 2) / 16 + 0.4)
                + 0.22 * math.sin(TAU * (x * 3 + y) / 16 + 1.1)
            )
            v = wave + (rng(seed, x, y) - 0.5) * 0.42
            if v < -0.43:
                idx = 0
            elif v < -0.21:
                idx = 1
            elif v < 0.0:
                idx = 2
            elif v < 0.19:
                idx = 3
            elif v < 0.36:
                idx = 4
            elif v < 0.51:
                idx = 5
            elif v < 0.64:
                idx = 6
            elif v < 0.77:
                idx = 7
            else:
                idx = 8
            row.append((*LEAVES[idx], 255))
        rows.append(row)
    # Star-shaped leaf clusters, with cyan veins turning into lavender tips.
    for cx, cy in ((4, 5), (11, 10), (13, 3)):
        rows[cy][cx] = (*LEAVES[8], 255)
        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            rows[cy + dy][cx + dx] = (*LEAVES[6], 255)
        for dx, dy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            rows[cy + dy][cx + dx] = (*LEAVES[7], 255)
    rows[13][6] = (*LEAVES[6], 255)
    for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        rows[13 + dy][6 + dx] = (*LEAVES[5], 255)
    return rows


def make_sapling(_seed: int) -> list[list[tuple[int, int, int, int]]]:
    sprite = [
        "................",
        ".......s........",
        ".....lCCvl......",
        "....lvCcpvv.....",
        "...dvvvpclvv....",
        "..dbvpCppccvv...",
        ".ddbvpvppccvvd..",
        "..ddbvvpppvdb...",
        "...dpbpCppvd....",
        "....ddvrvbd.....",
        "......krv.......",
        ".......kr.......",
        ".......kr.......",
        ".......kR.......",
        "......kkR.......",
        ".....dBkRr......",
    ]
    palette = {
        ".": None,
        "s": (242, 250, 255),
        "C": (138, 231, 238),
        "c": (83, 190, 223),
        "l": (182, 160, 239),
        "v": (119, 93, 185),
        "p": (79, 64, 153),
        "b": (46, 49, 114),
        "d": (27, 32, 79),
        "B": (24, 16, 48),
        "k": (48, 30, 82),
        "r": (94, 64, 146),
        "R": (74, 48, 116),
    }
    rows = []
    for row in sprite:
        if len(row) != 16:
            raise ValueError(f"sapling row width {len(row)}: {row!r}")
        rows.append([(0, 0, 0, 0) if palette[ch] is None else (*palette[ch], 255) for ch in row])
    if len(rows) != 16:
        raise ValueError("sapling must be 16 rows")
    return rows


DOOR_PAL = {
    "o": (24, 15, 46),      # outline / seam
    "s": (40, 26, 73),      # shadow
    "d": (60, 40, 101),     # dark grain
    "b": (80, 54, 130),     # base
    "m": (101, 72, 152),    # mid
    "l": (123, 93, 177),    # light
    "h": (158, 132, 211),   # highlight
    "g": (198, 178, 237),   # glow edge
    "c": (91, 191, 223),    # cyan
    "C": (144, 232, 241),   # bright cyan
    "w": (242, 250, 255),   # star white
}


def make_door_item(_seed: int) -> list[list[tuple[int, int, int, int]]]:
    g = blank(32, 32)
    # Stepped arch at the top, straight door sides below.
    for y in range(32):
        if y == 0:
            x0, x1 = 11, 20
        elif y == 1:
            x0, x1 = 9, 22
        elif y == 2:
            x0, x1 = 8, 23
        else:
            x0, x1 = 7, 24
        for x in range(x0, x1 + 1):
            if x in (x0, x1) or y in (0, 31):
                put(g, x, y, DOOR_PAL["o"])
                continue
            if x == x0 + 1:
                col = DOOR_PAL["h"] if y > 2 else DOOR_PAL["l"]
            elif x == x1 - 1:
                col = DOOR_PAL["s"]
            else:
                wave = math.sin((x * 0.9 + y * 0.52))
                col = DOOR_PAL["b"] if wave < -0.15 else DOOR_PAL["m"] if wave < 0.55 else DOOR_PAL["l"]
                if y <= 2:
                    col = DOOR_PAL["h"]
            put(g, x, y, col)

    # Top inset panel and its seven-pixel star emblem.
    for y in range(4, 13):
        for x in range(11, 21):
            border = x in (11, 20) or y in (4, 12)
            if border:
                col = DOOR_PAL["o"] if y in (4, 12) else DOOR_PAL["s"]
            else:
                col = DOOR_PAL["d"] if (x + y) % 5 in (0, 1) else DOOR_PAL["b"]
            put(g, x, y, col)
    star = [
        "...C...",
        "..lCl..",
        ".lCwCl.",
        "lCCwCCl",
        ".lCwCl.",
        "..lCl..",
        "...C...",
    ]
    for j, line in enumerate(star):
        for i, ch in enumerate(line):
            if ch != ".":
                put(g, 12 + i, 5 + j, DOOR_PAL[ch])

    # Cross rail between the two inset panels.
    for y in range(13, 19):
        for x in range(8, 24):
            if y in (13, 18):
                col = DOOR_PAL["s"]
            elif y == 15:
                col = DOOR_PAL["h"]
            elif y == 16:
                col = DOOR_PAL["l"]
            else:
                col = DOOR_PAL["m"] if (x + y) % 4 else DOOR_PAL["l"]
            put(g, x, y, col)
    put(g, 12, 15, DOOR_PAL["c"])
    put(g, 19, 15, DOOR_PAL["c"])

    # Lower inset panel with a small four-point star rune.
    for y in range(19, 29):
        for x in range(11, 21):
            border = x in (11, 20) or y in (19, 28)
            if border:
                col = DOOR_PAL["o"] if y in (19, 28) else DOOR_PAL["s"]
            else:
                col = DOOR_PAL["d"] if x in (12, 13) or (x + 2 * y) % 7 == 0 else DOOR_PAL["b"]
            put(g, x, y, col)
    for x, y, key in (
        (15, 21, "c"), (16, 21, "c"),
        (14, 22, "c"), (15, 22, "C"), (16, 22, "w"), (17, 22, "c"),
        (14, 23, "C"), (15, 23, "w"), (16, 23, "C"), (17, 23, "C"),
        (15, 24, "c"), (16, 24, "C"), (17, 24, "c"),
        (15, 25, "c"), (16, 25, "c"),
    ):
        put(g, x, y, DOOR_PAL[key])
    # Handle sits just right of the lower panel.
    put(g, 21, 19, DOOR_PAL["o"])
    put(g, 22, 19, DOOR_PAL["o"])
    put(g, 21, 20, DOOR_PAL["C"])
    put(g, 22, 20, DOOR_PAL["c"])
    put(g, 21, 21, DOOR_PAL["c"])
    put(g, 22, 21, DOOR_PAL["h"])
    return opaque(g)


def make_sign_item(_seed: int) -> list[list[tuple[int, int, int, int]]]:
    g = blank(32, 16)
    # Broad hanging board above a short left-side grip, echoing vanilla's
    # item-sign silhouette but painted as polished Starwood planks.
    for y in range(1, 10):
        for x in range(1, 31):
            edge = x in (1, 30) or y in (1, 9)
            if edge:
                col = DOOR_PAL["o"]
            elif y == 2:
                col = DOOR_PAL["h"] if x < 28 else DOOR_PAL["l"]
            elif y == 3:
                col = DOOR_PAL["l"] if x % 7 not in (0, 1) else DOOR_PAL["m"]
            elif y == 4:
                col = DOOR_PAL["m"] if x % 5 else DOOR_PAL["b"]
            elif y == 5:
                col = DOOR_PAL["s"] if x % 6 < 4 else DOOR_PAL["d"]
            elif y == 6:
                col = DOOR_PAL["l"] if x % 8 not in (0, 1) else DOOR_PAL["m"]
            elif y == 7:
                col = DOOR_PAL["m"] if x % 6 not in (0, 1) else DOOR_PAL["b"]
            else:
                col = DOOR_PAL["d"] if x % 9 else DOOR_PAL["s"]
            put(g, x, y, col)
    # Corner nails / cyan inlay and a star-like glint on the board.
    for x, y, key in (
        (3, 2, "g"), (28, 2, "g"), (3, 8, "g"), (28, 8, "g"),
        (24, 4, "c"), (25, 3, "C"), (26, 4, "c"), (25, 4, "w"), (25, 5, "c"), (25, 6, "C"),
        (23, 5, "c"), (27, 5, "c"), (24, 6, "c"), (26, 6, "c"),
    ):
        put(g, x, y, DOOR_PAL[key])
    # Grip / handle.
    for y in range(10, 16):
        for x in range(5, 9):
            if y == 15 or x in (5, 8):
                col = DOOR_PAL["o"]
            elif x == 6:
                col = DOOR_PAL["m"] if y % 2 else DOOR_PAL["h"]
            else:
                col = DOOR_PAL["l"] if y % 3 else DOOR_PAL["b"]
            put(g, x, y, col)
    return opaque(g)


def make_sign_entity(_seed: int) -> list[list[tuple[int, int, int, int]]]:
    # 64x32 layout matching vanilla's sign atlas: 52x14 board upper-left,
    # short neck y=14..15, post y=16..29 (rows 30..31 stay transparent).
    g = blank(64, 32)
    for y in range(14):
        xl, xr = (2, 49) if y < 2 else (0, 51)
        for x in range(xl, xr + 1):
            edge = x in (xl, xr) or y in (0, 13)
            if edge:
                col = DOOR_PAL["o"]
            elif y == 1:
                col = DOOR_PAL["h"] if 4 < x < 48 else DOOR_PAL["l"]
            elif y in (5, 9):
                col = DOOR_PAL["s"] if x > 1 else DOOR_PAL["d"]
            elif y == 2:
                col = DOOR_PAL["h"] if rng(101, x, y) > 0.18 else DOOR_PAL["g"]
            elif y in (3, 6, 10):
                col = DOOR_PAL["m"] if rng(103, x, y) > 0.32 else DOOR_PAL["l"]
            elif y in (4, 7, 11):
                col = DOOR_PAL["b"] if rng(107, x, y) > 0.2 else DOOR_PAL["m"]
            else:
                col = DOOR_PAL["d"]
            if x in (1, 50) and 1 < y < 13 and not edge:
                col = DOOR_PAL["l"] if x == 1 else DOOR_PAL["s"]
            put(g, x, y, col)
    # Four small corner glints and little nail heads.
    for cx in (4, 47):
        for cy in (3, 10):
            put(g, cx, cy, DOOR_PAL["C"])
            put(g, cx + 1, cy, DOOR_PAL["c"])
            put(g, cx, cy + 1, DOOR_PAL["c"])
    for cx in (9, 42):
        put(g, cx, 2, DOOR_PAL["g"])
        put(g, cx, 11, DOOR_PAL["g"])
    # Post.
    for y in range(14, 30):
        xl, xr = (2, 5) if y < 16 else (0, 7)
        for x in range(xl, xr + 1):
            rel = x - xl
            if y == 29 or x in (xl, xr):
                col = DOOR_PAL["o"]
            elif rel == 1:
                col = DOOR_PAL["m"] if (y + x) % 4 else DOOR_PAL["l"]
            elif rel == 2:
                col = DOOR_PAL["h"] if (y + x) % 5 == 0 else DOOR_PAL["l"]
            elif rel == 3:
                col = DOOR_PAL["b"]
            else:
                col = DOOR_PAL["d"]
            put(g, x, y, col)
    return opaque(g)


# ---------------------------------------------------------------------------
# JSON helpers
# ---------------------------------------------------------------------------


def write_json(path: Path, value) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def res(path: str) -> str:
    return f"{NS}:{path}"


def block(short_id: str) -> str:
    return f"{NS}:starwood_{short_id}"


def merge_json_list(path: Path, values: list[str]) -> None:
    """Merge tag values without ever dropping an existing entry."""
    existing = []
    if path.exists():
        loaded = json.loads(path.read_text(encoding="utf-8"))
        existing = loaded.get("values", [])
    out = list(existing)
    seen = {json.dumps(v, sort_keys=True) for v in out}
    for value in values:
        key = json.dumps(value, sort_keys=True)
        if key not in seen:
            out.append(value)
            seen.add(key)
    write_json(path, {"replace": False, "values": out})


def merge_lang(path: Path, additions: dict[str, str]) -> None:
    existing: dict[str, str] = {}
    if path.exists():
        existing = json.loads(path.read_text(encoding="utf-8"))
    if not isinstance(existing, dict):
        raise ValueError(f"language file is not an object: {path}")
    existing.update(additions)
    write_json(path, existing)


# ---------------------------------------------------------------------------
# Textures
# ---------------------------------------------------------------------------


def generate_textures() -> dict[str, Path]:
    textures: dict[str, list] = {
        "block/starwood_log": make_bark(31, False),
        "block/starwood_log_top": make_log_top(53, False),
        "block/starwood_wood": make_bark(67, False),
        "block/starwood_stripped_log": make_bark(47, True),
        "block/starwood_stripped_log_top": make_log_top(71, True),
        "block/starwood_stripped_wood": make_bark(59, True),
        "block/starwood_planks": make_planks(79),
        "block/starwood_leaves": make_leaves(83),
        "block/starwood_sapling": make_sapling(89),
        "block/starwood_door_bottom": make_bark(97, True),
        "block/starwood_door_top": make_bark(109, False),
        "block/starwood_trapdoor": make_planks(113),
        "item/starwood_door": make_door_item(127),
        "item/starwood_sign": make_sign_item(131),
    }
    written: dict[str, Path] = {}
    for rel, rows in textures.items():
        # Block textures live under textures/block, item textures under textures/item.
        path = AW_ASSETS / "textures" / (rel + ".png")
        save_png(path, rows)
        written[rel] = path
    sign_entity = RES / "assets" / "minecraft" / "textures" / "entity" / "signs" / "starwood.png"
    save_png(sign_entity, make_sign_entity(137))
    written["minecraft:entity/signs/starwood"] = sign_entity
    return written


def _t(short_or_path: str) -> str:
    """Texture resource location from either a short block texture or full path."""
    if "/" in short_or_path:
        return res(short_or_path)
    return res("block/" + short_or_path)


# ---------------------------------------------------------------------------
# Block models and blockstates
# ---------------------------------------------------------------------------


def generate_models() -> dict[str, dict]:
    models: dict[str, dict] = {}

    def cube_all(name: str, texture: str) -> None:
        models[name] = {"parent": "minecraft:block/cube_all", "textures": {"all": _t(texture)}}

    def cube_column(name: str, parent: str, end: str, side: str) -> None:
        models[name] = {"parent": f"minecraft:block/{parent}", "textures": {"end": _t(end), "side": _t(side)}}

    def stair(name: str, parent: str, texture: str) -> None:
        models[name] = {"parent": f"minecraft:block/{parent}", "textures": {"bottom": _t(texture), "side": _t(texture), "top": _t(texture)}}

    cube_column("starwood_log", "cube_column", "starwood_log_top", "starwood_log")
    cube_column("starwood_log_horizontal", "cube_column_horizontal", "starwood_log_top", "starwood_log")
    cube_all("starwood_wood", "starwood_wood")
    cube_column("starwood_stripped_log", "cube_column", "starwood_stripped_log_top", "starwood_stripped_log")
    cube_column("starwood_stripped_log_horizontal", "cube_column_horizontal", "starwood_stripped_log_top", "starwood_stripped_log")
    cube_all("starwood_stripped_wood", "starwood_stripped_wood")
    cube_all("starwood_planks", "starwood_planks")
    # Intentional cube_all (not the vanilla tinted leaves parent): our texture
    # is already painted indigo/cyan, so it must not pick up biome foliage tint.
    cube_all("starwood_leaves", "starwood_leaves")
    models["starwood_sapling"] = {"parent": "minecraft:block/cross", "textures": {"cross": _t("starwood_sapling")}}
    stair("starwood_stairs", "stairs", "starwood_planks")
    stair("starwood_stairs_inner", "inner_stairs", "starwood_planks")
    stair("starwood_stairs_outer", "outer_stairs", "starwood_planks")
    models["starwood_slab"] = {
        "parent": "minecraft:block/slab",
        "textures": {"bottom": _t("starwood_planks"), "side": _t("starwood_planks"), "top": _t("starwood_planks")},
    }
    models["starwood_slab_top"] = {
        "parent": "minecraft:block/slab_top",
        "textures": {"bottom": _t("starwood_planks"), "side": _t("starwood_planks"), "top": _t("starwood_planks")},
    }
    for suffix, parent in (("post", "fence_post"), ("side", "fence_side"), ("inventory", "fence_inventory")):
        models[f"starwood_fence_{suffix}"] = {"parent": f"minecraft:block/{parent}", "textures": {"texture": _t("starwood_planks")}}
    for suffix, parent in (
        ("", "template_fence_gate"),
        ("_open", "template_fence_gate_open"),
        ("_wall", "template_fence_gate_wall"),
        ("_wall_open", "template_fence_gate_wall_open"),
    ):
        models[f"starwood_fence_gate{suffix}"] = {"parent": f"minecraft:block/{parent}", "textures": {"texture": _t("starwood_planks")}}
    for position in ("bottom", "top"):
        for hinge in ("left", "right"):
            for opened in (False, True):
                name = f"starwood_door_{position}_{hinge}" + ("_open" if opened else "")
                models[name] = {
                    "parent": f"minecraft:block/door_{position}_{hinge}" + ("_open" if opened else ""),
                    "textures": {"bottom": _t("starwood_door_bottom"), "top": _t("starwood_door_top")},
                }
    for suffix, parent in (("bottom", "template_trapdoor_bottom"), ("top", "template_trapdoor_top"), ("open", "template_trapdoor_open")):
        models[f"starwood_trapdoor_{suffix}"] = {"parent": f"minecraft:block/{parent}", "textures": {"texture": _t("starwood_trapdoor")}}
    models["starwood_pressure_plate"] = {"parent": "minecraft:block/pressure_plate_up", "textures": {"texture": _t("starwood_planks")}}
    models["starwood_pressure_plate_down"] = {"parent": "minecraft:block/pressure_plate_down", "textures": {"texture": _t("starwood_planks")}}
    models["starwood_button"] = {"parent": "minecraft:block/button", "textures": {"texture": _t("starwood_planks")}}
    models["starwood_button_pressed"] = {"parent": "minecraft:block/button_pressed", "textures": {"texture": _t("starwood_planks")}}
    models["starwood_button_inventory"] = {"parent": "minecraft:block/button_inventory", "textures": {"texture": _t("starwood_planks")}}
    # 26.1 draws signs in a block entity renderer; the block model only supplies particles.
    models["starwood_sign"] = {"textures": {"particle": _t("starwood_planks")}}
    return models


FACE_Y = {"east": 0, "south": 90, "west": 180, "north": 270}
COMPASS_Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def _variant(model: str, **props) -> dict:
    out = {"model": res("block/" + model)}
    out.update(props)
    return out


def generate_blockstates() -> dict[str, dict]:
    states: dict[str, dict] = {}
    for name in ("starwood_wood", "starwood_stripped_wood", "starwood_planks", "starwood_leaves", "starwood_sapling"):
        states[name] = {"variants": {"": {"model": res("block/" + name)}}}
    # Sign-model pointer: both sign blocks share the particle-only model.
    states["starwood_sign"] = {"variants": {"": {"model": res("block/starwood_sign")}}}
    states["starwood_wall_sign"] = {"variants": {"": {"model": res("block/starwood_sign")}}}
    states["starwood_log"] = {
        "variants": {
            "axis=x": _variant("starwood_log_horizontal", x=90, y=90),
            "axis=y": _variant("starwood_log"),
            "axis=z": _variant("starwood_log_horizontal", x=90),
        }
    }
    states["starwood_stripped_log"] = {
        "variants": {
            "axis=x": _variant("starwood_stripped_log_horizontal", x=90, y=90),
            "axis=y": _variant("starwood_stripped_log"),
            "axis=z": _variant("starwood_stripped_log_horizontal", x=90),
        }
    }
    for name in ("starwood_wood", "starwood_stripped_wood"):
        states[name] = {
            "variants": {
                "axis=x": _variant(name, x=90, y=90),
                "axis=y": _variant(name),
                "axis=z": _variant(name, x=90),
            }
        }

    stairs = {}
    for half in ("bottom", "top"):
        for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
            stem = "starwood_stairs" if shape == "straight" else "starwood_stairs_" + shape.split("_")[0]
            for facing in ("north", "east", "south", "west"):
                y = FACE_Y[facing]
                if half == "bottom" and shape in ("inner_left", "outer_left"):
                    y = (y + 270) % 360
                if half == "top" and shape in ("inner_right", "outer_right"):
                    y = (y + 90) % 360
                props = {}
                if half == "top":
                    props["x"] = 180
                if y:
                    props["y"] = y
                if y or half == "top":
                    props["uvlock"] = True
                stairs[f"facing={facing},half={half},shape={shape}"] = _variant(stem, **props)
    states["starwood_stairs"] = {"variants": stairs}

    states["starwood_slab"] = {
        "variants": {
            "type=bottom": _variant("starwood_slab"),
            "type=double": _variant("starwood_planks"),
            "type=top": _variant("starwood_slab_top"),
        }
    }
    states["starwood_fence"] = {
        "multipart": [
            {"apply": {"model": res("block/starwood_fence_post")}},
            {"when": {"north": "true"}, "apply": {"model": res("block/starwood_fence_side"), "uvlock": True}},
            {"when": {"east": "true"}, "apply": {"model": res("block/starwood_fence_side"), "y": 90, "uvlock": True}},
            {"when": {"south": "true"}, "apply": {"model": res("block/starwood_fence_side"), "y": 180, "uvlock": True}},
            {"when": {"west": "true"}, "apply": {"model": res("block/starwood_fence_side"), "y": 270, "uvlock": True}},
        ]
    }
    gate_y = {"south": 0, "west": 90, "north": 180, "east": 270}
    gate = {}
    for facing in ("north", "east", "south", "west"):
        for in_wall in (False, True):
            for opened in (False, True):
                stem = "starwood_fence_gate"
                if in_wall:
                    stem += "_wall"
                if opened:
                    stem += "_open"
                props = {"uvlock": True}
                if gate_y[facing]:
                    props["y"] = gate_y[facing]
                gate[f"facing={facing},in_wall={'true' if in_wall else 'false'},open={'true' if opened else 'false'}"] = _variant(stem, **props)
    states["starwood_fence_gate"] = {"variants": gate}

    door = {}
    for facing in ("north", "east", "south", "west"):
        base = FACE_Y[facing]
        for half in ("lower", "upper"):
            for hinge in ("left", "right"):
                for opened in (False, True):
                    y = base
                    if opened:
                        y = (base + (90 if hinge == "left" else -90)) % 360
                    stem = f"starwood_door_{'bottom' if half == 'lower' else 'top'}_{hinge}" + ("_open" if opened else "")
                    props = {"y": y} if y else {}
                    door[f"facing={facing},half={half},hinge={hinge},open={'true' if opened else 'false'}"] = _variant(stem, **props)
    states["starwood_door"] = {"variants": door}

    trap = {}
    for facing in ("north", "east", "south", "west"):
        for half in ("top", "bottom"):
            for opened in (False, True):
                if opened:
                    stem = "starwood_trapdoor_open"
                    props = {"y": COMPASS_Y[facing]} if COMPASS_Y[facing] else {}
                else:
                    stem = "starwood_trapdoor_" + half
                    props = {}
                trap[f"facing={facing},half={half},open={'true' if opened else 'false'}"] = _variant(stem, **props)
    states["starwood_trapdoor"] = {"variants": trap}
    states["starwood_pressure_plate"] = {
        "variants": {
            "powered=false": _variant("starwood_pressure_plate"),
            "powered=true": _variant("starwood_pressure_plate_down"),
        }
    }
    button = {}
    for face in ("floor", "wall", "ceiling"):
        for facing in ("north", "east", "south", "west"):
            for powered in (False, True):
                stem = "starwood_button_pressed" if powered else "starwood_button"
                props: dict = {}
                if face == "wall":
                    props = {"uvlock": True, "x": 90}
                    if COMPASS_Y[facing]:
                        props["y"] = COMPASS_Y[facing]
                elif face == "floor":
                    if COMPASS_Y[facing]:
                        props = {"y": COMPASS_Y[facing]}
                else:  # ceiling
                    cy = (COMPASS_Y[facing] + 180) % 360
                    props = {"x": 180}
                    if cy:
                        props["y"] = cy
                button[f"face={face},facing={facing},powered={'true' if powered else 'false'}"] = _variant(stem, **props)
    states["starwood_button"] = {"variants": button}
    return states


def item_model_for(short_id: str) -> str:
    special = {
        "sapling": "item/starwood_sapling",
        "door": "item/starwood_door",
        "sign": "item/starwood_sign",
        "wall_sign": "item/starwood_sign",
        "fence": "block/starwood_fence_inventory",
        "button": "block/starwood_button_inventory",
        "trapdoor": "block/starwood_trapdoor_bottom",
        "fence_gate": "block/starwood_fence_gate",
        "pressure_plate": "block/starwood_pressure_plate",
        "slab": "block/starwood_slab",
        "stairs": "block/starwood_stairs",
        "leaves": "block/starwood_leaves",
    }
    return res(special.get(short_id, f"block/starwood_{short_id}"))


BLOCK_IDS = [
    "log", "wood", "stripped_log", "stripped_wood", "planks", "leaves", "sapling",
    "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "pressure_plate",
    "button", "sign", "wall_sign",
]


def generate_item_assets() -> int:
    models = {
        "starwood_sapling": {"parent": "minecraft:item/generated", "textures": {"layer0": _t("starwood_sapling")}},
        "starwood_door": {"parent": "minecraft:item/generated", "textures": {"layer0": _t("item/starwood_door")}},
        "starwood_sign": {"parent": "minecraft:item/generated", "textures": {"layer0": _t("item/starwood_sign")}},
    }
    for name, model in models.items():
        write_json(AW_ASSETS / "models" / "item" / f"{name}.json", model)
    for short_id in BLOCK_IDS:
        write_json(
            AW_ASSETS / "items" / f"starwood_{short_id}.json",
            {"model": {"type": "minecraft:model", "model": item_model_for(short_id)}},
        )
    return len(BLOCK_IDS)


# ---------------------------------------------------------------------------
# Loot tables and recipes
# ---------------------------------------------------------------------------


def drop_table(short_id: str, *, item_id: str | None = None, door: bool = False) -> dict:
    name = item_id or block(short_id)
    entry: dict = {"type": "minecraft:item", "name": name}
    if door:
        entry["conditions"] = [
            {
                "block": block("door"),
                "condition": "minecraft:block_state_property",
                "properties": {"half": "lower"},
            }
        ]
    return {
        "type": "minecraft:block",
        "pools": [
            {
                "bonus_rolls": 0.0,
                "conditions": [{"condition": "minecraft:survives_explosion"}],
                "entries": [entry],
                "rolls": 1.0,
            }
        ],
        "random_sequence": f"{NS}:blocks/{name.removeprefix(NS + ':')}",
    }


def leaves_loot_table() -> dict:
    tool_ok = {
        "condition": "minecraft:any_of",
        "terms": [
            {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
            {
                "condition": "minecraft:match_tool",
                "predicate": {
                    "predicates": {
                        "minecraft:enchantments": [
                            {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}
                        ]
                    }
                },
            },
        ],
    }
    not_silk = {"condition": "minecraft:inverted", "term": tool_ok}
    return {
        "type": "minecraft:block",
        "pools": [
            {
                "bonus_rolls": 0.0,
                "conditions": [tool_ok],
                "entries": [{"type": "minecraft:item", "name": block("leaves")}],
                "rolls": 1.0,
            },
            {
                "bonus_rolls": 0.0,
                "conditions": [not_silk, {"condition": "minecraft:survives_explosion"}, {"condition": "minecraft:random_chance", "chance": 0.075}],
                "entries": [{"type": "minecraft:item", "name": block("sapling")}],
                "rolls": 1.0,
            },
            {
                "bonus_rolls": 0.0,
                "conditions": [not_silk, {"condition": "minecraft:survives_explosion"}, {"condition": "minecraft:random_chance", "chance": 0.12}],
                "entries": [{"type": "minecraft:item", "name": "minecraft:stick"}],
                "rolls": 1.0,
            },
        ],
        "random_sequence": f"{NS}:blocks/starwood_leaves",
    }


def generate_loot_tables() -> int:
    loot_dir = AW_DATA / "loot_table" / "blocks"
    count = 0
    for short_id in BLOCK_IDS:
        name = f"starwood_{short_id}"
        if short_id == "leaves":
            table = leaves_loot_table()
        elif short_id == "door":
            table = drop_table(short_id, door=True)
        elif short_id == "wall_sign":
            # A wall sign is a mirror of the standing sign's item; harvesting
            # either sign form returns the regular Starwood Sign item.
            table = drop_table(short_id, item_id=block("sign"))
        else:
            table = drop_table(short_id)
        write_json(loot_dir / f"{name}.json", table)
        count += 1
    return count


def shapeless(short_id: str, group: str, ingredients: list[str], result_count: int, result: str, category: str) -> dict:
    return {
        "type": "minecraft:crafting_shapeless",
        "category": category,
        "group": group,
        "ingredients": ingredients,
        "result": {"count": result_count, "id": result},
    }


def shaped(short_id: str, group: str, key: dict[str, str], pattern: list[str], result_count: int, result: str, category: str) -> dict:
    return {
        "type": "minecraft:crafting_shaped",
        "category": category,
        "group": group,
        "key": key,
        "pattern": pattern,
        "result": {"count": result_count, "id": result},
    }


def generate_recipes() -> int:
    recipes: dict[str, dict] = {}
    P = block("planks")
    L = block("log")
    SL = block("stripped_log")
    recipes["starwood_planks"] = shapeless(
        "starwood_planks", "planks", [f"#{NS}:starwood_logs"], 4, P, "building"
    )
    recipes["starwood_planks_from_wood"] = shapeless(
        "starwood_planks_from_wood", "planks", [block("wood")], 4, P, "building"
    )
    recipes["starwood_wood"] = shaped(
        "starwood_wood", "bark", {"#": L}, ["##", "##"], 3, block("wood"), "building"
    )
    recipes["stripped_starwood_wood"] = shaped(
        "stripped_starwood_wood", "bark", {"#": SL}, ["##", "##"], 3, block("stripped_wood"), "building"
    )
    recipes["starwood_sticks"] = shaped(
        "starwood_sticks", "sticks", {"#": P}, ["#", "#"], 4, "minecraft:stick", "misc"
    )
    recipes["starwood_stairs"] = shaped(
        "starwood_stairs", "wooden_stairs", {"#": P}, ["#  ", "## ", "###"], 4, block("stairs"), "building"
    )
    recipes["starwood_slab"] = shaped(
        "starwood_slab", "wooden_slab", {"#": P}, ["###"], 6, block("slab"), "building"
    )
    recipes["starwood_fence"] = shaped(
        "starwood_fence", "wooden_fence", {"#": "minecraft:stick", "W": P}, ["W#W", "W#W"], 3, block("fence"), "misc"
    )
    recipes["starwood_fence_gate"] = shaped(
        "starwood_fence_gate", "wooden_fence_gate", {"#": "minecraft:stick", "W": P}, ["#W#", "#W#"], 1, block("fence_gate"), "redstone"
    )
    recipes["starwood_door"] = shaped(
        "starwood_door", "wooden_door", {"#": P}, ["##", "##", "##"], 3, block("door"), "redstone"
    )
    recipes["starwood_trapdoor"] = shaped(
        "starwood_trapdoor", "wooden_trapdoor", {"#": P}, ["###", "###"], 2, block("trapdoor"), "redstone"
    )
    recipes["starwood_pressure_plate"] = shaped(
        "starwood_pressure_plate", "wooden_pressure_plate", {"#": P}, ["##"], 1, block("pressure_plate"), "redstone"
    )
    recipes["starwood_button"] = shapeless(
        "starwood_button", "wooden_button", [P], 1, block("button"), "redstone"
    )
    recipes["starwood_sign"] = shaped(
        "starwood_sign", "wooden_sign", {"#": P, "X": "minecraft:stick"}, ["###", "###", " X "], 3, block("sign"), "misc"
    )
    for name, recipe in recipes.items():
        write_json(AW_DATA / "recipe" / f"{name}.json", recipe)
    return len(recipes)


# ---------------------------------------------------------------------------
# Tags
# ---------------------------------------------------------------------------


def generate_tags() -> int:
    logs = [block(x) for x in ("log", "wood", "stripped_log", "stripped_wood")]
    for root in ("block", "item"):
        write_json(AW_DATA / "tags" / root / "starwood_logs.json", {"replace": False, "values": logs})

    block_additions: dict[str, list[str]] = {
        "logs_that_burn": [f"#{NS}:starwood_logs"],
        "planks": [block("planks")],
        "leaves": [block("leaves")],
        "saplings": [block("sapling")],
        "wooden_stairs": [block("stairs")],
        "wooden_slabs": [block("slab")],
        "wooden_fences": [block("fence")],
        "fence_gates": [block("fence_gate")],
        "wooden_doors": [block("door")],
        "wooden_trapdoors": [block("trapdoor")],
        "wooden_pressure_plates": [block("pressure_plate")],
        "wooden_buttons": [block("button")],
        "standing_signs": [block("sign")],
        "wall_signs": [block("wall_sign")],
        "mineable/axe": [block(x) for x in BLOCK_IDS if x not in ("leaves", "sapling")],
        "mineable/hoe": [block("leaves")],
    }
    item_additions: dict[str, list[str]] = {
        "logs_that_burn": [f"#{NS}:starwood_logs"],
        "planks": [block("planks")],
        "leaves": [block("leaves")],
        "saplings": [block("sapling")],
        "wooden_stairs": [block("stairs")],
        "wooden_slabs": [block("slab")],
        "wooden_fences": [block("fence")],
        "fence_gates": [block("fence_gate")],
        "wooden_doors": [block("door")],
        "wooden_trapdoors": [block("trapdoor")],
        "wooden_pressure_plates": [block("pressure_plate")],
        "wooden_buttons": [block("button")],
        "signs": [block("sign")],
    }
    for tag, values in block_additions.items():
        merge_json_list(MC_TAGS_BLOCK / f"{tag}.json", values)
    for tag, values in item_additions.items():
        merge_json_list(MC_TAGS_ITEM / f"{tag}.json", values)

    # NeoForge 26.1 resolves axe stripping through the synced neoforge:strippables
    # block data map. The namespace of the file selects the data map's id, so
    # additions must live under data/neoforge/ to merge with the built-in entries.
    strippables = {
        "values": {
            block("log"): {"stripped_block": block("stripped_log")},
            block("wood"): {"stripped_block": block("stripped_wood")},
        }
    }
    write_json(RES / "data" / "neoforge" / "data_maps" / "block" / "strippables.json", strippables)
    return 3 + len(block_additions) + len(item_additions)


# ---------------------------------------------------------------------------
# Language
# ---------------------------------------------------------------------------


ZH_NAMES = {
    "log": "星穹原木", "wood": "星穹木", "stripped_log": "剥皮星穹原木", "stripped_wood": "剥皮星穹木",
    "planks": "星穹木板", "leaves": "星穹树叶", "sapling": "星穹树苗", "stairs": "星穹木楼梯",
    "slab": "星穹木台阶", "fence": "星穹木栅栏", "fence_gate": "星穹木栅栏门", "door": "星穹木门",
    "trapdoor": "星穹木活板门", "pressure_plate": "星穹木压力板", "button": "星穹木按钮",
    "sign": "星穹木告示牌", "wall_sign": "星穹木墙饰告示牌",
}
EN_NAMES = {
    "log": "Starwood Log", "wood": "Starwood Wood", "stripped_log": "Stripped Starwood Log",
    "stripped_wood": "Stripped Starwood Wood", "planks": "Starwood Planks", "leaves": "Starwood Leaves",
    "sapling": "Starwood Sapling", "stairs": "Starwood Stairs", "slab": "Starwood Slab",
    "fence": "Starwood Fence", "fence_gate": "Starwood Fence Gate", "door": "Starwood Door",
    "trapdoor": "Starwood Trapdoor", "pressure_plate": "Starwood Pressure Plate", "button": "Starwood Button",
    "sign": "Starwood Sign", "wall_sign": "Starwood Wall Sign",
}


def generate_lang() -> int:
    zh = {TAB: "星织：星穹木"}
    en = {TAB: "Astral Weave: Starwood"}
    for short_id in BLOCK_IDS:
        name = f"starwood_{short_id}"
        zh[f"block.{NS}.{name}"] = ZH_NAMES[short_id]
        # The wall-sign BlockItem is our own registration; give it its own name
        # too so both creative entries are distinguishable.
        zh[f"item.{NS}.{name}"] = ZH_NAMES[short_id]
        en[f"block.{NS}.{name}"] = EN_NAMES[short_id]
        en[f"item.{NS}.{name}"] = EN_NAMES[short_id]
    merge_lang(AW_ASSETS / "lang" / "zh_cn.json", zh)
    merge_lang(AW_ASSETS / "lang" / "en_us.json", en)
    return len(zh) + len(en)


# ---------------------------------------------------------------------------
# Reference validation and entrypoint
# ---------------------------------------------------------------------------


def _walk_strings(value):
    if isinstance(value, str):
        yield value
    elif isinstance(value, dict):
        for v in value.values():
            yield from _walk_strings(v)
    elif isinstance(value, list):
        for v in value:
            yield from _walk_strings(v)


def validate() -> dict[str, int]:
    blocks_dir = AW_ASSETS / "blockstates"
    block_models_dir = AW_ASSETS / "models" / "block"
    item_models_dir = AW_ASSETS / "models" / "item"
    item_defs_dir = AW_ASSETS / "items"
    texture_root = AW_ASSETS / "textures"
    block_model_ids = {f"{NS}:block/{p.stem}" for p in block_models_dir.glob("starwood_*.json")}
    item_model_ids = {f"{NS}:item/{p.stem}" for p in item_models_dir.glob("starwood_*.json")}
    known_external_models: set[str] = set()

    stats = {"blockstates": 0, "block_models": 0, "item_models": 0, "item_definitions": 0, "loot_tables": 0, "recipes": 0, "pngs": 0}
    for short_id in BLOCK_IDS:
        name = f"starwood_{short_id}"
        state_path = blocks_dir / f"{name}.json"
        if not state_path.exists():
            raise FileNotFoundError(state_path)
        state = json.loads(state_path.read_text(encoding="utf-8"))
        stats["blockstates"] += 1
        for key in ("variants", "multipart"):
            if key in state:
                for s in _walk_strings(state[key]):
                    if s.startswith(f"{NS}:block/"):
                        if s not in block_model_ids:
                            raise ValueError(f"blockstate {name} points at ungenerated model {s}")
        if "variants" not in state and "multipart" not in state:
            raise ValueError(f"blockstate {name} has neither variants nor multipart")
        loot_path = AW_DATA / "loot_table" / "blocks" / f"{name}.json"
        if not loot_path.exists():
            raise FileNotFoundError(loot_path)
        stats["loot_tables"] += 1
        loot = json.loads(loot_path.read_text(encoding="utf-8"))
        for s in _walk_strings(loot):
            if ":" in s and not s.startswith("minecraft:") and not s.startswith(f"{NS}:blocks/"):
                if s not in {block(x) for x in BLOCK_IDS} and s not in ("minecraft:stick",):
                    raise ValueError(f"unexpected loot reference {s} in {name}")
        def_path = item_defs_dir / f"{name}.json"
        if not def_path.exists():
            raise FileNotFoundError(def_path)
        definition = json.loads(def_path.read_text(encoding="utf-8"))
        stats["item_definitions"] += 1
        model_id = definition["model"]["model"]
        if model_id.startswith(f"{NS}:"):
            if model_id not in block_model_ids | item_model_ids:
                raise ValueError(f"item definition {name} points at missing model {model_id}")
        elif model_id not in known_external_models:
            # Only vanilla models are allowed; no unknown namespace is expected here.
            if not model_id.startswith("minecraft:"):
                raise ValueError(f"unexpected model namespace in {name}: {model_id}")
    for path in sorted(block_models_dir.glob("starwood_*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        stats["block_models"] += 1
        parent = data.get("parent")
        if parent and parent.startswith(f"{NS}:"):
            if parent not in block_model_ids:
                raise ValueError(f"parent model missing: {parent} from {path.name}")
        for key, value in data.get("textures", {}).items():
            if value.startswith("#"):
                continue
            if not value.startswith(f"{NS}:"):
                raise ValueError(f"unexpected texture namespace {value} in {path.name}")
            tex_ns, tex_rel = value.split(":", 1)
            if not (texture_root / (tex_rel + ".png")).exists():
                raise FileNotFoundError(f"texture missing for {value} in {path.name}")
    for path in sorted(item_models_dir.glob("starwood_*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        stats["item_models"] += 1
        for key, value in data.get("textures", {}).items():
            if not value.startswith(f"{NS}:"):
                raise ValueError(f"unexpected item texture namespace {value} in {path.name}")
            tex_ns, tex_rel = value.split(":", 1)
            if not (texture_root / (tex_rel + ".png")).exists():
                raise FileNotFoundError(f"texture missing for {value} in {path.name}")
    recipe_paths = sorted(set((AW_DATA / "recipe").glob("starwood_*.json")) | {(AW_DATA / "recipe" / "stripped_starwood_wood.json")})
    for path in recipe_paths:
        if not path.exists():
            raise FileNotFoundError(path)
        data = json.loads(path.read_text(encoding="utf-8"))
        stats["recipes"] += 1
        if data.get("type") not in ("minecraft:crafting_shaped", "minecraft:crafting_shapeless"):
            raise ValueError(f"unexpected recipe type in {path.name}")
        result = data["result"]["id"]
        if not result.startswith("minecraft:"):
            if result not in {block(x) for x in BLOCK_IDS} and result != f"{NS}:starwood_logs":
                raise ValueError(f"recipe {path.name} has unknown result {result}")
        if data["type"] == "minecraft:crafting_shaped":
            width = len(data["pattern"][0])
            if any(len(row) != width for row in data["pattern"]):
                raise ValueError(f"ragged pattern in {path.name}")
            used = {ch for row in data["pattern"] for ch in row if ch != " "}
            if used != set(data["key"]):
                raise ValueError(f"pattern/key mismatch in {path.name}: {used} vs {set(data['key'])}")
        for ingredient in data.get("ingredients", []):
            _check_ingredient(ingredient, path.name)
        for ingredient in data.get("key", {}).values():
            _check_ingredient(ingredient, path.name)
    stats["pngs"] = len(list(AW_ASSETS.rglob("starwood_*.png"))) + len(list((RES / "assets" / "minecraft" / "textures" / "entity" / "signs").glob("starwood.png")))
    for png in list(AW_ASSETS.rglob("starwood_*.png")) + list((RES / "assets" / "minecraft" / "textures" / "entity" / "signs").glob("starwood.png")):
        raw = png.read_bytes()
        if raw[:8] != b"\x89PNG\r\n\x1a\n" or raw[12:16] != b"IHDR":
            raise ValueError(f"bad PNG header: {png}")
        width, height = struct.unpack(">II", raw[16:24])
        if (width, height) not in {(16, 16), (32, 32), (32, 16), (64, 32)}:
            raise ValueError(f"unexpected PNG dimensions {width}x{height}: {png}")
    expected_recipe_count = 14
    if stats["recipes"] != expected_recipe_count:
        raise ValueError(f"expected {expected_recipe_count} generated recipes, found {stats['recipes']}")
    if stats["item_definitions"] != len(BLOCK_IDS):
        raise ValueError("item definition count mismatch")
    # Language keys for every ID in both files.
    for lang, names in (("zh_cn", ZH_NAMES), ("en_us", EN_NAMES)):
        loaded = json.loads((AW_ASSETS / "lang" / f"{lang}.json").read_text(encoding="utf-8"))
        for short_id in BLOCK_IDS:
            for prefix in ("block", "item"):
                key = f"{prefix}.{NS}.starwood_{short_id}"
                if key not in loaded:
                    raise ValueError(f"missing lang key {key} in {lang}.json")
        if TAB not in loaded:
            raise ValueError(f"missing creative tab translation in {lang}.json")
    return stats


def _check_ingredient(ingredient: str, recipe_name: str) -> None:
    valid_items = {block(x) for x in BLOCK_IDS} | {"minecraft:stick"}
    if ingredient == f"#{NS}:starwood_logs" or ingredient in valid_items:
        return
    raise ValueError(f"unexpected ingredient {ingredient} in {recipe_name}")


def main() -> None:
    generated_textures = generate_textures()
    block_models = generate_models()
    for name, model in block_models.items():
        write_json(AW_ASSETS / "models" / "block" / f"{name}.json", model)
    states = generate_blockstates()
    for name, state in states.items():
        write_json(AW_ASSETS / "blockstates" / f"{name}.json", state)
    item_defs = generate_item_assets()
    loot_tables = generate_loot_tables()
    recipes = generate_recipes()
    tags = generate_tags()
    lang_keys = generate_lang()
    stats = validate()
    print("Starwood resource generation complete")
    print(f"  textures written     : {len(generated_textures)} PNG (14 astralweave + 1 minecraft sign atlas)")
    print(f"  blockstates          : {len(states)}")
    print(f"  block models         : {len(block_models)}")
    print(f"  item models          : 3 (+ vanilla-parent block models reused)")
    print(f"  item definitions     : {item_defs}")
    print(f"  loot tables          : {loot_tables}")
    print(f"  recipes              : {recipes}")
    print(f"  tag files merged     : {tags} (2 own + vanilla block/item merges)")
    print(f"  language keys merged : {lang_keys} (zh_cn + en_us, existing keys preserved)")
    print(f"  validated stats      : {stats}")


if __name__ == "__main__":
    main()
