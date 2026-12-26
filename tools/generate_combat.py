#!/usr/bin/env python3
"""Generate Astral Armory assets (textures, item models, 26.1 item definitions, lang).

Pure Python standard library; no Pillow or other third-party modules.
Run from the project root:

    python tools/generate_combat.py

IMPORTANT: tools/generate_data.py rewrites en_us.json and zh_cn.json from its own
tables.  Run this generator AFTER generate_data.py (or after any other generator
that rewrites the lang files) so the four Astral Armory keys are merged back in.
Only those four keys are owned here; all existing entries are preserved.
"""
from __future__ import annotations

import json
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "astralweave"
TEXTURE_DIR = ASSETS / "textures" / "item"
MODEL_DIR = ASSETS / "models" / "item"
ITEM_DEF_DIR = ASSETS / "items"
LANG_DIR = ASSETS / "lang"
NS = "astralweave"

ITEMS = {
    "astral_warhammer": {"en_us": "Starfall Warhammer", "zh_cn": "星陨战锤"},
    "starfall_staff": {"en_us": "Starfall Staff", "zh_cn": "星陨法杖"},
    "eclipse_scythe": {"en_us": "Eclipse Scythe", "zh_cn": "星蚀镰刀"},
}
ARMORY_KEY = "itemGroup.astralweave.armory"
ARMORY_NAMES = {"en_us": "Astral Armory", "zh_cn": "星织：星界军械"}


# --------------------------------------------------------------------------- #
# Minimal RGBA PNG writer                                                      #
# --------------------------------------------------------------------------- #
def rgba(hex_color: str, alpha: int = 255) -> tuple[int, int, int, int]:
    value = hex_color.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def canvas(size: int = 16) -> list[list[tuple[int, int, int, int]]]:
    return [[(0, 0, 0, 0) for _ in range(size)] for _ in range(size)]


def put(img, x: int, y: int, color) -> None:
    if 0 <= y < len(img) and 0 <= x < len(img[0]):
        img[y][x] = color


def write_png(path: Path, pixels: list[list[tuple[int, int, int, int]]]) -> None:
    height, width = len(pixels), len(pixels[0])
    raw = bytearray()
    for row in pixels:
        if len(row) != width:
            raise ValueError(f"ragged image row for {path}")
        raw.append(0)  # filter type: None
        for pixel in row:
            if len(pixel) != 4:
                raise ValueError(f"expected RGBA pixel in {path}")
            raw.extend(pixel)

    def chunk(kind: bytes, data: bytes) -> bytes:
        return (
            struct.pack(">I", len(data))
            + kind
            + data
            + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)
        )

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


PALETTE = {
    ".": (0, 0, 0, 0),
    "o": rgba("#101226"),  # shared dark outline
    "k": rgba("#232852"),  # dark hammer steel
    "m": rgba("#3e4d91"),  # hammer steel midtone
    "s": rgba("#7893d4"),  # hammer steel highlight
    "S": rgba("#d3e2ff"),  # astral white-blue
    "c": rgba("#4bd9ff"),  # star cyan
    "W": rgba("#f1fdff"),  # near-white starlight
    "p": rgba("#4a2a84"),  # scythe violet shadow
    "v": rgba("#8858f2"),  # scythe violet
    "l": rgba("#c7a6ff"),  # pale violet edge
    "d": rgba("#321f58"),  # deep eclipse violet
    "M": rgba("#ff72dd"),  # eclipse magenta glint
    "G": rgba("#ffe78f"),  # bright starlight gold
    "g": rgba("#e3b75a"),  # gold shading
    "n": rgba("#9c6b36"),  # dark antique gold
    "h": rgba("#2c2340"),  # dark shaft
    "H": rgba("#594576"),  # shaft midtone
    "t": rgba("#8d74b5"),  # violet grip wrap
}


def from_art(rows: list[str]) -> list[list[tuple[int, int, int, int]]]:
    if len(rows) != 16:
        raise ValueError(f"expected 16 rows, got {len(rows)}")
    out = canvas(16)
    for y, row in enumerate(rows):
        if len(row) != 16:
            raise ValueError(f"row {y} has length {len(row)}, expected 16: {row!r}")
        for x, char in enumerate(row):
            if char not in PALETTE:
                raise ValueError(f"unknown palette character {char!r} at {x},{y}")
            out[y][x] = PALETTE[char]
    return out


# --------------------------------------------------------------------------- #
# Pixel art                                                                    #
# --------------------------------------------------------------------------- #
def make_warhammer():
    """Heavy upright hammer: gold-bound astral steel with a cyan star core."""
    return from_art([
        "................",
        "....oooooooo....",
        "...oSSsmmsSSo...",
        "..oGSmsccsmSGo..",
        "..oGsmcWWcmsGo..",
        "..oGsmccccmsGo..",
        "...onkmmmmkno...",
        "....onhHHno.....",
        ".....ohHho......",
        ".....ohHho......",
        ".....otHto......",
        ".....ohHho......",
        ".....otHto......",
        ".....ohHho......",
        ".....ohhho......",
        "......ooo.......",
    ])


def make_staff():
    """Slender diagonal shaft of violet wood/gold cradling a cyan four-point star."""
    img = canvas(16)

    # Four-point falling-star crystal: 9 px tall, 9 px wide horizontal rays.
    star = [
        "....o....",
        "...oWo...",
        "...oWo...",
        "..oWcWo..",
        "oWccSccWo",
        "..oWcWo..",
        "...oWo...",
        "...oWo...",
        "....o....",
    ]
    for dy, row in enumerate(star):
        for dx, char in enumerate(row):
            if char != ".":
                put(img, 7 + dx, dy, PALETTE[char])

    # Gold cradle hugging the bottom of the star, then a diagonal wrapped shaft.
    cradle = {8: "n", 9: "g", 10: "G", 12: "G", 13: "g", 14: "n"}
    for x, char in cradle.items():
        put(img, x, 8, PALETTE[char])

    for y in range(9, 15):
        x = 19 - y  # diagonal from (10, 9) down-left to (5, 14)
        left, core, right = "o", "H", "o"
        if y == 9:
            left, core, right = "n", "G", "n"
        elif y == 12:
            left, core, right = "n", "G", "n"
        elif y == 13:
            core = "t"
        put(img, x - 1, y, PALETTE[left])
        put(img, x, y, PALETTE[core])
        put(img, x + 1, y, PALETTE[right])

    # Rounded bottom cap.
    for x in (4, 5, 6):
        put(img, x, 15, PALETTE["o"])
    return img


def make_scythe():
    """Long purple-wood haft with a violet/magenta crescent eclipse blade."""
    return from_art([
        ".....oooooo.....",
        "...oolMMllloo...",
        "..ovllvMpplldo..",
        ".ovlvp.....plo..",
        "omldo.......oGo.",
        "omo.........oHo.",
        "oo..........oHo.",
        "............oHo.",
        "............oHo.",
        "............oHo.",
        "............oHo.",
        "............oGo.",
        "............oto.",
        "............oHo.",
        "............oHo.",
        "............ooo.",
    ])


TEXTURES = {
    "astral_warhammer": make_warhammer,
    "starfall_staff": make_staff,
    "eclipse_scythe": make_scythe,
}


# --------------------------------------------------------------------------- #
# JSON assets                                                                  #
# --------------------------------------------------------------------------- #
def write_json(path: Path, obj) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def merge_lang(locale: str, additions: dict[str, str]) -> bool:
    """Merge only owned keys; never alter or drop another generator's entries."""
    path = LANG_DIR / f"{locale}.json"
    existing = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}
    if not isinstance(existing, dict):
        raise ValueError(f"{path} must contain a JSON object")
    before = dict(existing)
    changed = not path.exists()
    for key, value in additions.items():
        if existing.get(key) != value:
            existing[key] = value
            changed = True
    if changed:
        write_json(path, existing)
    reloaded = json.loads(path.read_text(encoding="utf-8"))
    for key, value in before.items():
        if key not in additions and reloaded.get(key) != value:
            raise AssertionError(f"lang merge damaged unrelated key {key!r} in {path}")
    for key, value in additions.items():
        if reloaded.get(key) != value:
            raise AssertionError(f"lang key {key!r} missing from {path}")
    return changed


def generate() -> list[Path]:
    outputs: list[Path] = []

    for item_id, maker in TEXTURES.items():
        pixels = maker()
        if len(pixels) != 16 or any(len(row) != 16 for row in pixels):
            raise ValueError(f"{item_id} texture is not 16x16")
        texture_path = TEXTURE_DIR / f"{item_id}.png"
        write_png(texture_path, pixels)
        outputs.append(texture_path)

        model = {
            "parent": "minecraft:item/handheld",
            "textures": {"layer0": f"{NS}:item/{item_id}"},
        }
        model_path = MODEL_DIR / f"{item_id}.json"
        write_json(model_path, model)
        outputs.append(model_path)

        definition = {"model": {"type": "minecraft:model", "model": f"{NS}:item/{item_id}"}}
        definition_path = ITEM_DEF_DIR / f"{item_id}.json"
        write_json(definition_path, definition)
        outputs.append(definition_path)

    for locale in ("en_us", "zh_cn"):
        additions = {ARMORY_KEY: ARMORY_NAMES[locale]}
        for item_id, names in ITEMS.items():
            additions[f"item.{NS}.{item_id}"] = names[locale]
        changed = merge_lang(locale, additions)
        print(f"lang {locale}: {'updated' if changed else 'already current'}")

    return outputs


if __name__ == "__main__":
    generated = generate()
    print(f"Generated {len(generated)} combat asset files, plus merged lang keys:")
    for path in generated:
        print(f"  {path.relative_to(ROOT)}")
