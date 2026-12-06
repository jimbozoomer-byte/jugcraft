"""Cloisonné from the clock beneath Meridian. Four pocket theatres and their architectural inlays."""
from math import atan2, hypot, sin, pi
from PIL import Image
from home_art import model
from blush_art import bar as b, disk

TILES={
    "bell_lace":"Vesper’s Bell Lace", "ember_glass":"Ember Glass",
    "mirror_knot":"Mirror Knot", "lagoon_glass":"Lagoon Glass",
    "royal_maze":"Royal Maze", "violet_glass":"Violet Glass",
    "open_eye":"The Open Eye", "eclipse_glass":"Eclipse Glass",
}
BOXES={"vesper_box":"Vesper’s Carillon", "looking_glass_box":"Inverted Duet",
       "unwound_box":"The King’s Pendulum", "thirteenth_box":"Thirteenth Hour Orrery"}
KEYS={"chord_"+n:"Resonator "+n.upper() for n in ("i","ii","iii")}
PALETTES=[
    ("310f28","791332","ce2948","fa6365","ffbc95"),
    ("071d45","16447a","087f99","27cfc0","abffff"),
    ("251346","51198d","8a3bd1","cf7cf7","ffd6ff"),
    ("452239","873e23","d97b2e","ffcb54","fffbba"),
]
INK="130f2a"
GOLD="c87e37"
EDGE="ffe69b"


def tile(name):
    index=list(TILES).index(name)//2
    colors=PALETTES[index]
    im=Image.new("RGBA",(16,16))
    for x in range(16):
        for y in range(16):
            a,b=abs(x-7.5),abs(y-7.5)
            u,v=x-7.5,y-7.5
            r=hypot(u,v)
            angle=atan2(v,u)
            highlight=EDGE if u+v<0 else GOLD
            d=int(a+b)
            c=colors[int((a+b*.5)//3)%3]
            if name.endswith("_glass"):
                # A continuous cut gem lattice. Its corners form a second star across tile boundaries.
                t=min(d,16-d)
                c=colors[min(4,max(0,4-t//2+(u+v<0)))]
                if t==6:c=colors[0]
                if t==7:c=highlight
                if a==b and t<6:c=colors[4]
                if t==8:c=INK
            elif name=="bell_lace":
                # A bell with an arched yoke hung between two curling vines.
                c=INK if d<9 else colors[1]
                if (a+y==11.5 and y<6) or (a==6.5 and 5<=y<10):c=highlight
                if (4<=y<=10 and a<min(y-2,3)) or (y==11 and a<5):c=colors[3 if u<0 else 2]
                if y==10 and a<3 or y==3 and a<1 or y==13 and a<1:c=highlight
                if y in (6,7,8) and u==-1.5:c=colors[4]
                if d==13:c=GOLD
            elif name=="mirror_knot":
                c=INK
                for k in (-3,3):
                    d2=abs(u-k)+b
                    if d2==5:c=highlight
                    if d2 in (3,4):c=colors[4 if (k<0)==(v<0) else 2]
                if d==2 or d==12:c=colors[3]
                if d==1:c=EDGE
            elif name=="royal_maze":
                m=int(max(a,b))
                c=INK if m%2 else colors[m//2+1]
                if m in (2,4,6) and int(min(a,b))==1 and (u*v<0)==(a>b):c=INK
                if m in (1,3,5) and int(min(a,b))==0 and (u*v<0)==(a>b):c=highlight
                if m==0 or a==b and m==6:c=EDGE
            else:
                c=colors[1] if abs(sin(angle*6))<.3 else INK
                if a+1.65*b<9:c=highlight
                if a+1.65*b<7.5:c=INK
                if r<3:c=colors[3]
                if a<1 and b<2:c=INK
                if x==6 and y==6:c="ffffff"
                if d==12:c=GOLD
            im.putpixel((x,y),tuple(bytes.fromhex(c))+(255,))
    return im


def meshes():
    gold,cream,ink="gilt","cream","ebony"
    for n,name in enumerate(KEYS,1):
        # Large numerals appear on the front and top so they read from above as well as the bridge.
        p=[b(8,0,8,14,1,12,gold),b(8,1,8,12,11,10,ink),b(8,12,8,14,1,12,gold),
           b(8,13,8,12,1,10,"walnut"),b(8,14,8,11,1,9,ink)]
        for side in (-1,1):
            p.append(b(8+side*5.5,1,2.8,1,11,.7,gold))
        for i in range(n):
            x=8+(i-(n-1)/2)*3
            p.extend([b(x,3,2.7,1.5,7,.6,cream,glow=13),b(x,15,8,1.5,.3,6,cream,glow=13)])
        yield name,model(p,"walnut",gui=1.03)
    for n,name in enumerate(BOXES):
        cloth=("wine","jade","jug_iris",ink)[n]
        gem=("rose","jug_lagoon","butter","jug_lagoon")[n]
        p=disk(8,0,8,6,1,ink)+disk(8,1,8,5.6,1,gold)+disk(8,2,8,5,1,cloth)
        p+=[b(8,1,2.3,3,1,.8,cream),b(8,3,8,1,3,1,gold)]
        if n<3:
            p.extend([b(8,4,8,5,1,3,cloth),b(8,5,8,2,3,2,gold),b(8,5,6.8,1,1,1,gem,glow=13),
                      b(8,7,8,7,1,4,cloth),b(8,8,8,6,4,4,cream),b(8,9,5.8,5,2,.5,ink),
                      b(8,8,5.3,.65,2,.5,gold),b(8,12,8,7,.6,4.5,gold)])
            for s in (-1,1):
                p.extend([b(8+s*1.4,9.5,5.4,.7,.8,.5,gem,glow=14),b(8+s*4,10,8,2,1,1,gold),
                          b(8+s*5.5,11,8,1,1,1,gold),b(8+s*3,5,8,.7,2,.8,cream)])
                if n==0:
                    p.extend([b(8+s*5,7,8,.4,4,.5,gold),b(8+s*5,6,8,1.6,1.6,1.6,gold),
                              b(8+s*5,5.8,8,2,.4,2,gem)])
            if n==0:
                p+=disk(8,12.6,8,3,1.5,cloth)+disk(8,14.1,8,1,1,gold)
            elif n==1:
                p.extend([b(8,12.6,8,5,2.6,3,cream),b(8,13,6.3,4,1.2,.5,ink)])
                for s in (-1,1):p.append(b(8+s,13.2,6,.6,.7,.4,gem,glow=14))
            else:
                for x in range(-3,4,2):
                    p.append(b(8+x,12.6,8,.8,3 if abs(x)==3 else 1.7,.8,gold))
                p.append(b(8,11,5.2,1,1,1,gem,glow=14))
        else:
            # A gimballed eye and its tilted procession of three tiny moons.
            p.extend([b(8,6,8,6,5,4,ink),b(8,7,5.8,6,3,.5,cream),b(8,7,5.4,3,3,.5,gem,glow=14),
                      b(8,7,5,1,3,.5,ink),b(8,3,8,1,3,1,gold),b(8,14,8,6,1,1,gold),b(8,15,8,1,1,1,"butter")])
            for s in (-1,1):
                p.extend([b(8+s*6,6,8,1,6,1,gold),b(8+s*4.5,12,8,2,2,1,gold),
                          b(8+s*4.5,5,8,2,1,1,gold),b(8+s*3,4,8,2,1,1,gold),
                          b(8+s*6,8+s*2,7,2,2,2,"rose" if s<0 else "jug_iris",glow=11)])
        mesh=model(p,"walnut",gui=1.06)
        for key,tex in (("jug_iris","violet_glass"),("jug_lagoon","lagoon_glass")):
            if key in mesh["textures"]: mesh["textures"][key]="jugcraft:block/meridian/"+tex
        yield name,mesh
