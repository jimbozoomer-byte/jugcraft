"""Public observatory. Architectural metalwork, optical assemblies and six pattern clocks."""
import math
from home_art import model,paint,noise,palette
from blush_art import bar as b,disk,cut
from home_oriel import ring,sphere,star,phase
W,D,B,G,I,S,P,A="walnut ebony bronze gilt iron slate cream butter".split()
K,C,F,L,T,R,H,O,Y="dome_iron dome_copper dome_patina dome_enamel dome_glass dome_red dome_canvas dome_oil dome_signal".split()
COLORS={
 K:"141922 242a32 323b43 414d56 596675",C:"603122 85452e ab6340 d48b59 f1ae6b",
 F:"154243 205455 317378 438789 639f93",L:"917352 b99a67 dbbe8b f2daad fff1cc",
 T:"0e243e 164568 22718a 53b4c1 a5f6db",R:"491d1c 6f2826 9e4130 c9613e e99461",
 H:"553c32 775141 986d4c b78c61 d5aa73",O:"080e1a 121b25 20252c 2a3444 394052",
 Y:"b4570e e08616 fcb232 ffdf6e fff8bf"}
PATTERNS=[
 ("full_moon","Full Moon","white_dye"),("new_moon","New Moon","black_dye"),
 ("lantern_star","Lantern Star","yellow_dye"),("winter_crown","Winter Crown","light_blue_dye"),
 ("harvest_moon","Harvest Moon","orange_dye"),("echo_comet","Echo Comet","purple_dye")]
DESIGNS=[("clock_"+k,n+" Pattern Clock","clock redstone copper_ingot "+d) for k,n,d in PATTERNS]+[
 ("plate","Riveted Iron Plate","iron_block iron_nugget black_dye"),
 ("skin","Aged Dome Cladding","waxed_oxidized_copper iron_nugget"),
 ("seam","Ribbed Copper Seam","waxed_cut_copper iron_nugget"),
 ("deck","Diamond Tread Plate","iron_ingot polished_deepslate copper_ingot"),
 ("stripe","Caution Stripe Plate","yellow_dye black_dye iron_ingot smooth_stone"),
 ("vent","Recessed Louver","iron_bars gray_dye smooth_stone"),
 ("gauge","Pressure Gauge Panel","iron_ingot clock white_dye"),
 ("switches","Bakelite Switch Panel","lever copper_ingot polished_blackstone"),
 ("grille","Brass Radiator Grille","iron_bars gold_nugget copper_ingot"),
 ("bearing","Radial Bearing","iron_ingot copper_ingot compass"),
 ("roundel","Observatory Star Roundel","item_frame copper_ingot yellow_dye"),
 ("drum","Dome Drive Drum","iron_block copper_ingot redstone"),
 ("tube","Refractor Barrel","copper_ingot green_dye iron_ingot"),
 ("collar","Refractor Coupling","copper_ingot gold_nugget green_dye"),
 ("objective","Refractor Objective Lens","spyglass prismarine_crystals copper_ingot"),
 ("eyepiece","Refractor Eyepiece","spyglass black_dye copper_ingot"),
 ("finder","Finder Scope","spyglass lightning_rod iron_nugget"),
 ("cradle","Telescope Cradle","iron_ingot copper_ingot smooth_stone_slab"),
 ("axle","Brass Trunnion","copper_ingot iron_nugget lightning_rod"),
 ("weight","Iron Counterweight","iron_ingot chain polished_deepslate"),
 ("wheel","Hand Traverse Wheel","iron_nugget copper_ingot red_dye"),
 ("rack","Exposed Rack and Pinion","redstone copper_ingot iron_bars"),
 ("rail","Dome Roller Track","rail copper_ingot black_dye"),
 ("motor","Enclosed Slew Motor","redstone iron_ingot cyan_dye copper_ingot"),
 ("console","Observation Console","redstone repeater copper_ingot clock"),
 ("rheostat","Brass Rheostat","lever redstone copper_ingot iron_nugget"),
 ("relay","Glass Relay Bank","redstone_torch glass copper_ingot iron_nugget"),
 ("meter","Twin Needle Meter","clock quartz copper_ingot"),
 ("ticker","Transit Strip Recorder","paper redstone copper_ingot ink_sac"),
 ("signal","Amber Signal Beacon","redstone_lamp orange_dye copper_ingot"),
 ("lamp","Hooded Red Reading Light","lantern red_dye copper_ingot"),
 ("bulkhead","Caged Bulkhead Lamp","lantern iron_bars copper_ingot"),
 ("bench","Enamel Instrument Bench","smooth_stone_slab iron_nugget green_dye"),
 ("seat","Padded Observer Chair","spruce_stairs leather copper_ingot"),
 ("locker","Ventilated Staff Locker","barrel iron_bars green_dye"),
 ("archive","Flat Plate Archive","barrel paper copper_ingot iron_nugget"),
 ("negative","Glass Plate Negative","tinted_glass ink_sac item_frame"),
 ("camera","Bellows Sky Camera","spyglass leather black_wool"),
 ("hood","Canvas Camera Hood","leather brown_wool armor_stand"),
 ("optics","Lens Cleaning Tray","glass_pane white_carpet copper_ingot"),
 ("log","Transit Logbook","writable_book iron_nugget green_dye"),
 ("stencil","Meridian Floor Line","smooth_stone yellow_dye compass"),
 ("poster","Dome Section Drawing","paper blue_dye item_frame compass"),
 ("board","Public Forecast Board","cartography_table blue_dye clock copper_ingot")]
DESIGNS=[(k,n,r.replace(" chain "," iron_chain ")) for k,n,r in DESIGNS]
CLOCKS={"clock_"+k for k,_,_ in PATTERNS}
STORAGE={"locker","archive"}
LIGHT={"lamp":11,"bulkhead":14,"signal":12}
WOOD={"seat","hood","log","poster","negative","board"}
CATALOG={"dome_"+k:(n,r,"axe" if k in WOOD else "pickaxe",1,"fire" if k in CLOCKS else "facing") for k,n,r in DESIGNS}
assert len(CATALOG)==50

def ramp(m):return [tuple(bytes.fromhex(v)) for v in COLORS[m].split()] if m in COLORS else palette(m)
def panel(m,face,k):return {"*":m,face:"dome_"+k+"!"}
def surface(k,x,y):
    u,v=x%16,y%16
    edge=min(u,v,15-u,15-v)
    m={"skin":F,"seam":C,"stripe":K,"deck":K,"stencil":K,"grille":C}.get(k,K)
    n=noise(x,y)
    shade=1+int(n>19)+int(n>84)
    if k=="deck" and (u+v)%6 in (0,1) and (u-v)%6<3:shade=4 if (u+v)%6==0 else 0
    if k=="stripe" and (u+v)%8<4:m=Y
    if k=="stencil" and (u in (7,8) or v==0 and u in (5,6,9,10)):m=L
    if k in ("vent","grille") and edge>=2:shade=[0,1,4,2][(u if k=="grille" else v)%4]
    if k=="seam" and u in (6,7,8,9):shade=[0,4,3,1][u-6]
    if k not in ("stencil","stripe"):
        if edge==0:shade=1 if min(u,v)==0 else 0
        if u in (2,13) and v in (2,13):m,shade=I,3
        if u in (2,13) and v in (3,14):shade=0
    return ramp(m)[shade]
def dial(k,on):
    def px(x,y):
        a,c=x-15.5,y-15.5
        r=math.hypot(a,c)
        br=Y if on else L
        if r>=15:return ramp(O)[1]
        if r>=13.6:return ramp(C)[4 if y<17 else 2]
        if 11.4<r<13.4 and int(math.atan2(a,c)*24/math.pi+48)%2:return ramp(br)[3]
        if k in ('full_moon','new_moon','harvest_moon'):
            if r<=7.6 and (k!='new_moon' or r>6.2):
                return ramp(Y if k=='harvest_moon' else br)[4 if noise(x//3,y//3)>19 else 2]
            if k=='harvest_moon' and y>=17 and abs(a)<9 and y%2:return ramp(O)[1]
        if k=='lantern_star' and (abs(a)+abs(c)<5 or abs(a)*4+abs(c)<10 or abs(c)*4+abs(a)<9):return ramp(br)[4]
        if k=='winter_crown' and abs(a)<9 and -6+min(abs(a),abs(abs(a)-8))*2.8<c<6:
            return ramp(T if c<3 else br)[4]
        if k=='echo_comet' and (math.hypot(a+3,c-3)<4.3 or -2<a<9 and abs(a+c)<(a+3)*.31):return ramp(br)[4]
        if k=="bearing":
            if r<3 or 5<r<9 and int(math.atan2(c,a)*8/math.pi+16)%2:return ramp(C)[3]
            if 9<r<10:return ramp(I)[3]
        if k=="gauge":
            if r<2 or abs(a*.73+c)<.8 and 0<a<10:return ramp(R)[4]
            if r<11:return ramp(L)[3]
        if k=="roundel" and (abs(a)+abs(c)*3<11 or abs(c)+abs(a)*3<11 or abs(abs(a)-abs(c))<1 and r<8):
            return ramp(Y)[4]
        return ramp(T if on else O)[1 if r>10 else 2]
    return paint(32,px)
def drawing(k):
    def px(x,y):
        a=x-15.5
        if k=="poster":
            if (y in (23,26) and abs(a)<13 or 15<=y<=23 and abs(a) in (9.5,10.5)
                or y<16 and 9.5<math.hypot(a,y-16)<10.7 or y==16 and abs(a)<11
                or abs(y-14+a*.57)<1.1 and abs(a)<8 or abs(a)<1 and 14<y<23):return ramp(L)[4]
            if x%5==0 or y%5==0:return ramp(T)[2]
            return ramp(T)[0]
        if k=="board":
            if x<13 and 7<y<22 and phase(7,(x-7)/5,(y-15)/5)==1:return ramp(Y)[4]
            if 14<=x<28 and 5<y<25 and y%4==0 and x<28-y%3*2:return ramp(L)[3]
            if y in (3,28):return ramp(C)[3]
        if k=="negative":
            if (x-16)**2+(y-13)**2<43:return ramp(S)[0]
            if y>24+math.sin(x/2)*2:return ramp(L)[3]
            return ramp(I)[4 if noise(x,y)>95 else 2]
        return ramp(O)[2]
    return paint(32,px)
def paintings():
    out={}
    for m in COLORS:
        tones=ramp(m)
        out[m]=paint(16,lambda x,y:tones[min(4,(noise(x,y)+noise(x//2,y//4))//40)])
    for k in "skin seam stripe deck stencil grille plate vent".split():
        out["dome_panel_"+k]=paint(16,lambda x,y:surface(k,x,y))
    for k in CLOCKS:
        for on in (False,True):out["dome_"+k+("_lit" if on else "")]=dial(k[6:],on)
    for k in ("bearing","gauge","roundel"):out["dome_"+k]=dial(k,False)
    for k in ("poster","board","negative"):out["dome_"+k]=drawing(k)
    return out

def barrel(x,y,z,r,d,m):
    """Octagonal sections about the sightline. The end caps butt together."""
    a=r*.47
    return [b(x,y-r,z,2*a,2*r,d,m)]+[
        b(x+s*(a+r)/2,y-a,z,r-a,2*a,d,m) for s in (-1,1)]+[
        b(x+s*(a+.79*r)/2,y+t*(a+.79*r)/2-(.79*r-a)/2,z,.79*r-a,.79*r-a,d,m)
        for s in (-1,1) for t in (-1,1)]

def glass(x,y,z,r):
    return (barrel(x,y,z,r,.36,T)+[b(x+r*.29,y+r*.23,z-.22,r*.35,r*.12,.17,P),
            b(x+r*.49,y+r*.05,z-.22,r*.11,r*.15,.17,P),
            b(x-r*.27,y-r*.59,z-.22,r*.49,r*.1,.17,F)])

def fittings():
    o={}
    for k in "skin seam stripe deck stencil grille plate vent".split():
        o[k]=[b(8,0,8,16,16,16,"dome_panel_"+k)]
    for k in [*sorted(CLOCKS),"bearing","roundel","gauge"]:
        for on in ([False,True] if k in CLOCKS else [False]):
            v=k+("_lit" if on else "")
            o[v]=[b(8,0,9,16,16,14,F if k in CLOCKS else K),
                  b(8,1,1.7,14,14,.75,C),b(8,1.6,1,12.8,12.8,.75,panel(K,"north",v))]
            for x in (1,15):
                for y in (.6,14.6):o[v].append(b(x,y,1.7,.75,.75,.75,G))
            if k in CLOCKS:
                o[v]+=[b(8,0,1.25,5,1.35,2,K),b(8,.3,.25,3,.65,.45,Y if on else R)]
    o["drum"]=disk(8,0,8,8,2,K)+disk(8,2,8,7,11,F)+disk(8,13,8,8,3,C)
    for i in range(12):
        a=i*math.pi/6
        o["drum"].append(b(8+6.4*math.sin(a),3,8+6.4*math.cos(a),1,9,1,K))
    o["tube"]=barrel(8,8,8,6.3,16,F)+[b(x,6.8,8,.35,1.2,16,C) for x in (1.65,14.35)]
    o["collar"]=barrel(8,8,8,6.3,16,F)+barrel(8,8,8,7.6,7,C)
    for z in (4,12):o["collar"]+=barrel(8,8,z,7,.96,G)
    o["objective"]=barrel(8,8,12,6.3,8,F)+barrel(8,8,5.1,7.9,6,C)+barrel(8,8,1.7,7.5,1.6,K)+glass(8,8,.64,6)
    o["eyepiece"]=[]
    for z,d,r,m in [(14,4,6.3,C),(11,2,5,K),(8,4,3.25,G),(4.5,3,1.8,C),(2,2,2.5,O)]:
        o["eyepiece"]+=barrel(8,8,z,r,d,m)
    o["eyepiece"]+=glass(8,8,.75,1.55)
    o["finder"]=[b(8,0,8,5,1,10,C)]+[b(8,1,z,1.5,4,1.5,G) for z in (4,11)]
    for z,d,r,m in [(2,2,3,C),(7.5,9,2,K),(13,2,1.25,G),(15,2,1.65,K)]:
        o["finder"]+=barrel(8,6,z,r,d,m)
    o["finder"]+=glass(8,6,.72,2.2)
    o["cradle"]=disk(8,0,8,7,1.7,C)+disk(8,1.7,8,5,8,K)+[b(8,9,8,16,4,12,F),b(8,13,8,16,3,7,C)]
    for x in (1,15):o["cradle"].append(b(x,12,8,2,4,14,K))
    o["axle"]=sum((barrel(8,8,z,r,d,m) for z,d,r,m in [(14,4,7,K),(8,8,4,C),(2,4,6,G)]),[])
    o["weight"]=barrel(8,8,8,3,16,C)+barrel(8,8,7,7.8,11,K)+barrel(8,8,5,7.95,1.5,R)
    o["wheel"]=ring(8,8,2,6.2,R,w=1.25)+[b(8,7.4,2,12,1.2,1,C),b(8,2,2,1.2,12,1,C),
        b(8,6,9,4,4,14,K),b(8,6.5,1.2,3,3,1.2,G),b(13,10,1,1,1,2,H)]
    o["rack"]=[b(8,0,12,16,3,7,K),b(8,3,9,16,1,4,C),b(8,4,14,3,8,4,F)]
    o["rack"]+=barrel(8,9.2,9.5,4.1,4,C)+barrel(8,9.2,7,1.75,2,K)
    for i in range(8):
        a=i*math.pi/4
        o["rack"]+=[b(1+i*2,4,9,1,1,3,G),b(8+4.3*math.sin(a),8.55+4.3*math.cos(a),9,1.25,1.25,2,G)]
    o["rail"]=[b(8,0,8,16,1,9,K),b(8,1,8,16,1.6,2,I),b(8,2.6,8,16,.7,4,C)]+[
        b(x,1,z,1,.5,1,I) for x in (3,13) for z in (5,11)]
    o["motor"]=[b(8,0,8,14,2,14,K),b(8,12,9,5,2,5,C)]+barrel(8,7,8,6,12,F)
    o["motor"]+=[b(8,3,2,8,8,1,"dome_panel_vent")]+[b(8,5,z,12.5,4,.65,K) for z in (5,7,9,11)]
    return o

def studio():
    o={}
    def base(h=1):return [b(8,0,8,14,h,12,K)]
    def knobs(y,z):return [b(x,y,z,1.4,1.4,1,m) for x,m in zip((3,6,9,12),(R,G,P,K))]
    o["switches"]=[b(8,0,9,16,16,14,K)]
    for x in (3.5,8,12.5):
        o["switches"]+=[b(x,4,1.6,2,8,.8,O),b(x,6,1,1,2,1,C),b(x,7 if x==8 else 4,.65,2,3,1,R),
                        b(x,12.5,1.7,2,1,1,L)]
    o["console"]=base(12)+[b(8,11,10,14.3,5,8,F),b(8,11,5,13,1.2,6,C)]
    for x in (4,12):o["console"].append(b(x,12,6,3.8,3.8,.4,panel(K,"north","gauge")))
    o["console"]+=knobs(12,4)+[b(8,1.8,1.95,9,6,.3,"dome_panel_grille")]
    o["rheostat"]=base()+[b(8,1,8,11,2,10,H)]
    for i in range(9):
        a=(i-4)*.34
        o["rheostat"].append(b(8+4*math.sin(a),3,8-4*math.cos(a),.84,.55,.84,G))
    o["rheostat"]+=[b(8,3,9,2,1,2,K),b(8,3.6,6,1,.6,7,C),b(8,4,4,1.8,2,1.8,R)]
    o["relay"]=base(2)
    for x,h in [(3.6,8),(8,11),(12.4,8)]:
        o["relay"]+=disk(x,2,8,2,1,C)+disk(x,3,8,1.65,h,T)+disk(x,h+3,8,1.7,.7,K)
        o["relay"]+=[b(x,4,6.94,.55,h-2,1,Y),b(x-.8,5,6.94,.4,h-3,1,P),b(x,h+3.7,8,.7,1,.7,C)]
    o["meter"]=base()+[b(8,1,8,14,9,8,F)]+knobs(2,3.75)
    for x in (4.7,11.3):o["meter"].append(b(x,4,4,5.7,5.7,.5,panel(K,"north","gauge")))
    o["ticker"]=base(2)+[b(8,2,9,12,5,7,F),b(8,7,9,9,1,2,K),b(8,7,6,7,.25,5,L),
        b(8,1,3.6,7,6,.2,L),b(8,1,2,7,.21,3.1,L)]
    for i in range(9):o["ticker"].append(b(7+math.sin(i),1.15+i*.63,3.48,.72,.22,.12,R))
    o["signal"]=disk(8,0,8,6,3,K)+disk(8,3,8,5,1,C)+disk(8,4,8,4,7,Y)+disk(8,11,8,3,1,Y)
    o["lamp"]=disk(8,0,9,4,1,K)+[b(8,1,11,1,10,1,C),b(8,11,9,1,1,5,C)]
    o["lamp"]+=disk(8,8,6,4,3,R)+disk(8,7.65,6,3,.35,Y)+disk(8,11,6,2,1.5,R)
    o["bulkhead"]=[b(8,1,15,8,14,2,F),b(8,3,12,6,10,5,Y)]
    for y in (2,5,8,11,13):o["bulkhead"].append(b(8,y,11.7,7,.7,6,K))
    for x in (5,8,11):o["bulkhead"].append(b(x,2,8.8,.55,12,.55,C))
    o["bench"]=[b(8,12,8,16,2,14,F),b(8,14,8,16,2,14,L),b(8,4,11,14,1,1,C)]
    o["seat"]=[b(8,6,8,11,2,10,K),b(8,8,8,11,1,10,H),b(8,8,13,10,7,1,K),b(8,11,12,10,4,1,H)]
    for x in (-1,1):
        for z in (-1,1):
            o["bench"].append(b(8+6*x,0,8+5*z,1.5,12,1.5,K))
            o["seat"].append(b(8+4*x,0,8+4*z,1,6,1,C))
    o["locker"]=[b(8,0,9,16,16,14,K),b(8,.5,1.6,15,15,1,F),b(8,10,1,10,4,.4,"dome_panel_vent"),
        b(12,5,.65,.8,4,1,G),b(8,8,1,4,1,.4,L)]
    o["archive"]=[b(8,0,9,16,16,14,K)]
    for y in (.6,3.6,6.6,9.6,12.6):o["archive"]+=[b(8,y,1.65,15,2.7,1,F),b(8,y+.6,1,5,1.5,.5,C),
        b(8,y+.85,.7,4,.93,.2,L),b(8,y+.4,.5,5,.25,.9,G)]
    for k in ("negative","poster","board"):
        o[k]=[b(8,0,15,16,16,2,H if k=="board" else K),b(8,.9,14,14.2,14.2,.36,panel(C,"north",k))]
    o["board"]+=[b(8,0,13,16,1,3,C),b(8,15,13,16,1,3,C)]
    o["camera"]=base()+[b(8,1,9,2,4,2,C),b(8,4,13,12,11,3,H),b(8,5,4,9,9,1,C)]
    for i in range(8):
        r=8+i*.38+i%2*.8
        o["camera"].append(b(8,9.5-r/2,4.8+i*.91,r,r,1,K if i%2 else O))
    o["camera"]+=barrel(8,9.5,2.2,3,2.7,K)+glass(8,9.5,.6,2.4)
    o["hood"]=[b(8,14,8,14,2,14,H),b(8,13,8,11,1,13,O)]
    for s in (-1,1):
        for i in range(4):o["hood"].append(b(8+s*(5.6+i*.45),2+i%2,3+i*3.4,1.1,12-i%2,3.6,H if i%2 else W))
    o["optics"]=base()+[b(8,1,8,13,.4,11,L)]
    for x,z,r in [(5,6,2.6),(11,9,3.1),(5,11,1.8)]:
        o["optics"]+=disk(x,1.4,z,r,.6,C)+disk(x,2,z,r*.83,.18,T)+[b(x+.55,2.18,z,.85,.1,.35,P)]
    o["log"]=[b(8,0,8,14,.55,11,F),b(3,1,5,.55,.55,9,H),b(3,1,1.2,.4,.6,1,G)]
    for x in (4.8,11.2):
        o["log"].append(b(x,.55,8,6.3,.55,10,L))
        for i in range(6):o["log"].append(b(x,1.1,5+i*1.1,4-i%3,.06,.23,K if i else R))
    return o

def models():
    objects=fittings()|studio()
    assert set(objects)=={k for k,*_ in DESIGNS}|{k+"_lit" for k in CLOCKS}
    return {"dome_"+k:model(v,K) for k,v in objects.items()}

MESSAGES={
 "up":"Signal on (15)","down":"Below the horizon","season":"Out of season",
 "no_sky":"Obstructed view overhead","clouded":"Cloud cover","elsewhere":"Requires the Overworld",
 "missing":"No matching pattern","calendar":"Calendar","optical":"Open sky",
 "reading":"%s · %s · %s","start":"Next scheduled rise · Day %s at %s (season permitting)",
 "end":"Scheduled set · Day %s at %s","tip":"Use a spyglass on the clock to switch between calendar and open sky."
}
