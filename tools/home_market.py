"""Rose & Rye. A flower shop and bakehouse in the December home scale.

Coordinates are sixteenths, north is the shop front. Both display types keep the
real stack. Their separate, reusable display models are in market_stock.
"""
import math
from home_art import model,paint,noise,palette
from blush_art import bar as b,disk,cut
W,D,B,G,P,Y,H,I,R,T,J,L,S,C,O,E,V="walnut ebony bronze gilt cream butter honey iron ruby pine jade leaf slate clay oak chalk wine".split()
M,A,F,U,N,Q,Z,X,K="market_moss market_pink market_blush market_lilac market_blue market_butter market_zinc market_petrol market_paper".split()
COLORS={
 M:"243d30 365943 457051 638456 87a269", A:"922c55 b53960 d65379 e97f99 fca9b1",
 F:"c47180 e69298 f4b4b1 fbd5c6 ffe7db", U:"573f7a 805696 976cb5 b990cc d9bee9",
 N:"214674 316294 4487b9 70b9dd b2e5e9", Q:"c65d23 e58c28 f8b434 ffd957 ffe888",
 Z:"374648 5c6a69 81908d a0afaa cad5cb", X:"163432 224545 2b5350 376563 4b8070",
 K:"935734 ac7341 c89761 dcb17b f1c896"}
FLOWER=[
 ("windowbox","Florist's Window Box","flower_pot spruce_slab bone_meal iron_nugget"),
 ("trough","Porcelain Flower Trough","flower_pot quartz bone_meal gold_nugget"),
 ("counter","Sage Florist Counter","spruce_planks green_dye quartz_slab"),
 ("corner","Florist Corner Cabinet","barrel green_dye quartz_slab"),
 ("pigeonholes","Seed Packet Pigeonholes","barrel paper green_dye"),
 ("workbench","Florist's Wrapping Table","crafting_table paper pink_dye"),
 ("stool","Round Velvet Work Stool","spruce_slab pink_wool gold_nugget"),
 ("shelf","Gilt Bracket Shelf","dark_oak_slab gold_nugget green_dye"),
 ("arch","Florist Fanlight","glass_pane lime_dye gold_nugget spruce_planks"),
 ("tile","Pressed Clover Tile","green_dye white_dye terracotta"),
 ("stripe","Sage Striped Awning","green_wool white_wool stick"),
 ("crest","Rose Shop Sign","pink_dye oak_hanging_sign vine"),
 ("lantern","Rose Glass Pendant","lantern pink_stained_glass copper_ingot"),
 ("sconce","Petal Wall Light","torch pink_stained_glass gold_nugget"),
 ("menu","Flower Price Slate","black_dye paper pink_dye item_frame"),
 ("print","Pressed Fern Study","fern paper glass_pane"),
 ("ribbon","Florist's Ribbon Spools","string pink_dye purple_dye stick"),
 ("paper","Bouquet Paper Rolls","paper brown_dye string barrel"),
 ("parcel","Wrapped Flower Order","paper pink_tulip string"),
 ("buckets","Nested Zinc Pails","bucket iron_nugget gray_dye"),
 ("can","Long Spout Watering Can","bucket green_dye copper_ingot"),
 ("mister","Florist’s Brass Mister","glass_bottle gold_nugget green_dye"),
 ("pots","Stack of Nursery Pots","flower_pot flower_pot brick"),
 ("twine","Garden Twine Ball","string string stick brown_dye"),
 ("labels","Plant Label Pot","flower_pot oak_sign paper"),
 ("seeds","Seed Packet Stand","wheat_seeds paper birch_slab"),
 ("bulbs","Crate of Spring Bulbs","beetroot_seeds spruce_slab paper"),
 ("moss","Moss Lined Basket","moss_block stick wheat"),
 ("fern","Copper Boston Fern","fern copper_ingot flower_pot"),
 ("foxglove","Pink Foxglove Tub","pink_dye lilac barrel"),
 ("lavender","Lavender Pitcher","purple_dye allium glass_bottle"),
 ("roses","Florist's Rose Bucket","rose_bush bucket pink_dye"),
 ("daisy","Chamomile Jar","oxeye_daisy glass_bottle yellow_dye"),
 ("wreath","Asymmetric Spring Wreath","vine pink_tulip white_tulip stick"),
 ("sprig","Hanging Eucalyptus","azalea_leaves string stick"),
 ("dryer","Herb Drying Rail","allium fern stick string"),
 ("bell","Flower Counter Bell","gold_nugget note_block pink_dye"),
 ("fan","Folding Fan Trellis","bamboo vine spruce_slab"),
 ("delivery","Florist's Delivery Crate","spruce_planks peony paper"),
 ("terrarium","Moss Bottle Garden","glass moss_carpet azalea")]
BAKE=[
 ("steps","Tiered Pastry Display","spruce_slab quartz_slab cake iron_nugget"),
 ("tray","Baker's Tasting Tray","spruce_slab paper bread gold_nugget"),
 ("oak","Fluted Bakehouse Counter","oak_planks red_dye calcite"),
 ("drawers","Baker's Linen Drawers","barrel red_dye calcite"),
 ("bin","Flour Bin Cabinet","barrel wheat white_dye"),
 ("block","Maple Kneading Block","crafting_table wheat honeycomb"),
 ("seat","Spindle Cafe Chair","oak_stairs red_wool stick"),
 ("table","Marble Cafe Table","calcite oak_fence copper_ingot"),
 ("floor","Cherry Check Floor Tile","red_dye white_dye bricks"),
 ("dado","Cherry Beadboard","oak_planks red_dye stick"),
 ("shade","Cherry Striped Awning","red_wool white_wool stick"),
 ("bread_sign","Golden Loaf Shop Sign","bread oak_hanging_sign gold_nugget"),
 ("prices","Bakery Price Slate","black_dye paper wheat item_frame"),
 ("pendant","Fluted Milk Glass Pendant","lantern white_stained_glass copper_ingot"),
 ("oven","Arched Bakehouse Oven Front","bricks furnace copper_ingot"),
 ("flue","Black Iron Oven Flue","iron_bars brick black_dye"),
 ("dial","Enamel Oven Thermometer","clock brick iron_nugget"),
 ("timer","Cherry Kitchen Timer","clock red_dye quartz"),
 ("mixer","Cherry Stand Mixer","bowl red_dye iron_ingot redstone"),
 ("scale","Brass Pan Scale","gold_ingot bowl heavy_weighted_pressure_plate"),
 ("sieve","Fine Flour Sieve","iron_bars string oak_slab"),
 ("pin","Handled Rolling Pin","stick stripped_oak_log stick"),
 ("dough","Floured Kneading Board","wheat oak_slab bone_meal"),
 ("bannetons","Stacked Proofing Baskets","wheat wheat oak_slab string"),
 ("covered","Covered Proofing Bowl","bowl wheat red_carpet"),
 ("starter","Marked Starter Jar","glass_bottle wheat string paper"),
 ("crocks","Enamel Flour Canisters","quartz wheat red_dye glass_bottle"),
 ("tins","Nested Cake Tins","iron_ingot bowl iron_nugget"),
 ("rack","Wire Cooling Rack","iron_bars smooth_stone_slab iron_nugget"),
 ("peel","Long Handled Bread Peel","oak_slab stick wheat"),
 ("whisks","Utensil Crock","flower_pot bowl iron_nugget stick"),
 ("apron","Striped Baker's Apron","red_carpet white_wool leather"),
 ("mitts","Quilted Oven Mitts","red_wool string leather red_dye"),
 ("bags","Bakery Paper Bags","paper wheat brown_dye"),
 ("box","Tied Patisserie Box","paper red_dye string cake"),
 ("tickets","Order Ticket Rail","paper copper_ingot tripwire_hook"),
 ("till","Brass Shop Till","gold_ingot redstone paper oak_slab"),
 ("weight","Nested Scale Weights","gold_nugget heavy_weighted_pressure_plate stick"),
 ("cloth","Folded Gingham Towels","red_carpet white_carpet string"),
 ("sack","Flour Sack with Scoop","wheat white_wool bowl")]
FINISH=[
 ("rose_paper","Blush Climbing Rose Wallpaper","paper vine pink_dye white_dye"),
 ("grain_paper","Golden Wheat Wallpaper","paper wheat yellow_dye white_dye"),
 ("wainscot","Sage Wainscot","green_dye spruce_planks stick"),
 ("beam","Carved Chestnut Beam","stripped_dark_oak_log honeycomb stick"),
 ("lace","Lace Cafe Valance","string white_carpet gold_nugget"),
 ("swag","Flower Swag","vine pink_tulip cornflower string"),
 ("ivy","Trailing Shop Ivy","vine azalea_leaves flower_pot"),
 ("basket","Hanging Petunia Basket","flower_pot pink_tulip iron_chain"),
 ("crown","Ornamental Gable Rose","pink_dye gold_nugget cut_sandstone"),
 ("wheat","Gilt Wheat Sheaf Relief","wheat gold_nugget cut_sandstone"),
 ("shade_light","Hooded Shopfront Lamp","lantern green_dye lightning_rod"),
 ("ledge","Moulded Window Ledge","smooth_sandstone_slab stick clay_ball"),
 ("runner","Woven Cafe Runner","red_carpet yellow_dye string"),
 ("green_runner","Woven Florist Runner","green_carpet pink_dye string"),
 ("tea","Rosebud Bud Vase","pink_tulip glass_bottle white_dye"),
 ("book","Order Book and Pencil","writable_book red_dye charcoal"),
 ("napkins","Folded Napkin Holder","paper iron_nugget red_dye"),
 ("shakers","Salt and Pepper Pair","glass_bottle white_dye black_dye iron_nugget"),
 ("wall_rack","Bakery Plate Rail","bowl quartz spruce_slab"),
 ("bread_clock","Wheat Dial Wall Clock","clock dark_oak_planks wheat gold_nugget")]
STORAGE={"corner","pigeonholes","drawers","bin"}
DISPLAYS={"windowbox","trough","steps","tray"}
LIGHT={"lantern":14,"sconce":12,"pendant":14,"oven":11,"shade_light":15}
STONE=set("crown wheat shade_light ledge shakers trough tile lantern sconce buckets can mister pots bell terrarium floor pendant oven flue dial timer mixer scale sieve starter crocks tins rack till weight".split())
CATALOG={"market_"+k:(n,r,"pickaxe" if k in STONE else "axe",4 if k in ("tile","floor","dado") else 1,"facing") for k,n,r in FLOWER+BAKE+FINISH}

def ramp(m):return [tuple(bytes.fromhex(v)) for v in COLORS[m].split()] if m in COLORS else palette(m)

def tile(k,x,y):
    edge=min(x,y,15-x,15-y)
    a,c=(x%8)-3.5,(y%8)-3.5
    if k=="floor":m=V if (x//8+y//8)%2 else P
    elif k=="tile":
        m=P if abs(a)+abs(c)<3.6 else J
        if abs(a)==.5 and abs(c)==.5:m=G
        if edge==0:m=M
    elif k=="dado":m=V
    elif k=="cloth":m=[E,F,R][(x//3)%2+(y//3)%2]
    else:m=Z
    shade=1+(noise(x,y)>25)+(noise(x,y)>83)
    if k=="dado":shade=[1,3,2,0][x%4] if y>2 else [3,1,0][y]
    elif k!="cloth" and edge==0:shade=0
    return ramp(m)[shade]

def painting(k,x,y):
    a,c=x-15.5,y-15.5
    r=math.hypot(a,c)
    if k=="print":
        if abs(a-c*.22)<.85 and abs(c)<13 or abs(a-c*.22)<9-abs(c)*.43 and abs(c)<11 and (y+int(abs(a-c*.22)*.7))%4<2:return ramp(M)[2]
        return ramp(P)[2]
    if k=="arch":
        if r<14 and c<=0 or abs(a)<14 and 0<c<13:
            if abs(r-13)<1 or abs(c)<1 or abs(a)<1 or c<0 and abs(abs(a)+c)<1:return ramp(G)[2]
            return ramp(J)[2 if (x+y)%9>1 else 4]
        return ramp(X)[1]
    if k in ("menu","prices"):
        if abs(a)==13.5 or abs(c)==14.5:return ramp(G)[2]
        if y in range(5,9) and abs(a)<7 and x%3:return ramp(A if k=="menu" else Q)[3]
        if 10<y<27 and y%4==0 and (5<x<16+y%5 or 22<x<26):return ramp(P)[3]
        return ramp(I)[1]
    if k=="crest":
        if -11<c<-4 and abs(a)<7 or abs(a)<4 and -4<=c<0:
            return ramp(A)[(x//4+y//4)%3+1]
        if 0<=c<12 and (abs(a)<1 or abs(a)+abs(c-6)<6 and abs(a)>1):return ramp(J)[3]
        return ramp(X)[1]
    if k=="bread_sign":
        if (a/12)**2+(c/7)**2<1:
            if c<3 and abs(a)<8 and (x-y)%7<2:return ramp(P)[3]
            return ramp(Q)[1 if c>3 else 3]
        return ramp(V)[1]
    raise KeyError(k)

def paintings():
    out={}
    for m in COLORS:
        shades=ramp(m)
        out[m]=paint(16,lambda x,y:shades[1+int(noise(x,y)>25)+int(noise(x//2,y//3)>67)])
    for k in ("floor","tile","dado","cloth"):out["market_"+k]=paint(16,lambda x,y:tile(k,x,y))
    for k in ("print","arch","menu","prices","crest","bread_sign"):
        out["market_"+k]=paint(32,lambda x,y:painting(k,x,y))
    for k in ("rose_paper","grain_paper","wainscot","beam","runner","green_runner","bread_clock"):
        out["market_"+k]=paint(32,lambda x,y:finish_pixel(k,x,y))
    return out

# Individual stems are small enough to sit four abreast. Build petal whorls, cups,
# bells and spikes separately so the silhouette survives at ordinary game distance.
STEMS={
 "poppy":("cup",R,I,7),"dandelion":("pom",Q,Y,6),"blue_orchid":("spray",N,E,8),
 "allium":("pom",U,F,8),"azure_bluet":("spray",E,Q,6),"red_tulip":("tulip",R,A,7),
 "orange_tulip":("tulip",Q,C,8),"white_tulip":("tulip",E,P,7),"pink_tulip":("tulip",F,A,7),
 "oxeye_daisy":("daisy",E,Q,7),"cornflower":("fringe",N,U,8),
 "lily_of_the_valley":("bell",E,P,7),"sunflower":("sun",Y,D,9),
 "lilac":("spike",U,F,9),"rose_bush":("rose",R,A,8),"peony":("rose",F,A,8),
 "torchflower":("flame",C,Q,8),"wither_rose":("rose",I,D,7),
 "closed_eyeblossom":("tulip",S,U,6),"open_eyeblossom":("fringe",S,Q,7)}

def flower(name,x=8,y=0,z=8,scale=1,petal=None):
    shape,m,n,h=STEMS[name]
    m=petal or m
    a=[]
    def p(u,v,w,dx,dy,dz,k):
        a.append(b(x+u*scale,y+v*scale,z+w*scale,dx*scale,dy*scale,dz*scale,k))
    p(0,0,0,.38,h,.38,M)
    for s in (-1,1):
        t=h*.32+(s+1)*.45
        p(s*.45,t,0,.85,.5,.53,L)
        p(s*1.03,t+.41,0,.73,.75,.51,J if s<0 else L)
    if shape in ("spray","bell","spike"):
        count=6 if shape=="spike" else 4
        for i in range(count):
            s=1 if i%2 else -1
            t=h-(count-1-i)*.62
            p(.42*s,t-.21,0,.84,.21,.26,M)
            p(.9*s,t-(.66 if shape=="bell" else .32),0,1,.82,1,m)
            if shape=="bell":p(.9*s,t-.76,0,1.2,.23,1.15,n)
            else:p(.9*s,t-.16,-.52,.43,.38,.15,n)
        p(0,h,0,.87,.71,.85,m)
    elif shape in ("sun","daisy","fringe"):
        size=1.14 if shape=="sun" else .84
        p(0,h-.48,-.12,1.3,1.2,.73,n)
        for i in range(8):
            ang=i*math.pi/4
            p(math.sin(ang)*size,h+.06+math.cos(ang)*size-.38,.18,.82,.86,.43,m)
        if shape=="fringe":
            for x0 in (-1,0,1):p(x0,h+.86,0,.39,.74,.35,m)
    elif shape=="pom":
        p(0,h-.31,0,2.7,1.18,1.6,m)
        p(0,h-.38,0,1.7,1.65,2.47,m)
        p(0,h+.73,0,1.75,.68,1.8,n)
        for s in (-1,1):p(.72*s,h+.14,-1,.48,.45,.57,n)
    else:
        lift={"tulip":1.5,"cup":.58,"rose":1,"flame":1.7}[shape]
        p(0,h-.36,0,1.6,.65,1.6,m)
        for i,(u,w) in enumerate([(1,0),(-1,0),(0,1),(0,-1)]):
            p(u*.94,h-.1,w*.94,.64 if u else 1.66,lift+.19*(i%2),1.66 if u else .64,m)
        p(0,h+.15,0,1.35,lift+.16,1.35,n)
        if shape=="rose":
            p(.25,h+1,0,.66,.59,1,m)
            p(-.61,h+.63,-1.29,.83,.57,.35,n)
        if shape=="flame":
            p(0,h+1.8,0,.53,1.1,.51,Y)
            p(.88,h+1.55,0,.54,.84,.6,Q)
    return a

def pot(x,z,r,h,m,lip=None):
    return disk(x,0,z,r*.7,h*.35,m)+disk(x,h*.35,z,r*.86,h*.47,m)+disk(x,h*.82,z,r,h*.18,lip or m)+disk(x,h,z,r*.72,.13,D)

def leaf(x,y,z,s,m=L):
    return [b(x+s*.6,y,z,1.35,.54,.74,m),b(x+s*1.6,y+.4,z,1,.83,.83,m),b(x+s*2.15,y+1,z,.61,.94,.6,m)]

def label(x,y,z,m=E):
    return [b(x,y,z,.34,2.7,.34,H),b(x,y+2,z,2.6,1.7,.45,m),b(x,y+2.7,z-.22,1.58,.21,.1,D)]

def box(x,y,z,w,h,d,m=H):
    return [b(x,y,z,w,.54,d,m)]+[b(x+s*(w-.55)/2,y,z,.55,h,d,m) for s in (-1,1)]+[
        b(x,y,z+s*(d-.55)/2,w-1.1,h,.55,m) for s in (-1,1)]

def panel(m,k):return {"*":m,"north":"market_"+k+"!"}
def furniture():
    o={k:[b(8,0,8,16,16,16,"market_"+k)] for k in ("floor","dado","tile")}
    o["arch"]=[b(8,0,9,16,16,14,X),b(8,0,1.5,16,16,1,panel(X,"arch"))]
    for k,m in (("counter",M),("corner",X),("pigeonholes",M),("oak",O),("drawers",V),("bin",H)):
        a=[b(8,0,8,15,2,14,W),b(8,2,8.5,15.5,12,14,m),b(8,14,8,16,.5,16,B),b(8,14.5,8,16,1.5,16,P)]
        if k=="pigeonholes":
            a.append(b(8,2.3,1.42,14,11.4,.25,D))
            for x in (3.5,8,12.5):
                for y in (2.5,6.2,9.9):
                    a+=[b(x,y,.84,4.45,.49,1.29,H),b(x,y+1,1,3,2.4,.53,K),b(x,y+.4,.72,3.95,1.47,.53,M),
                        b(x,y+2,.67,1,.83,.27,(A,Q,L)[int(y)%3])]
        elif k=="drawers":
            for y in (2.4,6.1,9.8):
                a+=[b(8,y,1.26,14,3.44,.59,O),b(8,y+1,.54,4,.65,1,G)]
        elif k in ("corner","bin"):
            for x in (4.4,11.6):a+=[b(x,2.4,1.39,6.9,11,.55,H if k=="bin" else M),
                b(x,3.3,1.06,5.35,9.3,.25,O if k=="bin" else J),b(x+(-1.94 if x>8 else 1.94),10,.6,.73,.76,.9,G)]
        else:
            for x in range(2,15,2):a.append(b(x,2.4,1.3,.78,11.3,.6,H if k=="oak" else J))
            a.extend([b(8,2,1.05,15,.75,.96,m),b(8,13,1.05,15,.75,.96,m)])
        o[k]=a
    for k,m,top in [("block",O,H),("workbench",M,W)]:
        o[k]=[b(8,13.5,8,16,2.5,16,top),b(8,3,8,14,.66,13,m)]
        for x in (2,14):
            for z in (2,14):o[k]+=[b(x,0,z,1.6,13.5,1.6,m),b(x,.4,z,1.7,.85,1.7,B)]
        for x in (4.6,11.4):o[k]+=[b(x,10,2,6.65,3.5,1.68,m),b(x,11.4,1,1.36,.6,1,G)]
    o["table"]=disk(8,0,8,6,1.3,I)+disk(8,1.3,8,2,12.7,B)+disk(8,13.5,8,8,.6,G)+disk(8,14.1,8,8,1.9,P)
    o["stool"]=disk(8,7,8,5.6,1,G)+disk(8,8,8,5.5,1.5,A)
    o["seat"]=[b(8,7,8,11,1.5,10,O),b(8,8.5,8,10,1,9,V),b(8,15,12,11,1,1,O)]
    for x in (4,6,8,10,12):o["seat"].append(b(x,8,12,.68,7,.68,O))
    for x in (4.5,11.5):
        for z in (4.5,11.5):
            for k,m in (("seat",O),("stool",M)):o[k]+=[b(x,0,z,1,7,1,m),b(x,0,z,1.18,.93,1.18,B)]
    o["shelf"]=[b(8,6,11,16,1,10,W)]
    for x in (2,14):
        o["shelf"].append(b(x,0,15.5,1,6,1,B))
        for i in range(6):o["shelf"].append(b(x,i,15-i,1,1.2,1.3,G))
    for k,m in (("stripe",M),("shade",V)):
        a=[]
        for i in range(4):
            x=2+i*4
            t=m if i%2==0 else P
            for j in range(4):a.append(b(x,8+j*2,2+j*4,4,2,4,t))
            a+=[b(x,5,1,4,3,1,t),b(x,4,1,2.7,1,1,t),b(x,5,1,4,.45,1.1,G)]
        o[k]=a
    for k in ("print","menu","prices"):
        o[k]=[b(8,0,15.3,13,16,1.4,W),b(8,.66,14.5,12,14.7,.3,panel(B,k))]
    for k,m in (("crest",X),("bread_sign",V)):
        o[k]=[b(8,14,8,1,1,16,W),b(8,1,8,1.6,10,14,m)]
        for z in (3,13):o[k].append(b(8,11,z,.62,3,.62,B))
        for x,face in ((7.1,"west"),(8.9,"east")):o[k].append(b(x,1.5,8,.38,9,13,{"*":G,face:"market_"+k+"!"}))
        for y in (1,10.5):o[k].append(b(8,y,8,2.3,.5,14.2,G))
    for k,m in (("lantern",F),("pendant",E)):
        a=disk(8,15,8,2,1,B)+[b(8,10,8,.6,5,.6,I)]+disk(8,9,8,2.7,1,G)+disk(8,2,8,4,7,m)+disk(8,1,8,3,1,Y)
        for i in range(8):
            t=i*math.pi/4
            a.append(b(8+3.48*math.sin(t),2.2,8+3.48*math.cos(t),.73,6.7,.73,B if k=="lantern" else P))
        o[k]=a
    o["sconce"]=[b(8,2,15,4,8,2,B),b(8,4,11,1,1,7,G)]+disk(8,5,8,2,1,G)+disk(8,6,8,3,4,F)+disk(8,10,8,2,1,Y)
    return o

def floristry():
    o={}
    for k,m,lip in (("windowbox",X,H),("trough",P,G)):
        o[k]=[b(8,0,8,14,1,6,lip),b(8,1,8,15,3,7,m),b(8,4,8,16,1,8,lip),b(8,4.95,8,15,.05,7,D)]
        for x in (2,6,10,14):o[k].append(b(x,1.3,4.46,.65,2.5,.34,G if k=="trough" else M))
    o["ribbon"]=[b(8,0,8,14,1,6,W)]
    for x,m,h in [(3,F,5),(8,A,7),(13,U,4)]:
        o["ribbon"]+=disk(x,1,8,2.3,.38,K)+disk(x,1.38,8,1.93,h,m)+disk(x,1.38+h,8,2.3,.38,K)
        o["ribbon"]+=[b(x,1.76+h,8,1.2,.51,1.2,O),b(x,1,6,.93,h*.65,.3,m)]
    o["paper"]=box(8,0,8,11,5,8,W)
    for x,z,m,h in [(5,7,K,12),(8,9,F,15),(11,7,P,10),(5,10,J,14),(11,10,K,15)]:
        o["paper"]+=disk(x,.54,z,1.4,h,m)+disk(x,h+.54,z,.78,.12,D)+disk(x,6,z,1.46,.53,G)
    o["parcel"]=[b(8,0,8,3,6,3,K),b(8,5,8,6,2,5,K),b(8,7,8,8,1.5,6,P),b(8,4,8,3.24,1,3.3,A)]
    for s in (-1,1):o["parcel"]+=[b(8+s,4.5,6,1.7,.82,.74,A),b(8+s*.8,2.1,6.34,.6,2.65,.32,F)]
    for x,z,k in [(6,8,"pink_tulip"),(8,9,"peony"),(10,8,"white_tulip")]:o["parcel"]+=flower(k,x,7,z,.76)
    o["buckets"]=pot(8,8,4.9,6,Z,I)
    for y in (6,7.5,9):o["buckets"]+=disk(8,y,8,4.8,.64,Z)+disk(8,y+.64,8,5,.84,S)
    o["buckets"]+=disk(8,10.48,8,4.28,.1,I)
    o["can"]=pot(9,8,4,7,M,B)+[b(13,2,8,2,.88,1,G),b(14,2,8,1,6,1,G),b(12,7,8,4,1,1,G)]
    for i in range(6):o["can"].append(b(6-i,2+i,8,1.18,1.43,1.2,M))
    o["can"].append(b(1,8,8,1.9,1,2.4,G))
    o["mister"]=disk(8,0,8,3,1,B)+disk(8,1,8,3.75,4,J)+disk(8,5,8,2.7,.85,J)+disk(8,5.85,8,1.5,1.4,G)
    o["mister"]+=[b(8,7,8,.7,3.8,.7,B),b(8,10.6,8,2.7,.52,1.65,G),b(5.5,7,8,4.8,.86,.86,G),b(3,6.7,8,.62,1.55,1.55,B)]
    o["pots"]=pot(6,9,4,5,C)+pot(12,5,2.75,4,C)
    for i in range(3):
        y=5+i*2
        o["pots"]+=disk(6,y,9,3.8,.99,C)+disk(6,y+.99,9,4.27,1.02,O)
    o["pots"]+=disk(6,11,9,3.4,.1,D)
    o["twine"]=sum((disk(8,y,8,r,1.38,K if i%2 else H) for i,(y,r) in enumerate([(0,2),(1.35,3),(2.7,3.4),(4,3),(5.3,2)])),[])
    o["twine"]+=[b(4,0,7,5,.28,.36,H),b(2,0,8,.3,.28,2.3,H)]
    o["labels"]=pot(8,8,3,4,C)+label(7,4,7)+label(9,6,9,F)+[b(9,4,9,.4,2.1,.4,H)]
    o["seeds"]=[]
    for i in range(3):
        z=4+i*4
        o["seeds"].append(b(8,0,z,13,1+i*3,4,H))
        for x,m in zip((4,8,12),(F,Y,J)):
            y=1+i*3
            o["seeds"]+=[b(x,y,z,3.4,4,.42,P),b(x,y+1.8,z-.24,1.9,1.45,.11,m),b(x,y+.8,z-.24,1.47,.26,.12,M)]
    o["bulbs"]=box(8,0,8,13,3.1,10)
    for x in (4,8,12):
        for z in (6,10):
            o["bulbs"]+=disk(x,.54,z,1.85,2.47,O)+disk(x,3,z,1.22,.84,K)+[b(x,3.84,z,.62,1.31,.69,L)]
    o["bulbs"]+=label(10,3,11)
    o["moss"]=pot(8,8,6,4,H)+disk(8,4,8,5,.84,L)
    for i in range(6):o["moss"]+=disk(8+3*math.sin(i),4.83,8+3*math.cos(i),1.55,.6+i%3*.32,M if i%2 else L)
    o["fern"]=pot(8,8,4.4,5,B,G)
    for s in (-1,1):
        for z,h in [(5,2),(8,5),(10,3)]:
            o["fern"].append(b(8+s,5,z,.45,h+2,.44,M))
            for i in range(6):
                x=8+s*(1+i)
                y=5+h+(i if i<3 else 5-i)
                o["fern"]+=[b(x,y,z,1.12,1.16,.47,M),b(x,y+.2,z,1,1,3.2-i*.3,L if z!=8 else J)]
    for k,m,flowers in [("foxglove",W,["lilac","peony","lilac"]),("lavender",P,["allium","lilac","allium"]),
            ("roses",Z,["rose_bush","peony","rose_bush"]),("daisy",J,["oxeye_daisy","azure_bluet","oxeye_daisy"])]:
        a=pot(8,8,5,5,m,B if k=="foxglove" else m)
        for x,z,name in zip((5,8,11),(7,10,7),flowers):
            a+=flower(name,x,5,z,.91,A if k=="foxglove" else None)
        if k=="lavender":a+=[b(12,1,8,4,.7,1,P),b(14,1,8,1,4,1,P),b(12,4.3,8,4,.7,1,P)]
        o[k]=a
    o["wreath"]=[]
    for i in range(20):
        a=i*math.pi/10
        x,y=8+5.6*math.sin(a),8+5.6*math.cos(a)
        o["wreath"].append(b(x,y-1,14.5,2.2,2.2,1.8,M if i%3 else L))
        if 4<=i<=12:o["wreath"]+=[b(x,y-.94,13,1.95,1.9,1.6,A if i%2 else F),b(x,y-.35,12.2,.73,.7,.31,Y)]
    o["sprig"]=[b(8,14,8,1,2,1,H),b(8,13,8,4.4,1,.71,K)]
    for i in range(3):
        x=6+i*2
        o["sprig"]+=[b(x,3-i,8,.31,11+i,.35,M)]
        for j in range(6):o["sprig"].append(b(x+(-.66 if j%2 else .66),3-i+j*1.65,8,1.67,1.4,1.26,J if j%3 else M))
    o["dryer"]=[b(8,14,14,16,1,2,W)]
    for x,m in ((3,M),(8,U),(13,L)):
        o["dryer"]+=[b(x,7,13,.44,8,.45,L),b(x,11,13,1.25,1,1.25,K)]
        for i in range(-1,2):o["dryer"].append(b(x+i,4+abs(i),13,1.24,6-abs(i),1.4,m))
    o["bell"]=disk(8,0,8,3.7,.75,W)+disk(8,.75,8,3,.47,B)+disk(8,1.22,8,2.6,1.45,G)+disk(8,2.67,8,2,.85,G)+disk(8,3.52,8,.46,.84,B)+disk(8,4.36,8,1,.46,A)
    o["fan"]=pot(8,8,4,3,C)
    for y in range(12):
        for s in (-1,0,1):o["fan"].append(b(8+s*(1+y*.45),3+y,8,.72,1.07,.73,H))
        if y in (3,7,10):o["fan"].append(b(8,3+y,7.65,2.5+.9*y,.49,.58,K))
        if y<8:o["fan"]+=leaf(8,3+y,7.7,1 if y%2 else -1)
    o["delivery"]=box(8,0,8,14,5,10,W)+[b(8,1,2.9,4,2,.21,P)]
    for x,k in [(4,"blue_orchid"),(8,"peony"),(12,"dandelion")]:
        o["delivery"]+=disk(x,.54,8,1.9,4.4,C)+flower(k,x,4.94,8)
    o["terrarium"]=disk(8,0,8,4,.85,B)+disk(8,.85,8,3.75,.9,M)+flower("azure_bluet",8,1.75,8,.79)
    for x in (5.5,10.5):
        for z in (5.5,10.5):o["terrarium"].append(b(x,1,z,.27,9,.27,J))
    o["terrarium"]+=disk(8,10,8,3.95,.41,J)+disk(8,10.41,8,1.66,1.42,K)
    return o

def bakery():
    o={}
    o["tray"]=[b(8,0,8,16,1,16,O),b(8,1,8,15.8,.25,15.8,P)]
    o["steps"]=[b(8,0,8,16,1,16,W),b(8,1,12,16,3,8,V),b(8,4,12,16,.25,8,P),b(8,1,4,16,.25,8,P)]
    for x in (1,15):o["steps"].append(b(x,1.35,7.91,.45,2.46,.28,G))
    o["oven"]=[b(8,0,9,16,16,14,"mc_bricks"),b(8,0,1.7,16,2,2,I),b(8,2,1.76,12,7,.57,I),
        b(8,9,1.76,9,2,.57,I),b(8,11,1.76,5,1,.57,I)]
    for x in range(4,13):o["oven"].append(b(x,2.2,1.4,.97,1.45+(x*3)%5,.28,Q if x%2 else Y))
    for y,w in ((9,13),(10,11),(11,9),(12,7)):
        for s in (-1,1):o["oven"].append(b(8+s*w/2,y,1.34,1.6,1,1.4,K))
    o["oven"].append(b(8,12,1.37,6,1.4,1.38,K))
    for x in (2,14):o["oven"].append(b(x,2,1,1.3,7,1.1,B))
    for x in (4,6,8,10,12):o["oven"].append(b(x,2,.88,.42,3,.46,I))
    o["oven"].append(b(8,4.8,.88,10,.45,.43,I))
    o["flue"]=disk(8,0,8,4,16,I)+disk(8,1,8,4.57,1,B)+disk(8,14,8,4.57,1,B)
    for k,m in (("timer",R),("dial",I)):
        x,y,z=8,4 if k=="timer" else 8,8 if k=="timer" else 12
        a=[b(x,y-3.8,z,7,7.6,8,m),b(x,y-2.6,z,8.7,5.2,7.6,m),b(x,y-2.8,z-4,5.7,5.6,.48,P)]
        for i in range(12):
            ang=i*math.pi/6
            a.append(b(x+2.36*math.sin(ang),y+2.36*math.cos(ang)-.18,z-4.27,.34,.36,.21,I))
        for i in range(5):a.append(b(x-i*.31,y+i*.28,z-4.42,.42,.43,.24,V))
        if k=="timer":a+=disk(8,0,8,4.5,.57,I)+[b(8,7.8,8,3,1.32,1.5,G)]
        o[k]=a
    o["mixer"]=[b(8,0,8,9,1.25,14,R),b(8,1.25,13,5,10,4,R),b(8,10,8,6,4,14,R),
        b(8,14,8,4,.9,12,R),b(8,11.5,8,6.13,.68,14.1,P),b(8,9,5,2,1,2,I),b(8,6,5,.41,3,.41,Z),
        b(11.31,11.4,10,.81,.72,1,I)]
    o["mixer"]+=disk(8,1.25,5,2.7,1,Z)+disk(8,2.25,5,3.7,2,Z)+disk(8,4.25,5,4.5,1.63,Z)+disk(8,5.88,5,4,.09,S)
    o["mixer"].append(b(8,7.9,5,2,.19,.27,Z))
    for x in (7,9):o["mixer"].append(b(x,5.85,5,.24,2.15,.27,Z))
    o["scale"]=disk(8,0,8,4,1,W)+disk(8,1,8,1,11,G)+[b(8,10,8,13,.66,.72,B)]
    for x in (3,13):
        o["scale"]+=disk(x,4,8,2.8,.57,G)+disk(x,4.57,8,2.46,.18,B)
        for u in (-2,2):
            for i in range(5):o["scale"].append(b(x+u*(1-i/5),4.57+i*1.13,8,.45,1.18,.32,G))
    o["sieve"]=box(7,0,8,10,2.7,10,H)[1:]+[b(13.5,1,8,4.96,.8,1.12,O)]
    for i in range(9):o["sieve"]+=[b(i+3,.4,8,.22,.2,9,Z),b(7,.56,i+4,9,.2,.22,Z)]
    o["pin"]=[b(8,.83,8,16,1.35,1.35,W),b(8,0,8,9.6,3,2.1,H),b(8,.43,8,9.6,2.13,3,H)]
    for x in (2.85,13.15):o["pin"].append(b(x,.57,8,.67,1.85,1.85,B))
    o["dough"]=[b(8,0,8,15,.82,11,H)]
    for i in range(24):
        x=2+noise(i,7)%13
        z=3.5+noise(i,5)%10
        o["dough"].append(b(x,.82,z,.36+(i%3)*.17,.04,.36,P))
    # A folded, unbaked loaf on the work board, with a raised seam along the top.
    o["dough"]+=[b(8,.83,8,8,1.2,4.7,P),b(8,1.06,8,7.2,1.83,4.2,P),
        b(8,1.15,8,6,1,5.45,P),b(8,2.88,7.37,5.4,.59,2,P),b(8.22,2.88,9,4.57,.47,1.15,E)]
    o["bannetons"]=[]
    for i in range(10):o["bannetons"]+=disk(8,i*.85,8,4+(i%3)*.53,.86,H if i%2 else K)
    o["bannetons"]+=disk(8,8.49,8,3.66,.06,O)
    o["covered"]=pot(8,8,6,5,P,B)+[b(8,5.14,8,11,.45,11,"market_cloth"),b(8,5.56,8,7,.77,7,"market_cloth")]
    for z in (2.61,13.39):o["covered"].append(b(8,2,z,8,3.17,.31,"market_cloth"))
    o["starter"]=disk(8,0,8,3,1,J)+disk(8,1,8,3.4,5,K)+disk(8,6,8,3.4,2.5,J)+disk(8,8.5,8,3.6,1,P)+disk(8,9,8,3.7,.5,R)
    o["starter"]+=[b(8,4,4.6,3,1.75,.16,P),b(8,4.74,4.49,2,.21,.1,D)]
    for i in range(4):o["starter"].append(b(6.8,6.25+i*.49,4.6,.77,.15,.15,E))
    o["crocks"]=[]
    for x,z,r,h in [(5,9,3.8,9),(12,6,3,6)]:
        o["crocks"]+=disk(x,0,z,r,h,P)+disk(x,h,z,r+.24,.6,V)+disk(x,h+.6,z,1,.8,B)
        o["crocks"]+=[b(x,h*.5,z-r,3,2,.17,V),b(x,h*.5+.9,z-r-.12,2,.29,.15,E)]
    o["tins"]=[]
    for i in range(3):o["tins"]+=disk(8,i*1.45,8,4+i*.56,1.24,Z)+disk(8,i*1.45+1.24,8,4.2+i*.56,.22,I)
    o["tins"]+=disk(8,4.36,8,4.63,.09,S)
    o["rack"]=[b(x,0,z,.45,1.5,.45,I) for x in (2,14) for z in (3,13)]
    for z in (3,13):o["rack"].append(b(8,1.25,z,14,.38,.38,Z))
    for x in range(2,15):o["rack"].append(b(x,1.57,8,.22,.22,11,Z))
    o["peel"]=[b(8,0,15,8,6,.91,H),b(8,1,15,10,4,.93,H),b(8,6,15,1,10,1,O),b(8,14,15,1.12,1,1.12,V)]
    o["whisks"]=pot(8,8,3.4,6,P,V)+[b(7,6,8,.47,6,.48,H),b(7,11,8,1.82,3,.6,H),
        b(9,6,8,.48,4,.49,I),b(9,10,8,2,.29,.29,Z),b(9,14,8,2,.29,.29,Z)]
    for x in (8,9,10):o["whisks"].append(b(x,10,8,.25,4,.3,Z))
    o["apron"]=[b(8,0,15,9,7,.68,P),b(8,7,15,6,5,.68,"market_cloth"),b(8,5.9,15,11,.73,.84,V),
        b(8,1.5,14.61,5,2.8,.39,"market_cloth"),b(8,15,15,4,.42,.41,H)]
    for x in (6,10):o["apron"].append(b(x,12,15,.42,3.21,.42,H))
    o["mitts"]=[b(8,13,15,14,1,2,W)]
    for s in (-1,1):
        x=8+3*s
        o["mitts"]+=[b(x,10,14,.45,4,.52,H),b(x,3,14,3.6,7,1.35,"market_cloth"),
            b(x-s*2,5,14,1.39,2.8,1.34,V),b(x,9,14,3.9,1,1.5,V)]
    o["bags"]=[]
    for x,z,h in ((5,9,10),(11,6,8)):
        o["bags"]+=box(x,0,z,5,h,4,K)+[b(x,3,z-2,2.7,2.7,.26,V),b(x,4,z-2.16,1.58,.4,.1,P)]
    o["box"]=[b(8,0,8,12,5,10,P),b(8,5,8,12.6,.75,10.6,F),b(8,0,8,1.24,5.83,10.71,V),
        b(8,5.76,8,12.63,.09,1.2,V),b(8,5.86,8,1.47,.88,1.3,R)]
    for x in (6.6,9.4):o["box"].append(b(x,6,8,2,1.12,1,V))
    o["tickets"]=[b(8,11,15,16,1,1.6,B)]
    for i,x in enumerate((3,8,13)):
        o["tickets"]+=[b(x,5-i,14,3.8,6+i,.29,P),b(x,10.4,14,.58,1.64,.63,I)]
        for j in range(3):o["tickets"].append(b(x,9-j,13.84,2.6-j*.52,.22,.1,D))
    o["till"]=[b(8,0,8,13,3,11,W),b(8,.5,2.47,11,1.9,.29,O),b(8,1,2.1,3,.48,.61,G),
        b(8,3,8,12,1,10,B),b(8,4,11,12,5,4,G),b(8,9,11,8,3,3,B),b(8,9.38,9.45,7,2,.18,D)]
    for i in range(5):
        for j in range(3):o["till"].append(b(4+i*2,4,4+j*1.91,1.23,.59+j*.29,1.25,P if i!=4 else V))
        o["till"].append(b(5+i*1.5,9.8,9.34,.51,1.21,.1,Y))
    o["weight"]=box(8,0,8,12,1.6,7,W)
    for x,r in [(5,2.3),(9,1.46),(11.8,.85)]:
        o["weight"]+=disk(x,.54,8,r,r*1.48,B)+disk(x,.54+r*1.48,8,r*.38,r*.6,G)+disk(x,.54+r*2.08,8,r*.63,.45,G)
    o["cloth"]=[b(8,i*1.24,8,11-.18*i,1.24,7,"market_cloth" if i!=1 else P) for i in range(3)]
    o["sack"]=pot(8,8,5.6,7,P,K)+disk(8,7.13,8,4.3,.62,E)+[b(8,2,3.15,4,2.83,.33,V),b(8,3,2.95,2,.37,.15,P),
        b(9,7.75,8,3,.65,2.2,Z),b(12,8,8,4,.53,.69,H)]
    return o

def models():
    pieces=furniture()|floristry()|bakery()|finish()
    assert {"market_"+k for k in pieces}==set(CATALOG)
    return {"market_"+k:model(v,W) for k,v in pieces.items()}


def finish_pixel(k,x,y):
    n=noise(x//2,y//2)
    a,c=x-15.5,y-15.5
    if k=="bread_clock":
        r=math.hypot(a,c)
        if r>14:return ramp(W)[1]
        if r>13:return ramp(G)[2]
        if r>10 and abs(math.sin(6*math.atan2(a,c)))<.22:return ramp(I)[1]
        if r<1.5 or -7<c<1 and abs(a-c*.75)<1 or -9<c<1 and abs(a+c*.49)<1:return ramp(D)[1]
        return ramp(P)[2]
    if k in ("wainscot","beam"):
        m=M if k=="wainscot" else W
        if y in (0,2,25,30):return ramp(m)[4]
        if y in (1,4,27,31):return ramp(m)[0]
        if 4<y<25 and x%16 in (1,2,13,14):return ramp(m)[[0,4,3,0][(x%16-1)%4]]
        return ramp(m)[1+int(n>30)]
    if k in ("runner","green_runner"):
        m=V if k=="runner" else M
        if abs(a) in (12.5,14.5) or abs(abs(a)-7)<1 and y%4==0:return ramp(K)[3]
        if 4<abs(abs(a)-5)+abs(c)<6 or abs(a)+abs(c)<3:return ramp(P)[2]
        return ramp(m)[1+int(n>45)]
    if k=="rose_paper":
        u=a-3*math.sin(y*math.pi/16)
        if abs(a)+abs(c)<6:return ramp(A)[1 if abs(a+c)<1.5 else 3]
        if abs(u)<.8 or abs(abs(u)-4)+abs(abs(c)-8)<3.5:return ramp(M)[3]
        if abs(a)>14:return ramp(F)[2]
    else:
        if abs(a)<.78 and abs(c)<10 or 1<abs(a)<5 and -8<c<6 and (int(abs(a))+y)%5<2:return ramp(K)[3]
        if abs(a)+abs(c)<1 or abs(a)>14:return ramp(K)[4]
    return ramp(P)[3 if n>70 else 2]

def finish():
    o={k:[b(8,0,8,16,16,16,"market_"+k)] for k in ("wainscot","beam","rose_paper","grain_paper")}
    for k in ("runner","green_runner"):o[k]=[b(8,0,8,16,.34,16,{"*":W,"up":"market_"+k+"!"})]
    o["bread_clock"]=[b(8,1,15,14,14,2,W),b(8,1.5,13.93,13,13,.5,panel(G,"bread_clock"))]
    o["ledge"]=[b(8,12,12,16,2,8,P),b(8,10,13,16,2,6,P),b(8,9,14,16,1,4,K)]
    o["lace"]=[b(8,15,15,16,.65,.65,G)]
    o["swag"]=[]
    for i in range(8):
        v=abs(i-3.5)
        h=3+int(v)
        o["lace"]+=[b(1+i*2,15-h,14.8,2,h,.42,P if i%2 else E),b(1+i*2,14-h,14.8,.6,1,.44,Y)]
        o["swag"].append(b(1+i*2,10+v,14.7,2,2,1.7,L if i%2 else M))
        if i%2:o["swag"].append(b(1+i*2,10+v,13.55,1.9,1.8,.83,F if i%3 else N))
    o["ivy"]=[b(8,12,14,6,4,4,C),b(8,14,12,7,2,2,M)]
    for i in range(4):
        x=5+i*2
        o["ivy"].append(b(x,2+i,11,.41,13-i,.33,M))
        for j in range(5):o["ivy"].append(b(x+(.47 if j%2 else -.47),2+i+2*j,11,1.38,1.62,1,L if (i+j)%2 else J))
    o["basket"]=pot(8,8,5,4,H,B)
    for x,m in ((5,"pink_tulip"),(8,"peony"),(11,"pink_tulip")):o["basket"]+=flower(m,x,4,8,.68)
    for s in (-1,1):
        for i in range(10):o["basket"].append(b(8+s*(4-i*.42),3.5+i,9,.55,1.19,.55,I))
    o["basket"].append(b(8,13,9,.56,3,.56,B))
    for k in ("crown","wheat"):
        o[k]=[b(8,1,15,14,14,2,P),b(8,2,13.75,12,12,.54,M if k=="crown" else V)]
    for i in range(8):
        t=i*math.pi/4
        o["crown"].append(b(8+3.37*math.sin(t),6.45+3.37*math.cos(t),13,3.11,3.11,1.1,F if i%2 else A))
    o["crown"].append(b(8,6.22,12.43,3.6,3.6,2,G))
    o["wheat"].append(b(8,3,13,.89,10,1,G))
    for s in (-1,1):
        for i in range(3):
            o["wheat"]+=[b(8+s,5.2+2.4*i,13,1.37,1.03,1,G),b(8+s*2.25,6+2.4*i,13,1.4,1.67,1,Y)]
    o["shade_light"]=[b(8,9,15,3,6,2,B),b(8,13,10,1,1,9,G),b(8,11,6,1,2,1,B)]
    o["shade_light"]+=disk(8,10,6,2.7,1,M)+disk(8,9,6,4,1,M)+disk(8,7,6,2.5,2,Y)+disk(8,6,6,1.5,1,E)
    o["tea"]=disk(8,0,8,1.67,.46,G)+disk(8,.46,8,2.1,3,P)+disk(8,3.46,8,1.13,2.2,P)+flower("pink_tulip",8,5.66,8,.94)
    o["book"]=[b(8,0,8,11,.67,8,V),b(8,.67,8,10.4,.47,7.7,P),b(8,1.14,8,.18,.06,7.5,K),
               b(4,1.14,8,.38,.38,6.2,Q),b(4,1.14,4.6,.21,.21,.61,D)]
    for i in range(4):o["book"].append(b(10.7,1.14,6+i,3.22-i*.31,.06,.16,I))
    o["napkins"]=box(8,0,8,7,2,3.6,O)
    for i in range(5):o["napkins"].append(b(8,.54,7+i*.49,5.9,4+i*.45,.38,P if i%2 else E))
    o["shakers"]=box(8,0,8,8,.82,4,W)
    for x,m in ((6.3,P),(9.7,D)):
        o["shakers"]+=disk(x,.54,8,1.36,3.4,m)+disk(x,3.94,8,1.24,.71,Z)
        for u in (-.4,.4):o["shakers"].append(b(x+u,4.65,8,.24,.06,.24,I))
    o["wall_rack"]=[b(8,1,14,16,1.42,4,W),b(8,5,12,16,.43,.45,B)]
    for x in (.5,15.5):o["wall_rack"].append(b(x,2,14,.62,6,4,W))
    for x in (4.3,11.7):
        o["wall_rack"]+=[b(x,2.42,14,4.2,7,.76,P),b(x,3.82,14,6.8,4.3,.78,P),
            b(x,4,13.6,3.9,4,.21,J),b(x,4.47,13.46,3,3,.12,E)]
    return o
