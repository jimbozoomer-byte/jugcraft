"""Native Moon orchards, timber and joinery. Run from the checkout with Python and Pillow.

OpenAI Codex (GPT-6). Original models and art. The common shape names below refer
to the installed game's block parents. No game archive is needed for regeneration.
"""
from itertools import product
from lunaryan import A, D, J, M, read, save, tag
import grove_paint as art

TREES = {
    "bell_willow": ("chiming_seed", "tide_blossom"),
    "milkglass_pear": ("moon_pear", "cream_star"),
    "rift_spire": ("ember_resin", "rift_saffron"),
}
FACING = dict(north=0, east=90, south=180, west=270)
BOOL = ("false", "true")
B = J + "block/"
NAMES = {}
ITEMS = set()


def state(key, variants):
    save(A / f"blockstates/{key}.json", dict(variants=variants))


def ref(key, y=0, x=0, lock=False):
    out = dict(model=B + key)
    if x % 360:
        out["x"] = x % 360
    if y % 360:
        out["y"] = y % 360
    if lock and (x % 360 or y % 360):
        out["uvlock"] = True
    return out


def parent(key, shape, **textures):
    save(A / f"models/block/{key}.json", dict(parent=M + "block/" + shape,
         textures={k: B + v for k, v in textures.items()}))


def cube(key):
    parent(key, "cube_all", all=key)
    state(key, {"": ref(key)})


def item(key, model=None, flat=False, standalone=False):
    ITEMS.add(key)
    NAMES[("item." if standalone else "block.") + "jugcraft." + key] = key.replace("_", " ").title()
    if flat:
        save(A / f"models/item/{key}.json", dict(parent=M + "item/generated", textures=dict(layer0=J + "item/" + key)))
    path = J + "item/" + key if flat else B + (model or key)
    save(A / f"items/{key}.json", dict(model=dict(type=M + "model", model=path)))


def match(key, **props):
    return dict(type=M + "match_block", blocks=J + key, state=props)


def drop(key, condition=None, modifier=None):
    e = dict(type=M + "item", name=J + key)
    if condition:
        e["condition"] = condition
    if modifier:
        e["modifier"] = modifier
    return e


def loot(key, *entries):
    pools = [dict(rolls=1, condition=dict(type=M+"survives_explosion"), entries=[entry])
             for entry in entries or [drop(key)]]
    save(D / f"loot_table/blocks/{key}.json", dict(type=M + "block", pools=pools))


def tags(kind, names, *groups):
    for group in groups:
        tag("minecraft/tags/" + kind + "/" + group, names)


def recipe(key, output, count, pattern, **keys):
    result = dict(id=J + output, count=count)
    if pattern:
        data = dict(type=M + "crafting_shaped", category="building", pattern=pattern, key=keys, result=result)
    else:
        data = dict(type=M + "crafting_shapeless", category="misc", ingredients=list(keys.values()), result=result)
    save(D / f"recipe/{key}.json", data)
    # Make each route discoverable when its first local material reaches inventory.
    first = next(iter(keys.values()))
    save(D / f"advancement/recipes/lunar/{key}.json", dict(
        parent=M+"recipes/root",
        criteria=dict(material=dict(trigger=M + "inventory_changed", conditions=dict(items=[dict(items=first)]))),
        rewards=dict(recipes=[J + key])))


def pillar(key, side, end):
    for suffix in ("", "_horizontal"):
        parent(key + suffix, "cube_column" + suffix, side=side, end=end)
    state(key, {"axis=x": ref(key+"_horizontal", 90, 90), "axis=y": ref(key), "axis=z": ref(key+"_horizontal", 0, 90)})


def stairs(key, tile):
    for suffix in ("", "_inner", "_outer"):
        parent(key + suffix, suffix[1:] + ("_" if suffix else "") + "stairs", bottom=tile, top=tile, side=tile)
    turns = {}
    for (face, angle), half, shape in product(FACING.items(), ("bottom", "top"),
                                              ("straight", "inner_left", "inner_right", "outer_left", "outer_right")):
        top = half == "top"
        bend = "" if shape == "straight" else "_" + shape.split("_")[0]
        turn = angle - 90 + (90 * top - 90 * shape.endswith("left") if bend else 0)
        turns[f"facing={face},half={half},shape={shape}"] = ref(key+bend, turn, 180*top, True)
    state(key, turns)


def slab(key, tile):
    parent(key, "slab", bottom=tile, top=tile, side=tile)
    parent(key+"_top", "slab_top", bottom=tile, top=tile, side=tile)
    state(key, {"type=bottom": ref(key), "type=top": ref(key+"_top"), "type=double": ref(tile)})
    loot(key, drop(key, modifier=dict(type=M+"set_count", count=2, condition=match(key, type="double"))))


def railings(wood, tile):
    key = wood + "_fence"
    for part in ("inventory", "post", "side"):
        parent(key+"_"+part, "fence_"+part, texture=tile)
    parts = [dict(apply=ref(key+"_post"))]
    parts.extend(dict(when={face: "true"}, apply=ref(key+"_side", y, lock=True)) for face, y in FACING.items())
    save(A / f"blockstates/{key}.json", dict(multipart=parts))
    fence_gate(key+"_gate",tile)


def fence_gate(key,tile):
    turns = {}
    for wall, opened in product(BOOL, repeat=2):
        suffix = ("_wall" if wall == "true" else "") + ("_open" if opened == "true" else "")
        parent(key+suffix, "template_fence_gate"+suffix, texture=tile)
        for face, y in FACING.items():
            turns[f"facing={face},in_wall={wall},open={opened}"] = ref(key+suffix, y+180, lock=True)
    state(key, turns)


def fittings(wood, tile):
    key = wood + "_button"
    for suffix in ("", "_pressed", "_inventory"):
        parent(key+suffix, "button"+suffix, texture=tile)
    state(key, {f"face={side},facing={face},powered={power}":
                ref(key+("_pressed" if power == "true" else ""), y+180*(side=="ceiling"), x, side=="wall")
                for (face, y), (side, x), power in product(FACING.items(), (("ceiling",180),("wall",90),("floor",0)), BOOL)})
    key = wood + "_pressure_plate"
    for suffix in ("", "_down"):
        parent(key+suffix, "pressure_plate"+(suffix or "_up"), texture=tile)
    state(key, {"powered=false": ref(key), "powered=true": ref(key+"_down")})
    key = wood + "_door"
    turns = {}
    for half, hinge, opened in product(("lower","upper"), ("left","right"), BOOL):
        suffix = ("_bottom" if half=="lower" else "_top")+"_"+hinge+("_open" if opened=="true" else "")
        parent(key+suffix, "door"+suffix, bottom=key+"_bottom", top=key+"_top")
        for face, y in FACING.items():
            turn = y-90 + ((90 if hinge=="left" else -90) if opened=="true" else 0)
            turns[f"facing={face},half={half},hinge={hinge},open={opened}"] = ref(key+suffix, turn)
    state(key, turns)
    loot(key, drop(key, match(key, half="lower")))
    key = wood + "_trapdoor"
    for part in ("bottom","top","open"):
        parent(key+"_"+part, "template_trapdoor_"+part, texture=key)
    state(key, {f"facing={face},half={half},open={opened}": ref(key+"_"+("open" if opened=="true" else half), y)
                for (face,y),half,opened in product(FACING.items(), ("bottom","top"), BOOL)})
    key = wood + "_ladder"
    save(A / f"models/block/{key}.json", dict(ambientocclusion=False, textures=dict(texture=B+key,particle=B+key),
         elements=[{"from":[0,0,15.2],"to":[16,16,15.2],"faces":{
             "north":dict(texture="#texture",uv=[0,0,16,16]),"south":dict(texture="#texture",uv=[16,0,0,16])}}]))
    state(key, {f"facing={face}":ref(key,y) for face,y in FACING.items()})


def signs(wood):
    for hanging in (False, True):
        part = "hanging_sign" if hanging else "sign"
        key, wall = wood+"_"+part, wood+"_wall_"+part
        grain = "stripped_"+wood+"_log" if hanging else wood+"_planks"
        parent(wall, "template_wall_"+part, all=key, particle=grain)
        state(wall, {f"facing={face}":ref(wall,180+y) for face,y in FACING.items()})
        turns = {}
        for attached in BOOL if hanging else [None]:
            prefix = f"attached={attached}," if hanging else ""
            suffix = "_attached" if attached=="true" else ""
            for i in range(4):
                model = f"{key}{suffix}_rot_{i}"
                parent(model, f"template{suffix}_{part}_rot_{i}", all=key, particle=grain)
                for quarter in range(4):
                    turns[prefix+"rotation="+str(i+4*quarter)] = ref(model,90*quarter)
        state(key, turns)


def leaf_loot(key, sapling):
    keep = dict(type=M+"any_of", terms=[M+"tool/can_shear", M+"tool/can_silk_touch"])
    chance = dict(type=M+"table_bonus", enchantment=M+"fortune", chances=[.08,.1,.125,.16])
    loot(key, dict(type=M+"alternatives", children=[drop(key,keep),drop(sapling,chance)]))


def plant(key, stages=1):
    variants = {}
    for i in range(stages):
        model = key+("_"+str(i) if stages>1 else "")
        parent(model, "cross", cross=model)
        variants["stage="+str(i) if stages>1 else ""] = ref(model)
    state(key, variants)


def grove(wood, crop, flower):
    tile, log, bare = wood+"_planks", wood+"_log", "stripped_"+wood
    cut, leaves, cluster = wood+"_sapling", wood+"_leaves", wood+"_cluster"
    logs = [wood+"_log",wood+"_wood",bare+"_log",bare+"_wood"]
    for stem in (wood,bare):
        pillar(stem+"_log",stem+"_log",stem+"_log_top")
        pillar(stem+"_wood",stem+"_log",stem+"_log")
    cube(tile)
    slab(wood+"_slab",tile)
    stairs(wood+"_stairs",tile)
    railings(wood,tile)
    fittings(wood,tile)
    signs(wood)
    for part in ("bookshelf","workbench","chart_table"):
        key = wood+"_"+part
        top = tile if part=="bookshelf" else key+"_top"
        parent(key,"cube_bottom_top",side=key,bottom=tile,top=top)
        state(key,{"":ref(key)})
    parent(leaves,"leaves",all=leaves)
    state(leaves,{"":ref(leaves)})
    plant(cut,2)
    plant(flower)
    state(cluster, {f"growth={i}":ref(cluster+"_"+str(i)) for i in range(4)})
    NAMES["block.jugcraft."+cluster] = crop.replace("_"," ").title()+" Cluster"
    loot(cluster,drop(crop,match(cluster,growth="3")))
    leaf_loot(leaves,cut)
    item(crop,flat=True,standalone=True)
    for key in logs+[tile,cut,flower,leaves]:
        item(key,flat=key in (cut,flower))
        if key!=leaves:
            loot(key)
    for part in ("stairs slab fence fence_gate door trapdoor sign hanging_sign button pressure_plate "
                 "ladder bookshelf workbench chart_table").split():
        key=wood+"_"+part
        suffix={"fence":"_inventory","button":"_inventory","trapdoor":"_bottom"}.get(part,"")
        item(key,key+suffix,flat=part in ("door","ladder","sign","hanging_sign"))
        if part not in ("door","slab"):
            loot(key)
    for kind in ("block","item"):
        tags(kind,logs,"logs_that_burn")
        tags(kind,[tile],"planks")
        tags(kind,[cut],"saplings")
        tags(kind,[leaves],"leaves")
        tags(kind,[flower],"flowers")
        for part,group in zip("stairs slab fence door trapdoor button pressure_plate".split(),
                              "stairs slabs fences doors trapdoors buttons pressure_plates".split()):
            tags(kind,[wood+"_"+part],"wooden_"+group)
        tags(kind,[wood+"_fence_gate"],"fence_gates")
    tags("block",[wood+"_ladder"],"climbable")
    tags("block",[wood+"_bookshelf"],"enchantment_power_provider")
    tags("block",[wood+"_"+x for x in "ladder bookshelf chart_table workbench sign wall_sign hanging_sign wall_hanging_sign".split()],"mineable/axe")
    for part,group in zip(("sign","wall_sign","hanging_sign","wall_hanging_sign"),
                          ("standing_signs","wall_signs","ceiling_hanging_signs","wall_hanging_signs")):
        tags("block",[wood+"_"+part],group)
    tags("item",[wood+"_sign"],"signs")
    tags("item",[wood+"_hanging_sign"],"hanging_signs")
    for kind in ("block","item"):
        save(D/f"tags/{kind}/{wood}_logs.json",dict(values=[J+k for k in logs]))
    recipe(tile,tile,4,None,L="#"+J+wood+"_logs")
    for stem in (wood,bare):
        recipe(stem+"_wood",stem+"_wood",3,["LL","LL"],L=J+stem+"_log")
    recipe(wood+"_shelf_from_clover",wood+"_bookshelf",1,["PPP","CCC","PPP"],P=J+tile,C=J+"silver_clover")
    recipe(wood+"_chart_from_clover",wood+"_chart_table",1,["CC","PP","PS"],P=J+tile,C=J+"silver_clover",S=M+"stick")
    recipe(wood+"_suspended_sign",wood+"_hanging_sign",6,["C C","LLL","LLL"],L=J+bare+"_log",C=J+"sunmetal_chain")
    recipe(flower,flower,2,None,F=J+crop,D=J+"lunar_regolith")
    # Every ripe cluster provides a renewable cutting even when the leaf drops are unlucky.
    recipe(cut,cut,1,None,F=J+crop)
    for part,count,rows,extra in [
        ("stairs",4,["P  ","PP ","PPP"],{}),("slab",6,["PPP"],{}),
        ("fence",3,["PSP","PSP"],dict(S=M+"stick")),("fence_gate",1,["SPS","SPS"],dict(S=M+"stick")),
        ("door",3,["PP","PP","PP"],{}),("trapdoor",2,["PPP","PPP"],{}),
        ("button",1,["P"],{}),("pressure_plate",1,["PP"],{}),
        ("sign",3,["PPP","PPP"," S "],dict(S=M+"stick")),
        ("ladder",3,["P P","PPP","P P"],{}),
        ("bookshelf",1,["PPP","BBB","PPP"],dict(B=M+"book")),
        ("workbench",1,["PP","PS"],dict(S=M+"stick")),
        ("chart_table",1,["MM","PP","PS"],dict(M=M+"paper",S=M+"stick"))]:
        recipe(wood+"_"+part,wood+"_"+part,count,rows,P=J+tile,**extra)
    recipe(wood+"_hanging_sign",wood+"_hanging_sign",6,["C C","LLL","LLL"],L=J+bare+"_log",C=M+"iron_chain")
    art.paint(wood,crop,flower)


def generate():
    for key in ("crater_moss","silver_pasture"):
        parent(key,"cube_bottom_top",top=key,bottom="lunar_regolith",side=key+"_side")
        state(key,{"":ref(key)})
        item(key)
        loot(key)
        tags("block",[key],"mineable/shovel")
    for wood,(crop,flower) in TREES.items():
        grove(wood,crop,flower)
    import sys, wild_groves, willow_post
    willow_post.generate(sys.modules[__name__])
    wild_groves.generate(sys.modules[__name__])
    art.ground()
    masonry()
    diagonals()
    import silverbee_art
    silverbee_art.generate(sys.modules[__name__])
    path=A/"lang/en_us.json"
    save(path,dict(sorted((read(path)|NAMES).items())))



def diagonals():
    import diagonal_connections as dg
    wall = "lunar_basalt_brick_wall"
    dg.write_standard_wall(save, A, "jugcraft", wall)
    tags("block", ["diagonal_"+wall], "walls", "mineable/pickaxe")
    rails = [wood+"_fence" for wood in TREES] + ["sunmetal_grille"]
    tag("jugcraft/tags/block/connects_diagonally", rails+[wall])
    for key in rails:
        fence = key.endswith("_fence")
        save(A/f"models/block/diagonal/{key}.json", dict(parent=B+key+"_side",
             elements=dg.fence_arm() if fence else dg.bars_arm()))
        path = A/f"blockstates/{key}.json"
        data = read(path)
        data["multipart"].extend(dg.diagonal_parts(B+"diagonal/"+key, fence))
        save(path, data)


def connected():
    wall = "lunar_basalt_brick_wall"
    for part in ("post","side","side_tall","inventory"):
        shape = ("template_" if part!="inventory" else "")+"wall_"+part
        parent(wall+"_"+part,shape,wall="lunar_basalt_bricks")
    parts=[dict(when=dict(up="true"),apply=ref(wall+"_post"))]
    for face,y in FACING.items():
        for height,suffix in (("low","_side"),("tall","_side_tall")):
            parts.append(dict(when={face:height},apply=ref(wall+suffix,y,lock=True)))
    save(A/f"blockstates/{wall}.json",dict(multipart=parts))
    item(wall,wall+"_inventory")
    loot(wall)
    for kind in ("block","item"):
        tags(kind,[wall],"walls")
    key="sunmetal_grille"
    for part in ("post","post_ends","cap","cap_alt","side","side_alt"):
        parent(key+"_"+part,"template_bars_"+part,bars=key,edge=key)
    single=dict.fromkeys(FACING,"false")
    parts=[dict(apply=ref(key+"_post_ends")),dict(when=single,apply=ref(key+"_post"))]
    for face,y in FACING.items():
        suffix="_alt" if y>=180 else ""
        parts.append(dict(when=single|{face:"true"},apply=ref(key+"_cap"+suffix,y%180)))
        parts.append(dict(when={face:"true"},apply=ref(key+"_side"+suffix,y%180)))
    save(A/f"blockstates/{key}.json",dict(multipart=parts))
    item(key,flat=True)
    loot(key)


def masonry():
    import lunar_masonry as paint
    stone="cut_lunar_basalt lunar_basalt_bricks fired_regolith_bricks tide_roof_tiles seep_mosaic sunmetal_panels seep_patina".split()
    glass=[k+"_star_glass" for k in ("clear","lagoon","honey","ember","smoked")]
    cloth=[k+"_clover_cloth" for k in paint.CLOTH]
    for key in stone+glass+cloth:
        cube(key)
        item(key)
        loot(key)
    connected()
    for prefix,tile in [("tide_roof","tide_roof_tiles"),("moon_chalk","moon_chalk"),("lunar_basalt_brick","lunar_basalt_bricks")]:
        stairs(prefix+"_stairs",tile)
        slab(prefix+"_slab",tile)
        for suffix,count,pattern in [("_stairs",4,["P  ","PP ","PPP"]),("_slab",6,["PPP"])]:
            key=prefix+suffix
            item(key)
            if suffix=="_stairs":loot(key)
            stone.append(key)
            for kind in ("block","item"):
                tags(kind,[key],suffix[1:] if suffix=="_stairs" else "slabs")
            recipe(key,key,count,pattern,P=J+tile)
    key="lagoon_clover_runner"
    parent(key,"carpet",wool="lagoon_clover_cloth")
    state(key,{"":ref(key)})
    item(key)
    loot(key)
    key="sunmetal_chain"
    parent(key,"template_chain",texture=key)
    state(key,{"axis=x":ref(key,90,90),"axis=y":ref(key),"axis=z":ref(key,0,90)})
    item(key,flat=True)
    loot(key)
    key="sunmetal_finial"
    for suffix in ("","_on"):
        parent(key+suffix,"template_lightning_rod",texture=key+suffix)
    turns=dict(up=(0,0),down=(180,0))|{k:(90,y) for k,y in FACING.items()}
    state(key,{f"facing={face},powered={power}":ref(key+("_on" if power=="true" else ""),y,x)
               for (face,(x,y)),power in product(turns.items(),BOOL)})
    item(key)
    loot(key)
    for key in ("selenite_lantern","dusk_selenite_lantern"):
        paint.lantern(key)
        state(key,{"hanging=false":ref(key),"hanging=true":ref(key+"_hanging")})
        item(key)
        loot(key)
    tags("block",stone+"lunar_basalt_brick_wall sunmetal_chain sunmetal_grille sunmetal_finial selenite_lantern dusk_selenite_lantern".split(),"mineable/pickaxe")
    paint.materials()
    paint.pot(None)
    item("regolith_pot")
    loot("regolith_pot")
    state("regolith_pot",{"":ref("regolith_pot")})
    for wood,(_,flower) in TREES.items():
        for plant_name in (wood+"_sapling",flower):
            key="regolith_pot_"+plant_name
            paint.pot(plant_name)
            state(key,{"":ref(key)})
            loot(key,drop("regolith_pot"),drop(plant_name))
            NAMES["block.jugcraft."+key]="Potted "+plant_name.replace("_"," ").title()
    sources={
        "R":"lunar_regolith","B":"lunar_basalt","C":"silver_clover","S":"lunar_selenite",
        "W":"tide_blossom","P":"cream_star","F":"rift_saffron","E":"ember_resin",
        "G":"clear_star_glass","T":"sunmetal_panels","D":"cut_lunar_basalt","K":"lunar_basalt_bricks",
        "L":"lagoon_clover_cloth","I":"lunaryan_ivory","H":"chiming_seed","A":"choir_ashlar",
    }
    for key,count,pattern in [
        ("cut_lunar_basalt",4,["BB","BB","B "]),("lunar_basalt_bricks",4,["DD","DD"]),
        ("lunar_basalt_brick_wall",6,["KKK","KKK"]),("tide_roof_tiles",8,["DDD","DWD","DDD"]),
        ("seep_mosaic",4,["WI","ID"]),("sunmetal_panels",8,["BBB","BSB","BBB"]),
        ("seep_patina",4,["TT","TW"]),("sunmetal_chain",4,["T","T"]),
        ("sunmetal_grille",16,["TTT","TTT"]),("sunmetal_finial",1,["S","T","T"]),
        ("clear_star_glass",8,["RRR","RSR","RRR"]),
        ("lagoon_star_glass",4,[" G ","GWG"," G "]),("honey_star_glass",4,[" G ","GPG"," G "]),
        ("ember_star_glass",4,[" G ","GFG"," G "]),("smoked_star_glass",4,[" G ","GBG"," G "]),
        ("selenite_lantern",2,[" T ","TST"," T "]),("dusk_selenite_lantern",2,[" T ","TET"," T "]),
        ("regolith_pot",2,["R R"," R "]),("crater_moss",4,["RW","WR"]),
        ("silver_pasture",4,["RR","CC"]),("lagoon_clover_runner",3,["LL"]),
    ]:
        recipe(key,key,count,pattern,**{v:J+sources[v] for v in sorted(set("".join(pattern))-{" "})})
    for shade,dye in dict(lagoon="W",honey="H",ochre="E",ember="F",ash="B",pearl="P",violet="A").items():
        key=shade+"_clover_cloth"
        recipe(key,key,4,["CC","CX"],C=J+"silver_clover",X=J+sources[dye])
    key="fired_regolith_bricks"
    save(D/f"recipe/{key}.json",dict(type=M+"smelting",category="blocks",ingredient=J+"lunar_regolith",
         result=dict(id=J+key,count=1),experience=.1,cookingtime=200))
    save(D/f"advancement/recipes/lunar/{key}.json",dict(parent=M+"recipes/root",
         criteria=dict(dust=dict(trigger=M+"inventory_changed",conditions=dict(items=[dict(items=J+"lunar_regolith")]))),
         rewards=dict(recipes=[J+key])))


if __name__=="__main__":
    generate()
