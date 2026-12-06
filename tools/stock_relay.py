"""The mill's two-limit switch. Enamel case, numbered moving needle and front pilot lamp."""
from math import sin,cos,pi
from PIL import Image,ImageDraw
from asset_png import save_rgba

INK="#101b24"
CASE="#285055"
LIP="#64a09b"
BRASS="#c78a42"
GLINT="#ffdd82"
PAPER="#ffedbf"
RUST="#873b20"
RED="#c63828"
DIRECTIONS=("north","east","south","west","up","down")


def dial(n):
    im=Image.new("RGBA",(64,64),INK)
    d=ImageDraw.Draw(im)
    for inset,col in enumerate((RUST,BRASS,GLINT,INK,INK,PAPER)):
        d.rounded_rectangle((inset,inset,63-inset,63-inset),radius=6,fill=col)
    def mark(i,r):
        a=pi*(1.12-i*1.24/15)
        return round(31.5+r*cos(a)),round(36-r*sin(a)*1.26)
    for i in range(16):
        color="#17606b" if i<=3 else RUST if i>=12 else INK
        d.line([mark(i,23),mark(i,18 if i%5==0 else 20)],fill=color,width=2)
    d.line([mark(0,14),mark(15,14)],fill="#c6b289")
    if n:
        d.line([(32,37),mark(n-1,20)],fill=INK,width=4)
        d.line([(31,36),mark(n-1,20)],fill=RED,width=2)
        d.ellipse((28,32,35,39),fill=BRASS,outline=INK,width=2)
    else:
        d.line((26,35,37,35),fill=INK,width=3)
    glyphs=("75557","26227","71747","71717","55711","74717","74757","71111","75757","75717")
    text=str(n-1) if n else "--"
    d.rectangle((19,43,44,56),fill=INK)
    for i,c in enumerate(text):
        x0=32-len(text)*4+i*8
        for y,row in enumerate(glyphs[int(c)] if c!="-" else "00700"):
            for x in range(3):
                if int(row)&(4>>x):
                    a,b=x0+2*x,45+2*y
                    d.rectangle((a,b,a+1,b+1),fill=GLINT)
    return im


def panel(name):
    col=dict(iron="#35424d",brass=BRASS,case=CASE,porcelain="#ede0c7",arrow=CASE,
             off="#49221c",on="#ffba33",vent=CASE)[name]
    im=Image.new("RGBA",(16,16),col)
    d=ImageDraw.Draw(im)
    def shifted(k):
        return tuple(max(0,min(255,int(col[i:i+2],16)+k)) for i in (1,3,5))
    for y in range(16):
        for x in range(16):
            k=((x//2*13+y*17)%9)-5
            if x==15 or y==15:k-=35
            elif x==0 or y==0:k+=35
            elif y in (2,13) and name in ("brass","iron"):k+=18
            d.point((x,y),shifted(k))
    if name=="arrow":
        d.polygon([(7,1),(14,9),(10,9),(10,13),(5,13),(5,9),(1,9)],fill=GLINT)
        d.rectangle((6,12,9,13),fill=BRASS)
    if name=="vent":
        for y in (4,7,10):
            d.rectangle((3,y,12,y+1),fill=INK)
            d.line((3,y+2,12,y+2),fill=LIP)
        for x in (1,14):
            for y in (1,14):d.point((x,y),GLINT)
    if name in ("off","on"):
        d.rectangle((2,2,13,13),fill="#ffef91" if name=="on" else "#662e22")
        d.rectangle((3,3,5,5),fill="#ffffff" if name=="on" else "#a85637")
    return im


def geometry():
    parts=[]
    def box(a,b,t,**over):
        faces={s:dict(texture="#"+over.get(s,t),uv=[0,0,16,16]) for s in DIRECTIONS}
        parts.append(dict(**{"from":a,"to":b},faces=faces))
    box([1,0,1],[15,1.5,15],"iron")
    box([1.25,1.5,1.25],[14.75,2,14.75],"brass")
    box([1.5,2,1.5],[14.5,3,14.5],"iron")
    box([2,3,2],[14,10,14],"case",west="vent",east="vent")
    box([1.75,10,1.75],[14.25,10.6,14.25],"brass")
    box([2,10.6,2],[14,11,14],"case")
    box([2.5,3.15,1.65],[13.5,9.85,2],"iron",north="dial")
    box([4,11,4],[12,11.6,12],"iron")
    box([4.3,11.6,4.3],[11.7,11.9,11.7],"brass",up="arrow")
    box([6,11,2.35],[10,11.6,4],"iron")
    box([6.3,11.6,2.55],[9.7,12.8,3.8],"pilot")
    box([6.15,12.8,2.4],[9.85,13.15,3.95],"brass")
    for x in (3.2,12.8):
        for a,b,w,t in [(11,11.5,.85,"iron"),(11.5,12,.55,"porcelain"),(12,12.45,.83,"porcelain"),
                        (12.45,12.9,.55,"porcelain"),(12.9,13.3,.83,"porcelain"),(13.3,14,.44,"brass")]:
            box([x-w,a,12.5-w],[x+w,b,12.5+w],t)
    for z in (2,13):
        box([6.55,.5,0 if z==2 else 15],[9.45,2.5,1 if z==2 else 16],"brass")
    box([3,4,14],[13,9,14.25],"vent")
    return parts


def generate(write,assets,data):
    name="stock_relay"
    path="jugcraft:block/stock_relay/"
    root=assets/"textures/block/stock_relay"
    root.mkdir(parents=True,exist_ok=True)
    palette="iron brass case porcelain arrow vent off on".split()
    for k in palette:save_rgba(panel(k),root/(k+".png"))
    for n in range(17):save_rgba(dial(n),root/f"dial_{n}.png")
    models=assets/"models/block/stock_relay"
    tex={k:path+k for k in palette}
    tex.update(dial=path+"dial_0",pilot="#off",particle="#case")
    write(models/"case.json",dict(parent="minecraft:block/block",textures=tex,elements=geometry()))
    variants={}
    for n in range(17):
        for on in (False,True):
            key=str(n)+("_on" if on else "_off")
            write(models/(key+".json"),dict(parent=path+"case",textures=dict(
                dial=path+f"dial_{n}",pilot=path+("on" if on else "off"))))
            for i,face in enumerate(DIRECTIONS[:4]):
                variants[f"facing={face},lit={str(on).lower()},reading={n}"]=dict(model=path+key,y=i*90)
    write(assets/f"blockstates/{name}.json",dict(variants=variants))
    write(assets/f"items/{name}.json",dict(model=dict(type="minecraft:model",model=path+"6_on")))
