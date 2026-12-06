"""Frostward stone, ink and velvet. Furniture for the two residences and the archive.

Dimensions are model pixels. Front is north. Keep all decorative curios free of inventories
so the academy template never grants research items or pre-filled containers.
"""
import home_archive
import home_services
import home_faculty
import home_secrets
import home_echo
import home_night
import home_wind
import home_practical
import home_midden
import home_balcony
from home_art import box, model, noise, paint, palette
from blush_art import bar as b, cut, disk, ring

# Suffix, label, ingredients, preferred tool and any interactive state.
DESIGNS = [
    ("writing_desk","Frostward Writing Desk","dark_oak_planks dark_oak_slab green_carpet gold_nugget","axe","facing"),
    ("reading_chair","Frostward Reading Chair","dark_oak_stairs dark_oak_fence red_carpet gold_nugget","axe","facing"),
    ("reading_lamp","Amber Library Lamp","lantern green_dye copper_ingot gold_nugget","axe","fire"),
    ("archive_drawers","Archive Card Drawers","chest dark_oak_planks paper gold_nugget","axe","cabinet"),
    ("quill_set","Raven Quill and Inkwell","feather ink_sac glass_bottle paper gold_nugget","axe","facing"),
    ("illuminated_book","Illuminated Manuscript","book red_dye lapis_lazuli gold_nugget","axe","facing"),
    ("scroll_rack","Map Scroll Rack","spruce_slab stick paper paper red_dye","axe","facing"),
    ("book_cradle","Brass Book Cradle","book lectern gold_nugget blue_dye","axe","facing"),
    ("specimen_case","Mineral Display Case","glass_pane amethyst_shard calcite dark_oak_slab","axe","facing"),
    ("field_lens","Scholar窶冱 Magnifier","glass_pane copper_ingot stick paper","axe","facing"),
    ("herb_press","Botanist窶冱 Flower Press","oak_slab oak_slab iron_nugget poppy paper","axe","facing"),
    ("cuttings","Propagation Bottles","glass_bottle glass_bottle fern spruce_slab","axe","facing"),
    ("herb_drawers","Herbarium Drawers","chest spruce_planks fern paper iron_nugget","axe","cabinet"),
    ("balance","Brass Pan Balance","gold_nugget iron_chain stick copper_ingot dark_oak_slab","pickaxe","facing"),
    ("mortar","Marble Mortar and Pestle","calcite quartz stick wheat_seeds","pickaxe","facing"),
    ("vials","Tincture Stand","glass_bottle amethyst_shard red_dye green_dye oak_slab","axe","facing"),
    ("rune_lamp","Suspended Rune Lamp","soul_lantern amethyst_shard dark_oak_fence gold_nugget","axe","fire"),
    ("dorm_trunk","Student窶冱 Banded Trunk","chest spruce_planks iron_ingot leather","axe","cabinet"),
    ("folded_robes","Folded College Robes","purple_wool blue_wool gold_nugget","axe","facing"),
    ("slippers","Pair of Fur Slippers","leather white_wool brown_dye","axe","facing"),
    ("washstand","Porcelain Washstand","spruce_planks quartz bowl light_blue_dye","axe","facing"),
    ("porridge","Dormitory Breakfast Tray","stick bowl wheat sweet_berries spruce_slab","axe","facing"),
    ("brazier","Blue Hearth Brazier","soul_campfire stone_bricks copper_ingot","pickaxe","fire"),
    ("chess_study","Unfinished Chess Problem","dark_oak_slab birch_slab quartz blackstone paper","axe","facing"),
]
ALL_DESIGNS=DESIGNS+home_archive.DESIGNS+home_services.DESIGNS+home_faculty.DESIGNS+home_secrets.DESIGNS+home_echo.DESIGNS+home_night.DESIGNS+home_wind.DESIGNS+home_midden.DESIGNS+home_practical.DESIGNS
CATALOG={"college_"+k:(name,ingredients,tool,1,family) for k,name,ingredients,tool,family in ALL_DESIGNS}
if len(CATALOG)!=len(ALL_DESIGNS):
    raise ValueError("Duplicate College furnishing ID")
CATALOG.update(home_balcony.CATALOG)
W="walnut"
D="ebony"
H="honey"
G="gilt"
P="cream"
A="butter"
T="jade"
L="college_lapis"
V="college_velvet"
F="college_felt"
S="slate"
M="mahogany"
R="ruby"
B="bronze"


def paintings():
    def pigment(colors):
        c=[tuple(bytes.fromhex(k)) for k in colors.split()]
        return paint(16,lambda x,y:c[(noise(x,y)//25)%4])
    def page(x,y):
        if min(x,y,15-x,15-y)<1:return palette("linen")[2]
        if x in (1,14) or y in (1,14):return palette(G)[2]
        if 3<=x<8 and 3<=y<9:return palette(R)[2] if x in (3,7) or y in (3,5) else palette(A)[3]
        if y in (4,6,8,10,12) and 2<x<13 and noise(x,y)>18:return palette(D)[3]
        return palette(P)[3]
    def leaf(x,y):
        if x==8 and y>3 or (x,y) in ((7,5),(9,9),(7,11)):return palette("pine")[2]
        if (x in (4,5,6) and y in (4,10)) or (x in (10,11,12) and y==8):return palette("leaf")[3]
        if 6<=x<=10 and 1<y<4:return palette(R)[3]
        return palette(P)[1]
    return {**home_practical.paintings(),**home_midden.paintings(),**home_wind.paintings(),**home_night.paintings(),**home_echo.paintings(),**home_secrets.paintings(),**home_faculty.paintings(),**home_services.paintings(),**home_archive.paintings(),L:pigment("263455 304373 414d82 3e5286"),V:pigment("482952 552c60 633872 723e76"),
            F:pigment("164342 195349 1f6153 20665a"),"college_page":paint(16,page),"college_leaf":paint(16,leaf),
            "college_board":paint(16,lambda x,y:palette(H if (x//2+y//2)%2 else D)[2])}


def top(k,art):return {"*":k,"up":art+"!"}


def table(wash):
    p=[b(8,12,8,16,1,15,B),b(8,13,8,16,1,16,W)]
    for x in (1.5,14.5):
        for z in (1.5,14.5):
            p.extend([b(x,0,z,2,12,2,W),b(x,1,z,2.2,1,2.2,B),b(x,10,z,2.4,2,2.4,M)])
    if wash:
        p.extend([b(8,3,8,13,1,12,W),b(8,4,8,9,1.5,7,T),b(8,5.5,8,8,1.5,7,P)])
        p+=disk(7,14,8,3,1,"linen")+disk(7,15,8,5,1,P)+disk(7,16,8,4,.1,"jade")
        p.extend([b(14,14,9,2.6,.6,4,T),b(14,14.6,9,1.9,.7,2.7,"rose")])
    else:
        p.extend([b(8,14,8,13,.2,11,G),b(8,14.2,8,12.6,.1,10.6,F),b(8,9,8,11,3,14,M),
                  b(8,10,8-7.2,2,.8,.6,G)])
        # A full-height surface carries books without the appearance of hovering.
        for e in p:
            for end in ("from","to"):
                y=e[end][1]
                if y>8:e[end][1]=min(16,y+1.7)
    return p


def cupboard(kind,opened):
    trunk=kind=="dorm_trunk"
    herbs=kind=="herb_drawers"
    k="oak" if herbs else W
    p=[b(8,0,8,16,1,16,D),b(8,15,8,16,1,16,k),b(8,1,15.5,16,14,1,k)]
    for x in (.5,15.5):p.append(b(x,1,7.5,1,14,15,k))
    if trunk:
        p[1]=b(8,15,8,16,.94,16,k)
        p.extend([b(8,1,8,14,14,14,D),b(8,1,1,14,10,1,M),b(8,12,1,14,3,1,M)])
        for x in (3,13):
            p.extend([b(x,1,.4,1.5,14,.5,S),b(x,15.94,8,1.5,.06,15.9,"iron")])
            for y in (2,9,13):p.append(b(x,y,.1,.5,.5,.2,G))
        p.append(b(8,12 if opened else 9,0,2,3,.5,G))
        if opened:p.append(b(8,11,1,10,1,1,V))
    else:
        for col,x in enumerate((4.5,11.5)):
            for row in range(3):
                y=1+row*4.65
                pull=3 if opened and row==1 and col==0 else 0
                p.extend([b(x,y,8-pull,6.9,4.5,14,D),b(x,y+.2,1-pull,6.55,4,.8,H if herbs else M),
                          b(x,y+1.8,.5-pull,3,1.8,.3,S if herbs else G),b(x,y+2,.3-pull,2.4,1.2,.15,P),
                          b(x,y+.7,.3-pull,2,.6,.6,"iron" if herbs else G)])
                if pull:
                    for i in range(3):p.append(b(x,y+4.5,-1.5+i*.8,5,.5,.3,"leaf" if herbs else P))
    return p


def chair():
    p=[b(8,6,8,14,1,13,W),b(8,7,7.5,13,1,12,R),b(8,8,13.5,12,7,1.8,"wine"),
       b(8,9,12.5,9,5,.5,R),b(8,15,13.5,13,1,2,W)]
    for x in (2.3,13.7):
        for z in (2.5,13.5):
            p.extend([b(x,0,z,1.6,6 if z<5 else 16,1.6,W),b(x,.5,z,1.8,.7,1.8,B)])
        p.append(b(x,15,13.5,1.9,1,2,G))
    return p+cut([".g.","ggg",".g."],8,13,12,.85,.45,g=G)


def lights(name,on):
    light=A if on else "linen"
    blue=T if on else S
    glow=13 if on else 0
    if name=="reading_lamp":
        p=disk(8,0,8,4,1,B)+disk(8,1,8,3,1,G)+[b(8,2,9,1,9,1,G),b(8,9,8,9,1,1,G)]
        p.extend([b(8,9.5,8,10,2,5,F),b(8,11.5,8,8,1,4,F),b(8,9,7,9,.5,4,G),
                  b(8,8.65,7,8,.35,3,light,glow=glow),b(11,6,9,.3,3,.3,G),b(11,5,9,.7,1,.7,B)])
        return p
    if name=="brazier":
        p=disk(8,0,8,6,2,S)+disk(8,2,8,4,5,"iron")+disk(8,7,8,6,2,S)+disk(8,9,8,7,1,B)
        p+=disk(8,10,8,6,.4,D)
        for dx,dz in ring(6,4):
            p.append(b(8+dx,10.4,8+dz,2,1,2,"coal"))
            if on:p.append(b(8+dx*.65,10.4,8+dz*.65,1.5,2+int(dx)%3,1.5,T,glow=12))
        if on:p.extend([b(8,10.4,8,3,4,3,P,glow=14),b(8.7,14,8,1,2,1,T,glow=13)])
        return p
    p=disk(8,0,8,5,1,D)+disk(8,1,8,4,1,G)
    p.extend([b(8,2,11,1,12,1,W),b(8,14,9,1,1,5,G),b(8,12,7,1,2,1,"iron")])
    p+=cut(["..g..",".gtg.","gtttg","gtttg",".gtg.","..g.."],8,12,7,1.3,2,g=G,t=blue)
    p.append(b(8,7,5.9,1,2,.25,P if on else S,glow=glow))
    return p

def manuscript():
    p=[b(8,0,8,13,.5,10,"wine"),b(8,.4,8,.9,1.1,10,B),b(8,.45,2.7,.6,.35,2.2,R)]
    for x,art in [(4.7,"college_page"),(11.3,"college_leaf")]:
        p.extend([b(x,.5,8,6.2,.7,9.5,"linen"),b(x,1.2,8,6,.25,9.3,top(P,art))])
    return p


def quill():
    p=[b(7,0,7,10,.35,9,top(P,"college_page")),b(9,.35,10,4,2.5,4,L),
       b(9,2.85,10,3,.6,3,G),b(9,3.45,10,1.8,.1,1.8,D)]
    p+=cut([".k......",".kk.....",".kkk....",".kkks...","..kks...","..kkks..","...kkk..","....ks..",
            "....gg..",".....g..",".....gg."],11.25,13,10,.9,.55,k=D,s=S,g=G)
    p+=disk(3,0,12,1.3,.5,R)+[b(3,.5,12,.8,2,.8,B),b(3,2.4,12,1.4,.9,1.4,M)]
    return p


def scrolls():
    p=[b(8,0,8,14,1,10,W)]
    for x in (1.5,14.5):p.extend([b(x,1,8,1,9,10,M),b(x,10,8,1.2,.5,10,G)])
    p.append(b(8,5,8,12,.6,10,W))
    for i,x in enumerate((4,8,12)):
        for j in range(2):
            z=7+((i+j)%3)*.5
            y=1+4.6*j
            p.extend([b(x,y,z,3,3,11,P),b(x,y+1,z-5.55,1,1,.2,H),
                      b(x,y-.04,z,3.1,3.08,1.4,(R,F,L)[i]),b(x,y+1,z+5.55,1,1,.2,H)])
    return p


def cradle():
    p=disk(8,0,9,4.5,1,W)+[b(8,1,9,1.6,4,1.6,G),b(8,4,8,12,.8,1,G)]
    for x in (4,12):p.append(b(x,3.6,8,1,.9,8,G))
    p.extend([b(8,4.4,8,14,.7,11,L),b(8,5,2.65,14,.6,.5,G)])
    for x in (4.6,11.4):
        p.append(b(x,5.1,8,6.5,.9,10,top(P,"college_page")))
    for e in p[-6:]:
        e["rotation"]={"origin":[8,4,8],"axis":"x","angle":-22.5}
    return p+[b(8,4,8,1,1,1,B)]


def specimen():
    p=[b(8,0,8,13,1,11,W),b(8,1,8,12,1,10,G),b(8,2,8,11,.4,9,D),
       b(8,2,2.9,5,1,.4,H),b(8,12,8,12,.5,10,G)]
    # Open-sided case. The narrow pale ribs keep the sample visible even with fast graphics.
    for x in (2.5,13.5):
        for z in (3.5,12.5):p.append(b(x,2,z,.45,10,.45,"jade"))
    for x,z,h,k,angle in [(5.6,7,5,V,22.5),(8,9,8,L,0),(10,8,6,V,-22.5),(8,6,3,P,0)]:
        turn=("z",angle,(x,2.4,z))
        p.extend([b(x,2.4,z,2,h-1,2,k,turn=turn),b(x,h+1.4,z,1,1,1,"jade",turn=turn)])
    return p


def magnifier():
    p=[b(7,0,8,10,.35,11,top(P,"college_leaf")),b(13,0,10,2,1,3,W),b(13,1,10,.7,6,.7,G),
       b(11,6,10,4,.7,.7,B)]
    for dx,dz in ring(12,3,.5):p.append(b(7+dx,6,10+dz,1.5,.55,1.5,G))
    p.extend([b(6,6.1,8,.4,.3,1.4,P),b(5.5,6.1,9,.5,.3,.5,T)])
    return p


def herb_press():
    p=[b(8,0,8,14,1,10,H),b(8,1,8,12,2,9,"linen"),b(8,3,8,14,.9,10,top(H,"college_leaf"))]
    for x in (2,14):
        for z in (4,12):p.extend([b(x,3.9,z,.6,1.6,.6,S),b(x,5,z,1.8,.5,.6,"iron")])
    p.extend([b(7,1.5,3,.5,.3,4,"pine"),b(7,1.5,1,2,.5,1.4,R),b(9,2,3,2,.3,3,"leaf")])
    return p


def cuttings():
    p=[b(8,0,8,14,.7,7,H)]
    for i,x in enumerate((3.5,8,12.5)):
        h=(5,8,6)[i]
        p.extend([b(x,.7,8,3,3,3,T),b(x,3.7,8,1.6,1.6,1.6,"linen"),
                  b(x-1,1.6,6.45,.35,1.6,.15,P),b(x,5.3,8,.4,h,.4,"pine")])
        for j in range(3):
            side=1 if (i+j)%2 else -1
            y=h+1+j*1.35
            p.append(b(x+side*.8,y,8,1.8,1.3,1,("leaf","pine",T)[j],turn=("z",side*22.5,(x,y,8))))
        if i==1:p.append(b(x,h+5,8,1.7,1.5,1.7,"rose"))
    return p


def balance():
    p=disk(8,0,8,4,1,D)+disk(8,1,8,3,1,G)
    p.extend([b(8,2,8,.9,12,.9,B),b(8,12,8,11,.65,.8,G),b(8,13.8,8,1.5,1.2,1.5,R)])
    for x in (3,13):
        p+=disk(x,5,8,2.6,.7,G)
        for dz in (-1.6,1.6):
            p.append(b(x,5.5,8+dz,.25,6.5,.25,"linen"))
        p.append(b(x,12,8,.5,.5,3.6,G))
    return p+[b(3,5.7,8,1.5,1.7,1.5,"iron"),b(13,5.7,8,1.7,1,1.5,V)]


def mortar():
    p=disk(8,0,8,4,1,"linen")+disk(8,1,8,3,2,P)+disk(8,3,8,5,3,P)+disk(8,6,8,4,.1,"leaf")
    return p+[b(8,5,8,2,8,2,"linen",turn=("z",22.5,(8,5,8))),b(10,6.1,8,1,.6,1,"rose")]


def vials():
    p=[b(8,0,8,14,.8,6,W),b(8,4,8,14,.7,6,H)]
    for x in (1.6,14.4):p.append(b(x,.8,8,1,5,5,M))
    for i,k in enumerate((T,V,R,"leaf",L)):
        x=3+2.5*i
        h=6.5+(i%3)
        p.extend([b(x,.8,8,1.6,h-.8,1.6,k),b(x,5,7.16,.3,h-5,.15,P),
                  b(x,h,8,2,.6,2,G),b(x,h+.6,8,1.3,.8,1.3,H)])
    return p


def robes():
    p=[]
    for i,k in enumerate((L,P,V)):
        p.extend([b(8,2*i,8,12-i,2,9,k),b(8,2*i+.6,3.45,11-i,.3,.2,G if i!=1 else T)])
    p+=cut(["g.....g",".g...g.","..ggg..","...a..."],8,6.1,3.25,.65,.25,g=G,a=A)
    return p+[b(8,6,10,5,.55,2,"wine"),b(8,6,10,3,.6,1,G)]


def slippers():
    p=[]
    for x in (5,11):
        p.extend([b(x,0,8,4,.65,9,D),b(x,.65,6,4,2,5,M),b(x,.65,10.5,4,1,4,P),
                  b(x,1.65,10.5,2.6,.1,2.6,D),b(x,2.65,8,4,.9,1.4,P),b(x,2.65,5,1.3,.8,1.3,P)])
    return p


def breakfast():
    p=[b(8,0,8,15,.65,11,H)]
    for x in (1,15):p.append(b(x,.65,8,.65,1.3,11,W))
    p+=disk(5.5,.65,8,2.6,1,P)+disk(5.5,1.65,8,3.5,2,P)+disk(5.5,3.65,8,3,.15,H)
    for x,z in [(5,7),(6,8),(4.6,8.4)]:p.append(b(x,3.8,z,.8,.5,.8,R))
    p.extend([b(11.5,.65,10,3,4,3,L),b(11.5,4.65,10,2.4,.1,2.4,"coffee"),
              b(13.4,2,10,.8,1.5,1,G),b(11,.65,5,2,.5,2,S),b(11,.65,7,.6,.5,3,G)])
    return p


def chess():
    p=[b(8,0,8,13,.8,13,top(W,"college_board"))]
    for file,rank,h,k in [(1,2,1.5,D),(3,5,3.2,P),(4,4,1.5,D),(6,7,2.6,P),(5,1,3,D),(6,3,1.5,P)]:
        x,z=1.5+(file+.5)*13/8,1.5+(rank+.5)*13/8
        p.extend([b(x,.8,z,1.35,.4,1.35,k),b(x,1.2,z,.65,h-.7,.65,k),b(x,h+.5,z,1,.5,1,k)])
        if h>=3:p.append(b(x,h+1,z,.4,.7,.4,G))
    return p


def models():
    pieces={"writing_desk":table(False),"washstand":table(True),"reading_chair":chair(),"quill_set":quill(),
            "illuminated_book":manuscript(),"scroll_rack":scrolls(),"book_cradle":cradle(),"specimen_case":specimen(),
            "field_lens":magnifier(),"herb_press":herb_press(),"cuttings":cuttings(),"balance":balance(),
            "mortar":mortar(),"vials":vials(),"folded_robes":robes(),"slippers":slippers(),"porridge":breakfast(),
            "chess_study":chess()}
    for k in ("reading_lamp","rune_lamp","brazier"):
        pieces[k]=lights(k,False)
        pieces[k+"_lit"]=lights(k,True)
    for k in ("dorm_trunk","archive_drawers","herb_drawers"):
        pieces[k]=cupboard(k,False)
        pieces[k+"_open"]=cupboard(k,True)
    return {**home_practical.models(),**home_midden.models(),**home_balcony.models(),**home_wind.models(),**home_night.models(),**home_echo.models(),**home_secrets.models(),**home_faculty.models(),**home_services.models(),**home_archive.models(),**{"college_"+name:model(parts,W,gui=1.05) for name,parts in pieces.items()}}
