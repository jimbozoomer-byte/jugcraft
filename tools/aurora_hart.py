"""The mount of Blackpine Hall. Original model, star map coat, embroidered tack and gait."""
from asset_png import save_rgba
import math
from random import Random

from PIL import Image

ID="mount_aurora_hart"
SKIN="menagerie/mount/model/entity/aurora_hart"
CLIPS=["animation.mount."+v for v in ("idle","walk","sit")]
# Separate squares keep boundaries well away from neighbouring UVs at small mip levels.
COLORS={
    "night":(32,39,73), "flank":(32,39,73), "mane":(197,232,242), "ice":(230,253,249),
    "velvet":(119,23,53), "rug":(125,18,48), "boot":(34,22,44), "gold":(245,177,52),
    "bronze":(150,77,28), "hide":(79,44,49), "jade":(34,201,170), "mint":(135,255,212),
    "aqua":(45,141,175), "iris":(154,116,246), "ink":(15,17,31), "dusk":(59,67,119),
}


def species():
    return dict(source="aurora_hart",id=ID,name="Aurora Hart",shape="hart",movement="land",
                habitat="reward",mood="neutral",width=1.38,height=2.22,health=60,
                feed="minecraft:golden_carrot",mount=True,model=ID,
                variants=[dict(name="polar",texture=SKIN,babyTexture=SKIN,weight=1)],clips=CLIPS,armorTextures={})


def uv(mat):
    i=list(COLORS).index(mat)
    return 32*(i%4),32*(i//4)


def atlas():
    im=Image.new("RGBA",(128,128))
    r=Random(3410)
    for mat,rgb in COLORS.items():
        u,v=uv(mat)
        for y in range(32):
            for x in range(32):
                c=rgb
                delta=r.choice((-7,-3,0,0,0,2,5))
                if mat in ("night","mane","flank","dusk","hide"):
                    delta+=int(6*math.sin((x+y//3)*1.8)*math.cos(y*.57))
                if mat=="flank":
                    horizon=9+round(1.6*math.sin(x*.45))
                    if y>=horizon:c=COLORS["dusk"]
                    if y>=horizon+2:c=(51,106,141)
                    if y>=horizon+3:c=COLORS["aqua"]
                    if y<horizon-1 and r.random()<.055:c=COLORS[r.choice(("jade","mane","dusk"))]
                    if (x,y) in ((4,4),(14,6),(21,3)):c=COLORS["ice"]
                if mat=="rug":
                    # Diamond-star band, with a second gold piping line above the fringe.
                    if y in (1,9,12):c=COLORS["gold"]
                    d=abs(x%8-4)+abs(y-5)
                    if d==3:c=COLORS["bronze"]
                    if d in (0,2):c=COLORS["gold" if d else "mint"]
                if mat in ("gold","bronze"):delta+=9 if (x+y)%5==0 else -4
                im.putpixel((u+x,v+y),tuple(min(255,max(0,n+delta)) for n in c)+(255,))
    return im


class Model:
    def __init__(self):
        self.bones={}

    def joint(self,name,parent=None,pivot=(0,0,0)):
        node=dict(name=name,pivot=list(pivot))
        if parent:node["parent"]=parent
        self.bones[name]=node
        return name

    def box(self,bone,x,y,z,w,h,d,mat,rx=0,ry=0,rz=0):
        a,b=uv(mat)
        faces={}
        for side,s,t in (("north",w,h),("south",w,h),("east",d,h),("west",d,h),("up",w,d),("down",w,d)):
            s,t=max(1,round(s)),max(1,round(t))
            u,v=abs(round(x+z))%(33-s),abs(round(31-y))%(33-t)
            if mat in ("flank","rug"):u,v=0,0
            faces[side]=dict(uv=[a+u,b+v],uv_size=[s,t])
        part=dict(origin=[round(x-w/2,3),round(y-h/2,3),round(z-d/2,3)],size=[w,h,d],uv=faces)
        if rx or ry or rz:part.update(pivot=[x,y,z],rotation=[rx,ry,rz])
        self.bones[bone].setdefault("cubes",[]).append(part)

    def twig(self,bone,a,b,t,mat):
        # Short square steps share a face at the forks, even in the distant journal portrait.
        n=max(1,math.ceil(max(abs(p-q) for p,q in zip(a,b))/(t*.87)))
        for j in range(1,n+1):
            xyz=[round(p+(q-p)*j/n,2) for p,q in zip(a,b)]
            self.box(bone,*xyz,t,t,t,mat)


def geometry():
    m=Model()
    put=m.box
    m.joint("root")
    body=m.joint("body","root",(0,19,0))
    put(body,0,18.1,0,11,12,23,"flank")
    put(body,0,19,8.3,11.5,10.3,7.5,"night",-6)
    put(body,0,17.5,-8,11.6,12,8,"night")
    put(body,0,14.1,0,9,4,19,"dusk")
    tail=m.joint("tail",body,(0,22,11))
    put(tail,0,20.8,12.9,4,5,4,"mane",-24)
    put(tail,0,19.4,13.9,3,3,2.9,"ice",-24)
    put(body,0,22,-10.9,9.2,17,9,"mane",-23)
    put(body,0,19,-13.9,7,10,3,"ice",-18)
    put(body,0,15,-13,4,4,2,"mane",-18)
    put(body,0,25.9,-12.7,9.6,2.6,9.5,"velvet",-23)
    put(body,0,25,-12.35,9.7,.65,9.6,"gold",-23)
    put(body,0,21.4,-17.5,2.4,2.7,2.2,"gold")
    put(body,0,19.95,-17.5,1,1,1,"bronze")
    head=m.joint("head",body,(0,29,-14))
    put(head,0,31.4,-15.6,8.4,8.2,9,"night")
    put(head,0,29.9,-21,5.9,4.9,6,"dusk",6)
    put(head,0,28.4,-21.6,5.3,1.9,5.8,"mane",6)
    put(head,0,30.3,-24,4.9,2.8,1.55,"ink")
    put(head,0,34.3,-20.17,1,2,.4,"mint")
    saddle=m.joint("saddle",body)
    bridle=m.joint("bridle",head)
    bags=m.joint("chests",body)
    put(saddle,0,24.25,.7,12,1.1,14.4,"velvet")
    put(saddle,0,25.1,0,9.3,1.1,9.4,"hide")
    for z in (-4.7,4.7):
        put(saddle,0,26,z,9,2,1.6,"boot")
        put(saddle,0,27,z,9.1,.4,1.7,"gold")
    put(bridle,0,29.9,-22.4,6.15,5.2,1,"hide",6)
    for s,label in ((-1,"l"),(1,"r")):
        for z,name in ((-8,"front"),(8,"hind")):
            leg=m.joint(name+"_"+label,body,(s*3.7,16,z))
            x=s*3.7
            put(leg,x,13,z,3.7,8,4.1 if z<0 else 5.3,"night")
            put(leg,x,8,z,2.8,7,3,"dusk")
            put(leg,x,5,z,2.9,2,3.1,"mane")
            put(leg,x,3.8,z,3,.65,3.2,"gold")
            put(leg,x,2,z,3.1,3.3,3.3,"boot")
            put(leg,x,.9,z-.45,3.4,1.8,4,"ink")
        ear=m.joint("ear_"+label,head,(s*3.3,33,-14))
        put(ear,s*5.2,34,-13.7,4.7,2.7,2,"dusk",0,s*19,s*24)
        put(ear,s*5.4,34,-14.68,3,1.4,.4,"mane",0,s*19,s*24)
        put(head,s*4.17,32,-18.1,.32,2.2,2.2,"ink")
        put(head,s*4.36,32.2,-18.5,.12,1.2,1.25,"mint")
        put(head,s*3,32.1,-20.12,1.45,1.6,.23,"ink")
        put(head,s*3.23,32.3,-20.26,.7,.8,.12,"ice")
        put(head,s*2,34.3,-20.15,1,.75,.3,"gold")
        # Main beam sweeps back, a brow tine reaches forward, and the tips fork outwards.
        def branch(a,b,t,c):m.twig(head,(s*a[0],*a[1:]),(s*b[0],*b[1:]),t,c)
        branch((2.6,34,-15),(4,38,-15),1.85,"bronze")
        branch((4,38,-15),(7,40,-12),1.65,"aqua")
        branch((7,40,-12),(10,44,-9),1.5,"jade")
        branch((10,44,-9),(11,48,-10),1.25,"mint")
        branch((11,48,-10),(11,49.6,-10),1,"ice")
        branch((4,38,-15),(4.4,39,-19),1.25,"iris")
        branch((4.4,39,-19),(4.7,42,-20),1,"mint")
        branch((7,40,-12),(7.6,44,-14.5),1.25,"jade")
        branch((7.6,44,-14.5),(7.4,46,-15),1,"ice")
        branch((10,44,-9),(13,46,-8),1.1,"mint")
        branch((13,46,-8),(14,48,-8),.85,"ice")
        put(head,s*3.25,36.15,-15,2.1,.9,2.1,"gold")
        put(bridle,s*4.25,30,-17,.45,1,7,"hide",-9)
        put(bridle,s*4.45,30.3,-18,.4,1.35,1.4,"gold")
        put(saddle,s*5.8,19.4,.7,.8,12.5,14.4,"rug")
        for z in (-5,-2,1,4,7):put(saddle,s*5.8,12.6,z,.65,1.5,.8,"gold")
        put(bags,s*6.7,18.8,8,3.4,7,6.3,"hide")
        put(bags,s*6.8,21.8,8,3.6,1.5,6.6,"velvet")
        put(bags,s*8.46,19.5,8,.4,4.3,1,"boot")
        put(bags,s*8.7,19.5,8,.4,1.7,1.7,"gold")
    info=dict(identifier="geometry."+ID,texture_width=128,texture_height=128,visible_bounds_width=4,
              visible_bounds_height=5,visible_bounds_offset=[0,1.4,0])
    return {"format_version":"1.12.0","minecraft:geometry":[dict(description=info,bones=list(m.bones.values()))]}


def clips():
    def swing(a,phase=0,speed=360):
        return f"math.sin(query.anim_time * {speed} + {phase}) * {a}"
    idle={"head":{"rotation":[swing(2,0,54),swing(4,0,36),0]},
          "tail":{"rotation":[0,0,swing(9,0,90)]}}
    walk={"head":{"rotation":[swing(4,90,720),0,0]},
          "tail":{"rotation":[swing(8),0,swing(11)]},
          "body":{"position":[0,swing(.55,90,720),0]}}
    rest={"body":{"position":[0,-9,0]},"head":{"rotation":[9,-18,0]}}
    for s,label in ((-1,"l"),(1,"r")):
        idle["ear_"+label]={"rotation":[0,swing(10,90*s,126),0]}
        for end,sign in (("front",1),("hind",-1)):
            name=end+"_"+label
            walk[name]={"rotation":[swing(28,0 if s==sign else 180),0,0]}
            rest[name]={"rotation":[-71*sign,0,0]}
    return {"format_version":"1.8.0","animations":{
        key:dict(loop=True,animation_length=length,bones=bones)
        for key,bones,length in zip(CLIPS,(idle,walk,rest),(20,1,1))}}


def generate(write,assets,data,lang):
    lang["entity.jugcraft."+ID]="Aurora Hart"
    lang["message.jugcraft.hart.space"]="Use the bridle on open, solid ground with room for the hart."
    lang["message.jugcraft.hart.welcome"]="Your Aurora Hart is saddled. Ride with an empty hand. Open /pets to manage your mount."
    write(assets.parents[1]/"jugcraft/menagerie/hollow.json",{"species":[species()],"sounds":[]})
    write(assets/f"geckolib/models/entity/menagerie/{ID}.geo.json",geometry())
    write(assets/f"geckolib/animations/entity/menagerie/{ID}.animation.json",clips())
    path=assets/f"textures/{SKIN}.png"
    path.parent.mkdir(parents=True,exist_ok=True)
    save_rgba(atlas(), path)
