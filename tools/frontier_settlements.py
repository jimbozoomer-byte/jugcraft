"""Generate the goblin freight route and two optional elven settlement studies for native jigsaw placement."""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw
from retro_game_shop import DATA_VERSION, nbt_bytes
from town_skins import person, tunic
from town_voxels import S, Voxels, connections, parse, stair_shapes

RES = Path(__file__).resolve().parents[1] / "src/main/resources"
DATA = RES / "data/jugcraft"
ASSETS = RES / "assets/jugcraft"
AIR = S("air")


def doc(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf8")


def resident(role, name, mob, x, y, z, skin=None):
    nbt = {"id": "jugcraft:" + mob, "CustomName": name, "CustomNameVisible": True,
           "NoAI": True, "PersistenceRequired": True, "Invulnerable": True,
           "Tags": ["jugcraft_frontier_neighbor", "jugcraft_frontier_" + role]}
    if skin:
        nbt["skin"] = skin
    return {"pos": [x + .5, float(y), z + .5], "blockPos": [x, y, z], "nbt": nbt}


def hall(v, x, z, w, d, frame, infill, roof):
    """Small timber-framed workshop. The south doorway opens directly onto its entrance steps."""
    x1, z1 = x + w - 1, z + d - 1
    v.box(x, 0, z, x1, 0, z1, S("spruce_planks"))
    v.box(x+1, 1, z+1, x1-1, 3, z1-1, AIR)
    v.walls(x, 1, z, x1, 3, z1, S(infill))
    for px in (x, x1):
        for pz in (z, z1):
            v.box(px, 1, pz, px, 4, pz, S(frame))
        v.box(px, 2, z+2, px, 3, z1-2, S("glass_pane"))
    v.box(x+w//2, 1, z1, x+w//2, 2, z1, AIR)
    for i in range((w+1)//2 + 1):
        for px, facing in ((x-1+i, "east"), (x1+1-i, "west")):
            v.box(px, 4+i, z-1, px, 4+i, z1+1, S(roof+"_stairs", facing=facing))
        if x+i < x1-i:
            for pz in (z, z1):
                v.box(x+i, 4+i, pz, x1-i, 4+i, pz, S(infill))
    v.set(x+1, 1, z+1, S("barrel", facing="up"))
    v.set(x1-1, 1, z+1, S("crafting_table"))


def freight(station):
    from goblin_dockworks import freight_yard
    roles = [resident("riveter", "Goblin Riveter", "landscape_garch", 5, 1, 4),
             resident("trader", "Goblin Salvage Trader", "landscape_goblo", 6, 1, 13)]
    if station:
        roles.append(resident("pilot", "Goblin Air Pilot", "landscape_gob", 17, 20, 7))
    else:
        roles.append(resident("pilot", "Goblin Ground Pilot", "landscape_gob", 16, 1, 6))
    return freight_yard(station), roles


def old_tree(v, x, z, high):
    v.box(x, 1, z, x+1, high, z+1, S("oak_log"))
    leaves = S("oak_leaves", persistent=True, distance=1)
    for dx, dz, length in ((1,0,3),(-1,0,2),(0,1,3),(0,-1,2)):
        for n in range(1, length+1):
            px, py, pz = x+dx*n, high-3+n//2, z+dz*n
            v.set(px, py, pz, S("oak_log", axis="z" if dz else "x"))
            if n == length:
                for a in range(-2, 3):
                    for b in range(-2, 3):
                        if abs(a)+abs(b) <= 3:
                            v.set(px+a, py+1, pz+b, leaves)
                            if abs(a)+abs(b) <= 2:
                                v.set(px+a, py+2, pz+b, leaves)
    v.box(x-1, high, z-1, x+2, high+1, z+2, leaves)


def woodland():
    v = Voxels()
    v.box(0, 0, 0, 22, 0, 15, S("moss_block"))
    v.box(0, 1, 0, 22, 4, 15, AIR)
    hall(v, 1, 2, 7, 6, "oak_log", "birch_planks", "dark_oak")
    v.set(2, 1, 4, S("composter", level=5))
    v.set(6, 1, 3, S("moss_carpet"))
    old_tree(v, 9, 8, 8)
    old_tree(v, 18, 8, 9)
    # A wooded stream bends underneath the bridge. Both paths start on firm banks.
    for z in range(16):
        bank = 11 + int(z < 5) - int(z > 12)
        for x in range(bank, bank + 4):
            v.set(x, 0, z, S("water", level=0))
        for x in (bank-1, bank+4):
            v.set(x, 0, z, S("gravel" if z % 4 == 0 else "moss_block"))
    for x, z in ((11, 3), (14, 7), (10, 14)):
        if v.get(x, 0, z) == S("water", level=0):
            v.set(x, 1, z, S("lily_pad"))
    for z in range(8, 12):
        v.set(4, 0, z, S("rooted_dirt"))
    for x in range(2, 22):
        if v.get(x, 0, 11) != S("water", level=0):
            v.set(x, 0, 11, S("rooted_dirt"))
    for x in range(7, 22):
        height = min(3, x-6, 22-x)
        crossing = S("oak_stairs", facing="east" if x < 11 else "west") if height<3 else S("oak_planks")
        for z in (10, 11):
            v.set(x, height-1, z, crossing)
        v.set(x, height-1, 9, S("oak_log", axis="x"))
        v.set(x, height-1, 12, S("oak_log", axis="x"))
        v.set(x, height, 9, S("oak_fence"))
        v.set(x, height, 12, S("oak_fence"))
    for x, z in ((14,3),(16,3),(18,3),(14,5),(16,5),(18,5)):
        v.set(x, 0, z, S("rooted_dirt"))
        v.set(x, 1, z, S("flowering_azalea" if x == 16 else "azalea"))
    return v, [resident("bridgewright", "Elven Bridgewright", "townsfolk", 5, 1, 6, "frontier_bridgewright")]


def coast():
    v = Voxels()
    v.box(0, 0, 0, 16, 0, 14, S("smooth_sandstone"))
    v.box(0, 1, 0, 16, 4, 14, AIR)
    hall(v, 1, 2, 7, 6, "stripped_birch_log", "white_terracotta", "oxidized_cut_copper")
    v.set(2, 1, 4, S("cartography_table"))
    v.set(6, 1, 5, S("bookshelf"))
    # Raised observing drum with an open sightline over the terrace. Cut a notch in the copper dome.
    for y, radius in enumerate((3.8, 3.6, 3.6, 3.6, 3.6, 3.1, 2.4, 1.3)):
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                r = math.hypot(dx, dz)
                if r <= radius and (r > radius-1.1 or y in (0, 4)):
                    if y > 4 and dx == 0 and dz < 0:
                        continue
                    v.set(12+dx, y, 6+dz, S("cut_copper" if y >= 4 else "calcite"))
    v.box(11, 1, 8, 13, 3, 10, AIR)
    v.box(12, 2, 3, 12, 5, 3, AIR)
    v.set(12, 4, 5, AIR)
    v.set(12, 1, 5, S("cartography_table"))
    v.set(12, 2, 5, S("end_rod", facing="up"))
    v.set(12, 3, 5, S("lightning_rod", facing="north"))
    v.box(3, 0, 9, 14, 0, 11, S("waxed_oxidized_cut_copper"))
    for x in (3, 7, 12, 15):
        v.set(x, 1, 12, S("sandstone_wall"))
        v.set(x, 2, 12, S("lantern"))
    return v, [resident("star_reader", "Elven Star-Reader", "townsfolk", 11, 1, 6, "frontier_star_reader")]


def save_site(name, site, block_entities=None):
    v, actors = site
    connections(v)
    stair_shapes(v)
    lo_x, lo_y, lo_z, hi_x, hi_y, hi_z = v.bounds()
    assert (lo_x, lo_y, lo_z) == (0, 0, 0)
    for actor in actors:
        x, y, z = actor["blockPos"]
        assert v.get(x,y-1,z) not in (None, AIR), (name, x,y,z, "needs floor")
        for dy in (0,1):
            assert v.get(x,y+dy,z) in (None,AIR), (name, x,y,z, "needs headroom")
    states = sorted(set(v.b.values()))
    index = {state:i for i,state in enumerate(states)}
    palette = []
    for state in states:
        block, props = parse(state)
        palette.append({"id":block, **({"properties":props} if props else {})})
    block_entities = block_entities or {}
    assert block_entities.keys() <= v.b.keys()
    record = {"DataVersion":DATA_VERSION, "size":[hi_x+1, hi_y+1, hi_z+1], "palette":palette,
              "blocks":[{"pos":list(pos),"state":index[state], **({"nbt":block_entities[pos]} if pos in block_entities else {})} for pos,state in sorted(v.b.items())], "entities":actors}
    out = DATA / f"structure/frontier/{name}.nbt"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(nbt_bytes(record))


def definition(name, templates, biomes, coastal=False):
    resource = "jugcraft:"+name
    elements = [{"weight":1,"element":{"element_type":"minecraft:single_pool_element",
        "location":"jugcraft:frontier/"+template, "projection":"rigid", "processors":"minecraft:empty"}} for template in templates]
    doc(DATA/f"worldgen/template_pool/{name}.json", {"name":resource, "fallback":"minecraft:empty","elements":elements})
    doc(DATA/f"tags/worldgen/biome/has_structure/{name}.json", {"replace":False,"values":biomes})
    structure = {"biomes":"#jugcraft:has_structure/"+name, "step":"surface_structures", "spawn_overrides":{}}
    if coastal:
        # The coastal type surveys the approach, rotates the pool element, and pins its waterline.
        structure.update(type="jugcraft:goblin_coastal_harbor", terrain_adaptation="none")
        doc(DATA/f"worldgen/structure_set/{name}.json", {"structures":[{"structure":resource,"weight":1}],
            "fabric:load_conditions":[{"condition":"jugcraft:feature_enabled","feature":"town"}],
            "placement":{"type":"minecraft:random_spread","spacing":38,"separation":18,"salt":7291351}})
    else:
        # These template studies contain no jigsaw connectors. Depth one installs the chosen building.
        structure = {"type":"minecraft:jigsaw", **structure}
        structure.update(terrain_adaptation="beard_thin", start_pool=resource, size=1,
                         start_height={"absolute":0}, max_distance_from_center=64, use_expansion_hack=False,
                         project_start_to_heightmap="WORLD_SURFACE_WG")
    doc(DATA/f"worldgen/structure/{name}.json", structure)


def freight_coast():
    coast = ["minecraft:"+name for name in ("beach", "stony_shore", "ocean", "lukewarm_ocean", "warm_ocean",
                                            "cold_ocean", "deep_ocean", "deep_lukewarm_ocean", "deep_cold_ocean")]
    definition("goblin_freight_yard", ["goblin_scrapwater_port_v3"], coast, coastal=True)


def skins():
    for woodland_elf, seed, coat, boots, trim in ((True, 33, (69,111,70), (79,56,38), (204,168,85)),
                                               (False, 67, (39,70,104), (43,45,63), (206,189,129))):
        skin = person(seed, tunic(coat, boots, collar=trim), clean=True, bare_hands=True)
        for side in ("left","right"):
            for x,y in ((2,4),(3,3),(4,3),(5,2)):
                skin.dot("hat",side,x,y,(235,186,146))
        if woodland_elf:
            for y in range(8):
                skin.dot("jacket","front",7-y,y,(112,74,46))
            for x,y in ((1,3),(2,2),(2,3),(3,1)):
                skin.dot("hat","front",x,y,(91,142,64))
        else:
            for x,y in ((1,2),(5,6),(6,3),(2,9),(4,4)):
                skin.dot("jacket","back",x,y,trim)
            for x in range(8):
                skin.dot("hat","front",x,1,trim)
        dest=ASSETS/"textures/entity/townsfolk"
        dest.mkdir(exist_ok=True, parents=True)
        skin.save(dest/("frontier_bridgewright.png" if woodland_elf else "frontier_star_reader.png"))


def freight_items():
    for name in ("goblin_pressure_gauge","sealed_airfreight_crate"):
        image=Image.new("RGBA",(16,16))
        pen=ImageDraw.Draw(image)
        if name=="goblin_pressure_gauge":
            pen.rectangle((6,10,9,15), fill="#714923")
            pen.rectangle((5,13,10,14), fill="#be8645")
            pen.polygon([(3,2),(5,0),(10,0),(13,3),(13,9),(10,12),(5,12),(2,9),(2,3)],fill="#503927")
            pen.ellipse((3,1,12,11),fill="#d5a152")
            pen.ellipse((4,2,11,10),fill="#ebdec0")
            for xy in ((5,5),(6,3),(9,3),(10,5)): pen.point(xy,fill="#615746")
            pen.line((7,7,10,4),fill="#a53a32",width=1)
            pen.point((7,7),fill="#42352c")
        else:
            pen.polygon([(1,5),(8,1),(15,4),(15,12),(8,15),(1,12)],fill="#462d21")
            pen.polygon([(2,5),(8,2),(14,4),(8,7)],fill="#c18d54")
            pen.polygon([(2,6),(7,8),(7,13),(2,11)],fill="#966840")
            pen.polygon([(8,8),(14,5),(14,11),(8,14)],fill="#795136")
            pen.line((4,4,10,7,10,13),fill="#d7af67")
            pen.line((5,12,5,7,11,4),fill="#d7af67")
            pen.rectangle((9,8,11,10),fill="#9c3232")
            pen.point((10,9),fill="#ffd497")
        dest=ASSETS/"textures/item"
        dest.mkdir(parents=True,exist_ok=True)
        image.save(dest/(name+".png"))
        doc(ASSETS/f"models/item/{name}.json",{"parent":"minecraft:item/generated","textures":{"layer0":"jugcraft:item/"+name}})
        doc(ASSETS/f"items/{name}.json",{"model":{"type":"minecraft:model","model":"jugcraft:item/"+name}})


def generate():
    # Jigsaw starts save their template IDs. Export new revisions separately so older
    # sites crossing chunk boundaries can finish with the buildings they started with.
    from goblin_scrapwater import port, harbour_sign_data
    save_site("goblin_scrapwater_port",port(),harbour_sign_data())
    save_site("goblin_scrapwater_port_v2", port(missing_cargo=True), harbour_sign_data(missing_cargo=True))
    save_site("goblin_scrapwater_port_v3", port(freight_route=True), harbour_sign_data(missing_cargo=True))
    save_site("goblin_foundry_court_v2",freight(False))
    save_site("goblin_stilt_quay_v2",freight(True))
    save_site("woodland_bridgewright_lodge",woodland())
    save_site("coastal_star_observatory",coast())
    freight_coast()
    definition("woodland_bridgewright_lodge", ["woodland_bridgewright_lodge"], ["#minecraft:is_forest"])
    definition("coastal_star_observatory", ["coastal_star_observatory"], ["#minecraft:is_beach","minecraft:stony_shore"])
    skins()
    freight_items()


if __name__=="__main__":
    generate()
