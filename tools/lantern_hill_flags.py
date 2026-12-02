"""Slalom flags and the full-size tarred rope carried by the goblin tow sheaves."""
import json
from pathlib import Path

from PIL import Image
from model_writer import fit_uvs

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSETS = ROOT / "assets/jugcraft"
DATA = ROOT / "data/jugcraft"
FLAG = "lantern_hill_slalom_flag"
ID = "jugcraft:" + FLAG
DIR = "block/lantern_hill"
GLYPHS = [
    ("010","110","010","010","111"), ("111","001","111","100","111"),
    ("111","001","111","001","111"), ("101","101","111","001","001"),
    ("111","100","111","001","111"), ("111","100","111","101","111"),
]


def write(path, obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,separators=(",",":"))+"\n",encoding="utf8")


def paint(number):
    palettes = [
        ("#792c33","#9e4145","#b5524a"), ("#17565e","#246d75","#398085"),
        ("#826020","#9e7428","#b38a36"),
    ]
    dark,mid,light=palettes[(number-1)//2]
    image=Image.new("RGB",(16,16),mid)
    for y in range(16):
        for x in range(16):
            color=light if (x+2*y)%9==0 else mid
            if y in (0,15) or x in (0,15): color=dark
            if x in (2,13) and y%3!=0: color=light
            image.putpixel((x,y),tuple(bytes.fromhex(color[1:])))
    for y, row in enumerate(GLYPHS[number-1]):
        for x,c in enumerate(row):
            if c=="1":
                for j in range(2):
                    for i in range(2): image.putpixel((5+2*x+i,3+2*y+j),(250,231,176))
    path=ASSETS / f"textures/{DIR}/flag_{number}.png"
    path.parent.mkdir(parents=True,exist_ok=True)
    image.save(path)


def box(lo,hi,tex):
    return {"from":lo,"to":hi,"faces":{face:{"texture":"#"+tex} for face in ("down","up","north","south","east","west")}}


def generate():
    pole=box([2,0,7],[4,16,9],"pole")
    ferrule=box([1.7,0,6.7],[4.3,2,9.3],"shoe")
    cross=box([2,14,7],[15,16,9],"pole")
    flag=box([4,4,7.4],[15,14,8.6],"cloth")
    for face in ("north","south"):
        flag["faces"][face]["uv"]=[0,0,16,16]
    for face in ("down","up","east","west"):
        flag["faces"][face]["uv"]=[0,0,1,16]
    for n in range(1,7):
        paint(n)
        model={"parent":"minecraft:block/block","textures":{"particle":"#cloth","cloth":f"jugcraft:{DIR}/flag_{n}",
               "pole":"minecraft:block/stripped_spruce_log","shoe":"minecraft:block/weathered_copper"},
               "elements":[pole,ferrule,cross,flag]}
        write(ASSETS/f"models/{DIR}/slalom_{n}.json",model)
    write(ASSETS/f"blockstates/{FLAG}.json", {"variants":{
        f"facing={face},number={n}":{"model":f"jugcraft:{DIR}/slalom_{n}",**({"y":a} if a else {})}
        for n in range(1,7) for face,a in zip(("north","east","south","west"),(0,90,180,270))}})
    write(ASSETS/f"items/{FLAG}.json",{"model":{"type":"minecraft:model","model":f"jugcraft:{DIR}/slalom_1"}})
    write(DATA/f"loot_table/blocks/{FLAG}.json",{"type":"minecraft:block","pools":[{"rolls":1,
          "condition":{"type":"minecraft:survives_explosion"},"entries":[{"type":"minecraft:item","name":ID}]}]})
    write(DATA/f"recipe/{FLAG}.json",{"type":"minecraft:crafting_shaped","category":"building","pattern":["SW","S "],
          "key":{"W":"#minecraft:wool","S":"minecraft:bamboo"},"result":{"id":ID,"count":2}})
    write(DATA/f"advancement/recipes/building/{FLAG}.json",{"parent":"minecraft:recipes/root",
          "criteria":{"material":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:bamboo"}]}}},
          "rewards":{"recipes":[ID]}})


def rope():
    name="tarred_tow_rope"
    rid="jugcraft:"+name
    choices={}
    for high in (False,True):
        for rise in range(3):
            suffix=f"{int(high)}_{rise}"
            pieces=[]
            for i in range(8):
                y=3+8*high+rise*(i+.5)
                # Short, touching sections describe the slope and the brass-flecked twist.
                pieces.append(box([6.5,y,14-2*i],[9.5,y+2.3,16-2*i],"tar"))
                pieces.append(box([6.2+(i%3)*.6,y+.95,14-2*i],[7.1+(i%3)*.6,y+2.5,16-2*i],"hemp"))
            fit_uvs(pieces)
            write(ASSETS/f"models/{DIR}/rope_{suffix}.json",{
                "parent":"minecraft:block/block","textures":{"particle":"#tar","tar":"minecraft:block/dark_oak_log",
                "hemp":"minecraft:block/stripped_spruce_log"},"elements":pieces})
            for face,a in zip(("north","east","south","west"),(0,90,180,270)):
                choices[f"facing={face},high={str(high).lower()},rise={rise}"]={
                    "model":f"jugcraft:{DIR}/rope_{suffix}",**({"y":a} if a else {})}
    # A short vertical lanyard is soft, just like the supported horizontal rope.
    for high in (False,True):
        for face in ("north","east","south","west"):
            choices[f"facing={face},high={str(high).lower()},rise=3"]={"model":f"jugcraft:{DIR}/rope_hanger"}
    pieces=[box([7,0,7],[9,16,9],"tar")]
    for y in range(0,16,4):
        pieces.append(box([6.8,y,6.8],[9.2,y+1.2,9.2],"hemp"))
    write(ASSETS/f"models/{DIR}/rope_hanger.json",{"parent":"minecraft:block/block","textures":{
        "particle":"#tar","tar":"minecraft:block/dark_oak_log","hemp":"minecraft:block/stripped_spruce_log"},"elements":pieces})
    write(ASSETS/f"blockstates/{name}.json",{"variants":choices})
    write(ASSETS/f"items/{name}.json",{"model":{"type":"minecraft:model","model":f"jugcraft:{DIR}/rope_0_0"}})
    write(DATA/f"loot_table/blocks/{name}.json",{"type":"minecraft:block","pools":[{"rolls":1,
          "condition":{"type":"minecraft:survives_explosion"},"entries":[{"type":"minecraft:item","name":rid}]}]})
    write(DATA/f"recipe/{name}.json",{"type":"minecraft:crafting_shapeless","category":"building",
          "ingredients":["minecraft:black_dye","minecraft:string","minecraft:string","minecraft:string"],
          "result":{"id":rid,"count":8}})
    write(DATA/f"advancement/recipes/building/{name}.json",{"parent":"minecraft:recipes/root","criteria":{
          "dye":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:black_dye"}]}}},
          "rewards":{"recipes":[rid]}})


if __name__=="__main__":
    generate()
    rope()

