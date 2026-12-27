"""Keeper of the eclipse. Original Jugcraft art. OpenAI Codex (GPT-6)."""
from math import hypot, sin, cos, pi, atan2
from PIL import Image, ImageDraw
from lunar_residents import Atlas, bitmap, P, portrait, hat, stamp
from lunar_districts import cube
from lunaryan import A,D,read,save,tag,tile,store,bevel,glyph,loot,box,model,TONES
from chime_doors import door_assets

N,G,R,I,B=[P[k] for k in ("night","gold","red","ivory","indigo")]
CLEAR=(0,0,0,0)
def ring(d,f,w,h):
    d.rectangle((0,0,w-1,h-1),CLEAR)
    if f not in ("front","back"):return
    for x in range(w):
        for y in range(h):
            a=x+.5-w/2;b=y+.5-h/2
            r=hypot(a,b);theta=atan2(a,-b)
            t=int(48*(theta/pi+1))
            if 16<r<20 or (20<=r<21 and t%4==0):
                v=1 if r<17 or 18.6<r<19.4 else (4+(t%4==0)-(b>3))
                d.point((x,y),G[v])
    for i,k in enumerate(("star","crescent","tide")):
        x=round(20.5+18*sin(i*2*pi/3));y=round(20.5-18*cos(i*2*pi/3))
        col=P[TONES[k]]
        d.polygon([(x-2,y),(x,y-2),(x+2,y),(x,y+2)],N[0])
        d.rectangle((x-1,y-1,x+1,y+1),col[3]);d.point((x,y-1),col[6])

def cloth(d,f,w,h):
    if f in ("top","bottom"):return
    for x in range(w):
        u=min(x,w-1-x)
        for y in range(h):
            fold=(u*2+y//12)%11
            v=[1,1,2,2,2,3,3,2,1,1,0][fold]
            d.point((x,y),P["coal"][min(4,v+int((x//2+y//4*7)%13==0))])
        for j,col in [(1,G[2]),(3,R[2]),(4,R[3]),(5,R[1]),(7,G[4])]:
            d.point((x,h-j-u%5//3),col)
        if u%6==1:
            d.point((x,h-10),G[4]);d.point((x,h-11),I[5])
        if f=="front" and u>=w//2-4 and w>=18:
            d.line((x,0,x,h-1),[G[3],R[1],R[2],R[3]][u-w//2+4])
            if u==w//2-1:
                for y in range(2,h,7):d.point((x,y),G[5])

def mantle(d,f,w,h):
    if f in ("top","bottom"):return
    for x in range(w):
        u=min(x,w-1-x)
        j=min(h-3,u//2+1)
        d.line((x,j,x,h-1),N[1])
        d.point((x,j),G[4+(x%5==0)])
        d.point((x,j+1),G[1])
        if j>2:d.point((x,j-2),R[4])
        if u%4==1:d.point((x,j+2),I[4])

def duster(d,f,w,h):
    cloth(d,f,w,h)
    if f not in ("front","back"):return
    for x in range(w):
        u=min(x,w-1-x)
        y=4+u//2
        d.line((x,0,x,y),P["wine"][3])
        d.point((x,y),G[4])
        if u%4==2:d.point((x,y+2),I[5])
        d.line((x,17,x,20),P["hide"][1])
        d.point((x,17),P["hide"][4])
    if f=="front":
        stamp(d,"555555 412214 423324 333333",G,7,17)
        for y in (10,13,16):d.point((10,y),G[5])

def skin():
    a=Atlas(512)
    a.bone("robe").part((-10,-18,-6),(20,22,12),"coal",duster)
    a.part((-12,4,1),(24,17,6),"coal",cloth)
    for x in (-10,1):
        a.part((x,4,-5),(9,12,8),"jean")
        a.part((x,14,-5),(9,10,8),"hide",level=2)
        a.part((x,20,-7),(9,4,2),"hide")
        a.part((x,15,-5.5),(9,2,1),"brass",level=2)
    a.part((-14,-20,-8),(28,9,16),"red",mantle,2)
    a.part((-8,-21,-9),(16,4,2),"clay",level=4)
    a.part((-3,-17,-9),(6,4,2),"clay",level=3)
    a.part((-1,-14,-9.5),(2,2,1),"gold")
    a.part((-5,-22,-5),(10,3,10),"clay")
    a.bone("halo",pos=(0,-30,13)).part((-21,-21,0),(42,42,1),"gold",ring)
    a.bone("face",pos=(0,-31,0)).part((-9,-8,-8),(18,18,15),"chalk",portrait("keeper"))
    hat(a,"keeper","face",(0,-7.8,0),scale=1.5)
    for i in (-1,1):
        a.bone("left" if i>0 else "right",pos=(i*15,-15,0),rot=(-26,0,-i*8))
        a.part((-4,-3,-4),(8,18,8),"coal",cloth)
        a.part((-5,-5,-5),(10,8,10),"red",mantle,2)
        a.part((-4,15,-4),(8,2,8),"gold")
        a.part((-3,17,-3),(6,6,5),"chalk")
        a.part((-i*3-1,17,-4),(2,4,2),"chalk")
    a.bone("insignia",pos=(0,-6,-12),rot=(0,0,45))
    a.part((-3,-3,-2),(6,6,4),"gold")
    a.part((-2,-2,-2.5),(4,4,5),"red",level=3)
    a.finish("lunaryan_keeper")

def door():
    im=Image.new("RGBA",(16,32),N[0]);d=ImageDraw.Draw(im)
    for x in range(16):
        for y in range(32):
            v=min(x,15-x)
            col=B[[2,1,3,2,2,1,2,1][v]+int((x*3+y//4)%8==0)]
            if y in (1,30) or v==1:col=G[2+int((x+y)%5<2)]
            if v in (4,7) and 16<y<27-v//3:col=R[2]
            if v==4 and y==26:col=G[6]
            radius=hypot(x-7.5,y-9)
            if radius<6.3:col=G[4+(y<8)] if radius>5 else R[2]
            if hypot(x-7.5,y-8)<4.9:col=N[0]
            d.point((x,y),col)
    for y in [3,9,15,24,28]:d.line((7,y,8,y),G[5])
    for y in (4,26):d.rectangle((0,y,2,y+1),outline=G[2])
    d.rectangle((12,16,14,21),N[0]);d.rectangle((12,17,13,20),G[4]);d.point((12,17),G[6])
    door_assets("eclipse_vault_door",im)
    for kind in ("item","block"):tag("minecraft/tags/"+kind+"/doors",["eclipse_vault_door"])

def effigy():
    key="gatekeeper_effigy"
    for suffix,side in [("","front"),("_stone","left")]:
        im=Image.new("RGBA",(16,16))
        portrait("keeper")(ImageDraw.Draw(im),side,16,16)
        store(key+suffix,im)
    # Carved black felt, a red band and a brass pin on the front.
    cap=key+"_hat"
    im=Image.new("RGBA",(16,16),P["coal"][2])
    d=ImageDraw.Draw(im)
    for x in range(16):
        d.line((x,0,x,15),P["coal"][2+(x//3)%2])
    d.line((0,0,15,0),P["coal"][4])
    d.line((4,2,11,2),R[3])
    stamp(d,"55 32",G,7,1)
    d.line((4,12,11,12),R[3])
    store(cap,im)
    stone=key+"_stone"
    model(key,[box([2,0,2],[14,2,14],"choir_ashlar"),
        box([3,2,3],[13,3,13],"gold"),box([4,3,4],[12,4,12],cap),
        box([4,4,4],[12,12,12],stone,sides={"north":key},
            full=("north","south","east","west"),glow=5),
        box([1,12,2],[15,13,14],cap),box([0,13,3],[2,14,13],cap),
        box([14,13,3],[16,14,13],cap),box([4,13,4],[12,16,12],cap)],stone)


def resources():
    lang=A/"lang/en_us.json";strings=read(lang)
    strings.update({"district.jugcraft."+k:v for k,v in dict(
        need_stamps="The Keeper waits for all three inspection stamps upstairs.",
        pad_missing="Restore the three marked floor stones before trying again.",
        walk="Follow five signs. Step onto each marked floor as it lights up. Take your time.",
        race="Stand on the named floor when the bar runs out. Sneak and talk to me for an untimed walk.",
        round="%s / 5   •   %s   /   %s",pad_0="West · blue",pad_1="Center · gold",pad_2="East · violet",
        miss="The shadow passed. Talk to the Keeper to try again, or sneak to walk without a timer.",
        effigy="First passage here! Place the Keeper and touch the effigy to hear a note.",
        passed="Five signs witnessed. Take these vault doors and luminous floor tiles home."
    ).items()})
    strings["entity.jugcraft.lunaryan_keeper"]="Keeper of the Eclipse"
    strings["block.jugcraft.eclipse_vault_door"]="Eclipse Vault Door"
    door()
    names={}
    for k in ("tide","star","crescent"):
        key=k+"_trial_tile";names[key]=k.title()+" Trial Tile"
        im,d=tile(key,"night",1);p=P[TONES[k]]
        bevel(d,0,0,15,15,TONES[k],3)
        d.rectangle((1,1,14,14),outline=p[2])
        for x,y in [(1,1),(14,14),(1,14),(14,1)]:d.point((x,y),G[5])
        glyph(d,k);store(key,im);cube(key)
    key="gatekeeper_effigy";names[key]="Keeper of the Eclipse Effigy"
    effigy()
    for name,title in names.items():
        ref="jugcraft:block/"+name
        variants={"":dict(model=ref)}
        if name==key:variants={"facing="+f:dict(model=ref,y=i*90) for i,f in enumerate(("north","east","south","west"))}
        save(A/"blockstates"/(name+".json"),dict(variants=variants))
        save(A/"items"/(name+".json"),dict(model=dict(type="minecraft:model",model=ref)))
        loot(name)
        strings["block.jugcraft."+name]=title
    tag("minecraft/tags/block/mineable/pickaxe",[*names,"eclipse_vault_door"])
    save(lang,dict(sorted(strings.items())))

if __name__=="__main__":
    skin()
    resources()
