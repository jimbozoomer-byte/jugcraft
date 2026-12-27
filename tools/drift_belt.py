"""Asteroid Belt terrain, harvests and survival recipes. Original work by OpenAI Codex (GPT-6)."""
from wayfarer import A,D,J,M,discovery,read,recipe,save,tag
from lunaryan import loot
from drift_art import generate as art

BLOCKS = ("drift_breccia","ice_seamed_breccia","drift_brine_ice","harbor_shell_shingles",
          "salvager_walkplate","amber_mooring_lamp","hanging_root_sling","drift_root_pasty","salvage_cache")
ITEMS = ("grazer_molt","tether_root","drift_harbor_chart","wreck_tally","stone_grazer_spawn_egg","harbor_salvager_spawn_egg")
FITTINGS = ("crab_cutter_hull","ice_hauler_hull","braided_towline","harbor_sailcloth",
            "tether_windlass","shell_sorting_table","hauler_builders_plate")
PATTERNS = ("crab_cutter_pattern","ice_hauler_pattern")
BELT = "asteroid_belt"


def world():
    biome = read(D/"worldgen/biome/orbit.json")
    biome["features"] = [[] for _ in range(10)]+[[J+"drift_harbor"]]
    biome["attributes"][M+"visual/fog_color"] = "#181725"
    save(D/f"worldgen/biome/{BELT}.json",biome)
    noise = read(D/"worldgen/noise_settings/moon.json")
    noise.update(default_block=J+BLOCKS[0],material_rule=dict(type=M+"block",result_state=J+BLOCKS[0]))
    noise["noise_router"].update(final_density=-1.0,chunk_surface_level=0.0)
    save(D/f"worldgen/noise_settings/{BELT}.json",noise)
    save(D/f"dimension/{BELT}.json",dict(type=J+"orbit",generator=dict(type=M+"noise",settings=J+BELT,
        biome_source=dict(type=M+"fixed",biome=J+BELT))))
    save(D/"worldgen/feature/drift_harbor.json",dict(type=J+"drift_harbor"))
    save(D/"worldgen/placed_feature/drift_harbor.json",dict(feature=J+"drift_harbor",placement=[dict(type=M+"biome")]))


def generate():
    from drift_glasshouse import generate as glasshouse
    glasshouse()
    world()
    art()
    from drift_animals import generate as creatures
    creatures()
    from drift_shipyard_art import generate as fittings
    fittings()
    lang=read(A/"lang/en_us.json")
    lang.update({"drift.jugcraft.growing":"The root tassels are still growing.",
                 "drift.jugcraft.anchor":"Hang the sling beneath Brine Ice or Ice-Seamed Breccia to feed the roots.",
                 "biome.jugcraft.asteroid_belt":"Asteroid Belt"})
    lang.update({
        "entity.jugcraft.stone_grazer":"Stone Grazer", "entity.jugcraft.harbor_salvager":"Harbor Salvager",
        "drift.jugcraft.feed":"The loose plate has come away. Feed the grazer a Tether Root for its next molt.",
        "drift.jugcraft.molting":"A new scale is growing. Look for a pale shell along its back.",
        "drift.jugcraft.calf":"The juvenile's shell is still soft.",
        "drift.jugcraft.job":"Eight brine ice from the east haulway earn two plates. The west wreck manifest earns six. The two shell counters here offer free passage home.",
        "drift.jugcraft.passage.action":"[Board ferry]",
        "drift.jugcraft.passage.belt":"At Drift Harbor, crouch and use a shell sorting table beside the crab salvager with empty hands.",
        "drift.jugcraft.passage.blocked":"No safe landing near your home pad or world spawn. The ferry could not depart.",
        "drift.jugcraft.passage.boarding":"Ferry home in five seconds. Stay within four blocks of the boarding point. Step away to cancel.",
        "drift.jugcraft.passage.canceled":"Ferry canceled. Stay on foot near the same boarding point until departure.",
        "drift.jugcraft.passage.hint":"Free ferry at your cabin exit %1$s. Your inventory travels with you. Ship and cargo stay here. %2$s",
        "drift.jugcraft.passage.home":"Welcome home. The ferry landed by your last Overworld departure.",
        "drift.jugcraft.passage.lights":"On Venus, crouch and use any of the four lights edging the landing deck with empty hands for free passage home.",
        "drift.jugcraft.passage.offworld":"Leave your vehicle to board at your last cabin exit in orbit, on the Moon, on Mars or on Venus.",
        "drift.jugcraft.passage.prompt":"Public passage to the Overworld. Crouch and use this counter with empty hands. Only passengers travel. Ships and hold cargo stay here.",
        "drift.jugcraft.passage.return":"Stand within four blocks of your last cabin exit at %1$s, then use /jugcraft passage.",
        "drift.jugcraft.passage.spawn":"Welcome home. The ferry landed near world spawn.",
        "drift.jugcraft.passage.unknown":"No cabin exit recorded here. If stranded, use /jugcraft mayday.",
        "drift.jugcraft.chart_home":"This chart covers the Asteroid Belt. Open it at Drift Harbor.",
        "drift.jugcraft.chart":"Drift Harbor chart • Berth %1$s • Wreck %2$s • Ice mine %3$s • Ice tender %5$s • Glasshouse %6$s • Next harbor east %4$s",
        "drift.jugcraft.found":"You copied the wreck tally. The crab salvager buys it at the root gallery.",
        "drift.jugcraft.logged":"You already copied this wreck's tally.",
        "drift.jugcraft.replica":"An empty salvage locker. Recover a wreck tally at its original pier in the Belt."})
    lang.update({"drift.jugcraft.pattern_cost":"A ship pattern uses one Grazer Molt on a Salvager Walkplate.",
                 "drift.jugcraft.rubbing":"You traced the ice hauler's mark. Use the pattern on a walkplate with one molt in your inventory.",
                 "drift.jugcraft.replica_plate":"This plate is a souvenir. Trace the original aboard the stranded ice tender.",
                 "drift.jugcraft.paper":"Bring a sheet of paper to trace the shipbuilder's mark."})
    for key in ITEMS+PATTERNS:
        lang["item.jugcraft."+key]=key.replace("_"," ").title()
        save(A/f"models/item/{key}.json",dict(parent=M+"item/generated",textures=dict(layer0=J+"item/"+key)))
        save(A/f"items/{key}.json",dict(model=dict(type=M+"model",model=J+"item/"+key)))
    for key in BLOCKS+FITTINGS:
        lang["block.jugcraft."+key]=key.replace("_"," ").title()
        variants={"":dict(model=J+"block/"+key)}
        item=key
        if key=="hanging_root_sling":
            variants={"length="+str(i):dict(model=J+"block/"+key+"_"+str(i)) for i in range(4)}
            item+="_0"
        elif key=="drift_breccia":
            variants={"":[]}
            for tile in (key,key+"_ledge",key+"_cleft"):
                save(A/f"models/block/{tile}.json",dict(parent=M+"block/cube_all",textures=dict(all=J+"block/"+tile)))
                variants[""].append(dict(model=J+"block/"+tile,weight=2 if tile==key else 1))
        elif key=="salvager_walkplate":
            save(A/f"models/block/{key}.json",dict(parent=M+"block/cube_bottom_top",
                 textures=dict(side=J+"block/"+key+"_edge",top=J+"block/"+key,bottom=J+"block/"+key+"_edge")))
        elif key=="braided_towline":
            variants={"axis=y":dict(model=J+"block/"+key),"axis=z":dict(model=J+"block/"+key,x=90),
                      "axis=x":dict(model=J+"block/"+key,x=90,y=90)}
        elif key!="drift_root_pasty" and key not in FITTINGS:
            save(A/f"models/block/{key}.json",dict(parent=M+"block/cube_all",textures=dict(all=J+"block/"+key)))
        save(A/f"blockstates/{key}.json",dict(variants=variants))
        save(A/f"items/{key}.json",dict(model=dict(type=M+"model",model=J+"block/"+item)))
        loot(key)
    save(A/"lang/en_us.json",dict(sorted(lang.items())))
    tag("minecraft/tags/block/blocks_motion_no_leaves",list(BLOCKS[:6])+["salvage_cache","crab_cutter_hull","ice_hauler_hull","hauler_builders_plate"])
    tag("minecraft/tags/block/mineable/pickaxe",list(BLOCKS[:6])+["salvage_cache","crab_cutter_hull","ice_hauler_hull","tether_windlass","hauler_builders_plate"])
    recipe("harbor_shell_shingles",["MM","MM"],dict(M="grazer_molt"),8)
    recipe("salvager_walkplate",["MM","BB"],dict(M="grazer_molt",B="drift_breccia"),8)
    recipe("amber_mooring_lamp",["MIM","IBI","MIM"],dict(M="grazer_molt",I="drift_brine_ice",B="ice_seamed_breccia"),4)
    recipe("hanging_root_sling",["T T","RMR"],dict(T="#minecraft:string",R="tether_root",M="grazer_molt"))
    save(D/"recipe/drift_root_pasty.json",dict(type=M+"crafting_shapeless",category="misc",
        ingredients=[J+"tether_root",J+"tether_root",M+"wheat"],result=dict(id=J+"drift_root_pasty",count=1)))
    recipe("braided_towline",["T","R","T"],dict(T="#minecraft:string",R="tether_root"),6)
    recipe("harbor_sailcloth",["RRR","MMM"],dict(R="tether_root",M="grazer_molt"),6)
    recipe("tether_windlass",["MTM","DDD"],dict(M="grazer_molt",T="braided_towline",D="salvager_walkplate"))
    recipe("shell_sorting_table",["MSM","P P"],dict(M="grazer_molt",S="harbor_shell_shingles",P="salvager_walkplate"))
    discovery("grazer_molt","braided_towline","harbor_sailcloth","tether_windlass","shell_sorting_table")
    discovery("grazer_molt","harbor_shell_shingles","salvager_walkplate","amber_mooring_lamp")
    discovery("tether_root","hanging_root_sling","drift_root_pasty")


if __name__=="__main__":
    generate()
