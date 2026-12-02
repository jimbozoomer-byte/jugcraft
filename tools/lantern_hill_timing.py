"""Racecourse fittings. Run from any directory to regenerate models, textures and survival data."""
import json
from pathlib import Path

from PIL import Image, ImageDraw
from model_writer import fit_uvs

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ART = ROOT / "assets/jugcraft"
DATA = ROOT / "data/jugcraft"
NAMES = {
    "screen.jugcraft.lantern_hill.unclaimed": "Open record",
    "screen.jugcraft.lantern_hill.sled": "Sled",
    "block.jugcraft.tarred_tow_rope": "Tarred Tow Rope",
    "block.jugcraft.lantern_hill_slalom_flag": "Numbered Slalom Flag",
    "block.jugcraft.groomed_snow_slab": "Groomed Snow Slab",
    "block.jugcraft.lantern_hill_start_gate": "Lantern Hill Drop Gate",
    "block.jugcraft.lantern_hill_record_board": "Lantern Hill Record Board",
    "route.jugcraft.lantern_hill.hairpin": "Hairpin",
    "route.jugcraft.lantern_hill.tunnel": "Lantern Tunnel",
    "hint.jugcraft.lantern_hill.start": "Clock started · Red flags for the Hairpin, blue for the Lantern Tunnel",
    "hint.jugcraft.lantern_hill.retry": "Run expired. Return to the starting gate.",
    "hint.jugcraft.lantern_hill.clock": "Lantern Hill · %s",
    "hint.jugcraft.lantern_hill.finish": "%s · %s at the bell",
    "hint.jugcraft.lantern_hill.record": "%s · New course record! %s",
    "hint.jugcraft.lantern_hill.missed": "Missed a flag. Catch the tow for another run.",
    "hint.jugcraft.lantern_hill.row": "%s   %s   %s",
    "hint.jugcraft.lantern_hill.empty": "%s   —",
}
GATE = "lantern_hill_start_gate"
BOARD = "lantern_hill_record_board"
SLAB = "groomed_snow_slab"


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, separators=(",", ":")) + "\n", encoding="utf8")


def element(a, b, material, front=False):
    faces = {side: {"texture": "#" + material} for side in ("north", "south", "west", "east", "up", "down")}
    if front:
        faces["north"] = {"texture": "#chalk", "uv": [0, 0, 16, 16]}
    return {"from": a, "to": b, "faces": faces}


def model(name, parts):
    fit_uvs(parts)
    textures = {"wood": "minecraft:block/spruce_planks", "iron": "minecraft:block/iron_block",
                "dark": "minecraft:block/stripped_dark_oak_log", "red": "minecraft:block/red_concrete",
                "cream": "minecraft:block/sandstone_top", "brass": "minecraft:block/cut_copper",
                "chalk": "jugcraft:block/lantern_hill_chalk", "particle": "minecraft:block/spruce_planks"}
    write(ART / f"models/block/{name}.json", {"parent":"minecraft:block/block","textures":textures,"elements":parts})


def chalk():
    im = Image.new("RGB", (32, 32), "#283b3a")
    d = ImageDraw.Draw(im)
    d.line((2,8,29,8), fill="#8eaa99")
    # Checkered heading and three chalk timing lines. The live times are read by interacting.
    for x in range(4, 28, 3):
        y = 2 if x % 2 else 4
        d.rectangle((x,y,x+2,y+1), fill="#e1d9b4")
    for y,color in ((13,"#df907d"),(20,"#e6c784"),(27,"#99c6cb")):
        d.line((3,y-1,4,y+1,8,y+1,10,y-1), fill=color)
        d.line((5,y-1,8,y-1), fill=color)
        for x in (16,20,25):
            d.line((x,y,x+2,y),fill="#c9cbb9")
    p = ART / "textures/block/lantern_hill_chalk.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)


def assets():
    chalk()
    box = element
    mast = [box([0,0,3],[8,2,13],"dark"),box([2,2,5],[6,16,11],"wood"),
            box([1,6,4],[7,10,12],"iron"),box([2,15,5],[6,16,11],"red")]
    model(GATE, mast+[box([4,7,6],[22,9.5,10],"cream")]+
          [box([x,6.9,5.9],[x+2,9.6,10.1],"red") for x in (8,14,20)])
    model(GATE+"_open",mast+[box([3.5,8,6],[6,25,10],"cream")]+
          [box([3.4,y,5.9],[6.1,y+2,10.1],"red") for y in (12,18,23)])
    model(BOARD,[box([1,0,3],[4,8,13],"dark"),box([12,0,3],[15,8,13],"dark"),
                 box([0,5,6],[16,16,10],"wood"),box([1,6,5.8],[15,15,6],"dark",True),
                 box([0,4.8,4],[16,5.8,10.3],"brass"),box([3,5.8,4],[6,6.4,5],"cream")])
    for name in (GATE,BOARD):
        variants = {}
        for facing,angle in (("north",0),("east",90),("south",180),("west",270)):
            for suffix,modelname in ([(",open=false",name),(",open=true",name+"_open")] if name==GATE else [("",name)]):
                variants["facing="+facing+suffix] = {"model":"jugcraft:block/"+modelname, "y":angle}
        write(ART/f"blockstates/{name}.json", {"variants":variants})
    for suffix,parent in (("","slab"),("_top","slab_top")):
        write(ART/f"models/block/{SLAB}{suffix}.json", {"parent":"minecraft:block/"+parent,
              "textures":{axis:"minecraft:block/snow" for axis in ("top","bottom","side")}})
    write(ART/f"blockstates/{SLAB}.json", {"variants":{"type=bottom":{"model":"jugcraft:block/"+SLAB},
          "type=top":{"model":"jugcraft:block/"+SLAB+"_top"}, "type=double":{"model":"minecraft:block/snow_block"}}})
    for name in (GATE,BOARD,SLAB):
        write(ART/f"items/{name}.json", {"model":{"type":"minecraft:model","model":"jugcraft:block/"+name}})


def recipes():
    patterns = {GATE:([" WR"," PF"," PP"], {"W":"minecraft:white_dye","R":"minecraft:red_dye",
                                           "F":"minecraft:iron_nugget","P":"minecraft:spruce_planks"}),
                BOARD:(["SSS","SBS","P P"], {"S":"minecraft:stick","B":"minecraft:polished_deepslate","P":"minecraft:spruce_planks"}),
                SLAB:(["SSS"],{"S":"minecraft:snow_block"})}
    for name,(rows,keys) in patterns.items():
        write(DATA/f"recipe/{name}.json", {"type":"minecraft:crafting_shaped","category":"building",
              "pattern":rows,"key":keys,"result":{"id":"jugcraft:"+name,"count":6 if name==SLAB else 1}})
        write(DATA/f"advancement/recipes/building/{name}.json",
              {"parent":"minecraft:recipes/root","criteria":{"found":{"trigger":"minecraft:inventory_changed",
               "conditions":{"items":[{"items":list(keys.values())[-1]}]}}},"rewards":{"recipes":["jugcraft:"+name]}})
        if name==SLAB:
            other = json.loads((DATA/"loot_table/blocks/salt_worn_hull_slab.json").read_text())
            other = json.loads(json.dumps(other).replace("salt_worn_hull_slab", SLAB))
        else:
            other={"type":"minecraft:block","pools":[{"rolls":1,"condition":{"type":"minecraft:survives_explosion"},
                   "entries":[{"type":"minecraft:item","name":"jugcraft:"+name}]}]}
        write(DATA/f"loot_table/blocks/{name}.json",other)


if __name__=="__main__":
    assets()
    recipes()

