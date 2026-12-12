"""Painted finishes for lunar buildings. Original Jugcraft art by OpenAI Codex (GPT-6)."""
from random import Random
from PIL import ImageDraw
from grove_paint import blank, store, ramp, stamp, edge, outlined, PAINT, METAL, GOLD, SIDES
from wayfarer import A, J, save

B = J+"block/"
BASALT = ramp("111120 17182a 202238 2a2d42 353950 444a61 586076 737c8a")
CLAY = ramp("432e3c 604052 81505a 99605c b57466 cd8b70 e6ab82 f6d4a5")
SEA = ramp("132238 192e44 213f50 285361 306573 43818b 6a9c9f a1c4b7")
CLOTH = dict(
    lagoon=PAINT["bell_willow"][2], honey=GOLD,
    ochre=ramp("522632 713939 9e4830 bf5929 d97232 ea8a40 f6a24d f8ca6e"),
    ember=PAINT["rift_spire"][2], ash=BASALT,
    pearl=ramp("746374 857882 9b8d8d b6a99e ccbeae e0d2bd f6e6cf fff1df"),
    violet=ramp("251933 35234b 472f67 59397e 724896 885bac a077c8 bc99df"))
GLASS = dict(clear=METAL,lagoon=SEA,honey=GOLD,ember=PAINT["rift_spire"][3],smoked=BASALT)


def field(p,seed,lo=2,hi=5):
    rng=Random(seed)
    im=blank()
    d=ImageDraw.Draw(im)
    for y in range(16):
        run=lo
        for x in range(16):
            if rng.randrange(3)==0:run=rng.randint(lo,hi)
            d.point((x,y),p[run])
    return im


def blocks(key,p,rows):
    im=blank()
    rng=Random(key)
    for y,h,start,widths in rows:
        assert sum(widths)==16
        x=start
        for w in widths:
            tone=rng.choice((3,4,4,5))
            for dy in range(h):
                for dx in range(w):
                    k=tone
                    if rng.randrange(6)==0:k+=rng.choice((-1,1))
                    if dy==0:k+=1
                    if dx==0:k-=1
                    if dy==h-1 or dx==w-1:k=1
                    if (dx,dy) in [(0,0),(w-2,h-2)]:k-=1
                    stamp(im,x+dx,y+dy,str(min(7,max(0,k))),p)
            x+=w
    store(key,im)


def stone():
    im=field(BASALT,"sawn",2,3)
    d=ImageDraw.Draw(im)
    edge(d,(0,0,15,15),BASALT[4],BASALT[1])
    for x,y in [(1,5),(7,12),(12,2)]:
        stamp(im,x,y,".43. 32.. 2..4",BASALT)
    store("cut_lunar_basalt",im)
    blocks("lunar_basalt_bricks",BASALT,[(0,6,0,(10,6)),(6,5,4,(8,8)),(11,5,0,(7,9))])
    blocks("fired_regolith_bricks",CLAY,[(0,4,0,(7,9)),(4,4,3,(8,8)),(8,4,0,(9,7)),(12,4,5,(7,9))])
    im=blank()
    for y in range(0,16,4):
        for x in range(y%8//2,16,4):
            stamp(im,x,y,"2343 3453 4542 1221",SEA)
    store("tide_roof_tiles",im)
    im=field(SEA,"mineral",2,4)
    for y in (0,8):
        for x in (0,8):
            stamp(im,x,y,"33343331 34454431 34565431 45676541 34565431 34454431 33343331 11111111",SEA)
            stamp(im,x+3,y+3,"6",GOLD if x==y else METAL)
    store("seep_mosaic",im)
    for key,p in (("sunmetal_panels",GOLD),("seep_patina",SEA)):
        im=field(p,key,3,4)
        d=ImageDraw.Draw(im)
        edge(d,(0,0,15,15),p[5],p[1])
        for x,y in [(2,2),(12,2),(2,12),(12,12)]:stamp(im,x,y,"64 31",p)
        for x,y in [(4,7),(6,5),(8,3),(10,9),(8,11)]:stamp(im,x,y,".54 53.",p)
        if p is SEA:
            stamp(im,0,9,".45 32. 4..",GOLD)
            stamp(im,11,1,"...32 ..43. .3...",GOLD)
        store(key,im)


def fabric():
    for shade,p in CLOTH.items():
        im=blank()
        rng=Random(shade)
        for y in range(16):
            for x in range(16):
                k=4+int((x+2*y)%4==0)-int((x+2*y)%4==2)
                if rng.randrange(7)==0:k+=rng.choice((-1,1))
                stamp(im,x,y,str(k),p)
        # A small offset diamond woven in alternating rows reads even on a canopy.
        for x,y in ((1,1),(9,9)):
            stamp(im,x,y,"..5.. .5.5. 5.6.5 .3.3. ..3..",p)
        store(shade+"_clover_cloth",im)


def fittings():
    for shade,p in GLASS.items():
        im=blank()
        d=ImageDraw.Draw(im)
        edge(d,(0,0,15,15),p[5],p[2])
        for x,y in ((1,1),(13,13)):stamp(im,x,y,"63 31",p)
        stamp(im,3,3,"..6. .6.5 6.5. .5..",p)
        stamp(im,10,10,"..5 .4. 3..",p)
        store(shade+"_star_glass",im)
    im=blank()
    for x in (0,3):
        for y in (0,8):
            stamp(im,x,y,".6. 5.4 5.3 .42 .3. .5. .4. .3.",GOLD)
    store("sunmetal_chain",im)
    icon=blank()
    for x,y in [(3,9),(6,6),(9,3)]:
        stamp(icon,x,y,"..64. .5.42 5.43. 43.2. .32..",GOLD)
    store("sunmetal_chain",outlined(icon),"item")
    im=blank()
    d=ImageDraw.Draw(im)
    for x in (1,7,13):
        d.rectangle((x,0,x+1,15),GOLD[2])
        d.line((x,0,x,15),GOLD[5])
    for y in (2,13):
        d.rectangle((0,y,15,y+1),GOLD[2])
        d.line((0,y,15,y),GOLD[4])
        for x in (1,7,13):d.point((x,y),GOLD[6])
    store("sunmetal_grille",im)
    icon=blank()
    icon.alpha_composite(im.resize((14,14)),(1,1))
    store("sunmetal_grille",outlined(icon),"item")
    for suffix in ("","_on"):
        im=field(GOLD,"finial",4,6) if suffix else field(GOLD,"finial",2,4)
        d=ImageDraw.Draw(im)
        d.line((0,4,0,15),GOLD[6 if suffix else 5])
        stamp(im,0,0,"6666 5773 5773 3322",METAL if suffix else GOLD)
        store("sunmetal_finial"+suffix,im)


def part(lo,hi,tex,uv,glow=0):
    out={"from":lo,"to":hi,"faces":{side:dict(texture="#"+tex,uv=uv) for side in SIDES}}
    if glow:out["light_emission"]=glow
    return out


def model(key,textures,parts):
    save(A/f"models/block/{key}.json",dict(textures={k:B+v for k,v in textures.items()},elements=parts))


def lantern(key):
    p=METAL if key.startswith("dusk") else GOLD
    im=blank()
    # Window with a luminous, pointed crystal, fluted bronze rails and a slotted cap.
    stamp(im,0,0,"233332 245542 357753 357753 346643 245542",p)
    stamp(im,6,0,"655543 443332 322221 565654 332221 454543",GOLD)
    stamp(im,12,0,"6543 5322 4432 3211",GOLD)
    store(key,im)
    for hanging in (False,True):
        y=3 if hanging else 0
        parts=[part([5,y,5],[11,y+1,11],"s",[6,0,12,1]),
               part([6,y+1,6],[10,y+7,10],"s",[0,0,6,6],13),
               part([5,y+7,5],[11,y+8,11],"s",[6,3,12,4]),
               part([6,y+8,6],[10,y+9,10],"s",[12,0,16,1])]
        for x in (5,10):
            for z in (5,10):
                # The rails frame the recessed glowing crystal.
                parts.append(part([x,y+1,z],[x+1,y+7,z+1],"s",[7,0,8,6]))
        for x in (6,9):parts.append(part([x,y+9,7.5],[x+1,y+12,8.5],"s",[12,0,13,3]))
        parts.append(part([6,y+12,7.5],[10,y+13,8.5],"s",[12,0,16,1]))
        model(key+("_hanging" if hanging else ""),dict(s=key,particle=key),parts)


def pot(plant):
    key="regolith_pot"
    textures=dict(clay=key,particle=key)
    parts=[part([5.5,0,5.5],[10.5,4,10.5],"clay",[0,0,5,4]),
           part([5,4,5],[11,6,11],"clay",[0,4,6,6])]
    for piece,uv in zip(parts,([6,0,11,5],[6,6,12,12])):
        piece["faces"]["up"]["uv"]=uv
        piece["faces"]["down"]["uv"]=[6,0,11,5]
    if plant:
        key+="_"+plant
        textures["plant"]=plant+("_1" if plant.endswith("_sapling") else "")
        # Two double-sided diagonals, each with its own readable front and back.
        for angle in (-45,45):
            parts.append({"from":[4,6,8],"to":[12,14,8],
                          "rotation":dict(axis="y",angle=angle,origin=[8,6,8]),
                          "faces":dict(north=dict(texture="#plant",uv=[0,0,16,16]),
                                       south=dict(texture="#plant",uv=[16,0,0,16]))})
    model(key,textures,parts)


def materials():
    stone()
    fabric()
    fittings()
    im=field(CLAY,"slip",2,4)
    stamp(im,0,0,"45543 34532 23432 22321 655554 333332",CLAY)
    stamp(im,0,1,"..6.. .545. ..3..",GOLD)
    stamp(im,6,6,"655554 511214 522114 511214 521114 433332",CLAY)
    store("regolith_pot",im)
