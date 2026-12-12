"""Martian and related lunar registrations for the offline data checks.

Spaceflight.block registers both the block and its item. Use literal calls to
that helper and its local wrappers, never asset filenames. The indexed
sets below follow the same names as their Java loops. Compare the result with
the dedicated server export when changing a registrar.
"""
import json
import re
from functools import cache
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/io/github/jimbozoomer/jugcraft/space"
SOURCES = """
    Mars CanalFarm CanalChicken FarmLetters QuayWare RiverMarket CanalLoom
    WindString SunsetGlass MirrorBasin TideArchive PortKeepsakes ShoreReply
    ZeroWorks GlassCut WindPalm RedArchive MarketPrize FreightCart ShellDen
    DateSquares WillowPost TempleCraft BridgeSail RiverWork TempleOrrery FieldPlates Bellwater MarketSkiff DriftBelt DriftCrew HarborFittings MineralBeds FreightCanteen
""".split()


@cache
def entries():
    blocks, items = set(), set()
    sources = {}
    for name in SOURCES:
        text = (JAVA / (name + ".java")).read_text(encoding="utf8")
        text = re.sub(r"/\*.*?\*/|//[^\n]*", "", text, flags=re.S)
        sources[name] = text
        for call, key in re.findall(r'\b(block|stone|plant|serving|make|panel|glass|piece|timber|item|letter|robe)\(\s*"([a-z0-9_]+)"\s*[,)]', text):
            (items if call in {"item", "letter", "robe"} else blocks).add(key)

    def array(owner, key):
        body = re.search(r'\b' + key + r'\s*=\s*\{([^}]+)\}', sources[owner])[1]
        return re.findall(r'"([a-z0-9_]+)"', body)

    # The porch and the survey use materials from the older lunar
    # registrars. Check these particular inputs against their source.
    dairy = (JAVA / "Milkglass.java").read_text(encoding="utf8")
    for label in ("TILE", "CALF_TILE", "CLOTH", "CLOUD", "TOAST"):
        blocks.add(re.search(r'Block '+label+r'\s*=\s*(?:block|serving)\("([^"]+)"', dairy)[1])
    def source(name, pattern):
        return re.search(pattern, (JAVA / (name+".java")).read_text(encoding="utf8"))[1]
    blocks.add(source("GuildDecor", r'Block CHALK\s*=\s*block\("([^"]+)"'))
    willow = source("LunarTimber", r'WILLOW\("([^"]+)"')
    planks = source("LunarTimber", r'planks\s*=\s*piece\("([^"]+)"')
    blocks.add(willow + "_" + planks)
    spire = source("LunarTimber", r'SPIRE\("([^"]+)"')
    blocks.add(spire + "_" + planks)
    blocks.add(source("LunarMaterials", r'Block BRICK_SLAB\s*=\s*block\("([^"]+)"'))
    blocks.add(source("MoonDairy", r'Block ROSE\s*=\s*serving\("([^"]+)"'))
    blocks.add(source("MoonDairy", r'Block ROSE_WHEEL\s*=\s*block\("([^"]+)"'))
    blocks.add(source("Spaceflight", r'Block SELENITE\s*=\s*block\("([^"]+)"'))
    items.add(source("OrchardApiary", r'Item HONEY\s*=\s*item\("([^"]+)"'))
    items.add(source("LunarTimber", r'PEAR\("[^"]+", "([^"]+)"'))
    for creature in re.findall(r'\bresident\("([a-z0-9_]+)"', sources["DriftCrew"]):
        items.add(creature + "_spawn_egg")
    for image in array("FieldPlates","NAMES"):
        blocks.update((image+"_camera",image+"_print"))
    for region in array("RiverMarket", "NAMES"):
        items.add(region + "_chart")
        blocks.update((region + "_loom", region + "_hanging"))
    for take in array("ZeroWorks", "TAKES"):
        blocks.update((take + "_reel", take + "_print"))
    for owner, field, prefix in [("RedArchive", "GAUGES", "soundings_"), ("TideArchive", "MURAL", "lost_shore_")]:
        text = sources[owner]
        count = int(re.search(field + r'\s*=\s*new Block\[(\d+)\]', text)[1])
        if 'block("' + prefix + '"+(i+1)' not in text:
            raise ValueError("Check the numbering of " + field)
        blocks.update(prefix + str(i + 1) for i in range(count))
    return {"block": blocks, "item": items | blocks}

# No ingot recovery from these finished ceramics, textiles or foods.
# Keep this explicit. Adding a new metal-bearing recipe still needs review.
NO_RECOVERY = frozenset("""
    lunar_basalt_brick_slab rift_spire_planks saffron_curd_braid
    mica_fan mica_fan_bed mica_fan_griddle grazer_molt drift_brine_ice ice_seamed_breccia amber_mooring_lamp bell_willow_planks
    canal_mussel_basket bell_willow_market_skiff bellwater_mussel bellmarket_chowder bellwater_nacre
    moon_chalk bellwater_nacre_tile tether_root braided_towline drift_root_pasty hanging_root_sling
    harbor_sailcloth harbor_shell_shingles drift_breccia salvager_walkplate shell_sorting_table tether_windlass
    canal_adobe canal_lotus_border canal_recipe_card canal_sluice canal_wave_tile
    crescent_figs delta_egg fluted_saltstone glass_fig glassyard_gate glazed_watercourse
    glazier_date_mat glazier_date_square helix_fig helix_fig_basket honey_kiln_bricks
    indigo_sailcloth madder_sailcloth martian_ochre martian_saltstone martian_scarp
    martian_shale martian_sun_tile martian_wind_string milkglass_recipe_card
    mirror_beetle_pod mirror_burrow pressure_glass reed_carillon reed_chart_deck
    reed_fence_gate reed_flatbread reed_grain reed_grain_basket reed_skiff_prow
    reed_sunshade saltstone_ashlar saltstone_slab saltstone_stairs scarp_bricks
    sea_amphora shale_pavers singing_reed spiral_cactus sun_amphora sunburst_glass
    sunrise_tart sunward_gratin sunwheel_tart tide_lamp verdigris_faience wind_date
    lunar_selenite moon_pear silver_comb milkglass_tile milkglass_calf_tile
    milkglass_cloud_cheese honey_pear_toast milkglass_cheesecloth rose_salt rose_rind_wheel rose_rind_wedge
    earthrise_print groundfall_print silk_cave_print earthrise_camera groundfall_camera
    silk_cave_camera lunar_field_book glass_moth_cocoon glass_moth_roost
    woven_delta_mat flood_line funerary_basalt sail_selvedge sun_channel suspended_sail
""".split())


def verify(path):
    live = set(json.loads(path.read_text(encoding="utf8")))
    missing = sorted(key for key in entries()["item"] if "jugcraft:" + key not in live)
    if missing:
        raise ValueError(f"Missing from the dedicated registry: {missing}")
    print(len(entries()["item"]), "items matched the dedicated registry")


if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("registry", type=Path, help="SurvivalRecipeGameTests item export")
    verify(parser.parse_args().registry)
