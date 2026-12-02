"""Builder items, directional blockstates and survival recipes for the Scrapwater freight route."""
import json
import re

from goblin_ironworks import ASSETS, DATA, craftable, write
from tower import stairs_blockstate


# Each recipe lists its discovery ingredient, output count, rows and local ingredient symbols.
PLANK = "#minecraft:planks"
HULL = "jugcraft:salt_worn_hull_boards"
IRON = "minecraft:iron_nugget"
CHAIN = "minecraft:iron_chain"
STRING = "minecraft:string"
WOOL = "#minecraft:wool"
METAL = "jugcraft:riveted_iron_plating"
COPPER = "minecraft:copper_ingot"
RECIPES = {
    "salt_worn_hull_boards": (IRON,4,["PP","PP"," N"],{"P":PLANK,"N":IRON}),
    "salt_worn_hull_slab": (HULL,6,["PPP"],{"P":HULL}),
    "salt_worn_hull_stairs": (HULL,4,["P  ","PP ","PPP"],{"P":HULL}),
    "scrap_flashing": (METAL,4,["N  ","MMM"],{"N":IRON,"M":METAL}),
    "spliced_sailcloth_awning": (STRING,2,["WSW","P P"],{"W":WOOL,"S":STRING,"P":"minecraft:stick"}),
    "crooked_amber_sash": ("minecraft:yellow_stained_glass_pane",2,["PGP","GYG","PGP"],{"P":"minecraft:stick","G":"minecraft:glass_pane","Y":"minecraft:yellow_stained_glass_pane"}),
    "fishing_float_curtain": (STRING,2,["PPP","S S","G G"],{"P":"minecraft:stick","S":STRING,"G":"minecraft:cyan_stained_glass_pane"}),
    "forwarding_box": ("minecraft:paper",1,["PHP","IPI","PRP"],{"P":PLANK,"H":"minecraft:paper","I":IRON,"R":"minecraft:red_dye"}),
    "open_ballast_bin": ("minecraft:iron_ingot",1,[" I ","IPI","PPP"],{"I":"minecraft:iron_ingot","P":PLANK}),
    "tied_provision_sacks": ("minecraft:wheat",2,["S S","WHW"],{"S":STRING,"W":WOOL,"H":"minecraft:wheat"}),
    "fish_lot_tray": ("minecraft:cod",1,[" CF","PPP"],{"C":"minecraft:snowball","F":"minecraft:cod","P":PLANK}),
    "spliced_fluke_anchor": (METAL,1,[" C ","IMI","RMI"],{"C":CHAIN,"I":"minecraft:iron_ingot","M":METAL,"R":"minecraft:red_dye"}),
    "snatch_block_hook": (CHAIN,1,[" C ","NIN"," C "],{"C":CHAIN,"N":IRON,"I":"minecraft:iron_ingot"}),
    "hawser_coil": (STRING,2,["SSS","SIS","SSS"],{"S":STRING,"I":"minecraft:black_dye"}),
    "rivet_bucking_bench": (COPPER,1,["NIC","PPP","I I"],{"N":IRON,"I":"minecraft:iron_ingot","C":COPPER,"P":PLANK}),
    "crawler_tread_rack": (METAL,1,[" M ","ICI","PPP"],{"M":METAL,"I":"minecraft:iron_ingot","C":CHAIN,"P":PLANK}),
    "bilge_pump_outlet": (COPPER,2,["CC "," IC","  C"],{"I":IRON,"C":COPPER}),
    "hull_rib_bar_front": (HULL,2,["HHH","PRP","III"],{"H":HULL,"P":PLANK,"R":"minecraft:red_dye","I":IRON}),
    "header_keg": ("minecraft:barrel",1,[" B ","NCN","PPP"],{"B":"minecraft:barrel","N":IRON,"C":COPPER,"P":PLANK}),
    "bottle_pigeonholes": ("minecraft:glass_bottle",1,["PPP","GBG","PPP"],{"P":PLANK,"G":"minecraft:glass_bottle","B":"minecraft:green_dye"}),
    "mess_table": (HULL,1,["NGN","HHH","P P"],{"N":IRON,"G":"minecraft:green_carpet","H":HULL,"P":"minecraft:stick"}),
    "rag_hammock": (STRING,1,["S S","PWP","P P"],{"P":"minecraft:stick","S":STRING,"W":WOOL}),
    "sailcloth_privacy_screen": ("minecraft:white_wool",1,["PWP","PWP","S S"],{"W":WOOL,"P":"minecraft:stick","S":"minecraft:spruce_slab"}),
    "weighted_chart_table": ("minecraft:map",1,["NMC","HHH","P P"],{"N":IRON,"M":"minecraft:map","C":COPPER,"H":HULL,"P":"minecraft:stick"}),
    "swivel_spyglass": ("minecraft:spyglass",1,[" G "," NC","P P"],{"G":"minecraft:spyglass","N":IRON,"C":COPPER,"P":"minecraft:stick"}),
    "tide_staff": ("minecraft:white_dye",3,["PW","PN","PW"],{"P":"minecraft:stick","W":"minecraft:white_dye","N":IRON}),
    "sounding_ledger": ("minecraft:feather",1,["IF","PB"],{"I":"minecraft:ink_sac","F":"minecraft:feather","P":"minecraft:paper","B":"minecraft:book"}),
    "parrot_perch": ("minecraft:wheat_seeds",1,["PNP"," BC"," S "],{"P":"minecraft:stick","N":IRON,"B":"minecraft:bowl","C":"minecraft:wheat_seeds","S":"minecraft:spruce_slab"}),
    "rag_signal_pennants": (STRING,4,["SSS","W W"],{"S":STRING,"W":WOOL}),
}
MARKS = {"freight_stencil_plate": "minecraft:wheat", "freight_stencil_plate_fish": "minecraft:cod",
         "freight_stencil_plate_cog": "minecraft:copper_ingot"}
SIGNS = {"hanging_bottle_sign":"minecraft:glass_bottle", "hanging_wrench_sign":"minecraft:iron_ingot",
         "hanging_spool_sign":STRING}
for block, mark in MARKS.items():
    RECIPES[block] = (mark,3,["NNN"," M "],{"N":IRON,"M":mark})
for block, emblem in SIGNS.items():
    RECIPES[block] = (CHAIN,1,["PPP","C C","IEI"],{"P":PLANK,"C":CHAIN,"I":IRON,"E":emblem})

PARTS = {"spliced_fluke_anchor":6,"rag_hammock":2,"sailcloth_privacy_screen":2}
METALWORK = {"scrap_flashing","spliced_fluke_anchor","snatch_block_hook","rivet_bucking_bench",
             "crawler_tread_rack","bilge_pump_outlet","swivel_spyglass",*MARKS}
FABRIC = {"fishing_float_curtain","spliced_sailcloth_awning","rag_hammock","rag_signal_pennants",
          "tied_provision_sacks","hawser_coil","sailcloth_privacy_screen"}
LABELS = {
    "salt_worn_hull_boards":"Salt-Worn Hull Boards","salt_worn_hull_slab":"Salt-Worn Hull Slab",
    "salt_worn_hull_stairs":"Salt-Worn Hull Stairs","spliced_fluke_anchor":"Spliced-Fluke Anchor",
    "snatch_block_hook":"Snatch Block and Hook","bilge_pump_outlet":"Bilge-Pump Outlet",
    "hull_rib_bar_front":"Hull-Rib Bar Front","header_keg":"Header Keg and Drip Tray",
    "sounding_ledger":"Quill and Sounding Ledger","freight_stencil_plate":"Wheat Freight Stencil",
    "freight_stencil_plate_fish":"Fish Freight Stencil","freight_stencil_plate_cog":"Cracked Cog Freight Stencil",
}


def model_ref(name):
    return {"model":"jugcraft:block/"+name}


def directions(block):
    variants = {}
    for angle, side in enumerate(("north","east","south","west")):
        for part in range(PARTS.get(block,1)):
            key = "facing="+side
            model = block
            if block in PARTS:
                key += f",part={part}"
                model += f"_{part}"
            variants[key] = model_ref(model)
            if angle:
                variants[key]["y"] = angle * 90
    return {"variants":variants}


def hull_wood():
    boards = "salt_worn_hull_boards"
    variants = [dict(model_ref(boards),weight=16)]
    for angle in (0,90,180,270):
        variants.append(dict(model_ref(boards+"_plugged"),y=angle))
    write(ASSETS/f"blockstates/{boards}.json",{"variants":{"":variants}})
    surfaces = {face:"jugcraft:block/scrapwater_quay/"+tex for face,tex in
                (("side","hull"),("top","deck"),("bottom","deck"))}
    for name, parent in (("slab","slab"),("slab_top","slab_top"),("stairs","stairs"),
                         ("stairs_inner","inner_stairs"),("stairs_outer","outer_stairs")):
        write(ASSETS/f"models/block/salt_worn_hull_{name}.json",{"parent":"minecraft:block/"+parent,"textures":surfaces})
    slab, stairs = "salt_worn_hull_slab","salt_worn_hull_stairs"
    write(ASSETS/f"blockstates/{slab}.json",{"variants":{"type=bottom":model_ref(slab),"type=top":model_ref(slab+"_top"),"type=double":model_ref(boards)}})
    write(ASSETS/f"blockstates/{stairs}.json",stairs_blockstate("jugcraft:block/"+stairs))
    path = DATA/f"loot_table/blocks/{slab}.json"
    loot = json.loads(path.read_text())
    loot["pools"][0]["entries"][0]["modifier"] = {"type":"minecraft:set_count","count":2,
        "condition":{"type":"minecraft:match_block","blocks":"jugcraft:"+slab,"state":{"type":"double"}}}
    write(path,loot)


def generate():
    for block,(unlock,count,rows,keys) in RECIPES.items():
        craftable(block,rows,keys,count,unlock,block in PARTS)
        write(ASSETS/f"items/{block}.json",{"model":{"type":"minecraft:model",**model_ref(block)}})
        if block not in ("salt_worn_hull_boards","salt_worn_hull_stairs","salt_worn_hull_slab"):
            write(ASSETS/f"blockstates/{block}.json",directions(block))
    hull_wood()
    tag = DATA/"tags/item/scrapwater_trade_signs.json"
    write(tag,{"replace":False,"values":["jugcraft:"+id for id in ("hanging_key_sign",*SIGNS)]})
    for block,emblem in {**SIGNS,"hanging_key_sign":COPPER}.items():
        write(DATA/f"recipe/reface_{block}.json",{"type":"minecraft:crafting_shapeless","category":"building",
              "fabric:load_conditions":[{"condition":"jugcraft:feature_enabled","feature":"town"}],
              "ingredients":["#jugcraft:scrapwater_trade_signs",emblem],"result":{"id":"jugcraft:"+block}})
        write(DATA/f"advancement/recipes/building/reface_{block}.json",{
              "parent":"minecraft:recipes/root","fabric:load_conditions":[{"condition":"jugcraft:feature_enabled","feature":"town"}],
              "criteria":{"sign":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"#jugcraft:scrapwater_trade_signs"}]}}},
              "rewards":{"recipes":["jugcraft:reface_"+block]}})
    lang_path = ASSETS/"lang/en_us.json"
    text = lang_path.read_text(encoding="utf-8")
    lang = json.loads(text)
    additions = []
    for block in RECIPES:
        key = "block.jugcraft."+block
        label = LABELS.get(block,block.replace("_"," ").title())
        entry = json.dumps(key)+": "+json.dumps(label)
        if key not in lang:
            additions.append("  "+entry)
        elif label != lang[key]:
            text = re.sub(r'(?m)^  '+re.escape(json.dumps(key))+r': "(?:[^"\\]|\\.)*"', "  "+entry,text)
    if additions:
        text = text.rstrip().removesuffix("}").rstrip()+",\n"+",\n".join(additions)+"\n}\n"
    lang_path.write_text(text,encoding="utf-8")
    for tool, blocks in (("axe",set(RECIPES)-METALWORK-FABRIC),("pickaxe",METALWORK)):
        path = DATA.parent/f"minecraft/tags/block/mineable/{tool}.json"
        tags = json.loads(path.read_text(encoding="utf-8"))
        tags["values"].extend(sorted({"jugcraft:"+b for b in blocks}-set(tags["values"])))
        path.write_text(json.dumps(tags,indent=2)+"\n",encoding="utf-8")


if __name__ == "__main__":
    generate()
