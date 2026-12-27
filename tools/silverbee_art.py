"""Original orchard models and pixel art by OpenAI Codex (GPT-6).

Run tools/lunar_groves.py to rebuild these along with the wood textures.
"""
from PIL import ImageDraw
from grove_paint import blank, boards, edge, grain, ramp, stamp, store, PAINT, GOLD, SIDES
from lunar_residents import Atlas, bitmap
from lunar_masonry import model, part
from wayfarer import A, J, M, save

WOOD = "milkglass_pear"
BARK, P, LEAF, PEAR = PAINT[WOOD]
PLATE = ramp("182342 244270 36758f 62a6ad 9ccbc3 cfe1c9 f4f0d9 fffff7")
FILL = ramp("632939 97383a bc4e39 e87938 f49433 ffba48 ffdb70 fff5b6")


def bee(dusted):
    a = Atlas(128)
    ink = dict(k="#19182e", n="#262447", v="#424269", b="#67729b", s="#99b4c6", i="#74d5da",
               p="#c9f1de", w="#fff9dc", o="#ac5036", c="#e07a36", g="#ffbb4b", y="#ffe282")
    def face(d,f,w,h):
        if f=="front":
            bitmap(d,["vgyyygv","kkgygkk","pwvovwp","ibnknbi","nkvvvkn","voowcov"],ink)
        elif f in ("left","right"):
            rows=["vggyn","kkvgo","wkncv","ibvco","knvon","vvonn"]
            bitmap(d,[r[::-1] for r in rows] if f=="right" else rows,ink)
        elif f=="top":
            bitmap(d,["vgyyygv","ogwywgo","cggyggc","vogygov","nvcgcvn"],ink)
    def mantle(d,f,w,h):
        if f in ("left","right"):
            bitmap(d,["ywygg","gyggc","cgcoc","vovon","nvvkn","knknk"],ink)
        elif f=="top":
            bitmap(d,["ocgygco","cgywygg","ygyyygy","ogygcgo","vocoocv"],ink)
    def tail(d,f,w,h):
        if f in ("left","right"):
            rows=["vyyvpg","vggvsg","nccvpg","vogwsn","nccpgn","kookok"]
            bitmap(d,[r[::-1] for r in rows] if f=="right" else rows,ink)
        elif f in ("top","bottom"):
            bitmap(d,["vvvvvvv","gyyyygg","cgggggc","vvnwnvv","sspwpbs","ggppggc"],ink)
        elif f=="back":
            bitmap(d,["ggpyygg","cvpgpvc","nnvyvnn","nvgogvn","vcooocv","nokkkon"],ink)
    def wing(sign,rear):
        # Negative space around two swept lobes. Draw both sides on the
        # atlas so the translucent-looking veins read through the upstroke.
        rows=([".ppssb.","pwiisbb","is..pib","sb.pib.","vbipb..","nvsb..."] if rear else
              ["......ppp.","....ppwisp","..ppis..ip",".piws..pib","pwip..pis.","sib.ppib..","vbssib....","nvbb......"])
        if dusted:
            rows=([".pwysb.","pyiisgb","is..pyb","sb.pib.","vbipb..","nvsb..."] if rear else
                  ["......wyw.","....ppwgsy","..ppis.yip",".piws..pig","pwiy..pis.","sib.ppib..","vbssib....","nvbb......"])
        def draw(d,f,w,h):
            d.rectangle((0,0,w,h),fill=(0,0,0,0))
            if f not in ("top","bottom"):return
            data=rows[::-1] if (f=="bottom") ^ rear else rows
            bitmap(d,[r[::-1] for r in data] if sign<0 else data,ink)
        return draw
    a.bone("thorax").part((-3.5,-3,-2),(7,6,5),"gold",mantle)
    a.bone("head","thorax",(0,-.2,-2)).part((-3.5,-3,-5),(7,6,5),"indigo",face)
    a.bone("tail","thorax",(0,0,3)).part((-3.5,-3,0),(7,6,6),"indigo",tail)
    a.part((-2,-2,6),(4,4,1),"gold",level=3)
    for sign,name in ((1,"left"),(-1,"right")):
        a.bone(name+"_antenna","head",(sign*2,-2,-3),(20,0,sign*24))
        a.part((-.5,-3,-.5),(1,3,1),"indigo",level=1)
        a.part((-.5,-4,-.5),(1,1,1),"ice",level=5)
        a.bone(name+"_fore","thorax",(sign*2.5,-2.5,0),(0,0,0))
        a.part((0 if sign>0 else -10,-.5,-7),(10,1,8),"ice",wing(sign,False))
        a.bone(name+"_hind","thorax",(sign*2.5,-2.3,1),(0,0,0))
        a.part((0 if sign>0 else -7,-.5,0),(7,1,6),"ice",wing(sign,True))
        a.bone(name+"_legs","thorax",(sign*2,2,0),(0,0,-sign*12))
        for z in (-2,0,2):
            a.part((-.5,0,z),(1,2,1),"indigo",level=1)
            a.part((-.5,2,z+.5),(1,1,1),"gold",level=3)
        a.bone("basket",name+"_legs",(sign,1,2))
        a.part((-1,0,-.5),(2,2,2),"ice",level=5)
    if not dusted:
        save(A/"wildlife_models/silverbee.json",dict(textureSize=[128,128],parts=a.parts))
    store("silverbee_pollen" if dusted else "silverbee",a.im,"entity")


def box_art():
    # A dovetailed shelf with two shelves of cheeses behind retaining slats.
    im=boards(WOOD)
    d=ImageDraw.Draw(im)
    for y in (1,8):
        d.rectangle((1,y,14,y+5),BARK[0])
        stamp(im,2,y+1,".555. .776. 64443 32221",PEAR)
        stamp(im,8,y,".666. 75554 43332 .777. 66554",FILL)
        stamp(im,1,y+4,"56545565545454 23222322232221",P)
        for x in (1,14):stamp(im,x,y+4,"7",GOLD)
    edge(d,(0,0,15,15),P[6],P[1])
    store("pear_ripening_shelf",im)
    im=boards(WOOD)
    d=ImageDraw.Draw(im)
    for y in (1,12):
        d.rectangle((0,y,15,y+1),BARK[1])
        d.line((0,y,15,y),BARK[3])
        for x in (1,14):stamp(im,x,y,"6",GOLD)
    store("silverbee_hive_side",im)
    for wild in (False,True):
        for level in range(4):
            key="silverbee_hollow" if wild else "silverbee_hive"
            tile=grain(WOOD,True) if wild else im.copy()
            d=ImageDraw.Draw(tile)
            if wild:
                stamp(tile,2,1,"....45...... ..54..44.... .53....44... 43.......4.. 4.........4. 4..........3 3..........3 3..........3 3.........32 .3.......32. .33......2.. ..32....2... ...32222....",BARK)
            else:
                d.rectangle((2,3,13,11),P[2])
                edge(d,(2,3,13,11),P[6],P[1])
            stamp(tile,4,5,"..1111.. .100001. 10000001 10000001 .100001. ..2222..",BARK)
            for i,(x,y) in enumerate(((4,4),(7,3),(10,4))):
                stamp(tile,x,y,".6. 574 .3." if i<level else ".3. 202 .1.",FILL if i<level else BARK)
            stamp(tile,4,10,"66656566 34344332",P)
            if level==3:
                stamp(tile,5,9,".56556 476545 .54..4 .63...",FILL)
            store(key+"_front_"+str(level),tile)
    im=blank()
    for x,y in ((7,1),(3,4),(10,5),(6,8)):
        stamp(im,x,y,"..66.. .7556. 753344 642223 .4332. ..32..",FILL)
    stamp(im,1,9,"..5. .76. .54. ..3.",FILL)
    stamp(im,10,10,".5 64 73 .4",FILL)
    stamp(im,8,2,"76 6.",PLATE)
    store("silver_comb",im,"item")

def tart():
    # A scalloped blue dish, fluted crust and a fan of pear slices over
    # cream. The honey threads, pips and mint leaves live in the top map.
    im=blank()
    d=ImageDraw.Draw(im)
    for y in range(12):
        for x in range(12):
            ring=max(abs(x-5.5),abs(y-5.5))
            stamp(im,x,y,str((4+(x+y)%2) if ring>4 else 6),PLATE)
    for x in range(0,12,3):
        stamp(im,x,0,"76",PLATE)
        stamp(im,x,11,"43",PLATE)
    stamp(im,0,12,"676557675657 332432343234",PLATE)
    store("pear_tart_plate",im)
    im=blank()
    for y in range(10):
        for x in range(10):
            rim=min(x,y,9-x,9-y)
            stamp(im,x,y,str((4+(x+y)%2) if rim==0 else 2 if rim==1 else 6),FILL if rim<=1 else PEAR)
    stamp(im,1,1,"...455.. ..47765. .47765.. 4776445. 77647754 5547754. .47754.. ..544...",PEAR)
    stamp(im,2,2,"....4. ..64.. .4...5 ....4. ..54.. .4....",FILL)
    stamp(im,5,4,"..76. .653. 54.43 .326.",LEAF)
    stamp(im,0,10,"6565656565 5454545454 3232323232",FILL)
    stamp(im,0,13,"5667656675",PEAR)
    store("honey_pear_tart",im)

    parts=[]
    def course(y0,y1,width,cut,tex,v):
        lo=8-width//2
        hi=lo+width
        for x1,x2,z1,z2 in ((lo,hi,lo+cut,hi-cut),(lo+cut,hi-cut,lo,lo+cut),(lo+cut,hi-cut,hi-cut,hi)):
            faces={}
            for side in SIDES:
                if side in ("up","down"):
                    uv=[x1-lo,z1-lo,x2-lo,z2-lo]
                else:
                    i,j=(x1,x2) if side in ("north","south") else (z1,z2)
                    uv=[i-lo,v,j-lo,v+y1-y0]
                faces[side]=dict(texture="#"+tex,uv=uv)
            parts.append(dict(faces=faces,**{"from":[x1,y0,z1],"to":[x2,y1,z2]}))
    course(0,2,12,2,"plate",12)
    course(2,5,10,2,"pie",10)
    model("honey_pear_tart",dict(plate="pear_tart_plate",pie="honey_pear_tart",particle="honey_pear_tart"),parts)


def generate(g):
    bee(False)
    bee(True)
    box_art()
    tart()
    for key in ("silverbee_hollow","silverbee_hive"):
        wild=key.endswith("hollow")
        states={}
        for level in range(4):
            name=key+"_"+str(level)
            g.parent(name,"orientable",front=key+"_front_"+str(level),
                     side=WOOD+"_log" if wild else key+"_side",
                     top=WOOD+"_log_top" if wild else WOOD+"_planks")
            for face,y in g.FACING.items():
                states[f"comb={level},facing={face}"]=g.ref(name,y)
        g.state(key,states)
        g.item(key,key+"_0")
        g.loot(key,g.drop(key,modifier=dict(type=M+"copy_state",block=J+key,properties=["comb"])))
    key="pear_ripening_shelf"
    g.parent(key,"cube_column",side=key,end=WOOD+"_planks")
    for name in (key,"honey_pear_tart"):
        g.state(name,{"":g.ref(name)})
        g.item(name)
        g.loot(name)
    g.item("silver_comb",flat=True,standalone=True)
    g.tags("block",[key,"silverbee_hive","silverbee_hollow"],"mineable/axe")
    g.tags("block",["silverbee_hollow"],"logs")
    g.recipe(key,key,3,["PPP","S S","PPP"],P=J+WOOD+"_planks",S=M+"stick")
    g.recipe("silverbee_hive","silverbee_hive",1,["PPP"," C ","PPP"],C=J+"silver_comb",P=J+WOOD+"_planks")
    g.recipe("honey_pear_tart","honey_pear_tart",1,None,C=J+"silver_comb",F=J+"moon_pear",
             D=J+"crescent_cream_wedge",W=M+"wheat")
    g.NAMES["entity.jugcraft.silverbee"]="Silverbee"
    g.NAMES.update({"district.jugcraft."+k:v for k,v in {
        "bee_out":"Comb %s/3. A silverbee is out gathering pollen. Nearby green pears ripen faster.",
        "bee_blocked":"Comb %s/3. Leave open air in front of the hive entrance.",
        "bee_clover":"Comb %s/3. Grow silver clover within six blocks. Let it flower and leave an open flight path above it.",
        "bee_wait":"Comb %s/3. Check the colony again in a moment.",
        "comb_taken":"Two silver combs. Bake a honey pear tart, or start another colony with pear planks."
    }.items()})
