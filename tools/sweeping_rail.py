"""Original Rail Bender and continuous quarter-circle track art. OpenAI Codex (GPT-6).

Keep the arc cuts in sync with SweepingRail.makePieces. Sample global pixel centres,
including a half block of overhang on each edge. Exactly one cell owns a given angle.
The timber below and metal above meet the next model even across a chunk boundary.
"""
from asset_png import save_rgba
import json
import math
from PIL import Image

MOD = "jugcraft"


def pieces():
    for n in (5, 9):
        r = n - .5
        cuts = sorted([0, math.pi / 2] + [fn(i / r) for i in range(1, n) for fn in (math.asin, math.acos)])
        for a, b in zip(cuts, cuts[1:]):
            mid = (a + b) / 2
            yield n, int(n - r * math.cos(mid)), int(r * math.sin(mid)), a, b


def paint(piece):
    n, x, z, lo, hi = piece
    r = n - .5
    timber = Image.new("RGBA", (64, 64))
    metal = Image.new("RGBA", (64, 64))
    count = round(math.pi * r)   # two sleepers per block
    pitch = math.pi * r / (2 * count)
    for v in range(64):
        for u in range(64):
            dx, dz = n - x + .5 - (u + .5) / 32, z - .5 + (v + .5) / 32
            a = math.atan2(dz, dx)
            if not lo <= a < hi:
                continue
            across = math.hypot(dx, dz) - r
            t = a * r / pitch
            along = ((t % 1) - .5) * pitch
            grain = (int(t)*7 + int(along*48)*13 + math.floor(across*7)) % 9
            width = .464 + (int(t)*7 % 3)/96
            if abs(along) < .122 and abs(across) < width:
                c = ("#925c38", "#865336", "#9f6a43", "#ac7849")[grain % 4]
                if along < -.081:
                    c = "#c09058"
                if along > .074 or abs(across) > width-.035:
                    c = "#533528"
                timber.putpixel((u,v), tuple(bytes.fromhex(c[1:])) + (255,))
            d = abs(across) - .331
            c = None
            if abs(d) < .105 and abs(along) < .081:
                c = "#584a3c"
                if d < -.052 and abs(along) < .03:
                    c = "#f2bb59"
            if abs(d) < .055:
                c = "#504b51" if d > .027 else "#e1e0d1" if d < -.015 else "#a5a9aa"
                if (t % 4)*pitch < .032:
                    c = "#71635b"
            if c:
                metal.putpixel((u,v),tuple(bytes.fromhex(c[1:])) + (255,))
    return timber, metal


def tool():
    # Brass quadrant, steel rollers with copper hubs and a wrapped crank.
    rows = (
        ".........######.",
        "......###HHH###.",
        "....##YYBsWWsB#.",
        "...#YBOB#WCOsO#.",
        "..#YOB###sSs###.",
        "..#B#WWs#..#....",
        ".#YO#WCsS#......",
        ".#BO#ssSWH#.....",
        ".#YO.##SHWH#Y#..",
        "#H##...#SH#YO#..",
        "#YWs#...##YOr#..",
        "#BWC#...#YOrRr#.",
        "#YsS#..#YO#rRrr#",
        "#O##....#..#rRr#",
        "####........#rr#",
        ".............##.",
    )
    colors = dict(zip("#HYBOWsSChrR", ("28212b","fff6bb","ffcf59","dc8b32","96502c",
                      "e0ece1","97a3ab","4c4c5c","f49744","917148","863e2c","e98643"), strict=True))
    im = Image.new("RGBA", (16,16))
    for y,row in enumerate(rows):
        assert len(row)==16
        for x,c in enumerate(row):
            if c!=".":
                im.putpixel((x,y),tuple(bytes.fromhex(colors[c]))+(255,))
    return im


def generate(write,assets,data):
    name="sweeping_rail"
    variants={}
    art=assets/"textures/block/railway"
    art.mkdir(parents=True,exist_ok=True)
    for i,piece in enumerate(pieces()):
        key=f"{name}_{i}"
        textures={"particle":"minecraft:block/rail"}
        elements=[]
        for j,(layer,img) in enumerate(zip(("ties","steel"),paint(piece),strict=True)):
            tex=key+"_"+layer
            save_rgba(img, art/(tex+".png"))
            textures[layer]=f"{MOD}:block/railway/{tex}"
            height=.6 if j==0 else 1
            elements.append({"from":[-8,height-.05,-8],"to":[24,height,24],
                "faces":{"up":{"uv":[0,0,16,16],"texture":"#"+layer},
                         "down":{"uv":[0,16,16,0],"texture":"#"+layer}}})
        write(assets/"models/block"/(key+".json"),{"ambientocclusion":False,"textures":textures,"elements":elements})
        for turns,face in enumerate(("north","east","south","west")):
            variants[f"piece={i},facing={face}"]={"model":f"{MOD}:block/{key}","y":90*turns}
    write(assets/"blockstates/sweeping_rail.json",{"variants":variants})
    save_rgba(tool(), assets/"textures/item/rail_bender.png")
    write(assets/"models/item/rail_bender.json",{"parent":"minecraft:item/generated","textures":{"layer0":"jugcraft:item/rail_bender"}})
    write(assets/"items/rail_bender.json",{"model":{"type":"minecraft:model","model":"jugcraft:item/rail_bender"}})
    write(data/"recipe/rail_bender.json",{"fabric:load_conditions":[{"condition":"jugcraft:feature_enabled","feature":"machines"}],"type":"minecraft:crafting_shaped","category":"equipment","pattern":[" CI","CI ","  S"],
        "key":{"C":"minecraft:copper_ingot","I":"minecraft:iron_ingot","S":"minecraft:stick"},"result":{"id":"jugcraft:rail_bender"}})
    write(data/"advancement/recipes/rail_bender.json",{"parent":"minecraft:recipes/root",
        "criteria":{"track":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:rail"}]}}},
        "rewards":{"recipes":["jugcraft:rail_bender"]}})
    write(data/"loot_table/blocks/sweeping_rail.json",{"type":"minecraft:block","pools":[{"rolls":1,
        "entries":[{"type":"minecraft:item","name":"minecraft:rail"}],"condition":{"type":"minecraft:survives_explosion"}}]})
    for tag in ("rails","mineable/pickaxe"):
        p=data.parent/"minecraft/tags/block"/(tag+".json")
        d=json.loads(p.read_bytes()) if p.exists() else {"replace":False,"values":[]}
        if "jugcraft:sweeping_rail" not in d["values"]:
            d["values"].append("jugcraft:sweeping_rail")
        write(p,d)
    p=assets/"lang/en_us.json"
    d=json.loads(p.read_bytes())
    d.update({"item.jugcraft.rail_bender":"Rail Bender","block.jugcraft.sweeping_rail":"Sweeping Rail"})
    write(p,d)
