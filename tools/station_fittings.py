"""Hand-pixelled orbital wall instruments, wayfinding and structural finishes."""
from PIL import Image, ImageDraw
from wayfarer import A, J, M, read, save, tag, recipe, discovery
from wayfarer_art import P, grain
from lunaryan import loot

NAMES=dict(porthole="Orbital Porthole",grating="Ventilated Deck Grating",deck="Orbital Tread Plate",
           enamel="Ivory Hull Enamel",rescue_band="Rescue Orange Hull Band",hazard_trim="Hazard Stripe Trim",
           guide_light="Runway Guide Light",bay_sign="Changeable Bay Sign",pressure_gauge="Cabin Pressure Gauge")
HINTS=dict(pressure_gauge="Stand outside to place. Reads the air behind it. Use to inspect.",
           grating="Walk on top. Air passes through the slots.",
           bay_sign="Use an empty hand to change the symbol. Sneak to go back.",
           guide_light="Points away from you when placed.")
MARKS=["Left","Right","Up","Down","First aid","Airlock"]
GLYPHS=[
    ["111","101","101","101","111"],["010","110","010","010","111"],
    ["111","001","111","100","111"],["111","001","111","001","111"],
    ["101","101","111","001","001"],["111","100","111","001","111"],
    ["111","100","111","101","111"],["111","001","010","010","010"],
    ["111","101","111","101","111"],["111","101","111","001","111"],
    ["00100","01000","11111","01000","00100"],["00100","00010","11111","00010","00100"],
    ["00100","01110","10101","00100","00100"],["00100","00100","10101","01110","00100"],
    ["00100","00100","11111","00100","00100"],["01110","11011","10101","10101","10101"]
]
s,n,i,t,g,r=(P[x] for x in ("steel","ink","ivory","teal","gold","red"))
SIDE=("north","east","south","west")


def sprite(name,paint):
    im=Image.new("RGBA",(16,16),n[4])
    d=ImageDraw.Draw(im)
    paint(d)
    im.save(A/"textures/block"/("orbital_"+name+".png"))


def rim(d,x,y,a,b,p,depth=1):
    d.line((x,b,x,y,a,y),p[depth-1])
    d.line((a,y,a,b,x,b),p[depth+1])


def plate(d,base):
    d.rectangle((1,1,14,14),base[1])
    rim(d,0,0,15,15,s,3)
    rim(d,1,1,14,14,base)
    for x in range(3,13):
        for y in range(3,13):
            if grain(x,y)%45==0:d.point((x,y),base[2])
    for x in (2,13):
        for y in (2,13):
            d.point((x,y),s[3])
            d.point((x,y+1),base[0])


def enamel(d):
    plate(d,i)
    d.line((5,1,10,1),s[2])
    d.line((5,14,10,14),s[2])


def band(d):
    enamel(d)
    for y,color in enumerate([r[3],r[0],r[1],r[2],r[2],r[3],i[0],r[2]],4):
        d.line((0,y,15,y),color)
        d.point((15,y),r[4])


def caution(d):
    plate(d,s)
    for y in range(4,12):
        for x in range(16):
            bright=(x+y)%8<4
            d.point((x,y), (g if bright else n)[(0 if bright else 2)+(2 if y==11 else 0 if y==4 else 1)])
    for y in (3,12):d.line((0,y,15,y),n[4])


def deck(d):
    d.rectangle((0,0,15,15),s[3])
    rim(d,0,0,15,15,n,2)
    for x in (2,6,10,14):
        for y in (2,6,10,14):
            k=1 if (x+y)%8 else -1
            d.line((x-1,y+1,x,y+1-k),n[4])
            d.line((x-1,y,x,y-k),s[2])
            d.point((x-1,y),s[1])
    for x in (1,14):
        for y in (1,14):d.point((x,y),n[4])


def porthole(d):
    plate(d,i)
    def ring(inset,color):
        a,b=inset,15-inset
        k=3 if inset<3 else 2
        d.polygon([(a+k,a),(b-k,a),(b,a+k),(b,b-k),(b-k,b),(a+k,b),(a,b-k),(a,a+k)],color)
    for k,color in enumerate([n[4],s[1],s[3],(0,0,0,0)],1):ring(k,color)
    for x,y in [(7,2),(13,7),(8,13),(2,8)]:d.point((x,y),n[3])
    for x,y in [(5,5),(6,4),(4,6),(10,10),(11,9)]:d.point((x,y),t[0])


def screen(d):
    plate(d,s)
    d.rectangle((2,1,13,14),n[4])
    rim(d,1,0,14,15,n,2)
    d.rectangle((3,2,12,13),n[3])


def sign(d,index):
    screen(d)
    glyph=GLYPHS[index]
    color=i[0] if index<10 else t[0] if index<14 else g[0]
    for y,row in enumerate(glyph):
        for x,char in enumerate(row):
            if char=="0":continue
            u,v=8-len(row)+2*x,3+2*y
            d.rectangle((u,v,u+1,v+1),color)
    for x in range(3,13):d.point((x,14),t[2] if x%2 else n[3])


def arrow(d):
    deck(d)
    d.rectangle((2,1,13,14),n[4])
    for y in (2,8):
        for x in range(3,13):
            v=y+min(abs(x-7),abs(x-8))
            d.line((x,v,x,v+1),t[0])
            d.point((x,v+2),t[2])


def dial(d,level,rear=False):
    plate(d,i)
    d.rectangle((2,2,13,13),n[4])
    color=[r,g,t,t][level]
    if not level:
        for k in range(6):
            for x in (5+k,10-k):d.line((x,3+k,x,4+k),r[1])
    else:
        for k in range(3):
            x=4+3*k
            d.rectangle((x,8-2*k,x+1,9),color[1] if level>k else n[1])
            d.line((x,8-2*k,x+1,8-2*k),color[0] if level>k else s[3])
    if rear:
        for x in range(3,13,2):d.line((x,11,x,13),s[2])
    else:
        d.line((3,12,12,12),color[2])
        d.line((3,11,12,11),color[0])


def intake(d):
    enamel(d)
    # Top arrow points south, toward the sampled side.
    for y,w in enumerate([1,1,1,4,3,2,1],5):
        d.line((8-w,y,7+w,y),n[2])
    for x in range(4,12,2):d.line((x,13,x,14),s[3])


def art():
    for name,paint in dict(enamel=enamel,rescue_band=band,hazard_trim=caution,deck=deck,
                           porthole=porthole,guide_light=arrow,gauge_top=intake).items():
        sprite(name,paint)
    for j in range(16):sprite("bay_sign_"+str(j),lambda d:sign(d,j))
    for j in range(4):
        sprite("gauge_"+str(j),lambda d:dial(d,j))
        sprite("intake_"+str(j),lambda d:dial(d,j,True))


def models():
    def tex(k):return J+"block/orbital_"+k
    def cube(name,front,back=None,top="enamel"):
        textures=dict(side=tex("enamel"),front=tex(front),back=tex(back or front),top=tex(top),particle=tex(front))
        faces={side:dict(texture="#"+key,cullface=side) for side,key in zip((*SIDE,"up","down"),
                                                    ("front","side","back","side","top","side"))}
        save(A/"models/block"/("orbital_"+name+".json"),dict(parent=M+"block/block",textures=textures,
            elements=[{"from":[0,0,0],"to":[16,16,16],"faces":faces}]))
    def grate():
        parts=[]
        def bar(x,z,u,v):
            faces={side:dict(texture="#plate") for side in (*SIDE,"up","down")}
            parts.append({"from":[x,12,z],"to":[u,16,v],"faces":faces})
        bar(0,0,2,16)
        bar(14,0,16,16)
        for z in (0,3,6,9,12,15):bar(2,z,14,z+1)
        save(A/"models/block/orbital_grating.json",dict(parent=M+"block/block",
             textures=dict(plate=tex("deck"),particle=tex("deck")),elements=parts))
    for name in NAMES:
        variants={}
        icon=name
        if name in ("bay_sign","pressure_gauge","guide_light"):
            for j in range(dict(bay_sign=16,pressure_gauge=4,guide_light=1)[name]):
                part=name if name=="guide_light" else name+"_"+str(j)
                if name=="bay_sign":
                    back="bay_sign_"+str({10:11,11:10}.get(j,j))
                    cube(part,part,back)
                    state=f",mark={j}"
                    if j==2:icon=part
                elif name=="pressure_gauge":
                    cube(part,"gauge_"+str(j),"intake_"+str(j),"gauge_top")
                    state=f",reading={j}"
                    if j==3:icon=part
                else:
                    cube(part,"strip_light","strip_light","guide_light")
                    state=""
                for turn,side in enumerate(SIDE):
                    variants["facing="+side+state]=dict(model=tex(part),y=90*turn)
        else:
            if name=="grating":grate()
            else:
                face=tex(name)
                if name=="porthole":face=dict(sprite=face,force_translucent=True)
                if name in ("rescue_band","hazard_trim"):
                    save(A/"models/block"/("orbital_"+name+".json"),dict(parent=M+"block/cube_column",
                        textures=dict(side=face,end=tex("enamel" if name=="rescue_band" else "deck"))))
                else:
                    save(A/"models/block"/("orbital_"+name+".json"),dict(parent=M+"block/cube_all",textures=dict(all=face)))
            variants[""]=dict(model=tex(name))
        save(A/"blockstates"/("orbital_"+name+".json"),dict(variants=variants))
        save(A/"items"/("orbital_"+name+".json"),dict(model=dict(type=M+"model",model=tex(icon))))
        loot("orbital_"+name)


def resources():
    path=A/"lang/en_us.json"
    lang=read(path)
    lang.update({"block.jugcraft.orbital_"+k:v for k,v in NAMES.items()})
    lang.update({"block.jugcraft.orbital_"+k+".hint":v for k,v in HINTS.items()})
    lang.update({"station.jugcraft.mark_"+str(j):v for j,v in enumerate(MARKS,10)})
    lang.update({"station.jugcraft."+k:v for k,v in dict(
        mark="Bay sign  /  %s",ambient="Outside vacuum zones, ambient air is breathable.",
        unsafe="No confirmed breathable air on the %s side. Check the intake, seals and life support.",
        safe="Intake on the %s side  /  %s%% pressure at the last survey.").items()})
    save(path,dict(sorted(lang.items())))
    for tagname in ("mineable/pickaxe","blocks_motion_no_leaves"):
        tag("minecraft/tags/block/"+tagname,["orbital_"+k for k in NAMES])
    h="orbital_hull"
    recipe("orbital_porthole",[" I ","IGI"," I "],dict(I=h,G="orbital_glass"),4)
    recipe("orbital_grating",["R R","III"],dict(R="orbital_rib",I="#minecraft:iron_bars"),8)
    recipe("orbital_deck",["HHH"," R "],dict(H=h,R="orbital_rib"),4)
    recipe("orbital_enamel",[" H ","HDH"," H "],dict(H=h,D="#minecraft:white_dye"),4)
    recipe("orbital_rescue_band",["HHH","DDD","HHH"],dict(H=h,D="#minecraft:orange_dye"),6)
    recipe("orbital_hazard_trim",["HYH","HBH"],dict(H=h,Y="#minecraft:yellow_dye",B="#minecraft:black_dye"),4)
    recipe("orbital_guide_light",[" L ","THT"," H "],dict(L="orbital_strip_light",T="#minecraft:cyan_dye",H=h),2)
    recipe("orbital_bay_sign",[" G ","HHH"],dict(G="#minecraft:glow_ink_sac",H=h),3)
    recipe("orbital_pressure_gauge",[" G ","RCR"," H "],dict(G="orbital_glass",C="#minecraft:comparator",
           R="#minecraft:redstone",H=h))
    discovery("orbital_rib",*["orbital_"+name for name in NAMES])


if __name__=="__main__":
    art()
    models()
    resources()
