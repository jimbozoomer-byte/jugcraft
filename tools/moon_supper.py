"""Milkglass kitchen. Shared vanilla-density dishware and painted bread.
OpenAI Codex (GPT-6)."""
from lunaryan import A,J,M,P,read,save,tile,store,plate,box,model,loot,recipe,discovery

TOAST="crescent_cream_toast"
DIP="swiss_fondue_plate"
POT="crater_swiss_fondue"

def paint():
    g=P["gold"];v=P["cream"];b=P["blue"];w=P["ivory"]
    for name in ("toast_crumb","toast_crust","toast_spread","swiss_melt","berry_jam","pot_enamel"):
        im,d=tile(name,"gold",4)
        for y in range(16):
            for x in range(16):
                q=(x*17+y*43+x*y*13)%47
                if name=="toast_crumb":col=v[2 if q<5 else 5 if q>=37 else 4]
                if name=="toast_crust":col=g[2+(q>30)+(y%4==0)-(q<4)]
                if name=="toast_spread":col=w[4 if q<7 else 6 if q>29 else 5]
                if name=="swiss_melt":col=g[5 if q>9 else 4]
                if name=="berry_jam":col=["#5b1435","#a22143","#c9344a","#ea6056","#ffc5a4"][q%4 if q<45 else 4]
                if name=="pot_enamel":
                    col=b[1+(x//3+y//4)%2]
                    if y in (6,12):col=g[3+(x%5==1)]
                    if y in (8,9,10) and (x%4==0 or (y==9 and x%2)):col=w[5]
                d.point((x,y),col)
        if name=="swiss_melt":
            for x,y in [(4,6),(8,10),(10,5),(6,3),(12,8),(5,12)]:
                d.point((x,y),g[3]);d.line((x-1,y-1,x,y-1),v[6])
            for x,y in [(7,5),(4,9),(10,11)]:d.line((x,y,x+1,y),P["herb"][2])
        store(name,im)

def tilt(e,origin,axis,angle):
    e["rotation"]=dict(origin=origin,axis=axis,angle=angle)
    return e

def berries(parts,x,y,z):
    parts.extend([box((x,y,z),(x+2,y+2,z+2),"berry_jam"),
                  box((x+1.5,y,z+.8),(x+3,y+1.5,z+2.4),"berry_jam"),
                  box((x+.5,y+2,z),(x+2.5,y+2.5,z+1),"herb")])

def toast():
    parts=plate()
    # Raised back crust, pale torn crumb, scalloped spread, a swipe of berry
    # preserve, two berries and a small loose cluster by the front rim.
    for x,z,w,l in [(4,6,8,5),(3,4,10,2),(4,3,8,1)]:
        parts.append(box((x,1.5,z),(x+w,3,z+l),"toast_crust",top="toast_crumb"))
    parts.extend([box((4,3,3),(12,4,4),"toast_crust"),
                  box((3,3,4),(4,3.5,6),"toast_crust"),box((12,3,4),(13,3.5,6),"toast_crust"),
                  box((5,3,5),(11,3.8,10),"toast_spread"),
                  box((4.5,3,4.4),(10,4,6.3),"toast_spread"),
                  box((6,3.8,7),(10,4.12,9),"berry_jam"),
                  box((6,3.8,6.5),(8,4.15,7),"berry_jam"),
                  box((5,1.5,11.3),(6,2,12.3),"toast_crumb")])
    berries(parts,7,4,5);berries(parts,9,1.5,10.7)
    model(TOAST,parts,"toast_crust")

def dip():
    parts=plate()
    for x,y,z,w,l in [(4,1.5,4,4,4),(8,1.5,5,4,3),(6,4,4,4,3),(4,1.5,9,3,3)]:
        parts.extend([box((x,y,z),(x+w,y+2.5,z+l),"toast_crust",top="toast_crumb"),
                      box((x,y+2.5,z+.6),(x+w,y+3,z+l),"swiss_melt"),
                      box((x+.5,y+1.5,z+l),(x+1.5,y+3,z+l+.4),"swiss_melt")])
    parts.extend([box((9,1.5,10),(12,2.2,11),"herb"),box((10,1.5,9),(11,2.6,12),"herb"),
                  box((8,1.5,11),(9,2,12),"toast_crumb")])
    model(DIP,parts,"swiss_melt")

def pot(n):
    parts=[box((1,0,1),(15,1,15),"oak"),box((4,1,4),(12,3,12),"night"),
           box((4,3,4),(12,4,12),"pot_enamel")]
    # Deep, open blue enamel pot. The liquid falls and each guest takes a
    # bread pick. The remaining skewers lean on opposite sides of the rim.
    for x,z,w,l in [(4,3,8,1),(4,12,8,1),(3,4,1,8),(12,4,1,8)]:
        parts.append(box((x,3,z),(x+w,9,z+l),"pot_enamel",top="gold"))
    for x in (1,13):parts.append(box((x,6,6),(x+2,7,10),"oak"))
    parts.append(box((4,4,4),(12,4+n,12),"swiss_melt"))
    for i,(x,z,angle) in enumerate([(6,6,22.5),(10,9,-22.5),(10,6,-22.5),(6,10,22.5)][:n]):
        h=10.5+(i%3)*.65
        for e in [box((x-.4,4+n-.6,z-.4),(x+.4,h+1,z+.4),"oak"),
                  box((x-1.2,h-1.8,z-1.2),(x+1.2,h+.5,z+1.2),"toast_crust",top="toast_crumb"),
                  box((x-1.25,h-2,z-1.25),(x+1.25,h-1,z+1.25),"swiss_melt")]:
            parts.append(tilt(e,[x,8,z],"z",angle))
    model(POT+"_"+str(n),parts,"pot_enamel")

def generate():
    paint();toast();dip()
    for n in range(1,5):pot(n)
    def ref(n):return dict(model=J+"block/"+n)
    names={TOAST:"Crescent Cream and Berry Toast",DIP:"Crater Swiss Dippers",POT:"Crater Swiss Fondue"}
    for key in names:
        variants={"quarters="+str(n):ref(key+"_"+str(n)) for n in range(1,5)} if key==POT else {"":ref(key)}
        save(A/"blockstates"/(key+".json"),dict(variants=variants))
        save(A/"items"/(key+".json"),dict(model=dict(type=M+"model",**ref(key+"_4" if key==POT else key))))
        loot(key,DIP if key==POT else None)
    recipe(TOAST,["BC","FR"],dict(B="#minecraft:bread",C="crescent_cream_wedge",F="#minecraft:sweet_berries",R="silver_clover"),2)
    recipe(POT,["SCS","BBB"," W "],dict(S="crater_swiss_wedge",C="silver_clover",B="#minecraft:bread",W="#minecraft:bowl"))
    discovery("silver_clover_bed",TOAST,POT)
    path=A/"lang/en_us.json";strings=read(path)
    strings.update({"block.jugcraft."+k:v for k,v in names.items()})
    strings["dairy.jugcraft.fondue"]="%s of 4 plates left. Use the pot to serve one."
    save(path,dict(sorted(strings.items())))

if __name__=="__main__":generate()
