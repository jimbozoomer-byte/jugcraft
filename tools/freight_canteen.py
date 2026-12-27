"""Paint the battered stove and saffron-threaded cheese at the lunar freight yard."""
from random import Random
from PIL import Image, ImageDraw
from lunaryan import A, J, M, box, model, store, loot, recipe, discovery, read, save

STOVE = "freight_yard_stove"
BRAID = "saffron_curd_braid"


def painted_metal():
    rng = Random(928)
    iron = Image.new("RGB", (16, 16), "#474857")
    d = ImageDraw.Draw(iron)
    for y in range(16):
        for x in range(16):
            if rng.randrange(4) == 0:
                d.point((x, y), fill=rng.choice(["#504e5a", "#3f414d", "#56525a"]))
    d.line((0, 0, 15, 0), fill="#77717a")
    d.line((0, 15, 15, 15), fill="#34343c")
    for x,y in [(2,3),(12,10),(4,12),(9,5)]:
        d.line((x,y,x+2,y),fill="#69616a")
    store("freight_cast_iron", iron)
    enamel = Image.new("RGB",(16,16),"#5a424e")
    d = ImageDraw.Draw(enamel)
    for y,c in [(0,"#b68b83"),(1,"#9c7271"),(3,"#674955"),(12,"#523b49"),(13,"#a67b6f"),(15,"#382e3a")]:
        d.line((0,y,15,y),fill=c)
    for x,y in [(1,4),(13,5),(2,10),(10,12)]:
        d.line((x,y,x+2,y),fill="#88717a")
        d.point((x,y+1),fill="#433d48")
    store("freight_chipped_enamel",enamel)
    fire = Image.new("RGB",(16,16),"#342737")
    d = ImageDraw.Draw(fire)
    for x in range(0,16,3):
        h=rng.randint(4,10)
        d.line((x,15,x,h),fill="#a44e44",width=2)
        d.line((x+1,15,x+1,h+3),fill="#e58352")
        d.point((x,13),fill="#f6b86c")
    store("freight_coals",fire)


def painted_food():
    # Diagonal ribbons interleave across the top face. Interrupted gold and
    # dark red pixels carry the spice through the pale curd.
    cheese=Image.new("RGB",(16,16))
    saffron=["#d9ac79","#eed29d","#f6deae","#eed5a6","#e2be8c","#c39a73","#98745f","#ac8165"]
    for y in range(16):
        for x in range(16):
            band=(x+(y if (x//4)%2==0 else -y))%8
            cheese.putpixel((x,y),tuple(bytes.fromhex(saffron[band][1:])))
    d=ImageDraw.Draw(cheese)
    for x,y in [(1,3),(6,2),(8,7),(4,11),(12,13),(13,4)]:
        d.line((x,y+1,x+1,y),fill="#b45646")
        d.point((x+1,y),fill="#df8b51")
    store("freight_saffron_curd",cheese)
    paper=Image.new("RGB",(16,16),"#7c617e")
    d=ImageDraw.Draw(paper)
    d.line((1,15,15,1),fill="#b59bb1",width=2)
    for n in [2,6,10]:
        d.line((n,15-n,n,11-n),fill="#9a8199")
        d.line((n+2,14-n,n+6,14-n),fill="#59475f")
    store("freight_spire_leaf",paper)


def geometry():
    iron="freight_cast_iron"; enamel="freight_chipped_enamel"
    parts=[box((x,0,z),(x+2.5,3,z+2.5),iron) for x in (2,11.5) for z in (3,10.5)]
    parts.extend([box((1.5,2.5,2.5),(14.5,10.5,13.5),enamel),
                  box((1,10.5,2),(15,11.5,14),iron),
                  box((2.6,3.3,2),(11,8.2,2.6),iron),
                  box((3.5,4.1,1.9),(10,7.6,2.1),"freight_coals",full=("north",),glow=5),
                  box((10.5,7,1),(13.8,8,2.4),"gold"),
                  box((9,11.5,9),(14,13,14),iron),
                  box((10,13,10),(13,15.3,13),enamel),
                  box((9.5,15.3,9.5),(13.5,16,13.5),iron),
                  box((2.5,11.5,4),(9.5,12.2,10.5),iron),
                  box((1.5,12.2,5),(2.5,12.8,9),iron),
                  box((3.3,12.2,5),(8.4,13.2,7.5),"freight_saffron_curd"),
                  box((4.5,12.2,8),(8.8,12.8,9.4),"freight_spire_leaf")])
    for x in (4.5,7.5):parts.append(box((x,4,1.6),(x+.55,7.8,2.3),iron))
    model(STOVE,parts,enamel)
    leaf="freight_spire_leaf";curd="freight_saffron_curd"
    meal=[box((1.5,0,4),(14.5,.65,11.5),leaf),box((3,.65,3.25),(12.5,1.2,11),leaf)]
    for i,(x,z) in enumerate([(3,5.5),(5,6.5),(7,5.4),(9,6.3)]):
        # Each fold rises above its neighbor where their edges overlap.
        top=(3.3,3.65,3.45,3.2)[i]
        piece=box((x,1.12,z),(x+3.1,top,z+3.2),curd,skip=("down",))
        piece["rotation"]=dict(origin=[x+1.5,2.25,z+1.6],axis="y",angle=22.5 if i%2==0 else -22.5)
        meal.append(piece)
    meal.extend([box((2.3,1.2,8.9),(4.8,1.8,10),curd),box((11.1,1.3,4.5),(13.3,2,5.4),leaf)])
    model(BRAID,meal,curd)


def generate():
    painted_metal()
    painted_food()
    geometry()
    for key in (STOVE,BRAID):
        pointer=dict(model=J+"block/"+key)
        variants={"":pointer} if key==BRAID else {"facing="+f:dict(pointer,y=90*i) for i,f in enumerate(("north","east","south","west"))}
        save(A/"blockstates"/(key+".json"),dict(variants=variants))
        save(A/"items"/(key+".json"),dict(model=dict(type=M+"model",**pointer)))
        loot(key)
    recipe(STOVE,[" S ","IFI","PPP"],dict(S="lunar_basalt_brick_slab",I="#minecraft:iron_ingot",F="#minecraft:furnace",P="rift_spire_planks"))
    discovery("rift_spire_planks",STOVE)
    lang=read(A/"lang/en_us.json")
    lang.update({"block.jugcraft."+STOVE:"Freight Yard Stove","block.jugcraft."+BRAID:"Saffron Curd Braid",
        "lunar.jugcraft.freight_stove":"Bring one Moon Curd and a sprig of Rift Saffron. Use the curd on the hot pan to make a braid.",
        "lunar.jugcraft.freight_cooked":"You folded the saffron into a warm curd braid."})
    save(A/"lang/en_us.json",dict(sorted(lang.items())))


if __name__=="__main__":
    generate()
