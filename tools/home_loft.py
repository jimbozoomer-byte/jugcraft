"""The honey birch attic. Local front is north. The quilt runs along Z toward the pillow."""
from math import hypot
from home_art import box, color, model, octagon, paint, panel, stamp
from home_entry import frame
from home_hall import books

CATALOG = {
    "birch_wardrobe": ("Twin-Door Birch Wardrobe","chest birch_door birch_door iron_nugget","axe",1,"storage2"),
    "lemon_guitar": ("Lemon Electric Guitar on Stand","yellow_dye white_dye string stick spruce_planks iron_nugget","axe",1,"tower2"),
    "wooden_toy_engine": ("Wooden Toy Steam Engine","spruce_slab oak_button dark_oak_button stick","axe",1,"facing"),
    "mint_shelf_doll": ("Mint-Haired Shelf Doll","clay_ball green_dye lime_dye red_dye white_dye","pickaxe",1,"facing"),
    "potted_split_leaf": ("Potted Split-Leaf Plant","flower_pot jungle_leaves vine","axe",1,"facing"),
    "birch_display_shelf": ("Low Birch Display Shelf","bookshelf birch_slab fern leather","axe",1,"facing"),
    "birch_writing_desk": ("Birch Writing Desk End","chest birch_slab iron_nugget stick","axe",1,"cabinet"),
    "birch_desk_extension": ("Birch Writing Desk Extension","birch_slab stick stick","axe",2,"facing"),
    "steel_school_chair": ("Steel School Chair","iron_bars iron_nugget gray_carpet","pickaxe",1,"facing"),
    "open_laptop": ("Open Laptop","glass_pane iron_ingot redstone black_dye","pickaxe",1,"fire"),
    "white_study_lamp": ("White Study Lamp","white_dye iron_nugget glass_pane glowstone_dust","pickaxe",1,"fire"),
    "blue_desk_clock": ("Round Blue Desk Clock","clock blue_dye iron_nugget","pickaxe",1,"facing"),
    "hardback_stack": ("Stack of Hardbacks","book book book green_dye","",1,"facing"),
    "birch_drawer_bookcase": ("Birch Drawer Bookcase","chest bookshelf birch_planks iron_nugget","axe",1,"storage2"),
    "oatmeal_round_rug": ("Round Oatmeal Rug","white_carpet white_carpet brown_dye string string","",1,"mat"),
    "teal_quilt_bed": ("Teal Quilt Bed","cyan_bed white_carpet birch_planks","axe",1,"bed"),
    "white_loft_rail": ("White Loft Guardrail","iron_bars white_dye birch_slab","pickaxe",4,"facing"),
    "sloping_oak_rafter": ("Sloping Dark Oak Rafter","dark_oak_log dark_oak_slab","axe",2,"facing"),
    "honey_timber_plaster": ("Honey Timber and Plaster","stripped_oak_log calcite bone_meal","axe",4,"facing"),
    "attic_casement": ("Dark Attic Casement","black_dye glass_pane dark_oak_slab","pickaxe",2,"facing"),
}


def paintings():
    def grain(x,y):
        return color(("d1ad7e","d9b785","e4c595","e2c191","d9b785")[(x//3+y//12+(x==6))%5])
    def rug(x,y):
        d = hypot(x-31.5,y-31.5)
        return color("bda891" if d>30 else "e3d6c1" if d>28 else "cdbfa9" if d>26 else
                     ("efe6d4","f3eadb","e9dfcb")[(x//3+y*5)%3])
    def screen(x,y):
        if x<3 or y<3 or y>26: return color("303542")
        if y<6: return color("71979e")
        if x<10: return color("a4babe" if y%4==0 else "516e7c")
        if 13<x<28 and y in (10,12,14,16,22): return color("8ca5af")
        return color("e5eded")
    def keys(x,y):
        if y>=22: return color("98a0a5" if 10<x<22 and y<30 else "c2c6c3")
        return color("c2c6c3" if x%3==0 or y%4==0 else "30303a")
    def clock(x,y):
        dx,dy=x-15.5,y-15.5
        if abs(dx)<1 and -11<dy<1 or abs(dx+dy)<1.4 and 0<dy<7: return color("1f2430")
        if 11<hypot(dx,dy)<14 and min(abs(dx),abs(dy),abs(abs(dx)-abs(dy)))<1.3: return color("473f3d")
        return color("fff4da")
    return {"pale_birch":paint(16,grain),"oat_rings":paint(64,rug),"notebook_ui":paint(32,screen),
            "laptop_keys":paint(32,keys),"desk_dial":paint(32,clock),
            "quilt":paint(16,lambda x,y:color(("176b71","21787a","287f81","317e80")[(x//4+y//4)%4]))}


def pull(x,y,z):
    return [box(x-1.61,y-.18,z-.39,x-1.26,y+.18,z,"slate"),box(x+1.26,y-.18,z-.39,x+1.61,y+.18,z,"slate"),
            box(x-1.79,y-.24,z-.69,x+1.79,y+.24,z-.39,"mc_iron_block")]


def wardrobe(top,opened=False):
    out = [box(0,0,2,16,16,16,"pale_birch")]
    for i in range(2):
        x = .26+i*7.87
        front = .32 if opened else 1.03
        out.append(box(x,.2 if not top else 0,front,x+7.61,16 if not top else 15.74,2,"pale_birch"))
        if not top:
            a = 6.95+i*2.1
            out.append(box(a-.22,10.9,front-.49,a+.22,13.26,front,"coffee"))
    return out


def drawers(y,h,opened,x=0,w=16):
    out = [box(x,y,1,x+w,y+h,16,"pale_birch")]
    for i in range(2):
        b = y+.24+i*(h-.24)/2
        z = -2.1 if opened and i else .27
        out.append(box(x+.24,b,z,x+w-.24,b+(h-.24)/2-.24,1,"pale_birch"))
        out += pull(x+w/2,b+h/4,z)
    return out


def cubbies(top,opened=False):
    if not top: return drawers(0,8,opened)+shelves(8,False)
    return shelves(0,False)+shelves(8,True)


def shelves(y,cap):
    parts = [box(0,y,2,16,y+.86,16,"pale_birch"),box(0,y+.86,2,1,y+8,16,"pale_birch"),
             box(15,y+.86,2,16,y+8,16,"pale_birch"),box(1,y+.86,15,15,y+8,16,"honey")]
    if cap: parts.append(box(1,y+7.28,2,15,y+8,15,"pale_birch"))
    return parts+books(2.2,y+.86,3.7)


def desk(storage,opened=False):
    out = [box(0,14.45,0,16,16,16,"pale_birch"),box(9.51 if storage else .3,12.85,14.68,15.7,14.45,15.74,"honey")]
    if storage:
        out += drawers(.7,13.75,opened,.4,9.1)+[box(.8,0,2,9.1,.7,15,"honey")]
    for x in ((14.15,) if storage else (.5,)):
        for z in (1,13.12):
            out.append(box(x,0,z,x+1.35,14.45,z+1.39,"pale_birch"))
    return out


def school_chair():
    parts = [box(2,7.23,2,14,8.27,13,"slate"),box(2.15,12.27,12.87,13.85,15.82,13.84,"slate")]
    for x in (2.32,12.91):
        for z in (2.52,12.1):
            parts.append(box(x,.55,z,x+.77,7.23,z+.77,"mc_iron_block"))
            parts.append(box(x-.08,0,z-.08,x+.85,.55,z+.85,"iron"))
        parts += [box(x,8.27,12.1,x+.77,15.51,12.87,"mc_iron_block"),
                  box(x,3,3.29,x+.77,3.58,12.1,"slate")]
    parts.append(box(3.09,3,12.1,12.91,3.65,12.87,"slate"))
    return parts


def laptop(on):
    hinge = ("x",12,(8,.67,12.13))
    return [box(1.82,0,3.18,14.18,.67,12.67,panel("slate","up","laptop_keys")),
            box(1.82,.67,12.07,14.18,9.22,12.61,"iron",turn=hinge),
            box(2.31,1.47,11.98,13.69,8.74,12.07,panel("slate","north","notebook_ui") if on else "coal",
                turn=hinge,glow=9 if on else 0)]


def lamp(on):
    parts = octagon(8,0,8,2.57,.58,"cream")
    parts += [box(7.63,.58,7.68,8.37,9.86,8.32,"slate"),box(7.62,9.86,7.55,8.38,9.93,8.34,"cream")]
    parts += octagon(8,10.21,8,3.23,1.54,"chalk")
    parts.append(box(6.1,9.93,7.07,9.9,10.21,8.93,"butter" if on else "linen",glow=15 if on else 0))
    return parts


def alarm(bells):
    out = []
    for x in (6,9.51): out.append(box(x,0,7.64,x+.47,1.32,8.36,"iron"))
    for width,height in ((2.1,3.19),(2.72,2.7),(3.21,1.89)):
        out.append(box(8-width,4-height,6.7,8+width,4+height,9.3,"cobalt"))
    out.append(box(5.68,1.68,6.57,10.32,6.32,6.7,panel("cream","north","desk_dial")))
    if bells:
        for d in (-1,1):
            x = 8+d*2.34
            rot = ("z",-d*22.5,(x,6.4,8))
            out += [box(x-.16,6.15,7.85,x+.16,7.1,8.15,"iron",turn=rot),
                    box(x-1.17,7.1,7,x+1.17,8,9,"cobalt",turn=rot),
                    box(x-.23,8,7.79,x+.23,8.31,8.21,"gilt",turn=rot)]
        out.append(box(7.56,7.19,7.75,8.44,7.82,8.25,"bronze"))
    return out


def stack():
    out = []
    for i,mat in enumerate(("wine","coffee","pine","quilt")):
        x = 3.06+(i%2)*.69
        z = 4.41+(i%3)*.32
        y = i*1.32
        out += [box(x,y,z,x+9,y+.16,z+6.74,mat),box(x,y+1.16,z,x+9,y+1.32,z+6.74,mat),
                box(x,y+.16,z,x+.28,y+1.16,z+6.74,mat),box(x+.28,y+.16,z+.18,x+8.87,y+1.16,z+6.61,"linen")]
    return out


def guitar(top):
    if top:
        out = [box(7.25,0,7.4,8.75,7.3,8.64,"coffee"),box(6.96,7.3,7.3,8.85,10.58,8.61,"gilt")]
        for j in range(4):
            out.append(box(6.54,7.52+j*.77,7.56,6.96,7.86+j*.77,8.12,"mc_iron_block"))
        y0,y1 = 0,7.3
    else:
        out = list(stamp(["..y.....y..","..yy...yy..","..yyyyyyy..",".yyywwwwwy.",".yywwwwwwy.","..ywwwwwy..",
                          ".yyywwwwwy.","yyyywwwwwyy","yyyyyyyyyyy","yyyyyyyyyyy",".yyyyyyyyy.","..yyyyyyy.."],
                         12.4,12.8,7,.8,1.76,{"y":"butter","w":"chalk"}))
        out += [box(7.25,10.11,7.4,8.75,16,8.64,"coffee"),box(6.81,6.48,6.69,9.19,7.03,7,"iron"),
                box(6.96,8.41,6.72,9.04,8.92,7,"slate"),box(7.62,1.15,9,8.38,10,9.7,"iron"),
                box(5.26,2.78,6.73,10.74,3.2,9.7,"iron")]
        for d in (-1,1):
            x = 8+2.2*d
            out += [box(x-.23,3.2,6.5,x+.23,4.22,6.97,"iron"),
                    box(7.72,-1.5,8.98,8.28,4,9.65,"iron",turn=("z",d*45,(8,4,9.3)))]
        out.append(box(7.72,-.2,8.97,8.28,4,9.62,"iron",turn=("x",-22.5,(8,4,9.3))))
        for x,y in ((5.47,5.32),(6.1,4.5)):
            out.append(box(x,y,6.7,x+.39,y+.39,7,"bronze"))
        y0,y1 = 7.04,16
    for j in range(6):
        y = (j+.5)*1.1+(0 if top else 10.16)
        if y<y1: out.append(box(7.28,y,7.32,8.72,y+.12,7.4,"linen"))
    for x in (7.55,8,8.45):
        out.append(box(x-.035,y0,6.65 if not top else 7.17,x+.035,y1,6.71 if not top else 7.24,"linen"))
    return out


def engine():
    out = [box(.9,1.57,5,15.1,2.71,11,"walnut"),box(1.25,2.71,5.46,6.32,4.48,10.54,"oak"),
           box(1.13,7.03,4.97,6.43,7.58,11.03,"coffee"),box(6.32,2.71,5.85,14.54,5.54,10.15,"mahogany"),
           box(6.32,5.54,6.47,14.54,5.96,9.53,"oak"),box(12,5.96,7.19,13.56,7.46,8.81,"coffee"),
           box(11.75,7.46,6.95,13.81,7.96,9.05,"walnut"),box(8,5.96,7,10,6.81,9,"bronze"),
           box(14.54,3.71,7.35,14.91,5.01,8.65,"butter")]
    for x in (1.4,5.63):
        for z in (5.46,9.97):
            out.append(box(x,4.48,z,x+.57,7.03,z+.57,"oak"))
    for x in (3,6.37,10.05,13.35):
        for z in (4.63,10.23):
            out += [box(x-1.17,.31,z,x+1.17,2,z+1.14,"ebony"),box(x-.82,0,z+.02,x+.82,2.31,z+1.12,"ebony"),
                    box(x-.37,.81,z-.12,x+.37,1.51,z+1.26,"honey")]
    return out


def doll():
    out = octagon(8,0,8,2.83,.38,"slate")
    out += [box(6.42,2.12,7.03,9.58,3.36,8.97,"wine"),box(6.71,3.36,7.13,9.29,5,8.89,"pine"),
            box(7.34,3.36,6.93,8.66,4.89,7.13,"cream"),box(7.68,4.37,6.78,8.32,4.92,6.93,"rose"),
            box(6.08,5,6.56,9.92,8.5,9.62,"linen"),box(5.86,8.5,6.26,10.14,9.39,9.83,"jade"),
            box(6.07,7.89,6.29,9.93,8.5,6.55,"jade"),box(7.8,7.36,6.21,8.42,7.89,6.53,"jade")]
    for x in (6.95,9.05):
        out += [box(x-.36,.38,7.52,x+.36,2.12,8.39,"ebony"),box(x-.19,6.42,6.48,x+.19,7.26,6.56,"pine"),
                box(x-.22,6.06,6.45,x+.22,6.23,6.56,"rose")]
    for x in (5.44,9.93):
        out += [box(x,3.92,7.81,x+.63,8.67,9.26,"jade"),box(x,7.84,7.62,x+.64,8.21,7.81,"ruby")]
    for x in (6.14,9.31):
        out.append(box(x,3.38,7.23,x+.55,4.82,7.78,"cream"))
    return out


def plant():
    out = octagon(8,0,8,2.68,3.98,"clay")
    out += octagon(8,3.98,8,3.21,.89,"mahogany")
    out += octagon(8,4.87,8,2.83,.17,"coffee")
    for i,(dx,dz,y) in enumerate(((1,.16,10),(-.66,.58,9),(-.82,-.53,11),(.41,-.64,8),(.34,.85,12),(-.16,.13,15))):
        x,z = 8+dx*4.12,8+dz*4
        mat = "leaf" if i%2 else "pine"
        # Each stem ends directly beneath its leaf.
        # A branching midrib and separated blades give the leaf its cutouts from the front.
        for j in range(5):
            t = j/4
            a,b,c = 8+(x-8)*t,5+(y-5)*t,8+(z-8)*t
            out.append(box(a-.44,b-.14,c-.46,a+.44,b+(y-5)*(.08 if j==4 else .26),c+.46,mat))
        for j,w in enumerate((.93,1.98,2.27,1.86,.95)):
            a,b = x+dx*j*.41,y+.45-j*.84
            out.append(box(a-.39,b-.84,z-.16,a+.39,b+.16,z+.16,mat))
            for d in (-1,1):
                left,right = sorted((a+.34*d,a+w*d))
                out.append(box(left,b-.54,z-.28,right,b+.15,z+.21,"leaf" if j==1 else mat,
                               turn=("z",-22.5*d,(a,b,z))))
    return out


def display():
    parts = [box(0,0,3,16,.91,16,"pale_birch"),box(0,.91,3,1,16,16,"pale_birch"),
             box(15,.91,3,16,16,16,"pale_birch"),box(1,6,3,15,6.78,16,"pale_birch")]
    parts += books(2.12,6.78,6)
    for x in (3,6.34,10):
        parts += [box(x,.91,6.2,x+2.49,2.61,10.8,"ebony"),box(x+.1,2.61,8.38,x+2.39,3.53,10.8,"coffee")]
    for i in range(7):
        x = 2+i*1.97
        parts.append(box(x-.74,12.68,8.6,x+.74,14.35+(i%3)*.72,14,"pine" if i%2 else "leaf"))
    return parts


def quilt(head):
    parts = [box(0,3,0,16,4.3,16,"pale_birch"),box(.1,4.3,0,15.9,7.6,16,"cream")]
    for x in (.48,13.34):
        z = .52 if head else 13.3
        parts.append(box(x,0,z,x+2.18,3,z+2.18,"honey"))
    if head:
        parts += [box(.21,7.6,8.76,15.79,8.91,16,"quilt"),box(.29,8.91,8.76,15.71,9.13,10.6,"chalk"),
                  box(1.71,7.6,1.08,14.29,8.36,7.27,"linen"),box(2.11,8.36,1.41,13.89,9.28,6.96,"chalk")]
    else:
        parts += [box(.21,7.6,0,15.79,8.91,15.16,"quilt"),box(.21,7.6,15.16,15.79,8.8,16,"chalk")]
    for x in (0,15.79):
        parts.append(box(x,4.21,8.76 if head else 0,x+.21,8.95,16,"chalk"))
    return parts


def rug(i):
    # A continuous circular painting split across the four floor cells.
    out = []
    x0,z0 = i%2*16,i//2*16
    for z in range(16):
        span = round((16**2-(z+z0-15.5)**2)**.5)
        a,b = (16-span,16) if x0==0 else (0,span)
        e = box(a,0,z,b,.55,z+1,"linen")
        e["faces"]["up"] = {"texture":"#oat_rings","uv":[(x0+a)/2,(z0+z)/2,(x0+b)/2,(z0+z+1)/2]}
        # Retain the exposed riser at each step along the curved edge.
        if z0==0: del e["faces"]["south"]
        if z0!=0: del e["faces"]["north"]
        out.append(e)
    return out


def rail():
    parts = [box(0,14.77,7,16,16,9,"chalk"),box(0,.82,7.43,16,1.51,8.57,"cream")]
    for x in (1.55,5.55,9.55,13.55):
        parts.append(box(x,1.51,7.55,x+.9,14.77,8.45,"chalk"))
    return parts+[box(7.39,0,7.39,8.61,.82,8.61,"linen")]


def rafter():
    return [box(5.5,0,0,10.5,5.64,22.63,"ebony",turn=("x",-45,(8,0,0)))]


def timber():
    return [box(0,0,.17,16,16,15.83,"cream")]+[
            part for z in (0,15.83) for part in (box(0,0,z,1.62,16,z+.17,"honey"),
            box(1.62,0,z,16,1.62,z+.17,"honey"),box(1.62,1.62,z,16,16,z+.17,"cream"))]


def window():
    return frame(0,0,6,16,16,9,1.21,"ebony")+[
        box(7.61,1.21,6.64,8.39,14.79,8.36,"iron"),box(1.21,1.21,7.38,14.79,14.79,7.56,"mc_glass")]


def models():
    result = [(f"oatmeal_round_rug_{i}",rug(i),"linen") for i in range(4)]
    result += [
        ("birch_wardrobe_0",wardrobe(False),"pale_birch"),("birch_wardrobe_0_open",wardrobe(False,True),"pale_birch"),
        ("birch_wardrobe_1",wardrobe(True),"pale_birch"),
        ("lemon_guitar_0",guitar(False),"butter"),("lemon_guitar_1",guitar(True),"coffee"),
        ("wooden_toy_engine",engine(),"oak"),("mint_shelf_doll",doll(),"jade"),("potted_split_leaf",plant(),"clay"),
        ("birch_display_shelf",display(),"pale_birch"),("birch_writing_desk",desk(True),"pale_birch"),
        ("birch_writing_desk_open",desk(True,True),"pale_birch"),("birch_desk_extension",desk(False),"pale_birch"),
        ("steel_school_chair",school_chair(),"slate"),("open_laptop",laptop(False),"slate"),
        ("open_laptop_lit",laptop(True),"slate"),("white_study_lamp",lamp(False),"cream"),
        ("white_study_lamp_lit",lamp(True),"cream"),("blue_desk_clock",alarm(False),"cobalt"),
        ("hardback_stack",stack(),"wine"),("birch_drawer_bookcase_0",cubbies(False),"pale_birch"),
        ("birch_drawer_bookcase_0_open",cubbies(False,True),"pale_birch"),
        ("birch_drawer_bookcase_1",cubbies(True),"pale_birch"),
        ("teal_quilt_bed_head",quilt(True),"quilt"),("teal_quilt_bed_foot",quilt(False),"quilt"),
        ("white_loft_rail",rail(),"cream"),("sloping_oak_rafter",rafter(),"ebony"),
        ("honey_timber_plaster",timber(),"honey"),("attic_casement",window(),"iron")]
    return {name:model(parts,mat) for name,parts,mat in result}
