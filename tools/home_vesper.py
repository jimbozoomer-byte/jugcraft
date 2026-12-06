"""The Vesper Garden. Eight night flowers in relief, mosaic, blown glass and fresh stems."""
import math
from home_art import model,paint,palette,noise
from blush_art import bar as b,disk
from home_oriel import ring,star,sphere

W,G,B,P,H,S,E,J,Y,I="walnut gilt bronze cream honey slate chalk jade butter iron".split()
D,L,M,A,T,V,F,U,C,R,Q,K,Z="vg_fir vg_leaf vg_mint vg_lily vg_iris vg_plum vg_flax vg_ice vg_clay vg_wine vg_ink vg_soil vg_gold".split()
COLORS={
 D:"10282c 183834 244940 306154 487964",L:"27421f 486335 638448 8ca259 b8c777",
 M:"277567 43967d 61ae91 95ceb0 c6e6be",A:"a78a98 c6b4b0 e5d9cb f7edda fffdea",
 T:"493976 624b91 8061b0 ad8bda dac3f8",V:"3e203e 57315c 783f76 99578a c579b0",
 F:"927252 b1986c ccb788 decf9f f8e5b9",U:"53869e 78afc9 a8d0dc d5f0ec f6fffb",
 C:"73382d 9e4a35 c06947 da8960 efa477",R:"52203c 782543 963856 c84e69 f77981",
 Q:"19182c 27273e 35364f 454866 636681",K:"302024 442e2c 573b36 644334 835642",
 Z:"9e6224 c78537 e3a54b ffd269 fff4ad"}
# shape, accent, core, name as printed in the herbarium
SPECIES={
 "stolas_starflower":("star",T,A,"Stolas Starflower"),
 "witchglass_orchid":("orchid",V,A,"Witchglass Orchid"),
 "ravenquill_lupine":("spire",Q,T,"Ravenquill Lupine"),
 "eclipse_camellia":("rose",R,Z,"Eclipse Camellia"),
 "astral_verbena":("spray",U,E,"Astral Verbena"),
 "inkvein_helleborine":("cups",F,V,"Inkvein Helleborine"),
 "violet_lanternbloom":("lantern",V,T,"Violet Lanternbloom"),
 "amethyst_mourningbell":("bells",T,A,"Amethyst Mourningbell")}
DESIGNS=[]
for key,(_,_,_,title) in SPECIES.items():
    for prefix,suffix,recipe in [
        ("press","Herbarium Frame","paper stick"),("tile","Mosaic","quartz green_dye"),
        ("shade","Pendant","glass glowstone_dust copper_ingot")]:
        DESIGNS.append((prefix+"_"+key,title+" "+suffix,"jugcraft:"+key+" "+recipe))
DESIGNS.extend([
 ("reader","Garden Light Reader","daylight_detector flower_pot copper_ingot"),
 ("manual","Styx’s Field Lectern","book fern copper_ingot"),
 ("arch","Palm House Fanlight","green_dye glass honeycomb"),
 ("pane","Lily Lattice Window","green_dye glass quartz"),
 ("skylight","Sunburst Ceiling Light","glowstone green_dye quartz"),
 ("star","Night Garden Compass Tile","quartz green_dye compass"),
 ("vine","Climbing Leaf Frieze","green_dye quartz vine"),
 ("checker","Ivory and Fir Check","green_dye quartz calcite"),
 ("column","Fluted Garden Column","green_dye stone_bricks copper_ingot"),
 ("base","Garden Column Plinth","green_dye stone_bricks smooth_stone"),
 ("crown","Gilded Palm Capital","green_dye stone_bricks gold_nugget"),
 ("trellis","Open Diamond Trellis","green_dye bamboo copper_ingot"),
 ("climber","Flowering Diamond Trellis","green_dye bamboo flowering_azalea"),
 ("rail","Winter Garden Baluster","green_dye iron_bars copper_ingot"),
 ("gatepost","Acorn Fence Post","green_dye iron_bars gold_nugget"),
 ("sconce","Lily Wall Sconce","green_dye lantern gold_nugget"),
 ("beacon","Acorn Pier Light","green_dye lantern glass_pane"),
 ("bench","Potting Counter","green_dye spruce_planks flower_pot"),
 ("drawer","Seed Drawers","green_dye barrel wheat_seeds"),
 ("cabinet","Herbarium Cabinet","green_dye barrel paper fern"),
 ("rack","Clay Pot Shelf","green_dye spruce_planks brick"),
 ("desk","Garden Writing Table","green_dye spruce_planks feather"),
 ("seat","Bentwood Garden Chair","green_dye spruce_planks white_wool"),
 ("tea","Bistro Table","green_dye iron_nugget quartz_slab"),
 ("stand","Fern Pedestal","green_dye spruce_planks fern"),
 ("stool","Low Rush Stool","green_dye spruce_planks wheat"),
 ("sink","Copper Potting Sink","green_dye copper_ingot cauldron"),
 ("grille","Garden Drain Grate","green_dye copper_ingot iron_bars stone"),
 ("fountain","Lily Fountain Bowl","green_dye prismarine_shard quartz_slab"),
 ("jet","Fountain Crown","green_dye prismarine_shard glass"),
 ("basin","Bird Bath","green_dye prismarine_shard brick"),
 ("can","Mint Watering Can","green_dye copper_ingot iron_nugget"),
 ("mister","Blue Glass Plant Mister","green_dye glass_bottle gold_nugget copper_ingot"),
 ("tools","Potting Tools","green_dye stick iron_ingot"),
 ("pots","Stack of Clay Pots","green_dye brick flower_pot"),
 ("soil","Open Compost Sack","green_dye dirt string"),
 ("seeds","Illustrated Seed Packets","green_dye paper wheat_seeds"),
 ("tray","Sprouting Seed Tray","green_dye wheat_seeds spruce_slab"),
 ("labels","Pot Label Bundle","green_dye paper bamboo"),
 ("twine","Garden Twine Reel","green_dye string bamboo"),
 ("basket","Woven Cutting Basket","green_dye wheat azalea"),
 ("cloche","Bell Jar Fern","green_dye fern glass"),
 ("terrarium","House Moss Terrarium","green_dye moss_block glass"),
 ("palm","Dwarf Fan Palm","green_dye jungle_sapling flower_pot"),
 ("ivy","Trailing Ivy Urn","green_dye vine flower_pot"),
 ("citrus","Little Orange Tree","green_dye orange_dye flower_pot"),
 ("topiary","Spiral Box Topiary","green_dye oak_leaves flower_pot"),
 ("lily","Pond Lily Planter","green_dye lily_pad flower_pot"),
 ("cactus","Desert Dish Garden","green_dye cactus flower_pot"),
 ("fern","Maidenhair Fern","green_dye fern flower_pot"),
 ("pressboard","Walnut Flower Press","green_dye paper oak_slab"),
 ("loupe","Brass Reading Lens","green_dye spyglass paper"),
 ("journal","Watercolour Field Notes","green_dye book pink_dye"),
 ("palette","Paint Tin and Brushes","green_dye bowl blue_dye"),
 ("drying","Hanging Herb Bundles","green_dye string fern"),
 ("fan","Ventilation Wheel","green_dye copper_ingot feather"),
 ("rain","Rain Gauge","green_dye glass_pane bucket"),
 ("dial","Garden Sundial","green_dye clock quartz_slab"),
 ("lunar","Moon Phase Teaching Model","green_dye clock amethyst_shard")])
BULK=set("arch pane skylight star vine checker column base crown trellis climber rail grille".split())
WOOD=set("manual trellis climber bench drawer cabinet rack desk seat stand stool tools soil seeds tray labels twine basket pressboard journal palette drying".split())
STORAGE={"drawer","cabinet"}
LIGHT={"arch":7,"pane":7,"skylight":14,"sconce":13,"beacon":14}
LIGHT.update({"shade_"+k:13 for k in SPECIES})
CATALOG={"vesper_"+k:(name,r,"axe" if k in WOOD or k.startswith("press_") else "pickaxe",
                     4 if k in BULK or k.startswith("tile_") else 1,"facing") for k,name,r in DESIGNS}
MESSAGES={
 "tip":"Crouch and speak to Styx with an empty hand for a garden and night sky lesson.",
 "behind":"Grow one of Styx’s flowers directly behind this reader at the same height. Face the dial away from the plant.",
 "growing":"%s  •  Stage %s of 3  •  Growth light %s / 15. Light 9 or higher allows natural growth. Bone meal advances one stage.",
 "mature":"%s  •  In bloom  •  Growth light %s / 15. Use bone meal on the plant for another cutting.",
 "tall":"Ravenquill Lupine  •  Leave two blocks of space. Bone meal on the plant gives another cutting."}

def ramp(m):
    return [tuple(bytes.fromhex(v)) for v in COLORS[m].split()] if m in COLORS else palette(m)

def stem(k,x=8,y=0,z=8,scale=1,flat=False):
    shape,m,n,_=SPECIES[k]
    o=[]
    def p(u,v,w,dx,dy,dz,mat):
        if flat:w,dz=.16*w,.18*dz
        o.append(b(x+u*scale,y+v*scale,z+w*scale,dx*scale,dy*scale,dz*scale,mat))
    h=8 if shape in ("spire","spray","cups") else 7
    p(0,0,0,.44,h,.43,D)
    for s in (-1,1):
        f=2+.6*s
        p(.55*s,f,0,1,.47,.6,L)
        p(1.25*s,f+.4,0,1.2,.65,.76,L)
        p(2*s,f+1,0,.53,.64,.49,M)
    if shape=="star":
        for i in range(4):
            a=math.pi*i/2
            for j in range(2):
                p(math.cos(a)*(1+j),h-.46+math.sin(a)*(1+j),0,1 if j==0 else .61,1,.64,m if j==0 else T)
        p(0,h-.55,-.43,1.22,1.22,.61,n)
    elif shape=="orchid":
        for s in (-1,1):
            p(.85*s,h-.54,0,1.42,1.5,.96,T)
            p(1.58*s,h+.63,0,.9,1.36,.76,m)
            p(1.02*s,h-.95,-.42,.94,.6,.63,m)
        p(0,h-.67,0,.73,2.18,.66,V)
        p(0,h-.88,-.47,1,1,.6,n)
    elif shape=="spire":
        for i in range(9):
            t=1-i*.067
            s=1 if i%2 else -1
            p(0,h-3+i*.63,0,.34,.72,.35,D)
            p(s*.57*t,h-3+i*.63,0,1.16*t,.8,.98*t,m if i<4 else n)
            p(s*.88*t,h-2.52+i*.63,-.32,.34*t,.36,.36,A)
    elif shape=="rose":
        for i in range(8):
            a=math.pi*i/4
            p(math.sin(a)*1.13,h+math.cos(a)*1.13-.57,.06,1.15,1.18,1.13,m)
        p(0,h-.94,-.44,1.97,1.9,.68,V)
        p(0,h-.46,-.8,.96,.93,.23,n)
    elif shape in ("spray","cups"):
        for i,(u,v) in enumerate(((-1.45,-1.2),(1.4,-.47),(0,.94))):
            p(u*.5,h+v-1,0,abs(u)+.23,.26,.33,L)
            p(u,h+v-1,0,.25,1.45,.31,L)
            for s in (-1,1):
                p(u+s*.51,h+v-.29,0,.52,.97,.63,m)
                p(u,h+v-.26+.57*s,0,.68,.62,.69,m)
            p(u,h+v-.17,-.39,.52,.53,.31,n)
    else:
        for s in (-1,1):
            v=h+.42*s
            p(s*.79,v,0,1.6,.31,.35,D)
            p(1.53*s,v-.49,0,.31,.7,.32,D)
            p(1.53*s,v-1.65,0,1.54,1.42,1.41,m)
            if shape=="bells":p(1.53*s,v-1.76,0,1.95,.36,1.76,n)
            else:p(1.53*s,v-1.4,-.72,.9,.88,.14,T)
            p(1.53*s,v-2,0,.51,.4,.54,Z)
    return o

def pixel(k,x,y):
    dx,dy=x-15.5,y-15.5
    u,v=abs(dx),abs(dy)
    r=math.hypot(dx,dy)
    a=math.atan2(dx,-dy)
    edge=15.5-max(u,v)
    def tint(m,i=2):
        pal=ramp(m)
        return pal[min(len(pal)-1,max(0,i+(noise(x//2,y//2)>82)-(noise(x,y)<12)))]
    if edge<1:return tint(D,0)
    if edge<2:return tint(Z,1)
    if k.startswith("tile_"):
        kind,m,n,_=SPECIES[k[5:]]
        count=dict(star=4,orchid=3,spire=9,rose=8,spray=5,cups=6,lantern=7,bells=2)[kind]
        if abs(u+v-20)<.7:return tint(M)
        if min(u,v)>11:return tint(Z if u==v else L)
        if r<2.7:return tint(n)
        t=(1+math.cos(a*count))*.5
        if r<4+t*7:return tint(m,1 if r<5 else 3)
        if r<4.9+t*7:return tint(F,4)
        if abs(r-12)<.6:return tint(Z)
        return tint(D)
    if k=="checker":return tint(A if dx*dy>0 else D)
    if k=="vine":
        y0=dy-4*math.sin(x*math.pi/8)
        if abs(y0)<1:return tint(Z)
        if abs(y0)<7 and abs((x+y0)%8-4)<2:return tint(M)
        return tint(D)
    if k in ("star","skylight"):
        if r<3:return tint(A,4)
        if abs(r-12)<.8 or r<4+8*max(0,math.cos(a*8)):return tint(Z,3)
        return tint(U if k=="skylight" else Q)
    if k=="reader":
        if abs(dx+dy*.6)<1 and -9<dy<2:return tint(R)
        if r<2 or abs(r-12)<1:return tint(Z)
        if r<11:
            if dy<0 and r>8 and math.cos(a*16)>.64:return tint(Q)
            return tint(F,4)
        return tint(D)
    # Paired lead lines and an Art Nouveau lily.
    if k=="arch":
        d=math.hypot(dx,31-y)
        if abs(d-13)<1 or u<1 or abs(u-(31-y)*.5)<1 or abs(u-(31-y)*1.5)<1:return tint(D)
        return tint(Z if d<13 else M if d<22 else U,3)
    if abs(u+v-13)<1 or u<1 and dy>0:return tint(D)
    if r<2:return tint(Z)
    if r<3+7*max(0,math.cos(3*a)):return tint(A,4)
    if dy>2 and abs(dy+u-11)<2:return tint(L)
    return tint(U if u+v<13 else M)

def paintings():
    out={}
    for m in COLORS:
        p=ramp(m)
        out[m]=paint(16,lambda x,y:p[1+(noise(x,y)>18)+(noise(x//3,y//3)>69)])
    for k in "arch pane star skylight vine checker reader".split()+["tile_"+k for k in SPECIES]:
        out["vesper_"+k]=paint(32,lambda x,y:pixel(k,x,y))
    return out

def pot(x,y,z,r=3,h=4,m=C):
    return (disk(x,y,z,r*.75,h*.45,m)+disk(x,y+h*.45,z,r*.88,h*.34,m)
            +disk(x,y+h*.79,z,r,h*.21,m)+disk(x,y+h,z,r*.77,.055,K))

def leaf(x,y,z,s=1,t=1,m=L):
    return [b(x+s*t*(i+.4),y+i*.64*t,z,t*1.1,t*.77,t*(.67 if i==2 else 1.1),m) for i in range(3)]

def architecture():
    o={k:[b(8,0,8,16,16,16,"vesper_"+k)] for k in
       "arch pane star skylight vine checker".split()+["tile_"+k for k in SPECIES]}
    for i,(k,(shape,m,n,_)) in enumerate(SPECIES.items()):
        o["press_"+k]=[b(8,.4,15.2,12,15.2,1.6,W),b(8,1,14.3,11,14,.26,G),
            b(8,1.23,14.12,10.56,13.54,.22,A),b(8,2,13.84,6,.19,.18,B),
            b(8,1.68,13.84,3,.12,.18,B)]+stem(k,8,3.18,13.67,1,True)
        # Different silhouettes read across the greenhouse even after dusk.
        length=(3,4,2,4,3,4,2,3)[i]
        o["shade_"+k]=parts=disk(8,15.38,8,2,.62,D)+[b(8,15.38-length,8,.71,length,.71,G)]
        top=15.38-length
        parts+=disk(8,top-.64,8,1.6,.64,G)
        profiles=((2,3,4,3,2),(2,2,3,4,5),(2,2,2,2,2,3,3,3),
                  (3,4,5,5,4,3),(2,4,3,4,2),(2,4,4,3,2,1),(2,3,3,3,3,3,2),(2,2,3,3,4,5))
        profile=profiles[i]
        for j,r in enumerate(profile):
            parts+=disk(8,top-1.64-j,8,r,1,n if j==len(profile)-1 else m)
            for s in (-1,1):
                parts.append(b(8+s*(r-.32),top-1.64-j,8,.34,1,.55,G))
            parts.append(b(8,top-1.64-j,8-r,.68,1,.14,A if j%3 else Z))
        parts+=disk(8,top-len(profile)-1.28,8,min(2.2,profile[-1]),.64,Z)
    o["column"]=[b(8,0,8,10,16,10,D)]
    for s in (-1,1):
        for d in (-3,0,3):
            o["column"]+=[b(8+5*s,0,8+d,1,16,1.6,M),b(8+d,0,8+5*s,1.6,16,1,M)]
    for k in ("base","crown"):
        o[k]=[b(8,0,8,10,16,10,D)]
        for h,w,t,m in ((0,16,4,D),(4,15,1,G),(5,14,3,D),(8,12,1,M)):
            o[k].append(b(8,h if k!="crown" else 16-h-t,8,w,t,w,m))
        if k=="crown":
            for s in (-1,1):o[k]+=leaf(8,3,2.7,s,1.5,Z)+leaf(8,3,13.3,s,1.5,Z)
    # The garden beacons sit on the cap. Set an acorn into each face so the
    # motif remains visible with a lamp above or a railing against either side.
    post=o["gatepost"]=[]
    for h,w,t,m in ((0,16,1.5,D),(1.5,13,.5,G),(2,12,1,M),(3,10,10,D),
                    (13,12,.65,G),(13.65,14,1.35,M),(15,16,1,D)):
        post.append(b(8,h,8,w,t,w,m))
    for sx in (-1,1):
        for sz in (-1,1):
            post.append(b(8+sx*5,3,8+sz*5,.85,10,.85,M))
        for y,w,h,m in ((4.4,1,1,G),(5.4,3,1,Z),(6.4,4,2,Z),
                        (8.4,5,1,B),(9.4,4,.8,G),(10.2,1,1.4,B)):
            post.extend((b(8+sx*5.24,y,8,.48,h,w,m),b(8,y,8+sx*5.24,w,h,.48,m)))
    o["rail"]=[b(8,0,8,16,1,3,D),b(8,13,8,16,2,3,D),b(8,15,8,16,.75,3.1,G)]
    for x in (2,6,10,14):o["rail"]+=[b(x,1,8,.8,12,.8,D),b(x,7,8,1.66,2,1.66,M)]
    o["trellis"]=[b(8,y,8,16,.65,1.1,D) for y in (.1,15.25)]
    for s in (-1,1):
        for i in range(15):
            o["trellis"].append(b(8+s*(i-7),i+.14,8+s*.28,1.42,1.47,.53,H))
        o["trellis"].append(b(8+7.55*s,0,8,.83,16,1.4,D))
    o["climber"]=o["trellis"][:]
    for i in range(6):
        x,y=(2+i*2,1+i*2.27)
        o["climber"]+=leaf(x,y,7,1 if i<4 else -1,1.14,M if i%2 else L)
        o["climber"]+=[b(x,y+.3,6.43,2,1.63,.85,T),b(x,y+.72,5.96,.78,.74,.22,A)]
    o["sconce"]=[b(8,1,15,4,6,2,D),b(8,3,10,1.1,1,9,G),b(8,4,6,.92,3,.92,G)]+disk(8,7,6,2,.9,D)
    for i in range(4):o["sconce"]+=disk(8,7.9+i,6,1.7+i*.58,1,A if i>1 else Z)
    o["beacon"]=disk(8,0,8,4,.95,D)+disk(8,.95,8,2,2.12,G)+sphere(8,7,8,4,Z)+disk(8,10,8,4.25,1,D)+disk(8,11,8,3,1,M)+[b(8,12,8,1,2,1,G)]
    return o

def table(top,legs,height=16,w=16,d=16,t=1.3,inset=1.35):
    return [b(8,height-t,8,w,t,d,top)]+[b(8+s*(w/2-inset),0,8+r*(d/2-inset),1.63,height-t,1.63,legs) for s in (-1,1) for r in (-1,1)]

def fittings():
    o=architecture()
    o["bench"]=table(H,D)+[b(8,3,8,14,.83,14,D),b(8,12,8,14,2.7,14,D)]
    o["desk"]=table(W,D)+[b(8,12,8,14,2.7,14,D),b(8,13,1,3,.52,.45,G)]
    for k in STORAGE:
        o[k]=[b(8,0,8.4,16,16,15.2,D)]
        for row in range(4 if k=="drawer" else 2):
            for x in (4.4,11.6):
                h=3.56 if k=="drawer" else 7.15
                y=.8+row*h
                o[k]+=[b(x,y,.53,6.92,h-.22,.57,W),b(x,y+.41*h,.22,2.4,.72,.35,G)]
    o["rack"]=[b(8,0,15,16,16,1.9,D)]
    for y in (0,7.6):
        o["rack"].append(b(8,y,8,16,.86,16,H))
        for x in (3.3,8,12.7):o["rack"]+=pot(x,y+.86,9,2.1,3.6)
    o["seat"]=table(H,D,9.2,12,12)+[b(8,9.2,13,11,1,.8,D),b(8,15,13,12,1,1,D)]
    for x in (3,5.5,8,10.5,13):o["seat"].append(b(x,10.2,13,.67,4.8,.67,D))
    o["stool"]=table(F,W,6.2,10,10,1.9)
    for k,h,m in (("stand",16,D),("tea",13,A)):
        o[k]=disk(8,0,8,5,1.2,D)+disk(8,1.2,8,3,1,G)+disk(8,2.2,8,1.6,h-4.4,D)+disk(8,h-2.2,8,4,.7,G)+disk(8,h-1.5,8,7.75,1.5,m)
    o["sink"]=[b(8,0,8,15,10,15,D),b(8,10,8,16,2,16,B),b(8,12,8,13,.08,12,U),
               b(8,12,15,.8,3,.8,G),b(8,15,13,.8,.77,4.8,G),b(8,14,11,.8,1,.8,G)]
    o["grille"]=[b(8,0,8,16,15,16,Q)]
    for x in range(1,16,2):o["grille"].append(b(x,15,8,1,1,16,B))
    for k,h,r in (("fountain",16,7.95),("basin",10,6)):
        o[k]=disk(8,0,8,5,1,D)+disk(8,1,8,2,h-4,D)+disk(8,h-3,8,r-.6,1,G)+disk(8,h-2,8,r,1.93,D)+disk(8,h-.07,8,r-.68,.07,U)
    o["jet"]=disk(8,0,8,2,7,D)+disk(8,7,8,5,1,G)+disk(8,8,8,4.8,.21,U)+disk(8,8.21,8,1.6,2,M)+sphere(8,11,8,1.3,Z)
    for s in (-1,1):
        o["jet"]+=[b(8+4*s,0,8,.48,8,.48,U),b(8,0,8+s*4,.48,8,.48,U)]
    return o


def plants(o):
    for k in ("palm","ivy","citrus","topiary","lily","cactus","fern"):
        o[k]=pot(8,0,8,5 if k in ("lily","cactus") else 3.7,3 if k in ("lily","cactus") else 4,D if k in ("ivy","lily","topiary") else C)
    for k in ("palm","citrus","topiary"):
        o[k].append(b(8,4,8,.94,8,.94,W))
    for i in range(8):
        a=i*math.pi/4
        x,z=math.cos(a),math.sin(a)
        m=L if i%2 else M
        for j in range(1,6):
            w=1.54 if j<5 else .98
            o["palm"].append(b(8+x*j*1.21,11+j*(1.23-.22*j)+i%2,8+z*j*1.21,w,1.49,w,m))
            o["fern"].append(b(8+x*j,4+j*(1.75-.22*j)+i%2,8+z*j,w,1.45,w,m))
        o["ivy"]+= [b(8+x*j,4+j*.18,8+z*j,1.61,1.44,1.61,m) for j in range(5)]
        o["ivy"].append(b(8+4*x,2+i%3,8+4*z,.67,3-i%3,.67,D))
        o["ivy"].append(b(8+4*x,1.2+i%3,8+4*z,1.5,1.32,1.5,m))
        o["citrus"].append(b(8+x*2.26,8+i%3,8+z*2.26,3.4,4.37,3.4,L if i%3 else D))
        o["citrus"].append(b(8+x*4,8.4+i%3,8+z*4,1.31,1.49,1.31,"mc_orange_concrete"))
    o["citrus"]+=disk(8,13,8,2.83,2,L)
    for i in range(24):
        r=2.75-i*.085
        o["topiary"].append(b(8+r*math.cos(i*.45),5+i*.37,8+r*math.sin(i*.45),2.35,1.85,2.35,L if i%4 else D))
    o["lily"]+=disk(8,3.08,8,4,.14,U)+disk(7.65,3.23,8,2.5,.2,L)
    for i in range(6):
        a=i*math.pi/3
        o["lily"].append(b(8+math.cos(a),3.43,8+math.sin(a),.92,1.52,.92,A))
    o["lily"].append(b(8,3.43,8,.95,1.15,.95,Z))
    for x,z,h,m in ((6,7,4,L),(10,8,7,M),(7,10,2,D)):
        o["cactus"]+=disk(x,3,z,1.14,h,m)+[b(x,3+h,z,1.32,.86,1.23,R),b(x,3+h+.86,z,.5,.43,.5,Z)]
        for y in range(4,3+h,2):o["cactus"].append(b(x,y,z-1.13,.36,.29,.22,F))
    for k in ("cloche","terrarium"):
        o[k]=[b(8,0,8,10,1,10,D),b(8,1,8,9,.72,9,K)]
        o[k]+=leaf(8,1.72,8,1,1.2)+leaf(8,1.72,8,-1,1,M)+[b(8,1.72,8,.5,4,.5,D)]
        o[k]+=leaf(8,4.1,8,1,.92,M)+leaf(8,5,8,-1,.86)
        for x in (3.55,12.45):
            for z in (3.55,12.45):o[k].append(b(x,1,z,.35,9,.35,G if k=="terrarium" else U))
            o[k].append(b(x,10,8,.4,.41,9.28,U))
            o[k].append(b(8,10,x,9,.41,.4,U))
        for i in range(4):
            h=10.41+i
            for s in (-1,1):
                o[k].append(b(8+s*(3.92-i),h,8,1.14,1,9 if k=="terrarium" and i==3 else .51,G))
                if k=="cloche":o[k].append(b(8,h,8+s*(3.92-i),.5,1,1.14,U))
                else:
                    for z in (3.55,12.45):o[k].append(b(8+s*(3.92-i),h,z,1.14,1,.5,U))
        if k=="cloche":o[k]+=disk(8,14.41,8,1.5,.45,G)+[b(8,14.86,8,1,1,1,G)]
        else:o[k]+=[b(8,14.41,8,1,.6,9.34,G)]
        for i in range(3):o[k].append(b(5.2+i*.55,7+i*.63,3.57,.49,.64,.15,U))
    o["basket"]=disk(8,0,8,5,3.1,H)+disk(8,3.1,8,5.36,.62,F)+ring(8,5.65,8,4.68,H)
    o["basket"]+=stem("astral_verbena",6.6,3.72,6,.72)+stem("witchglass_orchid",9.4,3.72,6.5,.8)
    o["drying"]=[b(8,15,8,15,1,1,W)]
    for i,m in enumerate((L,T,R)):
        x=3+i*5
        o["drying"].append(b(x,10,8,.45,5,.45,F))
        o["drying"].append(b(x,7,8,1.3,3,.78,L))
        o["drying"].append(b(x,9,8,1.5,.51,.88,F))
        for dx in (-1,0,1):o["drying"].append(b(x+dx,3+abs(dx),8,1.1,4.6-abs(dx),1.65,m))

def supplies(o):
    o["reader"]=[b(8,0,8,11,1,6,D),b(8,1,8,2,3,2,G),b(8,4,8,11,11,3,{"*":D,"north":"vesper_reader!"})]
    o["manual"]=disk(8,0,8,5,1.2,D)+disk(8,1.2,8,2,8,D)+disk(8,8.1,8,2.2,.56,G)+[b(8,9.2,8,14,1,11,W)]
    for s in (-1,1):
        o["manual"].append(b(8+s*3.15,10.2,8,6,.64,9,A))
        for j in range(5):o["manual"].append(b(8+s*3.15,10.84,6+j,4 if j<4 else 2,.07,.22,Q))
    o["manual"]+=star(8,6,6,.41,Z)+[b(8,10.21,4,.6,.38,3,R)]
    o["can"]=disk(8,0,8,3.25,5.4,M)+disk(8,5.4,8,3.35,.52,G)+disk(8,5.92,8,1.6,.1,Q)
    for i in range(5):o["can"].append(b(11+i,1.4+i*1.02,8,1,1.65,1.25,M))
    o["can"]+=[b(15,7.13,8,1.9,.72,1.98,G),b(8,5.92,5.4,.77,3,.77,D),b(8,5.92,10.6,.77,3,.77,D),
               b(8,8.92,8,.77,.76,6,D),b(3.6,1,8,3,.62,.73,G),b(3.6,5,8,3,.62,.73,G),b(2.3,1,8,.62,4.6,.73,G)]
    o["mister"]=disk(8,0,8,2,.54,G)+sphere(8,2.8,8,2.6,U)+disk(8,5,8,1.3,.69,G)
    o["mister"]+=[b(8,5.69,8,.7,2.3,.7,G),b(8.6,6.4,8,5,.47,.48,G),b(8,7.99,8,2,.38,1,G)]+sphere(5,6.6,8,1.45,Q)
    o["tools"]=pot(8,0,8,3,4)
    for x in (6.4,9.6):o["tools"].append(b(x,4,8,.72,4,.72,W))
    o["tools"]+=[b(6.4,8,8,2.3,2.7,.52,I),b(6.4,10.7,8,1,.74,.52,I),b(9.6,8,8,2.37,.47,.45,G)]
    for x in (8.6,9.6,10.6):o["tools"].append(b(x,8.47,8,.39,2.68,.44,I))
    o["pots"]=[]
    for x,n in ((4.8,2),(11.2,4)):
        for i in range(n):o["pots"]+=pot(x,i*1.8,8,3,3.7)
    o["soil"]=disk(8,0,8,4,1,F)+disk(8,1,8,5,5,F)+disk(8,6,8,4.2,1,H)+disk(8,7,8,4.65,.95,F)+disk(8,7.95,8,3.85,.6,K)
    for i in range(6):o["soil"].append(b(6+i%3*1.63,8.55,7+i//3*2,.84,.36+i%3*.3,.72,W))
    o["tray"]=[b(8,0,8,14,2,10,W),b(8,2,8,13,.13,9,K)]
    for x in (3.7,8,12.3):
        for z in (5.8,10.2):
            o["tray"]+=[b(x,2.13,z,.31,1.8,.31,L)]+leaf(x,3.25,z,1,.53)+leaf(x,3.6,z,-1,.45,M)
    o["seeds"]=[b(8,0,8,14,2.5,6,W)]
    for i,m in enumerate((T,R,Z)):
        x=3.72+i*4.27
        o["seeds"]+=[b(x,2.5,8,4.16,5.4,.64,F),b(x,6.92,7.62,3.9,.62,.17,m),b(x,3.14,7.62,.29,1.94,.17,L)]
        o["seeds"]+=star(x,5.37,7.54,.31,m)
    o["labels"]=[b(8,0,8,7,2,4,D)]
    for i in range(4):
        x=5.6+i*1.59
        o["labels"]+=[b(x,2,8,.67,2+i%2,.57,H),b(x,4+i%2,8,1.4,2,.57,A),b(x,5+i%2,7.68,.92,.14,.17,Q)]
    o["twine"]=disk(8,0,8,3,.54,W)+disk(8,.54,8,2.1,4,F)+disk(8,4.54,8,3,.54,W)
    for y in range(1,5):o["twine"]+=disk(8,y,8,2.24,.22,H)
    o["twine"].append(b(11,.01,8,5,.22,.3,F))
    o["pressboard"]=[b(8,y,8,11,1,9,m) for y,m in enumerate((W,F,A,F,W))]
    for x in (3,13):
        for z in (4,12):o["pressboard"]+=[b(x,5,z,.52,2,.52,I),b(x,6.4,z,1.42,.4,.62,G)]
    o["loupe"]=disk(8,0,8,4,.68,W)+[b(8,.68,8,.61,3,.61,G)]+ring(8,7,8,3.55,G)+[b(5.28,8,8,.43,.9,.4,U)]
    o["journal"]=[b(8,0,8,13,.37,9,D)]
    for s in (-1,1):o["journal"].append(b(8+3.08*s,.37,8,5.96,.32,8.65,A))
    for j in range(6):o["journal"].append(b(11,.69,5+j,4 if j%2 else 3,.08,.19,Q))
    o["journal"]+=[b(5,.69,8,.25,.11,4,L),b(5,.69,9,2,.11,.42,M),b(5,.69,6,2,.11,1.6,T),b(5,.8,6,.69,.06,.62,Z)]
    o["palette"]=[b(6,0,8,8,.6,6,I),b(6,.6,8,7.65,.17,5.6,A)]+pot(12.6,0,8,2,3,D)
    for i,m in enumerate((R,Z,L,M,T,V)):o["palette"].append(b(4+i%3*2,.77,7+i//3*2,1.63,.19,1.66,m))
    for i,m in enumerate((R,M,T)):
        o["palette"]+=[b(11.8+i*.74,3,8,.31,4+i,.31,H),b(11.8+i*.74,7+i,8,.4,1,.4,m)]
    o["fan"]=ring(8,8,8,6.73,G)+[b(8,7,8,2,2,2,D)]
    for i in range(4):
        for j in range(6):
            a=i*math.pi/2+j*.12
            o["fan"].append(b(8+(j+1)*math.cos(a),7+(j+1)*math.sin(a),8,1.71,2,1.34,M))
    o["rain"]=disk(8,0,8,3,.72,D)+disk(8,.72,8,1.31,8,U)+disk(8,8.72,8,2,.36,G)
    for j in range(7):o["rain"].append(b(8,1.3+j,6.66,.74 if j%2 else 1.4,.14,.22,Q))
    o["dial"]=disk(8,0,8,6,1.22,G)+disk(8,1.22,8,5.56,.22,Q)
    for i in range(12):
        a=i*math.pi/6
        o["dial"].append(b(8+4.6*math.cos(a),1.44,8+4.6*math.sin(a),.46,.14,.46,Z))
    for i in range(5):o["dial"].append(b(8,1.44,6+i,.53,1+i,.95,G))
    o["lunar"]=disk(8,0,8,6,1,Q)+disk(8,1,8,1,3,G)+sphere(8,5.8,8,2.2,Z)
    for i in range(8):
        a=i*math.pi/4
        o["lunar"]+=[b(8+4.83*math.cos(a),1,8+4.83*math.sin(a),.3,2,.3,G)]+sphere(8+4.83*math.cos(a),3.9,8+4.83*math.sin(a),.85,A if i<4 else S)

def models():
    o=fittings()
    plants(o)
    supplies(o)
    assert set(o)=={k for k,*_ in DESIGNS}
    return {"vesper_"+k:model(v,D) for k,v in o.items()}
