"""Star Husbandry stable. North-facing models in sixteenths. Original tack and woven motifs."""
from home_art import model, noise, paint, palette, octagon
from blush_art import bar as b, cut, disk

W,O,D,H,B,G,I,S,P,T,L,R,V,F,A,C,E,J=("walnut oak ebony honey bronze gilt iron slate cream linen leaf ruby wine pine butter clay reed jade").split()
Y="stable_spruce"
N="stable_indigo"
Z="stable_silk"
M="stable_oats"
Q="stable_hide"
K="stable_twill"
DESIGNS=[
 ("ledger","Stud Farm Ledger","writable_book leather feather gold_nugget"),
 ("tack_locker","Brass Tack Locker","barrel spruce_planks gold_nugget tripwire_hook"),
 ("grain_bin","Oat Bin","barrel wheat spruce_planks iron_nugget"),
 ("rug_chest","Blanket Chest","barrel blue_wool spruce_planks leather"),
 ("groom_bench","Groom's Workbench","spruce_slab brush barrel copper_ingot"),
 ("saddle_tree","Chestnut Saddle on a Stand","saddle spruce_fence leather iron_nugget"),
 ("halter","Brass Buckled Halter","lead leather gold_nugget spruce_slab"),
 ("reins","Bridle and Reins","lead leather iron_nugget dark_oak_slab string"),
 ("panniers","Caravan Panniers","leather barrel string orange_wool"),
 ("groom_box","Open Grooming Caddy","brush leather spruce_slab stick"),
 ("brushes","Curry Comb and Body Brush","brush iron_nugget leather"),
 ("oils","Saddle Soap and Oil","honeycomb glass_bottle leather yellow_dye"),
 ("silk_basket","Basket of Combed Silk","string string wheat spruce_slab"),
 ("distaff","Silk Distaff","stick string spruce_planks white_wool"),
 ("reel","Hand Winding Reel","string spruce_fence copper_ingot stick"),
 ("water","Enamel Water Pail","water_bucket iron_nugget blue_dye"),
 ("oats","Oats and Scoop","wheat bowl iron_nugget stick"),
 ("treats","Apple and Carrot Trug","apple carrot spruce_slab stick"),
 ("hay_net","Knotted Hay Net","lead hay_block string tripwire_hook"),
 ("salt","Rose Salt Lick","pink_dye stone copper_ingot spruce_slab"),
 ("manger","Slatted Hay Rack","hay_block spruce_fence spruce_slab"),
 ("lantern","Horseshoe Stable Lamp","lantern gold_nugget iron_ingot spruce_slab"),
 ("shoe","Lucky Horseshoe","iron_ingot iron_nugget spruce_slab"),
 ("nameplate","Bay Horse Stall Plaque","item_frame brown_dye gold_nugget spruce_slab"),
 ("donkey","Long Ear Stall Plaque","item_frame gray_dye gold_nugget spruce_slab"),
 ("llama","Llama Stall Plaque","item_frame white_dye gold_nugget spruce_slab"),
 ("camel","Camel Stall Plaque","item_frame orange_dye gold_nugget spruce_slab"),
 ("rosettes","Show Rosettes","red_wool blue_wool yellow_wool gold_nugget spruce_slab"),
 ("cup","Gilt Show Cup","gold_ingot bowl dark_oak_slab iron_nugget"),
 ("steps","Two Step Mounting Block","spruce_stairs spruce_slab iron_nugget"),
 ("post","Brass Topped Hitching Post","spruce_log lead gold_nugget"),
 ("rail","Striped Schooling Rail","red_dye white_dye stick spruce_fence"),
 ("boots","Riding Boots and Boot Jack","leather_boots spruce_slab iron_nugget"),
 ("stall_front","Painted Stall Front","spruce_planks spruce_slab green_dye iron_bars"),
 ("stall_grille","Arched Stall Grille","iron_bars spruce_slab green_dye gold_nugget"),
 ("bedding","Loose Straw Bedding","wheat wheat yellow_carpet"),
]
BLANKETS=[("midnight","Midnight Star","blue",N,G),("clover","Clover Diamond","green",Y,J),("parade","Parade Chevron","red",V,A)]
for k,label,dye,_,_ in BLANKETS:
    DESIGNS.extend([(k+"_rail",label+" Saddle Blanket",dye+"_wool white_wool stick spruce_slab"),
                    (k+"_roll",label+" Bedroll",dye+"_wool leather string")])
CATALOG={"stable_"+k:(n,recipe,"pickaxe" if k in ("lantern","water","cup","shoe","stall_grille") else "axe",1,"facing")
         for k,n,recipe in DESIGNS}
STORAGE={"tack_locker","grain_bin","rug_chest","groom_bench"}
COLORS={"stable_salt":"b27064 d5927d e6ad93 f2c7a8 ffddbe",Y:"183232 20403b 285449 346353 427666",N:"182446 22355c 314574 415288 5468a0",
        Z:"ad99a1 c5b6b3 e5d8c8 f8ead6 fff8ee",M:"9a6023 b77d35 d69e48 e7b954 f7d87e",
        Q:"542621 773420 984927 b36131 d8884e",K:"493137 573d45 735057 906468 b4867a"}
def ramp(m):
    return [tuple(bytes.fromhex(v)) for v in COLORS[m].split()] if m in COLORS else palette(m)

def weave(k,base,trim):
    tones=[ramp(m) for m in (base,trim,P,D)]
    def pixel(x,y):
        u,v=x%16,y%16
        a,b=abs(u-7.5),abs(v-7.5)
        ink=0
        if y in (0,31,4,27):ink=3
        elif y in (1,30,5,26):ink=1
        elif y in (2,3,28,29):ink=2 if (x+y//2)%4<2 else 0
        elif k=="midnight":
            b=abs(y-15.5)
            if a+b<=3 or min(a,b)<1 and max(a,b)<6:ink=2
            elif a+b<=5 or min(a,b)<1 and max(a,b)<7:ink=1
            elif a==b==5.5:ink=2
        elif k=="clover":
            b=abs(y-15.5)
            if a+b in (5,8):ink=2
            elif a+b in (4,6,7) or a+b<=2:ink=1
        else:
            t=int(y-a)%10
            ink=2 if t<2 else 1 if 3<=t<=5 else 0
        return tones[ink][1+(x+y)%2+(noise(x,y)>72)]
    return paint(32,pixel)

def paintings():
    out={}
    for m in COLORS:
        tones=ramp(m)
        def pixel(x,y):
            if m==M:n=noise(x//2,(y+x//2)%16)
            elif m==Z:n=noise((x+y//4)%16,y//4)
            elif m==Q:n=(noise(x,y)+2*noise(x//4,y//3))//3
            else:n=(noise(x,y)+noise(x//2,y//5))//2
            return tones[min(4,n//21)]
        out[m]=paint(16,pixel)
    for k,_,_,base,trim in BLANKETS:out["stable_weave_"+k]=weave(k,base,trim)
    return out

def studs(xs,ys,z,metal=G):
    return [b(x,y,z,.65,.65,.35,metal) for x in xs for y in ys]

def loop(x,y,z,w,h,u,mat):
    return [b(x,y,z,w,u,u,mat),b(x,y+h-u,z,w,u,u,mat)]+[
        b(x+s*(w-u)/2,y+u,z,u,h-2*u,u,mat) for s in (-1,1)]

def tray(x,y,z,w,d,h,wood):
    return [b(x,y,z,w,.8,d,wood)]+[b(x,y+.8,z+s*(d-.7)/2,w,h-.8,.7,wood) for s in (-1,1)]+[
        b(x+s*(w-.7)/2,y+.8,z,.7,h-.8,d-1.4,wood) for s in (-1,1)]

def brush(x,y,z,mat):
    return [b(x,y,z,3.4,.9,5,T),b(x,y+.9,z,3.8,.8,5.4,mat),b(x,y+2.4,z,3.8,.45,1.7,Q)]+[
        b(x+s*1.75,y+1.7,z,.37,.74,1.7,Q) for s in (-1,1)]

def storage(k):
    face={"tack_locker":Y,"grain_bin":O,"rug_chest":N,"groom_bench":Y}[k]
    out=[b(8,0,8.5,16,1,15,D),b(8,1,8.5,16,14,15,W),b(8,15,8,16,.93 if k=="rug_chest" else 1,16,O)]
    if k=="tack_locker":
        for x in (4.25,11.75):
            out.extend([b(x,1.5,.75,7.25,13,.5,face),b(x,2,.4,5.9,10,.25,Y)])
            for y in (10,11,12):out.append(b(x,y,.24,4,.45,.16,D))
            out.append(b(x+(1 if x<8 else -1)*2,5,.22,.6,2.8,.38,G))
    elif k=="grain_bin":
        for i in range(6):out.append(b(1.75+i*2.5,1.4,.73,2.43,13,.5,O if i%3 else H))
        for y in (2,12):out.append(b(8,y,.38,16,1.25,.35,I))
        out+=studs([1,6,10,15],[2.3,12.3],.18)
        out.append(b(8,4,.34,7,7,.36,W))
        out+=cut(["...a...","..aaa..",".a.a.a.",".aaaaa.","...a...","...a..."],8,10.6,.1,.91,.15,a=A)
    elif k=="rug_chest":
        out.extend([b(8,1.5,.8,15,9,.4,N),b(8,10.8,.8,15,3.9,.4,N)])
        for x in (2,14):out+=[b(x,1,.43,1.7,14,.4,Q),b(x,15.93,8,1.7,.07,16,Q)]
        out+=studs([2,14],[2,9,12,14],.18)
        out+=loop(8,7,.31,3,3,.55,G)+[b(8,9,.3,1.6,3,.5,G)]
    else:
        for y in (1.4,6,10.6):
            out+=[b(8,y,.8,15,4,.4,Y),b(8,y+1.4,.36,5,.75,.54,G)]+studs([2,14],[y+1.5],.31)
    return out

def saddle():
    out=[b(8,6,8,11,2,6,W),b(8,8,8,12,1,10,N),b(8,9,8,11,1.4,8,Q)]
    for x in (3,13):
        out.extend([b(x,0,8,1.7,1,11,W),b(x,1,8,1.3,5,1.5,O)])
    for s in (-1,1):
        z=8+s*4.6
        out.extend([b(8,4,z,12,4,1,N),b(8,4.4,z+s*.51,12,.52,.14,G),
                    b(8,6,8+s*4,9,3.7,1.3,Q),b(8,5,8+s*4,6,1,1.3,Q),
                    b(8,3,z+s*.18,1.2,6,.62,D)])
        out+=loop(8,1.8,z+s*.32,3.5,2.6,.45,S)
    out.extend([b(3,10,8,2,1.5,7,Q),b(2.5,11.5,8,1.5,1,6,Q),
                b(12,10,8,2,1.5,6,Q),b(12,11.5,8,1.3,1.7,1.3,D),b(12,13.2,8,2.3,.7,2.3,Q)])
    return out+studs([4,12],[8],3.14)

def cloth(k,base,trim,roll):
    art="stable_weave_"+k+"!"
    if roll:
        out=[b(8,0,8,13,5.7,6,{"*":base,"up":art}),
             b(8,1,8,13,3.7,8,{"*":base,"north":art,"south":art})]
        for x in (3.5,12.5):
            out.extend([b(x,0,8,1.35,6,6.2,Q),b(x,1,8,1.35,3.9,8.25,Q)])
            out+=loop(x,1.9,3.8,2,1.9,.33,G)
        for x in (1.42,14.58):
            out.extend([b(x,1.3,8,.13,3,4,trim),b(x,1.8,8,.16,2,3,base),b(x,2.5,8,.2,.55,1.3,P)])
        return out
    out=[b(8,12,8,16,1.3,1.4,O),b(8,13.3,8,12,1,3,base)]
    for x in (1,15):out.extend([b(x,0,8,1.5,1,9,W),b(x,1,8,1.5,11,1.5,W),b(x,13.3,8,1.45,.65,1.45,G)])
    for z,y,side in [(6.88,4,"north"),(9.12,2,"south")]:
        out.append(b(8,y,z,12,13.3-y,.76,{"*":base,side:art}))
        for i in range(12):out.append(b(2.5+i,y-1,z,.47,1,.36,trim if i%3==0 else P))
    return out

def tack(wide):
    out=[b(8,13.5,15.25,15,2.5,1.5,W),b(8,13,13,2,1.4,4,B),b(8,13,11.3,2,2,.6,G)]
    out+=studs([2,14],[14.35],14.4)
    hue=D if wide else Q
    out+=loop(8,4.5,12.75,8,8.9,.86,hue)
    out+=[b(8,6.4,12.23,9,1.2,.55,hue),b(8,4.6,12.16,7,.42,.44,S)]
    for x in (4.45,11.55):
        out+=loop(x,7.9,12.16,1.55,2,.29,G)+loop(x,3.9,12.15,2,2,.38,G)
    # A loose lead hangs below the buckle in a smaller curve.
    if not wide:
        for s in (-1,1):
            out.append(b(8+s*1.65,2.65,12,.44,2.7,.42,E,turn=("z",-s*45,[8+s*1.65,4,12])))
        out.extend([b(8,2.72,12,1.6,.45,.42,E),b(8,1,12,.48,1.8,.42,E),b(8,.42,12,.8,.6,.75,O)])
    if wide:
        out+=loop(8,1.4,11.6,10,9,.45,D)
        out+=[b(8,10,11.6,10,.53,.45,Q)]
    else:out+=studs([5,8,11],[6.7],11.85)
    return out

def ledger():
    out=[b(8,0,8,14,.6,10,Y),b(8,.6,8,1,.6,10,Q)]
    for x in (4.7,11.3):
        out.append(b(x,.6,8,6.1,.68,9,T))
        out.append(b(x,1.28,8,6,.16,8.8,P))
        for i in range(5):
            out.append(b(x,1.44,5.2+1.35*i,4.7,.06,.23,V if i==0 else K))
        out.append(b(x-1,1.44,8,.24,.055,7,G))
    out.extend([b(8,1.22,3,.59,.23,4,R),b(2,0,14,2,1.8,2,I),b(2,1.8,14,1.4,.6,1.4,G)])
    for i in range(7):
        out.append(b(2+i*.55,2.4+i*.8,14,.63,1,.45,W))
        if i in range(2,7):out.append(b(2+i*.55,2.7+i*.8,14.27,2 if i!=6 else 1,1,.25,P))
    return out

def shoe(x,y,z,mat):
    a=[b(x,y,z,4,1.3,1,mat)]
    for s in (-1,1):
        a.extend([b(x+s*2.4,y+.7,z,1.6,1.5,1,mat),b(x+s*3.3,y+2,z,1.35,4,1,mat),
                  b(x+s*3.2,y+6,z,1.75,1,1,mat)])
        a+=studs([x+s*3.3],[y+2.4,y+4.6],z-.51,D)
    return a

HEADS={
 "nameplate":("..t...t....","..tttttt...","..dttttt...","..dtptdt...","..dttttgt..","..dttgtgtt.",".ddttg.ttt.",".ddttt..dd.",".dtttt....."),
 "donkey":(".tt....tt..",".tpt..tpt..","..tttttt...","..dtttdt...",".ddtttttt..",".ddttgttpp.",".ddttgtppd.",".dtttt..pp.",".ttttt....."),
 "llama":("..t..t.....","..tttt.....",".ttttttt...",".ttttdppp..","..ttttppd..","..tttt.pp..","..ggrg.....","..trtt.....",".ttgtt....."),
 "camel":(".....tt....","....ttttt..","....ttdtttt","....tttggtd","....ttr.ttt","....ggr....","...tttr....","tt.tttt....","ttttttt....")}
def plaque(k):
    out=[b(8,2,15.4,15,12,1.2,W),b(8,2.6,14.7,14,10.8,.32,N if k!="donkey" else Y)]
    mat={"nameplate":Q,"donkey":S,"camel":H,"llama":P}[k]
    out+=cut(HEADS[k],8,12.5,14.36,1,.35,t=mat,p=T,d=D,g=G,r=R)
    return out+studs([2,14],[3.35,12.1],14.41)

def pile(x,y,z):
    out=[b(x,y,z,10,1.8,9,M)]
    for i in range(15):
        a=x-4.6+(i*7%13)*.72
        d=z-3+(i*5%7)
        out.append(b(a,y+1,d,.84,1.5+i%4*.49,1.4,A if i%3 else E,turn=("z",22.5 if i%2 else -22.5,[a,y+1,d])))
    return out

def panniers():
    out=[b(8,7,8,8,.75,4,Q)]
    for x in (4,12):
        out.extend([b(x,0,8,7,8,10,E),b(x,8,8,7.45,1,10.5,Q),
                    b(x,5,2.6,6,3.3,.8,C),b(x,4,2,1.45,4.3,.65,D)])
        out+=loop(x,4.65,1.55,2,1.8,.35,G)
        for z in (5,11):out.append(b(x,9,z,1.3,.38,1.6,Q))
    return out

def supply():
    o={}
    o["groom_box"]=tray(8,0,8,14,10,4,Y)+[b(8,1,8,1,7,9,O),b(8,8,8,1,1.2,10,Q)]
    o["groom_box"]+=brush(11.3,2.5,8,Q)+[b(4.3,1,6,3,5,3,J),b(4.3,6,6,2,1,2,G),
        b(4.5,1,10,4,5.5,.6,S)]+[b(3+i,6.5,10,.5,1.5,.6,S) for i in range(4)]
    o["brushes"]=brush(11,0,8,Q)+[b(5,0,8,4,1,4,I),b(5,1,8,4,.6,4,Y),b(5,1.6,8,4,.4,1.2,Q)]
    o["oils"]=octagon(10,0,7,3,1,B)+octagon(10,1,7,2.75,.36,A)+[
        b(5,0,10,3.5,4.4,3.5,Y),b(5,4.4,10,1.9,1.4,1.9,Y),b(5,5.8,10,2.2,.7,2.2,E),
        b(5,1,8.19,2.9,2,.16,T),b(5,1.8,8,.9,.7,.27,Q)]
    o["silk_basket"]=octagon(8,0,8,5,3.8,E)+octagon(8,3.7,8,5.4,.65,H)
    for i,(x,z,h) in enumerate([(5,7,2),(9,6,2.5),(8,9,3.6),(11,9,1.4),(5,10,1.7)]):
        o["silk_basket"]+=disk(x,4.3+.01*i,z,2,h,Z)+[b(x,4.3+h,z,2,.6,2,P)]
    o["silk_basket"]+=[b(8,3,2.47,1.25,2,.5,Z),b(8,2.2,2.46,.6,1,.48,P)]
    o["distaff"]=octagon(8,0,8,4,1,W)+[b(8,1,8,1.35,15,1.35,O),b(8,6.5,8,3,2,3,Z),b(8,13,8,3,1.4,3,Z),
            b(8,8.5,8,4.5,4.5,4.5,Z),b(8,10,8,4.7,.56,4.7,V),b(10.1,4,6,.23,6,.23,P),b(10.1,2,6,1.5,2,1.5,Z)]
    o["reel"]=[b(8,0,8,11,1,8,W),b(8,7,8,13,1.2,1.2,B),b(8,5,8,7,5,5,Z),b(15,4,8,1,4,1,B),b(15,4,6,.9,.9,4,Q)]
    for x in (3,13):o["reel"].append(b(x,1,8,1.3,8,2,W))
    for x in (4,12):o["reel"].append(b(x,4,8,.8,7,7,O))
    o["water"]=octagon(8,0,8,4.9,7,N)+octagon(8,7,8,5,.55,P)+octagon(8,7.55,8,4.35,.09,J)+loop(8,6.3,8,10.5,6,.44,S)
    o["water"]+=[b(9,7.65,6,2.2,.06,.28,P)]
    o["oats"]=octagon(8,0,8,5,4,O)+octagon(8,4,8,5.4,.7,W)+octagon(8,4.7,8,4.7,.2,M)
    o["oats"]+=tray(6,4.9,8,4,4,1.4,S)+[b(6,5.7,8,2.6,.2,2.5,M),b(11,5.4,8,6,.8,1,O)]
    o["treats"]=tray(8,0,8,14,10,3,O)+loop(8,1,8,14,8,.9,E)
    for i,(x,z) in enumerate([(4,6),(7,6),(10,6),(5,10),(11,10)]):
        if i%2==0:o["treats"]+=[b(x,2,z,2.8,2.4,2.8,R),b(x,4.4,z,.4,1,.4,W),b(x+.5,5,z,1,.33,.65,L)]
        else:o["treats"]+=[b(x,2,z,1.8,2,2,C),b(x,4,z,1,1.4,1,L)]
    return o


def yard():
    o={}
    o["hay_net"]=[b(8,15,13,1,1,6,I),b(8,12,11,1.5,3,1.5,E),b(8,10,11,5,2,5,M),
        b(8,3,11,8,7,8,M),b(8,1,11,5,2,5,M),b(8,0,11,2,1,2,E)]
    for y in (3,6,9):o["hay_net"].append(b(8,y,11,8.35,.41,8.35,E))
    for i in (-3,0,3):
        for s in (-1,1):
            o["hay_net"].extend([b(8+i,2.8,11+s*4.12,.4,7.5,.25,W),b(8+s*4.12,2.8,11+i,.25,7.5,.4,W)])
    for s in (-1,1):
        for x in (5.2,8,10.8):
            o["hay_net"].append(b(x,3.6,11+s*4.33,.32,6.2,.24,T,turn=("z",s*22.5,[x,6.7,11])))
            o["hay_net"].append(b(x,3.6,11+s*4.37,.32,6.2,.24,E,turn=("z",-s*22.5,[x,6.7,11])))
        o["hay_net"].append(b(8+1.6*s,10.3,11,.42,3.6,.42,W,turn=("z",s*45,[8+1.6*s,12,11])))
    o["salt"]=tray(8,0,8,10,10,1.7,W)+octagon(8,1,8,3.7,5,"stable_salt")+octagon(8,6,8,3.4,.65,"stable_salt")
    o["salt"]+=[b(8,6.65,8,1,.25,1,B),b(8,.4,3,.7,.8,.32,G)]
    o["manger"]=tray(8,3,8,15,12,3,W)+pile(8,7,8)+[b(8,4,8,11,3,10,M)]
    for x in (1.4,14.6):
        for z in (3,13):o["manger"].append(b(x,0,z,1.6,10,1.6,O))
    for z in (2.3,13.7):
        o["manger"].append(b(8,9,z,15,1,1,O))
        for x in (4,6.7,9.4,12):o["manger"].append(b(x,5.9,z,1,3.1,.8,E))
    o["shoe"]=[b(8,2,15.35,12,12,1.3,W)]+shoe(8,4.5,14.1,S)+studs([3,13],[3,12.4],14.61)
    o["lantern"]=[b(8,1,15.4,10,13,1.2,Y),b(8,13,10,1.3,1,10,B),b(8,10,6,1,3,1,I),
        b(8,9,6,4.5,1,4.5,G),b(8,8,6,6,1,6,I),b(8,3,6,5,5,5,A,glow=13),b(8,2,6,6,1,6,I)]+shoe(8,5,14.2,G)
    for x in (5.4,10.6):
        for z in (3.4,8.6):o["lantern"].append(b(x,3,z,.43,5,.43,I))
    o["rosettes"]=[b(8,11,15.4,16,3,1.2,W)]
    for x,mat,y in [(3,R,8),(8,N,10),(13,G,8)]:
        o["rosettes"]+=[b(x,y,14,4,4,1.3,mat),b(x,y+.6,13.25,4.6,2.8,.6,mat),
            b(x,y-.3,13.27,2.8,4.6,.7,mat),b(x,y+.8,12.77,2.4,2.4,.43,P),b(x,y+1.4,12.4,1.2,1.2,.35,G),
            b(x-.88,y-5,14,1.42,5,.36,mat),b(x+.88,y-6,14,1.42,6,.36,mat)]
    o["cup"]=[b(8,0,8,8,2.5,7,D),b(8,.6,4.43,4,1.3,.16,G),b(8,2.5,8,4,.75,4,B),b(8,3,8,1.5,3,1.5,G)]
    for i,(r,y,h) in enumerate([(1.8,6,1),(2.8,7,1),(3.5,8,4),(3.9,12,.6),(3.25,12.6,.06)]):
        o["cup"]+=disk(8,y,8,r,h,B if i==4 else G)
    for x in (3.5,12.5):o["cup"]+=loop(x,8,8,3.6,4,.59,G)
    o["steps"]=[b(8,0,8,14,6,14,Y),b(8,6,11.5,14,6,7,Y),b(8,6,4.5,15,1,7,O),b(8,12,11.5,15,1,7,O)]
    o["steps"]+=studs([2,14],[2,4],.9)
    o["post"]=[b(8,0,8,6,1.6,6,I),b(8,1.6,8,4,13,4,W),b(8,14.6,8,4.6,1.4,4.6,G),
               b(8,11,8,4.3,1.9,4.3,B),b(8,11.5,5.3,1,1,2,G)]+loop(8,8,4.2,4,4,.59,G)
    for y in (4,4.8,5.6):o["post"].append(b(8,y,8,4.5,.7,4.5,E))
    o["rail"]=[b(8,9,8,16,1.5,1.5,P)]
    for x in (2,6,10,14):o["rail"].append(b(x,8.96,8,1.8,1.58,1.58,R))
    for x in (1,15):o["rail"]+=[b(x,0,8,2,1,9,W),b(x,1,8,1.4,8,1.4,O)]
    o["boots"]=[b(2.6,0,8,2,1,9,O),b(2.6,1,10,4,.5,1,H)]
    for x,z in ((7,9),(12,11)):
        o["boots"]+=[b(x,0,z-2,4,.6,8,D),b(x,.6,z-2,3.8,2,7.8,I),b(x,2.6,z,4,8,4,I),
                     b(x,10.6,z,4.3,1.8,4.3,Q),b(x,3,z,4.2,.6,4.2,Q),b(x+.9,3,z-2.2,.7,.7,.25,G)]
    o["stall_front"]=[b(8,0,8,16,16,3,W),b(8,14,8,16,2,4,O)]
    o["stall_grille"]=[b(8,0,8,16,1.5,3,O)]
    for x in range(1,16,2):
        top=15-int(((x-8)/4)**2)
        o["stall_grille"]+=[b(x,1.5,8,.75,top-1.5,.75,I),b(x,top-1,8,2,1,2,Y),b(x,top,8,.78,.83,.78,G)]
    for s in (-1,1):
        for i in range(6):o["stall_front"].append(b(1.75+i*2.5,1,8+s*1.59,2.4,12,.3,Y))
        o["stall_front"]+=[b(8,.5,8+s*1.72,16,1,.45,B),b(8,12.7,8+s*1.72,16,1,.45,B)]
    o["bedding"]=[b(8,0,8,16,.5,16,M)]
    for i in range(29):
        x,z=1.8+i*13%63/5,1.8+i*19%61/5
        o["bedding"].append(b(x,.5+.04*(i%3),z,2.7,.13,.4,[A,E,H][i%3],turn=("y",[45,0,-45][i%3],[x,.5,z])))
    return o

def models():
    pieces={"ledger":ledger(),"saddle_tree":saddle(),"panniers":panniers(),"halter":tack(False),"reins":tack(True)}
    pieces.update({k:storage(k) for k in STORAGE})
    pieces.update({k:plaque(k) for k in HEADS})
    pieces.update(supply())
    pieces.update(yard())
    for k,_,_,base,trim in BLANKETS:
        pieces[k+"_rail"]=cloth(k,base,trim,False)
        pieces[k+"_roll"]=cloth(k,base,trim,True)
    assert {"stable_"+k for k in pieces}==set(CATALOG)
    return {"stable_"+k:model(v,W) for k,v in pieces.items()}
