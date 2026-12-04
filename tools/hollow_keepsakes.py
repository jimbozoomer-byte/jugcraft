"""Original tabletop souvenirs found in the three Hollow workshops and the winter court."""
from asset_png import save_rgba
from home_art import color, noise, paint
from blush_art import bar as b, cut, disk, mesh
from model_writer import FACING_Y
import hollow_treasury as treasury
import hollow_snowfall as snowfall

# Common dark grounds, small bright silhouettes, warm rims on the red wax and old brass.
RAMPS = {
    "ebony":"18152b 221d34 2c2741 352e4b",
    "slate":"37364e 44435b 53506c 676683",
    "wine":"661533 821c3d a52347 bc3045",
    "wax":"b52e31 d23b37 e75443 f87953",
    "plum":"532357 692c71 843987 984799",
    "fir":"0c303a 153f40 155247 20645b",
    "ice":"6aadc8 87d9e0 b1fcfc e2ffff",
    "flame":"ff8626 ffba3a ffdd67 fff2a4",
    "paper":"d6ad77 eace9c f5deb7 fff2d6",
    "brass":"996021 c38032 e4a645 fbd565",
    "bronze":"53322c 75412b 995331 b86a35",
    "bone":"dad0cb e6e0dd f6efee ffffff",
}


RAMPS.update(treasury.COLORS)


def foot(r=6):
    return [*disk(8,0,8,r,1,"ebony"),*disk(8,1,8,r-.35,.4,"brass")]


def envelope(x,y,z,w):
    return [b(x,y,z,w,.48,w*.64,"paper"),b(x,y+.48,z,w*.28,.33,w*.25,"wax")]


def letterbox():
    out=[b(8,0,8,10,1,9,"ebony"),b(8,1,8,9,10,8,"wine"),b(8,2,8,9.4,.4,8.4,"brass"),
         b(8,10,8,10,1,9,"bronze"),b(8,11,8,9,1.3,8,"wax"),b(8,12.3,8,7,1,8,"wine"),
         b(8,13.3,8,4,.7,8,"wine"),b(8,8.2,3.92,7,1.1,.4,"ebony"),
         b(8,9.3,3.55,7.8,.5,1.5,"brass"),*envelope(7,8.32,3,4)]
    out+=cut(["abbbba","babbaa","bbaabb","bbbbbb"],8,6.8,3.87,.76,.32,a="bronze",b="paper")
    return out


def ledger():
    out=[b(8,0,6,13,.7,7,"wine"),b(8,.7,6,12,.7,6.5,"paper"),
         b(8,1.4,6,.45,.1,6.5,"bronze"),b(11,.7,2.3,.75,.2,2,"wax"),
         *disk(11.8,0,12,2,2.6,"ebony"),*disk(11.8,2.6,12,1.5,.5,"brass"),
         b(11.8,3.1,12,.45,2,.45,"paper"),*envelope(4.5,0,12,5),*envelope(5,.81,12,4.6)]
    for i in range(4):
        for x in (5,11):
            out.append(b(x,1.4,4+i*1.1,3.4-i%3*.7,.08,.26,"wine" if i==0 else "bronze"))
    out+=cut(["......pp","....ppps","...pppss","..pp.ps.","..ppss..",".pps....",".ps.....","p......."],
             9.3,10.8,12,.77,.65,p="bone",s="slate")
    return out


def raven():
    out=foot(5)+[b(8,1.4,8,8,1,4,"bronze"),b(8,3.7,8,5,5.7,5,"ebony"),
                 b(8,7.8,6.6,5.5,4.5,5,"slate"),b(8,9,3,2,1.2,2.8,"ebony"),
                 b(8,7.5,8,6,1.15,6,"wine"),b(8,4,12,3.3,1,5,"slate"),
                 b(8,6.9,1.8,5,2.85,.5,"paper"),b(8,8,1.5,1,1,.3,"wax")]
    for s in (-1,1):
        out += [b(8+s*1.35,2.4,8,.8,1.3,1,"brass"),b(8+s*2.9,4.7,9,1.3,3.4,5.8,"slate"),
                b(8+s*1.45,10,4,1,1,.35,"ice"),b(8+s*1.6,12.3,7.5,1,.85,1,"ebony")]
    return out


def spindle():
    out=[b(8,0,8,14,1,10,"ebony"),b(8,1,8,13,.5,9,"brass")]
    for x,z,r,h,mat in [(5.4,9.5,3.1,10,"wine"),(11.3,9,2.5,7,"plum"),(9,5,2,4,"fir")]:
        out.extend([*disk(x,1.5,z,r,.7,"bronze"),*disk(x,h+1.5,z,r,.7,"bronze"),
                    b(x,h+2.2,z,1,1,1,"brass"),*disk(x,2.2,z,r-.65,h-.7,mat)])
        for i in range(3):out.extend(disk(x,2.6+i*(h-1)/3,z,r-.5,.25,"brass" if i==2 else mat))
    return out


def imp():
    out=[b(8,0,8,5,6,4,"plum"),b(8,5.9,7.6,6,4.5,5,"fir"),b(8,8,4.8,1.3,1.7,1,"ice"),
         b(8,5.2,8,6,1.1,5,"wax"),b(8,10.4,8,7,.9,6,"bone"),
         b(8,11.3,8,5,2,4,"wine"),b(9,13.3,8,3,1.5,3,"wine"),b(11,13.8,8,2,1.1,1.5,"wine"),
         *disk(12,13,8,1,1.8,"brass"),b(8,2,8,5.2,.8,4.2,"ebony"),b(8,2,5.8,1,.9,.4,"brass")]
    for s in (-1,1):
        out.extend([b(8+s*1.6,0,5,2.4,2,4.2,"ebony"),b(8+s*3.2,2.5,8,1.5,3,2,"plum"),
                    b(8+s*3.2,1.7,8,1.5,1,2,"fir"),b(8+s*1.6,8.6,5,.85,1,.4,"flame"),
                    b(8+s*4,8.7,7.5,2,1.4,1,"fir"),b(8+s*5.3,9.4,7.5,1,1.1,1,"fir")])
    return out


def bent_fir():
    out=foot(4)+[b(7,1.4,8,2,4,2,"bronze")]
    for i,r in enumerate((6.3,5.4,4.3,3.2,2,1.25)):
        x=7+max(i-2,0)**2*.57
        y=3+i*2
        out+=disk(x,y,8,r,2.15,"fir")+disk(x,y+1.75,8,r-.35,.55,"bone")
        if i<4:
            for s in (-1,1):
                out.append(b(x+s*r*.43,y+.2,8-r,1,1,.65,"flame" if s*(-1)**i>0 else "wax"))
    return out+[b(14,12.6,8,1.7,1.7,1.7,"flame")]


def tower():
    out=foot(6)+[b(8,1.4,8,9,6,6,"slate"),b(8,1.4,4.8,2,3,.5,"ebony"),
                 b(8,4.6,4.8,1.6,1.6,.5,"brass"),b(8,7.4,8,10,.65,7,"wine"),
                 b(8,8.05,8,6,3.8,5,"ebony"),b(8,8.6,5.4,2.2,2.5,.4,"flame")]
    for s in (-1,1):
        out += [b(8+s*3,3,4.9,1.15,3,.48,"flame"),b(8+s*3.9,7.9,8,1.6,2,4,"wine"),
                b(8+s*3.9,9.9,8,.8,1.3,1,"brass")]
    for j in range(4):out.append(b(8,11.6+j,8,8-j*2,1,7-j*2,"bone" if j%2==0 else "wine"))
    return out


def toll_bell():
    out=[b(8,15,8,4,1,4,"bronze"),b(8,11.5,8,.95,3.5,1,"brass"),
         b(8,10.9,8,3,1,2,"bronze"),b(8,2.7,8,.8,2,1,"bronze"),*disk(8,1.6,8,1.36,1.7,"brass")]
    for y,r,h,m in [(3.7,6,1,"brass"),(4.7,5.4,.7,"bronze"),(5.4,4.4,1,"brass"),
                    (6.4,3.9,3,"bronze"),(7.3,4,.5,"brass"),(9.4,3.2,1.6,"brass")]:
        out+=disk(8,y,8,r,h,m)
    for s in (-1,1):
        out.extend([b(8+s*2.5,12.2,8,4,2.1,1.8,"wine"),b(8+s*4.3,11.65,8,1.1,3.2,2.4,"wax"),
                    b(8+s*2,9.7,8,1.1,2.5,1.25,"wine")])
    return out+[b(8,12,7.1,2.2,2.4,1.4,"wax")]


def candelabrum():
    out=foot(4)+[b(8,1.4,8,1.45,6,1.45,"bronze"),b(8,3.6,8,10,.8,1,"brass")]
    for i in (-1,0,1):
        x=8+5*i
        y=6.8-abs(i)*2
        out+=[b(x,3.6,8,.85,y-3,1,"bronze"),*disk(x,y,8,1.9,.6,"brass"),
              b(x,y+.6,8,2,5,2,"wine"),b(x-.4,y+3.9,7,.6,1.65,.4,"wax"),
              b(x,y+5.6,8,.32,.45,.32,"ebony"),b(x,y+6,8,1,1.4,1,"flame"),
              b(x+.18,y+7.4,8,.45,.8,.44,"flame")]
    return out


def horns(x,y,z,u):
    out=[]
    for s in (-1,1):
        for dx,dy,w,h in [(2.8,0,2,1.4),(4,1,1.5,2.7),(3.7,3.7,1,1.3),(2.9,5,.8,.7)]:
            out.append(b(x+s*dx*u,y+dy*u,z,w*u,h*u,1.35*u,"bone" if dy else "bronze"))
    return out


def king():
    out=foot(5)+[b(8,1.4,8,6,5,5,"wine"),b(8,2,8,6.3,.8,5.4,"bone"),
                 b(8,4.2,8,6.25,.7,5.3,"ebony"),b(8,4.1,5.2,1,1,.4,"brass"),
                 b(8,6,8,7.8,1,5.7,"bone"),b(8,7,8,5.6,4.1,5,"ebony"),
                 b(8,7.3,5,2.6,1.5,1.7,"slate"),b(8,6.4,4.1,1,1.55,.47,"wax"),*horns(8,10,8,1)]
    for s in (-1,1):
        out += [b(8+s*1.5,9,5.45,1,.54,.3,"flame"),b(8+s*3.7,3.8,8,1.5,2.2,2,"wine"),
                b(8+s*3.7,2.9,8,1.5,.9,2,"ebony")]
    return out


def wreath():
    rows=["....ffff....","..ffggggff..",".fggffffggf.",".fgf....fgf.","fgf......fgf","fgf......fgf",
          "fgf......fgf","fgf......fgf",".fgf....fgf.",".fggffffggf.","..ffggggff..","....ffff...."]
    out=cut(rows,8,12.2,14.65,.94,2.7,f="fir",g="wine")+horns(8,10,13,1)
    out += [b(8,8.3,14.8,.4,3,.4,"brass"),*disk(8,6,14.8,1.3,2.4,"brass"),
            *disk(8,5.8,14.8,1.75,.6,"brass"),b(8,1,13,2,2,1,"wax")]
    for s in (-1,1):
        out += [b(8+s*1.9,1,12.7,2,2.7,1,"wine"),b(8+s*5,6.5,13.2,1,1,.7,"brass"),
                b(8+s*4,4.3,13.2,.9,.9,.7,"wax")]
    return out


def sleigh():
    out=[b(8,2,8,12,1,7,"bronze"),b(3,3,8,2,5,7,"wine"),b(2.4,7.7,8,2.35,.55,7.4,"brass")]
    for s in (-1,1):
        z=8+s*3
        out += [b(8,0,z,14,.64,.62,"brass"),b(15,0.6,z,1,.9,.62,"brass"),b(15.5,1.5,z,.8,1,.62,"brass"),
                b(4,.64,z,.8,1.36,.7,"bronze"),b(12,.64,z,.8,1.36,.7,"bronze"),
                b(8,3,z,12,2,1,"wine"),b(8,5,z,12,.4,1,"brass"),b(12.9,5.4,z,2,1.5,1,"wine")]
    for x,y,z,w,h,m in [(6,3,8,4,5,"plum"),(10,3,8,3.7,3.7,"fir"),(6,8,8,3,3,"wine")]:
        out.extend([b(x,y,z,w,h,w,m),b(x,y,z,.72,h+.1,w+.18,"brass"),b(x,y+h,z,w,.11,.75,"brass")])
    return out


def coal_sack():
    out=[*disk(8,0,8,6,6,"wine"),*disk(8,6,8,5,2,"wine"),*disk(8,8,8,4,1,"brass"),
         *disk(8,9,8,4.9,.9,"wax"),*disk(8,9.9,8,4,1,"ebony")]
    for x,y,z,r in [(6,10,7,2.4),(9,10,9,3),(8,11,8,2.7),(10,10,6,2)]:
        out += [b(x,y,z,r,r,r,"ebony"),b(x-.3,y+r-.4,z-r*.5,r*.4,.27,.2,"slate")]
    out+=cut([".aaaa.","aa..aa","aa..aa",".aaaa.","..aa..","..aa.."],8,5.8,1.85,.64,.42,a="paper")
    return out


GROUPS={
    "misfit_post":{"letterbox":("Dead Letter Box",letterbox),"ledger":("Naughty List and Quill",ledger),
                   "raven":("Midnight Mail Raven",raven)},
    "ribbon_mill":{"spindle":("Cursed Ribbon Spools",spindle),"imp":("Misfit Elf Doll",imp),
                   "bent_fir":("Crooked Fir Lamp",bent_fir)},
    "silent_belfry":{"tower":("Silent Belfry Night Light",tower),"toll_bell":("Long Night Chime",toll_bell),
                     "candelabrum":("Mulled Wax Candelabrum",candelabrum)},
    "krampus":{"king":("Krampus Mantel Figure",king),"wreath":("Cloven Horn Wreath",wreath),
               "sleigh":("Midnight Parcel Sleigh",sleigh)},
}
PIECES={k:v for group in GROUPS.values() for k,v in group.items()}
PIECES.update(treasury.ALL)
from hollow_bands import FLAGS
PIECES.update(FLAGS)
PIECES.update(snowfall.PIECES)
PIECES["coal_sack"]=("Sack of Naughty Coal",coal_sack)
LIGHTS={"bent_fir","tower","candelabrum"} | treasury.LIGHTS


def generate(write,assets,data,labels):
    for key,ramp in RAMPS.items():
        colors=list(map(color,ramp.split()))
        def shade(x,y):
            return colors[min(3,(noise(x//2,y//2)+noise(x,y))//51)]
        save_rgba(paint(16,shade),assets/f"textures/block/hollow/{key}.png")
    snowfall.glass(assets)
    for k,(title,fn) in PIECES.items():
        name="krampus_"+k
        labels["block.jugcraft."+name]=title
        states={}
        for lit in ([True,False] if k in LIGHTS else [False]):
            model=mesh(fn())
            for mat in model["textures"].keys()-{"particle"}:
                model["textures"][mat]="jugcraft:block/hollow/"+("bronze" if mat=="flame" and k in LIGHTS and not lit else mat)
            model["textures"]["particle"]="jugcraft:block/hollow/wine"
            if k in snowfall.GLOBES:
                for part in model["elements"]:
                    if any(f["texture"] in ("#ice","#flame") or f["texture"].startswith("#crystal_") for f in part["faces"].values()):
                        part["light_emission"]=9
            if lit:
                for part in model["elements"]:
                    if any(f["texture"]=="#flame" for f in part["faces"].values()):part["light_emission"]=12
            variant=name+("_off" if k in LIGHTS and not lit else "")
            write(assets/f"models/block/{variant}.json",model)
            for face,y in FACING_Y.items():
                state="facing="+face+(",lit="+str(lit).lower() if k in LIGHTS else "")
                states[state]={"model":"jugcraft:block/"+variant,"y":y}
        write(assets/f"blockstates/{name}.json",{"variants":states})
        write(assets/f"items/{name}.json",{"model":{"type":"minecraft:model","model":"jugcraft:block/"+name}})
        write(data/f"loot_table/blocks/{name}.json",{"type":"minecraft:block","pools":[{"rolls":1,
            "condition":{"type":"minecraft:survives_explosion"},"entries":[{"type":"minecraft:item","name":"jugcraft:"+name}]}]})
