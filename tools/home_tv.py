"""Television alcove and butterfly vitrine from the two living room angles."""
from math import cos, sin, pi
from PIL import Image
from home_art import box, color, model, octagon, paint, panel, stamp
from home_hall import books, sunflower
from home_kitchen import jar

CATALOG = {
    "walnut_wall_telephone": ("Walnut Wall Telephone","oak_planks iron_nugget black_dye redstone string","axe",1,"facing"),
    "parlor_tree": ("Parlor Tree in a White Planter","flower_pot jungle_sapling bone_meal white_dye","axe",1,"tower2"),
    "butterfly_vitrine": ("Amber Butterfly Display Case","glass glass_pane iron_bars glowstone_dust yellow_dye honeycomb","pickaxe",1,"tower2"),
    "wood_cased_tv": ("Wood-Cased Television","glass_pane dark_oak_planks redstone_lamp iron_ingot","axe",1,"fire"),
    "floor_speaker": ("Wooden Floor Speaker","oak_planks note_block black_dye","axe",1,"facing"),
    "framed_cassettes": ("Framed Cassette Pair","item_frame black_dye red_dye yellow_dye","axe",1,"facing"),
    "pantry_book_shelf": ("Books and Jam Display Shelves","bookshelf spruce_slab jugcraft:berry_preserve_jars","axe",1,"facing"),
    "gold_sunflower_vase": ("Gold Sunflower Vase","flower_pot gold_nugget sunflower","pickaxe",1,"facing"),
    "wicker_gift_basket": ("Wicker Gift Basket","wheat wheat paper red_dye yellow_dye string","axe",1,"facing"),
}


def paintings():
    def bars(x,y):
        if min(x,31-x)+min(y,31-y)<3:
            return color("241f28")
        if y>=25:
            return color(("191d48","f9efe0","411338","211e27","211e27","332e34","18181c")[x*7//32])
        if y>=22:
            return color(("2339e4","17151a","d92ac2","17151a","2fddd4","17151a","ddddcd")[x*7//32])
        rgb = color(("fffce9","ffe825","0ee9fa","36ec51","fa35c8","f32e36","3f43fc")[x*7//32])
        return tuple(int(c*(.86 if y%2 else 1)) for c in rgb)

    def cone(x,y):
        d = ((x-15.5)**2+(y-15.5)**2)**.5
        if d>16: return color("271b1b")
        if d>14: return color("4e4442" if y<15 else "211c21")
        if d>12: return color("141119")
        if d>5: return color(("433b40" if y>16 else "302935") if d>7 else "18151c")
        return color("8f8485" if x+y<27 else "3b3841")

    def dial(x,y):
        if (x-16)**2+(y-16)**2<27: return color("e5ca97")
        for i in range(10):
            a = i*.53+.1
            if (x-16-11*cos(a))**2+(y-16-11*sin(a))**2<4:
                return color("e8c68b")
        return color("282127")
    glass = Image.new("RGBA",(32,32))
    for x,y in ((3,7),(4,6),(5,5),(6,4),(7,3),(4,9),(5,8),(6,7),(26,26),(27,25),(28,24)):
        glass.putpixel((x,y),(220,240,233,255))
    return {"case_glass":glass,"test_bars":paint(32,bars),"speaker_cone":paint(32,cone),"phone_dial":paint(32,dial)}


def television(on):
    parts = [box(1,.6,1.6,15,11.7,13.7,"walnut"),box(1.31,1,1.32,14.69,11.3,1.6,"mahogany"),
             box(3.14,1.42,1.04,14.28,10.95,1.32,"iron"),
             box(3.63,1.89,.91,13.79,10.48,1.04,panel("coal","north","test_bars") if on else "slate",glow=12 if on else 0),
             box(1.66,1.5,1.14,2.86,10.9,1.32,"ebony"),
             box(1.94,1.83,1.04,2.45,2.11,1.14,"leaf" if on else "ruby",glow=9 if on else 0)]
    for x in (2,12):
        parts.append(box(x,0,3,x+2,.6,12,"ebony"))
    for y in (8.63,10):
        parts += [box(1.85,y-.42,.73,2.69,y+.42,1.14,"iron"),box(2.18,y,.65,2.32,y+.31,.73,"linen")]
    for i in range(11):
        parts.append(box(1.79,2.8+i*.46,1.07,2.75,3+i*.46,1.14,"coffee"))
    for x in range(3,14):
        parts.append(box(x,9,13.7,x+.34,10.88,13.79,"coal"))
    return parts


def speaker():
    parts = [box(3,0,4,13,15.7,12,"oak"),box(3.36,.38,3.83,12.64,15.33,4,"coffee")]
    for y,r in ((4.87,3.88),(11.72,2.06)):
        parts += [box(8-r,y-r,3.6,8+r,y+r,3.83,panel("ebony","north","speaker_cone")),
                  box(8-r*.22,y-r*.22,3.41,8+r*.22,y+r*.22,3.6,"slate")]
    return parts


def tapes():
    parts = []
    for y,t in ((1,"ruby"),(9.5,"gilt")):
        parts += [box(3.7,y,15.1,12.3,y+5.45,16,"iron"), box(4.4,y+3.61,14.99,11.6,y+4.75,15.1,t),
                  box(6.12,y+1.94,15,9.88,y+3.2,15.1,"coal"),box(5.5,y+.15,15,10.5,y+.92,15.1,"slate")]
        for x in (6.64,9.36):
            parts.append(box(x-.35,y+2.25,14.91,x+.35,y+2.95,15,"linen"))
    return parts


def phone():
    parts = [box(4,.4,12,12,14.6,16,"oak"),box(3.6,14.6,11.6,12.4,15.4,16,"mahogany"),
             box(3.2,1,7,12.8,1.77,12,"honey"),box(5.2,3.4,10.9,10.8,9,12,"bronze"),
             box(5.6,3.8,10.6,10.4,8.6,10.9,panel("iron","north","phone_dial")),
             box(7.4,10,10,8.6,11.4,12,"bronze"),box(6.4,9.7,8.9,9.6,12.5,10,"iron"),
             box(6.89,10.1,8.67,9.11,12.1,8.9,"coal"),
             box(11.99,10.3,13,14,10.91,13.85,"bronze"),box(13.05,5.9,11.95,14.3,11.8,13,"iron"),
             box(12.55,5,11.35,14.8,6.5,13.6,"coal"),box(12.54,11.7,11.35,14.8,12.8,13.6,"coal"),
             box(13.38,1.09,12.3,13.78,5,12.7,"iron"),box(10.9,.2,12.32,11.29,.4,12.68,"iron"),
             box(11.29,.2,12.34,13.78,.54,12.66,"iron"),box(13.38,.54,12.33,13.78,1.09,12.67,"iron")]
    for x in (5.95,10.05):
        parts.append(box(x-1.21,12.49,10.76,x+1.21,14.35,12,"slate"))
    return parts


def planter(top):
    # Separate leaf blades fan away from the trunk. Short front leaves reveal the crown.
    if not top:
        out = octagon(8,0,8,4.45,.8,"linen")+octagon(8,.8,8,4.84,6.51,"cream")
        out += octagon(8,7.31,8,5.35,1.41,"chalk")+octagon(8,8.72,8,4.5,.11,"coffee")
        return out+[box(7.4,8.83,7.42,8.6,16,8.58,"coffee")]
    out = [box(7.4,0,7.42,8.6,9.48,8.58,"coffee")]
    for i,(y,w,h) in enumerate(((.5,7,5.2),(4,6.7,6.3),(7.4,4.7,6.7))):
        for k in range(4):
            a = i*.79+k*pi/2
            dx,dz = cos(a),sin(a)
            for j in range(5):
                t = (j+.5)/5
                x,z = 8+w*dx*t,8+w*dz*t
                lo = y+h*(t-.15)
                r = (.69,1.22,1.46,1.12,.62)[j]
                out.append(box(x-r,lo,z-r,x+r,lo+h*.3,z+r, "leaf" if (j+k+i)%4==0 else "pine"))
    return out


def case(top):
    if not top:
        out = [box(.7,0,.7,15.3,1,15.3,"iron"),box(1,1,1,15,1.5,15,"slate"),
               box(.7,14.2,.7,15.3,15.1,15.3,"slate"),box(.5,15.1,.5,15.5,16,15.5,"jade",glow=9)]
        for t in (1.2,4.46,7.71,10.96,14.22):
            out += [box(t,1.5,1.15,t+.58,14.2,1.73,"slate"),box(t,1.5,14.27,t+.58,14.2,14.85,"slate")]
            if t not in (1.2,14.22):
                out += [box(1.2,1.5,t,1.78,14.2,t+.58,"slate"),box(14.22,1.5,t,14.8,14.2,t+.58,"slate")]
        out.extend([box(6.7,1.5,6.7,9.3,14.2,9.3,"bronze"),box(7,6,.79,9,9,1.15,"gilt")])
        return out
    # Open views through fine corner glazing bars, with an illuminated specimen on a brass pin.
    out = [box(6,0,6,10,.48,10,"bronze"),box(7.74,.48,7.74,8.26,8.3,8.26,"gilt"),
           box(7.55,6,7.2,8.45,11,7.71,"coffee")]
    for x in (1,14.71):
        for z in (1,14.71):
            out.append(box(x,0,z,x+.29,15,z+.29,"iron"))
    for y in (0,14.71):
        for t in (1,14.71):
            out += [box(1.29,y,t,14.71,y+.29,t+.29,"iron"),box(t,y,1.29,t+.29,y+.29,14.71,"iron")]
    # Keep the reflections near the corners so the wing markings remain visible.
    for t in (1.08,14.78):
        out += [box(1.29,.29,t,14.71,14.71,t+.13,{"north":"case_glass!","south":"case_glass!"}),
                box(t,.29,1.29,t+.13,14.71,14.71,{"east":"case_glass!","west":"case_glass!"})]
    out.append(box(1.29,14.8,1.29,14.71,14.92,14.71,{"up":"case_glass!","down":"case_glass!"}))
    rows = ["...bbbbb","..bgccgb",".bgcyyb.",".bybygb.","bgybgb..","bygbb...","bbgcyb..",".bgyyb..","..bgb...","...b...."]
    for mirror in (-1,1):
        wing = stamp([r[::-1] if mirror<0 else r for r in rows],8 if mirror<0 else 14,13,7.74,.75,.48,
                     {"b":"coffee","g":"gilt","c":"cream","y":"butter"})
        for part in wing:
            part["rotation"] = {"axis":"y","angle":-22.5*mirror,"origin":[8,8,8]}
            part["light_emission"] = 8
            out.append(part)
        x = 8+mirror*.25
        out.append(box(x-.1,10.9,7.3,x+.1,12.35,7.53,"coffee",turn=("z",-22.5*mirror,(x,11,7.4))))
    return out


def shelves():
    out = [box(0,0,15,16,16,16,"walnut"),box(0,0,6,16,1.11,15,"mahogany"),
           box(0,7.42,6,16,8.53,15,"mahogany"),box(0,15.1,6,16,16,15,"mahogany")]
    for i,x in enumerate((3.5,8,12.5)):
        out += jar(x,1.11,10.4,i==1)
    return out+books(2.5,8.53,8.2)


def flowers():
    out = octagon(8,0,8,2.7,.6,"bronze")+octagon(8,.6,8,3.84,4.24,"gilt")
    out += octagon(8,4.84,8,2.9,.93,"gilt")+octagon(8,5.77,8,1.71,1.17,"bronze")
    for x,y,z in ((3,9.84,7.51),(12.88,10.32,7.87),(8,13.44,6.7)):
        for j in range(5):
            s = j/4
            a,b,c = 8+(x-8)*s,6.94+(y-6.94)*s,8+(z-7.4)*s
            out.append(box(a-.74,b-.09,c-.39,a+.74,b+(y-6.94)/4,c+.39,"pine"))
        out += sunflower(x,y,z)
    return out+[box(4.8,7.1,5.7,7.71,7.89,7.62,"leaf"),box(9.1,7.5,7,12.3,8.3,8.75,"pine")]


def basket():
    out = [box(1,0,1,15,1,15,"coffee")]
    for t in (1,13.93):
        out += [box(t,1,1,t+1.07,6,15,"willow"),box(2.07,1,t,13.93,6,t+1.07,"willow")]
        out += [box(t-.19,6,.81,t+1.26,6.6,15.19,"reed"),box(2.26,6,t-.19,13.74,6.6,t+1.26,"reed")]
    for x,y,z,w,h,m,t in ((2.4,1,2.5,5,7,"ruby","butter"),(8.4,1,3.3,4.8,8.4,"gilt","ruby"),
                           (4.2,1,9,4.9,9.4,"cream","rose"),(9.8,1,9.7,3.8,6.2,"wine","gilt")):
        c = x+w/2
        out += [box(x,y,z,x+w,y+h,z+w,m),box(c-.5,y,z-.06,c+.5,y+h+.08,z+w+.06,t),
                box(x-.04,y+h,z+w/2-.45,x+w+.04,y+h+.11,z+w/2+.45,t),
                box(c-1.28,y+h+.11,z+w/2-.34,c+1.28,y+h+.83,z+w/2+.34,t)]
    return out


def models():
    return {k:model(v,p) for k,v,p in (
        ("walnut_wall_telephone",phone(),"oak"),("parlor_tree_0",planter(False),"cream"),
        ("parlor_tree_1",planter(True),"pine"),("butterfly_vitrine_0",case(False),"slate"),
        ("butterfly_vitrine_1",case(True),"butter"),("wood_cased_tv",television(False),"walnut"),
        ("wood_cased_tv_lit",television(True),"test_bars"),("floor_speaker",speaker(),"oak"),
        ("framed_cassettes",tapes(),"iron"),("pantry_book_shelf",shelves(),"walnut"),
        ("gold_sunflower_vase",flowers(),"gilt"),("wicker_gift_basket",basket(),"willow"))}
