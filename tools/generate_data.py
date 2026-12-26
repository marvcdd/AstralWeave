#!/usr/bin/env python3
"""Writes the JSON resources of Astral Weave (models, recipes, loot, worldgen, lang)."""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src" / "main" / "resources"
ASSET = RES / "assets" / "astralweave"
DATA = RES / "data"
NS = "astralweave"
MODEL_ITEMS = [
    "astral_fragment", "astral_ingot", "astral_pickaxe", "astral_sword", "star_compass", "astral_elixir",
]
BLOCKS = ["astral_ore", "deepslate_astral_ore", "astral_ingot_block", "astral_condenser"]


def dump(base: Path, rel: str, obj) -> None:
    path = base / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


# --------------------------------------------------------------------------- #
# Blockstates and models                                                       #
# --------------------------------------------------------------------------- #
for block in ["astral_ore", "deepslate_astral_ore", "astral_ingot_block"]:
    dump(ASSET, f"blockstates/{block}.json", {"variants": {"": {"model": f"{NS}:block/{block}"}}})
    dump(ASSET, f"models/block/{block}.json", {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": f"{NS}:block/{block}"},
    })

condenser_variants = {}
for facing, y in [("north", 0), ("east", 90), ("south", 180), ("west", 270)]:
    for lit, model in [("false", "astral_condenser"), ("true", "astral_condenser_on")]:
        condenser_variants[f"facing={facing},lit={lit}"] = {"model": f"{NS}:block/{model}", "y": y}
dump(ASSET, "blockstates/astral_condenser.json", {"variants": condenser_variants})

for model, front_tex in [("astral_condenser", "astral_condenser_front"), ("astral_condenser_on", "astral_condenser_front_on")]:
    dump(ASSET, f"models/block/{model}.json", {
        "parent": "minecraft:block/block",
        "textures": {
            "particle": f"{NS}:block/astral_condenser_side",
            "front": f"{NS}:block/{front_tex}",
            "side": f"{NS}:block/astral_condenser_side",
            "top": f"{NS}:block/astral_condenser_top",
            "bottom": f"{NS}:block/astral_condenser_bottom",
        },
        "elements": [{
            "from": [0, 0, 0],
            "to": [16, 16, 16],
            "faces": {
                "down": {"texture": "#bottom", "cullface": "down", "uv": [0, 0, 16, 16]},
                "up": {"texture": "#top", "cullface": "up", "uv": [0, 0, 16, 16]},
                "north": {"texture": "#front", "cullface": "north", "uv": [0, 0, 16, 16]},
                "south": {"texture": "#side", "cullface": "south", "uv": [0, 0, 16, 16]},
                "west": {"texture": "#side", "cullface": "west", "uv": [0, 0, 16, 16]},
                "east": {"texture": "#side", "cullface": "east", "uv": [0, 0, 16, 16]},
            },
        }],
    })

for item in MODEL_ITEMS:
    dump(ASSET, f"models/item/{item}.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"{NS}:item/{item}"},
    })
for block in BLOCKS:
    dump(ASSET, f"models/item/{block}.json", {"parent": f"{NS}:block/{block}"})

# Modern client item definitions.  Since Minecraft 1.21.4 an entry in
# assets/<namespace>/items/<item>.json is required in addition to the
# traditional models/item JSON; without it the whole stack renders as the
# purple/black missing model.
for item in MODEL_ITEMS:
    dump(ASSET, f"items/{item}.json", {
        "model": {"type": "minecraft:model", "model": f"{NS}:item/{item}"},
    })
for block in BLOCKS:
    dump(ASSET, f"items/{block}.json", {
        "model": {"type": "minecraft:model", "model": f"{NS}:block/{block}"},
    })

# --------------------------------------------------------------------------- #
# Languages                                                                    #
# --------------------------------------------------------------------------- #
EN = {
    "itemGroup.astralweave": "Astral Weave",
    "block.astralweave.astral_ore": "Astral Ore",
    "block.astralweave.deepslate_astral_ore": "Deepslate Astral Ore",
    "block.astralweave.astral_ingot_block": "Block of Astral Ingot",
    "block.astralweave.astral_condenser": "Astral Condenser",
    "item.astralweave.astral_fragment": "Astral Fragment",
    "item.astralweave.astral_ingot": "Astral Ingot",
    "item.astralweave.astral_pickaxe": "Astral Pickaxe",
    "item.astralweave.astral_sword": "Starstep Sword",
    "item.astralweave.star_compass": "Star Chart Compass",
    "item.astralweave.astral_elixir": "Astral Elixir",
    "container.astralweave.astral_condenser": "Astral Condenser",
    "test_instance.astralweave.astral": "Astral Weave integration test",
    "message.astralweave.star_compass.locked": "Star Chart Compass locked on (%s, %s, %s) — %s blocks away.",
    "message.astralweave.star_compass.not_found": "No star anchor within %s blocks.",
    "message.astralweave.star_compass.cleared": "Star Chart Compass lock cleared.",
    "advancements.astralweave.root.title": "Astral Weave",
    "advancements.astralweave.root.description": "Mine a glittering fragment of fallen starlight.",
    "advancements.astralweave.astral_ingot.title": "Woven Starlight",
    "advancements.astralweave.astral_ingot.description": "Use the Astral Condenser to weave an Astral Ingot from fragments and amethyst.",
    "advancements.astralweave.star_compass.title": "Charting the Heavens",
    "advancements.astralweave.star_compass.description": "Craft a Star Chart Compass that points to nearby star anchors.",
    "advancements.astralweave.star_tools.title": "A Blade Trailing Stars",
    "advancements.astralweave.star_tools.description": "Forge an Astral Pickaxe or the Starstep Sword.",
}
ZH = {
    "itemGroup.astralweave": "星织",
    "block.astralweave.astral_ore": "星辉矿石",
    "block.astralweave.deepslate_astral_ore": "深层星辉矿石",
    "block.astralweave.astral_ingot_block": "星辉锭块",
    "block.astralweave.astral_condenser": "星辉凝织机",
    "item.astralweave.astral_fragment": "星辉碎片",
    "item.astralweave.astral_ingot": "星辉锭",
    "item.astralweave.astral_pickaxe": "星辉镐",
    "item.astralweave.astral_sword": "星步之刃",
    "item.astralweave.star_compass": "星图罗盘",
    "item.astralweave.astral_elixir": "星辉灵药",
    "container.astralweave.astral_condenser": "星辉凝织机",
    "test_instance.astralweave.astral": "星织集成测试",
    "message.astralweave.star_compass.locked": "星图罗盘已锁定 (%s, %s, %s)，距离 %s 格。",
    "message.astralweave.star_compass.not_found": "%s 格内没有可锁定的星标方块。",
    "message.astralweave.star_compass.cleared": "星图罗盘已解除锁定。",
    "advancements.astralweave.root.title": "星织",
    "advancements.astralweave.root.description": "采掘一块坠自星海的闪亮碎片。",
    "advancements.astralweave.astral_ingot.title": "织星成锭",
    "advancements.astralweave.astral_ingot.description": "用星辉凝织机将星辉碎片与紫水晶凝织成星辉锭。",
    "advancements.astralweave.star_compass.title": "绘制星图",
    "advancements.astralweave.star_compass.description": "合成一只能指向附近星标方块的星图罗盘。",
    "advancements.astralweave.star_tools.title": "刃尾拖曳星光",
    "advancements.astralweave.star_tools.description": "锻造星辉镐或星步之刃。",
}
dump(ASSET, "lang/en_us.json", EN)
dump(ASSET, "lang/zh_cn.json", ZH)

# --------------------------------------------------------------------------- #
# Tags                                                                         #
# --------------------------------------------------------------------------- #
dump(DATA, f"{NS}/tags/block/star_anchors.json", {
    "replace": False,
    "values": [
        f"{NS}:astral_condenser",
        "minecraft:lodestone",
        "minecraft:lightning_rod",
        "minecraft:beacon",
    ],
})
dump(DATA, f"{NS}/tags/item/astral_repair_materials.json", {
    "replace": False,
    "values": [f"{NS}:astral_ingot"],
})
dump(DATA, "minecraft/tags/block/mineable/pickaxe.json", {
    "replace": False,
    "values": [f"{NS}:{b}" for b in BLOCKS],
})
dump(DATA, "minecraft/tags/block/needs_iron_tool.json", {
    "replace": False,
    "values": [f"{NS}:{b}" for b in BLOCKS],
})
dump(DATA, "minecraft/tags/block/beacon_base_blocks.json", {
    "replace": False,
    "values": [f"{NS}:astral_ingot_block"],
})
dump(DATA, "minecraft/tags/item/pickaxes.json", {
    "replace": False,
    "values": [f"{NS}:astral_pickaxe"],
})
dump(DATA, "minecraft/tags/item/swords.json", {
    "replace": False,
    "values": [f"{NS}:astral_sword"],
})

# --------------------------------------------------------------------------- #
# Loot tables                                                                  #
# --------------------------------------------------------------------------- #
def ore_loot(block: str) -> dict:
    return {
        "type": "minecraft:block",
        "pools": [{
            "bonus_rolls": 0.0,
            "entries": [{
                "type": "minecraft:alternatives",
                "children": [
                    {
                        "type": "minecraft:item",
                        "conditions": [{
                            "condition": "minecraft:match_tool",
                            "predicate": {
                                "predicates": {
                                    "minecraft:enchantments": [{
                                        "enchantments": "minecraft:silk_touch",
                                        "levels": {"min": 1},
                                    }],
                                },
                            },
                        }],
                        "name": f"{NS}:{block}",
                    },
                    {
                        "type": "minecraft:item",
                        "functions": [
                            {"enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops", "function": "minecraft:apply_bonus"},
                            {"function": "minecraft:explosion_decay"},
                        ],
                        "name": f"{NS}:astral_fragment",
                    },
                ],
            }],
            "rolls": 1.0,
        }],
        "random_sequence": f"{NS}:blocks/{block}",
    }


def self_loot(block: str) -> dict:
    return {
        "type": "minecraft:block",
        "pools": [{
            "bonus_rolls": 0.0,
            "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": f"{NS}:{block}"}],
            "rolls": 1.0,
        }],
        "random_sequence": f"{NS}:blocks/{block}",
    }


for block in ["astral_ore", "deepslate_astral_ore"]:
    dump(DATA, f"{NS}/loot_table/blocks/{block}.json", ore_loot(block))
for block in ["astral_ingot_block", "astral_condenser"]:
    dump(DATA, f"{NS}/loot_table/blocks/{block}.json", self_loot(block))

# --------------------------------------------------------------------------- #
# Recipes                                                                      #
# --------------------------------------------------------------------------- #
def shaped(name: str, category: str, pattern: list[str], key: dict, result: str, count: int = 1) -> None:
    dump(DATA, f"{NS}/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped",
        "category": category,
        "key": key,
        "pattern": pattern,
        "result": {"count": count, "id": result},
    })


def shapeless(name: str, category: str, ingredients: list[str], result: str, count: int = 1) -> None:
    dump(DATA, f"{NS}/recipe/{name}.json", {
        "type": "minecraft:crafting_shapeless",
        "category": category,
        "ingredients": ingredients,
        "result": {"count": count, "id": result},
    })


shaped("astral_ingot_block", "building", ["###", "###", "###"], {"#": f"{NS}:astral_ingot"}, f"{NS}:astral_ingot_block")
shapeless("astral_ingot_from_block", "misc", [f"{NS}:astral_ingot_block"], f"{NS}:astral_ingot", 9)
shaped("astral_condenser", "redstone", ["IAI", "RFR", "AIA"], {
    "I": "minecraft:iron_ingot", "A": "minecraft:amethyst_shard",
    "R": "minecraft:redstone_block", "F": "minecraft:blast_furnace",
}, f"{NS}:astral_condenser")
shaped("star_compass", "equipment", [" A ", "ACA", " F "], {
    "A": "minecraft:amethyst_shard", "C": "minecraft:compass", "F": f"{NS}:astral_fragment",
}, f"{NS}:star_compass")
shaped("astral_pickaxe", "equipment", ["III", " S ", " S "], {
    "I": f"{NS}:astral_ingot", "S": "minecraft:stick",
}, f"{NS}:astral_pickaxe")
shaped("astral_sword", "equipment", ["I", "I", "S"], {
    "I": f"{NS}:astral_ingot", "S": "minecraft:stick",
}, f"{NS}:astral_sword")


def condensing(name: str, ingredient_a, count_a: int, ingredient_b, count_b: int,
               result: str, count: int, time: int, starlight: int) -> None:
    dump(DATA, f"{NS}/recipe/{name}.json", {
        "type": f"{NS}:astral_condensing",
        "ingredient_a": ingredient_a,
        "count_a": count_a,
        "ingredient_b": ingredient_b,
        "count_b": count_b,
        "result": {"id": result, "count": count},
        "time": time,
        "starlight": starlight,
    })


condensing("condensing_astral_ingot", f"{NS}:astral_fragment", 2, "minecraft:amethyst_shard", 1,
           f"{NS}:astral_ingot", 1, 160, 120)
condensing("condensing_astral_elixir", ["minecraft:glowstone_dust", "minecraft:amethyst_shard"], 2,
           "minecraft:amethyst_shard", 2, f"{NS}:astral_elixir", 1, 200, 160)
condensing("condensing_astral_pickaxe", f"{NS}:astral_ingot", 3, "minecraft:diamond", 1,
           f"{NS}:astral_pickaxe", 1, 240, 240)
condensing("condensing_astral_sword", f"{NS}:astral_ingot", 2, "minecraft:amethyst_block", 1,
           f"{NS}:astral_sword", 1, 220, 200)


def cooking(kind: str, name: str, ingredient: str, result: str, cookingtime: int, experience: float) -> None:
    dump(DATA, f"{NS}/recipe/{name}.json", {
        "type": f"minecraft:{kind}",
        "category": "misc",
        "cookingtime": cookingtime,
        "experience": experience,
        "ingredient": ingredient,
        "result": {"id": result, "count": 1},
    })


for kind, prefix, cookingtime, experience in [
    ("smelting", "smelting", 200, 0.7),
    ("blasting", "blasting", 100, 0.7),
]:
    for source, ore in [("astral_ore", "astral_ore"), ("deepslate_astral_ore", "deepslate_astral_ore")]:
        cooking(kind, f"{prefix}_{source}", f"{NS}:{ore}", f"{NS}:astral_fragment", cookingtime, experience)

# --------------------------------------------------------------------------- #
# World generation                                                             #
# --------------------------------------------------------------------------- #
dump(DATA, f"{NS}/worldgen/configured_feature/astral_ore.json", {
    "type": "minecraft:ore",
    "config": {
        "discard_chance_on_air_exposure": 0.1,
        "size": 6,
        "targets": [
            {
                "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"},
                "state": {"Name": f"{NS}:astral_ore"},
            },
            {
                "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"},
                "state": {"Name": f"{NS}:deepslate_astral_ore"},
            },
        ],
    },
})
dump(DATA, f"{NS}/worldgen/placed_feature/astral_ore.json", {
    "feature": f"{NS}:astral_ore",
    "placement": [
        {"type": "minecraft:count", "count": 5},
        {"type": "minecraft:in_square"},
        {
            "type": "minecraft:height_range",
            "height": {
                "type": "minecraft:uniform",
                "min_inclusive": {"absolute": -48},
                "max_inclusive": {"absolute": 64},
            },
        },
        {"type": "minecraft:biome"},
    ],
})
dump(DATA, f"{NS}/neoforge/biome_modifier/add_astral_ore.json", {
    "type": "neoforge:add_features",
    "biomes": "#minecraft:is_overworld",
    "features": f"{NS}:astral_ore",
    "step": "underground_ores",
})

# --------------------------------------------------------------------------- #
# Advancements                                                                 #
# --------------------------------------------------------------------------- #
dump(DATA, f"{NS}/advancement/root.json", {
    "display": {
        "icon": {"id": f"{NS}:astral_fragment"},
        "title": {"translate": "advancements.astralweave.root.title"},
        "description": {"translate": "advancements.astralweave.root.description"},
        "background": "minecraft:gui/advancements/backgrounds/stone",
        "frame": "task",
        "show_toast": True,
        "announce_to_chat": True,
    },
    "criteria": {
        "has_fragment": {
            "trigger": "minecraft:inventory_changed",
            "conditions": {"items": [{"items": f"{NS}:astral_fragment"}]},
        },
    },
    "requirements": [["has_fragment"]],
    "sends_telemetry_event": True,
})


def child_advancement(name: str, icon: str, title: str, description: str, criteria: dict, requirements: list) -> None:
    dump(DATA, f"{NS}/advancement/{name}.json", {
        "parent": f"{NS}:root",
        "display": {
            "icon": {"id": icon},
            "title": {"translate": title},
            "description": {"translate": description},
            "frame": "task",
            "show_toast": True,
            "announce_to_chat": True,
        },
        "criteria": criteria,
        "requirements": requirements,
        "sends_telemetry_event": True,
    })


child_advancement("astral_ingot", f"{NS}:astral_ingot",
                  "advancements.astralweave.astral_ingot.title", "advancements.astralweave.astral_ingot.description",
                  {"has_ingot": {"trigger": "minecraft:inventory_changed",
                                 "conditions": {"items": [{"items": f"{NS}:astral_ingot"}]}}},
                  [["has_ingot"]])
child_advancement("star_compass", f"{NS}:star_compass",
                  "advancements.astralweave.star_compass.title", "advancements.astralweave.star_compass.description",
                  {"has_compass": {"trigger": "minecraft:inventory_changed",
                                   "conditions": {"items": [{"items": f"{NS}:star_compass"}]}}},
                  [["has_compass"]])
child_advancement("star_tools", f"{NS}:astral_sword",
                  "advancements.astralweave.star_tools.title", "advancements.astralweave.star_tools.description",
                  {
                      "has_pickaxe": {"trigger": "minecraft:inventory_changed",
                                      "conditions": {"items": [{"items": f"{NS}:astral_pickaxe"}]}},
                      "has_sword": {"trigger": "minecraft:inventory_changed",
                                    "conditions": {"items": [{"items": f"{NS}:astral_sword"}]}},
                  },
                  [["has_pickaxe", "has_sword"]])


if __name__ == "__main__":
    count = sum(1 for _ in RES.rglob("*.json"))
    print(f"Generated JSON resources under {RES}; total JSON files: {count}")
