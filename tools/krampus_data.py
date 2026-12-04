"""Krampus Hollow catalog, craft access, exploration and encounter rewards."""
import json
import krampus_art as art
import krampus_court as court
import hollow_keepsakes as gifts
import krampus_land as land
import krampus_sites as sites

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
            art.tile(k).save(assets/f"textures/block/{key}.png")
            write(assets/f"models/block/{key}.json",{"parent":"minecraft:block/cube_all","textures":{"all":model}})
            write(assets/f"blockstates/{key}.json",{"variants":{"":{"model":model}}})
            write(data/f"loot_table/blocks/{key}.json",{"type":"minecraft:block",
                "pools":[dict(pool("!"+k),condition={"type":"minecraft:survives_explosion"})]})
            tools["pickaxe" if k in ("bellstone","gilt_bellstone","cloven_tiles","winter_ledger") else "axe"].append("jugcraft:"+key)
        else:
            art.icon(k).save(assets/f"textures/item/{key}.png")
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
        model,atlas=court.figure(name)
        write(assets/f"wildlife_models/{name}.json",model)
        atlas.save(assets/f"textures/entity/{name}.png",optimize=True)
        lang["entity.jugcraft."+name]=title
        write(data/f"loot_table/entities/{name}.json",{"type":"minecraft:entity","pools":loot})
    rewards={
        "misfit_post":[pool("!winter_ledger 4"),pool("name_tag","golden_apple","diamond 2","emerald 6",rolls=2)],
        "ribbon_mill":[pool("!plum_parcel 4"),pool("!stolen_ribbon 8"),pool("diamond 3","gold_block","experience_bottle 12",rolls=2)],
        "silent_belfry":[pool("!winter_seal"),pool("diamond 4"),pool("enchanted_golden_apple","totem_of_undying","ancient_debris 2")]}
    for name,bonus in rewards.items():
        bonus.append(pool(*("!"+k for k in gifts.GROUPS[name])))
        write(data/f"loot_table/chests/{name}.json",{"type":"minecraft:chest","pools":[pool("!stolen_ribbon 4"),
            pool("golden_carrot 5","pumpkin_pie 3","torch 16",rolls=2),*bonus]})
    write(path,lang)
    path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
