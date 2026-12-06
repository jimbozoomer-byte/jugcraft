"""Krampus Hollow catalog, craft access, exploration and encounter rewards."""
from asset_png import save_rgba
import json
import krampus_art as art
import krampus_court as court
import hollow_bands as bands
import hollow_keepsakes as gifts
import krampus_land as land
import krampus_sites as sites
import hollow_registry as reg
import hollow_treasury as treasury
import hollow_lords
import hollow_journey
import hollow_snowfall as snowfall

TILES = {"wine_ribbon":"Mulled Ribbon", "ash_mint":"Ash Peppermint","black_icing":"Black Icing Shingles",
         "mourning_planks":"Mourning Fir Planks","black_parcel":"Coal Parcel","plum_parcel":"Damson Parcel",
         "bellstone":"Bellstone Bricks","gilt_bellstone":"Gilt Bellstone","cloven_tiles":"Cloven Tiles",
         "winter_ledger":"Dead Letter Tile","ember_glass":"Emberlight Glass","ghostlight":"Ghostlight Glass"}
ITEMS = {"crossing_bell":"Krampus Crossing Bell","stolen_ribbon":"Stolen Ribbon","winter_seal":"Seal of the Long Night",
         "rimeheart":"Rimeheart","midnight_star":"Midnight Star"}
HINTS = {"crossing_bell":"Ring in the Overworld to visit Krampus Hollow. Ring again to go home. Sneak and ring there for directions or type /krampus trail.",
         "stolen_ribbon":"Weave this into Hollow building materials or a winter seal.",
         "winter_seal":"Use on Gilt Bellstone in Krampus Hollow to call Krampus. Leave space around the stone.",
         "rimeheart":"A frozen heart from Krampus. Surround it with four diamonds and four gold ingots to make a Midnight Star.",
         "midnight_star":"Hold in your off hand for night vision and Haste."}
MESSAGES = {"stand":"Ring the bell on foot in the Overworld with room to stand.",
            "missing":"Krampus Hollow is unavailable on this server.",
            "blocked":"No safe landing. Try again after clearing space at the crossing or world spawn.",
            "welcome":"Welcome to Krampus Hollow. Sneak and ring for the nearest landmark. Choose a destination with /krampus trail post, mill or belfry. Ring normally or use /krampus home to return.",
            "outside":"This command works inside Krampus Hollow.",
            "quiet":"No bells answer nearby. Travel farther and listen again.",
            "trail":"%s  •  %s blocks  •  %s  •  X %s, Z %s",
            "landmark":"Hollow landmark", "post":"Misfit Post", "mill":"Ribbon Mill", "belfry":"Silent Belfry",
            **{k:k.title() for k in ("north","northeast","east","southeast","south","southwest","west","northwest","nearby")},
            "unavailable":"The seal needs Krampus Hollow, a non-Peaceful world and no Krampus nearby.",
            "room":"Clear a level space around the stone with at least four blocks of headroom."}
RECIPES = {
    "crossing_bell":([" R ","GBG"," P "],dict(R="red_wool",G="gold_ingot",B="bell",P="packed_ice"),1),
    "winter_seal":([" G ","RHR"," R "],dict(G="gold_ingot",R="!stolen_ribbon",H="honeycomb"),1),
    "midnight_star":(["GDG","DHD","GDG"],dict(G="gold_ingot",D="diamond",H="!rimeheart"),1),
}
for k,v in zip(TILES,["red_wool","quartz_block","deepslate_tiles","spruce_planks","coal_block","purple_wool",
                      "deepslate_bricks","gold_ingot","bone_block","paper","glowstone","sea_lantern"]):
    RECIPES[k]=(["VV","VR"],dict(V=v,R="!stolen_ribbon"),4)

TILES.update(reg.STONES)
TILES.update({k:title for k,(title,_) in reg.MASONRY.items()})
ITEMS.update(reg.ITEMS)
HINTS.update(reg.HINTS)
HINTS["stolen_ribbon"]="Use on one of the four masks in Krampus Hollow to challenge a keeper. Also used for crafting."
MESSAGES.update(reg.MESSAGES)
RECIPES.update(reg.RECIPES)
for k,(_,_,mat) in treasury.CAMP.items():
    RECIPES[k]=([" M ","RVR"," M "],dict(M="!black_mark",R="!stolen_ribbon",V=mat),1)
# One example teaches the pattern. Pay two marks for each additional copy.
COPIES={k for group in (*treasury.SETS.values(),*gifts.GROUPS.values()) for k in group}
COPIES.update(bands.FLAGS)
COPIES.update(snowfall.PIECES.keys()-{snowfall.FINALE})
RECIPES[snowfall.FINALE]=([" S ","VMA"," F "],dict(S="!sleigh_globe",V="!village_globe",M="!midnight_star",A="!airship_globe",F="!fair_globe"),1)
MESSAGES.update(finds="Off the trails, look for a fallen sleigh, broken glass dome, mail balloon and silent carousel. Collect their musical snow globes. Copy one between two Black Marks before crafting the Aurora Concert Globe.",
                encore="Aurora encore   •   Speed, Haste II and night vision for five minutes, plus a short heal.")
for k in sorted(COPIES):
    RECIPES[k]=(["MVM"],dict(M="!black_mark",V="!"+k),2)


def crown():
    model=gifts.mesh(treasury.diadem())
    for mat in model["textures"]:
        model["textures"][mat]="jugcraft:block/hollow/"+("brass" if mat=="particle" else mat)
    model["display"]={
        "head":{"translation":[0,17,0],"scale":[1.24]*3},
        "gui":{"rotation":[22,207,0],"translation":[0,2,0],"scale":[.93]*3},
        "ground":{"translation":[0,3,0],"scale":[.48]*3},
    }
    return model


def rid(name):
    return "jugcraft:krampus_"+name[1:] if name.startswith("!") else "minecraft:"+name


def pool(*items,rolls=1):
    entries=[]
    for value in items:
        name,_,count=value.partition(" ")
        e={"type":"minecraft:item","name":rid(name)}
        if count:e["modifier"]=[{"type":"minecraft:set_count","count":int(count)}]
        entries.append(e)
    return {"rolls":rolls,"entries":entries}


def generate(write,assets,data):
    land.terrain(write,data)
    sites.generate(data)
    path=assets/"lang/en_us.json"
    lang=json.loads(path.read_bytes())
    lang["biome.jugcraft.krampus_hollow"]="Krampus Hollow"
    lang["dimension.jugcraft.krampus_hollow"]="Krampus Hollow"
    lang["tag.item.jugcraft.concordance.instrument"]="Jug Nouveau Instruments"
    for k,v in HINTS.items():lang["hint.jugcraft.krampus."+k]=v
    for k,v in MESSAGES.items():lang["message.jugcraft.krampus."+k]=v
    import aurora_hart
    aurora_hart.generate(write,assets,data,lang)
    gifts.generate(write,assets,data,lang)
    tools={"axe":["jugcraft:krampus_"+name for name in gifts.PIECES],"pickaxe":[]}
    for k,title in (TILES|ITEMS).items():
        key="krampus_"+k
        block=k in TILES
        kind="block" if block else "item"
        lang[kind+".jugcraft."+key]=title
        model="jugcraft:"+kind+"/"+key
        write(assets/f"items/{key}.json",{"model":{"type":"minecraft:model","model":model}})
        if block:
            save_rgba(art.tile(k), assets/f"textures/block/{key}.png")
            write(assets/f"models/block/{key}.json",{"parent":"minecraft:block/cube_all","textures":{"all":model}})
            write(assets/f"blockstates/{key}.json",{"variants":{"":{"model":model}}})
            write(data/f"loot_table/blocks/{key}.json",{"type":"minecraft:block",
                "pools":[dict(pool("!"+k),condition={"type":"minecraft:survives_explosion"})]})
            tools["pickaxe" if k in reg.STONES or k in reg.MASONRY or k in ("bellstone","gilt_bellstone","cloven_tiles","winter_ledger") else "axe"].append("jugcraft:"+key)
        elif k=="wayfinder":
            import hollow_compass
            hollow_compass.generate(write,assets,key)
        elif k=="long_night_crown":
            write(assets/f"models/item/{key}.json",crown())
        else:
            save_rgba(art.icon(k), assets/f"textures/item/{key}.png")
            write(assets/f"models/item/{key}.json",{"parent":"minecraft:item/generated","textures":{"layer0":model}})
    for tool,values in tools.items():
        tag=data.parent/f"minecraft/tags/block/mineable/{tool}.json"
        doc=json.loads(tag.read_bytes())
        doc["values"].extend(x for x in values if x not in doc["values"])
        write(tag,doc)
    for name,(pattern,ingredients,count) in RECIPES.items():
        key="krampus_"+name
        item="jugcraft:"+key
        write(data/f"recipe/{key}.json",{"type":"minecraft:crafting_shaped","category":"building" if name in TILES else "equipment",
            "pattern":pattern,"key":{k:rid(v) for k,v in ingredients.items()},"result":{"id":item,"count":count}})
        hint="bell" if name=="crossing_bell" else "!rimeheart" if name=="midnight_star" else "!stolen_ribbon"
        if name in treasury.CAMP:hint="!black_mark"
        if name in COPIES:hint="!"+name
        if name=="royal_seal":hint="!winter_seal"
        if name==snowfall.FINALE:hint="!midnight_star"
        for h in reg.HOUSES.values():
            if name==h.favor:hint="!"+h.token
        write(data/f"advancement/recipes/krampus/{key}.json",{"parent":"minecraft:recipes/root",
            "criteria":{"found":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":rid(hint)}]}},
                        "known":{"trigger":"minecraft:recipe_unlocked","conditions":{"recipes":[item]}}},
            "requirements":[["found","known"]],"rewards":{"recipes":[item]}})
    for name,title,loot in [
        ("cinder_elf","Cinder Elf",[pool("!stolen_ribbon"),pool("coal 3","sweet_berries 2","gold_nugget 3")]),
        ("bell_thief","Bell Thief",[pool("!stolen_ribbon 2"),pool("gold_ingot","amethyst_shard 3","emerald")]),
        ("krampus","Krampus",[pool("!rimeheart"),pool("!stolen_ribbon 12"),pool("diamond 4"),pool("!gilt_bellstone 2")])]:
        if name=="krampus":loot.append(pool(*("!"+k for k in gifts.GROUPS[name])))
        else:loot.append(dict(pool("!coal_sack"),condition={"type":"minecraft:random_chance","chance":.06}))
        if name=="krampus":
            loot.extend([pool("netherite_ingot"),pool("enchanted_golden_apple","totem_of_undying","diamond_block"),pool("!black_mark 12")])
        else:loot.append(pool("!black_mark"))
        model,atlas=court.figure(name)
        write(assets/f"wildlife_models/{name}.json",model)
        save_rgba(atlas, assets/f"textures/entity/{name}.png")
        if name in ("cinder_elf","bell_thief"):
            lang["crew.jugcraft.captain"]="%s Captain"
            for crew,spec in bands.CREWS.items():
                save_rgba(bands.dress(model,atlas,crew,name=="bell_thief"), assets/f"textures/entity/{name}_{crew}.png")
                lang["crew.jugcraft."+crew]=spec[0]
                lang["hint.jugcraft.krampus."+crew+"_colors"]="Defeat the captain of the "+spec[0]+". The bell grants "+spec[5]+" to nearby members."
        lang["entity.jugcraft."+name]=title
        write(data/f"loot_table/entities/{name}.json",{"type":"minecraft:entity","pools":loot})
    rewards={
        "misfit_post":[pool("!winter_ledger 4"),pool("name_tag","golden_apple","diamond 2","emerald 6",rolls=2)],
        "ribbon_mill":[pool("!plum_parcel 4"),pool("!stolen_ribbon 8"),pool("diamond 3","gold_block","experience_bottle 12",rolls=2)],
        "silent_belfry":[pool("!winter_seal"),pool("diamond 4"),pool("enchanted_golden_apple","totem_of_undying","ancient_debris 2")]}
    for name,h in reg.HOUSES.items():
        model,atlas=hollow_lords.figure(h.lord)
        write(assets/f"wildlife_models/{h.lord}.json",model)
        save_rgba(atlas, assets/f"textures/entity/{h.lord}.png")
        lang["entity.jugcraft."+h.lord]=h.title_lord
        write(data/f"loot_table/entities/{h.lord}.json",{"type":"minecraft:entity","pools":[
            pool("!"+h.token),pool("!"+h.effigy),pool("!black_mark 6"),pool("diamond 4"),
            pool("ancient_debris 2","enchanted_golden_apple","totem_of_undying","gold_block 3"),
            pool(*("!"+k for k in treasury.SETS[name]))]})
        rewards[name]=[pool("diamond 3"),pool("emerald_block","gold_block","experience_bottle 16","golden_apple 3",rolls=2)]
    for name,bonus in rewards.items():
        if name in treasury.SETS:
            # Split the shelf in two so the guaranteed pair is always distinct.
            picks=list(treasury.SETS[name])
            for group in (picks[:3],picks[3:]):bonus.append(pool(*("!"+k for k in group)))
        else:bonus.append(pool(*("!"+k for k in gifts.GROUPS[name])))
        bonus.append(pool("!black_mark 4"))
        write(data/f"loot_table/chests/{name}.json",{"type":"minecraft:chest","pools":[pool("!stolen_ribbon 4"),
            pool("golden_carrot 5","pumpkin_pie 3","torch 16",rolls=2),*bonus]})
    write(data/"loot_table/chests/blackpine_hall.json",{"type":"minecraft:chest","pools":[
        pool("!winter_seal"),pool("!stolen_ribbon 8"),pool("!black_mark 10"),pool("diamond 6"),
        pool("enchanted_golden_apple","totem_of_undying","ancient_debris 3",rolls=2),
        pool("!tower","!toll_bell","!candelabrum"),pool("!vigil","!lantern","!parade_clock","!rose_cloche")]})
    write(data/"loot_table/chests/hollow_strongbox.json",{"type":"minecraft:chest","pools":[
        pool("!black_mark 8"),pool("ancient_debris 2"),pool("diamond_block","emerald_block 3","gold_block 4"),
        pool("enchanted_golden_apple","totem_of_undying","echo_shard 4","heart_of_the_sea")]})
    write(data/"loot_table/chests/cinder_camp.json",{"type":"minecraft:chest","pools":[
        pool("!stolen_ribbon 2"),pool("!black_mark 2"),pool("baked_potato 5","golden_carrot 3","bread 5"),
        pool("iron_ingot 5","emerald 2","gold_ingot 3"),pool("torch 10","packed_ice 3","bell"),pool("!wayfinder")]})
    for site,(_,pieces) in snowfall.SITES.items():
        globe,*trinkets=pieces
        write(data/f"loot_table/chests/{site}.json",{"type":"minecraft:chest","pools":[
            pool("!"+globe),pool(*("!"+k for k in trinkets)),pool("!black_mark 4"),pool("!stolen_ribbon 2"),
            pool("diamond 2","gold_block","emerald_block","echo_shard 2"),
            pool("golden_apple 2","experience_bottle 12","golden_carrot 8","amethyst_shard 16")]})
    hollow_journey.generate(write,data,lang)
    write(path,lang)
    path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
