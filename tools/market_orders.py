"""Milkglass market cart and orbital commissions. OpenAI Codex (GPT-6)."""
import json,math
from PIL import Image,ImageDraw
from lunaryan import A,D,J,M,read,save,tag,tile,store,loot,box,model,bevel
from lunar_residents import P,bitmap
from cheese_fair import wheel,CASE
from wayfarer import recipe,discovery

CART="lunar_market_cart"
CHAIR="orbital_observation_chair"
CLOCK="earthrise_clock"
SKY="guild_orrery"
N,G,B,T,I,R=[P[k] for k in ("night","gold","indigo","teal","ivory","red")]
W="fair_walnut"
F=("north","east","south","west")
def paint():
    # Upholstery has seams, piping, dimples and a woven constellation.
    for name,back in [("flight_velvet",True),("flight_cushion",False)]:
        im,d=tile(name,"indigo",3)
        bevel(d,0,0,15,15,"indigo",3)
        d.rectangle((1,1,14,14),outline=B[1])
        for i in range(2,14):
            d.point((i,2),B[5 if i%3 else 4]);d.point((i,13),B[2])
        for x,y in [(4,5),(11,5),(4,10),(11,10)]:
            d.line((x-1,y,x+1,y),B[2]);d.line((x,y-1,x,y+1),B[1]);d.point((x,y+2),B[4])
        if back:
            for x,y in [(4,8),(7,6),(8,5),(11,7),(8,10)]:d.point((x,y),G[5])
            d.line((6,7,9,7),G[4]);d.line((8,6,8,9),G[5])
        store(name,im)
    im,d=tile("cart","oak",3)
    for y in range(16):
        for x in range(16):
            d.point((x,y),T[[1,4,3,3,2,4,3,2][x%8]+int((y//3+x*7)%6==2)])
    for y in (0,1,12,13,15):d.line((0,y,15,y),G[4 if y in (1,12) else 1])
    for x in (1,14):
        for y in (3,10):d.point((x,y),G[5])
    bitmap(d,["...gg...","..gwwg..",".gwww.g.","gggggggg","gwgggwgg","gggggggg"],
        {"g":G[4],"w":I[6]},4,4)
    store("cart_sign",im)
    im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
    for y in range(16):
        for x in range(16):
            u=x-7.5;v=y-7.5;r=math.hypot(u,v)
            if r>8:continue
            if r>6:col=N[2+(x<7)+(y<5)]
            elif r>5:col=G[3]
            elif r<2:col=G[5-(y>7)]
            elif min(abs(u),abs(v),abs(abs(u)-abs(v)))<1:col=G[2+(y<8)]
            else:col=N[0]
            d.point((x,y),col)
    store("cart_wheel",im)
    for i in range(8):
        im,d=tile("dial","night",1)
        bevel(d,0,0,15,15,"gold",3)
        for j in range(8):
            t=(j-2)*math.pi/4
            d.point((round(7.5+6*math.cos(t)),round(7.5+6*math.sin(t))),G[5] if j==i else G[2])
        # Sun rises on the left and sets at the right. Clouds drift across the globe.
        t=(i+4)*math.pi/4
        x=round(7.5+6*math.cos(t));y=round(7.5+6*math.sin(t))
        d.rectangle((x-1,y-1,x+1,y+1),G[4] if i<4 else B[4]);d.point((x,y),I[6])
        for x in range(3,13):
            for y in range(3,13):
                if math.hypot(x-7.5,y-7.5)>4.6:continue
                u=(x+2*i)%12
                land=((u in (1,2,3) and 5<=y<=8) or (u in (3,4) and 8<=y<=10)
                    or (u in (7,8,9,10) and 5<=y<=6) or (u in (7,8) and 7<=y<=9))
                col=P["moss"] if land else P["blue"]
                if y in (3,12) or (u+y+3*i)%11==0:col=I
                d.point((x,y),col[2+(x<=8)+(y<10)+(y<7)])
        store("earth_day_"+str(i),im)
    im,d=tile("orbit","night",1)
    for r in (3,6,7):
        d.ellipse((7-r,7-r,8+r,8+r),outline=G[2] if r!=6 else T[2])
    for x,y in [(2,3),(13,13),(5,9),(8,1),(12,5),(3,11),(14,7)]:d.point((x,y),I[5])
    store("guild_ephemeris",im)

def parts():
    cart=[box((1,4,2),(15,7,14),W,sides={"north":"cart_sign","south":"cart_sign"},full=("north","south")),
          box((1,7,2),(15,8,14),"gold"),box((2,7.8,2.5),(14,8.1,13.5),W),
          box((1,12,13),(15,13,14),W)]
    for x in (1,14):
        cart.append(box((x,7,13),(x+1,12,14),"gold"))
    for x in (0,15):
        for z in (2,9):
            cart.append(box((x,0,z),(x+1,5,z+5),"night",sides={"west":"cart_wheel","east":"cart_wheel"},full=("west","east")))
    for i in range(5):
        food=wheel(i-1) if i else []
        for part in food:
            for field in ("from","to"):
                x,y,z=part[field];part[field]=(x,y+4.1,z)
        model(CART+"_"+str(i),cart+food,W)
    seat=[box((3,0,3),(13,1,13),"choir_ashlar"),box((5,1,5),(11,5,11),"gold"),
          box((1,5,1),(15,6,15),W),box((3,6,1),(13,8,12),"flight_cushion",full=("up",)),
          box((2,6,12),(14,16,15),W),box((3,8,11),(13,16,12),"flight_velvet",full=("north",))]
    for x in (1,13):
        seat.extend([box((x,6,3),(x+2,10,5),"gold"),box((x,6,11),(x+2,10,13),W),
                     box((x,10,1),(x+2,11,14),"flight_cushion")])
    model(CHAIR,seat,W)
    for i in range(8):
        model(CLOCK+"_"+str(i),[box((2,0,5),(14,2,11),W),box((3,2,6),(13,3,10),"gold"),
            box((2,3,6),(14,15,10),W,sides={"north":"earth_day_"+str(i)},full=("north",),glow=5),
            box((4,15,7),(12,16,9),"gold")],W)
        sky=[box((2,0,2),(14,2,14),W),box((1,2,1),(15,3,15),"gold",top="guild_ephemeris",full=("up",)),
             box((7,3,7),(9,8,9),"gold"),box((6,8,6),(10,12,10),"bellmarket_star_glass",glow=12)]
        for r,h,k,size,t in [(5,6,"orrery_earth",3,i),(6,10,"orrery_moon",2,3-i),(6,5,"orrery_mars",2,5+i)]:
            x=8+round(r*math.cos(t*math.pi/4));z=8+round(r*math.sin(t*math.pi/4))
            sky.extend([box((x-.5,3,z-.5),(x+.5,h,z+.5),"gold"),
                        box((x-size/2,h,z-size/2),(x+size/2,h+size,z+size/2),k,full=(*F,"up","down"),glow=4)])
        model(SKY+"_"+str(i),sky,W)

def assets():
    # Broad silhouettes and a shared upper-left highlight keep even the two-unit
    # satellites readable. Paint every face so the poles show from above the desk.
    worlds={
        "earth":(["iwwiibbb","bgggwbgg","gggbbbbg","bggbbwwb","bbgggbbd","bbbggbdd","bbbgbddh","bbwiihhh"],
                 dict(i=I[4],w=I[5],b="#3585be",g="#92bd62",d="#275782",h=B[1])),
        "moon":(["ppppssps","pddpsspp","hddhpssp","phhpspss","spspsdds","sshpsddh","dsssshhd","dhssdddd"],
                dict(p=I[4],s="#b2b0ae",d="#737583",h="#d4d0c2")),
        "mars":(["riiiiirr","rrrroorr","oorrrrrd","rrrrdddo","dddoroor","rorddrdd","rrrddddd","driiiidd"],
                dict(i=I[4],r="#c45635",o="#ef934c",d="#883632"))}
    for name,(rows,colors) in worlds.items():
        im=Image.new("RGBA",(8,8))
        bitmap(ImageDraw.Draw(im),rows,colors)
        store("orrery_"+name,im.resize((16,16),Image.Resampling.NEAREST))
    names={CART:"Milkglass Market Cart",CLOCK:"Earthrise Clock",CHAIR:"Orbital Observation Chair",SKY:"Guild Orrery"}
    for key in names:
        variants={}
        for n in range(1 if key==CHAIR else 5 if key==CART else 8):
            suffix="" if key==CHAIR else (",display=" if key==CART else ",dial=")+str(n)
            name=key if key==CHAIR else key+"_"+str(n)
            for i,f in enumerate(F):variants["facing="+f+suffix]=dict(model=J+"block/"+name,y=i*90)
        save(A/"blockstates"/(key+".json"),dict(variants=variants))
        save(A/"items"/(key+".json"),dict(model=dict(type=M+"model",model=J+"block/"+key+("" if key==CHAIR else "_0"))))
        loot(key)
    lootdir=D/"loot_table/blocks"
    save(lootdir/(CART+".json"),json.loads(json.dumps(read(lootdir/(CASE+".json"))).replace(J+CASE,J+CART)))
    tag("minecraft/tags/block/mineable/axe",list(names))
    recipe(CART,["  F","PPP","I I"],dict(F="#minecraft:spruce_fence",P="#minecraft:spruce_planks",I="#minecraft:iron_nugget"))
    discovery("milkglass_crest",CART)
    strings=read(A/"lang/en_us.json")
    strings.update({"block.jugcraft."+k:v for k,v in names.items()})
    strings.update({"district.jugcraft."+k:v for k,v in dict(
        cart_home="Display a whole wheel on this cart. Bring the cart to Milkglass to take orders.",
        orders="The orbital crew posts three orders each dawn. Each visitor may fill each order once today.",
        shipments="Orbital crew orders",
        earth_time="Earthrise   /   %s Overworld time   •   %s seconds to market dawn at normal speed",
        local_sky="Moon survey from this instrument. Hold sneak to skip solved courts.",
        distant_sky="Moon survey from lunar X 0, Z 0. Hold sneak to skip solved courts."
    ).items()})
    save(A/"lang/en_us.json",dict(sorted(strings.items())))

if __name__=="__main__":
    paint()
    parts()
    assets()
