"""Individual town models. The left corner keeps the original player UVs and work clothes."""
import json
import random
from PIL import Image,ImageDraw
from market_neighbors import ROOT,profiles
from town_skins import SKINS,SKIN_TONES,faces

ASSETS=ROOT/"assets/jugcraft"
OUT=ASSETS/"textures/entity/market_neighbors"
COLORS=dict(coal="322739",wheat="e3b862",rust="983e28",umber="58362c",oak="805031",copper="b84d2d",
            silver="a99d98",snow="e5d9ce",ginger="cf6b32",blue="47648d",red="b43939",teal="278782",
            honey="e6a23a",violet="875990",jade="458861",wine="942f48",pine="386152",plum="884076",
            rose="dd6a87",brass="efba58",cream="ffedc9",belt="5f3928",iron="586178",ink="211e29",
            steel="9caab5",leaf="519242",flame="ffde72",porcelain="fffaf1")

def rgb(key):
    if isinstance(key,tuple):return key
    return tuple(bytes.fromhex(COLORS[key]))

def shade(c,k):
    return tuple(max(0,min(255,round(v*k))) for v in rgb(c))

def mix(a,b,f):
    return tuple(round(x*(1-f)+y*f) for x,y in zip(rgb(a),rgb(b)))


class Portrait:
    def __init__(self,p):
        self.p=p
        self.h=rgb(p["dye"])
        self.c=rgb(p["color"])
        self.skin=random.Random(SKINS[p["skin"]][0]).choice(SKIN_TONES)
        self.im=Image.new("RGBA",(128,128))
        with Image.open(ASSETS/("textures/entity/townsfolk/"+p["skin"]+".png")) as original:
            self.im.paste(original,(0,0))
        self.draw=ImageDraw.Draw(self.im)
        self.boxes=[]
        self.u,self.v,self.row=65,1,0
        self.uv={}
        self.head()
        self.hat()
        self.tailor()
        self.extra()

    def box(self,part,x,y,z,w,h,d,mat):
        # x,z centered. y is the top edge in Minecraft model coordinates.
        # Each face receives a small top highlight and a darker lower edge.
        mat=rgb(mat)
        W,H,D=[max(1,round(n)) for n in (w,h,d)]
        key=(W,H,D,mat)
        if key not in self.uv:
            width=2*(W+D)
            if self.u+width>=128:
                self.u=65
                self.v+=self.row+1
                self.row=0
            if self.v+H+D>=128:raise ValueError((self.p["name"],key))
            u,v=self.u,self.v
            self.u+=width+1
            self.row=max(self.row,H+D)
            self.uv[key]=(u,v)
            for dx,dy,a,b,t in [(D,0,W,D,1.10),(D+W,0,W,D,.78),(0,D,D,H,.93),
                               (D,D,W,H,1),(D+W,D,D,H,.96),(2*D+W,D,W,H,1)]:
                for j in range(b):
                    for i in range(a):
                        k=t*(1.08 if j==0 else .84 if j==b-1 else 1)
                        if mat==self.h and (2*i+j//3)%5==1:k*=.82
                        self.im.putpixel((u+dx+i,v+dy+j),shade(mat,k))
        u,v=self.uv[key]
        self.boxes.append([part,u,v,round(x-w/2,3),y,round(z-d/2,3),w,h,d])

    def head(self):
        h,c,skin=self.h,self.c,self.skin
        style=self.p["hair"]
        for x,y,w,t in faces("hat").values():self.draw.rectangle((x,y,x+w-1,y+t-1),fill=(0,0,0,0))
        for side,(x,y,w,t) in faces("head").items():
            for i in range(w):
                for j in range(t):
                    hair=side=="top" or (side=="back" and j<(7 if style in ("bob","plaits","tail") else 6))
                    if side in ("left","right"):hair=j<4 or j==4 and 2<=i<=5
                    if side=="front":hair=j==0 or j==1 and i in (0,1,6,7) or i in (0,7) and j<4
                    col=shade(h,.84 if (i+j//4)%3==1 else 1) if hair else shade(skin,.96 if j==7 else 1)
                    self.im.putpixel((x+i,y+j),col)
        eye=rgb(("teal","oak","blue","pine","umber")[self.p["slot"]%5])
        def dot(x,y,m):self.im.putpixel((8+x,8+y),rgb(m))
        for x in (1,6):dot(x,4,"porcelain")
        for x in (2,5):dot(x,4,shade(eye,.8))
        for x in (1,2,5,6):dot(x,3,mix(h,"ink",.34))
        for x in (0,7):dot(x,5,mix(skin,"rose",.34))
        dot(3,5,shade(skin,.88))
        for x in (3,4):dot(x,6,mix("wine",skin,.45))
        b=lambda *args:self.box("head",*args)
        if style!="tonsure":
            b(0,-8.5,0,8.65,1.7,8.65,h)
            if style in ("wave","bob","tail","part"):
                flip=1 if self.p["slot"]%2 else -1
                for i in range(3):
                    b(flip*(-2.7+i*1.9),-7.82,-4.22-i*.04,2.1,2.65-i*.65,.83,shade(h,.94+i*.05))
            elif style=="curl":
                for i in range(4):b(i*2-3,-8+(i%2)*.38,-4.1,2.18,2.35,1.18,shade(h,1.07 if i%2 else .94))
            else:
                b(-2.85,-7.55,-4.15,2.6,2.1,.77,h)
                b(2.7,-7.55,-4.16,3,1.66,.7,h)
        else:
            x,y,_,_=faces("head")["top"]
            self.draw.rectangle((x+2,y+2,x+5,y+5),fill=skin)
            self.draw.rectangle((9,8,14,9),fill=skin)
        for s in (-1,1):
            b(s*4,-7.3,0,.76,4.32 if style!="bob" else 6.85,8.16,h)
            if style in ("plaits","bob","tail","bun"):
                b(s*3.77,-6.24,-3.94,1.17,4.95 if style!="bob" else 6.7,1.13,shade(h,1.08))
            if style=="curl":
                for i in range(3):b(s*4.13,-5.7+(i%2)*.6,i*2.55-2.5,1.24,3,2.28,shade(h,1.02+i*.04))
            if style=="plaits":
                for i in range(4):
                    b(s*(3.18+.24*(i%2)),-1.4+i*1.59,-3.5,1.72,1.8,1.76,shade(h,.9 if i%2 else 1.08))
                b(s*3.3,4.96,-3.5,1.78,.68,1.8,c)
                b(s*3.3,5.63,-3.5,1.15,1.4,1.14,h)
        b(0,-7.4,4.02,8.12,7.77 if style=="bob" else 5.7,.73,h)
        if style=="bun":
            b(0,-6.9,5.45,4.36,3.88,3.7,h)
            b(0,-5.9,5.5,4.46,.62,3.73,c)
            b(2.24,-6,5.3,.69,.7,.7,"brass")
        if style=="tail":
            b(0,-5.1,5.04,2.76,1.61,1.4,c)
            b(0,-5.31,6.1,3.35,4.66,2.1,h)
            b(.31,-.73,5.84,2.75,5.3,1.92,shade(h,.94))
            b(.9,4.5,5.87,1.65,1.4,1.6,h)

    def hat(self):
        b=lambda *args:self.box("head",*args)
        c=self.c
        kind=self.p["hat"]
        if kind in ("watch","ridge"):
            b(0,-9,0,9.33,2.4,9.38,"iron")
            b(0,-7.3,0,9.55,.78,9.55,c)
            b(0,-7.78,-4.83,1.6,1.65,.38,"brass")
            if kind=="ridge":
                b(0,-9.7,0,1.3,.94,9.36,"steel")
                for s in (-1,1):b(s*4.55,-6.6,0,.68,2.55,6.8,"iron")
            else:
                b(0,-10,0,6.8,1.1,7.2,"iron")
                b(-2.4,-9.35,-.4,.6,.42,.6,"brass")
        elif kind in ("beret","cap","feather"):
            b(0,-9,0,9.15,2.28,9.15,shade(c,.72))
            x=-.83 if kind=="beret" else 0
            b(x,-10.13,.2,9.83,2.14,9.56,c)
            b(x,-10.66,.2,7.35,.63,7.47,shade(c,1.05))
            if kind=="cap":b(0,-7.5,-5.18,8.27,.55,2.55,c)
            if kind=="beret":b(x,-11.3,0,1.2,.66,1.2,"brass")
            if kind=="feather":
                b(4.51,-8.4,-1.6,1,1.36,1,"brass")
                for i in range(4):b(4.6+i*.69,-9.48-i,-1.6+i*.32,1.2,1.4,1,"cream" if i!=2 else "red")
        elif kind=="chef":
            b(0,-9.15,0,9.1,2.3,9.1,"cream")
            b(0,-12,0,10.24,3,10.24,"porcelain")
            for x in (-3,0,3):b(x,-13.1+(x!=0)*.42,0,3.46,1.4,9.42,"porcelain")
        elif kind=="straw":
            b(0,-7.55,0,14,.73,14,"wheat")
            b(0,-10.2,0,9.1,2.73,9.1,"wheat")
            b(0,-8.51,0,9.27,1,9.27,c)
        elif kind=="mayor":
            b(0,-7.55,0,11,.63,11,"ink")
            b(0,-12,0,8.9,4.5,8.9,"ink")
            b(0,-9,0,9,1.5,9,c)
            b(-2,-9,-4.59,1.65,1.43,.36,"brass")
        elif kind in ("flowers","kerchief","band","bow"):
            b(0,-7.41,0,9.04,.77,9.1,c)
            if kind=="flowers":
                for i in range(5):
                    x=i*1.82-3.64
                    b(x,-8+(i%2)*.6,-4.68,1.42,1.35,.68,"cream" if i%2 else "rose")
                    b(x,-7.63+(i%2)*.6,-5,.61,.61,.34,"brass")
            if kind=="kerchief":
                b(0,-8.82,1,9.07,1.55,7.32,c)
                b(0,-8.4,4.21,8.65,4.04,.92,c)
                b(-3.6,-5,4.6,1.45,2.16,1.48,"cream")
            if kind=="bow":
                for s in (-1,1):
                    b(2.6+s*1.11,-9.38,-3.7,1.8,2.43,1.42,c)
                    b(2.6+s*1.18,-7.4,-3.88,.77,1.3,.48,c)
                b(2.6,-8.93,-3.86,.94,1.35,1.6,"brass")

    def tailor(self):
        """Keep the recognizable work clothes. Tailor cuffs, pockets and a different hem for each trade."""
        c=self.c
        i=self.p["slot"]
        guard=self.p["skin"].startswith("guard_")
        apron=i in (9,10,12,15,16,17,18,48)
        def paint(part,side,x,y,col):
            u,v,_,_=faces(part)[side]
            self.im.putpixel((u+x,v+y),rgb(col))
        def stitch(part,side,x,y,col):
            u,v,_,_=faces(part)[side]
            self.im.putpixel((u+x,v+y),mix(self.im.getpixel((u+x,v+y)),col,.65))
        b=lambda *a:self.box("body",*a)
        for arm in ("left_arm","right_arm"):
            sleeve=arm.replace("arm","sleeve")
            for side in ("front","right","left","back"):
                for x in range(4):
                    y=9 if guard or i in (6,7,8) else 3
                    for part in (arm,sleeve):
                        u,v,_,_=faces(part)[side]
                        if self.im.getpixel((u+x,v+y))[3]:
                            stitch(part,side,x,y,c if not guard else "iron")
                            if self.im.getpixel((u+x,v+y-1))[3]:
                                stitch(part,side,x,y-1,"cream" if not guard else "steel")
            if guard:
                self.box(arm,-1 if arm=="right_arm" else 1,-2.17,0,4.51,2.05,4.56,"steel")
                self.box(arm,-1 if arm=="right_arm" else 1,-.16,0,4.55,.46,4.62,"iron")
                self.box(arm,-1 if arm=="right_arm" else 1,-.1,-2.35,.81,.8,.33,"brass")
        if guard:
            b(0,8,0,8.62,1.47,4.7,"belt")
            b(0,8.02,-2.47,1.86,1.43,.43,"brass")
            b(0,8.32,-2.72,.92,.77,.16,"belt")
            b(0,.24,2.31,7.44,8.75,.42,c)
            b(0,8.5,2.34,7.47,.52,.47,"cream")
        elif i==6:
            for x in (-2.37,2.37):
                b(x,0,-2.31,1.26,10.61,.52,"violet")
                b(x,9.21,-2.61,1.29,.58,.21,"brass")
            self.box("head",0,-7.47,3.94,8.24,3.89,.99,self.h)
            self.box("head",0,-8.3,-3.81,8.18,.96,.87,self.h)
        elif apron:
            # Straps, one divided pocket and a small embroidered edge.
            for x in (-2.9,2.9):b(x,.12,-2.34,.77,3,.33,c)
            b(0,6.83,-2.34,8.3,.71,.35,c)
            b(1.43,8.14,-2.36,3.18,2.7,.43,"cream")
            b(1.43,8.14,-2.61,3.2,.43,.13,c)
            b(1.43,8.55,-2.6,.24,2.31,.14,"wheat")
            if i in (10,15,48):b(2.17,7.5,-2.42,.48,.67,.24,"brass")
            if i==16:
                for j in range(3):
                    for x in (-1.4,1.4):b(x,2+j*1.56,-2.43,.51,.51,.22,"iron")
        else:
            b(0,8,0,8.52,.84,4.58,"belt")
            b(.2,7.86,-2.34,1.25,1.14,.3,"brass")
            if i not in (7,8):
                for j in range(3):b(.15,2+j*1.6,-2.34,.46,.46,.31,"brass")
            else:
                for s in (-1,1):
                    for j in range(3):b(s*(3-.61*j),.15+1.37*j,-2.32,1.36,1.4,.27,c)
            if i in (11,13,22,23,25,27,28):
                for leg in ("left_leg","right_leg"):
                    for side in ("front","right","left","back"):
                        for x in range(4):
                            paint(leg,side,x,8,c)
                            if x%2==0:paint(leg,side,x,7,"cream")
        if i in (19,24,29,30,31):
            # Small rolled work gloves, tucked over the belt.
            for x in (1.8,2.72):b(x,7.73,-2.67,.87,2.3,.79,"oak")
            b(2.21,7.55,-2.73,1.97,.59,.89,"wheat")

    def icon(self):
        # Orthographic roster portraits use the same head, hair, glasses and hats as the world model.
        icon=Image.new("RGBA",(64,64))
        icon.paste(self.im.crop((8,8,16,16)).resize((32,32),Image.Resampling.NEAREST),(16,24))
        for part,u,v,x,y,z,w,h,d in sorted(self.boxes,key=lambda b:-b[5]):
            if part!="head" or z>=0:continue
            a,t,l=[max(1,round(n)) for n in (w,h,d)]
            face=self.im.crop((u+l,v+l,u+l+a,v+l+t))
            x0,y0=round(32+4*x),round(56+4*y)
            icon.paste(face.resize((max(1,round(w*4)),max(1,round(h*4))),Image.Resampling.NEAREST),(x0,y0))
        return icon

    def extra(self):
        h,c=self.h,self.c
        head=lambda *a:self.box("head",*a)
        b=lambda *a:self.box("body",*a)
        k=self.p["extra"]
        if k in ("specs","monocle"):
            for s in ((-1,1) if k=="specs" else (1,)):
                x=s*2
                for side in (-1,1):
                    head(x,-3.5+side*1.06,-4.72,3,.28,.31,"brass")
                    head(x+side*1.39,-4.58,-4.72,.24,2.16,.31,"brass")
                head(s*4,-4.15,-2.12,.22,.3,5.2,"brass")
            if k=="specs":head(0,-4,-4.72,1.1,.26,.31,"brass")
            else:head(3.44,-2.4,-4.65,.24,2.22,.26,"brass")
        if k in ("beard","mustache"):
            for s in (-1,1):
                head(s*1.17,-2.36,-4.29,2.28,.87,.84,h)
                head(s*2.48,-1.87,-4.23,.9,1.12,.76,h)
            if k=="beard":
                head(0,-1.12,-3.26,6.8,1.98,2.37,h)
                head(0,.68,-3.29,4.3,1.61,2.29,shade(h,.9))
        if k=="hoops":
            for s in (-1,1):head(s*4.4,-2.48,-1,.54,1.9,.8,"brass")
        if k in ("scarf","neckerchief"):
            b(0,-.12,0,8.9,1.63,5.7,c)
            b(-2.27,1.4,-2.49,1.89,4.38,.79,c)
            b(-2.27,4.87,-2.51,1.94,.46,.81,"cream")
        if k=="chain":
            for s in (-1,1):
                for i in range(3):b(s*(3-i),.65+i,-2.46,1,1.08,.43,"brass")
            b(0,3.5,-2.55,2.03,2.11,.53,c)
        if k=="sprig":
            for i in range(3):b(2+i*.45,2.5-i*.42,-2.5,.82,.85,.55,"leaf")
            b(2,1.3,-2.83,1.3,1.38,.66,"cream" if self.p["slot"]==11 else "rose")
        if k in ("pouch","satchel","purse"):
            if k=="satchel":
                for i in range(7):b(3-i,.33+i*1.2,-2.44,1.05,1.47,.42,"belt")
            b(-2,8,-2.95,4,3.7,1.72,c if k=="purse" else "belt")
            b(-2,8,-3.88,4.03,1.73,.43,shade(c,.92))
            b(-2,9.24,-4.16,.72,.95,.29,"brass")
        if k=="lantern":
            b(2.26,8,-2.58,.74,1.35,.7,"belt")
            b(2.26,9,-3.1,2.27,2.24,2.11,"flame")
            for y in (8.66,11.2):b(2.26,y,-3.1,2.63,.48,2.44,"iron")
            for s in (-1,1):b(2.26+s,9,-4.11,.27,2.25,.24,"iron")


def street():
    # A small painted view through the market arch. Leave the center calm behind the moving figure.
    r=random.Random(42)
    im=Image.new("RGB",(144,192))
    d=ImageDraw.Draw(im)
    for y in range(192):
        d.line((0,y,143,y),fill=mix((49,68,90),(247,174,121),min(1,y/130)))
    for _ in range(42):
        d.point((r.randrange(144),r.randrange(82)),fill="#ebdfbd")
    d.ellipse((103,15,120,32),fill="#ffe0a4")
    d.ellipse((98,12,115,29),fill=im.getpixel((100,21)))
    for plane,col in enumerate(("#706678","#504e61","#323e4a")):
        x=-7
        while x<144:
            w=r.randrange(11,22)
            y=94+plane*14+r.randrange(-19,8)-int(abs(x-72)*.22)
            d.rectangle((x,y,x+w,153),fill=col)
            d.polygon([(x-2,y),(x+w//2,y-w//2),(x+w+2,y)],fill=col)
            d.rectangle((x+3,y-w//2,x+5,y),fill=col)
            for a in range(x+3,x+w-1,6):
                for b in range(y+4,146,9):
                    if r.randrange(3):d.rectangle((a,b,a+1,b+3),fill=r.choice(["#ad7761","#ebb673","#71616a"]))
            x+=w
    for flip in (False,True):
        def rect(x,y,w,h,col):
            if flip:x=144-x-w
            d.rectangle((x,y,x+w-1,y+h-1),fill=col)
        rect(0,52,20,104,"#272636")
        rect(0,62,24,3,"#64464a")
        rect(0,94,23,4,"#64464a")
        for x in (1,9):
            for y in (73,107,123):rect(x,y,5,9,"#bb7451")
        rect(19,87,13,2,"#241f2c")
        rect(29,89,1,6,"#241f2c")
        rect(25,95,9,12,"#221e2b")
        rect(26,97,7,7,"#e98743")
        rect(28,98,3,5,"#ffe399")
        for x in range(22):rect(x,52-x//2,2,3,"#181c29")
    for y in range(144,192):
        d.line((0,y,143,y),fill=mix((117,90,79),(49,45,55),(y-144)/48))
    for y in (145,149,154,160,168,179,191):
        d.line((0,y,143,y),fill="#493a43")
        for x in range(r.randrange(23),144,24):d.line((x,y-1,x+13,y-1),fill="#947261")
    d.ellipse((35,157,109,168),fill="#362e3a")
    im.save(OUT/"street.png",optimize=True)


def generate():
    OUT.mkdir(exist_ok=True,parents=True)
    street()
    models={}
    people=[]
    for i,p in profiles().items():
        m=Portrait(p)
        m.im.save(OUT/f"{i}.png",optimize=True)
        m.icon().save(OUT/f"portrait_{i}.png",optimize=True)
        models[str(i)]=m.boxes
        people.append({k:p[k] for k in ("slot","name","skin","friend","work","story")})
    groups=[f'  "{i}": [\n'+",\n".join("    "+json.dumps(box) for box in boxes)+"\n  ]" for i,boxes in models.items()]
    (ASSETS/"market_neighbors.json").write_text("{\n"+",\n".join(groups)+"\n}\n",encoding="utf8",newline="\n")
    (ROOT/"jugcraft/market_neighbors.json").write_text(json.dumps(people,indent=2,ensure_ascii=False)+"\n",encoding="utf8",newline="\n")


if __name__=="__main__":generate()
