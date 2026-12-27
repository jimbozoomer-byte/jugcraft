"""Relief crew of the Seven Sails. Original art by OpenAI Codex (GPT-6).
Shared skeleton at 32 texels per block. Each role has a fitted hairpiece, coat
and expression. Sewn stars, braiding, hem tucks and cuffs are on the cloth.
"""
from lunar_residents import Atlas, P
from wayfarer import A, save
from PIL import ImageDraw

CREW=("pilot","medic","gardener")
P.update({k:["#"+c for c in ramp.split()] for k,ramp in {
    "ivory":"574660 766881 968da1 b6b3bf d9dad9 f4f1df fffde9",
    "marine":"11142e 152448 203962 27538a 337da5 4db6cc a4f6ef",
    "sun":"553241 895044 b77448 dc9d50 f6c768 ffe38b fff6ca",
    "gilt":"6f4052 985e48 c18b4f e7b762 f6d681 ffeca6 fff4cd",
    "flax":"655376 958197 b39ca1 d6c4b4 f0dfbf fff1cf fff8e1",
    "honey":"533146 93583f c08149 d99d57 edbf6b ffde8b ffe8a9",
    "rose":"714051 9e585a c98171 e79e84 f8b794 ffcfa8 ffe2bd",
    "dew":"102439 133753 185167 1a7381 349999 77c9ba b9fbdd",
    "violet":"241c4b 393265 4b508c 5a6faf 739aca 95cae2 c3f5fa",
}.items()})
G=P["sun"]
W=P["ivory"]
S=P["rose"]
eyes=("#18162c","#593744","#206181","#54b9c6","#edffff")


def star(d,x,y,thread=G,span=2):
    d.line((x-span+1,y,x+span-1,y),thread[4])
    d.line((x,y-span,x,y+span),thread[5])
    d.point((x,y),thread[6])


def crew(role):
    job=CREW[role]
    hair=("gilt","flax","honey")[role]
    mantle=("marine","violet","dew")[role]
    H=P[hair]
    B=P[mantle]
    def satin(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            k=(x+1)%6
            d.line((x,0,x,h-1),B[(2,3,4,4,3,3)[k]])
            for y in range(1,h,8):
                if k==4:d.line((x,y,x,y+2),B[4])
        d.line((0,h-2,w-1,h-2),G[4])
        d.line((0,h-1,w-1,h-1),B[1])
        if w>7:
            for x in range(2,w-1,6):star(d,x,h-5,G,1)

    def lock(d,f,w,h):
        # Strands group and split at the brushed highlight, with a darker sweep under the ear.
        for y in range(h):
            for x in range(w):
                a=(x+y//6)%7
                t=(2,3,4,4,3,5,3)[a]
                if (y+x//4)%9 in (2,3) and a!=0:t+=1
                if y>=h-2 and f not in ("top","bottom"):t-=1
                d.point((x,y),H[t])

    def face(d,f,w,h):
        lock(d,f,w,h)
        if f!="front":
            if f in ("right","left"):
                x=0 if f=="left" else w-5
                d.rectangle((x,8,x+4,13),S[3])
                d.rectangle((x+1,9,x+3,10),S[5])
                star(d,x+2,13)
            return
        fringe=([9,7,7,6,5,5,4,4,3,3,4,4,4,5,5,6,7,10],
                [7,6,5,5,4,4,4,5,5,4,4,4,4,4,4,5,6,7],
                [10,8,7,6,6,5,5,4,4,4,5,6,6,7,7,8,8,9])[role]
        for x,k in enumerate(fringe):
            d.line((x,k,x,h-1),S[5 if 2<=x<16 else 4])
            d.point((x,k),S[3])
            if x not in (0,17):d.point((x,k-1),H[2])
        d.line((1,16,16,16),S[4])
        d.line((0,17,17,17),S[3])
        for side in range(2):
            def rect(x,y,u,v,c):
                if side:x,u=17-u,17-x
                d.rectangle((x,y,u,v),c)
            rect(3,7,6,7,H[1])
            rect(2,8,3,8,H[2])
            rect(3,9,6,11,eyes[4])
            rect(3,9,6,9,eyes[1])
            rect(4,9,5,11,eyes[2])
            rect(4,9,5,10,eyes[0])
            rect(4,11,5,11,eyes[3])
            rect(4+side,9,4+side,9,eyes[4])
            rect(1,12,4,12,S[3 if role==0 else 4])
            if role!=2:rect(2,9,2,10,eyes[0])
            else:
                rect(1,14,2,16,H[2]);rect(0,12,1,14,H[2])
                rect(2,15,4,17,H[3]);rect(0,16,6,17,H[2])
                rect(5,14,8,14,H[3])
        d.line((8,12,9,12),S[4])
        d.line((7,14+(role==2),10,14+(role==2)),S[1])
        d.point((11,13+(role==2)),S[2])
        if role==1:
            d.line((0,4,w-1,4),B[2]);d.line((0,3,w-1,3),G[4])
            star(d,8,3)
        if role==2:d.line((6,17,10,17),H[3])

    def tunic(d,f,w,h):
        if f in ("top","bottom"):return
        d.rectangle((0,0,w-1,h-1),W[4])
        for x in range(w):
            k=min(x,w-1-x)
            d.line((x,1,x,h-1),W[3+(k>0)+(k>=3)])
            d.line((x,0,x,min(3+k,h-1)),B[2+k%3])
            if k>=2:d.point((x,3+k),G[4])
            if k in (2,3):d.line((x,10,x,h-1),W[4])
        d.rectangle((0,h-6,w-1,h-2),B[1])
        d.line((0,h-5,w-1,h-5),B[3])
        d.line((0,h-2,w-1,h-2),G[3])
        if f=="front":
            for y in (12,15):d.point((7,y),G[3])
            d.rectangle((5,h-6,10,h-2),G[2]);d.rectangle((6,h-6,9,h-3),G[5])
            d.rectangle((7,h-5,8,h-4),B[4])
            # Seven points in a small shield.
            for x,y in ((4,3),(6,4),(9,3),(11,5),(8,7),(6,6),(10,7)):d.point((x,y),G[6])
            star(d,8,8)

    def sleeve(d,f,w,h):
        if f in ("top","bottom"):return
        if h>10:
            d.rectangle((0,0,w-1,5),B[3])
            d.line((0,5,w-1,5),B[1]);d.line((0,4,w-1,4),G[4])
            if role==1:
                d.line((1,2,5,2),W[6]);d.line((3,0,3,4),W[6])
            else:star(d,3,2,G,1)
        else:
            d.rectangle((0,h-5,w-1,h-1),B[2])
            d.line((0,h-2,w-1,h-2),G[4])
            d.line((0,h-5,w-1,h-5),G[3])
            d.point((2,h-4),G[6])

    def gaiter(d,f,w,h):
        if f in ("top","bottom"):return
        d.line((0,0,w-1,0),G[3])
        d.line((0,h-2,w-1,h-2),B[1])
        d.line((0,h-1,w-1,h-1),B[0])
        if f=="front":
            for i in range(3):
                d.line((i,1+i,w-1-i,1+i),B[4])
            star(d,3,3)

    def braid(d,f,w,h):
        for y in range(h):
            for x in range(w):
                d.point((x,y),H[(2,3,4,5,5,3)[(x+(y if (y//3)%2 else -y))%6]])
        if h>6:
            d.rectangle((0,h-5,w-1,h-3),B[2])
            d.line((0,h-4,w-1,h-4),G[6])

    a=Atlas(256)
    a.bone("coat",pos=(0,13,0))
    a.part((-8,-22,-5),(16,23,10),"ivory",tunic)
    a.part((-4,-24,-3),(8,2,6),"rose",level=4)
    a.bone("head","coat",(0,-24,0))
    a.part((-9,-18,-8),(18,18,16),"rose",face)
    a.part((-9,-19,-8),(18,1,16),hair,lock)
    a.part((-9,-17,8),(18,15,2),hair,lock)
    # Each silhouette has its own visible hair bones. Map every variant in the
    # same order so the renderer can share a baked rig between visitors.
    a.bone("sweep","head",(-1,-17,-8),rot=(0,0,-10))
    a.part((-8,-1,-1),(17,4,2),hair,lock)
    a.bone("queue","head",(-7,-6,7),rot=(15,0,6))
    a.part((-2,0,-1),(4,19,4),hair,braid)
    a.bone("halo","head")
    a.part((-10,-14,-7),(20,2,15),"sun",satin)
    for side in (-1,1):
        a.part((8 if side==1 else -10,-12,-5),(2,15,10),hair,lock)
    a.bone("beard","head")
    a.part((-6,-2,-8.6),(12,4,5),hair,lock,2)
    a.part((-4,2,-8),(8,1,4),hair,lock,2)
    a.bone("mantle","coat",(0,-21,5),rot=(9,0,0))
    a.part((-9,0,0),(18,34,2),mantle,satin)
    for i,direction in enumerate((-1,1)):
        a.bone(f"leg{i}",pos=(direction*4,13,0))
        a.part((-3.85,0,-4),(8,21,8),"ivory",level=4)
        a.part((-3.85,21,-4),(8,14,8),mantle,gaiter,2)
        a.part((-3.85,31,-6),(8,4,2),mantle,gaiter,2)
        a.bone(f"skirt{i}","coat",(direction*4,1,0),rot=(-3,0,2*-direction))
        a.part((-4,0,-5),(8,10,10),mantle,satin)
        a.bone(f"arm{i}","coat",(direction*11.5,-20,0))
        a.part((-3,-2,-3),(6,13,7),"ivory",sleeve,5)
        a.bone(f"fore{i}",f"arm{i}",(0,11,0))
        a.part((-3,0,-3),(6,10,7),"ivory",sleeve,4)
        a.bone(f"hand{i}",f"fore{i}",(0,10,0))
        a.part((-2.5,0,-2),(5,6,4),"rose",level=5)
        a.part((-3.5 if direction==1 else 2.5,1,-2),(1,3,3),"rose",level=4)
    if role==0:save(A/"wildlife_models/pleiadian.json",dict(textureSize=[a.n,a.n],parts=a.parts))
    a.im.save(A/f"textures/entity/pleiadian_{job}.png")


if __name__=="__main__":
    for role in range(3):crew(role)
