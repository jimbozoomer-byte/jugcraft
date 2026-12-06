"""Frostward bakehouse and hot springs. Front faces north. Dimensions in model pixels."""
from home_art import box, model, noise, paint, palette, panel
from blush_art import bar as b, disk, cut

W,H,D,B,G,P,C,S,J,R,L,T = "walnut honey ebony bronze gilt cream chalk slate jade ruby college_lapis linen".split()
DESIGNS = [
    ("pantry","Oak Pantry Cupboard","chest spruce_planks barrel iron_nugget","axe","cabinet"),
    ("butcher_table","End Grain Worktop","stripped_oak_log dark_oak_slab spruce_fence","axe","facing"),
    ("plate_rack","Blue Willow Plate Rack","stick spruce_slab clay_ball blue_dye","axe","facing"),
    ("baking_board","Floured Pastry Board","wheat stick oak_slab bowl","axe","facing"),
    ("pepper_mill","Crank Spice Mill","iron_nugget copper_ingot dark_oak_slab bowl","axe","facing"),
    ("pan_stand","Nested Copper Pans","copper_ingot copper_ingot stick spruce_slab","pickaxe","facing"),
    ("preserves","Pantry Preserves","glass_bottle sweet_berries apple white_carpet","axe","facing"),
    ("flour_bin","Enamel Flour Tin","wheat iron_ingot red_dye oak_button","pickaxe","facing"),
    ("herb_rail","Drying Herb Stand","fern dandelion stick spruce_slab string","axe","facing"),
    ("stockpot","Covered Copper Stockpot","copper_ingot copper_ingot iron_nugget bowl","pickaxe","facing"),
    ("bread_basket","Harvest Bread Basket","bread wheat bamboo spruce_slab","axe","facing"),
    ("hearth_light","Copper Hearth Lantern","lantern copper_ingot orange_stained_glass","pickaxe","fire"),
    ("towel_locker","Cedar Linen Locker","chest spruce_planks white_wool cyan_dye","axe","cabinet"),
    ("bath_stool","Slatted Bath Stool","spruce_slab spruce_fence bamboo","axe","facing"),
    ("towels","Rolled Bath Towels","white_carpet white_carpet cyan_dye string","axe","facing"),
    ("towel_horse","Standing Towel Rail","stick spruce_fence white_carpet cyan_dye","axe","facing"),
    ("bath_pail","Cedar Pail and Dipper","spruce_slab iron_nugget bowl stick","axe","facing"),
    ("soap_dish","Rose Soap Dish","pink_dye rose_bush clay_ball","axe","facing"),
    ("dressing_glass","Brass Dressing Mirror","glass_pane iron_ingot gold_nugget spruce_slab","axe","facing"),
    ("scent_tray","Perfume Tray","glass_bottle purple_dye lily_of_the_valley gold_nugget","axe","facing"),
    ("reed_screen","Woven Privacy Panel","bamboo bamboo string spruce_fence","axe","facing"),
    ("spa_lamp","Sea Glass Bath Lamp","lantern cyan_stained_glass copper_ingot","pickaxe","fire"),
    ("foot_basin","Painted Foot Basin","clay_ball clay_ball cyan_dye bowl","pickaxe","facing"),
    ("bath_salts","Lavender Bath Salts","amethyst_shard glass_bottle lilac bowl","axe","facing"),
]


def paintings():
    def grain(x,y):
        u,v=x%4,y%4
        k=(x//4+2*(y//4))%3
        if k==1:u,v=v,u
        return palette(H)[(min(3,(u+int(v==2))%4)+k)//2]
    def weave(x,y):
        if y in (1,14):return palette(B)[1]
        if y in (2,13):return palette(J)[1]
        return palette("reed")[1+((x//2+y)%2)+(x+y//2)%2]
    def willow(x,y):
        if min(x,y,15-x,15-y)==1:return (65,77,130)
        if y==12 or 6<=y<=11 and x in (7,8) or (x-7)**2+(y-5)**2<8 or (x-10)**2+(y-7)**2<6:
            return ((48,67,115),(65,77,130))[(x+y)%2]
        return palette(C)[1]
    def reflection(x,y):
        if x+y in (6,7,10,19,20):return palette(C)[1]
        return ((156,189,196),(174,206,209),(198,220,222))[(x+y)//11]
    def towel(x,y):
        if y in (11,14) or y==12 and x%4<2:return palette(J)[1]
        return palette(P)[int(x%5!=0)+int(noise(x,y)>125)]
    return {"college_"+k:paint(16,fn) for k,fn in (
        ("end_grain",grain),("reed",weave),("willow",willow),("silver",reflection),("towelling",towel))}


def cabinet(linen,opened):
    wood="oak" if linen else W
    p=[b(8,0,8,14,1,13,D),b(8,1,8,15,1,14,wood),b(8,15,8,16,1,16,wood),
       b(8,2,14.5,13,13,1,D),b(8,9,8.5,13,.65,11,H)]
    for x in (1,15):p.append(b(x,2,8,1,13,14,wood))
    # Two sliding doors. Open state exposes the right shelves without swinging into the aisle.
    for i,x in enumerate((4.75,4.75 if opened else 11.25)):
        z=1.55+i*1.04
        p.extend([b(x,2,z,6.5,13,.94,wood),b(x,3,z-.5,5,10,.09,J if linen else "mahogany"),
                  b(x+(2 if i==0 else -2),7,z-.64,.5,2,.24,G)])
        for y in (4,12):p.append(b(x,y,z-.57,4,.35,.06,wood))
    if opened:
        for y in (2,9.65):
            if linen:
                for j,k in enumerate((J,P,T)):
                    p.append(b(11,y+j*1.23,7,5.5,1.2,6,k))
            else:
                for x,k in ((9.5,R),(12.5,H)):
                    p+=disk(x,y,6,1.22,2.7,k)+disk(x,y+2.7,6,1.29,.55,P)
    return p


def bench(stool):
    h=7 if stool else 14
    p=[b(x,0,z,1.8,h,1.8,W) for x in (2,14) for z in (3,13)]
    for x in (2,14):p.append(b(x,3,8,1,1,9,H))
    p.append(b(8,3,8,11,1,1,H))
    if stool:
        for x in (2,14):p.append(b(x,6.2,8,1.9,.8,13,W))
        return p+[b(8,7,2.6+i*2.7,15,1,2.42,H) for i in range(5)]
    p.extend([b(8,11,8,13,3,12,W),b(8,14,8,16,2,16,panel(H,"up","college_end_grain")),
              b(8,11.4,1.92,9,2,.22,"oak"),b(8,12,1.5,2,.5,.72,G)])
    return p


def plates():
    p=[b(8,0,z,14,1.5,1.6,W) for z in (4,12)]
    for x in (1.6,14.4):p.append(b(x,.35,8,1,1,7,H))
    for x in (3,6.3,9.6,12.9):
        p.extend([b(x,1,8,.72,9,8,P),b(x,2,8,.74,7,10,L),
                  b(x,2.1,8,.82,6.8,8,{"*":C,"east":"college_willow!","west":"college_willow!"}),
                  b(x-.9,1.5,4,.45,2,.45,H),b(x+.9,1.5,12,.45,2,.45,H)])
    return p


def pastry():
    p=[b(8,0,8,15,.7,11,H),b(8,.7,10,9,2,2,W),b(8,1.38,10,14,.66,.66,B),
       b(8,.7,6,6,.55,3.8,"linen"),b(8,.7,6,4,.53,4.5,"linen")]
    for x,z,w in ((3,5,1.2),(4,6,.5),(5,8,.65),(11,4,.45),(12,6,1.6),(13,7,.46)):
        p.append(b(x,.7,z,w,.06,.39,C))
    return p


def mill():
    return [b(8,0,8,8,1,8,W),b(8,1,8,7,5,7,"oak"),b(8,1.6,4.35,5.5,3,.4,W),
            b(8,3,3.8,1,.6,.9,G),b(8,6,8,8,.6,8,W),b(8,9,8,.7,2.7,.7,D),
            b(10.4,11.55,8,5.6,.45,.78,B),b(13,12,8,1.2,1.5,1.2,W)]+disk(8,6.6,8,3.2,2,B)+disk(8,8.6,8,2,1,G)


def pans(pot):
    if pot:
        p=disk(8,0,8,4.9,6.5,B)+disk(8,6.5,8,5.2,.48,G)+disk(8,6.98,8,4.3,.68,B)
        p.extend([b(8,7.66,8,1.7,.85,1.7,D)])
        for x in (2.1,13.9):p.append(b(x,4,8,2.2,.8,2,D))
        return p
    p=[]
    for i,r in enumerate((4.3,3.7,3.1)):
        y=i*1.38
        p+=disk(6,y,8,r,1.38,B)+disk(6,y+1.38,8,r-.32,.06,D)
        p.extend([b(6+r+1,y+.8,8,2.6,.56,.7,G),b(6+r+3.3,y+.8,8,2.1,.72,1,W)])
    return p


def jars(salt):
    p=[b(8,0,8,14,.55,7,W)]
    for x,h,k in ((4,4,J if salt else R),(8,6,"college_velvet" if salt else H),(12,5,P if salt else "wine")):
        p+=disk(x,.55,8,1.78,h,k)+disk(x,h+.55,8,1.87,.48,T)+disk(x,h+1.03,8,1.63,.35,G)
        p.append(b(x,1.6,6.2,1.83,1.56,.22,C))
        p.append(b(x,2,6.07,.72,.72,.06,k))
        if salt:p.append(b(x,h+1.38,8,.82,.53,.82,J))
    return p


def tin():
    return ([b(8,0,8,8,9,7,P),b(8,9,8,8.5,.6,7.5,R),b(8,9.6,8,2,.72,1,W),
             b(8,2,4.46,5,4,.12,R)]+cut([".g.g.","..g..",".ggg.","..g..","..g.."],8,5.55,4.36,.56,.12,g=G))


def herbs():
    p=[b(8,11,8,14,1,1,W)]
    for x in (1.5,14.5):p.extend([b(x,0,8,1,11,1,W),b(x,0,8,1.4,1,7,W)])
    for x,k in ((4,"leaf"),(8,"pine"),(12,"leaf")):
        p.extend([b(x,7,8,.42,4,.42,H),b(x,8,8,1,.64,1,T)])
        p+=cut([".g.","ggg","ggg","g.g"],x,8,8,1,1.3,g=k)
        p.append(b(x,5.6,7.2,.78,.8,.4,G if x==8 else "college_velvet"))
    return p


def loaves():
    p=disk(8,0,8,4.6,1,"reed")+disk(8,1,8,5.35,1.9,"reed")+disk(8,2.9,8,5.46,.44,H)
    for x,z,h in ((6,5.7,1.4),(10.2,7,2.25),(7,10,1.86)):
        p.extend([b(x,3.34,z,3.35,h,2.6,H),b(x,3.32,z,2.5,h-.1,3.22,"oak"),
                  b(x,3.34+h,z,2.78,.35,2.2,H)])
        for offset in (-.72,.38):p.append(b(x+offset,3.69+h,z,.36,.07,1.42,P))
    return p


def lamp(spa,on):
    trim=G if spa else B
    p=disk(8,0,8,3.7,.85,trim)+disk(8,.85,8,3.25,.78,D)
    p.append(box(5.45,1.63,5.45,10.55,8.65,10.55,(C if spa else "butter") if on else (J if spa else "clay"),glow=13 if on else 0))
    for x in (5.4,10.6):
        for z in (5.4,10.6):p.append(b(x,1.63,z,.48,7.02,.48,trim))
    for y in (2,7.7):
        p.append(b(8,y,8,5.64,.28,5.64,J if spa else G))
    p+=disk(8,8.65,8,3.72,.63,trim)+disk(8,9.28,8,2.5,1,trim)
    p+=cut([".ggg.","g...g","g...g",".ggg."],8,13.03,8,.72,.52,g=trim)
    return p


def towels(stand):
    if stand:
        p=[b(8,13,8,13,1,1,B)]
        for x in (1.5,14.5):
            p.extend([b(x,0,8,1,14,1,H),b(x,0,8,1.6,1,8,W)])
        p.extend([b(8,5,7.12,9,9,.66,panel(P,"north","college_towelling")),
                  b(8,6,8.88,9,8,.66,panel(P,"south","college_towelling")),
                  b(8,14,8,9,.48,2.4,P)])
        return p
    p=[]
    for x,y,k in ((5.5,0,J),(10.5,0,T),(8,4.6,P)):
        p.extend([b(x,y+1,8,4.78,2.68,9,k),b(x,y,8,3.1,4.6,8.98,k),
                  b(x,y+2,3.42,1.7,.75,.22,L),b(x+.5,y+1.65,3.42,.64,.62,.2,L),
                  b(x,y+.95,6,4.85,2.8,.54,C),b(x,y,6,3.15,4.64,.52,C)])
    return p


def bucket():
    p=disk(7,0,8,3.84,1,W)
    for z in (4.45,11.55):p.append(b(7,1,z,6,6,.6,H))
    for x in (3.75,10.25):p.append(b(x,1,8,.64,6,7.74,H))
    for y in (1.35,5.4):
        for z in (4.1,11.9):p.append(b(7,y,z,7.36,.48,.24,S))
        for x in (3.38,10.62):p.append(b(x,y,8,.23,.48,7.72,S))
    p.extend([b(7,5,8,5.94,.08,6.45,J),b(8,6,8,3,1.4,3,W),
              b(8,7.4,8,2.25,.07,2.25,J),b(12,7.02,8,5.22,.38,.5,W)])
    return p


def soap():
    return [b(8,0,8,8,.68,5,J),b(8,.68,8,7,.21,4.5,P),b(8,.89,8,5,1.33,3,"rose"),
            b(8,2.22,8,4.5,.24,2.55,"rose"),b(8,2.46,8,1.4,.07,.42,C),b(8,2.46,8,.42,.08,1.4,C)]


def mirror():
    p=[b(8,0,8,12,.88,6,W),b(8,3.2,8,9,11,.85,G),
       b(8,4,7.5,7.6,9.5,.21,panel(J,"north","college_silver")),
       b(8,14.2,8,6,.69,.8,G),b(8,14.89,8,2,.73,.77,G)]
    for x in (2.4,13.6):
        p.extend([b(x,.88,8,.75,9.5,.75,B),b(x+(1 if x<8 else -1)*.51,8,8,1.25,.69,.69,G)])
    return p


def perfume():
    p=[b(8,0,8,12,.48,8,G),b(8,.48,8,11,.14,7,J)]
    for x,z,h,k in ((5,7,3,"rose"),(8,10,5,"college_velvet"),(11,7,2.5,L)):
        p+=disk(x,.62,z,1.72,h,k)+disk(x,h+.62,z,1.21,.4,k)
        p.extend([b(x,h+1.02,z,.8,1,.8,G),b(x,h+2.02,z,1.44,.81,1.44,C),
                  b(x-.7,1.2,z-1.72,.31,h*.5,.11,P)])
    return p


def screen():
    # The framed panel stacks exactly, so two layers make a full-height screen.
    p=[b(8,0,8,14,16,.76,{"*":H,"north":"college_reed!","south":"college_reed!"})]
    for x in (.5,15.5):p.append(b(x,0,8,1,16,1.58,W))
    for y in (0,15.3):p.append(b(8,y,8,14,.7,1.27,W))
    return p


def basin():
    p=disk(8,0,8,4.52,1,J)+disk(8,1,8,5.33,1.8,P)+disk(8,2.8,8,6,.45,L)
    p+=disk(8,3.25,8,5.51,.06,P)+disk(8,3.31,8,4.98,.04,J)
    for x,z,w in ((6,7,1.6),(7,6,.7),(10,9,1.12)):p.append(b(x,3.35,z,w,.03,.29,C))
    return p


def models():
    sets=dict(butcher_table=bench(False),plate_rack=plates(),baking_board=pastry(),pepper_mill=mill(),
              pan_stand=pans(False),preserves=jars(False),flour_bin=tin(),herb_rail=herbs(),
              stockpot=pans(True),bread_basket=loaves(),bath_stool=bench(True),towels=towels(False),
              towel_horse=towels(True),bath_pail=bucket(),soap_dish=soap(),dressing_glass=mirror(),
              scent_tray=perfume(),reed_screen=screen(),foot_basin=basin(),bath_salts=jars(True))
    for active in (False,True):
        for spa in (False,True):
            sets[("towel_locker" if spa else "pantry")+("_open" if active else "")]=cabinet(spa,active)
            sets[("spa_lamp" if spa else "hearth_light")+("_lit" if active else "")]=lamp(spa,active)
    return {"college_"+key:model(parts,W,gui=1.05) for key,parts in sets.items()}
