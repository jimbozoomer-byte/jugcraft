"""Town, guild, bathhouse and seasonal registry entries used in resource validation."""
import bluebell_data
import winter_shops
import krampus_data
import winter_fair
import civic_studies
import merchant_yard
import looking_glass
import ice_skiffs
import ice_circuit
import christmas_furnishing_data
import solid_candy_canes
import christmas_guard_data
import christmas_toy_railway
import coquette_decor
import home_interiors
import meridian_data
import reverie_workshop
import cottage_data
import frosted_windows
import gingerbread_storefront
import goblin_ironworks
import goblin_rope_tow
import reindeer_livery
import scrapwater_freight_data
import deepstead_shop_goods as guild
import deepstead_wares
import hot_spring_furniture as spring
import winter_market_counters as market
import winter_wardrobe as tailoring
import winter_trimmings as winter

WINTER_BLOCKS = {k.removeprefix("block.jugcraft.") for k in winter.LANGUAGE if k.startswith("block.jugcraft.")}
SPRING_BLOCKS = {spring.P + k for k in spring.PIECES}
SPRING_KITS = {spring.P + k for k in spring.KITS}
MERIDIAN_BLOCKS = {"meridian_"+k for k in (*meridian_data.art.TILES,*meridian_data.art.PROPS,*meridian_data.DEEP,"tower_clock")}
MERIDIAN_ITEMS = MERIDIAN_BLOCKS | {"meridian_"+k for k in meridian_data.ITEMS}
HOME_BLOCKS = set(home_interiors.CATALOG)
TOWN_BLOCKS = {"counterweight_lift", *deepstead_wares.BLOCKS, *guild.FURNISHINGS, *market.NAMES}
# Finished decor, props and mounts have no route back into their component metals.
WINTER_BLOCKS |= {
    *christmas_furnishing_data.DESIGNS, *gingerbread_storefront.DESIGNS,
    *("coquette_" + name for name in coquette_decor.CATALOG),
    *("cottage_" + name for name in cottage_data.DESIGNS),
    "victorian_gas_lamp_post", "victorian_opal_lamp_post", "santa_milk_glass", "santa_cookie_plate",
}
WINTER_ITEMS = {*christmas_guard_data.GUARDS, "chocolate_chip_cookie_plate", "peppermint_pinwheel"}
TOWN_BLOCKS |= {
    *scrapwater_freight_data.RECIPES, goblin_ironworks.RED, goblin_ironworks.GREEN, goblin_ironworks.PLATE,
    goblin_ironworks.CRAWLER, goblin_ironworks.HEAVY, "salvage_tun", "hanging_key_sign", "split_claim_hatch",
    "green_seam_crate", "patch_pane_lantern", "rope_bound_pile_sleeve", "riveted_knee_brace", "claim_tag_rail",
}
# These systems register directly from Jugcraft.onInitialize, independently of the feature switches.
WINTER_BLOCKS.update(solid_candy_canes.BLOCKS.values())
WINTER_BLOCKS.update(prefix+k for prefix,group in winter_shops.COLLECTIONS.items() for k in group)
WINTER_BLOCKS.update("ice_race_"+k for k in ice_circuit.PROPS)
WINTER_BLOCKS.update("coquette_bluebell_"+k for k in bluebell_data.DECOR)
for k,(_,shapes,_,_) in bluebell_data.TILES.items():
    name=bluebell_data.tile_id(k)
    WINTER_BLOCKS.add(name)
    if shapes: WINTER_BLOCKS.update((name+"_stairs",name+"_slab"))
    if k in bluebell_data.WALLED: WINTER_BLOCKS.add(name+"_wall")

SKIFFS = {"ice_racing_boat_"+str(cc)+"cc" for cc in ice_skiffs.RACES}
SLEDS = {"red_runner_sled", "wooden_toboggan", "standing_kicksled"}
SNOW_VEHICLES = SKIFFS | SLEDS | {"tracked_snowbike", "twin_ski_snowmobile"}
YEAR_ROUND_BLOCKS = {
    *frosted_windows.FAMILIES, *(name + "_pane" for name in frosted_windows.FAMILIES),
    christmas_toy_railway.TRAIN, christmas_toy_railway.HOUSE,
    reindeer_livery.GATE, reindeer_livery.PLATE, reindeer_livery.BIN, reindeer_livery.HOOK, reindeer_livery.RUG,
    *goblin_rope_tow.BLOCKS, "tarred_tow_rope", "groomed_snow_slab", "lantern_hill_start_gate",
    "lantern_hill_slalom_flag", "lantern_hill_record_board", "snow_brick_mould", "snow_fort_wall",
    "snow_fort_corner", "snow_fort_tunnel", "snow_fort_battlement", "snow_fort_crawl_hatch",
}
YEAR_ROUND_BLOCKS.update("ice_race_"+k for k in ice_circuit.STRIPS)
YEAR_ROUND_BLOCKS.update("krampus_"+k for k in krampus_data.TILES | krampus_data.gifts.PIECES)
YEAR_ROUND_BLOCKS.update(winter_fair.names())
import builders_yard
YEAR_ROUND_BLOCKS.update(builders_yard.names())
import starfall
YEAR_ROUND_BLOCKS.update(starfall.names())
import railway_station
YEAR_ROUND_BLOCKS.update(railway_station.names())
import tideworks
YEAR_ROUND_BLOCKS.update(tideworks.names())
YEAR_ROUND_BLOCKS.update(civic_studies.PIECES)
YEAR_ROUND_BLOCKS.update(merchant_yard.PIECES)
YEAR_ROUND_BLOCKS.update(looking_glass.PIECES)
YEAR_ROUND_BLOCKS.add("blackpine_atlas")
YEAR_ROUND_ITEMS = YEAR_ROUND_BLOCKS | SKIFFS | {"krampus_"+k for k in krampus_data.ITEMS} | SLEDS | {"tracked_snowbike_kit", "twin_ski_snowmobile_kit"}
# The tall Witchlight uses the existing Witchlight lamp item.
REVERIE_BLOCKS = {"reverie_"+k for k in reverie_workshop.LABELS}
BLOCKS = REVERIE_BLOCKS | MERIDIAN_BLOCKS | HOME_BLOCKS | TOWN_BLOCKS | WINTER_BLOCKS | SPRING_BLOCKS | YEAR_ROUND_BLOCKS | {"witchlight_boulevard_post", "sweeping_rail"}
ITEMS = MERIDIAN_ITEMS | (BLOCKS - {"civic_gift_skirt", "witchlight_boulevard_post", "sweeping_rail"}) | SPRING_KITS | WINTER_ITEMS | YEAR_ROUND_ITEMS | {
    "addressed_winter_gift", *tailoring.STOCK, *deepstead_wares.TOOLS, *guild.TOOLS, *guild.FOODS,
}
