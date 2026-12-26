#!/usr/bin/env python3
"""Generate the 2.0.0 expedition content: textures, models, recipes and world data.

Run after generate_data.py; language entries are merged into the existing files.
Uses only the standard library and the PNG helpers in generate_assets.py.
"""
from __future__ import annotations

import json
import math
from pathlib import Path

import generate_assets as art

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "astralweave"
DATA = RES / "data" / "astralweave"
NS = "astralweave"


def write_json(path: Path, value) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def mix_half(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(4))


def make_celestial_tile():
    img = art.canvas(16, 16)
    dark, mid, light = art.rgba("#090a1d"), art.rgba("#191a38"), art.rgba("#30315c")
    gold, cyan = art.rgba("#f1cd71"), art.rgba("#74e9ff")
    for y in range(16):
        for x in range(16):
            n = ((x * 13 + y * 17 + x * y * 3) % 19) / 18
            c = mix_half(dark, mid, 0.32 + 0.45 * n)
            if x % 4 == 0 or y % 4 == 0:
                c = mix_half(mid, light, 0.35)
            if x % 4 == 1 or y % 4 == 1:
                c = mix_half(c, light, 0.35)
            if x in (0, 15) or y in (0, 15):
                c = art.rgba("#0a0a1c")
            art.put(img, x, y, c)
    for x, y, c in [(2, 2, gold), (3, 2, art.rgba("#fff2b3")), (6, 5, cyan),
                    (10, 3, cyan), (13, 6, gold), (7, 9, gold), (10, 10, art.rgba("#b998ff")),
                    (2, 13, cyan), (5, 12, art.rgba("#f1cd71")), (13, 13, cyan)]:
        art.put(img, x, y, c)
    return img


def make_astral_moss():
    img = art.canvas(16, 16)
    palette = [art.rgba(c) for c in ("#102b3a", "#16434e", "#1c5a63", "#26777c", "#3a9d99", "#72d7c4")]
    for y in range(16):
        for x in range(16):
            h = (x * 37 + y * 61 + x * y * 11 + (x ^ y) * 13) % 31
            idx = 0 if h < 4 else 1 if h < 10 else 2 if h < 17 else 3 if h < 23 else 4 if h < 28 else 5
            c = palette[idx]
            if x in (0, 15) or y in (0, 15):
                c = art.mix(c, palette[0], 0.45)
            art.put(img, x, y, c)
    for x, y in [(3, 3), (11, 2), (6, 8), (13, 10), (2, 13), (9, 14)]:
        art.put(img, x, y, art.rgba("#9cf7e4"))
    return img


def make_core_top(lit: bool):
    img = art.canvas(16, 16)
    edge = art.rgba("#0b0a1d")
    gold = art.rgba("#f4d06c") if lit else art.rgba("#b78f4f")
    bright = art.rgba("#fffbd2") if lit else art.rgba("#94494f")
    hot = art.rgba("#6ef4ff") if lit else art.rgba("#57446f")
    base_a, base_b = (("#1a1646", "#40338c") if lit else ("#151329", "#2c2547"))
    a, b = art.rgba(base_a), art.rgba(base_b)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            ax = max(abs(dx), abs(dy))
            if ax > 7.15:
                c = edge
            elif r >= 6.25:
                c = gold
            elif r >= 5.45:
                c = art.mix(edge, a, 0.55)
            else:
                c = art.mix(a, b, max(0.0, 1.0 - r / 5.5))
                if abs(dx) < 0.7 or abs(dy) < 0.7:
                    c = art.mix(c, hot, 0.72 if r < 4.8 else 0.35)
                if abs(dx) + abs(dy) < 1.64:
                    c = bright
            if ax <= 5.2 and abs(abs(dx) - 4.55) < 0.55 and abs(abs(dy) - 4.55) < 0.55:
                c = gold
            art.put(img, x, y, c)
    return img


def make_core_side(lit: bool):
    img = art.canvas(16, 16)
    edge = art.rgba("#0a091b")
    a, b = art.rgba("#1c1838" if lit else "#151329"), art.rgba("#392a6a" if lit else "#26213f")
    gold = art.rgba("#f1c95e") if lit else art.rgba("#aa8850")
    glow = art.rgba("#6df4ff") if lit else art.rgba("#6e5d9e")
    for y in range(16):
        for x in range(16):
            c = art.mix(a, b, max(0, 1 - y / 15) * 0.6 + ((x * 7 + y * 3) % 5) * 0.045)
            if x in (0, 15) or y in (0, 15):
                c = edge
            if x in (1, 14) and 1 < y < 14:
                c = gold if y % 4 else art.rgba("#fff0b5")
            if y in (4, 11) and 2 < x < 13:
                c = art.mix(c, glow, 0.5)
            d = abs(x - 7.5) + abs(y - 7.5)
            if d < 3.1:
                c = glow if d > 1.4 else (art.rgba("#fffbd2") if lit else art.rgba("#a98acb"))
            if y in (2, 13) and x in (2, 13):
                c = gold
            art.put(img, x, y, c)
    return img


def make_star_core():
    img = art.canvas(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r > 7.6:
                continue
            if r > 6.85:
                c = art.rgba("#15122c")
            elif r > 6.15:
                c = art.rgba("#f4d06c") if (x + y) % 3 else art.rgba("#fff2b3")
            elif r > 5.5:
                c = art.rgba("#523b84")
            else:
                c = art.mix(art.rgba("#423087"), art.rgba("#7be9ff"), max(0, 1 - r / 5.5))
                if abs(dx) + abs(dy) < 1.75 or (abs(dx) < 0.62 or abs(dy) < 0.62) and r < 5.1:
                    c = art.rgba("#fff8cb")
            art.put(img, x, y, c)
    return img


def make_celestial_blueprint():
    img = art.canvas(16, 16)
    paper, hi, grid = art.rgba("#15385d"), art.rgba("#23618a"), art.rgba("#3b93b5")
    cyan, gold, ink = art.rgba("#a8f4ff"), art.rgba("#f4d06c"), art.rgba("#0b2039")
    art.rect(img, 2, 2, 13, 13, paper)
    art.frame(img, 2, 2, 13, 13, ink)
    art.frame(img, 3, 3, 12, 12, hi)
    for i in range(5, 12, 2):
        for j in range(5, 12, 2):
            art.put(img, i, j, art.mix(grid, paper, 0.35))
    for x, y in [(5, 6), (6, 7), (7, 6), (8, 5), (9, 6), (9, 9), (10, 10), (10, 11)]:
        art.put(img, x, y, cyan)
    for x, y in [(7, 7), (8, 8), (7, 8), (8, 7)]:
        art.put(img, x, y, gold)
    art.rect(img, 1, 1, 14, 2, hi)
    art.rect(img, 1, 13, 14, 14, hi)
    for x in (1, 14):
        art.rect(img, x, 1, x, 2, gold)
        art.rect(img, x, 13, x, 14, gold)
    return img


def make_gate_key():
    img = art.canvas(16, 16)
    dark, gold, hi = art.rgba("#352b4e"), art.rgba("#e0b85a"), art.rgba("#fff0a8")
    cyan, white = art.rgba("#54d9f0"), art.rgba("#d9fbff")
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 3.8
            r = math.hypot(dx, dy)
            if 2.15 <= r <= 3.55:
                art.put(img, x, y, hi if dy < -0.8 else (gold if r < 3.15 else dark))
            if r < 1.15:
                art.put(img, x, y, white if r < 0.55 else cyan)
    for y in range(7, 15):
        art.put(img, 7, y, dark if y == 14 else hi if y < 12 else gold)
        art.put(img, 8, y, gold)
        if 8 <= y <= 12:
            art.put(img, 9, y, art.mix(gold, dark, 0.25))
    for x, y in [(9, 11), (10, 11), (11, 11), (9, 13), (10, 13), (11, 13), (12, 13)]:
        art.put(img, x, y, gold)
    art.put(img, 11, 12, hi)
    art.put(img, 8, 1, cyan)
    art.put(img, 7, 1, hi)
    return img


def block_model(model_id, texture, bottom=None, top=None):
    if bottom is not None:
        return {"parent": "minecraft:block/cube_bottom_top", "textures": {"side": f"{NS}:block/{texture}", "top": f"{NS}:block/{top}", "bottom": f"{NS}:block/{bottom}"}}
    return {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{texture}"}}


def item_def(model_id):
    return {"model": {"type": "minecraft:model", "model": f"{NS}:{model_id}"}}


LANG = {
    "en_us": {
        "block.astralweave.celestial_tile": "Celestial Matrix Tile",
        "block.astralweave.celestial_core": "Celestial Core",
        "block.astralweave.astral_moss_block": "Astral Moss Block",
        "item.astralweave.star_core": "Star Core",
        "item.astralweave.celestial_blueprint": "Celestial Matrix Blueprint",
        "item.astralweave.astral_gate_key": "Astral Gate Key",
        "itemGroup.astralweave.expedition": "Astral Weave: Expedition",
        "message.astralweave.celestial_core.incomplete": "The Celestial Matrix is incomplete: %s / %s tiles placed (%s missing).",
        "message.astralweave.celestial_core.cooldown": "The core is still gathering starlight. Wait a moment.",
        "message.astralweave.celestial_core.blessed": "The Celestial Core awakens and blesses you with starlight!",
        "message.astralweave.blueprint.guide": "Build a %s x %s Celestial Matrix on one level around the core, from corner offset %s to %s relative to the core. Use the blueprint on the Celestial Core for a site report. Required tiles: %s.",
        "message.astralweave.blueprint.guide_tip": "The Celestial Core is the master block. Tiles must fill the square around it, on its own Y level.",
        "message.astralweave.blueprint.no_core": "No Celestial Core was found nearby. Place the core first, then use the blueprint on it.",
        "message.astralweave.blueprint.header": "Celestial Matrix inspection: %s / %s tiles (%s%%)",
        "message.astralweave.blueprint.bounds": "Region: X %s..%s, Z %s..%s, Y=%s. The core is at the center.",
        "message.astralweave.blueprint.complete": "The Celestial Matrix is complete. Use the core to receive its blessing.",
        "message.astralweave.blueprint.missing_title": "Missing %s of %s tiles. Showing the first sites:",
        "message.astralweave.blueprint.missing_at": "  Missing Celestial Matrix Tile at (%s, %s, %s)",
        "message.astralweave.blueprint.more": "  ...and %s more missing tiles.",
        "message.astralweave.gate_key.cooldown": "The gate key is still resonating. Wait a moment.",
        "message.astralweave.gate_key.no_dimension": "The Astral Realm is unreachable in this world.",
        "message.astralweave.gate_key.entered": "The Astral Gate opens. Welcome to the Astral Realm at (%s, %s, %s).",
        "message.astralweave.gate_key.returned": "The Astral Gate carries you home to (%s, %s, %s).",
        "message.astralweave.gate_key.blocked": "The Astral Gate could not complete the journey. You have not been charged.",
        "entity.astralweave.astral_wraith": "Astral Wraith",
        "item.astralweave.astral_wraith_spawn_egg": "Astral Wraith Spawn Egg",
        "entity.astralweave.star_crystal_golem": "Star Crystal Golem",
        "item.astralweave.star_crystal_golem_spawn_egg": "Star Crystal Golem Spawn Egg",
    },
    "zh_cn": {
        "block.astralweave.celestial_tile": "星穹矩阵基座",
        "block.astralweave.celestial_core": "星穹主核",
        "block.astralweave.astral_moss_block": "星苔块",
        "item.astralweave.star_core": "星之核",
        "item.astralweave.celestial_blueprint": "星穹矩阵蓝图",
        "item.astralweave.astral_gate_key": "星界之门钥",
        "itemGroup.astralweave.expedition": "星织：远征",
        "message.astralweave.celestial_core.incomplete": "星穹矩阵尚未完成：已放置 %s / %s 块基座（缺少 %s 块）。",
        "message.astralweave.celestial_core.cooldown": "主核仍在凝聚星辉，请稍候。",
        "message.astralweave.celestial_core.blessed": "星穹主核苏醒，星辉的祝福降临于你！",
        "message.astralweave.blueprint.guide": "以主核为中心，在同一层建造 %s×%s 的星穹矩阵：从相对主核的 %s 到 %s 格；手持蓝图对主核使用可查看缺块。所需基座：%s 块。",
        "message.astralweave.blueprint.guide_tip": "星穹主核是主方块；所有基座必须铺满主核所在高度的整个方形区域。",
        "message.astralweave.blueprint.no_core": "附近没有星穹主核。请先放置主方块，再手持蓝图对其使用。",
        "message.astralweave.blueprint.header": "星穹矩阵检测：已放置 %s / %s 块基座（%s%%）",
        "message.astralweave.blueprint.bounds": "施工范围：X %s..%s，Z %s..%s，Y=%s；主核位于正中央。",
        "message.astralweave.blueprint.complete": "星穹矩阵已经完整！右键主核即可接受星辉祝福。",
        "message.astralweave.blueprint.missing_title": "还缺少 %s 块（共 %s 块）。前几处待补位置：",
        "message.astralweave.blueprint.missing_at": "  在 (%s, %s, %s) 缺少星穹矩阵基座",
        "message.astralweave.blueprint.more": "  ……另有 %s 处缺少基座。",
        "message.astralweave.gate_key.cooldown": "星界之门钥仍在共鸣，请稍候。",
        "message.astralweave.gate_key.no_dimension": "当前世界无法抵达星界位面。",
        "message.astralweave.gate_key.entered": "星界之门开启。欢迎抵达星界位面 (%s, %s, %s)。",
        "message.astralweave.gate_key.returned": "星界之门将你送回 (%s, %s, %s)。",
        "message.astralweave.gate_key.blocked": "星界之门未能完成传送，本次没有进入冷却。",
        "entity.astralweave.astral_wraith": "星蚀游魂",
        "item.astralweave.astral_wraith_spawn_egg": "星蚀游魂刷怪蛋",
        "entity.astralweave.star_crystal_golem": "星晶魔像",
        "item.astralweave.star_crystal_golem_spawn_egg": "星晶魔像刷怪蛋",
    },
}


def merge_tags(path: Path, values: list[str]):
    data = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {"values": []}
    old = data.setdefault("values", [])
    for value in values:
        if value not in old:
            old.append(value)
    write_json(path, data)


def tree_feature(log="astralweave:starwood_log", leaves="astralweave:starwood_leaves"):
    return {
        "type": "minecraft:tree",
        "config": {
            "trunk_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": log, "Properties": {"axis": "y"}}},
            "trunk_placer": {"type": "minecraft:straight_trunk_placer", "base_height": 5, "height_rand_a": 2, "height_rand_b": 1},
            "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": leaves, "Properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}}},
            "foliage_placer": {"type": "minecraft:blob_foliage_placer", "height": 3, "offset": 1, "radius": 2},
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1},
            "decorators": [],
            "ignore_vines": True,
        },
    }


def make_worldgen():
    write_json(DATA / "dimension_type" / "astral_realm.json", {
        "ambient_light": 0.25,
        "attributes": {
            "minecraft:audio/ambient_sounds": {"mood": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 6000}},
            "minecraft:audio/background_music": {"default": {"max_delay": 24000, "min_delay": 6000, "replace_current_music": False, "sound": "minecraft:music.end"}},
            "minecraft:gameplay/bed_rule": {"can_set_spawn": "never", "can_sleep": "never", "explodes": False},
            "minecraft:gameplay/respawn_anchor_works": False,
            "minecraft:visual/ambient_light_color": "#837fba",
            "minecraft:visual/fog_color": "#211848",
            "minecraft:visual/sky_color": "#100b2e",
            "minecraft:visual/sky_light_color": "#b9a4ff",
            "minecraft:visual/sky_light_factor": 0.25,
        },
        "coordinate_scale": 1.0,
        "default_clock": "minecraft:the_end",
        "has_ceiling": False,
        "has_ender_dragon_fight": False,
        "has_fixed_time": True,
        "has_skylight": True,
        "height": 256,
        "infiniburn": "#minecraft:infiniburn_end",
        "logical_height": 256,
        "min_y": 0,
        "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": 15,
        "skybox": "end",
        "timelines": "#minecraft:in_end",
    })
    write_json(DATA / "dimension" / "astral_realm.json", {
        "type": "astralweave:astral_realm",
        "generator": {
            "type": "minecraft:noise",
            "biome_source": {"type": "minecraft:checkerboard", "biomes": ["astralweave:astral_grove", "astralweave:starlight_meadow"], "scale": 4},
            "settings": "astralweave:astral_realm",
        },
    })
    moss = {"Name": "astralweave:astral_moss_block"}
    density = {"type": "minecraft:squeeze", "argument": {"type": "minecraft:mul", "argument1": 0.64, "argument2": {"type": "minecraft:interpolated", "argument": {"type": "minecraft:blend_density", "argument": {"type": "minecraft:add", "argument1": -0.234375, "argument2": {"type": "minecraft:mul", "argument1": {"type": "minecraft:y_clamped_gradient", "from_value": 0.0, "from_y": 4, "to_value": 1.0, "to_y": 32}, "argument2": {"type": "minecraft:add", "argument1": 0.234375, "argument2": {"type": "minecraft:add", "argument1": -23.4375, "argument2": {"type": "minecraft:mul", "argument1": {"type": "minecraft:y_clamped_gradient", "from_value": 1.0, "from_y": 56, "to_value": 0.0, "to_y": 312}, "argument2": {"type": "minecraft:add", "argument1": 23.4375, "argument2": "minecraft:end/sloped_cheese"}}}}}}}}}}
    write_json(DATA / "worldgen" / "noise_settings" / "astral_realm.json", {
        "aquifers_enabled": False, "default_block": moss, "default_fluid": {"Name": "minecraft:air"},
        "disable_mob_generation": True, "legacy_random_source": True,
        "noise": {"height": 128, "min_y": 0, "size_horizontal": 2, "size_vertical": 1},
        "noise_router": {"barrier": 0.0, "continents": 0.0, "depth": 0.0, "erosion": {"type": "minecraft:cache_2d", "argument": {"type": "minecraft:end_islands"}}, "final_density": density, "fluid_level_floodedness": 0.0, "fluid_level_spread": 0.0, "lava": 0.0, "preliminary_surface_level": 0.0, "ridges": 0.0, "temperature": 0.0, "vegetation": 0.0, "vein_gap": 0.0, "vein_ridged": 0.0, "vein_toggle": 0.0},
        "ore_veins_enabled": False, "sea_level": 0, "spawn_target": [],
        "surface_rule": {"type": "minecraft:block", "result_state": moss},
    })
    write_json(DATA / "worldgen" / "configured_feature" / "astral_realm_tree.json", tree_feature())
    def placed(name, count, extra):
        write_json(DATA / "worldgen" / "placed_feature" / f"{name}.json", {"feature": "astralweave:astral_realm_tree", "placement": [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, *extra, {"type": "minecraft:biome"}]})
    placed("astral_realm_trees_grove", 8, [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_block_tag", "tag": "minecraft:dirt"}}])
    placed("astral_realm_trees_meadow", 2, [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_block_tag", "tag": "minecraft:dirt"}}])
    def biome(temp, down, sky, fog, water, trees, extras, spawners):
        features = [[] for _ in range(11)]
        features[9] = [f"astralweave:{trees}", *extras]
        return {
            "has_precipitation": False, "temperature": temp, "downfall": down, "spawn_costs": {},
            "effects": {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": "#14335f", "grass_color": "#3cae99", "foliage_color": "#735bd1"},
            "carvers": [], "features": features, "spawners": spawners,
        }
    grove_monsters = [
        {"type": "astralweave:astral_wraith", "weight": 70, "minCount": 1, "maxCount": 2},
        {"type": "astralweave:star_crystal_golem", "weight": 8, "minCount": 1, "maxCount": 1},
        {"type": "minecraft:phantom", "weight": 12, "minCount": 1, "maxCount": 2},
    ]
    write_json(DATA / "worldgen" / "biome" / "astral_grove.json", biome(0.65, 0.1, "#151036", "#24194b", "#49b8d2", "astral_realm_trees_grove", ["minecraft:patch_tall_grass_2"], {"monster": grove_monsters}))
    write_json(DATA / "worldgen" / "biome" / "starlight_meadow.json", biome(0.8, 0.05, "#231b4e", "#30235d", "#59d2c9", "astral_realm_trees_meadow", ["minecraft:flower_plains", "minecraft:patch_tall_grass_2"], {"monster": grove_monsters}))


def main():
    art.write_png(ASSETS / "textures" / "block" / "celestial_tile.png", make_celestial_tile())
    art.write_png(ASSETS / "textures" / "block" / "astral_moss_block.png", make_astral_moss())
    for lit in (False, True):
        suffix = "_lit" if lit else ""
        art.write_png(ASSETS / "textures" / "block" / f"celestial_core_top{suffix}.png", make_core_top(lit))
        art.write_png(ASSETS / "textures" / "block" / f"celestial_core_side{suffix}.png", make_core_side(lit))
    for name, fn in (("star_core", make_star_core), ("celestial_blueprint", make_celestial_blueprint), ("astral_gate_key", make_gate_key)):
        art.write_png(ASSETS / "textures" / "item" / f"{name}.png", fn())
        write_json(ASSETS / "models" / "item" / f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}"}})
        write_json(ASSETS / "items" / f"{name}.json", item_def(f"item/{name}"))
    for name in ("celestial_tile", "astral_moss_block"):
        write_json(ASSETS / "models" / "block" / f"{name}.json", block_model(name, name))
        write_json(ASSETS / "blockstates" / f"{name}.json", {"variants": {"": {"model": f"{NS}:block/{name}"}}})
        write_json(ASSETS / "items" / f"{name}.json", item_def(f"block/{name}"))
    write_json(ASSETS / "models" / "block" / "celestial_core.json", block_model("celestial_core", "celestial_core_side", "celestial_core_top", "celestial_core_top"))
    write_json(ASSETS / "models" / "block" / "celestial_core_active.json", block_model("celestial_core_active", "celestial_core_side_lit", "celestial_core_top_lit", "celestial_core_top_lit"))
    write_json(ASSETS / "blockstates" / "celestial_core.json", {"variants": {"lit=false": {"model": f"{NS}:block/celestial_core"}, "lit=true": {"model": f"{NS}:block/celestial_core_active"}}})
    write_json(ASSETS / "items" / "celestial_core.json", item_def("block/celestial_core"))
    for locale, entries in LANG.items():
        path = ASSETS / "lang" / f"{locale}.json"
        data = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}
        data.update(entries)
        write_json(path, data)
    pickaxe = RES / "data" / "minecraft" / "tags" / "block" / "mineable" / "pickaxe.json"
    iron = RES / "data" / "minecraft" / "tags" / "block" / "needs_iron_tool.json"
    dirt = RES / "data" / "minecraft" / "tags" / "block" / "dirt.json"
    merge_tags(pickaxe, ["astralweave:celestial_tile", "astralweave:celestial_core"])
    merge_tags(iron, ["astralweave:celestial_tile", "astralweave:celestial_core"])
    merge_tags(dirt, ["astralweave:astral_moss_block"])
    merge_tags(DATA / "tags" / "block" / "star_anchors.json", ["astralweave:celestial_core"])
    recipe = DATA / "recipe"
    def shaped(name, pattern, key, result, count=1):
        write_json(recipe / f"{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": key, "pattern": pattern, "result": {"id": result, "count": count}})
    def shapeless(name, ingredients, result, count=1):
        write_json(recipe / f"{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ingredients, "result": {"id": result, "count": count}})
    shapeless("star_core", ["astralweave:astral_ingot", "astralweave:astral_ingot", "astralweave:astral_ingot", "minecraft:diamond", "minecraft:amethyst_block", "minecraft:glowstone_dust"], "astralweave:star_core")
    shapeless("celestial_tile", ["minecraft:stone", "minecraft:stone", "minecraft:stone", "minecraft:stone", "minecraft:amethyst_shard"], "astralweave:celestial_tile", 8)
    shaped("celestial_core_recipe", [" T ", "TKT", " T "], {"T": "astralweave:celestial_tile", "K": "astralweave:star_core"}, "astralweave:celestial_core")
    shapeless("celestial_blueprint", ["minecraft:paper", "minecraft:paper", "minecraft:paper", "minecraft:amethyst_shard", "minecraft:amethyst_shard", "minecraft:glowstone_dust"], "astralweave:celestial_blueprint")
    shapeless("astral_gate_key", ["astralweave:star_core", "minecraft:diamond", "minecraft:diamond", "minecraft:amethyst_block", "astralweave:astral_ingot", "astralweave:astral_ingot"], "astralweave:astral_gate_key")
    shaped("astral_warhammer", ["AIA", "ASA", " S "], {"A": "astralweave:astral_ingot", "I": "astralweave:star_core", "S": "minecraft:stick"}, "astralweave:astral_warhammer")
    shaped("starfall_staff", ["  C", " A ", " S "], {"C": "astralweave:star_core", "A": "astralweave:astral_ingot", "S": "minecraft:stick"}, "astralweave:starfall_staff")
    shaped("eclipse_scythe", ["AI ", "  A", " S "], {"A": "astralweave:astral_ingot", "I": "astralweave:star_core", "S": "minecraft:stick"}, "astralweave:eclipse_scythe")
    write_json(recipe / "condensing_star_core.json", {"type": "astralweave:astral_condensing", "ingredient_a": "astralweave:astral_ingot", "count_a": 2, "ingredient_b": "minecraft:amethyst_block", "count_b": 1, "result": {"id": "astralweave:star_core", "count": 1}, "time": 220, "starlight": 200})
    make_worldgen()
    print("Generated expedition textures, models, blockstates, item definitions, recipes and worldgen; merged lang and tags.")


if __name__ == "__main__":
    main()
