"""Original pixel maps for the three Moon groves. OpenAI Codex (GPT-6).

One texel per sixteenth of a block. Separate cuts of the trunk share a heartwood
palette. The little door lights repeat the seed, pear and split ember shapes.
"""
import math
from random import Random
from PIL import Image, ImageDraw
from wayfarer import A, J, save


def ramp(s):
    return ["#"+k for k in s.split()]


# Bark, heartwood, foliage and flower/fruit, ordered from occlusion to glint.
PAINT = {
    "bell_willow": (
        "151a30 202642 303652 404962 505e75 647f8d 88a4a6 b7d1bb",
        "172331 273d4c 3b5666 4b6e7c 638998 80a7ae a4c5c4 d5e2ce",
        "11213b 12344c 14485c 196070 268184 45a69a 79cbaa c2eab9",
        "4a2942 8c4842 b46636 de9034 f4b847 ffda77 fff2ac fffce3"),
    "milkglass_pear": (
        "493745 684954 86605b a67c67 c39879 ddb892 ebd5ae f8e8ca",
        "624552 855b55 a7765e c0916c d5ab7f e5c195 f4d7ac ffe9c6",
        "29384b 354e61 456980 61879a 86a8ac a5c6b9 cde0bd f2efcb",
        "5b4267 986080 c97887 f19a89 ffb786 ffda9a fff1c6 fffff4"),
    "rift_spire": (
        "160f20 241829 342235 493044 62404c 854b48 b96b46 f9b857",
        "201321 321c2c 492738 603145 773f4a 914e50 b36b59 d79768",
        "190f25 301936 482044 60254a 832d49 a9414c d46149 f3a453",
        "522338 962d31 bf4320 e46620 ff972e ffc14b ffe791 fff8bd"),
}
PAINT = {wood: tuple(ramp(s) for s in ramps) for wood, ramps in PAINT.items()}
GOLD = ramp("392235 603139 8b4c36 b97538 d99645 f3b856 ffdb80 fff4bc")
METAL = ramp("121a30 243047 3c455e 526783 7392a4 98b6ba c1d4cd f2f3d7")
INK = "#191625"
CLEAR = (0,0,0,0)
SIDES = ("north","east","south","west","up","down")


def blank(w=16,h=16,color=CLEAR):
    return Image.new("RGBA",(w,h),color)


def store(key, image, folder="block"):
    path = A/"textures"/folder/(key+".png")
    path.parent.mkdir(parents=True,exist_ok=True)
    image.save(path)


def stamp(im, x, y, pattern, colors, flip=False):
    """Dots skip, dashes cut a hole. Row positions can wrap at a tile seam."""
    for j,row in enumerate(pattern.split()):
        for i,ch in enumerate(row[::-1] if flip else row):
            if ch != ".":
                im.putpixel(((x+i)%im.width,(y+j)%im.height), CLEAR if ch=="-" else
                            tuple(bytes.fromhex(colors[int(ch,16)][1:]))+(255,))


def edge(d, rect, top, low):
    x,y,r,b=rect
    d.line([(x,b),(x,y),(r,y)],top)
    d.line([(r,y+1),(r,b),(x+1,b)],low)


def grain(wood, bark=False, size=(16,16), seed=""):
    # Annual ribbons wander around isolated eyes. The darker bark splits into
    # vertical plates, with pale interrupted scarring on the orchard variety.
    p=PAINT[wood][0 if bark else 1]
    im=blank(*size)
    d=ImageDraw.Draw(im)
    rng=Random(wood+seed+str(bark))
    phase=rng.random()*6
    for y in range(im.height):
        for x in range(im.width):
            t=y*math.tau/16
            bend=.53*math.sin(t+phase+x*.44)+.38*math.sin(2*t-x*.13)
            u=x+bend
            line=math.floor(u*2+1.6*math.sin(u*.79+phase))
            value=(3,4,4,5,4,3,3,4,5,4,4,3,4,4,5,4)[line%16]
            if bark:
                value=(1,2,3,4,4,3,2,2,3,4,3,2,1,3,4,3)[math.floor(u)%16]
                if wood=="milkglass_pear":value+=1
            if rng.random()<.14:value+=rng.choice((-1,1))
            d.point((x,y),p[value])
    if bark:
        if wood=="bell_willow":
            stamp(im,2,1,".5.. .41. .41. 53.. 41.. 42.. 31.. .31. .41. .51. ..4.",p)
            stamp(im,10,8,"..4. .542 .513 6313 4214 423. 512. .13. .4..",p)
            stamp(im,6,11,".56 541 413 321 .32 .41",p)
            stamp(im,13,5,".65 641 42. 3..",p)
        elif wood=="milkglass_pear":
            for x,y,w in [(0,2,4),(8,1,2),(4,6,4),(12,8,4),(7,12,3),(1,14,3),(12,15,2)]:
                d.line((x,y,x+w-1,y),p[2])
                d.line((x+1,y+1,x+w,y+1),p[6])
            stamp(im,9,3,".56. 6432 6321 .564",p)
            stamp(im,1,9,"..54 .652 6411 .564",p)
        else:
            stamp(im,2,12,".31. .42. 421. 351. .61. .52. .31. ..21 ..41",p)
            stamp(im,10,5,".31. .421 .531 .641 3712 251. 31.. 21.. 3...",p)
            stamp(im,6,3,".41 521 31. 21. 4..",p)
    else:
        stamp(im,4,6,"..5. .54. 5323 5203 5313 .536 ..45",p)
        stamp(im,12,14,".35 325 235 .4.",p)
    return im


def endgrain(wood, stripped):
    bark,p,_,_=PAINT[wood]
    im=blank()
    d=ImageDraw.Draw(im)
    cx,cy={"bell_willow":(6.9,8.2),"milkglass_pear":(8.4,7.1),"rift_spire":(7.3,7.8)}[wood]
    for y in range(16):
        for x in range(16):
            rim=min(x,y,15-x,15-y)
            u,v=abs(x-cx),abs(y-cy)
            r=max(u,v)+min(u,v)*.26+.22*math.sin(x+y*.4)
            k=(2,4,5,3,4,5,3,5,4,3,5)[min(10,int(r))]
            color=p[k]
            if not stripped and (rim==0 or (rim==1 and (x+y)%7 in (2,3))):
                color=bark[(x*3+y*5)%4+1]
            d.point((x,y),color)
    stamp(im,1,4,"2... .23. ...3",p)
    stamp(im,10,11,"2... .22. ...2 ...2",p)
    return im


def boards(wood, size=(16,16), seed=""):
    p=PAINT[wood][1]
    im=blank(*size)
    d=ImageDraw.Draw(im)
    rng=Random(wood+"/sawn/"+seed)
    for y in range(0,size[1],4):
        joint=(2+7*(y//4)+rng.randrange(3))%size[0]
        tone=rng.choice((3,4,4,5))
        for j in range(4):
            for x in range(size[0]):
                if x%rng.choice((3,5,7))==0:run=rng.choice((-1,0,0,0,1))
                value=[tone+1,tone,tone,tone-2][j]+run
                if x==joint:value=2 if j<3 else 1
                if x==(joint+1)%size[0] and j<3:value+=1
                d.point((x,y+j),p[max(1,min(6,value))])
        if (y//4)%2==0:
            stamp(im,(joint+5)%size[0],y,".55. 4223 .554",p)
    return im


def leaves(wood):
    p,f=PAINT[wood][2:]
    im=blank()
    rng=Random(wood+"/crown")
    for y in range(16):
        for x in range(16):
            if rng.random()>.19:
                stamp(im,x,y,str(rng.choice((0,1,1,2))),p)
    if wood=="bell_willow":
        for i,x in enumerate((0,3,6,9,12,14)):
            y=(i*5)%16
            stamp(im,x,y,".2. 432 453 352 24- 43. 532 64- 4-. 523 642 53- 3-. 2.. -..",p,i%2)
        stamp(im,4,8,".65 73. 5..",p)
    elif wood=="milkglass_pear":
        for i,(x,y) in enumerate(((1,1),(7,0),(11,4),(4,5),(9,9),(0,10),(5,12),(13,13))):
            stamp(im,x,y,"..43. .5632 56421 44254 .2543 -32-.",p,i%2)
        for x,y in [(1,3),(11,10),(7,0)]:
            stamp(im,x,y,".6. 737 .5.",f)
    else:
        for i,(x,y) in enumerate(((0,0),(4,3),(8,0),(13,4),(1,9),(6,11),(10,7),(13,13))):
            stamp(im,x,y,"..6.. ..5.4 5.4.3 4.343 32342 .232. .-2-.",p,i%2)
    return im


# Individual plant silhouettes. The seedling's split tip and paired leaves
# carry through into the sapling and the much larger crown.
SPROUT = {
    "bell_willow": ("....5... ...454.. ..55343. .5321343 .43.12.2 32..13.. 2...24.. ....24.. ....23..",
        "......54..... .....5534.... ....643253... ...54.23.432. ..64..23..53. .53.5.23..42. .4.64324...2. 32.532124.... 2..42.13454.. ...3..24..43. ..2...24...3. ......23...2. ......24..... ......25..... ......24..... ......23....."),
    "milkglass_pear": ("..65.... .764..65 .543.654 ..32553. ...43... 65423... .5434... ...23... ...24...",
        "...65...... ..765...65. ..543..765. ...32.6543. ....43432.. .65.23..... 765423..65. 543323.7654 .3223455432 ....23332.. ....34..... ....34..... ...34...... ...23...... ...24......"),
    "rift_spire": ("...6... .5.5..5 .4.4.43 423435. 342343. .2323.. ...23.. ...24.. ...23..",
        ".....6..... .....5..... ..5..4..6.. ..4.343.5.. .43.242.4.. .343.2343.. ..232343..6 6...234...5 4...23..443 34..23.343. .34223432.. ..23234.... ....23..... ....24..... ....23..... ....24.....")
}
FLOWERS = {
    "bell_willow": (".....a... ....bcba. ...cfdcba ...eb.bca ....9..8. ...53.... ...42..65 .5.32.543 54323532. .43232... ..323.... ...23....", METAL),
    "milkglass_pear": ("....e.... .e..f..e. .dfefefd. ..fb9bf.. eff9a9ffe ..fb9bf.. .dfe3efd. .e.43..e. ...32.65. 65423543. .432432.. ...23....", GOLD),
    "rift_spire": ("....f.... .e..e..d. .d.cdc.c. .bcdfdcb. ..abeba.. ...9a9... ....3...5 .5.43..43 .4.32.43. .342343.. ..3232... ...23....", GOLD)
}
FRUIT = {
    "bell_willow": "....0..... ....32.... ...4523... ..564222.. .65321212. .54211212. 7654444432 4..563...2 ....52....",
    "milkglass_pear": "....1.45.. ....2453.. ...6542... ...7542... ..764432.. .67554321. .76544321. 5675544321 4565543321 .34543221. ..222211..",
    "rift_spire": "....4..... ...65..... ...75..5.. ..765.54.. ..754.43.. .76545432. .75535432. 565434321. 45433221.. .332211..."
}


def outlined(im):
    out=blank(*im.size)
    for y in range(im.height):
        for x in range(im.width):
            if im.getpixel((x,y))[3]:
                for u,v in ((x-1,y),(x+1,y),(x,y-1),(x,y+1)):
                    if 0<=u<im.width and 0<=v<im.height:out.putpixel((u,v),(25,20,35,255))
    out.alpha_composite(im)
    return out


def botanical(wood,crop,flower):
    bark,p,leaf,fruit=PAINT[wood]
    for i,pattern in enumerate(SPROUT[wood]):
        im=blank()
        rows=pattern.split()
        stamp(im,(16-max(map(len,rows)))//2,16-len(rows),pattern,leaf)
        # The stem takes its colour from the bark of the adult tree.
        x=7 if wood!="bell_willow" else 8
        for y in range(13,16):
            ImageDraw.Draw(im).line((x,y,x+1,y),bark[2])
            ImageDraw.Draw(im).point((x,y),bark[5])
        store(wood+"_sapling_"+str(i),im)
        if i==1:
            ico=blank()
            ico.alpha_composite(im.resize((12,13),Image.Resampling.NEAREST),(2,1))
            store(wood+"_sapling",outlined(ico),"item")
    im=blank()
    pattern,_=FLOWERS[wood]
    stamp(im,3,16-len(pattern.split()),pattern,leaf+fruit)
    store(flower,im)
    ico=blank()
    ico.alpha_composite(im,(0,-1))
    store(flower,outlined(ico),"item")
    ico=blank()
    stamp(ico,3,3,FRUIT[wood],fruit)
    if wood=="milkglass_pear":stamp(ico,9,3,"45 53",leaf)
    if wood=="bell_willow":stamp(ico,7,2,"23 45",leaf)
    store(crop,outlined(ico),"item")
    store(wood+"_leaves",leaves(wood))

def cluster(wood,age):
    """Continuous shaded faces for the stepped silhouette, plus separate cut ends."""
    bark,p,leaf,f=PAINT[wood]
    key=wood+"_cluster_"+str(age)
    # Each box has a distinct footprint or joins along a hidden face.
    shapes=[(7,13,7,9,16,9,"stem")]
    if age==0:
        shapes.append((6,12,6,10,13,10,"bud"))
    elif wood=="bell_willow":
        rim=12-2*age
        shapes.extend([(8-age,rim+1,8-age,8+age,13,8+age,"bell"),
                       (7-age,rim,7-age,9+age,rim+1,9+age,"lip"),
                       (7,rim-2,7,9,rim,9,"seed")])
    elif wood=="milkglass_pear":
        y=11-2*age
        shapes.extend([(7,11,7,9,13,9,"fruit"),
                       (8-age,y+1,8-age,8+age,11,8+age,"fruit"),
                       (7-age,y-1,7-age,9+age,y+1,9+age,"fruit"),
                       (8-age,y-2,8-age,8+age,y-1,8+age,"foot"),
                       (9,12,7,12,13,9,"bud")])
    else:
        y=11-2*age
        shapes.extend([(6,11,6,10,13,10,"bud"),(6,y+1,6,10,11,10,"gem"),
                       (7,y,7,10,y+1,10,"gem"),(7,y-2,8,9,y,10,"tip")])
        if age>=2:
            shapes.extend([(10,9,7,12,12,9,"gem"),(10,7,7,11,9,9,"tip"),
                           (4,10,8,6,12,10,"gem"),(4,9,8,5,10,10,"tip")])
    palette=leaf if age<2 else tuple(leaf[:2])+tuple(f[1:7]) if age==2 else f
    atlas=blank(64,64)
    d=ImageDraw.Draw(atlas)
    elements=[]
    for i,(x,y,z,r,h,b,kind) in enumerate(shapes):
        colors=bark if kind=="stem" else leaf if kind=="bud" else palette
        faces={}
        for j,side in enumerate(SIDES):
            width=(b-z if side in ("east","west") else r-x)
            height=b-z if side in ("up","down") else h-y
            u,v=10*j,0 if i==0 else sum(max(e[4]-e[1],e[5]-e[2])+1 for e in shapes[:i])
            for t in range(height):
                for a in range(width):
                    k=round(5-3*a/max(1,width-1))
                    if kind in ("gem","tip"):
                        k=(6,4,2,3)[a%4]+(1 if t==0 else 0)
                        if (a+t+j)%5==0:k-=1
                    elif kind=="bell":
                        # Rolled shoulder, fluted sides, dark seam above the flared hem.
                        k=(3,6,5,4,3,2)[a]+(1 if t==1 else -1 if t in (0,height-1) else 0)
                        if age==3 and (a,t) in ((2,2),(1,3),(3,3),(2,4)):k=7
                    elif kind=="lip":k=(4,6,7,6,5,5,4,3)[a] if j<4 else 3
                    elif kind in ("fruit","foot"):
                        if a==1 and 8<=h-t<=10:k=7
                        if kind=="foot":k-=2
                        if (a+3*t+j)%7==0:k+=1
                    if side=="up":k=4+(a+t)%2
                    if side=="down":k=1+(a+t)%2
                    d.point((u+a,v+t),colors[max(0,min(7,k))])
            uv=[coord/4 for coord in (u,v,u+width,v+height)]
            faces[side]=dict(texture="#skin",uv=uv)
        element={"from":[x,y,z],"to":[r,h,b],"faces":faces}
        if wood=="rift_spire" and age==3 and kind in ("gem","tip"):element["light_emission"]=9
        elements.append(element)
    store(key,atlas)
    save(A/f"models/block/{key}.json",dict(textures=dict(skin=J+"block/"+key,particle=J+"block/"+wood+"_leaves"),
                                         elements=elements))


WINDOW = {
    "bell_willow": ("...##...","..####..",".######.",".######.","########","...##..."),
    "milkglass_pear": ("...##...","..####..","..####..",".######.","########",".######."),
    "rift_spire": ("...##...","...##...",".#.##.#.",".######.","..####..","...##..."),
}


def panel(im,wood,top):
    p=PAINT[wood][1]
    d=ImageDraw.Draw(im)
    edge(d,(0,top,15,top+15),p[6],p[1])
    edge(d,(2,top+2,13,top+13),p[1],p[6])
    edge(d,(3,top+3,12,top+12),p[5],p[2])
    for x in (1,14):
        for y in (top+1,top+14):
            d.point((x,y),GOLD[5])
            if x==14:d.point((x,y+1),GOLD[1])
    holes={(x+4,top+y+5) for y,row in enumerate(WINDOW[wood]) for x,v in enumerate(row) if v=="#"}
    for x,y in sorted(holes):
        for u,v in ((x+1,y),(x-1,y),(x,y+1),(x,y-1)):
            if (u,v) not in holes:d.point((u,v),GOLD[5 if v>y else 2])
        d.point((x,y),CLEAR)


def door(wood):
    # Treat the two halves as one 16 by 32 carving. Each district has its
    # own joinery, aperture and hardware. Hinges share the vanilla pivot.
    bark,p,leaf,fruit=PAINT[wood]
    im=grain(wood,size=(16,32))
    d=ImageDraw.Draw(im)
    edge(d,(0,0,15,31),p[6],p[1])
    for x in (2,12):
        d.line((x,2,x,29),p[2])
        d.line((x+1,2,x+1,29),p[5])
    if wood=="bell_willow":
        # Tall louvred shutters and a brass-banded bell opening.
        stamp(im,4,3,"...54... ..6554.. .64--34. .6----3. .5----2. 64----32 6------2 6------2 6------2 5------2 444--333 ...33...",GOLD)
        for y in (17,20,23,26):
            stamp(im,4,y,"65565655 45444434 21222212",p)
        stamp(im,3,15,"3443444343",GOLD)
        stamp(im,7,14,"76 54",GOLD)
    elif wood=="milkglass_pear":
        # A split barn door, leaded panes and diagonal lower bracing.
        for x in (4,9):
            for y in (3,9):
                stamp(im,x,y,"211 3-- 2-- 2-- 566",p)
        for y in (15,27):
            d.rectangle((2,y,13,y+2),p[4])
            edge(d,(2,y,13,y+2),p[6],p[2])
        for i in range(9):stamp(im,3+i,25-i,"653 53.",p)
        stamp(im,6,14,".55. 6776 6544 .33.",fruit)
    else:
        # Dark resin seals, three narrow slits and a split ember inlay.
        for x,y,n in ((4,7,5),(7,3,10),(10,7,5)):
            stamp(im,x,y,"21",fruit)
            for i in range(n):stamp(im,x,y+1+i,"4-",fruit)
            stamp(im,x,y+1+n,"63",fruit)
        for y in (1,15,28):
            d.rectangle((1,y,14,y+1),METAL[0])
            d.line((1,y,14,y),METAL[3])
            for x in (2,13):d.point((x,y),GOLD[5])
        stamp(im,4,18,"...45... ..43.5.. .43..25. 43.65.25 4.6775.5 .435542. ..4232.. ...32...",fruit)
    for y in (3,25):
        d.rectangle((0,y,3,y+1),METAL[1])
        d.line((0,y,2,y),METAL[4])
        d.point((1,y),GOLD[5])
    stamp(im,12,14,"34 65 42 21",GOLD)
    return im


def joinery(wood):
    p=PAINT[wood][1]
    im=door(wood)
    store(wood+"_door_top",im.crop((0,0,16,16)))
    store(wood+"_door_bottom",im.crop((0,16,16,32)))
    icon=blank()
    icon.alpha_composite(im.resize((8,14),Image.Resampling.NEAREST),(4,1))
    store(wood+"_door",outlined(icon),"item")
    hatch=boards(wood)
    panel(hatch,wood,0)
    store(wood+"_trapdoor",hatch)
    ladder=blank()
    d=ImageDraw.Draw(ladder)
    for x in (2,12):
        for i in (0,1):d.line((x+i,0,x+i,15),p[5-3*i])
    for y in (1,5,9,13):
        d.rectangle((2,y,13,y+1),p[1])
        d.line((3,y,12,y),p[5])
        for x in (3,12):d.point((x,y),GOLD[5])
    store(wood+"_ladder",ladder)
    icon=blank()
    icon.alpha_composite(ladder.resize((14,14),Image.Resampling.NEAREST),(1,1))
    store(wood+"_ladder",outlined(icon),"item")


def signs(wood):
    p=PAINT[wood][1]
    for hanging in (False,True):
        key=wood+("_hanging_sign" if hanging else "_sign")
        im=boards(wood,(32,32),"sign")
        d=ImageDraw.Draw(im)
        if hanging:
            # Chain planes occupy the upper-right quadrant of the sign atlas.
            d.rectangle((18,0,31,13),CLEAR)
            for x,y in ((20,0),(29,0),(22,7),(28,8)):
                stamp(im,x,y,"54 23 45 32 54 23",METAL)
            edge(d,(18,16,31,25),p[6],p[1])
            edge(d,(2,16,15,25),p[6],p[1])
        else:
            for x in (0,1):edge(d,(x,16+x,23-x,27-x),p[5],p[2])
        store(key,im)
        icon=blank()
        d=ImageDraw.Draw(icon)
        if hanging:
            for x in (4,10):stamp(icon,x,1,"45 23 54 32",METAL)
        else:d.rectangle((7,9,8,14),p[3])
        y=5 if hanging else 2
        icon.alpha_composite(boards(wood,(14,8)),(1,y))
        edge(d,(1,y,14,y+7),p[6],p[2])
        d.line((4,y+2,10,y+2),p[1])
        d.line((5,y+5,9,y+5),p[1])
        store(key,outlined(icon),"item")
        # The edit screen has its own upright board, including the post.
        if hanging:
            store(wood,boards(wood,(16,16)),"gui/hanging_signs")
        else:
            gui=blank(24,26)
            gui.alpha_composite(boards(wood,(24,12)),(0,0))
            ImageDraw.Draw(gui).rectangle((11,12,12,25),p[3])
            store(wood,gui,"gui/signs")


def tables(wood):
    bark,p,leaf,fruit=PAINT[wood]
    im=boards(wood)
    d=ImageDraw.Draw(im)
    for y in (1,9):
        d.rectangle((1,y,14,y+5),INK)
        for i,(x,width,pal) in enumerate(((2,2,leaf),(4,1,GOLD),(5,3,fruit),(9,2,METAL),(11,1,leaf),(12,2,GOLD))):
            if y==9:x=15-x-width
            top=y+(i+y)%2
            d.rectangle((x,top,x+width-1,y+5),pal[3])
            d.line((x,top,x,y+5),pal[4])
            d.line((x,top,x+width-1,top),pal[6])
            if width>1:d.line((x,y+4,x+width-1,y+4),GOLD[5])
        d.line((0,y+6,15,y+6),p[6])
    store(wood+"_bookshelf",im)
    for chart in (False,True):
        key=wood+("_chart_table" if chart else "_workbench")
        im=grain(wood)
        d=ImageDraw.Draw(im)
        edge(d,(0,0,15,15),p[6],p[1])
        d.rectangle((3,4,12,13),p[1])
        for y in (4,9):
            d.rectangle((4,y,12,y+3),p[3])
            d.line((4,y+1,11,y+1),p[5])
            d.line((7,y+2,9,y+2),GOLD[2])
            d.line((7,y+1,9,y+1),GOLD[5])
        d.rectangle((0,0,15,2),p[2])
        d.line((0,0,15,0),p[6])
        if chart:
            d.rectangle((3,0,10,6),METAL[6])
            stamp(im,4,1,"..4.1. .43.2. 432... 32.11. 2.....",leaf)
        else:
            stamp(im,3,2,"4455 6432 .53. .43. .32. .32. .21.",GOLD)
            stamp(im,10,2,".45. .43. .43. .43. 5321 4321 2121",METAL)
        store(key,im)
        im=boards(wood)
        d=ImageDraw.Draw(im)
        edge(d,(0,0,15,15),p[6],p[1])
        if chart:
            d.rectangle((2,2,12,12),METAL[6],METAL[4])
            stamp(im,3,3,"..43..4.. .454.4... 453..3..4 32..3..45 ...34.454 ..4..453. .4..43... 4...32... ...3.....",leaf)
            stamp(im,9,9,".567. 63.25 4.7.3 52.14 .432.",GOLD)
        else:
            for x in (2,6,10):
                for y in (2,6,10):
                    d.rectangle((x,y,x+3,y+3),p[4])
                    edge(d,(x,y,x+3,y+3),p[1],p[6])
            d.line((1,14,14,14),GOLD[4])
            for x in range(2,15,3):d.point((x,14),GOLD[1])
        store(key+"_top",im)


def ground():
    p=PAINT["bell_willow"][2]
    for key,pal in (("crater_moss",p),("silver_pasture",PAINT["milkglass_pear"][2])):
        im=blank()
        rng=Random(key)
        for y in range(16):
            for x in range(16):
                stamp(im,x,y,str(rng.choice((2,3,3,4))),pal)
        for x,y in ((1,1),(8,0),(14,4),(6,6),(2,10),(11,11),(5,14)):
            stamp(im,x,y,".54. 6532 432. .2.." if key=="crater_moss" else ".6.5 4353 .32.",pal,rng.choice((True,False)))
        store(key,im)
        # Turf wraps over a band of exposed regolith. On steep banks the
        # grass breaks into short, irregular roots instead of tiling vertically.
        side=blank()
        soil=ramp("222036 36334e 48465a 57576a 656b7d 798598 96a3b2 bcc5c3")
        for x in range(16):
            depth=3+rng.randrange(3)+(2 if x in (3,11) else 0)
            for y in range(16):
                if y<depth:side.putpixel((x,y),im.getpixel((x,y)))
                else:stamp(side,x,y,str(1 if y==depth else rng.choice((2,3,3,3,4,4,5))),soil)
        store(key+"_side",side)


def paint(wood,crop,flower):
    for stem,bare in ((wood,False),("stripped_"+wood,True)):
        store(stem+"_log",grain(wood,not bare))
        store(stem+"_log_top",endgrain(wood,bare))
    store(wood+"_planks",boards(wood))
    botanical(wood,crop,flower)
    for age in range(4):cluster(wood,age)
    joinery(wood)
    signs(wood)
    tables(wood)
