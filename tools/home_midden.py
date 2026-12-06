"""The glassworkers' furnace and the last surveyor's shelter. North is the display face."""
from home_art import model, paint, palette, panel, noise
from blush_art import bar as b, cut, disk

W,D,G,P,S,L,V,J="walnut ebony gilt cream slate college_lapis college_velvet jade".split()
I,C,H,A,T,R,F="iron chalk bronze butter linen ruby pine".split()
LIGHTS=[
    ("dawn","Bottled Dawn","glowstone_dust",A,G),
    ("tide","Bottled Tide","prismarine_crystals",J,F),
    ("dusk","Bottled Dusk","amethyst_shard",V,L),
    ("ember","Bottled Ember","redstone",R,H)]
DESIGNS=[
 ("glass_hearth","Midden Glass Hearth","blast_furnace copper_ingot chiseled_deepslate fire_charge","pickaxe","fire"),
 ("foot_bellows","Leather Foot Bellows","leather spruce_slab copper_ingot lever","axe","facing"),
 ("star_mould","Star Casting Mould","iron_ingot chiseled_deepslate gold_nugget clay_ball","pickaxe","facing"),
 ("glass_guide","Glassworker's Formulary","book glowstone_dust prismarine_crystals redstone amethyst_shard","axe","facing"),
 ("kiln_arch","Kiln Firebrick Arch","bricks polished_blackstone copper_ingot","pickaxe","facing"),
 ("annealer","Annealing Oven","furnace bricks copper_grate lantern","pickaxe","facing"),
 ("gathering_rods","Glassblower's Rod Stand","iron_bars iron_ingot copper_ingot dark_oak_slab","pickaxe","facing"),
 ("cullet","Sorted Glass Tray","glass magenta_dye cyan_dye yellow_dye spruce_slab","axe","facing"),
 ("glass_scale","Brass Powder Balance","iron_chain gold_ingot iron_nugget bowl","pickaxe","facing"),
 ("sand_bin","Silica Hopper","sand sand barrel copper_ingot","axe","facing"),
 ("blanks","Empty Lamp Blanks","glass_bottle glass_bottle glass_bottle oak_slab","axe","facing"),
 ("quench","Riveted Cooling Trough","cauldron copper_ingot blue_dye iron_nugget","pickaxe","facing"),
 ("furnace_tile","Honeycomb Firebrick","bricks honeycomb yellow_dye","pickaxe","facing"),
 ("fire_flue","Banded Copper Flue","copper_ingot bricks iron_nugget iron_nugget","pickaxe","facing"),
 ("survey_map","Last Surveyor's Map","paper compass red_dye ink_sac dark_oak_slab","axe","facing"),
 ("quiet_wall","Sliding Ashlar Passage","stone_bricks piston copper_ingot gray_dye","pickaxe","cabinet"),
 ("lost_surveyor","Fallen Surveyor Memorial","bone purple_wool leather quartz","pickaxe","facing"),
 ("way_light","Cairn Lantern","soul_lantern cobblestone andesite copper_nugget","pickaxe","facing"),
 ("travelling_cot","Folded Expedition Cot","spruce_slab white_wool cyan_wool string","axe","facing"),
 ("heavy_pack","Mountaineer's Pack","leather lead cyan_wool copper_ingot","axe","facing"),
 ("trail_stove","Enamel Camp Stove","iron_ingot campfire green_dye iron_nugget","pickaxe","facing"),
 ("field_kettle","Copper Field Kettle","copper_ingot iron_nugget bowl charcoal","pickaxe","facing"),
 ("route_board","Surveyor's Pinboard","paper red_dye string spruce_planks compass","axe","facing"),
 ("field_tea","Tin Cups on a Tray","iron_nugget iron_nugget brown_dye dark_oak_slab","axe","facing"),
 ("sample_case","Geologist's Case","chest amethyst_shard raw_copper quartz flint","axe","facing"),
 ("safety_rope","Coiled Climbing Rope","lead string tripwire_hook","axe","facing"),
 ("rations","Wrapped Trail Rations","bread apple paper string","axe","facing"),
 ("bunk_locker","Painted Bunk Stand","spruce_planks cyan_dye copper_ingot stick","axe","facing"),
 ("refuge_log","Refuge Guestbook","writable_book feather compass cyan_dye","axe","facing"),
 ("path_inlay","Brass Direction Inlay","polished_deepslate gold_nugget compass","pickaxe","facing"),
]+[("bottle_"+k,n,"lantern glass_bottle copper_nugget "+ingredient,"pickaxe","facing") for k,n,ingredient,_,_ in LIGHTS]

GLYPHS={
 "vessel":["..###..","...#...","...#...","..#.#..",".#...#.",".#...#.","..###.."],
 "dust":["...#...",".#...#.","...#...","..###..",".#####.","#######","......."],
 "star":["...#...","...#...","..###..","#######","..###..","...#...","...#..."],
 "arrow":["...#...","..###..",".#.#.#.","#..#..#","...#...","...#...","...#..."],
}
for k,n,mat in [("vessel","Vessel","glass_bottle"),("dust","Powder","glowstone_dust"),("star","Star","amethyst_shard")]:
    DESIGNS.append(("cast_"+k,n+" Kiln Relief","chiseled_deepslate copper_nugget "+mat,"pickaxe","facing"))


def plaque(name):
    def pixel(x,y):
        d=min(x,y,31-x,31-y)
        n=noise(x//2,y//2)
        if d in (1,4):return palette(H)[1+n%3]
        if d in (0,5):return palette(I)[0]
        if 9<=x<23 and 9<=y<23 and GLYPHS[name][(y-9)//2][(x-9)//2]=="#":
            return palette(G)[4-y//8]
        if (x in (6,25) and y in (6,25)):return palette(A)[4]
        return palette(S)[(n%3)//2]
    return paint(32,pixel)


def route(x,y):
    n=noise(x//2,y//2)
    if min(x,31-x,y,31-y)==0:return palette("oak")[2]
    if (22<=x<=26 and 5<=y<=9 and abs(x-24)==abs(y-7)):return palette(R)[1]
    if x<8 and 4<=y<=8 and (x==5 or y==6):return palette(I)[2]
    if y==4 and x==5:return palette(R)[2]
    if (x==24 and 11<=y<=15 or y==15 and 11<=x<=24 or x==11 and 15<=y<=25) and (x+y)%3:
        return palette("wine")[1]
    if 9<=x<=13 and 23<=y<=27:return palette(H)[2]
    if x<6+(y//4)%2 and y>11 or y>25 and x>19:return palette(J)[n%3]
    if x>16 and y>19 and (y==20+abs(x%6-3) or y==22+abs(x%6-3)):return palette(F)[2]
    if x in (15,16) or y==16:return palette("reed")[4]
    return palette(T)[2+n%3]


def honey(x,y):
    v=y%16
    u=(x+8*(y//16))%16
    dist=min(u,15-u,2*min(v,15-v)-abs(u-7)//2+2)
    return palette(D)[1] if dist<0 else palette("clay")[min(4,(3 if dist==0 and v<9 else 1)+noise(x//2,y//2)%2)]


def paintings():
    return {"college_cast_mark_"+k:plaque(k) for k in GLYPHS}|{
        "college_midden_chart":paint(32,route),"college_kiln_brick":paint(32,honey)}


def bottle(x,y,z,kind):
    # Distinct shoulders, necks, stoppers and inset glints survive even at shelf distance.
    profiles=[[(3,1),(4,2),(5,5),(4,2),(2,2)],[(4,1),(5,3),(4,2),(3,2),(2,3)],
              [(2,1),(3,2),(4,2),(5,2),(4,2),(3,2),(2,1)],[(4,1),(4.5,7),(3,1),(2,1)]]
    _,_,_,glass,trim=LIGHTS[kind]
    p=disk(x,y,z,4.5,.8,H)
    y+=.8
    for i,(r,h) in enumerate(profiles[kind]):
        p+=disk(x,y,z,r,h,glass if i else trim)
        if h>=2:p.append(b(x-r*.35,y+h*.22,z-r-.055,.56,h*.6,.12,C))
        y+=h
    p+=disk(x,y-.05,z,2.6,.58,G)+[b(x,y+.53,z,3,1.1,3,W)]
    if kind==2:p+=disk(x,y+1.63,z,1,.72,V)
    elif kind==1:p.append(b(x,y+1.63,z,2,.44,2,J))
    else:p+=disk(x,y+1.63,z,1.7,.4,H)
    return p


def furnace(lit):
    p=[b(8,0,8,16,1.5,16,I),b(8,1.5,8.6,14,10,13,"college_kiln_brick"),
       b(8,11.5,8,16,1,16,H),b(8,12.5,8,15,1,15,S)]
    for x in (1.6,14.4):
        p.extend([b(x,1.5,1.6,2.2,10,2,I),b(x,9,1.6,2.6,.75,2.5,H),b(x,3,1.6,2.6,.75,2.5,H)])
    p.extend([b(8,3,1.78,10,7,.48,D),b(8,2.6,1,11,.7,2,S),b(8,9.95,1.45,11,.7,1.3,H)])
    p+=cut([".....a...",".a..aa.a.",".aa.ab.aa","aababbaba","abbbbbbba"],8,8.9,1.38,1,.23,
           a=R if lit else I,b=A if lit else H)
    for x in (4,6,10,12):p.append(b(x,3.3,1.12,.44,3,.42,I))
    p+=disk(8,13.5,8,6,.8,H)+disk(8,14.3,8,5.2,.35,A if lit else I)
    p+=cut(["..a..",".aba.","ababa",".aba.","..a.."],8,9.65,.73,.66,.24,a=H,b=G if lit else S)
    return p


def bellows():
    p=[b(8,0,8,14,1,15,W)]
    for y,w,d,m in [(1,11,12,H),(2,10,11,"wine"),(3,10.7,11.7,W),(4,10,11,"wine"),(5,11,12,H)]:
        p.append(b(9,y,8,w,1,d,m))
    p.extend([b(2.5,3,8,5,2,2,G),b(4,2.6,8,1,2.8,3,I),
              b(9,6,8,8,.6,9,W),b(9,6.6,8,2,1,12,I),b(9,7.6,4,8,1,2,"oak")])
    for x in (4.6,13.4):
        for z in (3,13):p.append(b(x,6,z,.7,.25,.7,G))
    return p


def mould():
    p=[b(8,0,8,14,4,12,S),b(8,4,8,12,.3,10,I)]
    for x in (2.4,13.6):
        p.append(b(x,3,8,1,2,11,H))
        for z in (3,13):p.append(b(x,5,z,.7,.25,.7,G))
    for j,row in enumerate(GLYPHS["star"]):
        for i,v in enumerate(row):
            if v=="#":p.append(b(11-i,4.3,5+j,1,.12,1,G))
    return p


def folio(kind):
    p=[b(8,0,8,15,.48,11,F if kind=="log" else D),b(8,.48,8,14,.7,10,T)]
    if kind=="map":
        return p+[b(8,1.18,8,11,.18,10,panel(P,"up","college_midden_chart")),
                  b(1.6,1.18,8,1,1,11.6,"reed"),b(14.4,1.18,8,1,1,11.6,"reed")]
    p.append(b(8,1.18,8,.38,.17,10,W))
    for i in range(4):
        z=4.8+i*2
        p+=[b(3.1,1.18,z,1.5,.15,1.4,LIGHTS[i][3] if kind=="guide" else I),
            b(5.8,1.18,z,2.5,.12,.29,I),b(11,1.18,z,4+i%2,.12,.29,H if i==2 else I)]
    p.append(b(9,1.2,12,1,.16,5,R))
    return p


def scale():
    p=disk(8,0,8,3,1,I)+disk(8,1,8,2,1,H)
    p.extend([b(8,2,8,.74,11,.74,G),b(8,11,8,13,.55,.7,H),b(8,13,8,1,1,1,G)])
    for x in (2.65,13.35):
        p+=disk(x,4,8,2.5,.6,H)+disk(x,4.6,8,2.1,.28,G)
        for dx,dz in ((-1.7,0),(1.7,0),(0,1.7)):
            for n in range(3):p.append(b(x+dx*(1-n/3),4.6+2.15*n,8+dz*(1-n/3),.22,2.16,.22,G))
    p+=disk(2.65,4.88,8,1.25,.6,V)+[b(13.35,4.88,8,1.7,1.4,1.7,I)]
    return p

def tray():
    return [b(8,0,8,15,.8,10,W),b(8,.8,3.5,15,1,1,"oak"),b(8,.8,12.5,15,1,1,"oak")]+[
        b(x,.8,8,1,1,8,"oak") for x in (1,15)]


def sorting(rocks):
    p=tray()
    for i,m in enumerate((I,V,"clay",P) if rocks else (L,J,R,A)):
        x=2.85+3.42*i
        if i:p.append(b(x-1.71,.8,8,.28,1.4,8,"oak"))
        for j in range(3):
            p.append(b(x+(.42 if j%2 else -.25),.8,5.65+j*2.44,1.9,1+(i+j)%3*.55,2,m))
            if not rocks:p.append(b(x,.8,6.4+j*2.44,.62,1.35+j*.5,.56,C if i%2 else G))
    if rocks:
        p+=[b(8,1.8,12.35,15,9,1,W),b(8,2.3,11.78,13,7,.2,F)]
        for i in range(4):
            p+=[b(3.3+i*3.1,4,11.56,2,.86,.26,P),b(3.3+i*3.1,6,11.56,1.25,2,.26,G)]
    return p


def vessel_set(cups):
    p=tray()
    for x,z in ([(4,7),(10,9)] if cups else [(3.6,6),(8,10),(12.4,6)]):
        if cups:
            p.extend([b(x,.8,z,3.8,3.4,3.8,S),b(x,4.2,z,4,.38,4,T),b(x,4.58,z,3,.05,3,"coffee"),
                      b(x+2.5,1.65,z,1.6,.4,.6,I),b(x+2.5,3.65,z,1.6,.4,.6,I),b(x+3.1,2,z,.4,1.7,.6,I)])
        else:
            p.extend([b(x,.8,z,3.5,3.8,3.5,J),b(x,4.6,z,2,1.8,2,J),b(x,6.4,z,2.6,.45,2.6,C),
                      b(x,6.85,z,1.45,.03,1.45,F),b(x-.65,2,z-1.76,.42,1.8,.04,C)])
    return p


def bin_box(water):
    p=[b(8,0,8,14,9,12,I if water else W),b(8,9,8,12,.08,10,L if water else "reed")]
    for y in (1,7.5):p.append(b(8,y,8,14.6,.8,12.6,H))
    for x in (1.5,14.5):p.append(b(x,9,8,1,1,12,S if water else "oak"))
    for z in (2.5,13.5):p.append(b(8,9,z,12,1,1,S if water else "oak"))
    if water:
        for x,z,w in ((5,5,3),(10,10,4),(8,6,1.5),(4,9,2)):
            p.append(b(x,9.08,z,w,.04,.35,J))
    else:
        p.extend([b(8,9.08,8,9,.9,7,T),b(7,9.98,8,6,.9,4,T),
                  b(10,9.98,9,3,.55,3,S),b(10,10.53,10,.74,3,.74,"oak")])
    return p


def arch():
    p=[b(8,13,8,16,3,16,"college_kiln_brick")]
    for sign in (-1,1):
        p.extend([b(8+sign*6.5,0,8,3,13,16,"college_kiln_brick"),
                  b(8+sign*4,10,8,2,3,16,"college_kiln_brick"),b(8+sign*6,9,8,4,.8,16,H)])
    p.append(b(8,12.5,.3,2,3.5,.6,G))
    return p


def oven():
    p=[b(8,0,8.5,16,16,15,"college_kiln_brick"),b(8,2,.65,12,11,.7,I),
       b(8,4,.25,10,7,.2,A,glow=9),b(8,1,.5,14,.7,1,H)]
    for x in (4,6,8,10,12):p.append(b(x,4,.1,.36,7,.2,H))
    for y in (4.5,7.4,10.3):p.append(b(8,y,.1,10,.32,.2,H))
    return p+[b(14,6,.45,1,3,.9,G)]


def rods():
    p=[b(8,0,8,13,1,7,W),b(8,6,8,13,.75,7,H)]
    for x in (2,14):p.append(b(x,1,8,.8,5,6,W))
    for i,m in enumerate((J,R,V,A)):
        x=3.7+2.8*i
        h=10+(i*3)%5
        p+=[b(x,1,8,.5,h-1,.5,S),b(x,h,8,1.8,1.5,1.8,m),b(x-.4,h+.6,7.08,.45,.5,.05,C)]
    return p


def memorial():
    # A little hooded effigy holds the survey sheet. Empty boots point to the door.
    p=[b(8,0,8,14,1.6,12,S),b(8,1.6,9,8,6,6,V),b(8,7.6,9,8,7,6,L),
       b(8,7.8,5.8,6,5,.48,D),b(8,8.9,5.49,4.5,3.5,.3,T),b(8,8.1,5.5,3,.8,.3,T),
       b(8,4.7,4.5,6,.8,4,panel(P,"up","college_midden_chart"))]
    for x in (5,11):
        p.extend([b(x,1.6,4.7,3,2,4,W),b(x,4.3,7.5,2.6,2.7,5,L),
                  b(x,5.4,4.7,1.6,.8,1.5,T),b(8+(x-8)*.42,10,5.31,1,1,.09,I)])
    return p


def cairn():
    p=disk(8,0,8,6,2,S)+disk(7.6,2,8,4.5,2,I)+disk(8.6,4,8,3.9,1.5,S)
    p+=[b(8,5.5,8,5,.6,5,H),b(8,6.1,8,3.6,5,3.6,J,glow=12),b(8,11.1,8,6,.6,6,H),
        b(8,11.7,8,3,.7,3,I),b(8,12.4,8,1,1,1,G)]
    for x in (6,10):
        for z in (6,10):p.append(b(x,6.1,z,.5,5,.5,I))
    return p


def cot():
    p=[b(8,3,8,15,1,10,W),b(8,4,8,14,1.6,9,T),b(6,5.6,8,10,1.2,9.4,F),
       b(13,5.6,8,3.4,1.35,7,P),b(10,6.8,8,1,.2,9.4,J)]
    for x in (2,14):
        for z in (4,12):p.append(b(x,0,z,1,3,1,W))
    for x in range(2,9,2):p.append(b(x,4.2,3.24,.5,2.5,.2,J))
    return p


def pack():
    p=[b(8,0,8,10,10,6,"oak"),b(8,5,4.85,10,4,.5,W),b(8,.75,4.5,7,3,1.8,W),
       b(8,10,8,13,3.6,4,F)]
    for x in (5,11):
        p.extend([b(x,3.75,4.45,1,6.25,.38,D),b(x,5,4.19,1.5,1,.18,G),
                  b(x,10,8,1,3.8,4.18,W),b(x,1,11.6,1,8,1.3,W)])
    return p+[b(2,1,8,2,5,3,S),b(2,6,8,1,1,1,I),b(14,2,8,2,4,3,"wine")]


def stove():
    p=disk(8,1,8,5,7,F)+disk(8,8,8,5.4,1,I)+disk(8,9,8,3,.2,S)
    p+=[b(8,2,2.9,5,4,.4,I),b(8,3,2.65,3,1.6,.14,A,glow=9)]
    for x in (5,11):
        for z in (5,11):p.append(b(x,0,z,1,1,1,I))
    return p


def kettle():
    p=disk(8,0,8,4,1,I)+disk(8,1,8,4.5,5,H)+disk(8,6,8,4,.6,G)+disk(8,6.6,8,3,.5,H)
    p.extend([b(8,7.1,8,1.3,1,1.3,W),b(8,12,8,9,.55,.55,I),b(8,11.85,8,4,.87,1,W)])
    for x in (3.75,12.25):p.append(b(x,5,8,.55,7,.55,I))
    for i in range(4):p.append(b(3.35-i*.75,2.5+i,8,1.55,1.5,1.55,H))
    return p+[b(1.1,7,8,1.55,.45,1.55,G)]


def board():
    p=[b(8,0,10,14,14,1.6,W),b(8,3,9,13,10,.5,"reed"),
       b(6,4,8.6,8,8,.28,panel(P,"north","college_midden_chart")),b(12,6,8.6,2.7,4,.28,P)]
    for x in (2,14):p.append(b(x,0,8,1,.6,9,W))
    for x,y in ((4,11),(12,9),(10,6)):p.append(b(x,y,8.36,.55,.55,.24,R))
    return p


def rope():
    p=[]
    for y in (0,1.2,2.4):
        for x in (3,13):p.append(b(x,y,8,1.5,1.2,7,"reed"))
        for z in (4,12):p.append(b(8,y,z,10,1.2,1.5,"reed"))
    p+=[b(8,0,4,2,3.8,1.8,W),b(12,0,3,4,1,.7,S),b(10.3,0,2,.6,1,2,S),b(13.7,0,2,.6,1,2,S),b(12,0,1,3.5,1,.6,G)]
    return p


def rations():
    p=tray()+[b(5,.8,8,6,3,6,T),b(5,3.8,8,.45,.2,6,R),b(5,3.8,8,6,.2,.45,R)]
    for z in (5,11):p.append(b(5,.8,z,.45,3,.2,R))
    p+=disk(11,.8,9,2.5,3,R)+[b(11,3.8,9,.5,1,.5,W),b(11.75,4.2,9,1.2,.3,.6,F)]
    return p


def locker():
    p=[b(8,0,8,14,15,13,F),b(8,15,8,16,1,15,W)]
    for y in (1,8):
        p+=[b(8,y,1,12,6,1,J),b(8,y+3,.35,3,.7,.4,H)]
    return p


def wall(opened):
    if opened:return [b(x,0,8,1,16,16,"mc_stone_bricks") for x in (.5,15.5)]
    return [b(8,0,8,16,16,16,"mc_stone_bricks"),b(8,6,-.08,1,2,.16,H),b(8,7,-.08,2,1,.16,H)]


def models():
    parts={"glass_hearth":furnace(False),"glass_hearth_lit":furnace(True),"star_mould":mould(),
        "foot_bellows":bellows(),"glass_guide":folio("guide"),"kiln_arch":arch(),"annealer":oven(),
        "gathering_rods":rods(),"cullet":sorting(False),"glass_scale":scale(),"sand_bin":bin_box(False),
        "blanks":vessel_set(False),"quench":bin_box(True),"furnace_tile":[b(8,0,8,16,16,16,"college_kiln_brick")],
        "fire_flue":disk(8,0,8,5,16,H)+disk(8,1,8,5.4,1,I)+disk(8,13,8,5.4,1,I),
        "survey_map":folio("map"),"quiet_wall":wall(False),"quiet_wall_open":wall(True),
        "lost_surveyor":memorial(),"way_light":cairn(),"travelling_cot":cot(),"heavy_pack":pack(),
        "trail_stove":stove(),"field_kettle":kettle(),"route_board":board(),"field_tea":vessel_set(True),
        "sample_case":sorting(True),"safety_rope":rope(),"rations":rations(),"bunk_locker":locker(),
        "refuge_log":folio("log"),"path_inlay":[b(8,0,8,16,16,16,panel(S,"up","college_cast_mark_arrow"))]}
    for i,(k,*_) in enumerate(LIGHTS):parts["bottle_"+k]=bottle(8,0,8,i)
    for k in ("vessel","dust","star"):
        parts["cast_"+k]=[b(8,0,8,16,16,16,panel(S,"north","college_cast_mark_"+k))]
    assert set(parts)=={d[0] for d in DESIGNS}|{"glass_hearth_lit","quiet_wall_open"}
    return {"college_"+k:model(v,S) for k,v in parts.items()}
