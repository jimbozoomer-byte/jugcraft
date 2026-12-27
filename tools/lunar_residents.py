"""Paint the district residents on Minecraft's 16 px grid. OpenAI Codex (GPT-6).

Geometry carries silhouette and moving joints. Paint the crater markings, piebald hide,
yokes and stitches directly on the skin at native texel size.
"""
from math import radians
from PIL import Image, ImageDraw
from lunar_districts import A, P, ROLES, save

P.update({k:["#"+t for t in s.split()] for k,s in {
    "skin":"21213e 383362 504e88 7976ac a69dcc d2c4e5 fff2db",
    "teal":"101c34 12364c 175065 227885 37a597 71dcc2 caffdb",
    "berry":"271734 492045 7a3151 b05058 e08263 fbb584 ffe7af",
    "moss":"15232b 294535 426147 71864a afb76b e4d889 fff9ca",
    "indigo":"151328 262347 363466 4f5285 707db0 9eb9dc e5f8ff",
    "linen":"433549 695160 95747a c69d8b e4c6a7 fbe4bd fffadb",
}.items()})

class Atlas:
    def __init__(self,n=128):
        self.n=n
        self.im=Image.new("RGBA",(n,n))
        self.parts=[]
        self.x=self.y=self.h=1

    def bone(self,key,parent="$mesh",pos=(0,0,0),rot=(0,0,0)):
        self.parts.append(dict(name=key,parent=parent,pose=[*pos,*map(radians,rot)],cubes=[]))
        return self

    def part(self,pos,size,mat,paint=None,level=3):
        w,h,l=size
        width=2*(w+l);height=h+l
        if self.x+width>=self.n:
            self.x=1;self.y+=self.h+1;self.h=0
        assert self.y+height<=self.n,(self.y,height)
        u,v=self.x,self.y
        self.x+=width+1;self.h=max(height,self.h)
        self.parts[-1]["cubes"].append(dict(box=[*pos,*size],inflate=[0]*3,mirror=False,uv=[u,v]))
        for face,x,y,a,b,bias in [("top",l,0,w,l,1),("bottom",l+w,0,w,l,-1),
            ("right",0,l,l,h,0),("front",l,l,w,h,0),("left",l+w,l,l,h,0),("back",l+w+l,l,w,h,0)]:
            img=Image.new("RGBA",(a,b))
            d=ImageDraw.Draw(img)
            for j in range(b):
                for i in range(a):
                    # Groups of two and three, with a narrow reflected edge.
                    shift=(i//2*13+(j+(i//3))//3*19)%9
                    tone=level+bias+(shift==2)-(shift==7)-(j==0 and not bias)+(j==b-1 and not bias and i%4!=0)
                    d.point((i,j),P[mat][min(6,max(0,tone))])
            if paint:paint(d,face,a,b)
            self.im.paste(img,(u+x,v+y))
        return self

    def finish(self,name):
        save(A/"wildlife_models"/(name+".json"),dict(textureSize=[self.n,self.n],parts=self.parts))
        self.im.save(A/"textures/entity"/(name+".png"))

def bitmap(d,rows,palette,x=0,y=0):
    for j,row in enumerate(rows):
        for i,c in enumerate(row):
            if c in palette:d.point((x+i,y+j),palette[c])


# Keep the shared Atlas and its original palettes stable for Moon cows, birds and bees.
P=P.copy()
P.update({key:["#"+c for c in row.split()] for key,row in {
    "dust":"353544 525363 737482 9596a0 b5b6bc d1d2d1 e8e7de",
    "slate":"232632 414351 606575 808692 9da4b0 c2c8cd dfe2e3",
    "chalk":"42404a 62616c 83818a a7a4aa c6c4c3 dfded6 f7f4e7",
    "ranch_straw":"513326 774e30 a47442 c69457 e0b673 f4d694 fff0c5",
    "felt":"241c29 422933 653b31 885133 aa7041 cb9052 eab96b",
    "coal":"100f19 201d29 322b36 49404a 655760 907574 b99480",
    "clay":"371b26 61242a 922c2e bd3931 e25339 fb8551 ffd096",
    "hide":"211621 39212a 562e26 79442a 995c31 c68543 e6ae61",
    "jean":"141723 202837 283c54 365578 517ba0 80a2ba b7c9cf",
    "aqua":"112332 143842 16515a 217478 389794 67c5b6 b1ead1",
    "creamcloth":"443443 6e5150 98725d b79472 d1b18b e8d4aa fff1cf",
    "wine":"240f24 412036 662938 8d3740 b65048 dd795a f0ac71",
    "brass":"45272a 744031 9a5c2e c18432 e4aa44 ffda72 fff1ac",
    "curd":"8f4125 b76121 da8722 f2ad2b ffca44 ffe27a fff3ae",
}.items()})

# Skin, hat, shirt, scarf and waistcoat. Even in the same light each job has
# its own large color shapes. The rancher wears the piebald vest.
OUTFITS={
    "shorehand": ("slate","aqua","jean","brass","creamcloth"),
    "shellkeeper": ("dust","clay","creamcloth","aqua","aqua"),
    "rancher": ("chalk","felt", "aqua",      "clay", "hide"),
    "dairy":   ("dust", "ranch_straw","jean",      "clay", "creamcloth"),
    "charter": ("slate","felt", "creamcloth","aqua", "hide"),
    "porter":  ("chalk","coal", "aqua",      "brass","hide"),
    "tuner":   ("dust", "wine", "creamcloth","jean", "aqua"),
    "warden":  ("slate","coal", "jean",      "wine", "coal"),
    "keeper":  ("chalk","coal", "wine",      "clay", "coal"),
}


def stamp(d,rows,ramp,x=0,y=0):
    bitmap(d,rows.split(),{str(i):v for i,v in enumerate(ramp)},x,y)


def portrait(role):
    skin=P[OUTFITS[role][0]]
    # The broad forehead and short taper of the cheeks are painted across a
    # single skull. The same distant ranch light catches both obsidian eyes.
    def draw(d,f,w,h):
        im=Image.new("RGBA",(12,12))
        q=ImageDraw.Draw(im)
        if f=="front":
            stamp(q,"222222222222 233333333332 334444444433 344455554443 344444444443 434443344434 444444444444 344445544443 344445544443 334445544433 233434434332 223333333322",skin)
            marks={"shorehand":(3,1),"shellkeeper":(8,1),"rancher":(5,2),"dairy":(2,2),"porter":(7,2),"tuner":(3,2),
                   "warden":(6,2),"charter":(1,2),"keeper":(4,2)}
            x,y=marks[role]
            stamp(q,".33. 3443 .55.",skin,x,y)
            stamp(q,"34 .5",skin,9 if x<5 else 1,3)
            for x in (1,7):
                stamp(q,".11. 1001 1..1 1..1 .22.",skin,x,5)
                bitmap(q,[".kk.","kWWb","kHsb","kbnd","kndk",".kk."],
                       dict(k="#080b14",W="#eefaff",H="#85b4db",s="#436181",
                            b="#263955",n="#16233a",d="#101728"),x,5)
            # A long light bridge like the reference. Only two pixels under
            # the eyes suggest the lower face, with no human mouth or brow.
            stamp(q,"45 45 45 34",skin,5,7)
            q.point((0,9),skin[5]);q.point((11,9),skin[5])
        else:
            q.rectangle((0,0,11,11),fill=skin[3])
            if f=="bottom":
                q.rectangle((0,0,11,11),fill=skin[2])
                q.rectangle((3,3,8,9),fill=skin[1])
            else:
                stamp(q,"222222222222 233333322232 334444333333 344444444333 444444444433 444444444443 444444444433 444444444333 344444443333 334444433332 233333333322 222333333222",skin)
                stamp(q,".222. 23332 23432 .455.",skin,5,3)
                stamp(q,".2. 233 .54",skin,2,7)
                stamp(q,"32 .5",skin,9,8)
                if f=="right":im=im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        # Draw at the Keeper's larger native resolution with hard pixel edges.
        if (w,h)!=(12,12):im=im.resize((w,h),Image.Resampling.NEAREST)
        for j in range(h):
            for i in range(w):d.point((i,j),im.getpixel((i,j)))
    return draw


def hat(a,role,parent="head",pos=(0,-12,0),scale=1):
    _,felt,_,scarf,_=OUTFITS[role]
    cloth,band,metal=P[felt],P[scarf],P["brass"]
    # One cut brim with a turned lip on either side, a recessed crease along
    # the crown and a woven band. The Keeper wears a larger ceremonial hat.
    tilt={"shorehand":27,"shellkeeper":18,"rancher":34,"dairy":30,"porter":31,"charter":15,"tuner":25,"warden":21,"keeper":18}[role]
    crown=5 if role in ("charter","warden") else 4
    # Snap shared edges together on the larger Keeper, including half units.
    def offset(v):return tuple(round(k*scale) for k in v)
    def piece(pos,size,mat,paint):
        lo=offset(pos)
        hi=offset(tuple(x+w for x,w in zip(pos,size)))
        a.part(lo,tuple(b-v for v,b in zip(lo,hi)),mat,paint)
    def brim(d,f,w,h):
        if f in ("top","bottom"):
            for y in range(h):
                for x in range(w):
                    rim=min(y,h-y-1)
                    v=(5 if rim==0 else 4 if rim==1 else 3) if f=="top" else (3 if rim==0 else 2)
                    d.point((x,y),cloth[v-int((x+2*y)%11==0)])
        else:
            for x in range(w):d.line((x,0,x,h-1),cloth[3+int((x//3)%3!=1)])
    def feltwork(d,f,w,h):
        if f in ("top","bottom"):
            for y in range(h):
                for x in range(w):
                    rim=min(x,y,w-x-1,h-y-1)
                    d.point((x,y),cloth[4 if rim==0 else 3 if rim==1 else 2])
            return
        for x in range(w):
            edge=min(x,w-1-x)
            for y in range(h):
                tone=2 if edge==0 else 4 if edge<3 else 3
                if y==0 and edge in (1,2):tone=5
                if y==h-1:tone=1
                d.point((x,y),cloth[tone])
            d.point((x,h-1),band[2+(x%4 in (1,2))])
    def pin(d,f,w,h):
        if f=="front":
            stamp(d,"45 31",metal)
            if role=="shellkeeper":stamp(d,"65 43",P["linen"])
            if role=="shorehand":stamp(d,"65 42",P["aqua"])
            if role=="keeper":stamp(d,".6. 545 .3.",metal)
            if role=="dairy":stamp(d,"54 32",P["curd"])
            if role=="rancher":stamp(d,"65 43",P["aqua"])
    a.bone("hat",parent,pos,(-4,0,0))
    piece((-7,-1,-7),(14,1,14),felt,brim)
    piece((-5,-1,-8),(10,1,1),felt,brim)
    piece((-5,-1,7),(10,1,1),felt,brim)
    piece((-5,-1-crown,-5),(10,crown,10),felt,feltwork)
    for x in (-4,1):
        piece((x,-2-crown,-4),(3,1,8),felt,brim)
    piece((-1,-3,-6),(2,2,1),"brass",pin)
    for sign in (-1,1):
        a.bone("curl"+str(sign),"hat",offset((7*sign,0,0)),(0,0,-tilt*sign))
        piece((0 if sign>0 else -4,-1,-6),(4,1,12),felt,brim)
    if role=="tuner":
        a.bone("plume","hat",(5,-2,0),(16,0,18))
        def plume(d,f,w,h):
            if f in ("front","back"):stamp(d,".6 54 43 32 21",P["aqua"])
        a.part((-1,-5,0),(2,5,1),"aqua",plume)


def ranch_coat(role):
    _,_,shirt,scarf,vest=OUTFITS[role]
    cloth,tie,leather=P[shirt],P[scarf],P[vest]
    brass,belt=P["brass"],P["hide"]
    def draw(d,f,w,h):
        if f in ("top","bottom"):return
        for x in range(w):
            edge=min(x,w-x-1)
            for y in range(h):
                d.point((x,y),leather[2+int(edge>0)+int((x+y//3)%5==1)])
        if f=="front":
            stamp(d,"..4433.. ..3453.. ..4334.. ..4344.. ..3443.. ..4343.. ..3323..",cloth)
            for y in (4,6):d.point((3,y),P["creamcloth"][6])
            if role=="dairy":
                stamp(d,"55....55 56....64 15....61 11....51 51....55 56....16 45....11",leather)
                for x,y in [(0,2),(0,3),(1,3),(1,4),(6,5),(6,6),(7,6),(7,2),(7,3)]:
                    d.point((x,y),P["coal"][1])
            else:
                stamp(d,"5......4 45....54 .4....4. 21....12 44....44 22....22 32....23",leather)
                for x in (1,6):d.point((x,4),brass[4])
            stamp(d,"23444332 .345432. ..3442.. ...32... ...4....",tie)
            if role=="warden":stamp(d,".5. 564 .3.",brass,5,2)
            if role=="tuner":stamp(d,".5 55 34",brass,0,3)
            if role=="shorehand":
                # A cross-body strap and blue piping on the canvas oilskin.
                stamp(d,"4......4 33....32 4.3..32. 1..43..1",P["aqua"])
                stamp(d,"......41 .....41. ....41.. ...41... ..41.... .41..... 41......",belt)
                stamp(d,"65 32",brass,3,2)
            if role in ("porter","charter"):
                for y in range(7):
                    x=7-y if role=="charter" else y
                    d.point((x,y),belt[1]);d.point((x-1 if x else 0,y),belt[4 if y!=5 else 2])
                d.point((2 if role=="charter" else 5,4),brass[5])
        elif f=="back":
            if role=="dairy":
                stamp(d,"55555555 65555655 51165516 11155111 51555115 55415556 45115514",leather)
                for x,y in [(1,2),(2,2),(0,3),(1,3),(2,3),(1,4),(5,3),(6,2),(6,3),(7,3),(5,4),(6,4),(3,5),(2,6),(3,6)]:
                    d.point((x,y),P["coal"][1])
            else:
                # A western pointed yoke with piping and a small stitched crescent.
                stamp(d,"44455444 54444445 34544543 11355311 ...11...",cloth)
                stamp(d,"5.. 4.. .44",brass,3,3)
            stamp(d,"23344332 ..3322.. ...22...",tie)
        else:
            for y in range(6):d.point((w//2,y),leather[2])
            d.line((0,0,w-1,0),tie[2])
        d.rectangle((0,h-2,w-1,h-1),fill=belt[1])
        d.line((0,h-2,w-1,h-2),belt[3])
        if f=="front":
            stamp(d,"5654 4332",brass,2,h-2)
            d.point((4,h-1),tie[3])
        if f=="back":
            for x in (1,w-2):d.point((x,h-2),belt[5])
    return draw


def sleeve(role):
    shirt=P[OUTFITS[role][2]]
    def draw(d,f,w,h):
        if f in ("top","bottom"):return
        stamp(d,"233 344 434 343 455 322",shirt)
        if role=="shorehand":
            stamp(d,"343 121 343",P["aqua"],0,2)
            stamp(d,"554 322",P["brass"],0,4)
        if role in ("dairy","porter"):
            stamp(d,".2. 323 .3. 232",shirt)
        if f!="back":d.point((1,4),P["creamcloth"][5])
    return draw


def boot(d,f,w,h):
    if f in ("top","bottom"):return
    hide=P["hide"]
    for x in range(w):
        d.point((x,0),hide[4]);d.point((x,h-1),hide[0])
    if f=="front":
        stamp(d,"414 343 232",hide)
        d.point((1,1),P["brass"][4])


def equipment(a,role):
    brass=P["brass"]
    if role=="shellkeeper":
        # A waxed bib with a broad lap, a pocket and a mother-of-pearl button.
        def bib(d,f,w,h):
            if f!="front":return
            stamp(d,"2....2 54..45 345543 344433 455443 343353 345543 244432 233332",P["aqua"])
            stamp(d,".54 344 232",P["jean"],2,4)
            d.point((1,2),P["linen"][6]);d.point((4,2),P["linen"][5])
        a.bone("apron","body",(0,1,-2)).part((-3,0,-.6),(6,9,1),"aqua",bib)
        # Two halves open in the keeper's hand. Paint the pearl and radiating
        # growth rings inside their outlines, with a darker purple outer lip.
        def shell(d,f,w,h):
            if f not in ("front","back"):return
            if f=="front":
                stamp(d,".121. 13551 24642 14431 .221.",P["linen"])
                d.point((2,2),P["aqua"][5])
            else:stamp(d,".232. 23432 24342 23332 .121.",P["slate"])
        a.bone("sample","leftArm",(0,6,-2),(15,5,-12))
        a.part((-2.5,0,-1),(5,5,1),"slate",shell)
        a.bone("openValve","sample",(0,4,-1),(-59,-9,0))
        a.part((-2,-4,0),(4,4,1),"slate",shell)
    elif role=="shorehand":
        # The tally board has a willow frame, chalk marks grouped by lot
        # and a waxed reverse. A piece of chalk rides on the top clip.
        def slate(d,f,w,h):
            if f=="front":
                stamp(d,"5556544 4.....3 3.....4 4.....3 3.....2 3223321",P["hide"])
                stamp(d,"11112 12111 21112 12211",P["jean"],1,1)
                stamp(d,"5.5.5 4.4.4 ..... 65.54",P["chalk"],1,1)
                for x in (0,6):d.point((x,0),brass[5])
            elif f=="back":
                stamp(d,"5544454 3343342 3424222 2233312 4423432 2212121",P["hide"])
                stamp(d,"56 32",brass,2,0)
        a.bone("tally","leftArm",(0,6,-1),(48,-10,-6))
        a.part((-3.5,-2,-2.3),(7,6,1),"hide",slate)
        a.part((-1.5,-2.5,-2.7),(3,1,1),"chalk",level=5)
        # The line is wound in a flat coil over the trailing shoulder. Leave
        # air between turns in the center instead of building a ring of cubes.
        def rope(d,f,w,h):
            d.rectangle((0,0,w-1,h-1),(0,0,0,0))
            if f in ("front","back"):
                stamp(d,"..565.. .54244. 5345434 43...32 34...43 2432343 .13352. ...42..",P["ranch_straw"])
                stamp(d,"22 44 32",P["clay"],3,0)
        a.bone("coil","body",(0,1,2.1),(0,0,9))
        a.part((-3,0,0),(7,8,1),"ranch_straw",rope)
    elif role=="dairy":
        # Show the broad cut to visitors. The wedge narrows away from
        # the cut, with amber pits, a pale paste and a darker rind.
        def cheese(d,f,w,h):
            curd=P["curd"]
            if f=="top":
                d.rectangle((0,0,w-1,h-1),fill=curd[5])
                if w>=4:d.point((w-2,0),curd[2])
            elif f!="bottom":
                d.rectangle((0,0,w-1,h-1),fill=curd[4])
                d.line((0,h-1,w-1,h-1),curd[1])
                if f=="front" and w==6:
                    stamp(d,"665556 512453 445524 222112",curd)
                elif h>=3:d.point((0,1),curd[2])
        a.bone("wedge","leftArm",(0,7,-1),(57,-12,0))
        for i,w in enumerate((6,4,2)):
            a.part((-w/2,-3,-4+i),(w,4,1),"curd",cheese)
    elif role=="rancher":
        # Enamel milk pail with a wire bail. The rim and rolled foot catch
        # the light. A little crescent is painted on the side toward visitors.
        def tin(d,f,w,h):
            if f=="top":
                stamp(d,"56654 51124 50124 41234 44434",P["chalk"])
            elif f!="bottom":
                stamp(d,"65564 34352 34352 34352 45443",P["slate"])
                if f in ("front","back"):stamp(d,".5... .4.5. ..4..",brass,0,1)
        a.bone("pail","leftArm",(0,7,0))
        for side in (-1,1):
            a.part((side*2.5-.5,0,-.5),(1,4,1),"slate")
        a.part((-2,0,-.5),(4,1,1),"hide")
        a.part((-2.5,3,-2.5),(5,5,5),"slate",tin)
        # A sprig of Silver Clover tucked into the hatband.
        a.bone("clover","hat",(-4,-1.5,-5.1),(0,0,-18))
        def sprig(d,f,w,h):
            d.rectangle((0,0,w-1,h-1),(0,0,0,0))
            if f in ("front","back"):
                stamp(d,"..65. .543. 65.65 43.43 ..3.. ..2..",P["aqua"])
        a.part((-2,-6,-.5),(5,6,1),"aqua",sprig)
    elif role=="porter":
        def tank(d,f,w,h):
            if f in ("top","bottom"):return
            stamp(d,"343 121 254 254 343 122 454 343",P["jean"])
            if f=="back":stamp(d,"456 233",P["aqua"],0,3)
        a.bone("air","body")
        for x in (-3.5,.5):
            a.part((x,0,2),(3,8,3),"jean",tank)
            a.part((x+1,-1,3),(1,1,1),"brass")
    elif role=="charter":
        def satchel(d,f,w,h):
            if f=="back":
                stamp(d,"44444444 35544553 23455432 11233211 33322333 22233222",P["hide"])
                stamp(d,"56 32",brass,3,3)
        def chart(d,f,w,h):
            if f in ("top","bottom"):return
            stamp(d,"234.4 .45.3 ..345 ...44",P["aqua"])
            d.point((3,1),P["clay"][3])
        a.bone("bag","body").part((-4,2,2),(8,6,2),"hide",satchel)
        a.bone("map","leftArm",(0,7,-2.25),(40,8,0))
        a.part((-2.5,-3,-1),(5,4,1),"creamcloth",chart,5)
        a.part((-2.5,1,-1.25),(5,1,2),"creamcloth")
    elif role=="tuner":
        a.bone("bell","leftArm",(0,7,0),(33,0,0))
        a.part((-.5,-1,-2),(1,3,1),"hide")
        a.part((-1.5,2,-3),(3,2,3),"brass",level=4)
        a.part((-2,4,-3.5),(4,1,4),"brass",level=5)
        a.part((-.5,5,-2),(1,1,1),"coal")
    elif role=="warden":
        def tails(d,f,w,h):
            if f in ("front","back"):
                stamp(d,"2232 2322 2332 2331 2231 1221 3332 1121",P["coal"])
        for side in (-1,1):
            a.bone("tail"+str(side),"body",(side*2,8,2), (10,0,-side*4))
            a.part((-2,0,0),(4,8,1),"coal",tails)


def citizen_skin(role):
    skin,_,shirt,scarf,vest=OUTFITS[role]
    a=Atlas(256)
    a.bone("body",pos=(0,7,0)).part((-4,0,-2),(8,9,4),vest,ranch_coat(role))
    a.part((-3.5,.05,-3),(7,1,1),scarf,level=3)
    a.part((-.5,1,-3),(2,2,1),scarf,level=4)
    a.bone("head","body").part((-6,-12,-5.5),(12,12,11),skin,portrait(role))
    hat(a,role,pos=(0,-11.8,0))
    for sign,name in ((-1,"right"),(1,"left")):
        a.bone(name+"Leg",pos=(2*sign,16,0))
        def chaps(d,f,w,h):
            if f in ("front","back"):
                stamp(d,"32 43 34 33 22",P["hide"],0 if (sign>0)==(f=="front") else 1)
            if f==("left" if sign>0 else "right"):
                stamp(d,"333 454 333 434 222",P["hide"])
        a.part((-1.5,0,-1.5),(3,5,3),"jean",chaps if role=="rancher" else None)
        a.part((-1.5,5,-1.5),(3,3,3),"hide",boot)
        a.part((-1.5,6.5,-2.5),(3,1,1),"hide",level=3)
        a.bone(name+"Arm","body",(5.5*sign,1.5,0))
        a.part((-1.5,-1,-1.5),(3,6,3),shirt,sleeve(role))
        a.part((-1.5,5,-1.5),(3,3,3),skin,level=4)
    equipment(a,role)
    return a


def citizen(role):
    citizen_skin(role).finish("lunaryan_"+role)


if __name__=="__main__":
    for role in ROLES:citizen(role)
