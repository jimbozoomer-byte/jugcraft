"""Venusian shearers, their wares and float-fleece. Original 16-pixel material studies."""
from PIL import Image, ImageDraw
from lunar_residents import Atlas, P, bitmap
from venus_art import BARK, REED, GOLD, ROSE, LEAF, GLASS, LIGHT, STONE, tile
from martian_art import colors, store
from bellwater_art import part, model
from canal_art import icon

FLEECE = colors("403848 655569 837386 a997a0 c3b5b6 d9ceca eae2d7 fff4df")
HOCK = colors("2d2835 403445 604558 836275 9e798c b995a3 d8b7bd eacfc9")


def curl_surface(x, y, width, height):
    # Overlapping locks. Each ends in a dark hook with a brighter upstream lip.
    row = y // 5
    u, v = (x + 3*(row%2)) % 7, y % 5
    k = [[3,4,5,5,5,4,3],[4,5,6,6,5,4,4],[4,6,6,4,4,3,4],
         [3,4,5,3,5,3,3],[2,3,4,4,3,2,3]][v][u]
    if y == height-1: k -= 1
    if x in (0,width-1): k -= 1
    return FLEECE[max(0,k)]


def curls(d,face,w,h):
    for y in range(h):
        for x in range(w):
            d.point((x,y),curl_surface(x,y,w,h))


def sheep_face(d,face,w,h):
    if face=="front":
        pal=dict(zip("01234567",HOCK))|{"g":GOLD[5],"a":LEAF[5],"i":STONE[0],"w":FLEECE[6]}
        bitmap(d,["3344433","2w545w2","ga454ag","ii353ii","2234322","1234321","1223221"],pal)
    elif face in ("left","right"):
        edge=0 if face=="left" else w-1
        d.line((edge,2,edge,4),fill=STONE[0])
        d.point((edge,2),fill=LIGHT[6])


def horns(d,face,w,h):
    for y in range(h):
        for x in range(w):
            d.point((x,y),REED[[3,5,4,2][(y+x//3)%4]])


def sheep():
    P["cloud_fleece"]=["#%02x%02x%02x"%v for v in FLEECE[:7]]
    P["cloud_skin"]=["#%02x%02x%02x"%v for v in HOCK[:7]]
    a=Atlas(128)
    a.bone("body",pos=(0,13.7,.5)).part((-4,-3,-6),(8,7,13),"cloud_skin",level=4)
    a.bone("fleece",pos=(0,12.8,1))
    for side in (-1,1):
        # Twin inflatable locks with a dipped centre seam and a narrower croup.
        a.bone("lobe"+str(side),"fleece",(side*3,0,0),(0,0,side*9))
        a.part((-3,-5,-6),(6,10,13),"cloud_fleece",curls)
        a.part((-2,-4,6),(4,7,3),"cloud_fleece",curls)
    a.bone("head",pos=(0,13.6,-5.3),rot=(-5,0,0)).part((-3.5,-5.5,-5),(7,7,6),"cloud_skin",sheep_face)
    a.part((-2.5,-.5,-6),(5,3,4),"cloud_skin",level=3)
    for side in (-1,1):
        a.bone("horn"+str(side),"head",(side*2.1,-4,-1),(16,0,-side*37))
        a.part((-.8,-4,-1),(2,4,2),"orchid_fur",horns)
        a.bone("tip"+str(side),"horn"+str(side),(.2,-3.4,.4),(-48,0,side*11))
        a.part((-.65,-2.8,-.6),(1,3,2),"orchid_fur",horns,5)
        a.bone("ear"+str(side),"head",(side*2.8,-2,0),(4,side*12,-side*30))
        a.part((0 if side>0 else -3,0,-1),(3,2,2),"cloud_skin",level=4)
    a.bone("collar",pos=(0,14,-4.7)).part((-3.6,-1,-1.5),(7,2,3),"orchid_frond",level=4)
    a.bone("bell","collar",(0,1,-1.1)).part((-1,0,-1),(2,2,2),"orchid_amber",level=5)
    for idx,(x,z) in enumerate([(-2.8,-3.7),(2.8,-3.7),(-2.8,4.5),(2.8,4.5)]):
        a.bone("leg"+str(idx),pos=(x,16.6,z),rot=(-5 if idx<2 else 5,0,0))
        a.part((-1,0,-1),(2,6,2),"cloud_skin",level=3)
        a.part((-1.3,4.9,-1.6),(3,2,3),"orchid_ink",level=2)
    a.bone("tail",pos=(0,13,6.6),rot=(25,0,0)).part((-1,-1,0),(2,2,4),"cloud_skin",level=4)
    a.finish("balloon_sheep")


def cloth_and_glass():
    # One repeating orchid medallion, joined at its diagonals when multiple bolts hang together.
    cloth=Image.new("RGB",(16,16),LEAF[2]);d=ImageDraw.Draw(cloth)
    for y in range(16):
        for x in range(16):
            d.point((x,y),LEAF[2+((x//2+y)%3==0)+(min(x,15-x) in (1,))])
    pal={"x":LEAF[1],"s":LEAF[5],"p":ROSE[4],"P":ROSE[6],"h":GOLD[6],"d":GOLD[3]}
    bitmap(d,[".....ss.....","...P.ss.P...","..pPPssPPp..","...pPhhPp...","..PPphhpPP..","....pddp....",
              ".....ss.....","....ss.s....","..sss..ss...",".....ss....."],pal,2,3)
    d.line((0,1,15,1),fill=GOLD[3]); d.line((0,14,15,14),fill=GOLD[4])
    store("orchid_market_canvas",cloth)
    tile("float_fleece_tufts",lambda x,y:curl_surface(x,y,16,16))
    def piping(x,y):
        if y in (1,5,9,13):return ROSE[2 if x%4==0 else 4]
        if y in (2,6,10,14):return GOLD[4 if x%4==0 else 6]
        return FLEECE[3+(x//3+y)%3]
    tile("float_cushion_piping",piping)
    tile("perfumer_bottle",lambda x,y: [GLASS,ROSE,GOLD,LEAF][x//4][[2,6,4,3][x%4] if y%7 not in (4,5) else 5])
    tile("perfumer_wood",lambda x,y:BARK[2+int(y%5==0)+int((x//3+y//4)%4==1)+int(y in (1,14))])


def wares():
    cloth_and_glass()
    parts=[part((2,1,2),(14,6,14),"float_fleece_tufts"),
           part((1,2,1),(15,5,15),"float_cushion_piping",0,0,("float_fleece_tufts",1,1)),
           part((3,5,3),(13,7,13),"float_fleece_tufts",2,2)]
    model("floating_fleece_cushion",parts,"float_fleece_tufts")
    shelf=[part((.5,7,.5),(15.5,9,15.5),"perfumer_wood"),part((2,1,3),(14,2,13),"cloudwillow_wicker")]
    for x in (1,13):
        for z in (2,12): shelf.append(part((x,0,z),(x+2,8,z+2),"perfumer_wood"))
    for x,z,h,u in [(2,3,4,0),(6,4,3,4),(10,8,4,8),(4,10,3,12)]:
        shelf.append(part((x,9,z),(x+3,9+h,z+3),"perfumer_bottle",u,0))
        shelf.append(part((x+1,9+h,z+1),(x+2,11+h,z+2),"perfumer_bottle",u+1,0))
        shelf.append(part((x+.8,10+h,z+.8),(x+2.2,11+h,z+2.2),"cloudwillow_wicker"))
    model("orchid_perfumer_counter",shelf,"perfumer_wood")
    # A sailmaker’s bench. Draw the brass rule, chalked cutting lines and drift-blue cloth on a single work surface.
    top=Image.new("RGB",(16,16),BARK[3]);pen=ImageDraw.Draw(top)
    for y in range(16):
        for x in range(16):pen.point((x,y),BARK[2+int(y%5!=0)+int((x//4+y)%6==0)])
    pen.rectangle((2,2,11,12),fill=LEAF[3]);pen.line([(3,9),(6,6),(10,6)],fill=GLASS[6],width=1)
    pen.line((1,14,14,14),fill=GOLD[5])
    for x in range(2,15,2):pen.point((x,13),GOLD[3])
    store("riggers_cutting_mat",top)
    bench=[part((0,12,0),(16,16,16),"perfumer_wood",0,4,("riggers_cutting_mat",0,0)),
           part((1,2,2),(15,4,14),"cloudwillow_wicker"),part((2,6,2),(14,12,13),"orchid_market_canvas")]
    for x in (1,12):
        for z in (1,12):bench.append(part((x,0,z),(x+3,13,z+3),"perfumer_wood"))
    model("cloudwillow_riggers_bench",bench,"perfumer_wood")
    icon("buoyant_fleece",["................","........34......","......34553.....","....34566543....",
         "..34556666554...","..455565444653..",".34554445554453.",".45545665545444.",
         "..3456544555453.","..234455544343..","...2334434432...","....23233332....",
         ".....122332.....","......1221......","................","................"],dict(zip("01234567",FLEECE)))
