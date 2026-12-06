"""Frostward's teaching collection. Original geometry in sixteenths, north-facing."""
from home_art import box, model, paint, palette
from blush_art import bar as b, disk, cut

W,D,H,G,A,P,S,R,L,T,V,B="walnut ebony honey gilt butter cream slate ruby college_lapis jade college_velvet bronze".split()
# Name, title, shapeless recipe, tool and home interaction.
DESIGNS=[
 ("armillary","Brass Armillary Sphere","gold_ingot gold_nugget copper_ingot lapis_lazuli spruce_slab","pickaxe","facing"),
 ("atlas_globe","Painted Atlas Globe","blue_dye green_dye clay_ball gold_nugget spruce_slab","axe","facing"),
 ("star_chart","Unrolled Star Chart","paper blue_dye gold_nugget feather stick","axe","facing"),
 ("sandglass","Amber Sandglass","glass_pane glass_pane sand spruce_slab gold_nugget","axe","facing"),
 ("transit","Brass Transit Telescope","spyglass copper_ingot stick stick spruce_slab","pickaxe","facing"),
 ("moon_lamp","Crescent Reading Light","lantern gold_nugget glowstone_dust lapis_lazuli spruce_slab","axe","fire"),
 ("folio_stack","Ribboned Folios","book book book red_dye string","axe","facing"),
 ("map_drawers","Cartographer’s Flat Files","chest paper dark_oak_planks copper_ingot","axe","cabinet"),
 ("book_trolley","Library Book Trolley","bookshelf iron_nugget dark_oak_slab dark_oak_fence","axe","facing"),
 ("catalogue","Open Lending Register","writable_book ink_sac red_dye gold_nugget","axe","facing"),
 ("binding_press","Bookbinder’s Screw Press","book iron_ingot oak_planks oak_planks stick","axe","facing"),
 ("wax_seals","Sealing Wax and Signets","honeycomb red_dye gold_nugget paper","axe","facing"),
 ("lecture_slate","Constellation Lesson Board","blackstone white_dye stick spruce_planks","axe","facing"),
 ("chalk_tray","Chalk and Felt Eraser","white_dye light_blue_dye black_wool spruce_slab","axe","facing"),
 ("candelabrum","Three Branch Candelabrum","candle candle candle gold_ingot","pickaxe","fire"),
 ("scholar_bust","Marble Scholar Bust","calcite calcite quartz stone_brick_slab","pickaxe","facing"),
 ("tea_service","Blue Porcelain Tea Service","clay_ball clay_ball blue_dye bowl spruce_slab","axe","facing"),
 ("pressed_fern","Framed Fern Study","fern paper glass_pane spruce_slab","axe","facing"),
 ("cloche","Glasshouse Seedling Bell","glass glass fern terracotta spruce_slab","axe","facing"),
 ("violet_urn","Trailing Violet Urn","flower_pot allium vine quartz","axe","facing"),
]


def paintings():
    # Plot the same seven stars on the field sheet and teaching slate.
    stars=((2,4),(4,6),(6,5),(8,8),(11,8),(12,11),(9,12))
    path={(3,5),(5,6),(7,6),(7,7),(9,8),(10,8),(11,9),(12,10),(11,11),(10,12)}
    def sky(x,y,board):
        if (x,y) in stars:return palette(P if board else A)[4]
        if (x,y) in path:return palette(T if board else G)[2]
        if x in (0,15) or y in (0,15):return palette(D if board else G)[1]
        if (x,y) in ((3,10),(6,11),(9,3),(13,5),(2,13),(13,13)):return palette(P)[0]
        if board and y==2 and 2<=x<=6:return palette(P)[1]
        return palette(S)[0] if board else (38,53,101)
    def register(x,y):
        if x in (7,8):return palette("linen")[0]
        if y in (2,3) and x in (2,3,10,11):return palette(R)[2]
        if y%2==0 and 4<=y<=12 and 1<x%8<7-(y//2+x//8)%3:return palette(S)[1]
        return palette(P)[2]
    def fern(x,y):
        if x==8 and 2<=y<=14:return palette("pine")[1]
        if 2<=y<=12:
            reach=min(5,1+(y-1)//2,15-y)
            if 0<abs(x-8)<=reach and (y-abs(x-8)//2)%3==1:return palette("leaf")[2 if x<8 else 0]
        return palette(P)[2]
    return {"archive_fern":paint(16,fern),"archive_chart":paint(16,lambda x,y:sky(x,y,False)),
            "archive_lesson":paint(16,lambda x,y:sky(x,y,True)),
            "archive_register":paint(16,register)}


def base():
    return disk(8,0,8,4.6,1,W)+disk(8,1,8,3.3,.6,G)+[b(8,1.6,8,1.5,2,1.5,B)]


def sphere(atlas):
    p=base()
    # Two independent meridians around a raised earth or a small central sun.
    arc=["....ggggg....","..ggg...ggg..",".gg.......gg.","gg.........gg","g...........g"]+[
         "g...........g"]*4+["gg.........gg",".gg.......gg.","..ggg...ggg..","....ggggg...."]
    p+=cut(arc,8,15.6,8,.95,.8,g=G)
    if atlas:
        for y,r in ((5,2.1),(6,3.25),(7,4),(8,4.45),(10,4),(11,3.2),(12,2)):
            p+=disk(8,y,8,r,2 if y==8 else 1,L)
        for x,y,z,w,h in ((9,9,3.55,2.5,1),(8,8,3.55,2,1),(7.6,7,4,1.3,1),(6,10,4,2.5,1),
                          (10,10,12,2,1),(9,9,12.45,3,1),(6,8,12.45,1.5,1),(5,11,8,1,1)):
            p.append(b(x,y,z,w,h,.22,T))
        for d in (-1,1):
            p.extend([b(8+d*4.2,8,8,1,.8,1,G),b(8+d*4.4,9,8,.25,1,1.5,T)])
        p.extend([b(8,12.9,8,.6,2,.6,G),b(8,3.3,8,.6,1.8,.6,G)])
    else:
        # Bearing shared by both tilted rings and the outer frame.
        p.append(b(8,9,8,12,.34,.34,G))
        for e in cut(arc,8,14.6,8,.8,.65,g=B):
            e["rotation"]=dict(axis="x",angle=45,origin=[8,9,8])
            p.append(e)
        p+=disk(8,8,8,2.1,2,A)+[b(8,6.8,8,2.6,4.4,2.6,G),b(8,3.4,8,.48,11.5,.48,G)]
        for e in cut(arc,8,14,8,.75,.65,g=L):
            e["rotation"]=dict(axis="x",angle=-45,origin=[8,9,8])
            p.append(e)
    return p


def chart():
    p=[b(8,0,8,13,.25,11,{"*":P,"up":"archive_chart!"})]
    for x in (1.8,14.2):
        p.extend([b(x,.25,8,1.5,1.5,11,P),b(x,.64,8,.7,.7,12,H)])
    return p+[b(3.6,.25,3.8,1.6,.45,1.6,G),b(12,.25,12,2,.4,.5,G)]


def hourglass():
    p=[]
    for y in (0,12):
        p+=disk(8,y,8,4.4,1,W)+disk(8,y+.32,8,4.48,.32,G)
    for x,z in ((5,6),(11,6),(8,11.6)):p.append(b(x,1,z,.55,11,.55,G))
    for j,r in enumerate((2.45,2.45,2.1,1.6,1,.48)):
        for y in set((1+j,11-j)):
            # Pale glass edges around an open centre. Sand remains visible on fast graphics.
            for d in (-1,1):
                p.append(b(8+d*r,y,8,.32,1.07,1,"chalk"))
            if y<4 or 7<=y<=9:p+=disk(8,y,8,max(.35,r-.23),.98,A)
    p.extend([b(8,3,8,.23,4,.23,G),b(8,1,8,5,4,5,{"*":"mc_glass!"}),b(8,8,8,5,4,5,{"*":"mc_glass!"})])
    return p


def telescope():
    p=disk(8,0,8,4,.75,W)+[b(8,.75,8,1.3,7,1.3,G),b(8,7,8,3,2.5,2.5,B)]
    for z,y,w,d,k in ((4,8.5,2,6,G),(9,8,3,5.5,B),(12,7.6,3.8,1.5,G),(13,8,3,.6,T),(1,8.3,2.4,1,D)):
        p.append(b(8,y,z,w,w,d,k,turn=("x",-22.5,(8,9,8))))
    return p+[b(10,7.4,8,1.5,1.5,1.5,G)]


def light(moon,on):
    p=base()
    lit=A if on else P
    if moon:
        p+=cut(["....ggggg..","..gggg.....",".ggg.......",".gg........","gg.........","gg.........",
                "gg.........",".gg........",".ggg.......","..gggg.....","....ggggg.."],8,14,8,1,1.5,g=G)
        p.append(b(10,11,8,.4,2,.4,B))
        star=cut(["..a..",".aaa.","aaaaa",".aaa.","..a.."],10,11,8,.8,1,a=lit)
        for e in star:e["light_emission"]=14 if on else 0
        p+=star
    else:
        p.extend([b(8,3.4,8,1.2,5,1.2,G),b(8,5,8,10,.75,.8,G)])
        for x,y in ((3,7),(8,9),(13,7)):
            p.extend([b(x,5.6,8,.75,y-5.6,.8,G),b(x,y,8,3,.7,3,B),b(x,y+.7,8,1.8,3.6,1.8,P),
                      b(x,y+4.3,8,.28,.6,.28,D)])
            if on:p.extend([b(x,y+4.8,8,.85,1,.85,A,glow=15),b(x,y+5.8,8,.4,.6,.4,"chalk",glow=15)])
    return p


def folio(x,y,z,w,d,k):
    return [b(x,y,z,w,.23,d,k),b(x,y+.23,z,w-.45,1,d-.45,P),b(x,y+1.23,z,w,.23,d,k),
            b(x,y+.23,z+d/2-.1,w,1,.22,k),b(x+.3,y+.28,z-d/2,.72,1,.26,R)]


def files(opened):
    p=[b(8,0,8,16,1,16,W),b(8,15,8,16,1,16,W),b(8,1,15.6,16,14,.8,D)]
    for x in (.5,15.5):p.append(b(x,1,7.6,1,14,15.2,W))
    for i in range(5):
        y,z=1+i*2.8,-3 if opened and i==3 else 0
        p.extend([b(8,y,8+z,13.9,2.7,14,D),b(8,y+.15,.9+z,13.7,2.45,.8,H),
                  b(8,y+.7,.43+z,3.5,1.3,.2,B),b(8,y+.9,.3+z,3,.9,.11,P)])
        for x in (4,12):p.append(b(x,y+1,.3+z,1.9,.65,.65,G))
        if z:p.append(b(8,y+2.7,z+1.95,11,.1,1.8,P))
    return p


def trolley():
    p=[b(8,y,8,15,.9,9,W) for y in (2,10)]
    for x in (1.3,14.7):
        for z in (4.1,11.9):
            p.extend([b(x,0,z,1.1,2,2,D),b(x,2.9,z,.8,8,.8,H)])
    for j,k in enumerate((V,R,L,T,B)):
        p.extend([b(3+j*1.6,2.9,8,1.5,5+j%2,6,k),b(3+j*1.6,4,4.98,1.35,.42,.1,G)])
    return p+folio(7,10.9,8,9,6,T)+folio(8,12.36,8,8,5,L)


def register():
    return [b(8,0,8,14,.42,10,V),b(8,.42,8,13.6,.85,9.6,{"*":P,"up":"archive_register!"}),
            b(8,1.27,5.9,.65,.08,7,R),b(12,1.27,11,1.2,.25,1.2,G)]


def press():
    p=[b(8,0,8,14,1.4,10,W),b(8,2.86,8,12,1.14,9,H),b(8,10,8,14,1.3,2,W),
       b(8,4,8,1.4,9,1.4,B),b(8,12.8,8,7,.85,.85,G)]
    for x in (2,14):p.append(b(x,1.4,8,1.2,8.6,2,W))
    return p+folio(8,1.4,8,9,7,R)


def seals():
    p=[b(8,0,8,11,.28,8,P),b(7,.28,7,9,.16,.9,R),b(7,.28,7,2,.52,2,R)]
    for x,z,h in ((11,9,3),(4,10,2)):
        p.extend([b(x,.28,z,2,.6,2,G),b(x,.88,z,.8,h,.8,W),b(x,.88+h,z,1.5,1.1,1.5,H)])
    return p


def easel(fern):
    p=[b(8,2,8,15,12,1,W),b(8,2.6,7.4,13.7,10.8,.3,{"*":P,"north":("archive_fern!" if fern else "archive_lesson!")}),
       b(8,1.5,7,15,.5,2,H)]
    for x in (3,13):p.extend([b(x,0,8,1,2,1,W),b(x,0,8,1,.5,6,W)])
    if not fern:p.append(b(6,2,6.5,2,.4,.4,P))
    return p


def bust():
    p=disk(8,0,8,5,1,S)+[b(8,1,8,6,2,6,"linen"),b(8,3,8,10,2,5,P),b(8,5,8,4,2,4,P),
       b(8,7,8,6,6,6,P),b(8,8,4.65,1.2,2,.85,"chalk"),b(8,7,5,4,1.5,1,"linen"),
       b(8,6,5,2,.99,1,P),b(8,13,8,6.8,1,6.8,"chalk"),b(8,1.5,4.9,3,1,.25,G)]
    for x in (6.6,9.4):p.extend([b(x,10,4.95,1.3,.5,.2,"linen"),b(x,10.5,4.86,2,.5,.45,"chalk")])
    for x in (4.8,11.2):p.append(b(x,8,9,1,5,4,"chalk"))
    return p


def tea():
    p=[b(8,0,8,15,.6,10,W)]
    # A raised rim, rolled handles and an open tea-coloured well on each cup.
    for z in (3.25,12.75):
        p.append(b(8,.6,z,15,.38,.45,B))
    p+=disk(5.7,.6,9,2.05,.45,L)+disk(5.7,1.05,9,2.8,2.6,P)
    p+=disk(5.7,2.65,9,2.87,.45,L)+disk(5.7,3.65,9,2.32,.88,P)
    p+=disk(5.7,4.53,9,2,.28,L)+disk(5.7,4.81,9,1.65,.33,P)
    p.append(b(5.7,5.14,9,.88,.56,.88,G))
    p.extend([b(2.65,2,9,1.38,1.05,1.15,P),b(2.08,2.83,9,.77,1.22,.87,P),
              b(1.65,3.9,9,1.48,.43,1,L),b(1.45,4.33,9,.73,.05,.61,D)])
    p.extend([b(8.83,3.38,9,1.46,.5,.64,P),b(9.48,1.85,9,.49,1.7,.61,P),
              b(8.9,1.67,9,1.27,.45,.63,P)])
    for x,z in ((12.25,6),(12.25,10.25)):
        p+=disk(x,.6,z,1.85,.28,L)+disk(x,.88,z,.86,.48,P)+disk(x,1.36,z,1.16,1.02,P)
        p+=disk(x,2.38,z,1.18,.16,L)+disk(x,2.54,z,.88,.04,B)
        p.extend([b(x+1.42,h,z,.69,.2,.3,P) for h in (1.45,2.05)])
        p.append(b(x+1.76,1.55,z,.22,.6,.28,P))
    return p


def plant(bell):
    if bell:
        p=disk(8,0,8,5,1,W)+disk(8,1,8,2.6,3,"clay")
        p.append(b(8,1,8,8.2,9,8.2,{"*":"mc_glass!"}))
        for x in (4,12):p.append(b(x,1,8,.25,9,.35,"chalk"))
        p.extend([b(8,10,8,8.4,.38,.45,"chalk"),b(8,10.38,8,1.3,1,1.3,G),
                  b(8,4,8,.55,4,.55,"pine"),b(7,6,8,2,.65,1,"leaf"),b(9,7.4,8,2,.6,1,T)])
        return p
    p=disk(8,0,8,2.7,1,P)+disk(8,1,8,3.8,4,P)+disk(8,5,8,4.3,1,L)
    for i,(x,z,y) in enumerate(((6,8,10),(8,9,13),(10,8,11),(8,6,9))):
        p.extend([b(x,6,z,.52,y-6,.52,"pine"),b(x+.75,7,z,1.5,.7,1,"leaf"),
                  b(x,y,z,2.4,1.8,2.4,V),b(x,y+.5,z-1.21,.72,.72,.15,A)])
    for x in (3.7,12.3):p.extend([b(x,5.5,8,1.6,.65,1.2,"leaf"),b(x,2,8,.65,4,.65,"pine")])
    return p


def models():
    sets=dict(armillary=sphere(False),atlas_globe=sphere(True),star_chart=chart(),sandglass=hourglass(),
        transit=telescope(),folio_stack=folio(8,0,8,12,8,L)+folio(7,1.46,8,10,7,V)+folio(8,2.92,8,10,7,T),
        book_trolley=trolley(),catalogue=register(),binding_press=press(),wax_seals=seals(),lecture_slate=easel(False),
        chalk_tray=[b(8,0,8,11,1,4,W),b(5,1,8,4,1,2,S),b(9,1,8,2,.5,.5,P),b(11,1,9,2,.5,.5,T)],
        scholar_bust=bust(),tea_service=tea(),pressed_fern=easel(True),cloche=plant(True),violet_urn=plant(False))
    for on in (False,True):
        sets["moon_lamp"+("_lit" if on else "")]=light(True,on)
        sets["candelabrum"+("_lit" if on else "")]=light(False,on)
        sets["map_drawers"+("_open" if on else "")]=files(on)
    return {"college_"+k:model(v,W,gui=1.05) for k,v in sets.items()}
