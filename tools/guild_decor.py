"""The three five-metre rose windows, guild counters and canvas. OpenAI Codex (GPT-6)."""
import math, random
from PIL import Image, ImageDraw
from lunar_districts import A, J, M, CITIES, P, cube, store, tile, box, model, read, save, tag, loot
from lunaryan import recipe, discovery

STONE=dict(guild_filleting="Gilt Lunar Border",moon_chalk="Honed Moon Chalk",tide_slate="Tide Slate")
DESK=dict(chart_keepers_desk_set="Chart Keeper's Desk Set",porters_cylinder_rack="Porter's Cylinder Display")

def tracery(key,mat):
    # Leaded windows. Lay out one large piece of glass before dividing it among blocks.
    p=P[mat];g=P["gold"];n=P["night"];b=P["blue"];w=P["ivory"]
    im=Image.new("RGB",(80,80),n[0]);d=ImageDraw.Draw(im)
    for x in range(80):
        for y in range(80):
            u=x-39.5;v=y-39.5;rad=math.hypot(u,v)
            a=math.atan2(v,u)+math.pi
            sector=int(16*a/math.pi)
            if rad>39:
                c=n[3] if min(x,y,79-x,79-y)>0 else g[2]
                if abs(u)+abs(v)>67:c=g[3] if int(abs(u)+abs(v)) in (68,69,73) else n[1]
            elif rad>37:c=g[5 if y<40 else 3]
            elif rad>35 or 28<rad<30:c=n[0]
            elif rad>30:
                c=p[3+sector%3] if sector%2==0 else b[2+sector%3]
                if (a*16/math.pi)%1<.18:c=n[0]
                if 32<rad<33.5 and sector%2==1:c=g[5]
            elif rad>27:c=g[4]
            else:
                c=(b if mat!="red" else p)[1+int(a*6/math.pi)%3]
                if abs((a*6/math.pi)%1-.5)<.05:c=n[0]
            d.point((x,y),c)
    for x,y in [(6,6),(73,6),(6,73),(73,73),(40,7),(40,72),(7,40),(72,40)]:
        d.polygon([(x,y-4),(x+3,y),(x,y+4),(x-3,y)],g[5],n[0]);d.point((x,y),w[6])
    def shape(coords,c,width=1):
        d.polygon(coords,c,n[0],width=width)
    def star(x,y):
        d.line((x-1,y,x+1,y),w[5]);d.line((x,y-2,x,y+2),g[5]);d.point((x,y),w[6])
    if mat=="ice":
        for x,y in [(24,29),(57,32),(22,44),(59,45),(46,19),(31,22)]:star(x,y)
        d.ellipse((36,19,43,27),g[5],n[0],width=2)
        d.ellipse((35,47,44,56),g[4],n[0],width=2)
        shape([(22,50),(28,43),(30,31),(35,25),(44,25),(49,31),(51,43),(57,50)],g[4],2)
        shape([(29,43),(33,31),(37,27),(34,43)],g[6])
        shape([(46,29),(49,43),(43,43)],g[2])
        d.line((27,45,52,45),n[0],2);d.line((28,47,51,47),g[6])
        for y in (57,61):
            d.line([(x,y+int(1.6*math.cos(x*.55))) for x in range(y-32,112-y)],p[4],2)
    elif mat=="gold":
        d.ellipse((34,17,45,28),w[6],g[3])
        for x,y in [(25,29),(54,26),(20,39),(58,43)]:star(x,y)
        shape([(17,50),(33,44),(60,52),(51,62),(33,64),(24,59)],P["herb"][3])
        shape([(23,56),(44,46),(61,49),(52,59),(41,65),(31,63)],P["herb"][4])
        d.line((40,27,40,59),n[0],4);d.line((40,28,40,58),g[5])
        for i in range(3):
            for s in (-1,1):
                y=51-i*7
                shape([(40,y),(40+5*s,y-8),(40+12*s,y-11),(40+9*s,y-3)],g[5-i%2])
        shape([(40,37),(35,29),(40,21),(45,29)],g[5])
    else:
        for x,y in [(24,30),(57,31),(40,17),(20,42),(59,46)]:star(x,y)
        for r,c in [(17,n[0]),(16,g[4]),(14,p[4]),(12,n[0]),(10,n[1])]:
            d.ellipse((40-r,36-r,40+r,36+r),c)
        shape([(26,36),(39,30),(54,36),(39,42)],p[5],2)
        d.rectangle((38,32,41,40),n[0])
        for x,y in [(31,56),(46,56),(39,49)]:
            shape([(x-7,61),(x,y),(x+7,61)],p[3])
            d.line((x,y+2,x,60),g[4])
        d.line((34,63,45,63),g[5])
    # Flecks sit inside the coloured panes, away from their black lead outlines.
    rng=random.Random(key)
    for _ in range(620):
        x,y=rng.randrange(80),rng.randrange(80);color=im.getpixel((x,y))
        if max(color)<65:continue
        delta=rng.choice([-16,12]);d.point((x,y),tuple(min(255,max(0,v+delta)) for v in color))
    variants={}
    for i in range(25):
        x=i%5*16;y=i//5*16
        name=key+"_"+str(i)
        store(name,im.crop((x,y,x+16,y+16)));cube(name)
        variants["panel="+str(i)]=dict(model=J+"block/"+name)
    publish(key,variants,key+"_12")

def publish(key,variants,icon):
    save(A/"blockstates"/(key+".json"),dict(variants=variants))
    save(A/"items"/(key+".json"),dict(model=dict(type=M+"model",model=J+"block/"+icon)))
    loot(key)

def oriented(key,parts,particle):
    model(key,parts,particle)
    publish(key,{"facing="+direction:dict(model=J+"block/"+key,y=i*90)
                 for i,direction in enumerate(("north","east","south","west"))},key)

def shade(key,mat):
    p=P[mat];g=P["gold"]
    im=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            stripe=min(x,15-x)
            hue=P["ivory"] if stripe<4 else p
            tone=(3,4,5,4,2,3,4,4)[stripe]
            if y<3:tone-=1
            if (x*17+y*7)%31<2:tone+=1
            im.putpixel((x,y),tuple(bytes.fromhex(hue[tone][1:])))
    store(key,im)
    d=ImageDraw.Draw(im)
    for x in range(16):
        y=13-abs(x-7)//3
        d.line((x,y,x,15),p[2])
        d.point((x,y),g[5]);d.point((x,y+1),g[3])
        if x%4==1:d.point((x,y-2),p[0])
    fringe=key+"_fringe";store(fringe,im)
    sail=box((0,10,0),(16,12,16),key)
    sail["rotation"]=dict(origin=[8,11,8],axis="x",angle=-22.5,rescale=True)
    parts=[sail,box((0,7,0),(16,9,2),key)]
    for x,y,u in [(0,3,3),(3,2,6),(6,1,10),(10,2,13),(13,3,16)]:
        flap=box((x,y,0),(u,7,1),fringe)
        flap["faces"]["north"]["uv"]=[16-u,9,16-x,16]
        flap["faces"]["south"]["uv"]=[x,9,u,16]
        parts.append(flap)
    oriented(key,parts,key)

def masonry():
    for key,mat,tone in [("moon_chalk","ivory",4),("tide_slate","night",3),("guild_filleting","night",2)]:
        im=Image.new("RGB",(16,16),P[mat][tone]);d=ImageDraw.Draw(im)
        ramp=P[mat];g=P["gold"];rng=random.Random(key)
        for _ in range(24):
            x=rng.randrange(16);y=rng.randrange(16)
            d.line((x,y,x+2,y),ramp[tone+rng.choice([-1,0,1])])
        d.line((0,15,0,0,15,0),ramp[tone+1])
        d.line((15,0,15,15,0,15),ramp[tone-1])
        if key=="guild_filleting":
            for y,c in [(1,g[2]),(2,g[4]),(3,g[1]),(12,g[1]),(13,g[3]),(14,g[2])]:
                d.line((0,y,15,y),c)
            d.polygon([(5,7),(7,5),(10,7),(7,10)],g[3],g[2]);d.point((7,7),g[5])
        store(key,im);cube(key);publish(key,{"":dict(model=J+"block/"+key)},key)

def props():
    im,d=tile("map","ivory",4);n=P["night"];g=P["gold"];b=P["blue"]
    d.rectangle((1,1,14,14),b[1],g[3]);d.ellipse((4,3,11,12),outline=b[4])
    d.line((3,4,12,9,7,12,4,8),g[4])
    for x,y in [(3,4),(12,9),(7,12),(4,8),(7,4),(12,6)]:d.point((x,y),g[6])
    store("guild_sky_chart",im)
    parts=[box((1,0,1),(15,1,15),"oak",top="guild_sky_chart"),
           box((1,1,1),(15,2,3),"ivory"),box((1,1,13),(15,2,15),"ivory"),
           box((9,1,8),(14,2,13),"gold"),box((10,2,9),(13,5,12),"night"),
           box((11,5,10),(12,7,11),"ice",glow=10)]
    oriented("chart_keepers_desk_set",parts,"guild_sky_chart")
    im,d=tile("flask","blue",2)
    for x in range(16):
        d.line((x,0,x,15),b[[1,2,4,3,2,1][x%6]])
    for y,c in [(5,g[4]),(6,g[2]),(9,n[1]),(12,n[1]),(13,g[3])]:d.line((0,y,15,y),c)
    store("guild_tanks",im)
    parts=[box((1,0,3),(15,2,13),"oak"),box((1,2,11),(15,8,13),"oak")]
    for x in (2,9):
        tank=box((x,2,5),(x+5,10,10),"guild_tanks",top="night")
        for f in ("north","east","south","west"):tank["faces"][f]["uv"]=[0,5,5,14]
        parts.extend([tank,box((x+1,10,6),(x+4,11,9),"gold"),box((x+2,11,7),(x+3,12,8),"ice")])
    oriented("porters_cylinder_rack",parts,"guild_tanks")

def generate():
    masonry();props()
    glass={};canvas={}
    for k,(title,mat) in CITIES.items():
        window=k+"_rose_glass";awning=k+"_awning"
        glass[window]=title+" Rose Window Tile"
        canvas[awning]=title+" Scalloped Awning"
        tracery(window,mat);shade(awning,mat)
    tag("minecraft/tags/block/mineable/pickaxe",list(STONE|glass))
    tag("minecraft/tags/block/mineable/axe",list(DESK|canvas))
    path=A/"lang/en_us.json";strings=read(path)
    strings.update({"block.jugcraft."+k:v for k,v in (STONE|DESK|glass|canvas).items()})
    save(path,dict(sorted(strings.items())))
    recipe("moon_chalk",["II","II"],dict(I="lunaryan_ivory"),4)
    recipe("tide_slate",["III"],dict(I="choir_ashlar"),3)
    recipe("guild_filleting",["SS","II"],dict(S="tide_slate",I="choir_inlay"),4)
    for source,target in [("lunaryan_ivory","moon_chalk"),("choir_ashlar","tide_slate"),("tide_slate","guild_filleting")]:
        discovery(source,target)

if __name__=="__main__":generate()
