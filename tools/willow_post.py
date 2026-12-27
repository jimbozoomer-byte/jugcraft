"""Bellmarket boat shed. Original pixel art and models by OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from canal_art import box
from lunar_residents import Atlas
from grove_paint import ramp

WOOD = "sealed_willow"
POST = "willow_landing"
SIGN = "boatwright_sign"
BOAT = "willow_post_boat"
INK = dict(zip("0123456789abcdefghijuvmno",ramp(
    "10172d 18263d 22374c 30475a 405c6c 557681 799491 a8b49d "
    "45283a 793832 b26435 db9238 f9bd4a ffe58b fff8c3 "
    "123b49 136265 258689 4bbaa5 9ae4bf 9e3240 e75c39 805679 c09ecb f4e1cf")))


def stamp(d,rows,x=0,y=0):
    for j,row in enumerate(rows):
        for i,k in enumerate(row):
            if k != ".": d.point((x+i,y+j),fill=INK[k])


def boards():
    # Hand-cut, staggered joints with amber at the seams and cool wax highlights.
    rows = [
        "6565550355655665","4443340234434443","3344440344454433","2212228a22232222",
        "5565556665504556","4344554344303454","3343334444303344","2223222322a81222",
        "5505665555655556","4303444344434554","3402344544433433","228a222322222322",
        "6655556665556055","4454334443454034","3344443344434023","2322232222218a22"]
    im=Image.new("RGB",(16,16))
    stamp(ImageDraw.Draw(im),rows)
    return im


def pennant():
    im=Image.new("RGBA",(16,16))
    # A tiny bell between ripples. Alternate warm and cool woven edges,
    # leaving daylight between the fringe and the two neighbouring points.
    rows=["cbcbbbbccbbbbcbc","fghigfghhfgihgfj","1223322332233221",
          "4i21111cc11112i4",".jh1g1deed1g1hj.",".3i111dced111i3.",
          "..h21decced12h..","..ij1eeeeee1ji..","...gh11cc11hg...",
          "....ijh11hji....",".....3ijji3.....",".......bd.......",".......ce......."]
    stamp(ImageDraw.Draw(im),rows)
    return im


def plaque():
    im=Image.new("RGB",(16,16),INK["1"])
    # The crest doubles as a direction marker over the slip. A wax seal floats
    # above a crescent hull and two ripples of mineral water.
    stamp(ImageDraw.Draw(im),[
        "6555545555455556","acccccccccccccca","b23333333333332b","a13.5.eeee.5.31a",
        "a13..o7oo7o..31a","b23..oo88oo..32b","b2e...ovvo...e2b","a1dc...uu...cd1a",
        "a13cdeeeeeedad1a","b23.bcccccba.32b","a13..8aaa88..31a","a1iijj.hhh.iii1a",
        "a13..hiiiij..31a","b23333333333332b","9abbbbbbbbbbbba9","1221122221122221"])
    return im


def locker(stage):
    im=boards()
    d=ImageDraw.Draw(im)
    # Coil lashings and brass corner straps. All four sides show the post state.
    stamp(d,["b655556665555b","c122222222221c","a344455554443a",
             "b431111111134b","a430000000034a","a45abbbbbba54a","b333444443333b",
             "a342234443244a","c2333abba3332c","81222188122218"])
    if stage:
        stamp(d,["eooooe","7eooe7","o7uu7o","oovvoo"],4,4)
    bands=[["234432","245542","344443"],["bdeedb","9bccb9","9abba9"],
           ["ijeeji","hijjih","ghjjhg"]][stage]
    stamp(d,[".abba.","bceedb",*bands,"9abba9"],0,10)
    return im


def craft():
    a=Atlas(128)
    a.bone("hull")
    def side(d,face,w,h):
        if face in ("top","bottom"):return
        for x in range(w):
            stripe = x in (1,w-2)
            for y in range(h):
                k=("dba9" if stripe else "cih1" if (x+1)%4 else "bjg2")[min(3,y)]
                d.point((x,y),fill=INK[k])
    a.part((-4,-1,-6),(8,4,12),"indigo",side)
    a.part((-3,3,-5),(6,1,10),"indigo",level=1)
    for z in (-8,6):
        a.part((-3,-2,z),(6,4,2),"indigo",side)
        a.part((-2,-3,z),(4,1,2),"gold")
    def letter(d,face,w,h):
        if h==5 and w==6:stamp(d,["deeeed","7eooe7","o7uu7o","oovvoo","8abba8"])
        elif h==5:stamp(d,["deeed","bijib","bhihb","bghgb","9aaa9"])
    a.part((-3,-6,-3),(6,5,5),"gold",letter)
    a.part((-2,-7,-2),(4,1,3),"gold",level=5)
    a.part((-.5,-9,-1),(1,2,1),"gold",level=6)
    def wheel(d,face,w,h):
        if w==6 and h==6:stamp(d,[".abca.","b4aa4c","aaeeab","abdcaa","a4aa4b",".9ba9."])
    for sign,key in [(-1,"port"),(1,"starboard")]:
        a.bone(key,"hull",(sign*5,0,1))
        a.part((-1,-3,-3),(2,6,6),"gold",wheel)
        for i in (-4,3):
            a.part((-1,i,-2),(2,1,4),"indigo")
            a.part((-1,-2,i),(2,4,1),"indigo")
    a.finish(BOAT)


TEXT = {
    "occupied":"There is already a parcel here (%2$s × %1$s). Use an empty hand to send or collect. Sneak with an empty hand to take it back.",
    "loaded":"Packed %2$s × %1$s. Use an empty hand to send. Sneak with an empty hand to unpack.",
    "dry":"No second landing within 48 steps of connected, still water. Place each post on the bank, one or two blocks above the water blocks beside it.",
    "address":"Nearest landing at %1$s, %2$s, %3$s across %4$s water blocks.",
    "pack":"Use a stack to pack it here. Anyone with access to the landing can collect it.",
    "full":"The other landing already holds a parcel.",
    "check":"The route needs checking. Use an empty hand again to send to this landing.",
    "protected":"You cannot deliver to that landing.",
    "sent":"The post boat is away. Your parcel stays here until it arrives.",
    "sailing":"Under way. Sneak with an empty hand here to recall your parcel.",
    "interrupted":"The crossing stopped. Collect your parcel at the sending post or send it again.",
    "arrived":"The landing bell rang. Collect the parcel with an empty hand under the green light."
}


def generate(g):
    craft()
    def tile(k,im):im.save(g.A/f"textures/block/{k}.png")
    tile(WOOD,boards())
    tile(SIGN,plaque())
    g.cube(WOOD)
    def model(k,tex,parts):
        g.save(g.A/f"models/block/{k}.json",dict(parent=g.M+"block/block",
            textures=dict(particle=g.B+WOOD,**{t:g.B+v for t,v in tex.items()}),elements=parts))
    plank=("wood",0,0)
    flag="bellmarket_pennant"
    tile(flag,pennant())
    face=dict(texture="#flag",uv=[0,0,16,13])
    model(flag,dict(wood=WOOD,flag=flag),[
        box((0,14,7),(16,16,9),plank),
        {"from":[0,3,8],"to":[16,16,8],"faces":dict(north=face,south=face)}])
    g.state(flag,{"facing="+f:g.ref(flag,angle) for f,angle in g.FACING.items()})
    pennant().save(g.A/f"textures/item/{flag}.png")
    g.item(flag,flat=True)
    g.loot(flag)
    g.tags("block",[flag],"mineable/hoe")
    g.recipe(flag,flag,4,[" W ","FCF"],W=g.J+WOOD,F=g.J+"tide_blossom",C=g.J+"silver_clover")
    plate=box((0,1,14),(16,15,16),plank)
    plate["faces"]["north"]=dict(texture="#face",uv=[0,1,16,15])
    model(SIGN,dict(wood=WOOD,face=SIGN),[plate])
    g.state(SIGN,{"facing="+f:g.ref(SIGN,angle) for f,angle in g.FACING.items()})
    states={}
    for stage,suffix in enumerate(["","_packed","_delivered"]):
        k=POST+suffix
        tile(k,locker(stage))
        parts=[box((1,0,2),(15,10,14),("mail",0,0),plank,plank),
               box((4,10,4),(12,11,12),plank),
               box((5,11,5),(11,16,11),("mail",0,10),("mail",0,10))]
        model(k,dict(wood=WOOD,mail=k),parts)
        states[f"mail={stage}"]=g.ref(k)
    g.state(POST,states)
    for key in (WOOD,SIGN,POST):
        g.item(key)
        g.loot(key)
        g.tags("block",[key],"mineable/axe")
    g.NAMES["block.jugcraft."+WOOD]="Resin-Sealed Willow Planks"
    g.NAMES["entity.jugcraft."+BOAT]="Bellmarket Post Boat"
    g.NAMES.update({"willow.jugcraft."+k:v for k,v in TEXT.items()})
    g.recipe(WOOD,WOOD,4,[" W ","WRW"," W "],R=g.J+"ember_resin",W=g.J+"bell_willow_planks")
    g.recipe(SIGN,SIGN,2,["WWW"," C "],W=g.J+WOOD,C=g.J+"chiming_seed")
    g.recipe(POST,POST,2,[" C ","WSW","WWW"],W=g.J+WOOD,C=g.J+"chiming_seed",S=g.J+"lunar_selenite")
