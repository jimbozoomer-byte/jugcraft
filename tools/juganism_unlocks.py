"""Vanilla recipe-book discoveries for a new JUGANISM workshop.

The normal material generator calls generate(). Run this file with --check to
compare the committed advancements with the recipe data, or --write to update
only these files while working on this path.
"""
import argparse
import json
from pathlib import Path

# Keep discoveries small and tied to Jugcraft materials. Basic circuits and
# alloys are machine jobs, so they unlock recipes rather than being rewards.
DISCOVERIES = {
    "raw_osmium": ("processing/osmium/ingot/from_raw_smelting", "processing/osmium/ingot/from_raw_blasting"),
    "osmium_ore": ("processing/osmium/ingot/from_ore_smelting", "processing/osmium/ingot/from_ore_blasting"),
    "osmium_ingot": ("generator/heat", "metallurgic_infuser"),
    "basic_circuit": ("bin/basic", "transmitter/logistical_transporter/basic", "tier_installer/basic",
                      "factory/basic/infusing"),
    "steel_dust": ("processing/steel/ingot/from_dust_smelting", "processing/steel/ingot/from_dust_blasting"),
    "steel_ingot": ("steel_casing", "transmitter/universal_cable/basic", "configurator"),
    "steel_casing": ("enrichment_chamber", "energized_smelter", "crusher", "blueprint_builder"),
    "enrichment_chamber": ("factory/basic/enriching",),
    "energized_smelter": ("factory/basic/smelting",),
    "juganism_crusher": ("factory/basic/crushing",),
    "infused_alloy": ("juganism_engineering_guide", "control_circuit/advanced", "energy_tablet", "solar_panel"),
    "reinforced_alloy": ("control_circuit/elite",),
    "atomic_alloy": ("control_circuit/ultimate",),
    "energy_tablet": ("energy_cube/basic", "generator/wind"),
    "solar_cell": ("generator/solar",),
    "solar_generator": ("generator/advanced_solar",),
    "bio_fuel": ("generator/bio",),
    "osmium_dust": ("processing/osmium/ingot/from_dust_smelting", "processing/osmium/ingot/from_dust_blasting",
                    "upgrade/speed", "electrolytic_core"),
    "gold_dust": ("upgrade/energy",),
}

# EnergyCubeRecipe uses the vanilla shaped display for energy_cube and empty_parts.
BOOK_TYPES = {"minecraft:crafting_shaped", "minecraft:crafting_shapeless",
              "minecraft:smelting", "minecraft:blasting", "jugcraft:energy_cube", "jugcraft:empty_parts"}
MACHINES = [{"condition": "jugcraft:feature_enabled", "feature": "machines"}]
FOLDER = "jugcraft/advancement/recipes/juganism"


def generate(data, write):
    rewarded = set()
    for item, recipes in DISCOVERIES.items():
        if not 1 <= len(recipes) <= 4:
            raise ValueError(f"Keep the {item} discovery to one through four recipes")
        for name in recipes:
            path = data / "jugcraft/recipe/juganism" / f"{name}.json"
            recipe = json.loads(path.read_bytes())
            if name in rewarded or recipe["type"] not in BOOK_TYPES:
                raise ValueError(f"Repeated or unsupported recipe-book entry: {path}")
            # These are core recipes. Never leave an unlock for a disabled expansion.
            if recipe.get("fabric:load_conditions") != MACHINES:
                raise ValueError(f"Unexpected JUGANISM feature conditions: {path}")
            rewarded.add(name)

        samples = [f"jugcraft:{item}"]
        if item == "osmium_ore":
            samples.append("jugcraft:deepslate_osmium_ore")
        write(data / FOLDER / f"{item}.json", {
            "parent": "minecraft:recipes/root",
            "criteria": {"unlocked": {
                "trigger": "minecraft:inventory_changed",
                "conditions": {"items": [{"items": samples}]},
            }},
            "requirements": [["unlocked"]],
            "rewards": {"recipes": [f"jugcraft:juganism/{name}" for name in recipes]},
            "fabric:load_conditions": MACHINES,
        })
    return len(rewarded)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--check", action="store_true")
    mode.add_argument("--write", action="store_true")
    args = parser.parse_args()
    data = Path(__file__).resolve().parents[1] / "src/main/resources/data"
    entries = {}
    count = generate(data, entries.__setitem__)
    for path, entry in entries.items():
        if args.write:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(json.dumps(entry, indent=2) + "\n", encoding="utf-8")
        if not path.is_file() or json.loads(path.read_bytes()) != entry:
            raise SystemExit(f"Missing or stale JUGANISM recipe advancement: {path}")
    stale = set((data / FOLDER).rglob("*.json")) - entries.keys()
    if stale:
        raise SystemExit(f"Unexpected JUGANISM recipe advancements: {sorted(stale)}")
    print(f"Verified {len(entries)} JUGANISM discoveries for {count} recipe-book entries.")


if __name__ == "__main__":
    main()
