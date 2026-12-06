"""Market study collections. Each book and its matching tabletop models opens a practical lesson."""
from asset_png import save_rgba
import json
from functools import partial
from PIL import Image
from blush_art import bar as b, disk, mesh
from model_writer import FACING_Y

PALETTE={
    "oak":"88452b b56836 e39b52", "walnut":"492537 653944 87554c", "ink":"191b2d 28304a 394261",
    "gold":"a96326 e5a743 ffe085", "linen":"d8b78a f2dcaf fff5cb", "page":"c59a68 e6bf87 f8dba2",
    "red":"8f2340 b33146 eb5953", "blue":"214157 336f91 58a3bb", "mint":"138971 4aceac 98f9cf",
    "leaf":"386356 578957 90c455", "pine":"174a45 256458 408460", "violet":"4b2a73 774297 ac76d6",
    "lilac":"af67ba d6a0dd ffe2ef", "glow":"ff9d36 ffd260 fff6ba", "copper":"a64b2b d8733c f3a665",
    "silver":"677389 9baebb d4e2dc", "soil":"432433 582f31 6d3c2e", "grain":"c57c26 e9b64a ffe387",
    "sky":"499ec0 79d4de c3fffe", "clay":"92462c b66143 db8455", "black":"161522 222030 363143"
}


def palette(assets):
    import random
    for key,values in PALETTE.items():
        r=random.Random(key)
        im=Image.new("RGB",(16,16))
        a,m,t=[bytes.fromhex(v) for v in values.split()]
        for y in range(16):
            for x in range(16):
                grain=((x//4+y*3)%9==0) if key in ("oak","walnut") else False
                f=-.46 if grain else r.choice([-.26,-.15,0,0,.09,.27])
                im.putpixel((x,y),tuple(round(v+abs(f)*(w-v)) for v,w in zip(m,a if f<0 else t)))
        save_rgba(im, assets/f"textures/block/market_study_{key}.png")


def plinth(w=13,d=10,trim="gold"):
    return [b(8,0,8,w,.64,d,"walnut"),b(8,.64,8,w-.34,.25,d-.34,trim),
            b(8,.89,8,w-.7,.54,d-.7,"oak")]


def booklet(tone):
    parts=[b(8,0,8,14,.62,10,tone),b(8,.18,8,1,1.06,10.32,"gold")]
    for s in (-1,1):
        x=8+s*3.35
        parts+=[b(x,.6,8,6.32,1.12,9.41,"page"),b(x,1.7,8,6.27,.29,9.36,"linen"),
                b(x+s*2.62,1.99,8,.18,.06,8.35,"gold")]
        for j in range(3):
            parts.append(b(x,2,8.2+j*.94,4.33-.55*((j+(s>0))%3),.07,.28,"walnut"))
        for z in (3.19,12.81):parts.append(b(x+s*3.09,.24,z,1.02,.76,.64,"gold"))
    parts += [b(8,1.21,6,.31,.1,5,tone),b(8,1.19,10.93,.34,.11,4.31,tone),b(8,.29,13.14,.34,1.01,.19,tone),b(8,0,14.22,.34,.34,2.25,tone),
              b(8,.18,15.25,.63,.27,.48,"gold"),b(4.58,2,5.22,3.9,.1,.54,tone),
              b(4.12,2,6.13,2.98,.1,.25,"gold"),b(11.3,2,6.13,3.08,.1,2.94,tone)]
    if tone=="red":
        parts+=[b(11.3,2.1,6.13,.29,.08,2.55,"grain")]
        for s in (-1,1):
            for j in range(2):parts.append(b(11.3+s*.56,2.1,5.65+j*.86,.53,.08,.47,"grain"))
    elif tone=="blue":
        parts+=[b(11.3,2.1,6.13,2.4,.08,.32,"linen"),b(11.3,2.11,6.13,.32,.08,2.41,"linen"),
                b(11.3,2.19,5.13,.43,.08,.67,"red")]
    elif tone=="violet":
        parts+=[b(11.3,2.1,6.13,2.31,.08,.59,"lilac"),b(11.3,2.11,6.13,.59,.08,2.29,"lilac"),
                b(11.3,2.19,6.13,.78,.08,.78,"glow")]
    else:
        for i in range(3):
            parts.append(b(10.52+i*.78,2.1,6.13,.35,.08,2-i*.37,"mint"))
    # A little fountain pen resting across the foot of the right page.
    return parts+[b(11.62,2,11.46,3.47,.43,.49,"ink"),b(9.53,2.12,11.46,.75,.17,.28,"gold"),
                  b(13,2,11.46,.31,.51,.56,"gold")]


def directory():
    parts=[b(8,0,8,15,.78,12,"walnut"),b(8,.78,8,14.65,.22,11.57,"gold"),
           b(8,1,8,14.51,1,11.44,"oak"),b(8,2,8,13.85,1.08,10.62,"pine"),
           b(8,2.18,2.62,6,.62,.21,"gold")]
    # The open directory rests above a green ledger and has an ink pot at the back.
    for e in booklet("pine"):
        for k in ("from","to"):
            e[k][1]+=3.08
            e[k][2]=e[k][2]*.78-.34
        parts.append(e)
    parts += [*disk(12.4,2,12.8,1.6,2.1,"ink"),*disk(12.4,4.1,12.8,1.25,.37,"gold"),
              b(12.4,4.47,12.8,1.46,.16,1.46,"black")]
    for j in range(6):
        x,y=12.38-j*.43,4.64+j*1.18
        parts.append(b(x,y,12.8,.51,1.28,.46,"gold"))
        if j:parts.append(b(x-.34,y+.15,12.71,1 if j==5 else 1.8,1.17,.31,"linen"))
    return parts


def scale():
    parts=plinth()+[b(8,1.43,8,2,1,2,"gold"),b(8,2.43,8,.75,9,.75,"gold"),
                    b(8,10.7,8,12,.53,.6,"gold"),b(8,11.4,8,1.2,1.2,1.2,"red")]
    for s in (-1,1):
        x=8+4.61*s
        parts+=disk(x,5,8,2.42,.48,"gold")
        for j in range(4):
            for side in (-1,1):parts.append(b(x+side*(1.93-j*.52),5.42+j*1.32,8,.23,1.46,.23,"walnut"))
        if s<0:
            for dx,z in ((0,7),(-.65,8.3),(.65,8.3),(0,8)):
                parts.append(b(x+dx,5.47+(z==8)*.63,z,1.16,.73,1.08,"grain"))
        else:parts += [*disk(x,5.48,8,1.26,1.73,"ink"),b(x,7.21,8,.81,.51,.81,"gold")]
    return parts


def sprouts():
    parts=plinth(15,10)+[b(8,1.43,8,14.18,2.15,8.9,"clay"),b(8,3.58,8,13.57,.16,8.24,"soil")]
    for i,x in enumerate((3.5,8,12.5)):
        parts.append(b(x,3.73,7,.48,1.45+i*2,.47,"leaf"))
        for j in range(i+1):
            for s in (-1,1):
                parts.append(b(x+s*.72,4.18+j*1.76,7,1.24,.63,.83,"leaf" if j%2 else "pine"))
        if i==2:
            for j in range(3):
                for s in (-1,1):parts.append(b(x+s*.45,7.69+j*.97,7,.71,1,.78,"grain"))
            parts.append(b(x,10.32,7,.69,1.1,.71,"grain"))
        parts += [b(x,3.73,10.62,.4,1.2,.42,"oak"),b(x,4.93,10.62,2.28,1.37,.38,"linen")]
        for j in range(i+1):parts.append(b(x+j*.52-i*.26,5.13,10.39,.21,.81,.13,"ink"))
    return parts


def mill():
    parts=plinth(11,11)+[b(8,1.43,9,7,6,6,"linen"),b(8,1.43,5.89,2,3.21,.31,"walnut"),
        b(8,7.43,9,8.1,1,7.1,"red"),b(8,8.43,9,6,1,5.6,"red"),b(8,9.43,9,4,1,4,"red"),
        b(8,10.43,9,2,.74,2.4,"red"),b(8,8.2,5.1,1,1,2.48,"oak")]
    for s in (-1,1):
        parts += [b(8+s*3.2,8.58,4.18,6.4,.44,.4,"walnut"),
                  b(8,8.8+min(0,s)*6.25,4.16,.44,6.25,.4,"walnut"),
                  b(8+s*3.99,8.58+(s<0)*(-1.04)+.22,4.25,4.71,1.05,.28,"grain"),
                  b(8-s*.51,8.8+(1.72 if s>0 else -6.43),4.25,1.04,4.71,.28,"grain")]
        parts.append(b(8+s*2,4.52,5.88,1.1,1.38,.29,"glow"))
        # Canvas seams, brass corner pins, and a timber course below the eaves.
        for j in range(3):
            d=2.04+j*1.7
            parts += [b(8+s*d,8.81-(s<0)*1.04,4.07,.15,1,.13,"linen"),
                      b(8-s*.51,8.74+s*d,4.07,.99,.16,.13,"linen")]
        parts += [b(8+s*3.31,1.43,5.93,.38,6,.36,"oak"),
                  b(8+s*2,4.31,5.81,1.39,.25,.58,"walnut"),
                  b(8+s*2,3.1,12.06,1.3,1.63,.18,"blue")]
    return parts+[b(8,8.28,3.95,1.1,1.1,.7,"gold"),b(8,7.1,9,7.32,.31,6.38,"oak"),
                  b(8.58,2.88,5.65,.29,.32,.21,"gold")]


def gate():
    parts=plinth(15,10)+[b(8,6.52,8,6,2.4,5,"silver"),b(8,7,5.37,2,2,.33,"blue")]
    for s in (-1,1):
        x=8+s*4.54
        parts += [b(x,1.43,8,4,8.8,6.23,"silver"),b(x,2,4.8,1.55,4.2,.21,"blue"),
                  b(x,7,4.8,1,1.7,.25,"glow"),b(x,10.23,8,5,1,7,"ink"),
                  b(x,11.23,8,3.6,1,5.2,"blue"),b(x,12.23,8,2.1,1,3,"blue"),
                  b(x,13.23,8,.62,1.65,.62,"gold"),b(x+s*.91,14,8,1.81,.78,.27,"red")]
        parts += [b(x,1.46,8,4.31,.63,6.51,"ink"),b(x,9.67,8,4.31,.5,6.51,"blue"),
                  b(x,5.04,4.65,.56,.55,.16,"gold"),b(x,4.47,4.65,.19,.59,.16,"gold")]
        for z in (6.54,9.46):
            parts.append(b(x+s*2.03,5.3,z,.2,2,.43,"ink"))
    for x in range(6,11):parts.append(b(x,5.54,8,.42,1,.47,"ink"))
    return parts


def compass():
    parts=plinth(12,10)
    for s in (-1,1):parts += [b(8+s*5.3,1.43,8,.61,6.71,1,"gold"),b(8+s*4.9,7.54,8,1.29,.71,.73,"gold")]
    for z,r,d,mat in ((7.31,4.76,1.4,"gold"),(6.54,4.2,.27,"ink")):
        parts += [b(8,8-r,z,r*1.24,r*2,d,mat),b(8,8-r*.63,z-.04,r*2,r*1.26,d,mat)]
    for s in (-1,1):
        parts += [b(8+s*2.12,7.69,6.41,3.4,.5,.36,"linen"),b(8,8+(.51 if s==1 else -3.84),6.38,.68,3.33,.43,"red" if s==1 else "sky"),
                  b(8,8+(.38 if s==1 else -1.83),6.32,1.45,1.42,.52,"red" if s==1 else "sky")]
    for s in (-1,1):
        parts += [b(8+s*3.1,7.85,6.32,.75,.25,.27,"linen"),
                  b(8+s*2.2,5.7,6.32,.33,.38,.29,"gold"),b(8+s*2.2,10.08,6.32,.33,.38,.29,"gold")]
    return parts+[b(8,7.38,5.98,1.14,1.14,.43,"gold")]


def lamp():
    parts=plinth(9,9)+[b(9.6,1.43,9.5,1,12,1,"walnut"),b(7.45,13.32,9.5,5.3,.67,1,"walnut"),
        b(5.53,12,9.5,.34,1.37,.36,"gold"),b(5.53,11.4,9.5,3.73,.66,3.73,"ink"),
        b(5.53,7.04,9.5,3.15,4.36,3.15,"glow"),b(5.53,6.33,9.5,3.74,.72,3.74,"ink"),
        b(5.53,5.46,9.5,.69,.89,.69,"gold")]
    for x in (-1,1):
        for z in (-1,1):parts.append(b(5.53+x*1.57,7,9.5+z*1.57,.34,4.42,.34,"gold"))
    parts += [b(5.53,9.02,9.5,3.46,.24,3.46,"ink"),b(9.6,1.43,9.5,1.62,1.28,1.62,"gold"),
              b(9.6,12.64,9.5,1.23,.61,1.23,"gold")]
    return parts


def specimen():
    parts=plinth(10,10)+[*disk(8,1.43,8,4.22,.62,"violet"),*disk(8,2.05,8,3.83,.28,"soil"),
        b(8,2.33,8,.51,6.5,.54,"leaf"),b(8,8.43,8,1.54,1.54,1.5,"glow")]
    for s in (-1,1):
        parts += [b(8+s,4+(s>0),8,1.77,.7,.63,"leaf"),b(8+s*1.47,8.54,8,1.51,1.32,1.23,"lilac"),
            b(8,9+s*1.51,8,1.25,1.46,1.03,"violet"),b(8+s,10,8,.96,.96,.97,"lilac"),
            b(8+s*3.8,2.14,8,.26,9.86,.35,"sky"),b(8+s*2.79,12,8,2.28,.29,.35,"sky"),
            b(8+s*1.28,12.3,8,1.36,.29,.35,"sky")]
    return parts+[b(8,12.58,8,1.3,1.17,1.32,"gold")]


def orrery():
    parts=plinth(11,10)+[*disk(8,1.43,8,3.35,.86,"violet"),b(8,2.29,8,.55,7,.55,"gold"),
        *disk(8,9.29,8,1.73,2.85,"glow"),b(8,5,8,12,.35,.43,"gold"),b(8,6.69,8,.41,.41,9,"gold")]
    for x,z,y,mat in ((2,8,5,"sky"),(14,8,5,"red"),(8,3.5,6.69,"violet"),(8,12.5,6.69,"leaf")):
        parts += [b(x,y,z,.31,1.31,.31,"gold"),*disk(x,y+1.31,z,1.08,1.86,mat)]
    return parts


def press():
    parts=plinth(14,11)+[b(8,1.43,8,12,.77,9,"violet"),b(8,2.2,8,11.5,.66,8.6,"page"),
        b(8,2.86,8,11.2,.24,8.38,"linen"),b(6.2,3.1,8,.39,.19,6,"pine")]
    for s in (-1,1):
        parts += [b(6.2+s,3.11,9+s*.63,1.7,.17,.85,"leaf"),b(6.2+s*1.07,3.13,6,.97,.27,1.13,"lilac"),
                  b(6.2,3.13,6+s,1.02,.24,1.13,"violet"),b(11,3.1,8+s*2,3.18,.15,.27,"gold")]
    for i in range(3):parts.append(b(10.85,3.1,7+i*.88,2.73-(i%2)*.63,.15,.24,"ink"))
    return parts+[b(6.2,3.13,6,.98,.31,.98,"grain")]


def dynamo():
    parts=plinth(14,11)+[b(8,1.43,8,10,1,7,"ink"),b(8,4.68,8,13,.85,.85,"silver")]
    for x in (4,12):
        parts += [b(x,2.43,8,1,5,5,"blue"),b(x,7.43,8,1.3,.45,5.31,"gold")]
    for x in (5.4,10.6):parts.append(b(x,2.61,8,1.03,5,4.6,"silver"))
    for i in range(6):parts.append(b(6.16+i*.736,2.84,8,.56,4.52,4.94,"copper"))
    parts += [b(14.3,4.4,8,.52,3.42,.93,"gold"),b(14.3,7.4,7,.59,.61,2.1,"walnut")]
    return parts


def winding():
    parts=plinth(14,11)
    for x,z,h in ((5,7,7),(10.9,9,4.6)):
        parts+=disk(x,1.43,z,2.63,.65,"walnut")
        parts+=disk(x,2.08+h,z,2.63,.59,"walnut")
        parts.append(b(x,2.67+h,z,.87,.44,.87,"gold"))
        for j in range(6):parts+=disk(x,2.08+j*h/6,z,2.14,h/6-.09,"copper" if j%2==0 else "gold")
        parts.append(b(x,2.08,z,2.7,h,2.72,"copper"))
    return parts


def pylon():
    parts=plinth(9,9)+[b(8,1.43,8,4.4,2.4,4.4,"ink"),b(8,3.83,8,4.6,.63,4.6,"copper"),
        b(8,4.46,8,1.6,2.4,1.6,"mint"),b(8,6.86,8,3.42,4.86,3.42,"sky"),
        b(8,11.72,8,2.32,1,2.32,"mint"),b(8,12.72,8,1.16,.91,1.16,"glow")]
    for s in (-1,1):
        parts += [b(8+s*2.56,3.81,8,.6,6,.81,"copper"),b(8+s*2,9.78,8,1.51,.57,.82,"gold"),
                  b(8+s*2.14,2.22,5.8,.47,.63,.42,"gold")]
    return parts


# The fourth column is the signature ingredient above the open book.
SETS={
    "directory": [("directory","Market Directory",directory,"emerald")],
    "bakery": [("baker_book","The Baker's Book",partial(booklet,"red"),"wheat"),
               ("flour_scale","Brass Flour Scale",scale,"gold_nugget"),
               ("seed_tray","Window Seed Trial",sprouts,"wheat_seeds"),
               ("windmill","Millwright's Windmill",mill,"white_wool")],
    "guards": [("watch_book","The Watch Handbook",partial(booklet,"blue"),"map"),
               ("gatehouse","Market Gate Miniature",gate,"stone_bricks"),
               ("compass","Watch Desk Compass",compass,"compass"),
               ("beacon","Watchman's Desk Light",lamp,"lantern")],
    "styx": [("garden_book","The Vesper Journal",partial(booklet,"violet"),"amethyst_shard"),
             ("specimen","Starflower Study",specimen,"allium"),
             ("orrery","Moon Garden Orrery",orrery,"clock"),
             ("press","Botanist's Flower Press",press,"paper")],
    "workshop": [("power_book","The Workshop Manual",partial(booklet,"pine"),"redstone"),
                 ("dynamo","Dynamo Demonstrator",dynamo,"iron_ingot"),
                 ("winding","Copper Winding Sample",winding,"copper_ingot"),
                 ("pylon","Tabletop Pylon",pylon,"lightning_rod")],
}
PIECES={"market_"+k:(section,title,fn,item) for section,rows in SETS.items() for k,title,fn,item in rows}
LIGHTS={"market_beacon","market_pylon","market_orrery"}


def generate(write,assets,data):
    palette(assets)
    fittings(write,assets,data,PIECES,LIGHTS,"book",study_recipe)


def study_recipe(ingredient):
    return [" S ","FB ","PPP"],{"S":"minecraft:"+ingredient,"F":"minecraft:feather",
                                "B":"minecraft:book","P":"#minecraft:planks"}


def fittings(write,assets,data,pieces,lights,unlock,recipe):
    """Shared wood palette, rotating model, drops and recipe-book entry for market furnishings."""
    path=assets/"lang/en_us.json"
    lang=json.loads(path.read_bytes())
    tag=data.parent/"minecraft/tags/block/mineable/axe.json"
    tools=json.loads(tag.read_bytes())
    for name,(section,title,fn,ingredient) in pieces.items():
        lang["block.jugcraft."+name]=title
        item="jugcraft:"+name
        if item not in tools["values"]:tools["values"].append(item)
        model=mesh(fn())
        for mat in model["textures"]:
            key="oak" if mat=="particle" else mat
            assert key in PALETTE,key
            model["textures"][mat]="jugcraft:block/market_study_"+key
        if name in lights:
            for part in model["elements"]:
                if any(f["texture"]=="#glow" for f in part["faces"].values()):part["light_emission"]=11
        loc="jugcraft:block/"+name
        write(assets/f"models/block/{name}.json",model)
        write(assets/f"blockstates/{name}.json",{"variants":{"facing="+f:{"model":loc,"y":y} for f,y in FACING_Y.items()}})
        write(assets/f"items/{name}.json",{"model":{"type":"minecraft:model","model":loc}})
        write(data/f"loot_table/blocks/{name}.json",{"type":"minecraft:block","pools":[{"rolls":1,
            "condition":{"type":"minecraft:survives_explosion"},"entries":[{"type":"minecraft:item","name":item}]}]})
        pattern,key=recipe(ingredient)
        write(data/f"recipe/{name}.json",{"type":"minecraft:crafting_shaped","category":"misc",
            "pattern":pattern,"key":key,"result":{"id":item}})
        write(data/f"advancement/recipes/market/{name}.json",{"parent":"minecraft:recipes/root",
            "criteria":{"found":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":"minecraft:"+unlock}]}},
                        "known":{"trigger":"minecraft:recipe_unlocked","conditions":{"recipes":[item]}}},
            "requirements":[["found","known"]],"rewards":{"recipes":[item]}})
    write(tag,tools)
    write(path,lang)
    path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+"\n",encoding="utf8",newline="\n")
