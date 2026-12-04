"""Craftable furniture from the owner's nine December interior views."""
import json
from copy import deepcopy

import home_art
import home_college
import home_stable
import home_oriel
import home_dome
import home_market
import home_works
import home_vesper
import home_kettle
import market_stock
import home_fireside
import home_entry
import home_tree
import home_hall
import home_kitchen
import home_pantry
import home_lounge
import home_tv
import home_loft
import home_office
from model_writer import FACING_Y
from santa_table import LOAD_CONDITIONS

# Title, shapeless ingredients, tool, yield, state family.
CATALOG = {
    **home_hall.CATALOG,
    **home_kitchen.CATALOG,
    **home_pantry.CATALOG,
    **home_lounge.CATALOG,
    **home_tv.CATALOG,
    **home_loft.CATALOG,
    **home_office.CATALOG,
    **home_college.CATALOG,
    **home_stable.CATALOG,
    **home_oriel.CATALOG,
    **home_dome.CATALOG,
    **home_market.CATALOG,
    **home_works.CATALOG,
    **home_vesper.CATALOG,
    **home_kettle.CATALOG,
    "basket_ribbon_fir": ("Ribbon Fir in a Woven Basket","spruce_sapling spruce_leaves white_wool red_dye gold_nugget wheat","axe",1,"tower3"),
    "divided_light_door": ("Walnut Divided-Light Door","dark_oak_door glass_pane glass_pane","axe",1,"door"),
    "paneled_entry_door": ("Paneled Entry Door","dark_oak_door glass_pane gold_nugget","axe",1,"door"),
    "ivory_filigree_door": ("Ivory Filigree Door","birch_door glass_pane white_dye gold_nugget","axe",1,"door"),
    "gingham_valance": ("Butter Yellow Gingham Valance","yellow_wool white_carpet stick string","",2,"facing"),
    "woven_diamond_hanging": ("Woven Diamond Wall Hanging","white_wool black_dye brown_dye stick string","",1,"facing"),
    "gilt_hall_clock": ("Gilt Hall Clock","clock dark_oak_slab gold_nugget","axe",1,"facing"),
    "cream_wall_panel": ("Cream Paneled Wall","birch_planks birch_planks white_dye stick","axe",2,"facing"),
    "cream_door_casing": ("Cream Doorway Casing","jugcraft:cream_wall_panel birch_slab","axe",1,"facing"),
    "carved_mantel": ("Carved Timber Mantel","dark_oak_planks oak_slab dark_oak_slab stick","axe",1,"facing"),
    "mantel_houses": ("Miniature Mantel Houses","oak_slab brick white_dye green_dye","axe",1,"facing"),
    "mantel_tower": ("Miniature Mantel Tower","dark_oak_slab iron_nugget gold_nugget","axe",1,"facing"),
    "trailing_jade_vase": ("Trailing Jade Vase","flower_pot green_dye white_dye vine","pickaxe",1,"facing"),
    "white_iron_radiator": ("White Cast-Iron Radiator","iron_bars iron_bars white_dye iron_ingot","pickaxe",2,"facing"),
    "herringbone_parquet": ("Honey Herringbone Parquet","oak_planks birch_planks honeycomb","axe",2,"plain"),
    "potted_topiary": ("Potted Topiary","flower_pot stick spruce_leaves oak_leaves","axe",1,"facing"),
    "potted_hall_shrub": ("Potted Hall Shrub","flower_pot stick oak_leaves oak_leaves","axe",1,"facing"),
    "parlor_gramophone": ("Brass Horn Gramophone","jukebox jugcraft:brass_ingot gold_nugget","axe",1,"record"),
    "woven_fireside_pouf": ("Woven Fireside Pouf","wheat wheat brown_wool string","axe",1,"facing"),
    "brick_firebox": ("Recessed Brick Firebox","bricks campfire brick","pickaxe",1,"fire"),
    "iron_scroll_screen": ("Scrollwork Fire Screen","iron_bars black_dye iron_nugget","pickaxe",2,"facing"),
    "cream_base_cabinet": ("Cream Base Cabinet","chest oak_slab white_dye iron_nugget","axe",1,"cabinet"),
    "cream_kitchen_drawers": ("Cream Kitchen Drawers","chest oak_slab white_dye iron_nugget iron_nugget","axe",1,"cabinet"),
    "oak_countertop": ("Honey Oak Countertop","oak_slab oak_slab honeycomb","axe",4,"facing"),
    "coral_dot_rug": ("Coral Polka-Dot Rug","red_carpet white_dye string","",2,"plain"),
    "grouted_terracotta": ("Grouted Terracotta Tile","terracotta terracotta clay_ball","pickaxe",2,"plain"),
}


def tool_tags(write, data):
    # This pass follows the shared tag writers. Preserve optional object entries and their order.
    for tool in sorted({v[2] for v in CATALOG.values()} - {""}):
        path = data.parent/"minecraft/tags/block/mineable"/(tool+".json")
        tag = json.loads(path.read_bytes())
        present = {v if isinstance(v,str) else v["id"] for v in tag["values"]}
        for name,spec in CATALOG.items():
            if spec[2]==tool and "jugcraft:"+name not in present:
                tag["values"].append("jugcraft:"+name)
        write(path,tag)


    for registry in ("block","item"):
        fences = data.parent/"minecraft/tags"/registry/"fences.json"
        tag = json.loads(fences.read_bytes()) if fences.exists() else {"replace":False,"values":[]}
        for name in home_college.home_balcony.RAILS:
            if "jugcraft:"+name not in tag["values"]:
                tag["values"].append("jugcraft:"+name)
        write(fences,tag)
        beds = data.parent/"minecraft/tags"/registry/"beds.json"
        tag = json.loads(beds.read_bytes()) if beds.exists() else {"replace":False,"values":[]}
        if "jugcraft:teal_quilt_bed" not in tag["values"]:
            tag["values"].append("jugcraft:teal_quilt_bed")
        write(beds,tag)
        path = data.parent/"minecraft/tags"/registry/"wooden_doors.json"
        tag = json.loads(path.read_bytes())
        present = {v if isinstance(v,str) else v["id"] for v in tag["values"]}
        for name in home_entry.DOORS:
            if "jugcraft:"+name not in present:
                tag["values"].append("jugcraft:"+name)
        write(path,tag)


def ref(name, facing="north"):
    out = {"model":home_art.ROOT+name}
    if FACING_Y[facing]:
        out["y"] = FACING_Y[facing]
    return out


def states(name, family):
    if family=="meter":
        return {"variants":{f"facing={f},band={i}":ref(name+("_"+str(i) if i else ""),f) for f in FACING_Y for i in range(6)}}
    if family=="sign":
        return {"variants":{f"facing={f},sign={i}":ref(name+("_"+str(i) if i else ""),f) for f in FACING_Y for i in range(4)}}
    if family=="balustrade":
        return {"multipart":[{"apply":ref(name+"_post")}]+[
            {"when":{f:"true"},"apply":ref(name+"_side",f)} for f in FACING_Y]}
    if family=="door":
        # Swing about the hinge. Turning a two-sided leaf swaps the handle edge.
        variants = {}
        for facing in FACING_Y:
            for half in ("upper","lower"):
                for hinge,other,turn in (("left","right",90),("right","left",-90)):
                    for opened in (False,True):
                        key = f"facing={facing},half={half},hinge={hinge},open={str(opened).lower()}"
                        part = name+"_"+half+"_"+(other if opened else hinge)
                        variants[key] = {"model":home_art.ROOT+part,"y":(FACING_Y[facing]+(turn if opened else 0))%360}
        return {"variants":variants}
    if family=="bed":
        return {"variants":{f"facing={f},part={half}":ref(name+"_"+half,f)
                            for f in FACING_Y for half in ("foot","head")}}
    if family=="mat":
        return {"variants":{f"facing={f},part={i}":ref(name+"_"+str(i),f)
                            for f in FACING_Y for i in range(4)}}
    if family=="sofa":
        return {"variants":{f"facing={f},part={i}":{"model":home_art.ROOT+name+"_"+str(i),"y":(FACING_Y[f]+180)%360}
                            for f in FACING_Y for i in range(2)}}
    if family=="storage2":
        return {"variants":{f"facing={f},part={i},open={o}":ref(name+"_"+str(i)+("_open" if i==0 and o=="true" else ""),f)
                            for f in FACING_Y for i in range(2) for o in ("true","false")}}
    if family.startswith("tower"):
        return {"variants":{f"facing={f},part={i}":ref(name+"_"+str(i),f)
                            for f in FACING_Y for i in range(int(family[-1]))}}
    if family=="plain":
        return {"variants":{"":ref(name)}}
    switches = {"record":("has_record","_playing"), "fire":("lit","_lit"), "cabinet":("open","_open")}
    variants = {}
    for facing in FACING_Y:
        key = "facing="+facing
        if family in switches:
            prop,suffix = switches[family]
            variants[key+","+prop+"=false"] = ref(name,facing)
            variants[key+","+prop+"=true"] = ref(name+suffix,facing)
        else:
            assert family=="facing", family
            variants[key] = ref(name,facing)
    return {"variants":variants}


def loot(name):
    return {"type":"minecraft:block","pools":[{"rolls":1,"condition":{"type":"minecraft:survives_explosion"},
             "entries":[{"type":"minecraft:item","name":"jugcraft:"+name}]}],
            "random_sequence":"jugcraft:blocks/"+name}


ROOMS = (home_fireside, home_entry, home_tree, home_hall, home_kitchen, home_pantry, home_lounge, home_tv, home_loft, home_office, home_college, home_stable, home_oriel, home_dome, home_market, home_works, home_vesper, home_kettle)


def textures(assets):
    folder = assets/"textures/block/home"
    folder.mkdir(parents=True,exist_ok=True)
    art = home_art.materials()
    for room in ROOMS:
        if hasattr(room,"paintings"):
            art.update(room.paintings())
    used = {t.removeprefix(home_art.ROOT) for m in models().values()
            for t in m["textures"].values() if t.startswith(home_art.ROOT)}
    for name in sorted(used):
        art[name].save(folder/(name+".png"))


def models():
    out = {}
    for room in ROOMS:
        group = room.models()
        assert not out.keys() & group.keys(), out.keys() & group.keys()
        out.update(group)
    return out


def small_copy(pieces, names, family):
    # Keep full texel spacing between details. Shrink the complete object using
    # display transforms so small decorations do not collapse onto each other.
    size = 2 if family in ("mat","bed","sofa") else len(names)
    parts = []
    for row,name in enumerate(names):
        for p in deepcopy(pieces[name]["elements"]):
            def fit(v):
                if family=="sofa":
                    offset = (8-16*row,0,0)
                elif family=="mat":
                    offset = (16*(row%2)-8,0,16*(row//2)-8)
                elif family=="bed":
                    offset = (0,3,16*row-8)
                else:
                    offset = (0,16*row-8*(size-1),0)
                return [round(a+b,5) for a,b in zip(v,offset)]
            for key in ("from","to"):
                p[key] = fit(p[key])
            if "rotation" in p:
                p["rotation"]["origin"] = fit(p["rotation"]["origin"])
            parts.append(p)
    out = home_art.model(parts,pieces[names[0]]["textures"]["particle"].removeprefix(home_art.ROOT))
    out["display"] = {}
    for slot,angles,scale in (("gui",[16,205,0],.91),("ground",[0,0,0],.37),("fixed",[0,180,0],.92),
                              ("head",[0,0,0],1),("thirdperson_righthand",[75,45,0],.42),
                              ("thirdperson_lefthand",[75,45,0],.42),("firstperson_righthand",[0,45,0],.49),
                              ("firstperson_lefthand",[0,225,0],.49)):
        out["display"][slot] = {"rotation":angles,"scale":[round(scale/size,4)]*3}
    out["display"]["ground"]["translation"] = [0,3,0]
    return out


def generate(write, assets, data):
    for name in CATALOG:
        existing = assets/"blockstates"/(name+".json")
        if existing.exists() and home_art.ROOT not in existing.read_text(encoding="utf8"):
            raise ValueError(f"Another block already owns {name}")
    tool_tags(write,data)
    lang = assets/"lang/en_us.json"
    labels = json.loads(lang.read_bytes())
    labels.update({"kettle.jugcraft."+k:v for k,v in home_kettle.MESSAGES.items()})
    labels.update({"vesper.jugcraft."+k:v for k,v in home_vesper.MESSAGES.items()})
    labels["encyclopedia.jugcraft.page.night_garden"] = "Styx’s Field Lessons"
    labels.update({"works.jugcraft."+k:v for k,v in home_works.MESSAGES.items()})
    labels.update({"dome.jugcraft."+k:v for k,v in home_dome.MESSAGES.items()})
    pieces = models()
    for name,m in pieces.items():
        write(assets/"models/block/home"/(name+".json"),m)
    for name,(title,ingredients,tool,count,family) in CATALOG.items():
        labels["block.jugcraft."+name] = title
        ingredients = [i if ":" in i else "minecraft:"+i for i in ingredients.split()]
        filename = name+".json"
        state = states(name,family)
        refs=(part["apply"] for part in state["multipart"]) if "multipart" in state else state["variants"].values()
        assert all(v["model"].removeprefix(home_art.ROOT) in pieces for v in refs)
        if family=="balustrade":
            import diagonal_connections as diagonal
            side=name+"_side"
            arm="jugcraft:block/diagonal/"+name
            write(assets/"models/block/diagonal"/filename,{"parent":home_art.ROOT+side,
                  "elements":diagonal.turned(pieces[side]["elements"])})
            state["multipart"]+=diagonal.diagonal_parts(arm)
        write(assets/"blockstates"/filename,state)
        item = ref(name+"_lit" if family=="fire" else name)
        drops = loot(name)
        if family in ("door","sofa","mat","bed") or family.startswith(("tower","storage")):
            if family=="door":
                names = [name+"_lower_left",name+"_upper_left"]
                drops["pools"][0]["entries"][0]["condition"] = {
                    "type":"minecraft:match_block","blocks":"jugcraft:"+name,"state":{"half":"lower"}}
            elif family=="bed":
                names = [name+"_head",name+"_foot"]
                drops["pools"][0]["entries"][0]["condition"] = {
                    "type":"minecraft:match_block","blocks":"jugcraft:"+name,"state":{"part":"head"}}
            elif family=="mat":
                names = [name+"_"+str(i) for i in range(4)]
            elif family=="sofa":
                names = [name+"_0",name+"_1"]
            else:
                names = [name+"_"+str(i) for i in range(int(family[-1]))]
            write(assets/"models/item/home"/filename,small_copy(pieces,names,family))
            item = {"model":"jugcraft:item/home/"+name}
        write(assets/"items"/filename,{"model":{"type":"minecraft:model",**item}})
        write(data/"loot_table/blocks"/filename,drops)
        write(data/"recipe"/filename,{"type":"minecraft:crafting_shapeless","category":"misc",
              "fabric:load_conditions":LOAD_CONDITIONS,"ingredients":ingredients,
              "result":{"id":"jugcraft:"+name,"count":count}})
        write(data/"advancement/recipes/misc"/filename,{
              "parent":"minecraft:recipes/root","fabric:load_conditions":LOAD_CONDITIONS,
              "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":ingredients[0]}]}}},
              "rewards":{"recipes":["jugcraft:"+name]}})
    market_stock.generate(write,assets)
    write(lang,labels)
