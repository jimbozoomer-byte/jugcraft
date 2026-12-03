"""Build Jugcraft's timber-and-brass stable kit and the driver's woven rug."""
import json
import random
from pathlib import Path
from PIL import Image, ImageDraw
import connected_driver_rug
from model_writer import finish_elements

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSETS = ROOT / "assets/jugcraft"
DATA = ROOT / "data/jugcraft"
KIT = "block/reindeer_livery"
FACES = ("north", "east", "south", "west", "up", "down")
DIRECTIONS = ("north", "east", "south", "west")
GATE = "antler_stall_gate"
PLATE = "brass_stall_nameplate"
BIN = "reindeer_feed_bin"
HOOK = "stable_harness_hook"
RUG = "red_drivers_rug"


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8")


def texture(name, img):
    path = ASSETS / f"textures/{KIT}/{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def materials():
    palettes = {
        "ivory": ("#866c4a", "#b9976e", "#ddc094", "#f2d8ad"),
        "brass": ("#735039", "#a87840", "#c79a55", "#e6c681"),
        "letter_brass": ("#b78e54", "#d3aa66", "#e6c382", "#f0cf8b"),
        "lacquer": ("#57272b", "#813033", "#a94340", "#bf5950"),
        "leather": ("#332923", "#51392d", "#76503a", "#97694b"),
        "timber": ("#392b24", "#53392c", "#72513a", "#926e4a"),
        "grain": ("#9b642e", "#bb873a", "#dab15a", "#e9c97b"),
    }
    for index, (name, (shadow, base, mid, glint)) in enumerate(palettes.items()):
        rng = random.Random(1207 + index)
        img = Image.new("RGB", (16, 16), base)
        draw = ImageDraw.Draw(img)
        metal = name in ("brass", "letter_brass")
        for i in range(42 if name == "grain" else 20):
            x, y = rng.randrange(16), rng.randrange(16)
            length = rng.choice((1, 1, 2)) if metal or name == "grain" else rng.randrange(2, 7)
            color = rng.choice((base, mid, mid, shadow, glint))
            draw.line((x, y, min(15, x + length), y), fill=color)
        if name == "timber":
            draw.line((1, 5, 6, 5, 7, 6, 11, 6), fill=shadow)
            draw.line((8, 13, 11, 12, 14, 12), fill=mid)
        texture(name, img)

    image = Image.new("RGB", (32, 32))
    draw = ImageDraw.Draw(image)
    colors = ("#9e2934", "#a42e37", "#a82f3a", "#a22b33")
    for y in range(32):
        for x in range(32):
            image.putpixel((x, y), tuple(bytes.fromhex(colors[(3*x + 5*y + x//3) % 4][1:])))
    cream, gold, spruce = "#efdbab", "#d3a858", "#254c48"
    draw.rectangle((0, 0, 31, 31), outline="#611f2f")
    draw.rectangle((1, 1, 30, 30), outline=gold)
    draw.rectangle((3, 3, 28, 28), outline=spruce)
    draw.rectangle((4, 4, 27, 27), outline=cream)
    # Stepped eight-point Nordic star, four fir sprigs and four corner knots.
    cx, cy = 15, 15
    for dx, dy in ((0,1),(1,0),(0,-1),(-1,0)):
        for a, b in [(i, 0) for i in range(9)] + [(4, -1), (4,1), (5,-2), (5,2), (6,-2), (6,2), (7,-1), (7,1)]:
            x, y = cx + dx*a + dy*b, cy + dy*a - dx*b
            draw.rectangle((x, y, x+1, y+1), fill=cream)
    for x,y in ((7,7),(24,7),(7,24),(24,24)):
        draw.polygon([(x,y-2),(x+2,y),(x,y+2),(x-2,y)], fill=gold)
    draw.rectangle((14,14,17,17),fill=spruce)
    draw.rectangle((15,15,16,16),fill=gold)
    texture("rug",image)


def box(x0,y0,z0,x1,y1,z1,tex):
    return {"from":[x0,y0,z0],"to":[x1,y1,z1],"faces":{face:{"texture":"#"+tex} for face in FACES}}


def model(name, parts, particle="timber"):
    finish_elements(parts)
    mats = {face["texture"][1:] for part in parts for face in part["faces"].values()} | {particle}
    textures = {m: "jugcraft:" + KIT + "/" + m for m in sorted(mats)}
    textures["particle"] = "#" + particle
    write(ASSETS/f"models/{KIT}/{name}.json", {"parent":"minecraft:block/block","textures":textures,"elements":parts})


def ref(name, angle=0):
    value = {"model": f"jugcraft:{KIT}/{name}"}
    if angle:
        value["y"] = angle
    return value


def gate():
    variants = {}
    for opened in (False,True):
        for wall in (False,True):
            parts = []
            shift = -3 if wall else 0
            for right in (False,True):
                def leaf(x0,y0,z0,x1,y1,z1,mat, fixed=False):
                    if opened and not fixed:
                        x0,z0,x1,z1 = 1.25+z0-8, 8-(x1-1.25), 1.25+z1-8, 8-(x0-1.25)
                    if right:
                        x0,x1=16-x1,16-x0
                    parts.append(box(x0,y0+shift,z0,x1,y1+shift,z1,mat))
                leaf(0,3,6.75,2.5,15,9.25,"timber",True)
                leaf(.15,14.8,6.9,2.35,15.65,9.1,"brass",True)
                leaf(.6,5.8,6.55,2,7.6,9.45,"brass",True)
                leaf(.6,10.3,6.55,2,11.5,9.45,"brass",True)
                leaf(1.6,4.1,7.15,7.94,7.25,8.85,"lacquer")
                leaf(2,4.75,7.05,7.9,5.2,8.95,"brass")
                leaf(2,8.7,7.25,7.9,10.35,8.75,"timber")
                leaf(5,5.5,7.4,6.3,10.15,8.6,"timber")
                # Carved antler, sweeping inward with two upright tines.
                leaf(2,10,7.38,3.55,11.5,8.62,"ivory")
                leaf(3.05,11,7.38,4.6,12.22,8.62,"ivory")
                leaf(4.2,11.9,7.38,5.85,13.1,8.62,"ivory")
                leaf(5.4,12.8,7.45,7.12,13.85,8.55,"ivory")
                leaf(6.65,13.5,7.58,7.52,14.67,8.42,"ivory")
                leaf(3.3,11.75,7.48,4.2,13.65,8.52,"ivory")
                leaf(3,13.1,7.62,3.8,14.23,8.38,"ivory")
                leaf(5.05,12.65,7.51,5.95,14.95,8.49,"ivory")
                leaf(4.8,14.5,7.64,5.5,15.5,8.36,"ivory")
            suffix = GATE + ("_open" if opened else "") + ("_wall" if wall else "")
            model(suffix,parts)
            for i,direction in enumerate(DIRECTIONS):
                key = f"facing={direction},in_wall={str(wall).lower()},open={str(opened).lower()}"
                variants[key]=ref(suffix,i*90)
    state(GATE,variants)


def state(name, variants):
    write(ASSETS/f"blockstates/{name}.json",{"variants":variants})


def facing(name, part_sets, material="timber"):
    variants = {}
    for suffix, condition, parts in part_sets:
        model(name+suffix,parts,material)
        for i,direction in enumerate(DIRECTIONS):
            variants[f"facing={direction}"+condition] = ref(name+suffix,i*90)
    state(name,variants)


def nameplate():
    p = [box(1,5,14.5,15,11,16,"timber"),box(1.45,5.4,14,14.55,10.6,14.5,"brass"),
         box(2,6,13.55,14,10,14,"letter_brass")]
    for x in (1.75,13.6):
        for y in (5.9,9.6):
            p.append(box(x,y,13.45,x+.65,y+.65,14.1,"brass"))
    facing(PLATE,[("","",p)],"brass")


def feed_bin():
    p = [box(1.5,0,2.25,14.5,1.25,4.25,"timber"),box(1.5,0,11.75,14.5,1.25,13.75,"timber"),
         box(1.25,1,2.5,14.75,3,13.5,"timber"),box(1,2,2,15,9.1,3.45,"timber"),
         box(1,2,12.55,15,9.1,14,"timber"),box(1.25,2,3.45,2.8,9.1,12.55,"timber"),
         box(13.2,2,3.45,14.75,9.1,12.55,"timber")]
    for z in (1.8,12.4): p.append(box(.85,8.5,z,15.15,9.75,z+1.8,"lacquer"))
    for x in (1,13.3): p.append(box(x,8.5,3.6,x+1.7,9.75,12.4,"lacquer"))
    for x in (2.75,11.9):
        for z in (1.82,13.96): p.append(box(x,2.25,z,x+1.35,8.6,z+.23,"brass"))
    fills=[("",",level=0",p)]
    for n in range(1,4):
        y=3.35+(n-1)*1.95
        fills.append((f"_{n}",f",level={n}",p+[box(2.8,2.95,3.45,13.2,y,12.55,"grain"),
                    box(4.1,y,4.5,9.4,y+.4,8.2,"grain"),box(6,y,7.55,12,y+.65,10.75,"grain")]))
    facing(BIN,fills)


def hook():
    p = [box(5,4.7,14.4,11,11.9,16,"timber"),box(6.6,5.8,13.9,9.4,10.9,14.4,"brass"),
         box(7.2,7.35,10.15,8.8,9.05,14,"brass"),box(6.9,8.3,9.7,9.1,10.3,11.5,"brass")]
    rope=[box(6.05,2.45,11.5,7.1,8.9,12.45,"leather"), box(9.0,2.65,11.5,10.05,8.9,12.45,"leather"),
          box(6.95,1.8,11.5,9.1,3.3,12.45,"leather"),box(6.65,8.55,11.35,9.4,9.65,12.6,"leather"),
          box(8.75,3.45,11.2,10.3,4.85,12.75,"brass")]
    facing(HOOK,[("",",occupied=false",p),("_hung",",occupied=true",p+rope)])


def rug():
    fabric = box(0,.04,.55,16,1,15.45,"lacquer")
    fabric["faces"]["up"]={"texture":"#rug","uv":[0,0,16,16]}
    p=[fabric]
    for x in (1,3,5,7,9,11,13,15):
        for z in (0,15.3): p.append(box(x-.48,0,z,x+.48,.45,z+.7,"ivory"))
    model(RUG,p,"rug")
    state(RUG,{"":ref(RUG)})
    connected_driver_rug.generate(model, box, texture)


def ingredients(name, rows, key, count, unlock):
    rid="jugcraft:"+name
    write(DATA/f"recipe/{name}.json",{"type":"minecraft:crafting_shaped","category":"building",
          "pattern":rows,"key":{c:"minecraft:"+item for c,item in key.items()},"result":{"id":rid,"count":count}})
    write(DATA/f"advancement/recipes/building/{name}.json",{"parent":"minecraft:recipes/root","criteria":{
          "material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:"+unlock}]}}},
          "rewards":{"recipes":[rid]}})


def items_and_loot():
    for name in (GATE,PLATE,BIN,HOOK,RUG):
        rid="jugcraft:"+name
        write(ASSETS/f"items/{name}.json",{"model":{"type":"minecraft:model",**ref(name)}})
        entry={"type":"minecraft:item","name":rid}
        if name == PLATE:
            entry["modifier"]=[{"type":"minecraft:copy_components","source":"block_entity","include":["minecraft:custom_name"]}]
        pools=[{"rolls":1,"condition":{"type":"minecraft:survives_explosion"},"entries":[entry]}]
        if name in (BIN,HOOK):
            for n in range(1,4 if name==BIN else 2):
                test={"level":str(n)} if name==BIN else {"occupied":"true"}
                content={"type":"minecraft:item","name":"minecraft:"+("wheat" if name==BIN else "lead"),
                         "modifier":[{"type":"minecraft:set_count","count":n},{"type":"minecraft:explosion_decay"}]}
                pools.append({"rolls":1,"condition":{"type":"minecraft:match_block","blocks":rid,"state":test},"entries":[content]})
        write(DATA/f"loot_table/blocks/{name}.json",{"type":"minecraft:block","pools":pools,"random_sequence":"jugcraft:blocks/"+name})
    ingredients(GATE,["B B","PGP"," R "],{"B":"bone","P":"spruce_planks","G":"spruce_fence_gate","R":"red_dye"},1,"spruce_fence_gate")
    ingredients(PLATE,["GCG"," S "],{"G":"gold_nugget","C":"copper_ingot","S":"spruce_slab"},2,"copper_ingot")
    ingredients(BIN,["P P","SSS","I I"],{"P":"spruce_planks","S":"spruce_slab","I":"iron_nugget"},1,"spruce_planks")
    ingredients(HOOK,["SG"," I"],{"S":"spruce_slab","G":"gold_nugget","I":"iron_nugget"},2,"spruce_slab")
    ingredients(RUG,["STS","CRC"],{"S":"string","T":"yellow_dye","C":"red_carpet","R":"green_dye"},2,"red_carpet")


if __name__ == "__main__":
    materials()
    gate()
    nameplate()
    feed_bin()
    hook()
    rug()
    items_and_loot()

