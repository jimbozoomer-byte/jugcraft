"""Copper Kettle. Carved pub fittings, chalk menus and tea service."""
from home_art import model,paint,noise,palette
from blush_art import bar as b,disk
from home_oriel import sphere,ring
from home_vesper import table

W,H,B,G,P,Y,I,D,R,T,S,E="walnut honey bronze gilt cream butter iron ebony wine pine slate chalk".split()
DESIGNS=[
 ("bakery","Bakery Chalk Menu","blackboard wheat"),
 ("supper","Supper Chalk Menu","blackboard bowl"),
 ("sign","Copper Kettle Hanging Sign","iron_chain copper_ingot bowl"),
 ("bar","Panelled Tavern Bar","dark_oak_planks copper_ingot spruce_slab"),
 ("corner","Brass Corner Bar","dark_oak_planks copper_ingot gold_nugget"),
 ("back","Tavern Mug Rack","dark_oak_planks copper_ingot bowl"),
 ("drawer","Linen Cupboard","dark_oak_planks barrel white_carpet"),
 ("seat","Oxblood Bar Stool","dark_oak_planks copper_ingot red_wool"),
 ("booth","Buttoned Booth Seat","dark_oak_planks red_wool leather"),
 ("table","Trestle Supper Table","dark_oak_planks spruce_slab brown_carpet"),
 ("runner","Diamond Tavern Runner","red_carpet brown_carpet gold_nugget"),
 ("lamp","Copper Snug Lamp","copper_ingot lantern red_carpet"),
 ("pendant","Enamel Pub Pendant","copper_ingot lantern green_carpet"),
 ("bell","Brass Counter Bell","gold_nugget copper_ingot stone_button"),
 ("keys","Numbered Room Key Rack","tripwire_hook gold_nugget dark_oak_planks"),
 ("book","Inn Register","book tripwire_hook feather"),
 ("kettle","Hammered Copper Kettle","copper_ingot brick bowl"),
 ("pot","Lidded Soup Tureen","quartz bowl green_dye"),
 ("cups","Nested Tea Cups","quartz bowl green_carpet"),
 ("sugar","Sugar Bowl and Tongs","quartz bowl sugar"),
 ("napkins","Folded Linen Basket","white_carpet wheat bowl"),
 ("scales","Baker’s Balance","gold_nugget copper_ingot wheat"),
 ("cover","Bread Warming Basket","red_carpet wheat bowl string"),
 ("tray","Supper Place Setting","quartz bowl red_carpet")]
DESIGNS=[(k,n,r.replace("blackboard","black_dye paper dark_oak_planks")) for k,n,r in DESIGNS]
WOOD=set("bakery supper sign bar corner back drawer seat booth table runner keys book napkins cover".split())
LIGHT={"lamp":12,"pendant":14}
STORAGE={"drawer"}
CATALOG={"kettle_"+k:(n,r,"axe" if k in WOOD else "pickaxe",2 if k=="runner" else 1,"facing") for k,n,r in DESIGNS}
MESSAGES={
 "bakery":"Crouch and talk to the town baker to order. Open %s to %s.",
 "supper":"Crouch and talk to the innkeeper to order at any hour. Talk normally for supplies.",
 "line":"%s × %s   ·   %s Jugs"}
def chalk(k,x,y):
    def tone(m,i):return palette(m)[i]
    u,v=x-15.5,y-15.5
    if min(x,y,31-x,31-y)<2:return tone(W,2)
    if abs(u)==13.5 or abs(v)==13.5:return tone(G,2)
    if 5<=y<=14:
        if k=="bakery":
            if ((u/9)**2+((y-11)/5)**2<=1 and y<=13):
                return tone(E,3) if (x+y//2)%5==0 and y<11 else tone(H,3)
        else:
            if 10<=y<=14 and abs(u)<9-(y-10):return tone(P,3) if y>10 else tone(H,3)
            if 5<=y<=8 and (x+y//2)%4==0 and abs(u)<6:return tone(E,2)
    if y in (17,25) and abs(u)<10:return tone(G,2)
    if 18<y<25 and y%2 and (5<x<19-y%3 or 23<x<26) and noise(x,y)>10:return tone(E,2)
    return tone(T,0 if noise(x,y)>14 else 1)

def paintings():
    return {"kettle_"+k:paint(32,lambda x,y:chalk(k,x,y)) for k in ("bakery","supper")}

def cup(x,y,z,m=P):
    return disk(x,y,z,1.2,.63,m)+disk(x,y+.63,z,1.6,1.67,m)+disk(x,y+2.30,z,1.37,.07,W)+[
        b(x+1.94,y+1.91,z,1,.37,.5,m),b(x+2.37,y+.86,z,.32,1.15,.5,m),b(x+1.92,y+.81,z,.99,.36,.5,m)]

def models():
    o={}
    for k in ("bakery","supper"):
        o[k]=[b(8,0,15,16,16,2,{"*":W,"north":"kettle_"+k+"!"}),b(8,.02,13.47,16,.51,1.22,H),
              b(4,.53,13.62,2,.27,.29,E)]
    o["sign"]=[b(8,14,8,16,1.5,1.66,W),b(8,1,8,14,10,1.54,T),b(8,.5,8,14,.5,1.64,G)]
    for s in (-1,1):
        o["sign"]+=[b(8+s*5,11,8,.7,3,.7,I),b(8,3,8+s*.83,6,4,.37,B),
                    b(8,7,8+s*.83,4,.64,.38,G),b(4,5,8+s*.83,2,1,.38,B),
                    b(2.9,6,8+s*.83,1,1,.38,B),b(11.7,4,8+s*.83,1.44,2,.38,G),
                    b(8,7.64,8+s*.83,1,.74,.38,G)]
    for k in ("bar","corner","drawer"):
        o[k]=[b(8,0,8.4,15.6,14.6,15.2,W),b(8,14.6,8,16,1.4,16,H),b(8,13.88,8,16,.72,16,G)]
        for x in (4.3,11.7):
            o[k]+=[b(x,2,.59,6.63,10,.42,H),b(x,2.57,.33,5.6,8.86,.18,W)]
            if k=="drawer":o[k].append(b(x,9,.14,1.44,.55,.26,G))
        if k=="corner":
            for x in (.7,15.3):o[k].append(b(x,0,.37,1.18,13.9,.71,B))
        else:o[k].append(b(8,1,.45,15,.37,.76,G))
    o["back"]=[b(8,0,15,16,16,2,W)]
    for y in (0,7):
        o["back"].append(b(8,y,11,16,1,6,H))
        for i,x in enumerate((2.47,7.6,12.72)):o["back"]+=cup(x,y+1,11,(P,B,T)[(i+y)%3])
    o["seat"]=disk(8,0,8,4.36,.74,W)+disk(8,.74,8,1.24,9.26,B)+disk(8,3.5,8,3.4,.41,G)+disk(8,10,8,5.7,.83,G)+disk(8,10.83,8,5.62,1.2,R)
    o["booth"]=table(W,W,6,16,14)+[b(8,6,7,16,2.1,12,R),b(8,6,14,16,10,3.5,R),b(8,15.44,14,16,.56,4,H)]
    for x in (3,8,13):
        for y in (10,13):o["booth"].append(b(x,y,12.19,.6,.6,.29,G))
    o["table"]=[b(8,14.49,8,16,1.51,16,H),b(8,4,8,12,1,1,W)]
    for x in (3,13):o["table"]+=[b(x,0,8,2,1,12,W),b(x,1,8,1.7,12.49,4,W),b(x,13.49,8,2,1,13,W)]
    o["runner"]=[b(8,0,8,14,.39,16,R)]
    for s in (-1,1):
        o["runner"].append(b(8+6*s,.39,8,.42,.04,16,Y))
        for i in range(5):
            for t in (-1,1):
                if (i==0 and s<0) or (i==4 and t<0):continue
                o["runner"].append(b(8+i*s,.39,8+t*(4-i),.95,.07,.95,Y))
    o["lamp"]=disk(8,0,8,3,.67,B)+[b(8,.67,8,.61,6,.61,G)]+sphere(8,7,8,2,Y)
    o["pendant"]=disk(8,15,8,2,1,W)+[b(8,9,8,.56,6,.56,G)]+sphere(8,7,8,2.5,Y)
    for k,m in (("lamp",R),("pendant",T)):
        for i in range(4):o[k]+=disk(8,7+i,8,5-i*.68,1,G if i==0 else m)
    o["bell"]=disk(8,0,8,3.56,.78,D)+disk(8,.78,8,3.29,.43,G)+disk(8,1.21,8,2.75,1.54,G)+disk(8,2.75,8,2,.76,G)+[b(8,3.51,8,.5,.86,.5,I),b(8,4.37,8,1.72,.29,1.72,G)]
    o["keys"]=[b(8,2,15,15,12,2,W),b(8,13,14,15,1,1.6,H)]
    for i,x in enumerate((3,8,13)):
        o["keys"]+=[b(x,10,13.51,.6,.65,1.3,I)]+ring(x,9,13,1.31,G,w=.33)
        o["keys"]+=[b(x,4,13,.38,3.8,.36,G),b(x+.42,4.42,13,1.1,.51,.38,G),b(x,10.97,13.91,2.8,1.51,.21,P)]
        for j in range(i+1):o["keys"].append(b(x-.33*i+j*.66,11.25,13.74,.23,.91,.15,W))
    o["book"]=[b(7,0,8,12,.39,9,R),b(7,.39,8,11.5,.57,8.42,P),b(7,.96,8,.2,.05,8.4,H)]
    for x in (4.3,9.7):
        for i in range(5):o["book"].append(b(x,.96,6+i,3.5-i%2,.05,.18,I))
    o["book"]+=disk(14,0,7,1.16,2,D)+[b(14,2,7,.27,5,.27,G)]
    for i in range(4):o["book"].append(b(14+i*.25,4+i,7,1.12,1,.31,E))
    for k,m in (("kettle",B),("pot",P)):
        o[k]=disk(8,0,8,3,.61,G)+disk(8,.61,8,4,3.52,m)+disk(8,4.13,8,3.87,.42,G)+disk(8,4.55,8,3.18,.66,m)+disk(8,5.21,8,.92,.85,G)
    o["kettle"]+=ring(8,5.59,8,4,D,w=.63)
    for i in range(4):o["kettle"].append(b(3.85-i,2+i*.93,8,1.31,1.63,1.55,B))
    for s in (-1,1):o["pot"].append(b(8+s*4.7,3,8,2,.63,1.36,G))
    o["cups"]=[]
    for x,n in ((4.6,3),(10.7,2)):
        o["cups"]+=disk(x,0,8,2.83,.41,P)
        for i in range(n):o["cups"]+=cup(x,.41+i*1.62,8,T if i==1 else P)
    o["sugar"]=disk(7,0,8,2.4,.56,G)+disk(7,.56,8,3.54,2.4,P)+disk(7,2.96,8,3.19,.06,H)
    for i in range(6):o["sugar"].append(b(5.4+i%3*1.58,3.02,7.17+i//3*1.56,1.49,1+(i%2)*.44,1.49,E))
    for x in (11.7,12.7):o["sugar"].append(b(x,0,8,.29,.38,7,I))
    o["sugar"].append(b(12.2,0,11.4,1.17,.38,.29,I))
    for k,m in (("cover",R),("napkins",P)):
        o[k]=disk(8,0,8,4.7,1,W)+disk(8,1,8,5.5,2,H)+disk(8,3,8,5.7,.5,W)
        for i in range(5):
            if k=="cover":o[k].append(b(8,3.5+i*.22,8,9-i*.8,.26,6.47,P if i==3 else m))
            else:o[k].append(b(4.6+i*1.69,3.5,8,1.6,2.8+i%2,5,m))
        if k=="cover":o[k].append(b(8,4.6,8,1,.57,1,G))
    o["scales"]=disk(8,0,8,3.2,.8,W)+[b(8,.8,8,.7,11,.7,G),b(8,10,8,11,.6,.6,G)]
    for x in (3,13):
        o["scales"]+=disk(x,4,8,2.8,.5,B)
        for s in (-1,1):
            for i in range(6):o["scales"].append(b(x,4.5+i,8+s*(2.05-.35*i),.29,1.15,.46,G))
    o["tray"]=disk(6,0,8,4.4,.44,P)+disk(6,.44,8,3.45,.13,T)+disk(6,.57,8,3.14,.11,P)
    o["tray"]+=[b(6,.68,8,3,.24,5,R),b(6,.92,8,3,.14,.43,Y),b(11,0,8,.44,.33,7,I),
                b(12.5,0,8,.41,.33,7,I),b(12.5,0,10.9,1.46,.31,1.32,I)]
    assert set(o)=={k for k,*_ in DESIGNS}
    return {"kettle_"+k:model(v,W) for k,v in o.items()}
