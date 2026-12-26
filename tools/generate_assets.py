#!/usr/bin/env python3
"""Generates every PNG used by Astral Weave (pure standard library, no Pillow).

Run from the project root:  python tools/generate_assets.py
"""
from __future__ import annotations

import math
import random
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "astralweave" / "textures"
ITEM_DIR = ASSETS / "item"
BLOCK_DIR = ASSETS / "block"
GUI_DIR = ASSETS / "gui" / "container"
PREVIEW_DIR = ROOT / "docs" / "preview"


def rgba(hex_color: str, alpha: int = 255) -> tuple[int, int, int, int]:
    value = hex_color.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def mix(c1, c2, t: float) -> tuple[int, int, int, int]:
    return tuple(round(c1[i] + (c2[i] - c1[i]) * t) for i in range(4))


def shade(c, factor: float) -> tuple[int, int, int, int]:
    return tuple(max(0, min(255, round(c[i] * factor))) for i in range(3)) + (c[3],)


def write_png(path: Path, pixels: list[list[tuple[int, int, int, int]]]) -> None:
    height, width = len(pixels), len(pixels[0])
    raw = bytearray()
    for row in pixels:
        raw.append(0)
        for pixel in row:
            raw.extend(pixel)
    def chunk(kind: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def canvas(w: int, h: int, fill=(0, 0, 0, 0)):
    return [[fill for _ in range(w)] for _ in range(h)]


def put(img, x: int, y: int, color) -> None:
    if 0 <= y < len(img) and 0 <= x < len(img[0]):
        img[y][x] = color


def rect(img, x0: int, y0: int, x1: int, y1: int, color) -> None:
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(img, x, y, color)


def frame(img, x0: int, y0: int, x1: int, y1: int, color) -> None:
    for x in range(x0, x1 + 1):
        put(img, x, y0, color)
        put(img, x, y1, color)
    for y in range(y0, y1 + 1):
        put(img, x0, y, color)
        put(img, x1, y, color)


def from_art(rows: list[str], palette: dict[str, tuple[int, int, int, int]]):
    assert len(rows) == 16, f"expected 16 rows, got {len(rows)}"
    out = canvas(16, 16)
    for y, row in enumerate(rows):
        assert len(row) == 16, f"row {y} has length {len(row)}: {row!r}"
        for x, ch in enumerate(row):
            out[y][x] = palette[ch]
    return out


PAL = {
    ".": (0, 0, 0, 0),
    "o": rgba("#12152b"),
    "O": rgba("#261b47"),
    "d": rgba("#372266"),
    "p": rgba("#5a36ad"),
    "v": rgba("#8c60ff"),
    "l": rgba("#c6a8ff"),
    "L": rgba("#8cecff"),
    "c": rgba("#4cc3f4"),
    "b": rgba("#2c77cc"),
    "W": rgba("#f4fbff"),
    "G": rgba("#f4d56a"),
    "g": rgba("#b98537"),
    "n": rgba("#7a5433"),
    "N": rgba("#4b3024"),
    "r": rgba("#ff6b95"),
    "R": rgba("#c23e76"),
    "e": rgba("#7de5a3"),
    "E": rgba("#3f9b73"),
    "s": rgba("#8791a3"),
    "S": rgba("#c5ccd9"),
    "k": rgba("#31364a"),
}


def make_astral_fragment():
    return from_art([
        "................",
        ".......oo.......",
        "......oWLo......",
        "......oWLo......",
        ".....ooWLco.....",
        "....oWLLccpo....",
        "...oWLLccccpo...",
        "..ooLLcccddpoo..",
        "...ooLcccddpo...",
        "....oLccddppo...",
        ".....oLcddpo....",
        ".....ooLdppo....",
        "......odppo.....",
        ".......opo......",
        "........o.......",
        "................",
    ], PAL)


def make_astral_ingot():
    return from_art([
        "................",
        "................",
        ".....ooooooo....",
        "....oWWWLLcco...",
        "...oWWLLcccddo..",
        "..oWLLccccddppo.",
        ".oWLLccccddppvvo",
        ".oLLccccddppvvo.",
        "..occcddppvvoo..",
        "...ocddppvvo....",
        "....oddppvvo....",
        ".....oovvoo.....",
        ".......oo.......",
        "................",
        "................",
        "................",
    ], PAL)


def make_astral_pickaxe():
    return from_art([
        "................",
        "...oooooooooo...",
        "..oWLLccccddpo..",
        ".oWLo.oGG.oLdpo.",
        ".oo...oGG..o.o..",
        "......oGgG......",
        ".....oGgnGg.....",
        ".....oGgnGg.....",
        "....oGgnGg......",
        "....oGgnGg......",
        "...oGgnGg.......",
        "...oGgnGg.......",
        "..oGgnGg........",
        "..oGgnGg........",
        ".oGgnGg.........",
        "..ooo...........",
    ], PAL)


def make_astral_sword():
    return from_art([
        "................",
        "..............oo",
        ".............oLW",
        "............oLcW",
        "...........oLcpW",
        "..........oLcdo.",
        ".........oLcdo..",
        "........oLcdo...",
        ".......oLcdo....",
        "......oLcdo.....",
        ".....oGGo.......",
        "...ooGGGoo......",
        "...oGGgGo.......",
        "..oGGgo.........",
        "..oNNo..........",
        "...o............",
    ], PAL)


def make_astral_elixir():
    img = canvas(16, 16)
    outline = rgba("#1c1733")
    glass = rgba("#8b74c9")
    glass_dark = rgba("#3f316b")
    glass_light = rgba("#d4c4ff")
    cork = rgba("#b78048")
    cork_dark = rgba("#6c4528")
    cork_light = rgba("#e2b274")
    # Cork and neck
    rect(img, 6, 1, 9, 3, cork)
    rect(img, 7, 0, 8, 0, cork_light)
    put(img, 6, 1, cork_light)
    put(img, 9, 3, cork_dark)
    frame(img, 5, 1, 10, 3, outline)
    rect(img, 5, 4, 5, 5, outline)
    rect(img, 10, 4, 10, 5, outline)
    rect(img, 6, 4, 9, 5, glass_dark)
    put(img, 6, 4, glass_light)
    put(img, 7, 5, glass)
    # Bulb
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if 5.2 <= d <= 6.15 and y >= 5:
                put(img, x, y, outline)
            elif d < 5.2 and y >= 6:
                # liquid gradient: brighter purple at bottom, pink-violet near top
                t = min(1.0, max(0.0, (y - 6) / 9.0))
                liquid = mix(rgba("#d85cb0"), rgba("#6b42dd"), t)
                edge = d / 5.2
                color = mix(shade(liquid, 1.25), shade(liquid, 0.72), edge * 0.75)
                if y <= 8 and (x + y) % 3 != 0:
                    color = shade(rgba("#f0b7ff"), 0.82)
                if y == 15 or y == 14 and d > 4.5:
                    color = shade(liquid, 0.60)
                put(img, x, y, color)
    # glass highlights and bubbles
    for x, y, c in [(4, 8, rgba("#f6f3ff")), (4, 9, glass_light), (5, 7, glass_light),
                    (5, 8, glass), (11, 11, rgba("#f3b4ff")), (10, 12, rgba("#ffd6fa")),
                    (8, 10, rgba("#ffd9fb")), (7, 12, rgba("#ff7dcc")), (9, 12, rgba("#ff9fda"))]:
        put(img, x, y, c)
    return img


def make_star_compass():
    img = canvas(16, 16)
    cx = cy = 7.5
    dark = rgba("#281d1c")
    gold = rgba("#d6a341")
    gold_hi = rgba("#ffe59a")
    gold_mid = rgba("#f0c766")
    gold_lo = rgba("#8f5e28")
    face_dark = rgba("#11182f")
    face_mid = rgba("#1e2a52")
    face_hi = rgba("#334784")
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            if d > 7.0:
                continue
            if d > 6.15:
                put(img, x, y, dark)
            elif d > 5.15:
                if dx + dy < -2:
                    c = gold_hi
                elif dx + dy > 3:
                    c = gold_lo
                else:
                    c = gold_mid
                # alternate engraved marks on the rim
                if int((math.atan2(dy, dx) + math.pi) / (math.pi / 8)) % 2 == 0 and 5.5 < d < 6.1:
                    c = shade(c, 0.82)
                put(img, x, y, c)
            else:
                if d > 4.75:
                    put(img, x, y, rgba("#6d4b9b") if (x + y) % 2 else rgba("#3f3164"))
                else:
                    t = max(0.0, min(1.0, (d / 4.75)))
                    c = mix(face_hi, face_mid, min(1.0, t * 1.6))
                    if d > 3.6:
                        c = mix(c, face_dark, 0.55)
                    put(img, x, y, c)
    # Top loop
    for x, y, c in [(7, 0, gold_hi), (8, 0, gold_mid), (6, 1, gold_lo), (7, 1, dark), (8, 1, dark), (9, 1, gold_lo)]:
        put(img, x, y, c)
    # Cardinal star points
    cyan = rgba("#5ce2ff")
    cyan_hi = rgba("#d7fbff")
    violet = rgba("#a47aff")
    red = rgba("#ff5b7c")
    red_lo = rgba("#a82f59")
    for i, c in [(0, cyan_hi), (1, cyan), (2, cyan)]:
        put(img, 7 - i, 7 - i, c)
        put(img, 8 + i, 7 + i, red if i else rgba("#ff8b9e"))
    for i, c in [(0, violet), (1, cyan), (2, cyan_hi)]:
        put(img, 8 + i, 7 - i, c)
        put(img, 7 - i, 8 + i, red_lo if i else red)
    # Center jewel
    for x, y, c in [(7, 7, rgba("#ffffff")), (8, 7, cyan_hi), (7, 8, cyan_hi), (8, 8, rgba("#f4d56a"))]:
        put(img, x, y, c)
    # little glints in the corners
    put(img, 4, 4, rgba("#f4d56a"))
    put(img, 11, 4, rgba("#5ce2ff"))
    put(img, 4, 11, rgba("#c6a8ff"))
    return img


def base_noise(seed: int, palette: list[tuple[int, int, int, int]], w: int = 16, h: int = 16):
    rng = random.Random(seed)
    img = canvas(w, h, palette[0])
    for y in range(h):
        for x in range(w):
            c = rng.choice(palette)
            # subtle large-scale lightening towards the upper-left
            if x + y < 9 and rng.random() < 0.35:
                c = shade(c, 1.08)
            if x + y > 22 and rng.random() < 0.35:
                c = shade(c, 0.90)
            img[y][x] = c
    return img


def stamp_crystal(img, cx: int, cy: int, size: int, stone_outline, colors):
    # A small faceted gem deposit: dark socket, then four nested diamonds.
    outline, dark, mid, bright, white = colors
    for y in range(cy - size - 1, cy + size + 2):
        for x in range(cx - size - 1, cx + size + 2):
            d = abs(x - cx) + abs(y - cy)
            if d <= size + 1:
                put(img, x, y, stone_outline)
    for y in range(cy - size - 1, cy + size + 2):
        for x in range(cx - size - 1, cx + size + 2):
            d = abs(x - cx) + abs(y - cy)
            if d <= size:
                if d == size:
                    c = dark
                elif d == size - 1:
                    c = mid
                elif d <= 1:
                    c = white if (x == cx and y <= cy) else bright
                else:
                    c = bright if (x - cx) + (y - cy) <= 0 else mid
                put(img, x, y, c)


def make_astral_ore(deepslate: bool):
    if deepslate:
        base = [rgba(h) for h in ["#272832", "#2d2f3b", "#333644", "#3c3f4e", "#444858"]]
        socket = rgba("#171827")
        crystals = [rgba("#2f3d9a"), rgba("#3c64d4"), rgba("#52bdf2"), rgba("#8cecff"), rgba("#f0feff")]
        centers = [(3, 3, 2), (11, 4, 2), (6, 10, 2), (12, 12, 1)]
        seed = 260101
    else:
        base = [rgba(h) for h in ["#747781", "#7e818c", "#888b96", "#9295a1", "#9ca0ac"]]
        socket = rgba("#3b3f55")
        crystals = [rgba("#3e36a8"), rgba("#6552e0"), rgba("#59c9f4"), rgba("#a6efff"), rgba("#f5feff")]
        centers = [(3, 4, 2), (10, 3, 2), (6, 10, 2), (12, 12, 1)]
        seed = 260100
    img = base_noise(seed, base)
    # A few deliberate crack / strata hints
    rng = random.Random(seed + 9)
    for _ in range(12):
        x, y = rng.randrange(1, 15), rng.randrange(1, 15)
        img[y][x] = shade(img[y][x], 0.82)
        if rng.random() < 0.4:
            put(img, x + 1, y, shade(img[y][x], 1.10))
    for cx, cy, size in centers:
        stamp_crystal(img, cx, cy, size, socket, crystals)
    # little satellite sparkles
    for x, y in [(8, 7), (1, 10), (14, 8), (8, 14)]:
        put(img, x, y, crystals[2])
    return img


def make_astral_ingot_block():
    img = canvas(16, 16, rgba("#141126"))
    # Four beveled plates; top-left highlight, lower-right shadow.
    for tile_y, tile_x, flip in [(0, 0, 0), (0, 8, 1), (8, 0, 1), (8, 8, 0)]:
        for v in range(7):
            for u in range(7):
                diag = (u + v) / 12.0
                if flip:
                    diag = 1.0 - diag
                base = mix(rgba("#b298ff"), rgba("#493581"), diag)
                if u == 0 or v == 0:
                    base = mix(rgba("#e3d9ff"), base, 0.35)
                if u == 6 or v == 6:
                    base = shade(base, 0.58)
                if (u, v) in [(3, 3), (3, 4), (4, 3)]:
                    base = rgba("#7ceaff")
                if (u, v) == (3, 3):
                    base = rgba("#f1feff")
                put(img, tile_x + 1 + u, tile_y + 1 + v, base)
        # corner studs
        for u, v in [(0, 6), (6, 0)]:
            put(img, tile_x + 1 + u, tile_y + 1 + v, rgba("#f4d56a"))
    # cross-shaped galaxy highlight in the center seam
    for x, y, c in [(7, 7, rgba("#f4d56a")), (8, 8, rgba("#f4d56a")), (7, 8, rgba("#bdefff")), (8, 7, rgba("#bdefff"))]:
        put(img, x, y, c)
    return img


def machine_base(seed: int, top_color: str = "#241b3d", bottom_color: str = "#160f2a"):
    rng = random.Random(seed)
    dark = rgba("#0c0918")
    top = rgba(top_color)
    bottom = rgba(bottom_color)
    img = canvas(16, 16)
    for y in range(16):
        for x in range(16):
            t = y / 15.0
            c = mix(top, bottom, t)
            if (x + y) % 2 == 0:
                c = shade(c, 0.94)
            if rng.random() < 0.08:
                c = shade(c, 1.10)
            img[y][x] = c
    frame(img, 0, 0, 15, 15, dark)
    frame(img, 1, 1, 14, 14, rgba("#3b2c66"))
    for x in range(2, 14):
        put(img, x, 2, rgba("#5a438f"))
    for y in range(2, 14):
        put(img, 2, y, rgba("#4c387e"))
    for x in range(2, 14):
        put(img, x, 13, rgba("#100c20"))
    for y in range(2, 14):
        put(img, 13, y, rgba("#100c20"))
    # rivets
    for x, y in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        put(img, x, y, rgba("#f0c766"))
        put(img, x + (1 if x < 8 else -1), y + (1 if y < 8 else -1), rgba("#7a5325"))
    return img


def make_astral_condenser_side():
    img = machine_base(110)
    # riveted side vents
    for y in range(5, 11):
        for x in range(4, 12):
            c = rgba("#120e22") if (y - 5) % 2 == 0 else rgba("#4c3a7d")
            if x in (4, 11):
                c = rgba("#2f2354")
            put(img, x, y, c)
    # glowing vertical conduits
    for y in range(4, 12):
        put(img, 3, y, rgba("#8b6bff") if y % 3 else rgba("#c6a8ff"))
        put(img, 12, y, rgba("#5a9fe8") if y % 3 else rgba("#9eeeff"))
    # central star diode
    for x, y, c in [(7, 7, rgba("#d8fcff")), (8, 7, rgba("#6de7ff")), (7, 8, rgba("#6de7ff")), (8, 8, rgba("#8b6bff"))]:
        put(img, x, y, c)
    return img


def make_astral_condenser_top():
    img = machine_base(111)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if 5.9 <= d <= 6.5:
                put(img, x, y, rgba("#120e24"))
            elif 4.9 <= d < 5.9:
                c = rgba("#9f7cff") if x + y < 14 else rgba("#5a418f")
                if int((math.atan2(y - cy, x - cx) + math.pi) / (math.pi / 6)) % 2 == 0:
                    c = shade(c, 0.78)
                put(img, x, y, c)
            elif 3.8 <= d < 4.9:
                put(img, x, y, rgba("#211638"))
            elif d < 2.6:
                if abs(x - cx) + abs(y - cy) < 1.8:
                    put(img, x, y, rgba("#f5fdff"))
                elif abs(x - cx) + abs(y - cy) < 3.0:
                    put(img, x, y, rgba("#66e3ff") if x + y < 15 else rgba("#8d6cff"))
                else:
                    put(img, x, y, rgba("#2e2358"))
            elif d < 3.8:
                put(img, x, y, rgba("#2b2852") if (x + y) % 2 else rgba("#1a1738"))
    return img


def make_astral_condenser_bottom():
    img = machine_base(112, "#1d1732", "#110d20")
    # diagonal structural bracing
    for i in range(3, 13):
        put(img, i, i, rgba("#3e2f68"))
        put(img, 15 - i, i, rgba("#33265a"))
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= 2.9:
                put(img, x, y, rgba("#0e0a1b") if d > 1.7 else rgba("#6d4bc4"))
            elif 2.9 < d < 3.6:
                put(img, x, y, rgba("#4a3878"))
    # foot pads
    for x, y in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        put(img, x, y, rgba("#b98537"))
    return img


def make_astral_condenser_front(lit: bool):
    img = machine_base(113 + int(lit))
    cx = cy = 7.5
    rim_dark = rgba("#0c0918")
    rim = rgba("#7e5be0") if not lit else rgba("#c39cff")
    rim_hi = rgba("#b89aff") if not lit else rgba("#fff2bd")
    rim_lo = rgba("#49338b") if not lit else rgba("#7c59c9")
    inner_dark = rgba("#10192d")
    inner_mid = rgba("#173254") if not lit else rgba("#1b6f94")
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy - 0.2)
            if 6.15 < d <= 6.85:
                put(img, x, y, rim_dark)
            elif 5.15 < d <= 6.15:
                ang = int((math.atan2(y - cy, x - cx) + math.pi) / (math.pi / 8))
                if x + y < 13:
                    c = rim_hi if ang % 2 == 0 else rim
                elif x + y > 18:
                    c = rim_lo
                else:
                    c = rim
                if ang % 3 == 0:
                    c = shade(c, 0.78)
                put(img, x, y, c)
            elif 4.7 < d <= 5.15:
                put(img, x, y, rim_dark)
            elif d <= 4.7:
                t = d / 4.7
                c = mix(inner_mid, inner_dark, min(1.0, t * 1.3))
                if lit and d > 2.7:
                    c = mix(c, rgba("#33c5e1"), max(0.0, 1.0 - (d - 2.7) / 2.0) * 0.55)
                put(img, x, y, c)
    if lit:
        core_hi, core, ray = rgba("#ffffff"), rgba("#95f5ff"), rgba("#55dcff")
    else:
        core_hi, core, ray = rgba("#d6efff"), rgba("#6baee8"), rgba("#3c6eb4")
    # four-point star and diagonal rays
    for i in range(1, 5):
        fade = 1.0 if i < 4 else 0.55
        c = core if i < 2 else mix(ray, inner_dark, 1.0 - fade)
        for sx, sy in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
            put(img, int(cx + sx * i + (0.5 if sx > 0 else 0)), int(cy + sy * i + (0.5 if sy > 0 else 0)), c)
    for sx, sy in [(1, 1), (-1, 1), (1, -1), (-1, -1)]:
        for i in (1, 2):
            put(img, int(cx + sx * i + (0.5 if sx > 0 else 0)), int(cy + sy * i + (0.5 if sy > 0 else 0)),
                ray if i == 1 else mix(ray, inner_dark, 0.4))
    for x, y in [(7, 7), (8, 7), (7, 8), (8, 8)]:
        put(img, x, y, core_hi if lit else rgba("#c0dcff"))
    # Under-lens status lamps
    for x, c in [(5, rgba("#74f7ff") if lit else rgba("#3e4e75")), (7, rgba("#f4d56a") if lit else rgba("#6a5d48")),
                 (10, rgba("#c6a8ff") if lit else rgba("#4e4375"))]:
        put(img, x, 14, c)
    return img


def make_gui():
    w, h = 176, 190
    img = canvas(w, h, (0, 0, 0, 0))
    # Rounded outer panel.
    for y in range(h):
        for x in range(w):
            if (x < 2 or x >= w - 2) and (y < 2 or y >= h - 2):
                continue
            t = min(1.0, max(0.0, y / float(h - 1)))
            img[y][x] = mix(rgba("#211a39"), rgba("#120f22"), t)
    # Outer border + highlight
    frame(img, 1, 1, w - 2, h - 2, rgba("#0b0816"))
    frame(img, 2, 2, w - 3, h - 3, rgba("#5b458f"))
    frame(img, 3, 3, w - 4, h - 4, rgba("#261d44"))
    # corner ornaments
    for x, y in [(2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)]:
        put(img, x, y, rgba("#f4d56a"))
    # Header / separator lines
    for x in range(6, w - 6):
        put(img, x, 17, rgba("#47356f"))
        put(img, x, 18, rgba("#151027"))
    # Left energy column recess (bars are painted by the screen on top)
    frame(img, 7, 21, 21, 80, rgba("#0d0a1a"))
    frame(img, 8, 22, 20, 79, rgba("#3a2c64"))
    rect(img, 9, 23, 19, 79, rgba("#181229"))
    # Small crystal cap above the energy column
    for x, y, c in [(13, 20, rgba("#8cecff")), (14, 20, rgba("#b8fbff")), (15, 20, rgba("#6d4bc4")),
                    (12, 21, rgba("#5a36ad")), (13, 21, rgba("#9cf2ff")), (14, 21, rgba("#f4fbff")),
                    (15, 21, rgba("#8cecff")), (16, 21, rgba("#5a36ad"))]:
        put(img, x, y, c)
    # Machine slots: item coords at (32,24), (58,24), (45,62), (128,37)
    def slot(x: int, y: int, accent: str | None = None):
        frame(img, x - 1, y - 1, x + 16, y + 16, rgba("#0b0816"))
        frame(img, x, y, x + 15, y + 15, rgba("#3b2c64"))
        frame(img, x + 1, y + 1, x + 14, y + 14, rgba("#161127"))
        # light lower/right lip like a cut-in socket
        for i in range(x + 2, x + 14):
            put(img, i, y + 15, rgba("#2b2150"))
        for i in range(y + 2, y + 14):
            put(img, x + 15, i, rgba("#2b2150"))
        if accent:
            a = rgba(accent)
            for i in range(x + 2, x + 14):
                put(img, i, y + 16, a)
            for i in range(y + 2, y + 14):
                put(img, x + 16, i, a)
    slot(32, 24)
    slot(58, 24)
    slot(45, 62)
    slot(128, 37, "#f4d56a")
    # Small plus / arrow glyph between the two input slots
    for x, y in [(50, 31), (51, 31), (50, 32), (51, 32)]:
        put(img, x, y, rgba("#c6a8ff"))
    # Inset progress well (bar painted dynamically at x=83..119, y=49..55)
    frame(img, 77, 43, 124, 60, rgba("#0d0a1a"))
    frame(img, 78, 44, 123, 59, rgba("#4e3a82"))
    frame(img, 79, 45, 122, 58, rgba("#261d44"))
    rect(img, 80, 46, 121, 57, rgba("#19142e"))
    # Tiny star to the right of the progress bar
    for x, y, c in [(116, 48, rgba("#f4d56a")), (117, 48, rgba("#fff3b8")), (118, 48, rgba("#f4d56a")),
                    (117, 47, rgba("#ffe59a")), (117, 49, rgba("#d6a341"))]:
        put(img, x, y, c)
    # Inventory footer: a subtle divider above the player section and hotbar
    for x in range(7, w - 7):
        put(img, x, 95, rgba("#47356f"))
        put(img, x, 96, rgba("#151027"))
    for x in range(7, w - 7):
        put(img, x, 153, rgba("#3b2c64"))
        put(img, x, 154, rgba("#151027"))
    # Player inventory + hotbar slots (top-left of slot items = 8,98 and 8,156)
    for row in range(3):
        for col in range(9):
            slot(8 + col * 18, 98 + row * 18)
    for col in range(9):
        slot(8 + col * 18, 156)
    # Decorative footer rivets
    for x, y in [(6, h - 8), (w - 7, h - 8), (6, 8), (w - 7, 8)]:
        put(img, x, y, rgba("#8a68c9"))
    return img


def scaled_sheet(images: list[tuple[str, list[list[tuple[int, int, int, int]]]]], scale: int, cols: int, bg):
    cell = max(max(len(img), len(img[0])) for _, img in images) * scale + 12
    rows = (len(images) + cols - 1) // cols
    sheet = canvas(cell * cols, cell * rows, bg)
    for index, (_, img) in enumerate(images):
        ox = (index % cols) * cell + 6
        oy = (index // cols) * cell + 6
        for y, row in enumerate(img):
            for x, pixel in enumerate(row):
                if pixel[3] == 0:
                    continue
                for dy in range(scale):
                    for dx in range(scale):
                        put(sheet, ox + x * scale + dx, oy + y * scale + dy, pixel)
    return sheet


def main() -> None:
    items = {
        "astral_fragment": make_astral_fragment(),
        "astral_ingot": make_astral_ingot(),
        "astral_pickaxe": make_astral_pickaxe(),
        "astral_sword": make_astral_sword(),
        "star_compass": make_star_compass(),
        "astral_elixir": make_astral_elixir(),
    }
    blocks = {
        "astral_ore": make_astral_ore(False),
        "deepslate_astral_ore": make_astral_ore(True),
        "astral_ingot_block": make_astral_ingot_block(),
        "astral_condenser_side": make_astral_condenser_side(),
        "astral_condenser_top": make_astral_condenser_top(),
        "astral_condenser_bottom": make_astral_condenser_bottom(),
        "astral_condenser_front": make_astral_condenser_front(False),
        "astral_condenser_front_on": make_astral_condenser_front(True),
    }
    for name, pixels in items.items():
        write_png(ITEM_DIR / f"{name}.png", pixels)
    for name, pixels in blocks.items():
        write_png(BLOCK_DIR / f"{name}.png", pixels)
    gui = make_gui()
    write_png(GUI_DIR / "astral_condenser.png", gui)

    preview_items = scaled_sheet(list(items.items()), 6, 6, rgba("#2b2542"))
    write_png(PREVIEW_DIR / "items_preview.png", preview_items)
    preview_blocks = scaled_sheet(list(blocks.items()), 6, 4, rgba("#2b2542"))
    write_png(PREVIEW_DIR / "blocks_preview.png", preview_blocks)
    # GUI preview at 2x on a mid-dark backdrop so transparency is visible.
    gui_preview = scaled_sheet([("gui", gui)], 2, 1, rgba("#34304a"))
    write_png(PREVIEW_DIR / "gui_preview.png", gui_preview)
    print(f"Wrote {len(items)} item textures, {len(blocks)} block textures and 1 GUI texture.")


if __name__ == "__main__":
    main()
