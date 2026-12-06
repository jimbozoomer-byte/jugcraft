"""The House of the Night Letter. Original pixel inlays and brass instruments.
Front is north (low z), y is height from the supporting surface, 16 units to a block.
"""
import math
from home_art import model, noise, paint, palette
from blush_art import bar as b, disk, cut

W,D,H,B,G,I,S,P,T,L,R,V,F,A,C,E,J="walnut ebony honey bronze gilt iron slate cream linen leaf ruby wine pine butter clay reed jade".split()
N,Q,U,Z,Y,M,X=["oriel_"+s for s in "midnight iris lagoon pearl gold mulberry sky".split()]
COLORS={
 N:"0b1026 101833 192244 242e57 31416e",
 Q:"302042 493563 6b528d 8771ac b09ad1",
 U:"10343e 15515c 20757a 2d9294 5bb9b0",
 Z:"a6a1ba c8c6da e6dfda f5ebd8 fff9e7",
 Y:"834425 a96931 d49440 f5c768 fff0a0",
 M:"431a36 6a2447 903659 b34e64 e17979",
 X:"225382 367496 5b99b6 93cad4 c7f6eb",
}
# One job site, a full shop counter and a separate roof observing room.
DESIGNS=[
 ("desk","Astrologer's Desk","cartography_table clock amethyst_shard"),
 ("counter","Gilt Star Counter","dark_oak_planks blue_dye gold_nugget"),
 ("drawers","Moon Chart Drawers","barrel blue_dye clock"),
 ("case","Star Sample Cabinet","barrel amethyst_shard glass_pane"),
 ("mail","Pigeonhole Letter Cabinet","barrel feather gold_nugget"),
 ("books","Ephemeris Bookshelf","bookshelf blue_dye amethyst_shard"),
 ("chair","Velvet Reading Chair","dark_oak_stairs purple_wool gold_nugget"),
 ("stool","Observer's Stool","dark_oak_slab cyan_wool gold_nugget"),
 ("table","Brass Compass Table","dark_oak_planks compass gold_nugget"),
 ("stand","Fluted Instrument Stand","dark_oak_fence gold_nugget polished_blackstone"),
 ("screen","Moonrise Screen","dark_oak_trapdoor blue_wool glow_ink_sac"),
 ("tile","Midnight Star Parquet","dark_oak_planks lapis_lazuli calcite"),
 ("runner","Constellation Runner","blue_carpet yellow_dye string"),
 ("cushion","Stargazer's Floor Cushion","purple_carpet yellow_dye feather"),
 ("curtain","Tasseled Night Curtain","purple_wool blue_dye string gold_nugget stick"),
 ("sign","Hanging Crescent Shop Sign","dark_oak_hanging_sign clock yellow_dye"),
 ("armillary","Astrologer’s Armillary Sphere","clock copper_ingot gold_ingot"),
 ("orrery","Tabletop Orrery","clock lapis_lazuli copper_ingot"),
 ("telescope","Tripod Star Telescope","spyglass spruce_fence gold_nugget"),
 ("sextant","Navigator's Sextant","compass copper_ingot glass_pane"),
 ("quadrant","Hanging Quadrant","copper_ingot string gold_nugget compass"),
 ("sundial","Marble Sundial","calcite clock copper_ingot"),
 ("transit","Meridian Transit Ring","compass iron_ingot amethyst_shard"),
 ("hourglass","Violet Sandglass","glass sand purple_dye clock"),
 ("chronometer","Gimballed Chronometer","clock spruce_slab gold_nugget"),
 ("globe","Celestial Globe","blue_dye copper_ingot compass glass"),
 ("moon_model","Cratered Moon Model","calcite clay_ball gold_nugget"),
 ("comet","Echo Comet Sculpture","amethyst_shard light_blue_dye gold_ingot"),
 ("eclipse","Eclipse Demonstrator","black_dye glowstone_dust copper_ingot clock"),
 ("lens","Prism on a Plinth","glass amethyst_shard quartz"),
 ("meteor","Meteorite Specimen","raw_iron obsidian item_frame"),
 ("balance","Brass Assay Balance","chain copper_ingot gold_nugget iron_nugget"),
 ("almanac","Open Night Almanac","writable_book blue_dye glow_ink_sac"),
 ("folios","Stack of Star Atlases","book book purple_dye gold_nugget"),
 ("charts","Rolled Sky Charts","paper paper blue_dye string"),
 ("ink","Peacock Quill and Inkwell","feather ink_sac cyan_dye glass_bottle"),
 ("seal","Wax Seal and Stamp","honeycomb red_dye gold_nugget stick"),
 ("postbag","Leather Dispatch Bag","leather paper tripwire_hook"),
 ("tray","Tray of Sealed Letters","paper red_dye dark_oak_slab"),
 ("cards","Fanned Fortune Cards","paper amethyst_shard blue_dye gold_nugget"),
 ("tea","Star Reader's Teacup","flower_pot lapis_lazuli sugar"),
 ("incense","Silver Incense Boat","iron_nugget stick purple_dye dark_oak_slab"),
 ("vase","Moonflower Vase","white_tulip cornflower amethyst_shard"),
 ("bell","Brass Desk Bell","gold_ingot stone_button dark_oak_slab"),
 ("lantern","Pierced Star Lantern","lantern lapis_lazuli copper_ingot"),
 ("sconce","Crescent Wall Light","torch gold_ingot lapis_lazuli"),
 ("cluster","Constellation Candlesticks","purple_candle white_candle yellow_candle copper_ingot"),
 ("lamp","Tasseled Reading Lamp","lantern purple_wool string gold_nugget"),
 ("lightbox","Night Sky Light Box","glowstone glass_pane lapis_lazuli"),
 ("pendant","Hanging Polar Star","end_rod chain yellow_dye"),
 ("mobile","Moon and Stars Mobile","string end_rod gold_nugget calcite"),
 ("garland","Moon Phase Garland","string paper calcite black_dye"),
]
PHASES=["Full Moon","Waning Gibbous","Last Quarter","Waning Crescent","New Moon","Waxing Crescent","First Quarter","Waxing Gibbous"]
DYES="yellow orange red pink black purple cyan light_blue".split()
DESIGNS=[(k,n,r.replace("chain ","iron_chain ")) for k,n,r in DESIGNS]+[
 ("phase_"+str(i),n+" Medallion","item_frame calcite lapis_lazuli "+DYES[i]+"_dye") for i,n in enumerate(PHASES)]
assert len(DESIGNS)==60
STORAGE={"drawers","case","mail"}
LIGHT={"lantern":14,"sconce":11,"cluster":12,"lamp":14,"lightbox":10,"pendant":12}
METAL=set("armillary orrery sextant quadrant sundial transit chronometer globe moon_model comet eclipse lens meteor balance bell lantern sconce pendant mobile".split())
CATALOG={"oriel_"+k:(n,r,"pickaxe" if k in METAL else "axe",1,"facing") for k,n,r in DESIGNS}

def ramp(m):return [tuple(bytes.fromhex(v)) for v in COLORS[m].split()] if m in COLORS else palette(m)
def phase(i,x,y):
    # Orthographic terminator. The waning half is lit on the observer's left.
    if x*x+y*y>1:return -1
    a=math.cos(i*math.pi/4)
    return int((x if i<=4 else -x)<=a*math.sqrt(max(0,1-y*y)))

def moon(i):
    def px(x,y):
        v=phase(i,(x-15.5)/11,(y-15.5)/11)
        n=noise(x//2,y//2)
        r=math.hypot(x-15.5,y-15.5)
        if v==1:return ramp(Z)[2 if n<17 or r>9.9 else 4]
        if v==0:return ramp(Q)[1 if n<24 or r>10.1 else 0]
        if 11.1<r<12.2 or (x in (15,16) and abs(y-15.5)>13):return ramp(Y)[3]
        if n>89 and x%2 and y%2:return ramp(X)[4]
        return ramp(N)[1]
    return paint(32,px)

def inlay(k):
    def px(x,y):
        a,c=x-15.5,y-15.5
        u,v=sorted((abs(a),abs(c)))
        r=math.hypot(a,c)
        n=noise(x,y)
        if k=="night":
            if y>25+round(1.7*math.sin(x/3)):return ramp(U)[0]
            if y>21+round(2*math.cos(x/3)):return ramp(Q)[1]
            if (x-22)**2+(y-9)**2<23 and (x-24)**2+(y-7)**2>15:return ramp(Z)[4]
            if abs(x-8)+abs(y-12)<2 or x==8 and abs(y-12)<4:return ramp(Y)[4]
            if n>96:return ramp(Z)[3]
            return ramp(N)[min(4,y//6)]
        if k=="carpet":
            if v==abs(a) and v in (13.5,15.5):return ramp(Y)[2]
            if abs(a)==10.5 and y%4==0:return ramp(Z)[3]
        elif v>=14.5:return ramp(B)[2] if v==14.5 else ramp(W)[1]
        if 10.6<r<11.5 or k=="dial" and 12<r<13.5 and int(24*math.atan2(a,c)/math.pi)%2:return ramp(Y)[2]
        if (v+u*3<10 or v+3*abs(u-v)<6.5):
            return ramp(Y)[4 if (a*c>0)==(abs(a)>abs(c)) else 2]
        if n>98 and r>5:return ramp(X)[4]
        return ramp(N)[1+n//44]
    return paint(32,px)

def paintings():
    out={}
    for k in COLORS:
        tones=ramp(k)
        out[k]=paint(16,lambda x,y:tones[min(4,((noise(x,y)+noise(x//3,y//3))//2)//20)])
    out.update({"oriel_phase_"+str(i):moon(i) for i in range(8)})
    out.update({"oriel_"+k:inlay(k) for k in ("night","carpet","dial","star")})
    return out

def panel(base,face,k):return {"*":base,face:"oriel_"+k+"!"}
def star(x,y,z,u=.5,m=Y):
    return cut(["..a..","..a..","aaaaa",".aaa.","..a..","..a.."],x,y+3*u,z,u,u,a=m)
def sphere(x,y,z,r,m):
    return [b(x,y-r,z,1.15*r,2*r,1.15*r,m),b(x,y-.64*r,z,2*r,1.28*r,1.32*r,m),
            b(x,y-.64*r,z,1.32*r,1.28*r,2*r,m)]
def ring(x,y,z,r,m,side=False,w=.85):
    # Discrete tangent segments leave an open centre through the instrument.
    o=[]
    for i in range(20):
        a=math.pi*i/10
        t=r*math.sin(a)
        l=max(w,r*.30+.26)
        o.append(b(x+(0 if side else t),y+r*math.cos(a)-l/2,z+(t if side else 0),w if side else l,l,l if side else w,m))
    return o
def foot(h=3):
    return disk(8,0,8,5,.7,W)+disk(8,.7,8,4,.45,B)+[b(8,1.15,8,2,h-1.15,2,B),b(8,h-.5,8,3,.5,3,Y)]
def legs(h):
    return [b(x,0,z,1.8,h,1.8,W) for x in (2,14) for z in (2,14)]+[
        b(x,.6,z,1.94,.65,1.94,Y) for x in (2,14) for z in (2,14)]
def spine(x,y,z,w,h,m):
    return [b(x,y,z,w,h,3,m)]+[b(x,y+v,z-1.52,w*.87,.25,.11,Y) for v in (.6,h-.95)]
def furniture():
    o={}
    for k in ["drawers","case","mail","books","counter","desk"]:
        o[k]=a=[b(8,0,8,16,1.1,16,W),b(8,1.1,8.4,15.6,13.35,15.2,N),
                b(8,14.45,8,16,.38,16,Y),b(8,14.83,8,16,1.17,16,panel(W,"up","dial") if k=="desk" else W)]
        for x in (1,15):
            a.extend([b(x,1,1,1.35,13.4,1.55,W),b(x,12.8,1,1.5,.58,1.8,Y)])
        if k in ("desk","counter"):
            a+= [b(8,2,1,11.4,11.4,.79,panel(N,"north","phase_5" if k=="desk" else "star"))]
            if k=="desk":
                for x in (2.4,13.6):
                    for y in (3,7,11):a.append(b(x,y,.54,.47,.47,.38,Y))
        if k=="drawers":
            for i in range(4):
                y=1.45+3.2*i
                a.extend([b(8,y,.68,12.1,2.91,.73,W),b(8,y+1,.25,3,1,.31,Y),b(8,y+1.2,.06,2,.5,.1,Z)])
        if k=="case":
            a.extend([b(8,7.5,.6,12.1,.7,.8,W),b(8,1,.65,.65,13,.72,W)])
            for x,y,m in [(5,2,Q),(11,2,U),(5,8.6,X),(11,8.6,M)]:
                a.extend([b(x,y,.56,3,1,.41,B),b(x,y+1,.56,2.1,2.2,.44,m),b(x,y+3,.56,1.1,.9,.41,Z)])
        if k=="mail":
            for x in (3.8,8,12.2):
                for y in (2,5,8,11):
                    a.append(b(x,y,.64,3.7,2.5,.56,D))
                    if int(x+y)%3:
                        a.extend([b(x,y,.4,3,.94,.6,Z),b(x,y+.35,.09,.55,.53,.17,M)])
        if k=="books":
            a.append(b(8,7.4,.52,12.1,1,.95,W))
            for row,y in enumerate((1.2,8.4)):
                for i,m in enumerate((M,U,Q,H,F,V)):
                    a.extend(spine(3+2*i,y,1.64,1.81,4.1+(i+row)%3*.72,m))
    o["chair"]=legs(6)+[b(8,6,8,15,1,14,W),b(8,7,7.6,14,1.8,12,Q),
        b(8,7,14,14,7,2,W),b(8,9,12.86,11,4.7,.56,Q),b(8,14,14,12,.6,2,Y),
        b(8,14.6,14,9,1.2,2,W)]+star(8,12,12.41,.56)
    o["stool"]=legs(6)+disk(8,6,8,7,1,W)+disk(8,7,8,7.1,.4,Y)+disk(8,7.4,8,6.8,1.6,U)
    o["table"]=legs(14)+[b(8,12,8,14,2,14,N),b(8,14,8,16,.4,16,Y),b(8,14.4,8,16,1.6,16,panel(W,"up","dial"))]
    o["stand"]=disk(8,0,8,6,1.4,W)+disk(8,1.4,8,5,.6,Y)+[b(8,2,8,6,12,6,N)]
    for t in (-2,0,2):
        for s in (-1,1):o["stand"]+=[b(8+t,2,8+3*s,.5,12,.5,B),b(8+3*s,2,8+t,.5,12,.5,B)]
    o["stand"]+=disk(8,14,8,6,.5,Y)+disk(8,14.5,8,7,1.5,W)
    o["screen"]=[b(8,1,8,16,15,2,W),b(8,2,6.96,13,13,.22,panel(N,"north","night")),
        b(8,2,9.04,13,13,.22,panel(N,"south","night"))]+[b(x,0,8,2,1,6,B) for x in (1,15)]
    o["tile"]=[b(8,0,8,16,16,16,panel(W,"up","star"))]
    o["runner"]=[b(8,0,8,16,.54,16,panel(N,"up","carpet"))]
    o["cushion"]=disk(8,0,8,6.7,.85,V)+disk(8,.85,8,7.3,1.4,Q)+disk(8,2.25,8,7.31,.36,Y)+disk(8,2.61,8,6.7,1.1,Q)+[b(8,3.71,8,1,.18,1,Y)]
    o["curtain"]=[b(8,15,14,16,1,1.4,B)]
    for i in range(8):
        x=1+i*2;y=2+abs(i-3.5)*.74;z=14-i%2
        o["curtain"]+=[b(x,y,z,2,15-y,1.8,Q if i%2 else V),b(x,y,z-.95,2,.65,.18,Y),b(x,y-1.7,z,.48,1.7,.48,Y)]
    o["sign"]=[b(8,14.8,8,1,1.1,16,W),b(8,1,8,1.6,11,12,Y)]
    for z in (4,12):o["sign"].append(b(8,12,z,.45,2.8,.45,I))
    for s,f in ((-1,"west"),(1,"east")):
        o["sign"].append(b(8+s*.82,1.3,8,.33,10.4,11.3,panel(N,f,"phase_5")))
    for i in range(8):
        o["phase_"+str(i)]=[b(8,1,15.2,14,14,1.6,W),b(8,1.48,14.3,13.04,13.04,.52,Y),
                             b(8,1.78,14,12.44,12.44,.21,panel(N,"north","phase_"+str(i)))]
    return o


def instruments():
    o={}
    o["armillary"]=foot(3)+ring(8,9,8,5.9,Y)+ring(8,9,8,5.24,B,True)+sphere(8,9,8,1.84,X)
    o["armillary"]+=[b(8,2.6,8,.46,12.9,.46,Y)]
    for i in range(20):
        a=math.pi*i/10
        o["armillary"].append(b(8+5.25*math.cos(a),8.6+1.7*math.cos(a),8+5.25*math.sin(a),1.85,.77,1.85,U))
    o["orrery"]=foot(4)+[b(8,4,8,.85,6,.85,Y),b(8,4.3,8,12,.55,.5,B),
        b(8,5.2,8,.5,.55,12,B)]+sphere(8,10,8,2.45,Y)
    for x,z,y,r,m in [(2,8,6,1,M),(14,8,8,1.6,X),(8,2,6.7,.83,U),(8,14,9,1.32,Q)]:
        base=4.3 if z==8 else 5.2
        o["orrery"]+=[b(x,base,z,.38,y-base,.38,B)]+sphere(x,y,z,r,m)
    o["orrery"]+=disk(14,8,8,1.96,.22,Z)
    o["telescope"]=[b(8,6.2,8,2.2,3,2,Y),b(6.3,7,8,1.5,.55,.55,B)]
    for dx,dz in [(-1,-.67),(1,-.67),(0,1)]:
        for i in range(5):
            d=5-i
            o["telescope"].append(b(8+dx*d,1.36*i,8+dz*d,1.45,1.65,1.45,Y if i==0 else W))
    # Barrel rises toward the open objective. Each collar crosses the next section.
    for i in range(12):
        w=1.6+i*.18
        o["telescope"].append(b(8,8.2+i*.37-w/2,13.4-i,w,w,1.14,Y if i in (0,3,7,11) else N))
    o["telescope"]+=[b(8,11,1.76,2.6,2.6,.25,X),b(8.6,12.7,1.59,.6,.46,.18,Z)]
    for k in ("sextant","quadrant"):
        wall=k=="quadrant";z=14.1 if wall else 8
        a=o[k]=[b(8,13,15.48,5,2,1,W)] if wall else foot(4)
        a.extend([b(8,13,z,1.75,1.75,1.75,Y),b(8,3.6,z,.54,9.8,.54,I if wall else B)])
        for i in range(8):
            for s in (-1,1):a.append(b(8+s*i*.81,12.9-i,i*.001+z,1.16,1.34,.82,B))
        for i in range(-7,8):
            a.append(b(8+i*.82,3.41+i*i*.053,z,1,1.29,.91,Y))
            if i%2==0:a.append(b(8+i*.82,3.83+i*i*.053,z-.46,.24,.46,.14,D))
        if wall:a.extend([b(8,7,z-.7,.21,6,.21,T),b(8,6,z-.7,.82,1,.82,Y)])
        else:a.extend([b(8,11.1,z,8,1.32,1.48,N),b(4,11,z,1,1.52,1.6,Y)])
    o["sundial"]=disk(8,0,8,7,1.4,Z)+[b(8,1.4,8,10,.48,10,panel(B,"up","dial"))]
    for i in range(6):o["sundial"].append(b(8,1.88,5.4+i,.72,.96+i*.92,1,B))
    o["transit"]=foot(3)+ring(8,8.5,8,5.4,I,w=1.1)+[b(8,8,8,11,.35,.4,Y),b(8,3,8,.4,11,.35,Y),
        b(8,7.5,8,1.5,1.5,1.5,Q),b(8,14,8,.8,1,.8,B)]
    o["hourglass"]=disk(8,0,8,4.7,1,W)+disk(8,13,8,4.7,1,W)
    for x in (5,11):
        for z in (5,11):o["hourglass"].append(b(x,1,z,.54,12,.54,Y))
    for i in range(6):
        r=2.6-i*.395
        for y,m in [(1+i,Q if i<3 else X),(12-i,X if i<2 else Q)]:
            o["hourglass"].append(b(8,y,8,r*2,1,r*2,m))
    o["hourglass"]+=[b(8,1,8,9,.26,6,Y),b(8,12.74,8,9,.26,6,Y)]
    o["chronometer"]=foot(3)+ring(8,8,8,5.44,B)+[b(8,7.7,8,11,.65,.74,Y),b(8,4,8,8,8,3,panel(Y,"north","dial")),
        b(8,7.7,6.2,3,.41,.37,Z),b(8,7.8,6.2,.45,2.9,.37,Z)]
    o["globe"]=foot(3)+ring(8,9,8,6,Y)+sphere(8,9,8,4.4,N)+[b(8,3,8,.53,12.8,.53,B)]
    for s in (-1,1):
        for x,y in [(6.4,7),(8.4,8),(9,10),(7,10.7)]:
            o["globe"].append(b(x,y,8+s*4.41,.52,.52,.14,Z))
        o["globe"].append(b(8,8.7,8+s*4.42,5.8,.19,.14,Y))
    o["moon_model"]=foot(4)+sphere(8,8.45,8,4.65,Z)
    for x,y,d in [(6,9,1),(9,7,1.55),(8,10,.76),(10,9,.63)]:
        o["moon_model"].extend([b(x,y,3.31,d,d,.18,I),b(x,y,3.17,d*.7,.26,.21,T)])
    o["comet"]=foot(4)+[b(5,3.6,8,.65,2,.65,Y),b(6.5,3,8,4,.76,.7,B)]+sphere(5,7,8,2.56,Z)
    for i in range(9):
        o["comet"].append(b(6.5+i,7+i*.73,8,1.35,2.1-i*.12,2-i*.13,X))
        if i<7:o["comet"].append(b(6.5+i,5.9+i*.51,8,1.45,1,1.13,Q))
    o["comet"]+=star(4.5,7,5.25,.51,Y)
    o["eclipse"]=foot(4)+ring(8,9.5,8,4.9,Y,w=1.4)+sphere(8,9.5,7,4.3,D)
    o["eclipse"]+=[b(8,3,8,.53,6,.53,B),b(8,9,9,12,.57,.57,B)]+sphere(14,9,9,1.05,X)
    o["lens"]=foot(2)+[b(8,2,8,8,.7,8,D)]
    for i in range(7):o["lens"].append(b(8,2.7+1.12*i,8,7-i,1.12,4,(Q,N,X,U,Z,Y,M)[i]))
    o["meteor"]=disk(8,0,8,6,1.25,W)+disk(8,1.25,8,4,.5,B)+sphere(8,5,8,3.4,S)
    o["meteor"]+=[b(6,5,8,3.6,3.74,4,D),b(9,7,9,3,2.44,3,I),b(8,4,4.58,2,.35,.2,Y),
        b(8.8,4.4,4.58,.45,1.36,.21,Y),b(8,.5,2,4,.63,.29,Y)]
    o["balance"]=foot(3)+[b(8,3,8,.9,10,.9,B),b(8,11,8,12,.67,.74,Y)]+star(8,13,7.55,.6)
    for x,y in [(3,5),(13,5)]:
        o["balance"]+=disk(x,y,8,2.55,.4,Y)+[b(x,y,z,.26,6,.26,I) for z in (6,10)]
    return o


def paper():
    o={}
    o["almanac"]=[b(8,0,8,15,.69,10,N),b(8,.69,8,.53,.42,9,M),b(8,.71,3,.55,.21,3,M)]
    for x in (4.4,11.6):o["almanac"].append(b(x,.69,8,6.81,1.04,9.6,Z))
    o["almanac"].append(b(11.6,1.73,8,5.49,.11,5.49,panel(N,"up","phase_2")))
    for i in range(6):o["almanac"].append(b(4.6,1.73,5+i,4.8-i%3*.73,.1,.29,M if i==0 else S))
    o["folios"]=[]
    for i,(x,m) in enumerate([(8,N),(7.4,Q),(8.6,U)]):
        y=i*2.21;w=13-i
        o["folios"]+=[b(x,y,8,w,.28,9,m),b(x,y+1.94,8,w,.27,9,m),b(x,y+.28,8,w-.4,1.66,8.76,T),
            b(x,y+.28,3.52,w,1.66,.38,m),b(x,y+.91,3.27,3,.39,.16,Y)]
        for s in (-1,1):o["folios"].append(b(x+s*(w/2-1.2),y,3.26,.36,2.21,.16,Y))
    o["charts"]=[]
    for x,y,l,m in [(5.9,0,13,M),(9.7,0,11,Q),(7.8,3.1,12,U)]:
        o["charts"]+=[b(x,y,8,2.4,3.4,l,T),b(x,y+.5,8,3.4,2.4,l,T),b(x,y+1,7.96-l/2,1.34,1.34,.13,H),
            b(x,y-.04 if y else 0,8,3.53,3.5,1.33,m),b(x,y+3.5,8,1,.54,1,Y)]
    o["ink"]=disk(8,0,8,3.4,3.3,N)+disk(8,3.3,8,2.3,1.2,Y)+disk(8,4.5,8,1.6,.22,D)
    for i in range(10):
        x=8+.54*i
        o["ink"].append(b(x,4.6+i,8,.8,1.23,.68,Z))
        if i>1:
            o["ink"]+=[b(x-1,4.6+i,8,1.53,1.02,.44,U),b(x+1,4.6+i,8,1.36,1.02,.44,X if i!=7 else Y)]
    o["seal"]=[b(6,0,8,8,.4,6,Z),b(6,.4,8,1.8,.38,1.8,M),b(6,.78,8,.66,.14,.66,Y),
        b(12,0,8,3,1,3,Y),b(12,1,8,1.3,3,1.3,W)]+sphere(12,4.4,8,1.38,V)+[b(6,0,12,5.2,1,1,M)]
    o["postbag"]=[b(8,0,8,11,8,6,H),b(8,7.4,6.3,11,.9,3.5,W),b(8,3.4,4.75,11,4.8,.51,W),
        b(8,1.5,4.41,2,5,.29,H),b(8,3,4.2,2.29,1.16,.29,Y),b(8,12,10.5,12,.76,1,W)]
    for x in (2.3,13.7):o["postbag"].append(b(x,3,10.5,.8,9,.9,W))
    for x,y in [(6,9.7),(10,10.6)]:o["postbag"]+=[b(x,8,8.6,4,y-8,.47,Z),b(x,y-1,8.3,.73,.73,.16,M)]
    o["tray"]=[b(8,0,8,14,.71,10,W)]+[b(x,.71,8,.62,1,10,Y) for x in (1.31,14.69)]
    for i in range(3):
        x=5.6+i*2.29;y=.71+i*.35;z=8+(i%2-.5)*1.9
        o["tray"]+=[b(x,y,z,7,.35,5,Z),b(x,y+.35,z,1.2,.1,1.2,M)]
        for s in (-1,1):
            for j in range(3):o["tray"].append(b(x+s*(j+.73),y+.35,z-.53*j,1,.06,.26,T))
    o["cards"]=[b(8,0,8,15,.35,11,Q)]
    for i in range(3):
        x=3.4+i*4.6;z=8.7-i%2*2
        o["cards"]+=[b(x,.35,z,4.35,.27,7,Y),b(x,.62,z,4,.1,6.61,N),b(x,.72,z,4,.1,4,panel(N,"up","phase_"+str(i*3)))]
    o["tea"]=disk(8,0,8,5.7,.47,Z)+disk(8,.47,8,2.7,.61,Y)+disk(8,1.08,8,3.6,3.7,N)
    o["tea"]+=disk(8,4.78,8,3.65,.35,Y)+disk(8,5.13,8,3.13,.12,H)+star(8,3,4.35,.45)
    o["tea"]+=[b(12.6,y,8,2.5,.51,.67,Y) for y in (1.7,4.2)]+[b(13.7,1.7,8,.53,3,.67,Y)]
    o["incense"]=[b(8,0,8,13,.83,3.5,I),b(8,.83,8,11,.14,2.51,S),b(3,.83,8,2,1,2,Y)]
    for i in range(9):o["incense"].append(b(3+i,1.4+i*.63,8,1.2,.8,.42,M if i<8 else A))
    for i in range(4):o["incense"].append(b(6+i,.97,8+(.5 if i%2 else 0),.61,.14,.52,T))
    o["vase"]=disk(8,0,8,3.1,1.1,B)+disk(8,1.1,8,3.64,4.1,U)+disk(8,5.2,8,2,1.42,Y)
    for x,y,z,m in [(4,11,7,Z),(11.5,11.5,9,X),(8,13,8,Z)]:
        for i in range(6):o["vase"].append(b(8+(x-8)*i/5,6+(y-6)*i/6,z,.76,(y-6)/6+.12,.58,F))
        o["vase"]+=cut([".a.a.","aaaaa",".aba.","..a.."],x,y+1.8,z,.82,1,a=m,b=Y)
    o["bell"]=disk(8,0,8,5,.76,W)+disk(8,.76,8,4,.62,Y)+disk(8,1.38,8,3.5,1.8,Y)
    o["bell"]+=disk(8,3.18,8,2.6,1.12,Y)+[b(8,4.3,8,.66,1,.66,I),b(8,5.3,8,2,.48,2,W)]
    return o

def luminaires():
    o={}
    o["lantern"]=disk(8,0,8,4,1,B)+[b(8,1,8,5.8,7,5.8,A)]+disk(8,8,8,4,1,B)+disk(8,9,8,2.6,1.2,N)
    o["lantern"]+=ring(8,11.6,8,1.74,Y,w=.48)
    for x in (5,11):
        for z in (5,11):o["lantern"].append(b(x,1,z,.7,7,.7,N))
    for z in (5,11):o["lantern"]+=star(8,4.5,z,.89,N)
    o["sconce"]=[b(8,3,15,4,9,2,N),b(8,4,11,1,1,7,B),b(8,4,7,2,2,2,Y)]
    o["sconce"]+=cut(["..aaa..",".aa....","aa.....","aa...b.","aa..bbb",".aa..b.","..aaaa."],8,13.6,7,1.34,2,a=Y,b=Z)
    o["cluster"]=disk(8,0,8,6,.62,B)
    for x,z,h,m in [(4,8,6,Q),(8,10,10,Z),(12,8,4,M)]:
        o["cluster"]+=disk(x,.62,z,1.93,.48,Y)+[b(x,1.1,z,2.67,h,2.67,m),b(x,1.1+h,z,.31,.59,.31,D),
            b(x,1.69+h,z,.92,1.41,.92,A),b(x,3.1+h,z,.42,.63,.42,Z)]
    o["lamp"]=foot(8)+disk(8,8,8,5.6,2,Q)+disk(8,10,8,5,2,Q)+disk(8,12,8,4.3,2,Q)
    o["lamp"]+=disk(8,7.7,8,5.61,.31,Y)+disk(8,14,8,4.31,.32,Y)+[b(8,14.32,8,.89,1,.89,Y)]
    for x in (6,8,10):
        for z in (2.67,13.33):o["lamp"].append(b(x,6.1,z,.32,1.62,.32,A))
    o["lightbox"]=[b(8,0,8,15,15,3,W),b(8,.48,6.4,14,.4,.52,Y),b(8,1,6.4,13,13,.46,panel(Y,"north","night")),
                    b(8,0,8,16,.7,5,B)]
    o["pendant"]=[b(8,15,8,2,1,2,B),b(8,11,8,.51,4,.51,Y)]+star(8,6,8,1.8,Y)+star(8,6,7.1,1,Z)
    o["mobile"]=[b(8,12,8,.45,4,.45,I),b(8,11.4,8,14,.6,.54,B)]
    for i,(x,y) in enumerate([(2,6),(5,3),(8,8),(11,4),(14,6)]):
        o["mobile"].append(b(x,y,8,.19,11.4-y,.19,T))
        if i==2:o["mobile"]+=sphere(x,y,8,1.87,Z)
        else:o["mobile"]+=star(x,y,8,.52,Y if i%2 else X)
    o["garland"]=[]
    for i in range(8):
        x=1+2*i;y=10+abs(3.5-i)*1.12
        o["garland"]+=[b(x,y,15,2.12 if i not in (0,7) else 2,1.19,.26,B),
            b(x,y-1.44,15,.19,1.45,.19,Y),b(x,y-3.15,15,1.88,1.88,.45,panel(N,"north","phase_"+str(i)))]
    return o

def models():
    items=furniture()|instruments()|paper()|luminaires()
    assert set(items)=={k for k,*_ in DESIGNS}
    return {"oriel_"+k:model(a,W) for k,a in items.items()}
