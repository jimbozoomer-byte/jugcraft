"""The enamel refrigerator corner, stained glass and small kitchen props in view 5."""
from home_art import box, color, model, noise, octagon, paint, palette, panel
from home_entry import frame

CATALOG = {
    "red_enamel_fridge": ("Red Enamel Refrigerator","chest iron_door iron_ingot red_dye snowball","pickaxe",1,"storage2"),
    "glazed_counter_cabinet": ("Glass-Front Counter Cabinet","chest spruce_slab glass_pane iron_nugget","axe",1,"cabinet"),
    "slotted_dish_rack": ("Slotted Dish Rack","birch_slab stick brick white_dye","axe",1,"facing"),
    "plaid_counter_cloth": ("Brown Plaid Counter Cloth","brown_wool white_carpet string","",2,"facing"),
    "open_wicker_hamper": ("Open Wicker Hamper","wheat wheat barrel stick","axe",1,"facing"),
    "slatted_carrot_crate": ("Slatted Carrot Crate","oak_slab stick carrot carrot carrot","axe",1,"facing"),
    "arched_stained_glass": ("Carved Stained-Glass Window","glass_pane red_dye blue_dye green_dye dark_oak_planks","axe",1,"tower2"),
    "brass_lever_door": ("Brass Lever Panel Door","dark_oak_door jugcraft:brass_ingot dark_oak_slab","axe",1,"door"),
    "floating_oak_shelf": ("Floating Oak Shelf","oak_slab stick honeycomb","axe",2,"facing"),
}


def paintings():
    def enamel(x,y):
        return color(("932531","ac2c35","bc3139","c23a40","d3474a")[
            0 if x in (0,15) or y in (0,15) else 4 if x==2 or y==1 else 1 if x==14 else 2+(noise(x//4,y//5)>75)])
    def plaid(x,y):
        a,b = x%16,y%16
        if a in (1,14) or b in (1,14):
            return color("b98552" if a in (1,14) and b in (1,14) else "e5be82")
        return color(("733924","b57d51","fff1d1")[int(4<=a<=10)+int(4<=b<=10)])
    return {"enamel":paint(16,enamel),"brown_plaid":paint(32,plaid),
            "carrot":paint(16,lambda x,y:color(("c6561c","ec7422","ff922b","ef7821")[(x//3+y//2)%4])),
            "blue_glass":paint(16,lambda x,y:color(("286099","368cb2","3c9ac1")[noise(x//3,y//4)%3])),
            "green_glass":paint(16,lambda x,y:color(("477340","649849","87ab49")[noise(x//3,y//4)%3]))}


def handle(y,z):
    return [box(3.04,y,z-.73,3.54,y+.57,z,"slate"),box(10.08,y,z-.73,10.58,y+.57,z,"slate"),
            box(2.78,y-.07,z-1.01,10.84,y+.64,z-.56,"silver")]


def fridge(upper,opened=False):
    out = [box(.35,0,2.3,15.65,16,15.74,"ruby")]
    if upper:
        out += [box(.58,0,1.24,15.42,.26,2.3,"iron"),box(.43,.26,1.08,15.57,6.63,2.3,"enamel"),
                box(.58,6.63,1.24,15.42,7.06,2.3,"iron"),
                box(.43,7.06,1.08,15.57,15.61,2.3,panel("ruby","north","enamel")),
                box(.94,15.61,1.52,15.06,16,2.3,"rose")]
        out += handle(8.57,1.08)
    else:
        out += [box(.7,0,1.43,15.3,.82,2.3,"iron"),box(.43,.82,1.08,15.57,5.13,2.3,"enamel"),
                box(.58,5.13,1.24,15.42,5.54,2.3,"iron")]
        if opened:
            out += [box(1.13,5.54,2.14,14.87,16,2.3,"linen"),
                    box(13.96,5.54,-11.77,15.57,16,2.14,"ruby"),
                    box(13.67,5.94,-11.18,13.96,15.8,1.77,"cream"),
                    box(15.57,13.47,-10.42,15.96,14.11,-3.24,"silver")]
            for y in (8.53,12.71):
                out.append(box(1.19,y,1.1,13.96,y+.37,2.14,"chalk"))
        else:
            out += [box(.43,5.54,1.08,15.57,16,2.3,"enamel")]+handle(13.47,1.08)
    return out


def counter(opened):
    out = [box(.67,0,2.04,15.33,13.44,15,"walnut"),box(.35,13.44,1.65,15.65,14.27,15.37,"oak"),
           box(1.37,.87,1.9,14.63,12.7,2.04,"ebony")]
    for x in (.39,15.33):
        out += [box(x,1.24,3.16,x+.28,12.44,13.87,"mahogany"),
                box(x-.04,6.56,3.16,x+.32,7.33,13.87,"walnut")]
    for y in (4.4,8.45):
        out.append(box(1.37,y,1.54,14.63,y+.52,1.9,"oak"))
    if opened:
        out += [box(.64,.89,-10.74,1.37,12.66,1.91,"mahogany")]
    else:
        out += frame(1,.6,.97,15,13,1.54,.91,"mahogany")
        for x,y in ((4,2.11),(8.82,6.33),(5.42,9.42)):
            out.append(box(x,y,1.23,x+.29,y+2.02,1.37,"cream",turn=("z",-45,(x,y,1.3))))
        out.append(box(13.97,6,.58,14.55,7.54,.97,"silver"))
    out += [box(.55,14.27,1.9,15.45,15.51,15.22,"mahogany"),
            box(.35,15.51,1.65,15.65,16,15.37,"oak")]
    return out


def rack():
    out = [box(.88,0,3.6,15.12,1.11,12.4,"honey")]
    for i in range(5):
        x = 1.09+i*3.32
        for z in (4.18,10.96):
            out.append(box(x,1.11,z,x+.54,5.73,z+.84,"oak"))
        if i<4:
            a = x+1.43
            out += [box(a,1.11,5.27,a+.83,8.89,10.73,"cream"),
                    box(a,2.47,4.14,a+.83,7.53,5.27,"chalk"),
                    box(a,2.47,10.73,a+.83,7.53,11.86,"chalk"),
                    box(a,8.89,6.39,a+.83,9.39,9.61,"chalk")]
    return out


def cloth():
    # One low tile sits on the counter. Only the hem projects over its front.
    out = [box(0,0,0,16,.25,16,"brown_plaid"),box(0,-4,-.24,16,.25,0,"brown_plaid")]
    for x in range(16):
        out.append(box(x+.18,-4.44,-.2,x+.76,-4,0,"cream"))
    return out


def hamper():
    out = octagon(8,0,8,5.31,.76,"coffee")
    for x in (2.63,12.54):
        out.append(box(x,.76,3.44,x+.83,9.72,12.56,"willow"))
    for z in (2.72,12.56):
        out.append(box(3.46,.76,z,12.54,9.72,z+.72,"willow"))
    for y in (1.2,9.32):
        for z in (2.44,12.63):
            out.append(box(2.38,y,z,13.62,y+.54,z+.93,"willow_dark"))
        for x in (2.38,12.69):
            out.append(box(x,y,3.37,x+.93,y+.54,12.63,"willow_dark"))
    for x in (4,10.88):
        out.append(box(x,9.86,12.35,x+1.12,10.52,13.49,"bronze"))
    # The lid tips back on two visible hinges. Keep its top inside the cell.
    out += [box(2.65,10.02,12.39,13.35,15.82,13.23,"braid",turn=("x",22.5,(8,10.02,12.8))),
            box(7.14,10.91,12.17,8.86,11.49,12.39,"coffee",turn=("x",22.5,(8,10.02,12.8)))]
    return out


def crate():
    out = [box(1.16,0,2.11,14.84,.78,13.89,"coffee")]
    for x in (1.26,13.86):
        for z in (2.27,12.85):
            out.append(box(x,.78,z,x+.88,6.52,z+.88,"coffee"))
    for y in (.78,4.01):
        for z in (1.77,13.73):
            out.append(box(.8,y,z,15.2,y+2.18,z+.5,"oak"))
        for x in (.8,14.74):
            out.append(box(x,y,2.27,x+.46,y+2.18,13.73,"oak"))
    for i,(x,z,y,angle) in enumerate(((4,8,.78,12),(7.32,8,.78,-15),(10.96,8,.78,15),
                                      (5.21,7.47,3.15,-22.5),(9.16,8.12,3.15,16),(7.63,7.8,5.52,-37))):
        rot = ("y",angle,(x,y,z))
        out += [box(x-1.14,y,z-1.8,x+1.14,y+2.37,z+2.47,"carrot",turn=rot),
                box(x-.72,y+.37,z-3.43,x+.72,y+2.03,z-1.8,"carrot",turn=rot),
                box(x-.31,y+.75,z-4.52,x+.31,y+1.51,z-3.43,"carrot",turn=rot)]
        for dx in (-.75,.28):
            out.append(box(x+dx,y+.97,z+2.47,x+dx+.49,y+2.83,z+4.05,"leaf" if i%2 else "pine",turn=rot))
    return out


def stained(top):
    out = []
    for x in (.32,12.91):
        out += [box(x,0,9.6,x+2.77,16,16,"mahogany")]
        for i in range(4):
            out += frame(x+.17,i*4+.26,9.24,x+2.6,i*4+3.74,9.6,.31,"oak")
    if top:
        out += [box(0,10,8.8,16,12.23,16,"mahogany"),box(0,12.23,8.33,16,12.97,16,"oak"),
                box(2,12.97,8.88,14,14.22,16,"mahogany"),box(4,14.22,8.88,12,15.22,16,"mahogany"),
                box(6,15.22,8.88,10,16,16,"mahogany")]
    else:
        out += [box(0,0,7.37,16,1.32,16,"oak"),box(3.09,1.32,10,12.91,3,16,"mahogany")]
    # Tall jewel lights. The dark leading continues across the join at mid-height.
    rows = (["....rr....","..bbrrbb..",".bggyyggb.","bbgrrrrgbb","gggbbbbggg",
             "rrbyyyybrr","rrbggggbrr","bbyrrrrybb","bbyrrrrybb","gggbbbbggg"]
            if top else ["gggbbbbggg","bbbyyyybbb","brryggyrrb","grryggyrrg","ggbrrrrbgg","ggbrrrrbgg",
                         "yygbbbbgyy","yygbbbbgyy","bbrgyygrbb","bbrgyygrbb","rrbggggbrr","rrbggggbrr","bbbyyyybbb"])
    colors = {"r":"ruby","g":"green_glass","y":"butter","b":"blue_glass"}
    for j,row in enumerate(rows):
        y = (10 if top else 16)-j-1
        out.append(box(3.09,y,12.16,12.91,y+1,13.84,"iron"))
        for i,c in enumerate(row):
            if c=="." or (i and row[i-1]==c): continue
            k = i+1
            while k<len(row) and row[k]==c: k+=1
            a,b = 3.55+i*.89,3.55+k*.89-.15
            for z in (12.01,13.84):
                out.append(box(a,y+.07,z,b,y+.95,z+.15,colors[c],glow=5))
    return out


def models():
    return {name:model(parts,mat) for name,parts,mat in (
        ("red_enamel_fridge_0",fridge(False),"ruby"),("red_enamel_fridge_0_open",fridge(False,True),"ruby"),
        ("red_enamel_fridge_1",fridge(True),"ruby"),("glazed_counter_cabinet",counter(False),"walnut"),
        ("glazed_counter_cabinet_open",counter(True),"walnut"),("slotted_dish_rack",rack(),"honey"),
        ("plaid_counter_cloth",cloth(),"brown_plaid"),("open_wicker_hamper",hamper(),"willow"),
        ("slatted_carrot_crate",crate(),"oak"),("arched_stained_glass_0",stained(False),"mahogany"),
        ("arched_stained_glass_1",stained(True),"mahogany"),
        ("floating_oak_shelf",[box(0,14,5,16,16,16,"oak")],"oak"))}
