"""Current House. Enamel teaching instruments and violet leaded glass."""
import math
from home_art import model,paint,noise,palette
from blush_art import bar as b,disk
from home_oriel import ring,star
from home_dome import barrel

W,B,G,P,Y,I,J,S,E,H,R="walnut bronze gilt cream butter iron jade slate chalk honey ruby".split()
N,V,T,A,D,F,C="works_blue works_violet works_pool works_arc works_dark works_ivory works_wire".split()
COLORS={
 N:"172637 253b54 314d6a 426883 648e9b",V:"372855 584383 7656a3 a67acf e4b7ff",
 T:"136b77 238890 3bb1ac 6adad0 a6fff0",A:"a65721 dc8127 ffb13b ffdf71 fff0b2",
 D:"111522 191e2a 23283a 303748 464859",F:"9a8267 b79e7c d4c199 e9d9b7 fff6d9",
 C:"663224 98492a c86b38 eb9654 f1bc79"}
DESIGNS=[
 ("meter","Ley Charge Meter","comparator copper_ingot amethyst_shard quartz"),
 ("lamp","Ley Inspection Lamp","lantern copper_ingot amethyst_shard glowstone_dust"),
 ("power","Power Lesson Board","book copper_ingot redstone item_frame"),
 ("magic","Magic Lesson Board","book amethyst_shard lapis_lazuli item_frame"),
 ("tile","Current House Mosaic","lapis_lazuli amethyst_shard terracotta"),
 ("arrow","Amber Flow Inlay","yellow_dye copper_ingot blue_terracotta"),
 ("return","Violet Flow Inlay","purple_dye copper_ingot blue_terracotta"),
 ("porcelain","Porcelain Wall Tile","calcite clay_ball light_gray_dye"),
 ("column","Fluted Enamel Column","blue_dye iron_ingot quartz_pillar"),
 ("base","Copper Column Foot","cut_copper blue_dye polished_deepslate"),
 ("capital","Ionic Coil Capital","cut_copper blue_dye quartz_block"),
 ("frieze","Current House Wave Frieze","lapis_lazuli copper_ingot sandstone"),
 ("rose","Leaded Turbine Window","light_blue_stained_glass amethyst_shard iron_nugget"),
 ("lancet","Violet Lancet Light","purple_stained_glass glowstone_dust iron_nugget"),
 ("transom","Amber Transom Light","yellow_stained_glass glowstone_dust iron_nugget"),
 ("bullseye","Bullseye Service Light","lantern cyan_stained_glass iron_nugget"),
 ("globe","Opal Globe Pendant","lantern calcite lightning_rod"),
 ("paired","Twin Opal Sconce","lantern lantern calcite copper_ingot"),
 ("grate","Copper Trench Cover","iron_bars copper_ingot deepslate_tiles"),
 ("bench","Enamel Demonstration Bench","blue_dye iron_ingot smooth_stone_slab"),
 ("drawer","Component Drawers","barrel blue_dye copper_ingot"),
 ("cabinet","Instrument Cupboard","barrel amethyst_shard glass_pane copper_ingot"),
 ("seat","Workshop Swivel Stool","blue_wool iron_nugget spruce_slab"),
 ("desk","Maple Student Desk","birch_planks copper_ingot book"),
 ("lectern","Inclined Demonstration Easel","stick spruce_slab item_frame copper_ingot"),
 ("board","Circuit Chalkboard","black_dye white_dye copper_ingot oak_planks"),
 ("winding","Open Copper Winding","copper_ingot copper_ingot iron_nugget stick"),
 ("armature","Cutaway Armature","copper_ingot iron_ingot redstone iron_nugget"),
 ("flywheel","Sectioned Flywheel Model","iron_ingot copper_ingot oak_slab"),
 ("bearing","Split Bearing Model","iron_ingot iron_nugget oak_slab"),
 ("pulley","Belt Drive Model","leather copper_ingot oak_slab"),
 ("wire","Magnet Wire Reel","copper_ingot copper_ingot oak_slab"),
 ("insulators","Glass Insulator Rack","glass_pane glass_pane copper_ingot spruce_slab"),
 ("disconnect","Porcelain Disconnect Lever","lever quartz copper_ingot"),
 ("coil","Induction Coil Model","copper_ingot amethyst_shard iron_bars redstone"),
 ("capacitor","Leyden Jar Model","glass_bottle copper_ingot gold_nugget redstone"),
 ("horseshoe","Horseshoe Magnet Model","red_dye iron_ingot blue_dye oak_slab"),
 ("bridge","Resistance Bridge Model","redstone quartz iron_nugget spruce_slab"),
 ("dial","Moving Coil Meter Model","compass copper_ingot quartz spruce_slab"),
 ("electroscope","Gold Leaf Electroscope","glass_pane gold_nugget copper_ingot"),
 ("crystal","Cut Ley Crystal Study","amethyst_cluster calcite spruce_slab"),
 ("prism","Prism and Light Study","glass prismarine_crystals spruce_slab"),
 ("lens","Focusing Lens Stand","glass_pane copper_ingot iron_nugget oak_slab"),
 ("samples","Material Sample Drawer","copper_ingot amethyst_shard oak_slab paper"),
 ("schematic","Generator Section Drawing","paper copper_ingot blue_dye glow_ink_sac"),
 ("notebook","Practical Exercise Book","book feather purple_dye"),
 ("chalk","Workshop Chalk and Eraser","white_dye black_wool oak_slab"),
 ("kit","Apprentice Tool Chest","chest copper_ingot blue_dye leather")]
STORAGE={"drawer","cabinet","kit"}
LIGHT={"rose":9,"lancet":11,"transom":11,"bullseye":14,"globe":15,"paired":14}
WOOD=set("power magic drawer cabinet seat desk lectern board samples schematic notebook chalk kit".split())
BULK=set("tile arrow return porcelain column base capital frieze grate".split())
CATALOG={"works_"+k:(name,r,"axe" if k in WOOD else "pickaxe",4 if k in BULK else 1,
                    {"meter":"meter","lamp":"fire"}.get(k,"facing")) for k,name,r in DESIGNS}
MESSAGES={
 "lesson":"Turn the hand crank once. Wait five seconds, then read the meter in front of the Ley Pylon.",
 "reading":"Stored Ley Charge %s / %s    •    Electricity toward the next charge %s / %s JE",
 "behind":"Place the meter directly in front of a Ley Pylon, with its dial facing away from the pylon.",
 "below":"Set the inspection lamp on a Ley Pylon.",
 "tip":"The pylon holds %s. Crouch and use the lamp empty-handed to spend one Ley Charge for five minutes of light.",
 "empty":"The pylon needs one Ley Charge. Try the crank.",
 "private":"You need permission to use both the lamp and its pylon.",
 "lit":"The lamp is lit. Each charge gives five minutes of light."
}

def ramp(m):return [tuple(bytes.fromhex(v)) for v in COLORS[m].split()] if m in COLORS else palette(m)
def face(k,m=N,f="north"):return {"*":m,f:"works_"+k+"!"}

def pattern(k,x,y):
    a,c=x-15.5,y-15.5
    u,v=abs(a),abs(c)
    r=math.hypot(a,c)
    edge=min(x,y,31-x,31-y)
    n=noise(x//2,y//2)
    def col(m):return ramp(m)[1+(n>23)+(n>80)]
    if k in ("arrow","return"):
        m=A if k=="arrow" else V
        if u in (10.5,12.5):return ramp(C)[3]
        if u<2 and -5<c or abs(c+10-u)<2.3 and u<9:return ramp(m)[4]
        return col(N)
    if k=="tile":
        if u+v in (12,15) or edge==1:return col(C)
        if min(u,v)<2 and max(u,v)<9 or u+v<7:return col(T)
        if u+v>23:return col(V)
        return col(N)
    if k=="porcelain":return ramp(F)[1 if x%16==0 or y%8==0 else 3+(n>83)]
    if k=="frieze":
        t=c-6*math.sin(x*math.pi/16)
        if v in (12.5,14.5) or abs(t)<1.3:return col(G)
        if abs(t)<3:return col(T)
        return col(N)
    if k in ("rose","lancet","transom"):
        m=T if k=="rose" else V if k=="lancet" else A
        if edge<=1:return col(D)
        if k=="rose":
            t=math.atan2(a,c)+r*.047
            if 4<r<5 or 12<r<13 or r>=5 and abs(math.sin(t*6))*r<2.2:return col(D)
            if r<=4:return ramp(A)[4]
            return ramp(m if r<13 else V)[2+int(math.cos(t*6)>.12)+int(y<13)]
        if k=="lancet":
            if abs(u+y-15)<1 or u<1 or abs(u+v-10)<1 or u in (10.5,11.5):return col(D)
            if u+v<9:m=T
        elif u in (6.5,14.5) or v in (4.5,12.5) or abs(u+v-8)<1:return col(D)
        return ramp(m)[2+(y<18)+(n>77)]
    if k=="grate":
        if edge<2:return col(C)
        return ramp(C if x%5<2 or y%10==0 else D)[2+(n>68)]
    if k in ("dial","meter"):
        if r>15:return col(D)
        if r>13:return col(C)
        if c<1 and r>10 and abs(math.sin(math.atan2(a,c)*12))<.29:return col(D)
        if r<1.7 or 0<a<8 and abs(c+.8*a)<.69:return col(R)
        if 5<c<8 and u<5:return col(N)
        return ramp(F)[4]
    if k in ("power","magic"):
        if edge<2:return col(C)
        if v>12:return col(F)
        if k=="power":
            if y in (15,16) and u<12 or 3<x<10 and v<6 and x%2 or 20<x<28 and v<5:return col(A)
            if abs(a)+abs(c+6)<3:return col(T)
        else:
            if u+v*1.7<12:return col(V if a>0 else T)
            if 10<r<11:return col(G)
        return col(N)
    if k in ("board","schematic"):
        if k=="board":
            if x in (4,27) and 7<=y<=23 or y in (7,23) and 4<=x<=27:return col(P)
            if x in (11,13,15,17,19) and 5<=y<=9:return col(A)
            if 3<math.hypot(a,c-7)<4.3:return col(T)
            if 2<y<6 and x%4==0:return col(P)
            return col(D)
        if 8<r<9 or u<13 and v<1 or u in (6.5,7.5) and v<8 or y in (3,27) and 4<x<24:return col(P)
        return col(T if x%6==0 or y%6==0 else N)
    raise KeyError(k)

def paintings():
    out={}
    for m in COLORS:
        shades=ramp(m)
        out[m]=paint(16,lambda x,y:shades[1+(noise(x,y)>22)+(noise(x//3,y//3)>73)])
    for k in "arrow return tile porcelain frieze rose lancet transom grate dial meter power magic board schematic".split():
        out["works_"+k]=paint(32,lambda x,y:pattern(k,x,y))
    return out

def fittings():
    o={k:[b(8,0,8,16,16,16,"works_"+k)] for k in ("tile","porcelain","frieze","grate")}
    for k in ("arrow","return"):o[k]=[b(8,0,8,16,16,16,face(k,N,"up"))]
    o["column"]=[b(8,0,8,11,16,11,N)]
    for s in (-1,1):
        for u in (4,8,12):
            o["column"]+=[b(u,0,8+s*5.6,2,16,1.3,N),b(8+s*5.6,0,u,1.3,16,2,N)]
    o["base"]=[b(8,0,8,16,5,16,D),b(8,5,8,15,2,15,C),b(8,7,8,13,8,13,N),b(8,15,8,14,1,14,G)]
    o["capital"]=[b(8,0,8,12,8,12,N),b(8,8,8,15,6,15,C),b(8,14,8,16,2,16,F)]
    for x in (3.6,12.4):
        for z in (.5,15.5):o["capital"].append(b(x,9,z,4,4,.9,face("meter",B,"north" if z<8 else "south")))
    for k in ("rose","lancet","transom"):
        o[k]=[b(8,0,8,16,16,11,{"*":D,"north":"works_"+k+"!","south":"works_"+k+"!"})]
        for z in (2,14):
            for x in (.5,15.5):o[k].append(b(x,0,z,1,16,1.7,C))
    for k in ("power","magic","board","schematic"):
        o[k]=[b(8,0,15,16,16,2,W),b(8,.64,13.9,14.72,14.72,.31,face(k,G))]
        if k in ("power","magic"):
            o[k]+=[b(8,0,13,16,1,2,C),b(8,15,13,16,1,2,C)]
    for band in range(6):
        a=[b(8,0,9,16,16,14,N),b(8,4,1.83,11.5,11.5,.6,face("meter",C)),b(8,1,1.4,14,2.8,1.3,D)]
        for i in range(5):a.append(b(13-i*2.5,1.38,.68,1.97,2,.31,(A if i==4 else T) if i<band else S))
        o["meter"+("_"+str(band) if band else "")]=a
    for on in (False,True):
        m=Y if on else V
        a=disk(8,0,8,6,1.5,N)+disk(8,1.5,8,4.9,.9,C)+disk(8,2.4,8,3.64,8.6,m)+disk(8,11,8,4.7,1,C)+disk(8,12,8,3,1.5,N)
        for x in (5,11):
            for z in (5,11):a.append(b(x,2,z,.55,9.1,.55,B))
        a+=disk(8,13.5,8,1.1,1.6,G)+[b(8,4,4.34,1.5,5,.17,E if on else N)]
        o["lamp"+("_lit" if on else "")]=a
    o["bullseye"]=barrel(8,8,14,5.8,4,N)+barrel(8,8,11.5,4.65,1.3,C)+barrel(8,8,10,3.9,2,Y)
    o["globe"]=disk(8,15,8,2.3,1,C)+[b(8,10,8,.62,5,.62,B)]+disk(8,9,8,3,1,G)
    o["globe"]+=disk(8,2,8,3,7,P)+disk(8,3.3,8,4.6,4.6,E)+disk(8,1.5,8,1.43,.5,G)
    o["paired"]=[b(8,2,15,3,9,2,N),b(8,5,12,.88,1,5,C),b(8,5,10,10,1,1,C)]
    for x in (3,13):o["paired"]+=disk(x,6,10,2,1,C)+disk(x,7,10,2.5,4,E)+disk(x,11,10,1.75,.62,P)
    return o

def joinery():
    o={}
    o["bench"]=[b(8,0,8,15,2,14,D),b(8,2,8,15,12,14,N),b(8,14,8,16,.5,16,C),
                b(8,14.5,8,16,1.5,16,F),b(8,4,1,12,8,.42,D)]
    for x in (3,13):o["bench"].append(b(x,4,.77,.5,8,.2,G))
    for k in ("drawer","cabinet","kit"):
        a=[b(8,0,9,16,16,14,W if k=="kit" else N)]
        if k=="drawer":
            for x in (4.3,11.7):
                for y in (.6,4.38,8.16,11.94):a+=[b(x,y,1.71,7,3.5,.73,W),b(x,y+.7,1.14,3,1.82,.51,G),
                    b(x,y+1.1,.79,2.3,.95,.21,F),b(x,y+.65,.5,2.92,.32,.92,C)]
        elif k=="cabinet":
            for x in (4.3,11.7):
                a+=[b(x,.6,1.62,7,14.8,.81,C),b(x,1.37,1.16,5.4,13,.33,D)]
                for y in (2,6,10):a+=[b(x,y,1,4.82,.4,.16,F),b(x,y+.4,1,2,2,.17,V if y==6 else T)]
        else:
            for y in (2,11):a.append(b(8,y,1.38,16,1.3,1.35,B))
            for x in (2,14):a.append(b(x,0,1.45,1.45,16,1.24,D))
            a+=[b(8,7,.87,4,4,1.6,G),b(8,8,.12,1,1.43,.23,I)]
        o[k]=a
    o["seat"]=disk(8,0,8,5,1,D)+disk(8,1,8,1.34,6,C)+disk(8,7,8,5,.86,G)+disk(8,7.86,8,5.15,1.75,N)
    o["desk"]=[b(8,14,8,16,2,16,H),b(8,8,13,14,4,1,W)]
    for x in (2,14):
        for z in (2,14):o["desk"]+=[b(x,0,z,1.6,14,1.6,W),b(x,.5,z,1.71,1.13,1.71,B)]
    o["lectern"]=[b(8,0,8,11,1,10,W),b(8,1,9,3,8,3,W),b(8,9,8,13,1,10,H),b(8,10,3,13,1,1,G)]
    for i in range(5):o["lectern"]+=[b(8,10,4.5+2*i,13,i+.42,2,W),b(8,10.42+i,4.5+2*i,10,.22,2,F),
        b(8,10.66+i,4.5+2*i,8-i*.62,.07,.26,D)]
    o["notebook"]=[b(8,0,8,12,.67,9,V),b(8,.67,8,11.4,.41,8.52,P),b(8,1.08,8,.17,.06,8.5,H)]
    for x in (5.2,10.8):
        for i in range(6):o["notebook"].append(b(x,1.08,5.3+i,4-i%3,.05,.21,N if i else V))
    o["chalk"]=[b(10,0,8,5,1.3,3,D),b(10,1.3,8,5,.71,3,H)]
    for i,m in enumerate((P,T,A)):o["chalk"].append(b(4+i*.89,0,8,.56,.57,3+i*.57,m))
    return o

def teaching():
    o={}
    def foot():return [b(8,0,8,14,.92,10,W),b(8,.32,2.98,4,.43,.11,G)]
    def lead(x,z,y,h,m=C):return [b(x,y,z,.51,h,.51,m)]
    o["winding"]=foot()+[b(8,4,8,13,2,2,D)]
    for x in (3,13):o["winding"].append(b(x,.92,8,1,6,3,N))
    for x in range(5,12):o["winding"]+=[b(x,3,8,.81,4,4,C),b(x,3.35,8,.84,3.3,4.5,A)]
    o["armature"]=foot()+barrel(8,6,9,4,7,N)+barrel(8,6,5,3.7,1,C)+barrel(8,6,4,1.34,2,S)
    o["armature"]+=[b(8,.92,9,6,1.4,6,D)]
    for i in range(8):
        t=i*math.pi/4
        o["armature"].append(b(8+2.55*math.sin(t),5.5+2.55*math.cos(t),4.43,1,1,.3,G))
    o["flywheel"]=foot()+ring(8,8,6,5.5,C,w=1.2)+barrel(8,8,7,1.65,6,N)
    o["flywheel"]+=[b(8,1,10,2,8,2,D),b(8,7.54,6,10,.92,.87,B),b(8,3,6,.92,10,.87,B)]
    o["bearing"]=foot()+[b(8,.92,8,11,2,6,D),b(8,2.9,8,8,5,5,N),b(8,7.9,8,10,.86,6,C)]
    o["bearing"]+=barrel(8,5.6,8,2.57,7,G)+barrel(8,5.6,8,1.7,7.4,D)
    for x in (4,12):o["bearing"].append(b(x,8.76,8,1,.62,1,S))
    o["pulley"]=foot()+[b(8,2,7,9,.4,1,D),b(8,8,7,9,.4,1,D)]
    for x in (4,12):
        o["pulley"]+=barrel(x,5.2,7,3,2.4,C)+barrel(x,5.2,6,1.1,2,N)+[b(x,.92,9,1.4,5,2,D)]
    o["wire"]=disk(8,0,8,5,1,H)+disk(8,1,8,3.75,7,C)+disk(8,8,8,5,1,H)+disk(8,9,8,1,.14,D)
    for y in range(2,8):o["wire"]+=disk(8,y,8,3.93,.32,B)
    o["insulators"]=foot()
    for x in (3.5,8,12.5):
        o["insulators"]+=lead(x,8,.92,8)+disk(x,3,8,1.31,4,T)
        for y in (3,5,7):o["insulators"]+=disk(x,y,8,2,.57,J)
    o["disconnect"]=[b(8,0,8,12,1.33,8,P)]
    for x in (4,12):o["disconnect"]+=[b(x,1.33,8,1,2,2,C),b(x,3.33,8,1.33,.66,2.21,G)]
    for i in range(6):o["disconnect"].append(b(4+i,3+i,8,1.21,1.1,.77,C))
    o["disconnect"].append(b(9.5,8.91,8,2,1.86,2,R))
    o["coil"]=foot()+disk(8,.92,8,4,1,N)+disk(8,1.92,8,2.1,9,C)+disk(8,10.92,8,4,1.53,V)+disk(8,12.45,8,1,1,T)
    for i in range(8):o["coil"]+=disk(8,2.2+i,8,2.27,.29,B)
    o["capacitor"]=disk(8,0,8,4,1,B)+disk(8,1,8,3.53,5,C)+disk(8,6,8,3.53,3,J)+disk(8,9,8,3.75,.6,H)
    o["capacitor"]+=lead(8,8,9.6,3)+disk(8,12.6,8,1,.97,G)
    o["horseshoe"]=foot()+[b(8,.92,8,8,2.3,2,R)]
    for x,m in ((5,R),(11,N)):o["horseshoe"]+=[b(x,3.2,8,2,6,2,m),b(x,9.2,8,2,1.4,2,S)]
    o["bridge"]=foot()+[b(8,1,8,10,1,7,F),b(8,2,8,9,.34,.41,C)]
    for x in (4,8,12):
        o["bridge"]+=[b(x,2,8,.36,.43,5,C),b(x,2.4,8,1,1.5,1,D)]
        for z in (5.5,10.5):o["bridge"]+=disk(x,2,z,.74,.9,G)
    o["dial"]=foot()+[b(8,.92,9,10,9,5,N),b(8,1.3,6.4,8.4,8.4,.31,face("dial",D))]
    for x,m in ((4,R),(12,D)):o["dial"]+=disk(x,.92,4,1,1.3,m)
    o["electroscope"]=foot()+disk(8,11,8,3.5,.76,C)+lead(8,8,7,7)+disk(8,14,8,2.51,.52,G)
    for s in (-1,1):
        for z in (6,10):o["electroscope"]+=lead(8+2*s,z,.92,10.08,J)
        for i in range(5):o["electroscope"].append(b(8+s*i*.35,7-i*.79,8,.46,.92,.71,G))
    o["crystal"]=disk(8,0,8,5,1,W)+disk(8,1,8,4,1,F)
    for x,z,h,m in [(6,8,5,V),(9,9,9,V),(9,6,3,T)]:
        o["crystal"]+=[b(x,2,z,2.8,h,2.8,m),b(x,2+h,z,1.8,1,1.8,m),b(x,3+h,z,.81,.94,.81,E)]
    o["prism"]=foot()+[b(8,.92,8,2,3,2,B),b(4,4,8,6,.29,.34,P)]
    for i in range(4):o["prism"].append(b(8,3.92+i,8,4-i,1,2,J))
    for i,m in enumerate((R,Y,T,V)):o["prism"].append(b(12,4+i*.59,8,6,.38,.45,m))
    o["lens"]=foot()+lead(8,8,.92,4)+ring(8,8,8,3.8,G)+barrel(8,8,8,3.25,.54,T)
    o["lens"]+=[b(9,9,7.67,1,.36,.23,E),b(9.65,8.55,7.67,.32,.48,.23,E)]
    o["samples"]=foot()
    for x,m in zip((3.5,8,12.5),(C,S,V)):
        o["samples"]+=[b(x,.92,9,3,2,3,m),b(x,2.92,9,1.7,.74,1.7,m),b(x,.92,5,3,.16,1.4,P),b(x,1.08,5,1.7,.06,.28,D)]
    return o

def models():
    pieces=fittings()|joinery()|teaching()
    assert set(pieces)=={k for k,*_ in DESIGNS}|{"lamp_lit",*("meter_"+str(i) for i in range(1,6))}
    return {"works_"+k:model(v,N) for k,v in pieces.items()}
