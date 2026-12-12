"""Original Wayfarer flight hardware, cabin upholstery, suit and mission artwork.
Sixteenths of a block, y up, nose facing -z. OpenAI Codex (GPT-6).
"""
import math
from functools import lru_cache
from PIL import Image, ImageDraw
from festival_mesh import Mesh, rgb, mix
from wayfarer import A

RAMPS = {
    "ivory":"fff6d6 e9e2cb c0c2bd 858e99 525e74",
    "red":"ffbb65 f5753d dc4932 9a2c30 591f31",
    "ink":"526079 34445d 202e47 152037 0c1326",
    "steel":"e8edf0 a6b7c4 728597 435674 26324b",
    "gold":"fff1ac f5bd55 d48236 9b4826 52283a",
    "foil":"fff3a7 ffc550 e89432 b05b23 753827",
    "teal":"97fff3 55d6d3 289faf 15618a 173353",
    "leather":"ffd087 d98c52 b7633f 763738 452439",
    "tire":"555c70 343946 252735 161929 0b101a",
    "dust":"dad7df b6b4c2 9797aa 787b93 5b6079",
    "rock":"83899e 63687b 494e63 35384e 242438",
    "ice":"f9ffff b8faf7 72c5ee 6687da 434b9a",
}
P={k:list(map(rgb,v.split())) for k,v in RAMPS.items()}
FONT={
 'E':['111','100','110','100','111'],
 'W':["101","101","111","111","101"], '1':["010","110","010","010","111"],
 '0':["111","101","101","101","111"], '-':["000","000","111","000","000"],
 'A':["010","101","111","101","101"], 'Y':["101","101","010","010","010"],
 'F':["111","100","110","100","100"], 'R':["110","101","110","101","101"],
}


def mark(text,x,y):
    return 0<=y<5 and 0<=x<len(text)*4 and x%4<3 and FONT[text[x//4]][y][x%4]=='1'


def grain(x,y):
    return ((x*1836311903 ^ y*2971215073 ^ (x+y)*4711) * 2654435761 >> 15) & 255


def plate(name,x,y,w,h):
    pal=P[name]
    edge=min(x,y,w-1-x,h-1-y)
    if name=="foil":
        # Overlapping triangular foil folds and interrupted bright creases.
        a,b=x%8,y%7
        n=grain(x//8,y//7)
        t=(a if n&1 else 7-a)-b
        return pal[0 if t==0 else 3 if t==-1 else (1 if t>0 else 2)+(n%3==0)]
    if edge==0 and min(w,h)>2:
        return pal[0 if y==0 or x==0 else 3]
    if w>=9 and h>=8 and min(x,w-x-1)==2 and min(y,h-y-1)==2:return pal[3]
    if min(w,h)>10 and edge==1:return pal[2]
    if max(w,h)>23 and (x+2)%19==0 and 2<y<h-3:return pal[2 if (x+y)%3 else 3]
    n=grain(x//3,y//2)
    if y>=h-3 and h>8:return pal[2]
    return pal[1] if n>32 else mix(pal[1],pal[2],.32)


def insignia(x,y):
    # A crescent crossing a winged star, painted into the metal.
    if abs(x)+abs(y)*2<=3 or (abs(y)<1 and abs(x)<8):return P['gold'][0]
    if 25<=x*x+y*y<=53 and (x+2)**2+(y-2)**2>38:return P['ivory'][0]
    if x*x+y*y<=72:return P['ink'][2]
    if x*x+y*y<=86:return P['gold'][1]


@lru_cache(None)
def skin(name,detail=""):
    def paint(face,x,y,w,h):
        col=plate(name,x,y,w,h)
        if face in ("top","bottom"):
            if detail=="console" and face=="top":return controls(x,y,w,h)
            return mix(col,P[name][0 if face=="top" else 4],.16 if face=="top" else .32)
        if detail=="badge" and w>=20 and h>=20:
            return insignia(x-w//2,y-h//2) or col
        if detail=="callsign" and w>=37 and h>=8:
            if mark("WAYFARER",x-(w-31)//2,y-(h-5)//2):return P['ink'][3]
            if 1<y<h-2 and (2<x<5 or w-6<x<w-3):return P['red'][2]
        if detail=="danger" and 0<y<h-1:return P['gold'][1] if (x+y)%7<4 else P['ink'][2]
        if detail=="vent" and 1<x<w-2 and 1<y<h-2:return P['ink'][1 if y%3==0 else 4]
        if detail=="number" and mark("W-01",x-(w-15)//2,y-(h-5)//2):return P['ivory'][0]
        if detail=="seat":
            e=min(x,y,w-x-1,h-y-1)
            if e==1:return P['gold'][1] if (x+y)%3 else P['leather'][2]
            if e>1 and (x+y)%8==0:return P['leather'][2]
            if e>1 and (x-y)%8==0:return P['leather'][0] if (x+y)%8==1 else P['leather'][2]
            if e>1:return P['leather'][1]
        if detail=="tank" and h>9:
            if y in (3,h-4):return P['steel'][1]
            if y in (4,h-3):return P['ink'][1]
            if h//2-2<=y<=h//2+2:return P['red'][1 if x<3 else 2]
        if detail=="console":return controls(x,y,w,h)
        if detail=="ladder" and h>=12 and 2<x<w-3:return P['steel'][2] if y%4<2 else P['ink'][3]
        return col
    return paint


def controls(x,y,w,h):
    if x<1 or y<1 or x>=w-1 or y>=h-1:return P['steel'][3]
    if w>9 and 2<=x<w-4 and 1<y<h-2:
        if x==w//2-1 and y==h//2:return P['gold'][0]
        if y==h//2 or (x+y*2)%13==0:return P['teal'][1]
        return P['teal'][4]
    if x%3==0 and y%2==0:return P[('red','teal','gold')[x//3%3]][0]
    return P['ink'][4]


def glass(face,x,y,w,h):
    if min(x,y,w-x-1,h-y-1)==0:return (92,171,199,100)
    if (x+y)%28 in (0,1,4):return (191,247,255,46)
    return (86,177,226,17)


def ship():
    mesh=Mesh({},1024)
    def part(name,origin=(0,0,0),turns=(0,0,0)):
        x,y,z=origin
        mesh.part(name,(x,-y,z),turns)
    def box(mat,x,y,z,w,h,d,detail=""):
        size=[math.ceil(n) for n in (w,h,d)]
        extra=[(n-s)/2 for n,s in zip((w,h,d),size)]
        mesh.add(skin(mat,detail) if isinstance(mat,str) else mat,x+extra[0],-y-h+extra[1],z+extra[2],*size)
        mesh.current[-1]['inflate']=extra
    def center(mat,x,y,z,w,h,d,detail=""):
        box(mat,x-w/2,y,z-d/2,w,h,d,detail)
    part('hull')
    # Bell, heat shield and insulated descent stage. The instrument bay narrows above the visor.
    for mat,y,w,h in [('tire',3,15,3),('steel',6,13,3),('ink',9,11,4),('gold',12,16,2),
                      ('ink',14,35,3),('foil',17,38,8),('steel',25,43,2),
                      ('ivory',27,44,11),('red',38,45,3),('ink',41,43,2)]:
        if y<27:
            center(mat,0,y,0,w,h,w)
            continue
        # A hollow pressure shell leaves knee and camera room on both sides.
        for s in (-1,1):
            center(mat,0,y,s*(w/2-1),w,h,2,'callsign' if y==27 and s<0 else '')
            center(mat,s*(w/2-1),y,0,2,h,w-4)
    for s in (-1,1):
        center('ink',s*19,17,0,3,8,15,'vent')
        center('steel',0,17,s*19,14,7,2,'vent')
        # External propellant cylinders with painted bands and recessed ends.
        for z in (-10,10):
            center('ink',s*25,17,z,6,19,8)
            center('ivory',s*25,19,z,8,15,9,'tank')
            center('steel',s*25,34,z,5,2,6)
            center('gold',s*25,36,z,2,2,2)
        center('red',s*22,29,0,2,9,11,'vent')
        for z in (-20,20):
            center('ink',s*20,43,z,3,17,3)
        center('ink',s*21,43,2,2,17,2)
        center('ivory',s*20,42,20,4,19,4)
    # Rear airlock with a striped threshold, a hatch wheel and boarding rungs.
    center('ivory',0,41,20,38,19,3)
    center('ink',0,29,22,20,30,2)
    center('steel',0,30,23,17,27,1)
    center('red',0,31,24,15,24,1)
    center('ink',0,45,24.6,10,8,1)
    center('teal',0,46,25.2,8,6,.45)
    center('steel',0,37,25,8,2,2)
    center('gold',0,34,25.2,2,8,2)
    center('ink',0,26,24,21,2,5,'danger')
    for s in (-1,1):center('steel',s*7,3,25,1.5,23,1.5)
    for y in range(4,26,4):center('steel',0,y,25,13,1,1.5)
    # Broad forward glass. A center mullion leaves both seated sight lines clear.
    center('ink',0,43,-21,1.5,17,1.5)
    center('ink',0,60,0,44,2,44)
    center('ivory',0,62,0,42,4,42)
    center('ivory',0,66,0,36,5,36)
    center('red',0,71,0,31,4,31)
    center('ivory',0,75,0,25,4,25)
    center('steel',0,79,0,16,2,16)
    center('ink',0,81,0,12,2,12)
    center('gold',0,83,0,7,1,7)
    center('ink',0,63,-21.45,21,8,1,'number')
    for s in (-1,1):
        center('steel',s*15,66,9,4,4,4)
        center('ink',s*15,70,9,1,15 if s<0 else 10,1)
    # Lateral mission roundels sit on raised service panels.
    for s in (-1,1):
        center('ivory',s*20.6,42,11,2,18,18)
        center('ivory',s*22.2,41,11,1.4,20,20,'badge')
    part('cabin')
    for s in (-1,1):
        x=s*9.25
        center('steel',x,27,5,10,2,8)
        center('ink',x,29,5,14,2,12)
        center('leather',x,30,5,13,2,11,'seat')
        center('ink',x,30,11,14,14,2)
        center('leather',x,31,9.6,13,11,1.6,'seat')
        center('leather',x,42,10,9,4,3,'seat')
        center('ink',x,27,-15,17,11,7)
        center('steel',x,38,-15,16,1,6,'console')
        center('ink',x,37,-11,2,3,2)
        center('steel',x,39,-11,7,1,1)
        for dx in (-3,3):center('tire',x+dx,38,-11,1,3,1)
    center('ink',0,27,0,4,10,15,'console')
    part('windows')
    center(glass,0,43,-20.8,38,17,.25)
    for s in (-1,1):center(glass,s*20.8,43,-8, .25,17,23)
    part('lamps')
    for s in (-1,1):
        center('ice',s*16,38,-22.55,6,2,1)
        center('red',s*16,38,22.55,6,2,1)
        center('gold',s*15,85 if s<0 else 80,9,2,2,2)
        center('teal',s*9.25,39,-15,12,.25,5,'console')
    part('flame')
    center('ice',0,-5,0,10,9,10)
    center('teal',0,-10,0,6,5,6)
    center('ice',0,-14,0,3,4,3)
    # Four landing feet, paired exposed pistons and diagonal shock struts.
    for i,(sx,sz) in enumerate([(-1,-1),(1,-1),(-1,1),(1,1)]):
        x,z=sx*26,sz*26
        part('foot'+str(i))
        center('ink',x,0,z,10,2,10)
        center('gold',x,2,z,8,2,8)
        center('steel',x,4,z,4,4,4)
        center('ink',x,8,z,5,2,5)
        center('red',sx*19,18,sz*19,7,6,7)
        part('strut'+str(i),(x,8,z),(-sz*.43,0,sx*-.43))
        center('steel',0,0,0,3,15,3)
        center('gold',0,5,0,4,10,4)
        center('ink',0,13,0,5,2,5)
    mesh.save("wayfarer_lander")

def save(im,path):
    dest=A/"textures"/(path+".png")
    dest.parent.mkdir(parents=True,exist_ok=True)
    im.save(dest)


def rock(x,y,dust):
    # Repeat across tile boundaries. Scarps cast cool shadows under their lower lips.
    cols=P['dust' if dust else 'rock']
    n=grain((x//2)%8,(y//2)%8)
    c=mix(cols[1],cols[2],.12+(n%6)*.085)
    if grain(x,y)<34:c=mix(c,cols[3],.2)
    if dust:
        for u,v,r in ((4,5,3),(13,11,2),(0,12,1),(11,2,1),(7,14,1)):
            dx=(x-u+8)%16-8
            dy=(y-v+8)%16-8
            a=dx*dx+dy*dy*1.6
            if a<=r*r:return mix(c,cols[3 if dy<=0 else 2],.65)
            if a<=(r+1)**2:return mix(c,cols[0 if dy<0 else 2],.56)
    else:
        for u,v in ((1,4),(9,2),(12,9),(6,12),(0,14)):
            dx,dy=(x-u+8)%16-8,(y-v+8)%16-8
            if -2<=dx<=2 and dy==dx//2:return cols[3]
            if -2<=dx<=1 and dy==dx//2-1:return cols[1 if dx else 0]
    return c


def blocks():
    from wayfarer import BLOCKS
    def pixel(k,x,y):
        u,v=min(x,15-x),min(y,15-y)
        edge=min(u,v)
        if k.startswith('lunar'):return rock(x,y,k=="lunar_regolith")
        if k=="orbital_glass":
            if edge==0:return P['steel'][2 if min(u,v)==0 and max(u,v)>1 else 1]
            if x+y in (6,9,23) and 2<=edge<=4:return P['ice'][1]
            return (0,0,0,0)
        if k=="orbital_hull":
            if edge==0:return P['steel'][3 if y==15 or x==15 else 2]
            if edge==1:return P['ivory'][0 if x==1 or y==1 else 2]
            if u==v==2:return P['steel'][3]
            if (x in (6,7,8,9) and y==13):return P['teal'][2]
            if x in (4,11) and y in (1,14):return P['steel'][2]
            return mix(P['ivory'][1],P['steel'][1],.1+grain(x//4,y//3)%4*.035)
        if k=="orbital_rib":
            if u<4:return P['steel'][[3,0,1,2][u] if y%8 else 3]
            if u==4:return P['ink'][3]
            return P['ink'][1 if y%4==0 else 2]
        if k=="orbital_rib_top":
            if edge<3:return P['steel'][[3,1,2][edge]]
            return P['ink'][3 if edge==3 or abs(u-v)>0 else 1]
        if k.startswith("orbital_strip"):
            if k.endswith("_top"):x,y=y,x;u,v=v,u
            if v<4:return P['steel'][[3,2,1,3][v]]
            if u in (0,1):return P['ink'][u+1]
            if v==4 or u==2:return P['teal'][1]
            return P['ice'][0 if v>5 else 1]
        if k=="launch_plating_top":
            if edge==0:return P['ink'][3]
            if edge<=2:return P['gold'][1] if (x+y)%6<3 else P['ink'][2]
            if max(u,v)==5 and edge==5:return P['gold'][0]
            if (u==7 and v in (3,4,5)) or (v==7 and u in (3,4,5)):return P['ivory'][0]
            return plate('steel',x,y,16,16)
        if v<3:return P['steel'][[3,1,2][v]]
        if v==3:return P['ink'][3]
        if u==1:return P['steel'][1]
        if v in (6,7):return P['gold'][1] if (x+y)%6<3 else P['ink'][3]
        return P['ink'][2]
    for k in list(BLOCKS)+['orbital_strip_light_top','launch_plating_top','orbital_rib_top']:
        im=Image.new('RGBA',(16,16))
        for y in range(16):
            for x in range(16):im.putpixel((x,y),pixel(k,x,y))
        if k=="lunar_selenite":
            dr=ImageDraw.Draw(im)
            for x,y,r in [(4,9,4),(7,10,7),(10,11,4),(13,4,2),(2,13,2),(10,2,1)]:
                for j in range(r):
                    dr.line((x-1,y-j,x+1,y-j),P['ice'][2])
                    dr.point((x-1,y-j),P['ice'][1])
                    dr.point((x+1,y-j),P['ice'][4])
                dr.point((x,y-r),P['ice'][0])
                dr.point((x,y-r+1),P['ice'][0])
        save(im,'block/'+k)


# Small item silhouettes get their own highlight clusters so they read in a hotbar.
def berth_card():
    im=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(im)
    d.rectangle((0,3,15,12),P["ink"][4])
    d.rectangle((1,4,14,11),P["ivory"][1])
    d.rectangle((2,5,9,10),P["ink"][1])
    d.line((3,9,5,7,7,7,8,6),P["teal"][1])
    d.point((3,6),P["ivory"][0])
    d.rectangle((7,5,8,6),P["gold"][1])
    d.rectangle((11,5,13,6),P["red"][2])
    d.line((11,8,13,8),P["steel"][3])
    d.line((11,10,12,10),P["steel"][3])
    save(im,"item/wayfarer_berth_card")


def icons():
    berth_card()
    colors=dict(zip("xdoiwasrgcblhtm",[
        P['ink'][4],P['ink'][2],P['steel'][2],P['steel'][1],P['ivory'][0],P['ivory'][1],
        P['ivory'][2],P['red'][2],P['gold'][1],P['teal'][1],P['teal'][3],P['ice'][0],
        P['gold'][2],P['red'][1],P['leather'][4]]))
    def icon(name,rows):
        rows=rows.split()
        assert len(rows)<=16 and max(map(len,rows))<=16,name
        im=Image.new('RGBA',(16,16))
        for y,row in enumerate(rows):
            for x,char in enumerate(row):
                if char!='.':im.putpixel((x,y),colors[char])
        save(im,'item/'+name)
    icon("wayfarer_lander","""
        ....x..gg..x
        ....x.dood.x .....xwrrwx ....xwwaaasx
        ....xlcbdbbx ...gxlbddddxg ...oxwwwassxo
        ...rxtrrrrrxr ...oxgghghhxo ....xdoxxodx
        ...o..xhhx..o ..i...xggx...i .xox..xllx..xox
        .xgx...cc...xgx .......cl ........c""")
    icon("eva_helmet","""
        .....xxxxxx ...xxwwwwaaxx ..xwwwaaaaaasx ..xwaooooooosx
        .xoxxlccbddxxox .xrxlcbddddbxtx .xrxcbddddddxrx .xoxbdddddbbxox
        .xoxdbdddgbbxox ..xoxgbbbghxox ..xwaoxxxxossx ...xwattrrasx
        ....xsoooosx .....xxxxxx
    """)
    icon("eva_life_pack","""
        ....xx....xx ...xwoxxxxwox ..xwawaaaawssx .xiwxsddddxssox
        .xrwxslccoxssox .xtwxsooooxsrox .xiwxsrrrtxsrox .xiwxwaaasxssox
        .xiwxwgcgsxssox .xrwxsddddxsrox .xroxsooooxsrox .xooxwaaasxsoox
        ..xx.xsoosx.xx .....xxxxxx
    """)
    icon("eva_trousers","""
        ...xxxxxxxxxx ...xosoggsoox ...xwaaaaaasx ...xwsoooossx
        ...xwaasssasx ..xowasxxwasox ..xowasxxwasox ..xrttx..xrtrox
        ...xrsx..xrsx ...xwax..xwax ...xwsx..xwsx ...xosx..xosx
        ...xoox..xoox ...xxxx..xxxx
    """)
    icon("eva_boots","""
        . ..... . ...xxxx..xxxx ...xwax..xwax ...xttx..xttx
        ...xrsx..xrsx ...xwsx..xwsx ...xosx..xosx ..xwasx.xwasx
        .xwwwsxxwwwsx .xooosxxooosx .xxxxxxxxxxxx
    """)
    for name,bands in [('eva_air_cylinder','oo'),('eva_full_cylinder','cc'),('orbital_fuel','tr')]:
        main='g' if name=='orbital_fuel' else 'w'
        low='h' if main=='g' else 'a'
        icon(name,("""
            ......xxxx .....xgxxgx ......xoox .....xMMLsx
            ....xMMMLsox ....xoioooox ....xMMLLLox ....xMLddLox
            ....xMLBCLox ....xMLBCLox ....xMLddLox ....xMMLLLox
            ....xoioooox ....xsooooox .....xxxxxx
        """).replace('M',main).replace('L',low).replace('B',bands[0]).replace('C',bands[1]))

def suits():
    from reindeer_art import painted_box
    def textile(face,x,y,w,h):
        if face=='bottom':return P['ink'][2]
        if face=='top':return P['ivory'][0 if x<2 else 1]
        return P['ivory'][2 if x==w-1 or y in (h-1,h-3) else 0 if x==0 else 1]
    def helmet(f,x,y,w,h):
        if f=='front' and 1<=y<=5:
            if y in (1,5) and x in (0,7):return P['steel'][2]
            if y in (1,5) or x in (0,7):return P['ink'][4]
            if (x,y) in ((2,2),(1,3),(5,4)):return P['ice'][0]
            if y==4:return P['gold'][2 if x<5 else 1]
            if x+y<6:return P['teal'][2]
            return P['ink'][2]
        if f in ('left','right','back') and 2<=y<=3:return P['red'][2]
        if f in ('left','right') and 2<=x<=5 and 3<=y<=6:
            return P['steel'][3 if x in (2,5) or y in (3,6) else 1]
        if y==7:return P['ink'][1]
        return textile(f,x,y,w,h)
    def jacket(f,x,y,w,h):
        if f in ('top','bottom'):return textile(f,x,y,w,h)
        if y==0 or y in (9,10):return P['ink'][2] if x not in (3,4) else P['gold'][1]
        if f=='back' and 1<=x<=6 and 1<=y<=8:
            if x in (1,6):return P['steel'][2]
            if y==3:return P['red'][2]
            if y>=6:return P['ink'][y%2+1]
            return P['ivory'][0]
        if f=='front':
            if 2<=x<=5 and 2<=y<=5:
                if y==3 and x in (3,4):return P['teal'][1]
                if y==5 and x==4:return P['red'][1]
                return P['ink'][2]
            if x in (1,6):return P['steel'][2]
        return textile(f,x,y,w,h)
    def sleeve(f,x,y,w,h):
        if f not in ('top','bottom'):
            if y in (2,3,8):return P['red'][1 if y==2 else 2]
            if y==9:return P['ink'][2]
            if y>9:return P['steel'][2 if x>1 else 1]
        return textile(f,x,y,w,h)
    def leg(f,x,y,w,h):
        if f=='bottom':return P['ink'][3]
        if y in (3,4,8):return P['red'][1 if y==3 else 2]
        if y in (6,7) and f=='front':return P['steel'][1 if x==1 else 2]
        if y>9:return P['ink'][1 if y==10 else 3]
        return textile(f,x,y,w,h)
    for leggings in (False,True):
        im=Image.new('RGBA',(64,32))
        if not leggings:
            painted_box(im,(0,0),(8,8,8),helmet)
            painted_box(im,(40,16),(4,12,4),sleeve)
        painted_box(im,(16,16),(8,12,4),jacket)
        painted_box(im,(0,16),(4,12,4),leg)
        save(im,'entity/equipment/'+('humanoid_leggings' if leggings else 'humanoid')+'/eva')


def chart():
    # Four hand-composed navigation cards. Keep the right side quiet for live route labels.
    im=Image.new('RGB',(108,132),'#101c30')
    dr=ImageDraw.Draw(im)
    for i in range(4):
        off=i*33
        for y in range(33):
            for x in range(108):
                n=grain(x+43*i,y)
                col=mix(P['ink'][2],P['ink'][4],min(1,x/73))
                if n<5 and x<48:col=P['steel'][1 if n<2 else 3]
                cx,cy,r=[(14,20,15),(12,61,39),(14,21,15),(15,19,15)][i]
                u,v=(x-cx)/r,(y-cy)/r
                if u*u+v*v<=1:
                    z=math.sqrt(max(0,1-u*u-v*v))
                    light=-.46*u-.65*v+.47*z
                    if i==3:
                        # Two pale caps and a broken diagonal chasm cut through the ochre plains.
                        belt=v+.19*math.sin(4*u)+.09*math.sin(10*u)+.04*(n%4)
                        col=rgb("eb9752" if belt<-.28 or belt>.51 else "cb5931")
                        if -.82<u<.69 and abs(v-.17*u-.05*math.sin(12*u))<.06+.06*z:
                            col=rgb("682e32")
                        if abs(v)>.83+.03*(n%3):col=rgb("ffdeae")
                    elif i==2:
                        col=rock(x%16,y%16,True)
                        for a,b,d in [(9,14,3),(21,19,4),(13,27,5),(21,10,1)]:
                            dist=math.hypot(x-a,y-b)
                            if dist<d:col=P['dust'][3 if y<=b else 2]
                            elif dist<d+1:col=P['dust'][0 if y<=b else 3]
                    else:
                        land=math.sin(6*u+2*v)+.7*math.cos(6*v-3*u)+.35*math.sin(13*v+9*u)+n*.001
                        col=rgb('63bd85' if land>.52 else '157ab1')
                        if math.sin(19*v+u*4+1.3*math.sin(u*4))+.4*math.sin(x/3)+n*.001>1.04:col=rgb('c4eef2')
                        if z<.34:col=P['ice'][1]
                    col=mix(P['ink'][3],col,max(.16,min(1,round((light+.4)*4)/4)))
                im.putpixel((x,y+off),col)
        if i==1:
            dr.line((2,off+24,35,off+5),P['steel'][2])
            for x,y in [(4,16),(21,6)]:
                dr.rectangle((x,y+off,x+9,y+5+off),P['ice'][2],P['ice'][1])
                for j in (2,5,8):dr.line((x+j,y+1+off,x+j,y+4+off),P['teal'][4])
            dr.polygon([(13,off+11),(16,off+9),(22,off+17),(19,off+19)],P['ivory'][0])
            dr.rectangle((15,off+13,19,off+15),P['gold'][1])
        if i==2:dr.ellipse((32,off+5,36,off+9),P['teal'][2])
        if i==3:
            dr.rectangle((32,off+7,35,off+9),rgb("d5a47a"))
            dr.point((39,off+15),rgb("fbe5b1"))
    save(im,'gui/wayfarer_chart')


if __name__=="__main__":
    chart()
    ship()
    blocks()
    icons()
    suits()
