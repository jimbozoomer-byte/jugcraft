"""Original ice race furniture and decorative track markings. All signs face north in model space."""
import json
from PIL import Image
from asset_png import save_rgba
from bluebell_art import b, bake, disk, star
from bluebell_data import piece, recipe
from home_art import color, noise, paint
from model_writer import FACING_Y

INKS = {
    "rubber":"142032 192639 202d41 29384b",
    "steel":"415269 586d85 72899f 95acbd",
    "lagoon":"016675 008f99 00b6bb 45dae2",
    "citrus":"d44b17 f16c1c ff9227 ffb539",
    "comet":"552da5 7034bd 964cdf b776fa",
    "medal":"be691e e29829 fdc349 ffe986",
    "coppercup":"904423 af5832 db8152 f8a573",
    "ruby":"9e1c39 c92539 f24942 ff7563",
    "sea":"0c9965 0eb878 2dea90 8efcbe",
}
DIGITS = {
    "0":("111","101","101","101","111"),
    "1":("010","110","010","010","111"),
    "2":("111","001","111","100","111"),
    "3":("111","001","111","001","111"),
    "5":("111","100","111","001","111"),
}


def pixels(rows, y, z, mat, unit=1, depth=.28):
    # Coalesce each stroke into horizontal runs. This keeps the backs solid too.
    # Viewed from the north, positive model X points to the viewer’s left.
    out=[]
    for j,row in enumerate(rows):
        row=row[::-1]
        start=None
        for i,bit in enumerate(row+"0"):
            if bit=="1" and start is None:
                start=i
            if bit!="1" and start is not None:
                out.append(b(8+(start+i-len(row))*unit/2, y-(j+1)*unit, z,
                             (i-start)*unit,unit,depth,mat))
                start=None
    return out


def lettering(number):
    return ["0".join(DIGITS[c][row] for c in str(number)) for row in range(5)]


def board(number, ink):
    parts=[b(8,0,8,13,1,6,"rubber"),b(8,4,8,16,11,2,"rubber"),
           b(8,5,8,16,9,2.2,ink),b(8,6,8,13,7,2.4,"rubber")]
    for x in (3,13):
        parts += [b(x,1,8,1.5,3,1.5,"steel"),b(x,.95,8,2,1,2,ink)]
    for z in (6.69,9.31):
        # Mirror the reverse face so the number reads from either side.
        rows=lettering(number)
        parts+=pixels(rows if z<8 else [r[::-1] for r in rows],12,z,"sugar",1,.24)
        for j in range(number//50):
            parts.append(b(8+(j-(number//50-1)*.5)*2,4.22,z,1.25,.56,1,"sugar"))
    return parts


def cup(place,metal):
    h=3-place
    parts=[b(8,0,8,10,1,8,"rubber"),b(8,1,8,8,3,7,"steel"),
           b(8,1.18,4.4,4.1,2.64,.23,metal),b(8,4,8,9,.5,7.5,"rubber")]
    parts+=pixels(lettering(place),3.5,4.2,"rubber",.4,.19)
    parts+=disk(8,4.5,8,2.4,.55,metal)+disk(8,5,8,1,1+h,metal)
    parts+=disk(8,6+h,8,2,1,metal)+disk(8,7+h,8,3,2,metal)
    parts+=disk(8,9+h,8,3.75,1.7,metal)+disk(8,10.7+h,8,4,.55,metal)
    parts+=disk(8,11.25+h,8,3.15,.04,"rubber")
    for s in (-1,1):
        parts += [b(8+s*4.8,9.7+h,8,2.4,.62,.8,metal),
                  b(8+s*5.68,7.8+h,8,.64,1.9,.8,metal),
                  b(8+s*4.2,7.25+h,8,3.6,.55,.8,metal)]
    parts+=star(8,9.4+h,4.12,.28,"sugar")
    return parts


def arrow(left):
    parts=[b(8,0,8,14,1.4,6,"rubber"),b(8,1.4,8,1.8,3,1.8,"steel"),
           b(8,4,8,16,10,2,"rubber"),b(8,4.6,8,15,8.8,2.2,"medal")]
    rows=["0011000110","0110001100","1100011000","0110001100","0011000110"]
    for z in (6.8,9.2):
        parts+=pixels(rows if left else [r[::-1] for r in rows],12,z,"rubber",1.2,.22)
    return parts


def flag():
    parts=[b(4,0,8,6,1,6,"rubber"),b(4,1,8,3,1,3,"medal"),
           b(4,2,8,1,13,1,"steel"),b(4,15,8,1.5,1,1.5,"medal")]
    for i in range(5):
        for j in range(4):
            parts.append(b(5.5+2*i,6+2*j+[0,.4,.7,.3,0][i],8+[0,.3,.5,.25,0][i],2,2,.5,
                           "sugar" if (i+j)%2 else "rubber"))
    return parts


def signal():
    # Switchable track lamp. The inactive lower lenses turn dark and the top row turns red.
    parts=[b(8,0,8,10,1,6,"rubber"),b(8,1,8,2,5,2,"steel"),
           b(8,5,8,13,10.5,4,"rubber")]
    for x in (4,8,12):
        for y,ink in ((6,"sea"),(10.5,"ruby")):
            parts += [b(x,y,5.9,3.4,3.4,.45,"steel"),b(x,y+.38,5.56,2.64,2.64,.36,ink),
                      b(x,y+3.45,5.25,3.65,.31,1.9,"rubber")]
    return parts


PROPS={
    "lagoon_board":("Lagoon 50 cc Race Board",lambda:board(50,"lagoon"),"cyan_dye oak_planks stick"),
    "citrus_board":("Citrus 100 cc Race Board",lambda:board(100,"citrus"),"orange_dye oak_planks stick"),
    "comet_board":("Comet 150 cc Race Board",lambda:board(150,"comet"),"purple_dye oak_planks stick"),
    "gold_cup":("First Place Ice Cup",lambda:cup(1,"medal"),"gold_ingot smooth_stone gold_nugget"),
    "silver_cup":("Second Place Ice Cup",lambda:cup(2,"silver"),"iron_ingot smooth_stone gold_nugget"),
    "bronze_cup":("Third Place Ice Cup",lambda:cup(3,"coppercup"),"copper_ingot smooth_stone gold_nugget"),
    "left":("Left Bend Race Sign",lambda:arrow(True),"yellow_dye black_dye stick"),
    "right":("Right Bend Race Sign",lambda:arrow(False),"yellow_dye black_dye stick stick"),
    "flag":("Checkered Finish Flag",flag,"black_wool white_wool stick"),
    "signal":("Red and Green Starting Lights",signal,"red_dye lime_dye glowstone_dust iron_ingot"),
}
STRIPS={"start":"Checkered Start and Finish Ice","split":"Turquoise Checkpoint Ice"}


def generate(write,assets,data):
    # The command-issued tool uses an item model component, so ordinary blaze rods keep their art.
    palette=dict(k="112336",b="176485",t="1cced5",i="baffff",g="bd702e",y="ffda69",w="f0f7ff",s="738da8")
    rows=[
        "..........kkkk..",
        ".........kyyygk.",
        "........kyk..kgk",
        "........kg.ik.kk",
        "........kkiti.kg",
        ".......kgbbtikyk",
        "......kyygkbkgk.",
        ".....kiskgkkkk..",
        "....ktbk.kk.....",
        "...kwwk.........",
        "..ktbk..........",
        ".kwwk...........",
        "kybk............",
        "kgk.............",
        "kk..............",
        "................",
    ]
    image=Image.new("RGBA",(16,16))
    image.putdata([(*color(palette[c]),255) if c!="." else (0,0,0,0) for row in rows for c in row])
    save_rgba(image,assets/"textures/item/ice_course_wand.png")
    write(assets/"models/item/ice_course_wand.json",dict(parent="minecraft:item/handheld",
        textures=dict(layer0="jugcraft:item/ice_course_wand")))
    write(assets/"items/ice_course_wand.json",dict(model=dict(type="minecraft:model",model="jugcraft:item/ice_course_wand")))
    folder=assets/"textures/block/circuit"
    folder.mkdir(parents=True,exist_ok=True)
    path=assets/"lang/en_us.json"
    labels=json.loads(path.read_bytes())
    labels.update({
        "hint.jugcraft.circuit.how":"Cross surveyed gates in order. Use /icerace list to find tracks and boards.",
        "hint.jugcraft.ice_race_start":"Optional checkered marking. Set a timing gate with /icerace.",
        "hint.jugcraft.ice_race_split":"Optional checkpoint marking. Use /icerace show to see the actual gates.",
        "hint.jugcraft.ice_race_signal":"Use an empty hand to signal red or green. Surveyed gates control timing.",
    })
    for name,tones in INKS.items():
        palette=list(map(color,tones.split()))
        def shade(x,y):
            i=(noise(x//2,y//2)+noise(x,y))//49
            if name in ("medal","coppercup"):
                i=(0,1,2,3,3,2,1,1)[(x+y//3)%8]
            return palette[min(i,3)]
        save_rgba(paint(16,shade),folder/(name+".png"))

    tags={"mineable/axe":[],"mineable/pickaxe":[],"ice":[]}
    for stem,(title,make,rest) in PROPS.items():
        key="ice_race_"+stem
        recipe(write,data,key,"packed_ice "+rest,1)
        variants={}
        for lit in ([True,False] if stem=="signal" else [True]):
            model=bake(make())
            for ink in INKS.keys() & model["textures"].keys():
                tex=ink
                if stem=="signal" and ink==("ruby" if lit else "sea"):
                    tex="rubber"
                model["textures"][ink]="jugcraft:block/circuit/"+tex
            if stem=="signal":
                for el in model["elements"]:
                    if any(f["texture"]==("#sea" if lit else "#ruby") for f in el["faces"].values()):
                        el["light_emission"]=14
            model["textures"]["particle"]="jugcraft:block/circuit/rubber"
            variant=key+("" if lit else "_off")
            write(assets/f"models/block/{variant}.json",model)
            for face,y in FACING_Y.items():
                state="facing="+face+(",lit="+str(lit).lower() if stem=="signal" else "")
                variants[state]={"model":"jugcraft:block/"+variant,"y":y}
        piece(write,assets,data,labels,key,title,{"variants":variants})
        tags["mineable/axe"].append("jugcraft:"+key)

    for stem,title in STRIPS.items():
        key="ice_race_"+stem
        def tile(x,y):
            # A four-pixel checker survives mipmapping. Pale diagonal scratches sit in the ice.
            bit=(x//4+y//4)%2
            palette=(("132033","20364e","37546e"),("c0e3f6","e3f5ff","ffffff"))[bit]
            if stem=="split":
                palette=(("0c5473","117296","3397aa"),("1ecab8","47f5d3","a4ffed"))[bit]
            return color(palette[2 if (x+y)%13==0 else int(noise(x,y)>55)])
        save_rgba(paint(16,tile),folder/(stem+".png"))
        write(assets/f"models/block/{key}.json",dict(parent="minecraft:block/cube_all",
            textures={"all":"jugcraft:block/circuit/"+stem}))
        piece(write,assets,data,labels,key,title,{"variants":{"":{"model":"jugcraft:block/"+key}}})
        # Painted ice belongs to the vehicle system, available even with agriculture disabled.
        dye="black_dye" if stem=="start" else "cyan_dye"
        rid="jugcraft:"+key
        write(data/f"recipe/{key}.json",dict(type="minecraft:crafting_shaped",category="building",
            pattern=["III","DRD","III"],key={"I":"minecraft:packed_ice","D":"minecraft:"+dye,"R":"minecraft:redstone"},
            result=dict(id=rid,count=6)))
        write(data/f"advancement/recipes/building/{key}.json",{"parent":"minecraft:recipes/root",
            "criteria":{"ice":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:packed_ice"}]}}},
            "rewards":{"recipes":[rid]}})
        tags["mineable/pickaxe"].append(rid)
        tags["ice"].append(rid)
    for tag,values in tags.items():
        target=data.parent/f"minecraft/tags/block/{tag}.json"
        doc=json.loads(target.read_bytes()) if target.exists() else {"replace":False,"values":[]}
        doc["values"].extend(v for v in values if v not in doc["values"])
        write(target,doc)
    write(path,labels)
    path.write_text(json.dumps(labels,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
