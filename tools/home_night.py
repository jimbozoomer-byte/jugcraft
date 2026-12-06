"""The four sky signs are shared by the mosaic, sight, glass and instrument plates."""
from home_art import model, paint, palette, panel, noise
from blush_art import bar as b, cut, disk

W,D,G,P,S,L,V,J="walnut ebony gilt cream slate college_lapis college_velvet jade".split()
SIGNS={
 "crown":[".......","...x...","x..x..x","xxxxxxx",".xxxxx.",".xxxxx.","......."],
 "sail":["...x...","..xx...","..xx.x.",".xxx.xx","...x...","xxxxxxx",".xxxxx."],
 "hare":[".x.x...",".x.x...",".xxx...",".x.x...","..xxxx.","..xxxxx",".xxxxx."],
 "fir":["...x...","..xxx..","...x...",".xxxxx.","..xxx..","xxxxxxx","...x..."],
}
DESIGNS=[
 ("garden_sight","Garden Sight","spyglass gold_nugget amethyst_shard dark_oak_planks","pickaxe","sign"),
 ("sky_plate","Turning Sky Plate","clock amethyst_shard copper_ingot glass_pane","pickaxe","sign"),
 ("star_flower","Nightbell Planter","flower_pot blue_orchid glowstone_dust amethyst_shard","pickaxe","fire"),
 ("moon_mister","Brass Plant Mister","glass_bottle gold_nugget copper_ingot string","pickaxe","facing"),
 ("seed_chest","Moonseed Box","spruce_slab wheat_seeds paper blue_dye","axe","facing"),
 ("meteor","Meteorite on Velvet","obsidian purple_wool quartz smooth_stone_slab","pickaxe","facing"),
 ("zenith","Zenith Ring","clock iron_ingot gold_nugget iron_chain","pickaxe","facing"),
 ("sky_ledger","Observer's Almanac","book spyglass lapis_lazuli feather","axe","facing"),
 ("night_mobile","Hanging Moon and Stars","iron_chain gold_nugget amethyst_shard feather","pickaxe","facing"),
]
for s,ingredient in zip(SIGNS,("gold_ingot","oak_boat","rabbit_hide","spruce_sapling")):
    DESIGNS.append(("inlay_"+s,s.title()+" Star Mosaic","blue_terracotta gold_nugget quartz "+ingredient,"pickaxe","facing"))
    DESIGNS.append(("glass_"+s,s.title()+" Constellation Window","blue_stained_glass gold_nugget glowstone_dust "+ingredient,"pickaxe","fire"))
CATALOG={"college_"+k:(title,recipe,tool,1,family) for k,title,recipe,tool,family in DESIGNS}


def emblem(sign,x,y,z,u,ink):
    return cut([r.replace("x","a") for r in SIGNS[sign]],x,y,z,u,.25,a=ink)


def tile(sign,lit):
    def art(x,y):
        u,v=min(x,31-x),min(y,31-y)
        if min(u,v)==0:return palette("iron")[1]
        if min(u,v)==1 or (u,v) in ((3,3),(4,3),(3,4)):return palette(G)[2]
        if 9<=x<23 and 9<=y<23 and SIGNS[sign][(y-9)//2][(x-9)//2]=="x":
            return palette("chalk" if lit else G)[2+(x+y)%2]
        if (u+v==12 and u>=3) or (u==3 and v==15) or (v==3 and u==15):
            return palette(J if lit else "bronze")[2]
        if noise(x,y)>250:return palette(G)[2]
        return ((43,74,121),(50,90,146),(63,103,155))[noise(x//4,y//4)%3] if lit else palette("iron")[1+noise(x//4,y//4)%3]
    return paint(32,art)


def paintings():
    return {"college_sky_"+s+("_lit" if lit else ""):tile(s,lit) for s in SIGNS for lit in (False,True)}


def sight(s):
    # Four slim legs leave the inlaid stone visible from either side.
    p=[b(8,8,8,13,.85,11,W),b(8,8.85,8,11,.23,9,G)]
    for x in (2.6,13.4):
        for z in (3.65,12.35):
            p.extend([b(x,0,z,1,8,1,W),b(x,.5,z,1.2,.53,1.2,G)])
    p+=disk(8,9.08,9,2,.53,"bronze")
    p.extend([b(8,9.61,9,1,2.5,1,G),b(8,11,8,2,2,7,L),b(8,10.6,11.6,3,3,.85,G),
              b(8,11.4,4.28,1.2,1.2,1.2,D),b(8,9.08,3.1,5.8,5.8,.45,D)])
    p+=emblem(s,8,14.4,2.75,.69,G)
    return p


def plate(s):
    p=[b(8,0,8,14,1.35,9,W),b(8,1.35,8,12,.6,7,"bronze"),
       b(8,1.95,8,3,2,2,G),b(8,3,8,10,12,2,G),b(8,4,8,12,10,2.1,G),
       b(8,3.65,6.86,9,10.7,.27,L),b(8,4.5,6.82,10.55,9,.3,L)]
    for x in (1.5,14.5):p.append(b(x,8,8,1.25,2,2,"bronze"))
    p+=emblem(s,8,13.2,6.53,1.18,"butter")
    p+=cut(["a","a"],8,15.8,6.54,.8,.25,a="chalk")
    return p


def glass(s,lit):
    p=[b(8,0,8,16,16,15,S),b(8,.65,.41,14.7,14.7,.18,panel(L,"north","college_sky_"+s+("_lit" if lit else "")))]
    for x in (.61,15.39):p.append(b(x,0,.2,1.22,16,.4,"bronze"))
    for y in (0,15):p.append(b(8,y,.21,13.55,1,.42,G))
    return p


def plant(lit):
    p=disk(8,0,8,3.56,.8,S)+disk(8,.8,8,4,3.35,L)+disk(8,4.15,8,4.55,.62,G)+disk(8,4.77,8,3.93,.25,"coffee")
    for x,h,z in ((5,10,7),(8,13,9),(11,9.6,7)):
        p.append(b(x,5,z,.45,h-5,.45,"leaf"))
        p+=cut(["..a..",".aba.","aabaa",".aba.","..a.."],x,h+1.84,z,.78,.85,
               a="chalk" if lit else J,b="butter" if lit else V)
    p+=cut(["a.......a","aa.....aa",".aa.a.aa.","..aaaaa.."],8,8.5,6.32,.8,.5,a="pine")
    return p


def mister():
    p=disk(7,0,8,3.5,.7,"bronze")+disk(7,.7,8,4,4,J)+disk(7,4.7,8,3,.8,J)+disk(7,5.5,8,1.7,1,G)
    p.extend([b(7,6.5,8,.63,4,.63,G),b(7,10.5,8,2.6,.53,1.5,G),
              b(4.5,8.2,8,5,.51,.51,G),b(1.65,7.9,8,1,1.2,1.2,"bronze"),
              b(10,7.2,8,6,.45,.45,"iron"),b(13,5.7,8,2.65,3.45,2.55,V)])
    return p


def seeds():
    p=[b(8,0,8,13,1,9,W),b(8,1,4,13,3,1,W),b(8,1,12,13,3,1,W),b(8,2,3.42,2,1,.16,G)]
    for x in (2,14):p.append(b(x,1,8,1,3,7,W))
    for i,c in enumerate((J,V,L)):
        for j in range(2):
            x,z,h=4.5+i*3.5,6.5+j*3,5.5+(i+j)%2
            p.extend([b(x,1,z,3,h,.8,P),b(x,3,z-.46,2,2,.15,c),b(x,1+h,z,3,.4,.82,G)])
    return p


def meteor():
    return disk(8,0,8,6,.84,S)+disk(8,.84,8,5,.43,G)+disk(8,1.27,8,4.75,1.35,V)+[
        b(8,2.62,8,6,5,6,"mc_polished_blackstone"),b(7,7.62,8,4,1.45,4,"iron"),
        b(10.5,4,7,2.4,2,5,"slate"),b(7,4,4.89,1.6,1,.25,J),b(8.5,5,4.9,1.4,1,.23,L)]


def zenith():
    p=disk(8,0,8,5,1,W)+disk(8,1,8,3,1,G)
    p+=cut(["...aaaaa...","..a.....a..",".a.......a.","a.........a","a.........a","a.........a",
            "a.........a","a.........a",".a.......a.","..a.....a..","...aaaaa..."],8,15,8,1.18,1.3,a=G)
    p.extend([b(8,8,8,14,.42,.46,S),b(8,2,8,.42,13,.42,S),b(8,7,7.38,2.3,2.3,1.3,J)])
    return p


def almanac():
    return [b(8,0,8,14,.58,10,V),b(8,.58,8,13.54,.74,9.65,"linen"),
            b(4.57,1.32,8,6.68,.2,9.56,panel(P,"up","college_sky_sail_lit")),
            b(11.43,1.32,8,6.68,.2,9.56,panel(P,"up","college_letter")),b(8,1.32,8,.25,.26,11,G)]


def mobile():
    p=[b(8,15,8,2,1,2,"bronze"),b(8,13,8,.32,2,.32,G),b(8,12.65,8,13,.35,.35,G)]
    for x,h in ((2,5),(8,8),(14,4)):
        p.append(b(x,h,8,.21,12.65-h,.21,G))
        if x==8:p+=cut(["..aaa.",".aa...","aa....","aa....",".aa..a","..aaa."],8,h,8,1,.5,a="butter")
        else:p+=cut([".a.","aaa",".a."],x,h,8,1,.45,a=J)
    return p


def models():
    out={"star_flower":plant(False),"star_flower_lit":plant(True),"moon_mister":mister(),
         "seed_chest":seeds(),"meteor":meteor(),"zenith":zenith(),"night_mobile":mobile(),"sky_ledger":almanac()}
    for i,s in enumerate(SIGNS):
        out["inlay_"+s]=[b(8,0,8,16,16,16,{"*":S,"up":"college_sky_"+s+"!","north":"college_sky_"+s+"!"})]
        for lit in (False,True):out["glass_"+s+("_lit" if lit else "")]=glass(s,lit)
        suffix="_"+str(i) if i else ""
        out["garden_sight"+suffix]=sight(s)
        out["sky_plate"+suffix]=plate(s)
    return {"college_"+k:model(p,S) for k,p in out.items()}
