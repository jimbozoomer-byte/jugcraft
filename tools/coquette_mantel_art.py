"""Ten winter parlor decorations. The cottage palette, Santa's glass material convention
and the candy bowl's hand-modelled sweets carry through this set.
"""
from math import sqrt
from pathlib import Path

from PIL import Image, ImageDraw

from asset_png import save_rgba
from christmas_candy_bowl import bonbon, mint
from decor_data import box
from model_writer import write

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft"
PREFIX = "coquette_"
# Shared materials from cottage_textures (owner winter building set) and christmas_candy_bowl.
MATERIALS = {
    "gold": "cottage_brushed_brass", "iron": "cottage_iron", "cedar": "cottage_cedar",
    "enamel": "cottage_ivory_enamel", "sugar": "christmas_bowl_sugar",
    "fabric": "coquette_cranberry_damask", "satin": "coquette_blush_satin",
    "shell": "coquette_french_porcelain", "wax": "coquette_cream_wax",
    "leaf": "coquette_mistletoe_leaf", "flame": "coquette_candle_flame",
    "wood": "coquette_rosewood", "chocolate": "coquette_dark_truffle",
    "runner": "coquette_runner_weave", "glass": "coquette_snow_glass"
}


def draw_all(save):
    # All tiles are drawn in the cottage's pink/cranberry/pearl/brass family.
    def tile(material, background):
        image = Image.new("RGBA", (16, 16), background)
        return image, ImageDraw.Draw(image)

    def emit(material, image):
        save(image, "block", MATERIALS[material])

    image, d = tile("fabric", "#90364f")
    for y in (0, 8, 16):
        for x in (0, 8, 16):
            d.line((x-3,y,x,y-3,x+3,y,x,y+3,x-3,y), fill="#a54860")
            d.point((x,y), fill="#b05b6b")
    for x in (4,12):
        for y in (4,12):
            d.line((x-1,y,x+1,y), fill="#7e304a")
            d.point((x,y-1), fill="#a95164")
    emit("fabric", image)

    image, d = tile("satin", "#e6acaf")
    for y in range(-16, 25, 8):
        d.line((0,y,15,y+7),fill="#f0c2ba",width=2)
        d.line((0,y+2,15,y+9),fill="#eab7b4")
        d.line((0,y+4,15,y+11),fill="#d99a9f")
    emit("satin",image)

    image, d = tile("shell", "#f4eadd")
    d.line((1,4,3,2,6,2),fill="#fff6e5")
    d.line((9,10,11,9,14,9),fill="#ebdece")
    d.line((3,15,5,14),fill="#e8d7cb")
    emit("shell", image)

    image, d = tile("wax", "#f5dfb6")
    for x,y in ((2,3),(11,2),(6,8),(1,13),(12,11)):
        d.line((x,y,x+2,y),fill="#fbebc7")
        d.point((x+1,y+1),fill="#edd2ad")
    emit("wax", image)

    image,d=tile("leaf","#647c69")
    for y in range(-14,17,6):
        d.line((0,y,15,y+15), fill="#879678")
        d.line((0,y+1,15,y+16), fill="#72886e")
    emit("leaf",image)

    image,d=tile("wood","#784651")
    for y in (1,6,11,15):
        d.line((0,y,4,y,7,y-1,12,y-1,15,y),fill="#975965")
    d.line((8,9,10,8,12,9,10,10,8,9),fill="#613c49")
    emit("wood",image)

    image,d=tile("chocolate","#613941")
    for x,y in ((1,3),(9,2),(6,8),(13,12),(2,14)):
        d.line((x,y,x+2,y-1),fill="#80544b")
    emit("chocolate",image)

    image,d=tile("flame","#ffc659")
    d.rectangle((0,0,15,3),fill="#ff9a53")
    d.rectangle((4,6,12,15),fill="#ffefae")
    emit("flame", image)

    # Pattern wraps across z=0/16, keeping the gold stitch parallel to the long edge.
    image,d=tile("runner","#963c53")
    for x in (2,13):
        d.line((x,0,x,15), fill="#ddad7c")
    for y in (0,8,16):
        d.line((4,y,7,y-3,8,y-3,11,y,8,y+3,7,y+3,4,y), fill="#b45768")
        d.line((7,y,8,y), fill="#db9293")
    for x in (3,12):
        for y in (1,5,9,13):
            d.point((x,y),fill="#d18c84")
    emit("runner",image)

    # The clear pane is nearly untinted through its centre. Small painted glints follow
    # the milk-bottle owner's blue glass palette and remain visible over pale walls.
    image,d=tile("glass",(164,205,219,33))
    d.line((3,6,3,8),fill=(255,252,245,179))
    d.line((4,5,5,4),fill=(237,250,255,146))
    d.line((12,11,14,9),fill=(218,241,253,65))
    emit("glass",image)


def piece(lo, hi, texture, turn=None, **kw):
    rot = None
    if turn:
        axis, angle, origin = turn
        rot = {"axis":axis, "angle":angle, "origin":list(origin)}
    return box(lo, hi, "#" + texture, rotation=rot, **kw)


def slab(x, z, y, top, rx, rz, material):
    """Shallow ceramic/turned sections with clipped corners and no doubled exterior."""
    cut = min(rx,rz) * .30
    return [piece((x-rx+cut,y,z-rz),(x+rx-cut,top,z-rz+cut),material),
            piece((x-rx,y,z-rz+cut),(x+rx,top,z+rz-cut),material),
            piece((x-rx+cut,y,z+rz-cut),(x+rx-cut,top,z+rz),material)]


def bow(x,y,z,width=4, material="satin"):
    """Front-facing satin loops, pinched knot and staggered fishtails."""
    k = width/4
    def loop(lo,hi,angle):
        return piece(tuple(a+b*k for a,b in zip((x,y,z),lo)),
                     tuple(a+b*k for a,b in zip((x,y,z),hi)),
                     material,("z",angle,(x,y,z)))
    return [loop((-2,-.52,-.24),(-.33,.55,.24),-22.5),
            loop((.33,-.52,-.24),(2,.55,.24),22.5),
            loop((-.65,-1.9,-.05),(-.06,-.05,.21),-22.5),
            loop((.06,-1.5,-.04),(.65,-.05,.22),22.5),
            piece((x-.39*k,y-.45*k,z-.34*k),(x+.39*k,y+.45*k,z+.24*k),material)]


def swan():
    p = slab(8.3,8.3,0,.65,4.6,2.75,"gold")
    p += slab(8.3,8.3,.65,2.1,5.0,2.9,"shell")
    p += slab(8.4,8.3,2.1,3.85,4.8,2.5,"shell")
    # Downward neck at the breast, rising swan-neck curve, curled back toward the tip.
    p += [piece((3.95,2.7,7.0),(6.15,5.7,9.5),"shell",("z",22.5,(5.3,3.15,8.0))),
          piece((3.36,5.1,7.22),(5.03,7.7,9.13),"shell",("z",-22.5,(4.3,5.35,8))),
          piece((3.6,7.25,7.05),(6.05,8.65,9.18),"shell"),
          piece((2.55,7.39,7.56),(3.64,8.08,8.70),"gold"),
          piece((2.12,7.18,7.71),(2.68,7.79,8.56),"iron"),
          piece((4.12,7.95,6.91),(4.54,8.29,7.10),"iron"),
          piece((4.12,7.95,9.16),(4.54,8.29,9.33),"iron"),
          piece((10.2,2.9,7.3),(13.8,4.65,9.2),"shell",("z",22.5,(10.7,3.1,8.2)))]
    for z in (5.56,9.63):
        p += [piece((6.1,1.95,z),(11.55,3.15,z+.95),"enamel",("z",22.5,(7.1,2.15,z))),
              piece((7.1,2.50,z+.06),(11.33,3.47,z+.9),"shell",("z",22.5,(7.5,2.75,z)))]
    return p + bow(5.25,4.15,6.88,1.9,"fabric")


def slipper_globe():
    p = slab(8,8,0,.7,4.6,4.6,"gold") + slab(8,8,.7,2.05,4.85,4.85,"wood")
    p += slab(8,8,2.05,2.45,4.68,4.68,"gold") + slab(8,8,2.45,2.95,4.0,4.0,"shell")
    # A pink ballet slipper balanced on pointe with crossed ribbons above the heel.
    p += [piece((5.5,3.05,7.24),(9.9,4.05,8.98),"gold",("z",22.5,(5.5,3.05,8))),
          piece((5.23,3.04,7.19),(7.00,4.19,8.99),"satin"),
          piece((6.7,3.8,7.31),(9.95,4.65,8.92),"satin",("z",22.5,(6.7,3.8,8))),
          piece((9.1,4.78,7.34),(10.28,6.05,8.83),"satin"),
          piece((8.1,4.70,7.35),(8.65,7.06,7.7),"fabric",("z",-22.5,(8.3,4.7,8))),
          piece((9.13,4.75,7.32),(9.66,7.22,7.65),"satin",("z",22.5,(9.3,4.75,8)))]
    p += bow(9.25,7.12,7.78,1.8)
    for x,y,z in ((5.4,6.8,9),(7.1,7.6,10.6),(11.1,5.2,8.3),(6.5,5.7,6.35)):
        p.append(piece((x,y,z),(x+.30,y+.34,z+.30),"shell"))
    # Eight thin panes per latitude trace a faceted sphere. Each pane has its own
    # outward face. Keeping the back of a pane clear avoids a second layer of glare.
    bands = ((2.9,3.85,3.55),(3.85,5,4.3),(5,7.8,4.85),
             (7.8,9.05,4.45),(9.05,10,3.6),(10,10.7,2.35))
    for i,(bottom,top,radius) in enumerate(bands):
        half = radius*(sqrt(2)-1)
        corners = (((8-half,bottom,8-radius),(8+half,top,8-radius+.10),"north"),
                   ((8-half,bottom,8+radius-.10),(8+half,top,8+radius),"south"),
                   ((8-radius,bottom,8-half),(8-radius+.10,top,8+half),"west"),
                   ((8+radius-.10,bottom,8-half),(8+radius,top,8+half),"east"))
        for lo,hi,face in corners:
            for diagonal in (False,True):
                uv_start = 1 if (face=="north" and not diagonal) or (face=="west" and diagonal) else 7
                uvs = {face:[uv_start, (10.75-top)*1.8, uv_start+6.8, (10.75-bottom)*1.8]}
                turn = ("y",45,(8,0,8)) if diagonal else None
                p.append(piece(lo,hi,"glass",turn,faces=[face],uvs=uvs))
        if i:
            outer,inner = sorted((radius,bands[i-1][2]), reverse=True)
            # Shoulder ledges close the gaps between successive glass latitudes.
            face = "up" if inner==radius else "down"
            width = (outer+inner)*.5*(sqrt(2)-1)
            corners = (((8-width,bottom-.025,8-outer),(8+width,bottom+.025,8-inner)),
                       ((8-width,bottom-.025,8+inner),(8+width,bottom+.025,8+outer)),
                       ((8-outer,bottom-.025,8-width),(8-inner,bottom+.025,8+width)),
                       ((8+inner,bottom-.025,8-width),(8+outer,bottom+.025,8+width)))
            for a,b in corners:
                for rotation in (None,("y",45,(8,0,8))):
                    p.append(piece(a,b,"glass",rotation,faces=[face],uvs={face:[9,14,12,15]}))
    p += slab(8,8,10.7,10.78,2.34,2.34,"glass")
    return p


def music_box():
    p = []
    for x in (3.2,11.4):
        for z in (4.3,10.6):
            p.append(piece((x,0,z),(x+1.4,1.0,z+1.4),"gold"))
    p.extend([piece((2.65,.90,3.75),(13.15,1.48,12.45),"gold"),
              piece((3,1.48,4.05),(12.8,4.60,12.18),"wood"),
              piece((2.75,4.6,3.8),(13.06,5.16,12.36),"satin"),
              piece((3.14,5.16,4.25),(12.62,5.38,11.91),"gold"),
              piece((5.16,5.38,6.0),(10.8,5.7,10.45),"enamel"),
              piece((3.63,5.38,10.74),(12.15,8.73,11.18),"wood",("x",22.5,(8,5.38,10.9))),
              piece((4.36,5.94,10.6),(11.45,8.12,10.78),"satin",("x",22.5,(8,5.38,10.9))),
              piece((7.2,2.18,3.72),(8.73,3.75,4.13),"gold"),
              piece((12.77,2.42,8.01),(14.17,3.12,8.72),"gold"),
              piece((13.77,2.45,8.02),(14.24,4.48,8.66),"gold"),
              piece((14.17,4.02,7.8),(15.28,4.77,8.86),"wood"),
              piece((7.74,5.64,7.87),(8.30,8.55,8.42),"gold")])
    p += slab(8,8,5.73,6.0,1.51,1.51,"gold")
    return p + bow(8.02,7.43,8.00,3.2,"fabric")


def candle(x,z,wax_y,height,lit):
    p=slab(x,z,wax_y,wax_y+height,0.9,.9,"wax")
    tip=wax_y+height
    # Individual wax runs sit proud of the front wall.
    p.extend([piece((x-.45,tip-.67,z-.96),(x-.15,tip-.05,z-.82),"enamel"),
              piece((x-.13,tip,z-.12),(x+.13,tip+.35,z+.12),"iron")])
    if lit:
        p.extend([piece((x-.38,tip+.31,z-.33),(x+.38,tip+1.05,z+.33),"flame",light=13),
                  piece((x-.16,tip+1.02,z-.18),(x+.18,tip+1.46,z+.18),"wax",light=15)])
    return p


def candlesticks(lit):
    p=[]
    for x,z,cup,stem in ((5.18,6.75,4.05,3.10),(10.45,9.32,5.76,3.85)):
        p.extend(slab(x,z,0,.64,2.34,2.20,"gold"))
        p.extend(slab(x,z,.64,1.1,1.71,1.55,"wood"))
        p.append(piece((x-.48,1.1,z-.5),(x+.48,cup-.4,z+.50),"gold"))
        p.extend(slab(x,z,cup-.48,cup,1.01,1.0,"gold"))
        p.extend(slab(x,z,cup,cup+.4,1.51,1.45,"shell"))
        p.extend(candle(x,z,cup+.4,stem,lit))
        p.extend(bow(x,cup-.67,z-.49,3.60,"fabric"))
    return p

def teacup(lit):
    p = slab(8,8,0,.40,5.7,4.75,"gold") + slab(8,8,.4,.75,5.95,4.95,"shell")
    p += slab(7.35,8,.75,1.18,2.16,2.10,"gold")
    p += slab(7.35,8,1.18,1.9,2.64,2.38,"shell")
    p += slab(7.35,8,1.9,3.1,3.07,2.70,"satin")
    p += slab(7.35,8,3.1,4.78,3.42,2.97,"shell")
    p += slab(7.35,8,4.78,5.03,3.49,3.04,"gold")
    p += slab(7.35,8,5.03,5.10,3.17,2.76,"wax")
    # Squared loop handle with light through its centre.
    p.extend([piece((10.52,3.93,7.37),(12.95,4.75,8.63),"shell"),
              piece((12.68,2.55,7.45),(13.48,4.48,8.54),"shell"),
              piece((10.09,1.96,7.42),(13.0,2.73,8.58),"shell",("z",22.5,(10.35,2.1,8))),
              piece((7.18,5.10,7.87),(7.45,5.48,8.14),"iron")])
    for x,y in ((6.8,3.55),(7.47,3.37),(7.42,3.91)):
        p.append(piece((x,y,4.89),(x+.69,y+.58,5.10),"fabric"))
    p.extend([piece((6.44,3.40,4.86),(7.13,3.73,5.13),"leaf"),
              piece((7.83,3.54,4.84),(8.62,3.86,5.10),"leaf")])
    if lit:
        p.extend([piece((6.87,5.45,7.64),(7.78,6.47,8.40),"flame",light=13),
                  piece((7.07,6.45,7.85),(7.51,6.98,8.21),"wax",light=15)])
    return p


def hatbox_layer(x,z,base,top,rx,rz,material):
    # Finer stepped quarter-ellipses make hatboxes round in plan at the same
    # voxel scale as the straight satin ribbons and fasteners.
    p=[]
    profile=((0,.41,1),(.41,.60,.94),(.60,.78,.82),(.78,.91,.65),(.91,1,.42))
    for near,far,width in profile:
        for a,b in ((near,far),(-far,-near)) if near else ((-far,far),):
            p.append(piece((x-rx*width,base,z+rz*a),(x+rx*width,top,z+rz*b),material))
    return p


def hatboxes():
    p=[]
    for x,z,y,h,rx,rz,body,lid,ribbon in (
            (8.65,8.52,0,3.32,5.67,4.86,"fabric","wood","satin"),
            (7.58,8.13,3.76,2.86,4.33,3.68,"shell","satin","gold"),
            (8.59,8.65,7.09,2.35,3.33,2.8,"satin","fabric","shell")):
        p.extend(hatbox_layer(x,z,y,y+h,rx,rz,body))
        p.extend(hatbox_layer(x,z,y+h,y+h+.44,rx+.16,rz+.16,lid))
        p.extend([piece((x-.48,y+.04,z-rz-.09),(x+.48,y+h,z-rz+.04),ribbon),
                  piece((x-.50,y+h+.44,z-rz+.06),(x+.50,y+h+.51,z+rz-.06),ribbon)])
    return p + bow(8.60,10.46,8.82,4.22,"fabric")


def runner():
    # Tiles align in world units. Side welts never touch either end overlay.
    middle=[piece((1,0,0),(15,.34,16),"runner",uvs={"up":[1,0,15,16]}),
            piece((1,.34,0),(1.39,.45,16),"satin"),
            piece((14.61,.34,0),(15,.45,16),"satin")]
    def end(north):
        def rect(x,X,z,Z,y,Y,mat):
            if not north:
                z,Z=16-Z,16-z
            return piece((x,y,z),(X,Y,Z),mat)
        parts=[rect(1.41,14.59,1.09,1.57,.34,.46,"gold"),
               rect(1.42,14.58,.64,.99,.34,.42,"shell")]
        for x in (1.8,3.75,5.70,7.65,9.60,11.55,13.50):
            parts.append(rect(x,x+.68,.06,.65,.34,.44,"shell"))
        return parts
    return middle,end(True),end(False)


def chimes():
    p=[piece((6.93,15.46,6.90),(9.07,16,9.10),"gold"),
       piece((7.81,13.08,7.82),(8.19,15.46,8.18),"gold")]
    p+=slab(8,8,12.8,13.14,3.3,2.13,"wood")
    # Uneven tubular brass chimes hang beside the angel, each with its own clapper.
    for x,z,low in ((4.96,7.12,3.75),(6.1,9.1,2.12),(9.63,9.38,2.90),(11.04,7.07,4.40)):
        p.extend([piece((x-.1,low+5,z-.1),(x+.1,12.82,z+.1),"wood"),
                  piece((x-.36,low,z-.36),(x+.36,low+5,z+.36),"gold"),
                  piece((x-.19,low-.34,z-.19),(x+.19,low,z+.19),"iron")])
    p.extend([piece((7.88,9.0,7.03),(8.12,12.91,7.28),"gold"),
              piece((7.37,7.58,6.77),(8.63,8.94,7.80),"satin"),
              piece((7.41,6.14,6.79),(8.61,7.61,7.93),"shell"),
              piece((6.72,5.14,6.56),(9.29,6.24,8.07),"shell"),
              piece((6.33,4.77,6.42),(9.67,5.14,8.22),"gold"),
              piece((5.91,6.56,7.06),(7.78,7.73,7.65),"satin",("z",-22.5,(7.47,6.67,7.4))),
              piece((8.24,6.56,7.07),(10.12,7.72,7.65),"satin",("z",22.5,(8.51,6.67,7.4))),
              piece((7.18,9.06,6.54),(8.84,9.36,8.09),"gold")])
    return p


def tray():
    # Two separate dishes raised on a brass spindle. Low foot, raised lip and topping
    # relief follow the cookie plate rules. Individual candies use the bowl's model art.
    p=slab(8,8,0,.52,2.7,2.6,"gold")+slab(8,8,.52,1.13,1.68,1.63,"shell")
    for y,r in ((1.13,6.0),(6.0,3.95)):
        p+=slab(8,8,y,y+.47,r,r*.88,"gold")
        p+=slab(8,8,y+.47,y+.79,r+.15,r*.88+.15,"shell")
        p+=slab(8,8,y+.79,y+.91,r-.4,r*.88-.40,"satin")
    p.extend([piece((7.56,2.04,7.55),(8.44,6.0,8.45),"gold"),
              piece((7.70,6.91,7.70),(8.30,8.17,8.30),"gold")])
    p+=slab(8,8,8.17,8.86,.62,.60,"gold")
    p+=bonbon(5.1,2.04,6.00,0,-22.5)+bonbon(11.13,2.04,7.08,1,22.5)
    p+=bonbon(7.1,2.04,10.65,2,22.5)
    # Cocoa truffles with a pearl sprinkle or a sugar-drizzle cross.
    for x,y,z in ((9.93,2.04,10.84),(5.95,6.91,8.68),(9.95,6.91,8.72)):
        p+=slab(x,z,y,y+.55,.95,.86,"chocolate")
        p+=slab(x,z,y+.55,y+1.05,.72,.63,"chocolate")
        p.append(piece((x-.47,y+1.05,z-.10),(x+.47,y+1.19,z+.09),"shell",("y",22.5,(x,y,z))))
    # Same solid sugar wheel as the peppermint bowl, scaled onto the upper cake dish.
    for model in mint(0,0,0):
        for key in ("from","to"):
            model[key]=[round(v*.64+offset,4) for v,offset in zip(model[key],(7.82,6.91,6.2))]
        p.append(model)
    return p


def cushion():
    p=slab(7.96,8.14,0,.57,5.75,4.80,"fabric")
    p+=slab(7.96,8.14,.57,1.74,6.52,5.35,"fabric")
    p+=slab(7.96,8.14,1.74,2.04,6.64,5.48,"satin")
    p+=slab(7.96,8.14,2.04,3.12,6.36,5.18,"fabric")
    p+=slab(7.96,8.14,3.12,3.49,5.55,4.48,"fabric")
    p.extend([piece((4.26,3.49,7.65),(11.65,3.65,8.56),"satin"),
              piece((5.0,3.56,6.9),(7.9,4.32,8.57),"satin",("y",-22.5,(7.69,3.56,8.14))),
              piece((8.10,3.56,7.48),(11.0,4.35,9.16),"satin",("y",22.5,(8.29,3.56,8.14))),
              piece((7.37,3.64,7.43),(8.63,4.40,8.74),"gold")])
    for x,z in ((2.01,3.80),(13.43,3.80),(2.01,12.08),(13.43,12.08)):
        p.extend([piece((x-.29,1.11,z-.29),(x+.29,2.17,z+.29),"gold"),
                  piece((x-.39,.37,z-.36),(x+.39,1.11,z+.36),"satin")])
    return p


def models(write, assets):
    middle,north,south=runner()
    pieces={
        "porcelain_swan":(swan(),"shell"),"slipper_globe":(slipper_globe(),"wood"),
        "ribbon_music_box":(music_box(),"wood"),"bow_candlesticks":(candlesticks(False),"gold"),
        "bow_candlesticks_lit":(candlesticks(True),"gold"),"teacup_candle":(teacup(False),"shell"),
        "teacup_candle_lit":(teacup(True),"shell"),"hatbox_gifts":(hatboxes(),"satin"),
        "velvet_runner":(middle+north+south,"fabric"),"velvet_runner_middle":(middle,"fabric"),
        "velvet_runner_north_end":(north,"fabric"),"velvet_runner_south_end":(south,"fabric"),
        "angel_chimes":(chimes(),"gold"),"bonbon_tray":(tray(),"shell"),
        "fireside_cushion":(cushion(),"fabric")}
    for name,(parts,particle) in pieces.items():
        used={face["texture"][1:] for part in parts for face in part["faces"].values()}
        textures={material:"jugcraft:block/"+MATERIALS[material] for material in sorted(used)}
        if "glass" in textures:
            textures["glass"]={"sprite":textures["glass"],"force_translucent":True}
        textures["particle"]="jugcraft:block/"+MATERIALS[particle]
        gui_scale,gui_y = (1.1,0.0) if name=="angel_chimes" else (1.2,3.3)
        if name.startswith("velvet_runner") or name=="fireside_cushion":
            gui_scale,gui_y=1.06,5.75
        model={"parent":"minecraft:block/block","textures":textures,"elements":parts,
               "display":{"gui":{"rotation":[25,32,0],"translation":[0,gui_y,0],
                                 "scale":[gui_scale,gui_scale,gui_scale]}}}
        write(assets / f"models/block/{PREFIX}{name}.json", model)


if __name__ == "__main__":
    draw_all(lambda image,group,name: save_rgba(image,ASSETS/f"textures/{group}/{name}.png"))
    models(write,ASSETS)

