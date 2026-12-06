"""Low Water. Original pearl inlays, a porcelain tide bowl and a drowned town in the sky."""
from math import sin,cos,pi,hypot
from random import Random
from PIL import Image,ImageDraw
from asset_png import save_rgba
from home_art import box,model
from reverie_theatre import star
from blush_art import disk

KIN=("ray","whale","jelly","nautilus","horse","turtle")
NAMES=("Kite Ray","Orchard Whale","Bell Jelly","Stair Nautilus","Reed Horse","Island Turtle")
BASES=("Sand","Dried Kelp Block","Amethyst Block","Prismarine","Clay","Moss Block")
LABELS={"tide_basin":"Low Water Basin","tide_crown":"Crown of Tides",
        **{k+"_mosaic":n+" Shell Mosaic" for k,n in zip(KIN,NAMES)}}
RECIPES={"tide_basin":(["P P","SCS"," B "],dict(P="prismarine_shard",S="smooth_stone_slab",C="clock",B="bricks"))}
MESSAGES=dict(tab_4="Low water",tide_basin="Stand this bowl in front of source water. At low tide the block under it calls a guide. See More studies in a Dream Folio.",
    mosaic="Use to revisit the second shore. Set all six in a straight row behind a Low Water Basin to call the procession.",
    tide_crown="Use to show or close the procession of the six tide guides.",
    falling="Low water in %s",ebb="Low water for %s",tide_wait="The shore is hidden. Low water returns in %s on the Overworld clock.",
    tide_water="Put a water source directly behind the basin at the same height, or make a row of the six mosaics there.",
    tide_base="Stand the basin on sand, dried kelp, amethyst, prismarine, clay or moss. The folio shows which guide each calls.",
    tide_row="For the procession, put one of each mosaic in a straight row behind the basin. Place the basin in front of any tile.",
    tide_help="Set source water behind the bowl. At low tide bring Dream Sight and a folio. Try empty-handed. One canvas prints eight tiles.",
    crown_help="Line up all six tiles behind the bowl instead of water. Use Dream Sight and a folio at low tide. Print the procession for its crown.",
    tide_floor="Base",tide_when="Time follows the Overworld sun. Low water lasts from midmorning through noon and again twelve game hours later.",
    tide_finale="Procession")
for i,n in enumerate(NAMES):MESSAGES["tide_"+str(i)]=n

DEEP="#101d40";SEA="#145372";POOL="#149b99";FOAM="#8af9da";PEARL="#fff3c7"
BRASS="#ffb653";ROSE="#ff7773";PLUM="#a04474";LILAC="#b49cff";BLUE="#4371ae"

def spirit(k):
    im=Image.new("RGBA",(96,96))
    d=ImageDraw.Draw(im)
    def p(c,*a):d.polygon(a,c)
    def e(c,*a):d.ellipse(a,c)
    def l(c,w,*a):d.line(a,c,width=w)
    def eye(x,y):
        e(DEEP,x-3,y-3,x+3,y+3);e(PEARL,x-1,y-2,x+1,y);d.point((x,y+2),BRASS)
    if k=="ray":
        # A festival kite with two ribbons trailing through the split wings.
        l(ROSE,2,51,50,70,69,67,81,76,89);l(BRASS,2,47,48,57,70,48,81,54,90)
        for mirror in (False,True):
            def wing(c,*pts):p(c,*[(96-x if mirror else x,y) for x,y in zip(pts[::2],pts[1::2])])
            wing(FOAM,48,29,34,34,13,23,3,11,6,38,17,59,34,56,48,71)
            wing(BLUE,46,39,33,39,10,28,18,52,33,50,46,62)
            wing(PLUM,38,43,14,33,23,49)
            wing(ROSE,33,43,18,37,24,45)
            wing(BRASS,31,31,33,19,41,14,38,25,44,34)
        p(PEARL,48,26,60,34,48,66,36,34)
        p(POOL,48,38,54,44,48,55,42,44)
        eye(39,34);eye(57,34);star(d,48,44,3,BRASS)
        for x in (10,86,14,82,20,76):star(d,x,22+abs(x-48)%9,2,PEARL)
    if k=="whale":
        p(BLUE,10,45,29,34,67,47,77,42,74,30,82,35,93,27,90,43,82,48,74,61,55,73,22,70,6,59)
        p(FOAM,7,57,27,62,53,62,71,56,78,50,69,63,49,73,26,72,9,63)
        for x in range(16,45,5):l(SEA,1,x,64,x+4,70)
        p(SEA,39,58,55,58,51,72,34,84,39,73)
        p(LILAC,42,62,50,60,46,71,38,78)
        eye(25,51)
        for x,y,r in [(24,29,8),(39,20,12),(55,30,8)]:
            l(BRASS,3,x,42,x,y)
            e(POOL,x-r,y-r,x+r,y+r);e(FOAM,x-r+2,y-r+1,x+1,y+2)
            for dx,dy in [(-4,1),(3,4),(2,-4)]:e(ROSE,x+dx-1,y+dy-1,x+dx+2,y+dy+2)
        for x in range(40,68,7):star(d,x,51,2,PEARL)
    if k=="jelly":
        for n in range(7):
            x=24+n*8
            pts=[(x+round(4*sin(y*.21+n)),y) for y in range(43,88-abs(3-n)*4)]
            d.line(pts,(ROSE,LILAC,FOAM)[n%3],width=2 if n%2 else 3)
            star(d,*pts[-1],3,BRASS)
        p(PLUM,12,48,18,25,35,13,61,13,78,25,84,48,72,54,59,49,48,56,36,49,24,54)
        p(ROSE,15,44,20,26,36,15,60,15,75,26,81,44,66,39,49,44,30,39)
        p(PEARL,25,35,33,21,43,17,35,34)
        p(BRASS,42,36,48,16,60,37,50,41)
        for x in range(21,77,9):star(d,x,45,3,PEARL)
        l(BRASS,2,38,15,35,5,45,10,48,3,53,10,61,5,58,15)
    if k=="nautilus":
        for i in range(5):l(ROSE if i%2 else BRASS,3,31,61,13+i,56+6*i,5+i*2,49+8*i)
        e(ROSE,13,46,54,72);eye(23,57)
        e(BRASS,26,10,88,72);e(PEARL,30,13,85,68)
        pts=[]
        for i in range(151):
            a=i*.09;r=i*.194
            pts.append((round(57+r*cos(a)),round(42+r*sin(a))))
        d.line(pts,SEA,width=5)
        for i in range(90,151,5):d.line((pts[i-69],pts[i]),PLUM,width=2)
        for x,y in pts[91::10]:star(d,x,y,2,BRASS)
        for i in range(6):
            x,y=37+i*8,85-i*3
            d.rectangle((x,y,x+7,y+2),FOAM)
    if k=="horse":
        pts=[(round(55+i*.22*cos(i*.077)),round(70+i*.19*sin(i*.077))) for i in range(96)]
        d.line(pts,BRASS,5)
        p(BRASS,14,38,29,30,35,17,51,12,68,26,56,44,69,62,61,72,50,60,38,51,41,35,30,41,17,46)
        p(ROSE,42,21,34,9,46,13,53,6,56,16,70,12,66,24,80,30,60,34)
        p(POOL,58,44,85,38,72,52,84,59,65,58)
        l(PEARL,3,20,40,34,35,41,28)
        for y in range(39,60,5):l(PLUM,2,43+(y-39)//2,y,52+(y-39)//2,y-2)
        eye(45,25)
        for x in (15,23,32):l(FOAM,2,x,83,x-4,75,x+2,65,x,58+x%5)
    if k=="turtle":
        for x in (33,64):
            p(POOL,x,56,x+14,56,x+7,75,x-6,83,x,69)
            l(FOAM,2,x+6,65,x+1,75)
        e(FOAM,7,43,29,60);eye(16,49)
        p(BRASS,20,54,26,36,48,25,67,30,82,49,91,56,75,65,34,65)
        p(SEA,25,54,30,39,49,29,66,34,80,53,69,59,41,60)
        for x,y in [(37,46),(53,40),(67,47),(51,54)]:
            p(POOL,x-7,y,x-4,y-6,x+4,y-6,x+7,y,x+4,y+5,x-4,y+5)
            star(d,x,y,4,FOAM)
        d.rectangle((45,12,56,30),PEARL);d.rectangle((43,13,58,16),ROSE)
        p(ROSE,41,10,51,3,60,10);d.rectangle((47,10,54,12),BRASS)
        d.rectangle((49,21,52,27),SEA)
        for x in (34,65):l(POOL,4,x,32,x+2,20);l(FOAM,2,x,27,x-5,22)
    return im

def coast():
    # A second, inverted port hangs from the sky. Each plane is a static cutout.
    rng=Random(340)
    sky,mid,near=[Image.new("RGBA",(256,144)) for _ in range(3)]
    d=ImageDraw.Draw(sky)
    for y in range(144):
        for x in range(256):
            if (abs(x-127.5)/128)**2+(abs(y-71.5)/73)**4>1:continue
            t=min(1,max(0,(y-9)/104))
            a,b=((22,20,62),(70,148,192)) if y<113 else ((4,40,69),(17,93,119))
            grain=rng.randrange(-3,4)
            d.point((x,y),tuple(int(u+(v-u)*t)+grain for u,v in zip(a,b)))
    for i in range(85):
        x,y=rng.randrange(28,226),rng.randrange(9,107)
        if sky.getpixel((x,y))[3]:star(d,x,y,2 if i%6==0 else 1,PEARL)
    for r,c in [(51,BLUE),(48,SEA),(46,"#91d8da"),(43,"#e8f9ce")]:
        d.ellipse((128-r,71-r,128+r,71+r),c)
    d=ImageDraw.Draw(mid)
    for x in range(15,238,6):
        y=111-int(20*abs(x-128)/128)-rng.randrange(8)
        d.polygon([(x,114),(x,y),(x+4,y-6),(x+7,y),(x+7,114)],SEA)
        d.rectangle((x+3,y+1,x+4,y+3),BRASS)
    for x,y,h in [(35,26,30),(48,19,49),(60,17,24),(76,12,20),(90,9,13),
                  (160,8,15),(175,10,19),(190,15,36),(206,20,50),(219,26,25)]:
        d.rectangle((x-7,y,x+7,y+h),DEEP)
        d.polygon([(x-10,y+h),(x,y+h+14),(x+10,y+h)],PLUM)
        d.line((x-10,y+h,x+10,y+h),BRASS,2)
        for v in range(y+6,y+h-2,7):
            for dx in (-4,2):d.rectangle((x+dx,v,x+dx+2,v+3),ROSE if rng.randrange(2) else PEARL)
        d.line((x,y+h+14,x,y+h+19),BRASS)
        star(d,x,y+h+20,2,PEARL)
    for i in range(125):
        x=rng.randrange(24,225);y=rng.randrange(113,129)
        d.line((x,y,x+rng.randrange(2,10),y),rng.choice((BLUE,POOL,FOAM)))
    d=ImageDraw.Draw(near)
    for mirror in (False,True):
        a=Image.new("RGBA",near.size);f=ImageDraw.Draw(a)
        f.polygon([(6,79),(37,101),(65,118),(122,136),(128,142),(82,141),(28,124)],DEEP)
        for x in range(13,88,6):
            y=92+x//2
            h=rng.randrange(12,40) if x<45 else rng.randrange(4,18)
            f.line([(x+int(3*sin(j*.23)),y-j) for j in range(h)],POOL if x%4==1 else SEA,4)
            for j in range(4,h,7):f.line((x,y-j,x+6,y-j-5),FOAM if x%4==1 else BLUE,2)
        for x in range(22,110,10):
            y=100+int(x*.34)
            star(f,x,y,3,BRASS)
        near.alpha_composite(a.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if mirror else a)
    return sky,mid,near

def inlay(im):
    # Identical edge rows, column phase and grout seam on every panel, including the crown.
    tile=Image.new("RGBA",(128,128),DEEP)
    d=ImageDraw.Draw(tile)
    for x in range(128):
        for y in (11,115):
            r=round(4*sin(pi*x/16))
            d.line((x,y+r-2,x,y+r+2),POOL)
            d.point((x,y+r-2),FOAM)
            d.point((x,y-r),BRASS)
        for y in (1,124):d.line((x,y,x,y+1),BRASS)
    for r,c in [(49,BRASS),(47,SEA),(45,DEEP),(42,SEA),(39,DEEP)]:
        d.ellipse((64-r,63-r,64+r,63+r),c)
    for x in (9,119):
        for y in range(27,105,14):star(d,x,y,3,PEARL if y%4==1 else POOL)
    tile.alpha_composite(im,(16,15))
    # Broken tesserae with a glint on one edge. Pigment remains readable at distance.
    for y in range(128):
        for x in range(128):
            r,g,b,a=tile.getpixel((x,y))
            u=x+2*((y//6)%2)
            f=.93+((u//7+11*(y//6))%5)*.031
            if (u%8==0 or y%6==0) and 17<y<109:f*=.69
            elif u%8==1 and y%6==1:f*=1.23
            tile.putpixel((x,y),tuple(min(255,int(v*f)) for v in (r,g,b))+(a,))
    return tile

def textures(block,stage):
    for i,im in enumerate(coast()):save_rgba(im,stage/f"tide_{i}.png")
    for k in KIN:
        im=spirit(k)
        save_rgba(im,stage/f"guide_{k}.png")
        save_rgba(inlay(im),block/f"inlay_{k}.png")
    crest=Image.new("RGBA",(96,96));d=ImageDraw.Draw(crest)
    d.polygon([(12,28),(33,42),(48,17),(64,42),(84,28),(71,64),(25,64)],BRASS)
    for x,y in [(12,28),(48,17),(84,28),(48,48)]:star(d,x,y,6,PEARL)
    for x in (33,63):star(d,x,52,4,PLUM)
    d.rectangle((26,68,70,70),FOAM)
    # Small enamel crown suspended in the centre of the procession.
    for x in (12,48,84):d.ellipse((x-3,25 if x!=48 else 14,x+3,31 if x!=48 else 20),ROSE)
    d.polygon([(48,40),(53,49),(48,58),(43,49)],SEA)
    star(d,48,49,3,PEARL)
    save_rgba(crest,stage/"tide_crest.png")
    save_rgba(inlay(crest),block/"inlay_crown.png")
    pool=Image.new("RGBA",(32,32),SEA)
    d=ImageDraw.Draw(pool)
    for r,c in [(14,FOAM),(13,POOL),(11,SEA),(8,BLUE),(7,DEEP)]:d.ellipse((16-r,16-r,16+r,16+r),c)
    star(d,16,16,5,PEARL)
    for x,y in [(6,13),(21,6),(23,22),(11,26)]:star(d,x,y,2,BRASS)
    save_rgba(pool,block/"tide_water.png")

def models():
    g,w,s="gilt","cream","ebony"
    p=disk(8,0,8,6,1,s)+disk(8,1,8,5.5,.6,g)+disk(8,1.6,8,4,3,w)
    p+=disk(8,4.6,8,5,.5,g)+disk(8,5.1,8,6,1.2,w)+disk(8,6.3,8,7,1.2,s)+disk(8,7.5,8,7,.5,g)
    p.append(box(2.8,8,2.8,13.2,8.1,13.2,{"*":g,"up":"rv_tide_water!"},glow=10))
    for x,z in [(8,1.7),(8,14.3),(1.7,8),(14.3,8)]:
        p+=[box(x-.55,7.9,z-.55,x+.55,8.6,z+.55,g),box(x-.34,8.6,z-.34,x+.34,9.3,z+.34,w,glow=8)]
    for x,h in [(4,10),(6,12),(8,14),(10,12),(12,10)]:
        p+=[box(x-.46,6.8,12,x+.46,h,13,g),box(x-.57,h,11.9,x+.57,h+1,13.1,w,glow=8)]
    yield "tide_basin",model(p,w,gui=1.07)
    for k in KIN:
        m=model([box(0,0,0,16,16,16,"rv_inlay_"+k+"!",cull=True)],w)
        m["textures"]["particle"]="jugcraft:block/reverie/inlay_"+k
        yield k+"_mosaic",m
    p=disk(8,0,8,6,1,s)+disk(8,1,8,5,.5,g)+disk(8,1.5,8,4,3,w)
    p+=disk(8,4.5,8,5,1,s)+disk(8,5.5,8,6,.7,g)+disk(8,6.2,8,5,1,"mc_prismarine")
    for x,z,h in [(3,8,12),(13,8,12),(8,3,9),(8,13,15),(5,5,10),(11,5,10),(5,11,14),(11,11,14)]:
        p.extend([box(x-.65,6,z-.65,x+.65,h-1,z+.65,g),
                  box(x-.52,h-1,z-.52,x+.52,h,z+.52,w,glow=13)])
    p+=disk(8,7.2,8,2.3,3.9,"mc_sea_lantern")
    p.append(box(6,1.6,3.88,10,4.5,4.5,{"*":g,"north":"rv_inlay_crown!"}))
    yield "tide_crown",model(p,g,gui=1.1)
