"""Computer nook under the stairs. Line up the two monitor stations to span two desk tops."""
from home_art import box, color, model, noise, octagon, paint, panel
from home_hall import books
from home_loft import alarm, pull

CATALOG = {
    "oak_computer_desk": ("Oak Computer Desk","oak_planks oak_slab stick stick iron_nugget","axe",1,"facing"),
    "desktop_keyboard_station": ("Desktop Screen with Keyboard","glass_pane iron_ingot redstone paper light_gray_carpet blue_dye","pickaxe",1,"fire"),
    "desktop_mouse_station": ("Second Screen with Mouse","glass_pane iron_ingot redstone stone_button light_gray_carpet purple_dye","pickaxe",1,"fire"),
    "monitor_input_mat": ("Keyboard and Mouse Mat","light_gray_carpet iron_nugget stone_button purple_dye","pickaxe",1,"facing"),
    "padded_recliner": ("Charcoal Reclining Chair","gray_wool black_wool iron_bars leather","axe",1,"facing"),
    "twin_bell_clock": ("Blue Twin-Bell Alarm Clock","jugcraft:blue_desk_clock iron_nugget gold_nugget","pickaxe",1,"facing"),
    "slatted_book_cubby": ("Overhead Slatted Book Cubby","bookshelf oak_trapdoor oak_slab","axe",1,"facing"),
    "oak_file_drawers": ("Tall Oak Filing Cabinet","chest oak_planks oak_planks iron_nugget paper","axe",1,"storage2"),
    "cream_office_drawers": ("Cream Office Drawers","chest birch_planks white_dye iron_nugget paper","axe",1,"cabinet"),
    "ebony_file_drawers": ("Tall Dark Filing Cabinet","chest dark_oak_planks black_dye iron_nugget paper","axe",1,"storage2"),
    "desk_globe": ("Desk Globe","compass blue_dye green_dye stick iron_nugget","pickaxe",1,"facing"),
    "office_sprout": ("Small Office Plant","flower_pot grass_block birch_leaves","axe",1,"facing"),
    "walnut_coat_tree": ("Walnut Coat Tree","dark_oak_fence stick stick stick iron_nugget","axe",1,"tower2"),
    "pink_skateboard": ("Pink Skateboard","oak_slab pink_dye stone_button stone_button iron_nugget","axe",1,"facing"),
    "grille_amplifier": ("Grille-Front Amplifier","note_block black_wool iron_bars","axe",1,"facing"),
    "striped_floor_case": ("Striped Floor Case","chest gray_carpet white_carpet iron_nugget","axe",1,"cabinet"),
    "colorful_floor_books": ("Colorful Floor Books","book book book red_dye purple_dye","",1,"facing"),
    "moss_stripe_runner": ("Moss Striped Runner","green_carpet black_carpet green_dye","",3,"facing"),
    "botanical_wall_scroll": ("Hanging Botanical Scroll","paper stick stick poppy vine","axe",1,"facing"),
    "open_oak_treads": ("Open Oak Stair Treads","oak_slab oak_slab stripped_oak_log","axe",2,"facing"),
}


def paintings():
    def screen(x,y):
        if x>=25: return color("40356f" if y>14 or x%3 or y%4 else "e5c65a")
        if y<3 or y>29: return color("3788b0")
        if 6<y<12 and x%4 in (1,2): return color(("ca5342","eabb49","4887bc","63a04e","8c4aa2","bd4644")[min(x//4,5)])
        if 4<x<20 and y in (18,19,23): return color("918a84")
        return color("f0e6cf")
    def dark(x,y):
        if y<3 or y>28: return color("586157")
        if 6<x<25 and y in (8,10,13,18,20): return color("77b3ad" if y<12 else "c9b98e")
        return color("13191f")
    def grille(x,y):
        return color(("231e1c","33302c","44372e","2c2423")[(x+2*(y%2))%4])
    def scroll(x,y):
        if y<3 or y>=29 or x<3 or x>=29: return color("ddc9a2")
        if 14<=x<=16: return color("637646")
        for j in range(5):
            d = 1 if j%2 else -1
            a,b = (x-15)*d,y-(9+j*4)
            if (a-6)**2+(b+2)**2<9 and j%2==0: return color("c25536" if a!=6 else "ffc765")
            if 0<a<10 and abs(b+a*.52)<2: return color("698242" if b<0 else "3d6039")
        return color("232f26")
    return {"office_ui":paint(32,screen),"terminal_ui":paint(32,dark),"amplifier_mesh":paint(32,grille),
            "botanical_print":paint(32,scroll),"orchid":paint(16,lambda x,y:color(("624291","7d5399","725089")[noise(x,y)%3])),
            "skate_pink":paint(16,lambda x,y:color(("dd799c","e28ca9","e592b6")[noise(x,y)%3])),
            "moss_runner":paint(16,lambda x,y:color("20281d" if x in (2,13) else ("525e34","5e683a","556436")[noise(x,y)%3]))}


def desk():
    out = [box(0,14.4,0,16,16,16,"oak"),box(0,12.7,14.3,16,14.4,15.8,"mahogany")]
    for x in (.84,13.86):
        for z in (.84,12.7): out.append(box(x,0,z,x+1.3,14.4,z+1.3,"oak"))
    return out


def inputs(kind):
    # Mat edges meet at the seam. A separate compact version fits a single work surface.
    a,b = (0,15.43) if kind=="keys" else ((.57,16) if kind=="mouse" else (.57,15.43))
    out = [box(a,0,1,b,.14,8.8,"orchid"),box(a,.14,1.19,b,.19,8.61,"linen")]
    if kind!="mouse":
        x = 1.11 if kind=="keys" else 4.43
        out += [box(x,.19,2.54,14.54,.68,7.24,"cream")]
        w = (14.54-x-.54)/14
        for j in range(4):
            for i in range(14):
                if j==0 and 3<i<10: continue
                c = "rose" if i==13 and j==3 else "jade" if i<2 and j==3 else "chalk"
                xx=x+.27+i*w
                out.append(box(xx,.68,2.91+j,xx+w-.1,1,3.71+j,c))
        out.append(box(x+.27+4*w,.68,2.91,x+.27+10*w-.1,1,3.71,"chalk"))
    if kind!="keys":
        x = 10.3 if kind=="mouse" else 2.33
        out += [box(x-1,.19,3.03,x+1,.71,6.35,"cream"),box(x-.82,.71,3.37,x+.82,1.15,6.18,"chalk"),
                box(x-.16,1.15,5.27,x+.16,1.35,5.92,"rose")]
    return out


def station(second,on):
    out = inputs("mouse" if second else "keys")
    out += [box(5.11,0,9.52,10.89,.42,14.11,"linen"),box(7.33,.42,11.71,8.67,3.6,12.7,"cream"),
            box(.24,3.6,11.06,15.76,13.8,12.74,"cream"),box(.81,4.72,10.94,15.19,13.22,11.06,
            panel("iron","north","terminal_ui" if second else "office_ui") if on else "coal",glow=10 if on else 0),
            box(1.06,4.03,10.91,1.57,4.3,11.06,"leaf" if on else "ruby")]
    for x in (4,6,8,10):
        out.append(box(x,7.28,12.74,x+.76,11.8,12.86,"linen"))
    return out


def chair():
    out = [box(2,5,2,14,7.3,12.6,"iron"),box(2.35,7.3,2.31,13.65,7.86,12.1,"slate")]
    tilt = ("x",20,(8,5.4,11.9))
    out.append(box(2.52,5.6,12.03,13.48,18.24,13.21,"iron",turn=tilt))
    for y,h in ((7.1,3.4),(10.67,4.37),(15.21,3.14)):
        out.append(box(2.81,y,10.36,13.19,y+h,12.03,"slate",turn=tilt))
    for x in (1.1,13.99):
        out += [box(x,0,1.92,x+.91,.79,14.2,"iron"),box(x,.79,2.62,x+.91,9.52,3.6,"iron"),
                box(x,.79,11.2,x+.91,9.52,12.18,"iron"),box(x-.25,9.52,2.11,x+1.16,10.31,12.51,"ebony")]
    return out


def cubby():
    out = [box(0,.74,6,16,1.71,16,"oak"),box(0,1.71,15.23,16,10.21,16,"mahogany"),
           box(0,10.21,6,16,11.11,16,"oak")]
    for x in (0,15.14): out.append(box(x,1.71,6,x+.86,10.21,15.23,"oak"))
    for i in range(10): out.append(box(.17+i*1.6,0,6.16,1.47+i*1.6,.74,15.91,"honey"))
    return out+books(2.4,1.71,6.47)


def files(material,opened=False):
    trim = {"oak":"mahogany","coal":"iron","cream":"linen"}[material]
    out = [box(0,0,1,16,16,16,trim)]
    for i in range(2):
        y = i*8
        z = -2 if opened and i else .22
        out += [box(.25,y+.26,z,15.75,y+7.74,1,material),box(5.71,y+4.66,z-.16,10.29,y+6.86,z,"bronze"),
                box(6.01,y+4.97,z-.2,9.99,y+6.53,z-.16,"linen"),box(6.72,y+5.63,z-.24,9.17,y+5.84,z-.2,"coffee")]
        out += pull(8,y+2.73,z)
    return out


def globe():
    out = octagon(8,0,8,2.84,.53,"iron")+[box(7.71,.53,7.71,8.29,2.34,8.29,"bronze")]
    continents = ["...wggg...","..wwgggg..",".gwwwgggw.","ggwwwwggww","gggwwwwwgg","wgggwwwwgg","wwggwwwggw",".wwgwwwww.","..wwgwww..","...wwww..."]
    for j,row in enumerate(continents):
        for i,v in enumerate(row):
            if v==".": continue
            depth = (max(1,25-(i-4.5)**2-(j-4.5)**2))**.5*.82
            x,y = 12.1-(i+1)*.82,2.34+(9-j)*.82
            mat = ("leaf" if i%2 else "pine") if v=="g" else "cobalt"
            out.append(box(x,y,8-depth,x+.82,y+.82,8+depth,mat))
    return out


def sprout():
    out = octagon(8,0,8,2.24,3.29,"linen")+octagon(8,3.29,8,2.49,.78,"cream")+octagon(8,4.07,8,2.13,.09,"coffee")
    for d,h in ((-1,5.4),(1,7.1),(0,8.3)):
        turn = ("z",d*30,(8,4.16,8))
        out += [box(7.82,4.11,7.79,8.18,4.16+h,8.21,"pine",turn=turn),
                box(7.34,5.46,7.55,8.66,3.73+h,8.34,"leaf" if d==1 else "pine",turn=turn)]
    return out


def coat(top):
    if not top:
        return [box(7.43,1.22,7.43,8.57,16,8.57,"walnut"),
                box(3.4,0,7.39,12.6,1.22,8.61,"coffee"),box(7.39,.03,3.4,8.61,1.19,12.6,"coffee")]
    out = [box(7.43,0,7.43,8.57,12.41,8.57,"walnut")]+octagon(8,12.41,8,.86,1.24,"oak")
    for y in (3.3,8.81):
        for d in (-1,1):
            out += [box(7.7,y,7.72,8.3,y+5,8.28,"walnut",turn=("z",d*45,(8,y,8))),
                    box(7.72,y,7.7,8.28,y+4.2,8.3,"walnut",turn=("x",d*45,(8,y,8)))]
    return out


def board():
    tilt = ("x",13,(8,.6,6.4))
    out = [box(5.16,.42,6.41,10.84,14.75,6.93,"skate_pink",turn=tilt)]
    for y in (0,14.75):
        out.append(box(5.78,y,6.41,10.22,y+.42,6.93,"skate_pink",turn=tilt))
    for y in (2.36,12.8):
        out.append(box(5.52,y,5.69,10.48,y+.41,6.41,"slate",turn=tilt))
        for x in (5.46,9.33):
            out.append(box(x,y-.49,4.94,x+1.21,y+.97,5.69,"coal",turn=tilt))
    return out


def amp():
    out = [box(1,0,2,15,13.52,14,"iron"),box(1.79,.79,1.84,14.21,11.1,2,panel("coal","north","amplifier_mesh")),
           box(1.79,11.31,1.88,14.21,12.88,2,"ebony")]
    for i in range(5):
        x = 3+i*2.12
        out.append(box(x,11.72,1.49,x+.72,12.46,1.88,"gilt" if i else "ruby"))
    return out


def case(opened):
    z = 1.93 if not opened else 4.31
    out = [box(.71,0,1.93,15.29,6.26,14.07,"iron"),
           box(.71,6.26,z,15.29,7.21,z+12.14,"linen"),box(6,.89,1.62,10,2,1.93,"bronze")]
    for x in (2.04,6.94,11.84):
        out.append(box(x,7.21,z,x+2.12,7.31,z+12.14,"iron"))
        out.append(box(x,6.26,z-.06,x+2.12,7.21,z,"iron"))
    return out


def floor_books():
    out = []
    for i,(x,z,mat) in enumerate(((2,3,"clay"),(2.92,3.78,"orchid"),(2.34,2.76,"ruby"),(2.72,3.48,"leaf"))):
        y=i*1.83
        out += [box(x,y,z,x+10,y+.19,z+8,mat),box(x,y+1.64,z,x+10,y+1.83,z+8,mat),
                box(x,y+.19,z,x+10,y+1.64,z+.35,mat),box(x+.15,y+.19,z+.35,x+9.85,y+1.64,z+7.84,"linen")]
    return out


def scroll():
    return [box(3.57,.9,15.47,12.43,15.1,15.76,panel("linen","north","botanical_print")),
            box(2.93,.33,15.17,13.07,.9,16,"coffee"),box(2.93,15.1,15.17,13.07,15.67,16,"coffee")]


def stairs():
    return [box(0,6.07,0,16,8,8,"honey"),box(0,14.07,8,16,16,16,"honey"),
            box(0,0,0,1.36,6.07,8,"oak"),box(0,0,8,1.36,14.07,16,"oak")]


def models():
    entries = [("oak_computer_desk",desk(),"oak"),("monitor_input_mat",inputs("both"),"linen"),
               ("padded_recliner",chair(),"slate"),("twin_bell_clock",alarm(True),"cobalt"),
               ("slatted_book_cubby",cubby(),"oak"),("desk_globe",globe(),"cobalt"),
               ("office_sprout",sprout(),"leaf"),("walnut_coat_tree_0",coat(False),"walnut"),
               ("walnut_coat_tree_1",coat(True),"walnut"),("pink_skateboard",board(),"skate_pink"),
               ("grille_amplifier",amp(),"iron"),("colorful_floor_books",floor_books(),"ruby"),
               ("moss_stripe_runner",[box(0,0,0,16,.55,16,"moss_runner")],"moss_runner"),
               ("botanical_wall_scroll",scroll(),"linen"),("open_oak_treads",stairs(),"honey")]
    for variant in (False,True):
        suffix = "_lit" if variant else ""
        entries += [("desktop_keyboard_station"+suffix,station(False,variant),"cream"),
                    ("desktop_mouse_station"+suffix,station(True,variant),"cream")]
        suffix = "_open" if variant else ""
        entries += [("cream_office_drawers"+suffix,files("cream",variant),"cream"),
                    ("striped_floor_case"+suffix,case(variant),"iron")]
        for name,mat in (("oak_file_drawers","oak"),("ebony_file_drawers","coal")):
            entries.append((name+"_0"+suffix,files(mat,variant),mat))
            if not variant: entries.append((name+"_1",files(mat),mat))
    return {name:model(parts,mat) for name,parts,mat in entries}
