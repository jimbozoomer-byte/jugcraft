"""Two return gifts from the river pilot. Original Jugcraft art by OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from canal_art import box, paint
from martian_art import store
from mirror_beetle import BLUE, CLAY, HONEY, model
from zero_studio import ICE, VOID, LIGHT, IRON, IV
from wayfarer import A, save
import lunar_groves as kit

CLOCK="canal_tide_clock"
SHIP="harbor_miniature"


def ceramic():
    im=Image.new("RGBA",(16,16),CLAY[3])
    paint(im,0,0,"35556555565553 22122222222122",CLAY)
    paint(im,0,2,"23334333343332 45656555565654 23334333343332",BLUE)
    paint(im,0,5,"2455555555542 4566666666654 3444444444443 2333333333332",HONEY)
    paint(im,0,10,"345555555543 456666666654 334443344433 223332233322 343333333343 232222222232",CLAY)
    for x in (1,10):paint(im,x,10,"7 3",HONEY)
    store("chronometer_rim",im)
    im=Image.new("RGBA",(16,16),BLUE[1])
    for i,k in enumerate([2,3,2,1,2,1]):
        ImageDraw.Draw(im).rectangle((i,i,15-i,15-i),outline=BLUE[k])
    for x,y in [(2,2),(11,2),(2,11),(11,11)]:paint(im,x,y,".5. 574 .3.",HONEY)
    paint(im,5,5,".4554. 45..54 5.66.5 5.66.5 45..54 .4554.",BLUE)
    store("chronometer_back",im)


def clock():
    ceramic()
    trim=("t",0,0)
    gold=("t",0,5)
    blue=("t",0,2)
    enamel=("b",2,5)
    parts=[box((1,0,4),(15,2,12),trim,("b",1,4)),
           box((2,2,5),(14,6,11),("t",0,10),enamel),
           box((3,6,5),(13,14,11),enamel,enamel),
           box((2,7,5),(3,13,11),gold,enamel),box((13,7,5),(14,13,11),gold,enamel),
           box((4,14,5),(12,15,11),blue,enamel),
           box((6,15,7),(10,16,9),gold,gold)]
    # Independent windows avoid baking every hand, water level and direction
    # combination. Only the inventory model needs the whole clock in one mesh.
    maps=dict(t="chronometer_rim",b="chronometer_back")
    model(CLOCK+"_case",maps,parts)
    pieces=[]
    compass=[(5,0),(7,1),(9,2),(10,4),(10,5),(10,7),(9,9),(7,10),
             (6,11),(4,10),(2,9),(1,7),(1,6),(1,4),(2,2),(4,1)]
    for n in range(16):
        im=Image.new("RGBA",(16,16),BLUE[1])
        d=ImageDraw.Draw(im)
        for r,k in [(5,3),(4,2),(3,1)]:
            d.ellipse((5-r,5-r,6+r,6+r),BLUE[k])
        for i,pt in enumerate(compass):im.putpixel(pt,HONEY[6] if i<=n else BLUE[4])
        x,y=compass[n]
        d.line((6,6,x,y),HONEY[4])
        d.line((5,5,x,y),HONEY[7])
        paint(im,5,5,"76 42",HONEY)
        if n==15:paint(im,4,0,"777 .7.",HONEY)
        name=f"{CLOCK}_hand_{n}"
        store(name,im)
        dial=box((3,6,4.75),(13,14,5),gold)
        dial["faces"]["north"]=dict(texture="#dial",uv=[0,0,12,12])
        model(name,dict(maps,dial=name),[dial])
        pieces.append(("hand",str(n),name))
    for n in range(3):
        im=Image.new("RGBA",(16,16),BLUE[0])
        if n==0:
            paint(im,1,0,".2...2.. 252.252. .2.5.2.. ...2....",BLUE)
        else:
            y=3 if n==1 else 2
            for j in range(y,4):paint(im,0,j,"4564556455" if j==y else "3334433334",BLUE)
            paint(im,2,y-1,"245542",HONEY)
            paint(im,4,y-2,"75",HONEY)
        name=f"{CLOCK}_water_{n}"
        store(name,im)
        sea=box((3,2,4.75),(13,6,5),trim)
        sea["faces"]["north"]=dict(texture="#sea",uv=[0,0,10,4])
        model(name,dict(maps,sea=name),[sea])
        pieces.append(("tide",str(n),name))
    states=[]
    for j,face in enumerate(("north","east","south","west")):
        states.append(dict(when=dict(facing=face),apply=kit.ref(CLOCK+"_case",90*j)))
        for prop,value,key in pieces:
            states.append(dict(when={"facing":face,prop:value},apply=kit.ref(key,90*j)))
    save(A/f"blockstates/{CLOCK}.json",dict(multipart=states))
    model(CLOCK,dict(maps,dial=CLOCK+"_hand_15",sea=CLOCK+"_water_2"),parts+[dial,sea],1,0)
    kit.item(CLOCK)
    kit.loot(CLOCK)


def saucer():
    # One band of script runs around the rim. The repeating sequence is
    # the three-sided arch from the quay, turned upside down in the port.
    im=Image.new("RGBA",(16,16),VOID[1])
    paint(im,0,0,"3445555665544433 4555666776555544 2233344433332222",ICE)
    paint(im,0,3,".66..6..6..66..6 6..6.6666.6..6.6 .66...66...66..6",LIGHT)
    paint(im,0,6,"4444555544445555 3333444433334444",ICE)
    paint(im,0,8,"4555445554455544 5666556665566655 3444334443344433",LIGHT)
    paint(im,0,12,"2333445566544433 1222334444322221 1112222222222111",VOID)
    store("harbor_rim",im)
    im=Image.new("RGBA",(16,16),VOID[2])
    for i,k in enumerate([2,6,4,5,3,2,4,7]):
        ImageDraw.Draw(im).rectangle((i,i,15-i,15-i),outline=ICE[k])
    for _ in range(4):
        paint(im,6,1,".66. 6446 .44.",LIGHT)
        im=im.transpose(Image.Transpose.ROTATE_90)
    store("harbor_roof",im)
    maps=dict(r="harbor_rim",s="harbor_roof",b="chronometer_back")
    foot=[box((2,0,2),(14,1,14),("r",0,12),("b",2,2)),
          box((3,1,3),(13,2,13),("r",0,6),("b",3,3)),
          box((6,2,6),(10,3,10),("r",0,8),("s",6,6))]
    def ship(h):
        parts=foot.copy()
        def section(x,z,u,v,y,t,row,lit=False):
            part=box((x,h+y,z),(u,h+t,v),("r",0,row),("s",x,z))
            if lit:part["light_emission"]=12
            parts.append(part)
        section(5,5,11,11,0,1,8,True)
        section(3,3,13,13,1,2,6)
        # Separate strips keep the stepped perimeter and script free of seams.
        for x,z,u,v in [(3,1,13,15),(1,3,3,13),(13,3,15,13)]:
            section(x,z,u,v,2,3,3,True)
            section(x,z,u,v,3,4,0)
        section(4,4,12,12,4,5,1)
        section(5,5,11,11,5,7,8,True)
        section(6,6,10,10,7,8,0)
        return parts
    for h in range(5,9):model(SHIP if h==5 else SHIP+"_"+str(h),maps,ship(h),1,0)
    kit.state(SHIP,{"note="+str(i):kit.ref(SHIP if h==5 else SHIP+"_"+str(h))
                    for i,h in enumerate((5,6,7,8,8,7,8,7,6,5))})
    kit.item(SHIP)
    kit.loot(SHIP)


def generate():
    clock()
    saucer()
    kit.tags("block",[CLOCK,SHIP],"mineable/pickaxe")
    return {"block.jugcraft."+CLOCK:"Canal Tide Clock","block.jugcraft."+SHIP:"Harbor Miniature",
            "mars.jugcraft.seen":"You have heard %s of the three original reels. The river pilot collects their stories.",
            "mars.jugcraft.return_trade":"You know all three accounts. Bring the river pilot four Glass Figs for a tide clock or a Sunwheel Tart for a singing ship.",
            **{"mars.jugcraft.timer_"+str(i):label+" • %s seconds left. Sneak and use to wind for one minute."
               for i,label in enumerate(("Set over a channel to follow its tide","Low water","High water"))}}
