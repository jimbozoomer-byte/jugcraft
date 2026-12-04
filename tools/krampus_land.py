"""The Long Night. Rolling snowy uplands, shallow frozen basins and isolated holiday structures."""
from hollow_registry import HOUSES
from pathlib import Path
import json

MOD = "jugcraft:"
LAND = "krampus_hollow"
KEY = MOD + LAND
SITES = ("misfit_post", "ribbon_mill", "silent_belfry")


def terrain(write, data):
    def put(folder, obj, name=LAND):
        write(data / folder / (name + ".json"), obj)

    # Reuse the pack's existing bed and respawn policies. This is a full-height, separate noise world.
    sky = json.loads((data / "dimension_type/glacier_hall.json").read_bytes())
    sky.update(min_y=-64, height=384, logical_height=384, ambient_light=.18, skybox="overworld")
    sky["attributes"].update({
        "minecraft:visual/ambient_light_color":"#cfabcd",
        "minecraft:visual/moon_angle":33, "minecraft:visual/sun_angle":213,
        "minecraft:visual/star_brightness":.92, "minecraft:visual/cloud_color":"#544f284e",
        "minecraft:gameplay/sky_light_level":6,
        "minecraft:visual/fog_color":"#6d4669", "minecraft:visual/sky_color":"#29143f",
        "minecraft:visual/sky_light_color":"#ffd4eb", "minecraft:visual/sky_light_factor":.28,
    })
    put("dimension_type", sky)
    put("dimension", {"type":KEY,"generator":{"type":"minecraft:noise","settings":KEY,
        "biome_source":{"type":"minecraft:fixed","biome":KEY}}})

    def op(kind,a,b): return {"type":"minecraft:"+kind,"left":a,"right":b}
    def gradient(lo,hi): return {"type":"minecraft:gradient","axis":"y","from_coordinate":-64,
        "from_value":lo,"to_coordinate":320,"to_value":hi}
    put("worldgen/noise", {"base_octave":-7,"amplitudes":[1,.45,.11]})
    height = op("add",78,op("mul",29,{"type":"minecraft:noise","noise":KEY,"xz_scale":1,"y_scale":0}))
    put("worldgen/density_function", height)
    density = op("mul",.08,op("add",KEY,gradient(64,-320)))
    put("worldgen/noise_settings", {
        "default_block":"minecraft:stone","default_fluid":"minecraft:water","disable_mob_generation":False,
        "legacy_random_source":False,"material_rule":"minecraft:overworld","noise":{"height":384,"min_y":-64},
        "noise_router":{"chunk_surface_level":KEY,"continents":.35,"depth":density,"erosion":0,
            "final_density":{"type":"minecraft:interpolated","cell_size_xz":4,"cell_size_y":4,"input":density},
            "ridges":0,"temperature":-.8,"vegetation":.5},
        "sea_level":63,"spawn_target":[],"debug_functions":[]})
    put("worldgen/feature", {"type":MOD+"crooked_grove"})
    put("worldgen/placed_feature", {"feature":KEY,"placement":[
        {"type":"minecraft:count","count":3},{"type":"minecraft:in_square"},
        {"type":"minecraft:heightmap","heightmap":"MOTION_BLOCKING_NO_LEAVES"},{"type":"minecraft:biome"}]})
    features=[[] for _ in range(11)]
    features[6]=["minecraft:ore_coal_upper","minecraft:ore_iron_middle","minecraft:ore_gold",
                 "minecraft:ore_redstone","minecraft:ore_diamond","minecraft:ore_lapis"]
    # Give the little discoveries first choice of clear ground, before trees and tents.
    put("worldgen/feature",{"type":MOD+"lost_carols"},"lost_carols")
    put("worldgen/placed_feature",{"feature":MOD+"lost_carols","placement":[
        {"type":"minecraft:biome"}]},"lost_carols")
    features[9]=[MOD+"lost_carols",KEY]
    features[10]=["minecraft:freeze_top_layer"]
    spawns={"monster":[{"type":MOD+"cinder_elf","count":3,"weight":8},
                       {"type":MOD+"bell_thief","count":1,"weight":4}],
            "creature":[{"type":"minecraft:rabbit","count":2,"weight":6},{"type":"minecraft:fox","count":1,"weight":2}]}
    put("worldgen/biome", {"has_precipitation":True,"temperature":-.75,"downfall":.95,
        "carvers":["minecraft:cave"],"effects":{"water_color":"#414268"},"features":features,
        "attributes":{"minecraft:visual/sky_color":"#29143f","minecraft:gameplay/natural_mob_spawns":{
            "modifier":"overlay","argument":{"spawn_costs":{},"spawns_by_category":spawns}}}})
    venues=(*HOUSES,"blackpine_hall")
    for name in (*SITES,*venues):
        rid=MOD+name
        put("worldgen/template_pool", {"name":rid,"fallback":"minecraft:empty","elements":[
            {"weight":1,"element":{"element_type":"minecraft:single_pool_element","location":rid,
                "processors":"minecraft:empty","projection":"rigid"}}]},name)
        # A depth of zero exits before even the starting piece is emitted in 26.3.
        put("worldgen/structure",{"type":"minecraft:jigsaw","biomes":KEY,"max_distance_from_center":48,
            "project_start_to_heightmap":"WORLD_SURFACE_WG","size":1,"spawn_overrides":{},
            "start_height":{"absolute":-1},"start_pool":rid,"step":"surface_structures",
            "terrain_adaptation":"beard_thin","use_expansion_hack":False},name)
    put("worldgen/structure_set",{"placement":{"type":"minecraft:random_spread","salt":7012419,
        "separation":5,"spacing":11},"structures":[{"structure":MOD+k,"weight":w} for k,w in zip(SITES,(4,3,2))]})
    # Jigsaws rotate around a corner. The 47-block hall and 26-block belfry can extend
    # toward one another. Their starts need five chunks (80 blocks) of clearance.
    # New sites already have six chunks between starts in their own set.
    put("worldgen/structure_set",{"placement":{"type":"minecraft:random_spread","salt":7012453,
        "separation":5,"spacing":10,"exclusion_zone":{"other_set":KEY,"chunk_count":4}},
        "structures":[{"structure":MOD+k,"weight":1 if k=="blackpine_hall" else 2} for k in venues]},"winter_houses")
    put("tags/worldgen/structure",{"values":[MOD+k for k in (*SITES,*venues)]})
