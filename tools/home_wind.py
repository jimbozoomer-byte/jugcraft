"""The bridge, lecture desk and Augur share the same little silver wind marks."""
from home_art import model, paint, palette, panel, noise
from blush_art import bar as b, cut, disk

W,D,G,P,S,L,V,J="walnut ebony gilt cream slate college_lapis college_velvet jade".split()
I,C,H="iron","chalk","bronze"
MARKS={
 "breath":[".......","..xxx..","....xx.",".....x.","xxxxxx.",".......","......."],
 "feather":[".....xx","...xx.x","..xxx.x","..x.xx.",".xxx...",".xx....","x......"],
 "bell":["...x...",".xxxxx.",".x...x.",".x...x.","x.....x","xxxxxxx","...x..."],
}
DESIGNS=[("wind_"+s,s.title()+" Gust Stone","chiseled_stone_bricks snowball glow_ink_sac "+mat,"pickaxe","fire")
         for s,mat in zip(MARKS,("glass_bottle","feather","bell"))]+[
 ("wind_folio","Wind Reader's Lecture","writable_book snowball feather lapis_lazuli","axe","facing"),
 ("wind_vane","Copper Swallow Vane","copper_ingot iron_nugget feather compass","pickaxe","facing"),
 ("drift_light","Snowdrift Beacon","soul_lantern snow_block iron_nugget glass","pickaxe","facing"),
 ("augur_font","Augur's Listening Font","cauldron amethyst_shard lapis_lazuli sea_lantern","pickaxe","fire"),
 ("choir_prism","Choir Prism","amethyst_shard copper_ingot light_blue_stained_glass","pickaxe","facing"),
 ("still_pool","Mirror Pool","blue_ice polished_deepslate quartz prismarine_crystals","pickaxe","facing"),
 ("shell","Pearl Listening Shell","nautilus_shell quartz gold_nugget dark_oak_slab","axe","facing"),
 ("votives","Votive Tray","blue_candle white_candle cyan_candle copper_ingot","pickaxe","facing"),
 ("memory_loom","Silver Thread Loom","loom string iron_nugget blue_dye","axe","facing"),
 ("ice_pipes","Hanging Ice Chimes","iron_chain packed_ice quartz stick","pickaxe","facing"),
]


def rune(s,lit):
    def at(x,y):
        u,v=min(x,31-x),min(y,31-y)
        n=noise(x//3,y//3)
        if min(u,v)==0:return palette(D)[1]
        if min(u,v)==2:return palette(I)[1+(x+y<30)]
        if u==4 and v==4:return palette(G)[2]
        if u>=6 and v>=6 and 9<=x<23 and 9<=y<23 and MARKS[s][(y-9)//2][(x-9)//2]=="x":
            return ((179,237,252),(230,255,255))[n%2] if lit else palette(I)[2]
        if y<7 and y<=2+noise(x//4,0)%5:return palette(C)[2+n%2]
        return palette(S)[1+n%2]
    return paint(32,at)


def paintings():
    return {"college_gust_"+s+("_lit" if lit else ""):rune(s,lit) for s in MARKS for lit in (False,True)}


def book():
    p=[b(8,0,8,15,.54,11,L),b(8,.54,8,14,.78,10,"linen"),b(8,1.32,8,.55,.18,12,V)]
    for i,s in enumerate(MARKS):
        p.append(b(3+i*4.85,1.32,7,4,.22,4,panel(P,"up","college_gust_"+s+"_lit")))
    for x in (4,12):
        for z in (10,11,12):p.append(b(x,1.32,z,4 if z!=12 else 2,.12,.31,I))
    return p


def vane():
    p=disk(8,0,8,4,1,S)+disk(8,1,8,2,1,H)
    p.extend([b(8,2,8,.72,12,.72,I),b(8,5,8,13,.5,.5,G),b(8,5,8,.5,.5,10,G),b(8,7,8,1.7,1.7,1.7,H)])
    p+=cut(["...a.........a","...aa.......aa",".a..aa....aaa.","aaaaaaaaaaaa..","..aaaaaaaaaaa.","....aa......aa","...aa........a"],8,15,8,1,.68,a=H)
    p.append(b(2.5,12.35,7.63,.35,.35,.14,C))
    return p


def beacon():
    p=disk(8,0,8,5,1,S)+disk(8,1,8,3,2,I)+disk(8,3,8,4,1,H)
    p+=[b(8,4,8,6,7,6,C),b(8,11,8,10,.85,10,I),b(8,11.85,8,8,1,8,C),b(8,12.85,8,5,1,5,C),b(8,13.85,8,2,1,2,G)]
    for x in (4.65,11.35):
        for z in (4.65,11.35):p.append(b(x,4,z,.7,7,.7,S))
    p+=cut(["..a..",".aba.","abcba",".aba.","..a.."],8,10,4.89,1,.25,a=L,b=J,c=C)
    return p


def basin():
    p=disk(8,0,8,7.5,.85,S)+disk(8,.85,8,7.8,.5,I)+disk(8,1.35,8,7.35,.42,L)
    for r,c,y in ((5,J,1.77),(4.4,L,1.84),(2.7,J,1.91),(2,L,1.98)):
        p+=disk(8,y,8,r,.07,c)
    return p+[b(4,2.05,8,1.5,.1,.45,C),b(10,2.05,6,1,.1,.45,C)]


def font(lit):
    gem=C if lit else L
    p=disk(8,0,8,6,.9,S)+disk(8,.9,8,4,1,I)+disk(8,1.9,8,3,4,S)
    p+=disk(8,5.9,8,5,.9,H)+disk(8,6.8,8,7,1,S)+disk(8,7.8,8,6.3,.3,J if lit else L)
    for x in (2,14):p.extend([b(x,8,8,1,4,1,I),b(x,12,8,1.55,.8,1.55,gem)])
    p+=cut(["...a...","..aba..",".abcca.","abcccba",".accba.","..aba..","...a..."],8,15.5,8,.94,2,a=L,b=J,c=gem)
    p.append(b(8,3,4.85,1.5,1.5,.44,gem))
    return p


def prism():
    p=disk(8,0,8,5,1,S)+disk(8,1,8,3,1,H)
    for x,h,c in ((5,8,L),(11,10,J),(8,13,V)):
        p.extend([b(x,2,8,2.7,h-2,3,c),b(x,1+h,8,1.5,1,2,c),b(x,h+2,8,.66,.95,1,C),
                  b(x-.72,3,6.45,.35,h-3,.15,C),b(x,h,8,2,1,2.4,c)])
    return p


def shell():
    p=disk(8,0,8,5,.85,W)+disk(8,.85,8,3,.8,G)+[b(8,1.65,8,1,3,1,G)]
    p+=cut(["....aaaa...", "..aabbbba..",".abbaaabba.","abbaaabbaba","abaaabbaaba","abaababbaaa","abbaaabba..",".abbbbba...","..aaaaa...."],8,13,8,1,3,a=P,b="linen")
    p+=cut(["..aaa","aaabb","aabbb","aaabb","..aaa"],5,10,6.28,.84,.56,a=C,b=H)
    return p


def votives():
    p=disk(8,0,8,6,.55,H)+disk(8,.55,8,5.6,.25,I)
    for x,z,h,c in ((8,10,7,L),(5,7,4,J),(10,6,2,P)):
        p+=disk(x,.8,z,1.5,h,c)
        p.extend([b(x,.8+h,z,.27,.75,.27,D),b(x,1.48+h,z,.9,1.2,.86,"butter"),b(x,2.68+h,z,.44,.56,.4,C)])
    return p


def loom():
    p=[b(8,0,8,14,1,9,W)]
    for x in (2,14):p+= [b(x,1,8,1,14,1,W),b(x,14,8,1.32,1,1.32,G)]
    for y in (2,13):p.append(b(8,y,8,11,.8,1,H))
    for i in range(11):p.append(b(3+i,2.8,8,.15,10.2,.15,I))
    for i,c in enumerate([L,L,J,C,J,V,L]):p.append(b(8,2.8+i*.66,8,10,.62,.28,c))
    p.append(b(8,8,7.78,9,.5,.5,G))
    return p


def pipes():
    p=[b(8,14,8,.6,2,.6,I),b(8,13,8,14,1,1,H)]
    for i,x in enumerate(range(2,15,2)):
        y=2+abs(i-3)*1.7
        p.extend([b(x,11,8,.24,2,.24,I),b(x,y,8,1,11-y,1,J if i%2 else L),
                  b(x-.28,y,7.46,.19,11-y,.12,C),b(x,y-.5,8,1.05,.5,1.05,I)])
    return p


def models():
    parts={"wind_folio":book(),"wind_vane":vane(),"drift_light":beacon(),"augur_font":font(False),
           "augur_font_lit":font(True),"choir_prism":prism(),"still_pool":basin(),"shell":shell(),
           "votives":votives(),"memory_loom":loom(),"ice_pipes":pipes()}
    for s in MARKS:
        for suffix in ("","_lit"):
            parts["wind_"+s+suffix]=[b(8,0,8,16,16,16,{"*":S,"north":"college_gust_"+s+suffix+"!"})]
    return {"college_"+k:model(p,S) for k,p in parts.items()}
