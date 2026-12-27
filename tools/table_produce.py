"""Plated produce and soups for the general serving catalog.

The serving key includes its namespace so these never replace a menu drawing.
See the orchard crates, wild_beetroots, wild_carrots, stuffed_potato, apple_pie_slice,
melon_popsicle, sweet_berry_cookie, glow_berry_custard, mushroom_rice and vegetable_soup
in the owner's farming and food folder. The End violet and spoiled greens are original.
"""
from functools import partial
from menu_kitchen import register
from table_shapes import b, oval
import table_pantry
import table_bakery
import table_sweets
import table_orchard
import table_deli
import table_catch
import table_seafood
import table_butcher
import table_bowls

SWEETS = {"jugcraft:"+n for n in ("peppermint_pinwheel","holidayworks_candy_cane","pocket_candy_cane")}
COOKIES = {
    "minecraft:cookie":"chocolate_chip", "jugcraft:bat_wing_cookie":"bat_wing",
    "jugcraft:gingerbread_cookie":"gingerbread", "jugcraft:ecology_maple_cookie":"maple",
    "jugcraft:pocket_holiday_cookie":"holiday", "jugcraft:jugtania_mana_cookie":"mana",
}
MODELS, PAINT, IDS = {}, {}, {}
COLORS = {
    "apple":"941d28 c52722 e64529 ff894c", "blush":"b23624 e95623 fa7d32 ffb861",
    "stem":"4b2816 613813 885323 b68138", "gold":"b16104 e59a02 ffcd16 fff07a",
    "magic":"843eb4 be68db e49cee ffe1f7", "violet":"55385f 815781 aa78ad d3a1d0",
    "plum":"452247 653560 894477 b36592", "beet":"6d1631 9f1d40 c82e53 e75976",
    "berry":"721331 a51736 dc2743 fc6963", "melon":"b62b2a dd3c36 f7524a ff8a68",
    "peel":"18512e 337a2c 64ab34 aed957", "pith":"7bab35 b4d155 d8e687 edefbc",
    "pip":"341a1b 462423 632a23 96382c", "sprout":"476722 6a8a20 8db639 b8db4b",
    "spoil":"546032 777830 959634 b9b84d", "butter":"d28a22 eeb83d f6cf5b fde684",
    "sugar":"b4a79a d5c6b2 e8dfcc f7eed5", "cap":"704027 915634 b27242 d09762",
    "broth":"985332 b86b35 da924c f4bf6c", "beet_soup":"801d38 aa2039 cf2a42 f15458",
    "stew":"754222 965623 b4772f d99742", "dark_broth":"644327 7c5230 a66f32 c99b41",
    "crust":"763c17 a55a19 d28b2c f6b644", "eye":"742037 a32448 c33054 ec6678",
}
SIDES = {
    "apple":("23221232","22212211","11110011"),"gold":("22322232","21222212","10111101"),
    "beet":("23222212","21221221","01111011"),"violet":("22122232","21112112","01101110"),
    "berry":("232122","112111"),"melon":("32322212","22212222"),
    "peel":("22232212","10110111"),"crust":("22232221","22212112","11100111"),
    "cap":("23222221","21221211"),"spoil":("21122231","11010111"),
}


def serve(item,cook,dish="glazed_plate",**kw):
    if ":" not in item:
        item = "minecraft:"+item
    key = "serving_"+item.replace(":","_")
    assert item not in IDS
    IDS[item] = key
    register(key,cook,dish,collection=(MODELS,PAINT,COLORS,SIDES),**kw)


def apple(skin,magic=False):
    # Two higher shoulders make a distinct hollow around the stalk.
    out = oval(skin,5,5,11,11,1.5,2.42)
    out += oval(skin,4,4,12,12,2.42,5.76,1.5)
    out += oval(skin,4.52,4.66,11.48,11.34,5.76,6.61,.86)
    for x in (5.13,8.62):
        out += oval(skin,x,5.5,x+2.25,10.5,6.61,7.07,.48)
    out += [b("stem",7.77,7.52,8.33,8.14,6.61,8.2),
            b("leaf",6.14,7,7.78,8.22,7.58,7.98),b("leaf",5.37,7.32,6.14,8.21,7.92,8.34)]
    if magic:
        # Inlaid crosses on the fruit keep the enchanted version readable without particles.
        for x,z in ((6,3.91),(9.5,12)):
            out += [b("magic",x-.19,z,x+.19,z+.09,3.56,5.37),b("magic",x-.78,z,x+.78,z+.09,4.24,4.63)]
        out += [b("magic",9,6,10,7,7.07,7.18)]
    return out


serve("apple",partial(apple,"apple"),"wood_plate",marks=[("apple",3,[(5,6),(6,6),(5,7)])])
serve("golden_apple",partial(apple,"gold"),marks=[("gold",3,[(6,6),(5,7),(6,7)])])
serve("enchanted_golden_apple",partial(apple,"gold",True),marks=[("magic",3,[(9,6),(10,7),(9,8)])])


def melon():
    # A standing rind, cream pith and a stair-stepped arch of seeded flesh.
    out = [b("peel",4,6.6,12,9.4,1.5,2.38),b("pith",4,6.69,12,9.31,2.38,3.04),
           b("melon",4,6.76,12,9.24,3.04,4.24),b("melon",5,6.76,11,9.24,4.24,5.18),
           b("melon",6,6.76,10,9.24,5.18,5.95)]
    for z in (6.67,9.24):
        for x,y in ((5.48,3.63),(7.41,4.48),(9.89,3.72)):
            out.append(b("pip",x,z,x+.49,z+.09,y,y+.49))
    return out


serve("melon_slice",melon,"wood_plate")


def cluster(mat):
    out = []
    for x,z,y,s in ((5.57,6.83,1.5,1.36),(8.34,6,1.5,1.34),(10.48,7.88,1.5,1.22),
                    (6.92,9.48,1.5,1.38),(9.62,10.18,1.5,1.17),(7.92,7.91,3.58,1.41)):
        out += oval(mat,x-s,z-s,x+s,z+s,y,y+2.08,.57)
        out.append(b(mat,x-.67,z-.64,x+.67,z+.64,y+2.08,y+2.4))
    out += [b("leaf",7.51,7.51,8.61,8.45,5.98,6.32),b("leaf",8.61,7,10.56,8.49,6.04,6.44),
            b("herb",6.13,7.36,7.51,8.21,6.04,6.41)]
    return out


serve("sweet_berries",partial(cluster,"berry"),"wood_plate",marks=[("berry",3,[(5,6),(8,5),(6,9),(10,7)])])
serve("glow_berries",partial(cluster,"glow"),marks=[("glow",3,[(5,6),(8,5),(6,9),(10,7),(9,10)])])


def carrot(skin):
    out = [b(skin,3.61,7.51,5.14,8.46,1.5,2.46),b(skin,5.14,7,7,9,1.5,3.22),
           b(skin,7,6.51,9,9.49,1.5,4.04),b(skin,9,6.12,10.62,9.88,1.5,4.84),
           b(skin,10.62,6.65,11.31,9.35,1.82,4.47),
           b("leaf",11.31,7.31,12.87,8.56,2.74,3.88),b("leaf",11.65,8.56,12.82,10.07,3,3.62),
           b("herb",11.53,5.84,12.59,7.31,3.03,3.83),b("sprout",11.72,7.4,12.73,8.23,3.88,4.9)]
    return out


for name,skin in (("carrot","carrot"),("golden_carrot","gold")):
    serve(name,partial(carrot,skin),marks=[(skin,1,[(6,7),(8,8),(9,6)]),(skin,3,[(7,7),(9,7)])])


def beet():
    out = oval("beet",5,5.14,10.74,10.86,1.5,4.67)
    out += oval("beet",5.83,6,10.01,10,4.67,5.36,.73)
    out += [b("beet",4,7.45,5,8.48,1.5,2.49),b("beet",3.43,8,4,9,1.5,2.02),
            b("beet",10,7.31,11.37,8.42,4.67,5.09),b("herb",11.37,7.05,12.37,8.79,4.67,5.28),
            b("leaf",10.67,5.27,12.51,7.05,5.04,5.57),b("leaf",11.21,8.79,12.78,10.54,4.87,5.38)]
    return out


serve("beetroot",beet,"wood_plate",marks=[("beet",3,[(6,6),(7,6),(6,7)])])


def potato(kind):
    skin = "spoil" if kind=="bad" else "potato"
    out = oval(skin,4,5,12,11,1.5,4.36,1.21)+oval(skin,5,5.69,10.86,10.29,4.36,5.07,.89)
    if kind=="bad":
        out += [b("sprout",6,7,7.21,8.31,5.07,5.82),b("sprout",5.42,7,6.4,7.68,5.82,6.43),
                b("spoil",9.41,8.72,10.24,9.47,5.07,5.69)]
    if kind=="baked":
        out += oval("mash",5.32,6.44,10.61,9.42,5.07,5.52,.68)
        out += [b("butter",7,7,9,8.73,5.52,6.04),b("mash",6.19,8.72,7,9.28,5.52,5.94)]
    return out


serve("potato",partial(potato,"plain"),marks=[("potato",0,[(6,7),(9,9),(10,6)])])
serve("poisonous_potato",partial(potato,"bad"),marks=[("spoil",0,[(8,7),(9,8),(5,9)])])
serve("baked_potato",partial(potato,"baked"))


def loaf():
    out = oval("crust",3.45,5.42,12.55,10.58,1.5,3.54,1.16)
    out += oval("crust",3.82,5.69,12.18,10.31,3.54,4.47,.93)
    for x,w in ((4.5,1.37),(6.41,1.32),(8.37,1.3),(10.28,1.29)):
        out.append(b("crust",x,6.49,x+w,9.51,4.47,5.02))
    for x in (5.87,7.73,9.67):
        out.append(b("crumb",x,6.89,x+.54,9.11,4.47,4.68))
    return out


serve("bread",loaf,marks=[("crumb",2,[(6,7),(6,8),(8,6),(8,7),(8,8),(10,7),(10,8)]),
                         ("crust",1,[(5,9),(7,9),(9,9)])])


def chorus():
    out = oval("plum",5,5,11,11,1.5,4.77)
    for x,z,h in ((5,5,5.25),(8.18,5.22,6.14),(5.19,8.35,5.64),(8.37,8.35,5.13)):
        out += oval("violet",x,z,x+2.66,z+2.66,3.17,h,.53)
        out.append(b("sugar",x+.91,z+.91,x+1.72,z+1.72,h,h+.31))
    out.append(b("plum",7.55,7.27,8.1,7.89,4.77,6.49))
    return out


serve("chorus_fruit",chorus,"wood_plate")
serve("dried_kelp",lambda:[b("kelp",4,5,11,11,1.5,1.88),b("kelp",5,4,12,10,1.88,2.29),
                           b("kelp",4,6,11,12,2.29,2.71),b("herb",4,5,5,11,2.71,3.11)],
      marks=[("kelp",3,[(6,7),(7,8),(6,10),(9,9),(8,9)])])


def mushroom(x,z,red=False):
    mat = "tomato" if red else "cap"
    out = [b("sugar",x+.67,z+.6,x+1.39,z+1.44,4.35,4.94)]
    out += oval(mat,x,z,x+2.16,z+2.07,4.94,5.61,.48)
    out.append(b(mat,x+.51,z+.48,x+1.66,z+1.59,5.61,5.99))
    if red:
        out.append(b("sugar",x+.74,z+.79,x+1.22,z+1.19,5.99,6.09))
    return out


def fungi(odd):
    out = mushroom(5.31,5.61)+mushroom(8.27,7.72,True)
    out += [b("cap",5.56,9.07,7.26,10.12,4.35,4.87),b("sugar",6.13,8.39,6.83,9.07,4.35,4.81),
            b("herb",8.31,5.48,9.23,6.33,4.35,4.58)]
    if odd:
        for x,z in ((6.98,8),(8.03,10.33),(9.74,5.79)):
            out.append(b("violet",x,z,x+.64,z+.65,4.35,4.78))
        out.append(b("sprout",7.41,7.36,8.31,8.09,4.35,4.84))
    return out


def broth(item,liquid,food):
    serve(item,food,fill=liquid,patterns={liquid:("221222","212233","222322","332221","221212")})


broth("mushroom_stew","broth",partial(fungi,False))
broth("suspicious_stew","dark_broth",partial(fungi,True))
broth("beetroot_soup","beet_soup",lambda:[
    b("beet",5.17,5.9,7.14,7.57,4.35,5.09),b("beet",8.91,8.68,10.43,10.41,4.35,4.92),
    b("beet",6.2,9,7.54,10.61,4.35,4.88),b("sugar",7.36,6.94,8.55,8.72,4.35,4.61),
    b("sugar",8.55,6.44,9.73,7.37,4.35,4.59),b("herb",7.64,7.28,8.39,8.34,4.61,4.97)])
broth("rabbit_stew","stew",lambda:[
    b("chicken",5.21,6.25,7.54,8.23,4.35,5.53),b("bone",4.74,6.76,5.21,7.61,4.35,5.03),
    b("chicken",8.58,8.35,10.27,9.91,4.35,5.15),b("carrot",8.73,5.47,9.96,6.64,4.35,4.86),
    b("mash",6.43,9.37,8.01,10.73,4.35,5.1),b("herb",7.76,7.13,8.6,7.9,4.35,4.63)])



# Butcher counter. The owner drawings minced_beef, beef_patty, ham, mutton_chops,
# cooked_mutton_chops, chicken_cuts and cooked_chicken_cuts distinguish pink seams,
# pale fat caps, exposed bones and the dark brown edges of a cooked cut.
COLORS.update({
    "beef":"631327 941831 bf2b38 e95150", "suet":"c27871 e4a595 f4c6b3 fddccc",
    "sear":"39211c 49241c 612e21 83432c", "roast":"612e19 89441f b1662e d99446",
    "raw_bird":"a64a41 ce7167 ed9889 fbb8a5", "rabbit":"964041 c0645e e78879 f29e8a",
    "rot":"503126 714532 92543b b9764f",
})
SIDES.update({"beef":("22232212","11211121","00110110"),"roast":("23222212","12211221","01110111"),
              "raw_bird":("32322232","22211221","11011101"),"suet":("322223","212112")})


def steak(done):
    meat,edge = ("lamb","sear") if done else ("beef","suet")
    out = oval(meat,4,4.52,9.75,11.7,1.5,3.69,1.14)
    out += oval(meat,8.62,5.36,12.19,10.01,1.5,3.36,.72)
    out += [b(edge,4.02,6.11,4.49,10.04,3.69,3.89),b(edge,4.49,9.28,5.16,10.54,3.69,3.89)]
    if done:
        out += [b("sear",x,5.96,x+.48,9.34,3.69,3.78) for x in (5.72,7.18,8.64)]
    else:
        out += [b("suet",8.06,7.45,8.72,8.34,3.69,3.8),b("suet",8.72,7,9.47,7.56,3.69,3.8),
                b("suet",5.16,10.54,7.27,11.4,3.69,3.89)]
    return out


def pork(done):
    meat,fat = ("roast","mash") if done else ("ham","suet")
    out = oval(meat,4.42,4.61,11.63,10.84,1.5,3.31,1.04)
    out += [b(fat,5.46,10.14,10.59,11.42,1.5,3.42),b(fat,4.49,9.73,5.46,10.42,1.5,3.37),
            b("bone",8.26,5.91,9.82,7.33,3.31,3.41)]
    if done:
        out += [b("sear",5.8,6.06,6.32,9.36,3.31,3.46),b("sear",7.13,6.26,7.67,9.57,3.31,3.46)]
    return out


def mutton(done):
    meat = "lamb" if done else "beef"
    out = oval(meat,4,5.23,9.61,10.77,1.5,3.87,1.01)
    out += [b("bone",9.61,7.45,11.82,8.55,2.13,3.15),b("bone",11.82,7,12.72,9,1.93,3.44),
            b("bone",6,7.14,7.58,8.62,3.87,4.05),
            b("sear" if done else "suet",4.29,6.52,4.93,9.22,3.87,4)]
    return out


def bird(done):
    meat = "chicken" if done else "raw_bird"
    out = oval(meat,5.09,4.11,10.91,10.25,1.5,4.51,1.09)
    out += oval(meat,5.69,4.76,10.31,9.44,4.51,5.41,.83)
    for x in (4.22,9.36):
        out += oval(meat,x,8.11,x+2.42,11.31,1.5,3.74,.5)
        out += [b("bone",x+.82,11.31,x+1.6,12.04,2.05,2.81),
                b("bone",x+.54,12.04,x+1.88,12.81,1.91,3.01)]
    for x in (4.34,10.91):
        out.append(b("roast" if done else "suet",x,5.81,x+.75,7.85,1.5,3.09))
    return out


def rabbit(done):
    meat = "roast" if done else "rabbit"
    out = oval(meat,4.62,6.32,10.81,9.68,1.5,4.02,.68)
    for z in (4.29,9.38):
        out += oval(meat,4.21,z,7.41,z+2.33,1.5,3.21,.53)
        out += [b(meat,7.41,z+.66,9.12,z+1.67,1.5,2.69),b("bone",9.12,z+.81,10.07,z+1.52,1.78,2.43)]
    out += [b(meat,10.81,7.24,12.09,8.76,1.5,3.04)]
    return out


for item,cook in (("beef",steak),("porkchop",pork),("mutton",mutton),("chicken",bird),("rabbit",rabbit)):
    for done in (False,True):
        detail = {
            "beef":[("sear",1,[(6,6),(6,7),(6,8),(8,7),(8,8),(8,9)])] if done else
                   [("suet",2,[(5,9),(5,10),(6,10),(8,7),(9,6)]),("beef",3,[(6,5),(7,5)])],
            "porkchop":[("bone",2,[(8,6),(9,6)]),("sear" if done else "suet",1,[(6,7),(6,8),(7,9)])],
            "mutton":[("bone",3,[(6,7),(7,7),(6,8)]),("lamb" if done else "beef",1,[(8,8),(7,9)])],
            "chicken":[("chicken" if done else "raw_bird",3,[(6,6),(7,5),(8,5)]),
                       ("roast" if done else "suet",1,[(6,9),(9,9),(9,10),(6,10)])],
            "rabbit":[("roast" if done else "rabbit",3,[(5,5),(6,7),(7,7),(5,10)])],
        }
        serve(("cooked_" if done else "")+item,partial(cook,done),"glazed_plate" if done else "wood_plate",
              marks=detail[item])


serve("rotten_flesh",lambda:[b("rot",4,6,9,10,1.5,3.22),b("rot",9,7,11,11,1.5,2.77),
                            b("rot",11,9,12,11,1.5,2.36),b("rot",5,5,8,6,1.5,3.22),
                            b("spoil",6,6,7,8,3.22,3.64),b("spoil",7,8,8,9,3.22,3.53),
                            b("spoil",9,9,10,10,2.77,3.19)],"wood_plate")
serve("spider_eye",lambda:oval("eye",5,5,11,11,1.5,4.62,1.22)+oval("eye",6,6,10,10,4.62,5.31,.77)+[
    b("plum",7,6.41,9,9.71,5.31,5.5),b("sugar",7,6.71,7.84,7.56,5.5,5.6),
    b("beet",11,7.37,12,8.54,1.5,2.57),b("beet",12,8,12.59,9.21,1.5,2.02)])



# cod_slice, salmon_slice, cooked_cod_slice, cooked_salmon_slice and grilled_salmon
# inform the flesh and skin. The tropical bands and puffer spines are original.
COLORS.update({"ocean":"22425b 356783 5b9ca6 90c4be","trout":"80262d b63337 e8493c f58057",
               "fin":"735435 987446 bda66d e0c889","honey":"ad510a d97707 ffab10 ffda57",
               "cork":"754927 9d6939 bc8953 dba868"})


def fish(kind):
    salmon = kind=="salmon"
    tropical = kind=="tropical_fish"
    flank = "trout" if salmon else "carrot" if tropical else "fin"
    back = "skin" if salmon else "carrot" if tropical else "ocean"
    tail = "carrot" if tropical else "skin" if salmon else "fin"
    # Side-on fish, splayed tail, tapering snout and a dark eye on both cheeks.
    out = [b(flank,5.48,6.73,10.77,9.27,1.5,4.88),b(back,6,6.76,10.25,9.24,4.88,5.41),
           b("sugar",6.06,6.61,10.31,9.39,1.5,2.12),b(flank,10.77,7.06,12.12,8.94,2.03,4.26),
           b(flank,4.62,7.42,5.48,8.58,2.74,3.94),b(tail,3.49,7.67,4.62,8.33,1.87,4.82),
           b(back,7.03,7.72,8.67,8.28,5.41,6.06)]
    for z in (6.61,9.27):
        out += [b("sugar",9.42,z,10.47,z+.12,3.32,4.39),b("pip",9.83,z-.04 if z<8 else z+.12,
                 10.42,z if z<8 else z+.16,3.63,4.21)]
        if tropical:
            for x in (5.87,8.12):
                out.append(b("sugar",x,z,x+.81,z+.12,2.13,4.87))
        else:
            out.append(b(back,7.18,z,8.48,z+.12,2.73,3.36))
    if tropical:
        for x in (5.87,8.12):
            out.append(b("sugar",x,6.78,x+.81,9.22,5.41,5.52))
    return out


for kind in ("salmon","cod","tropical_fish"):
    serve(kind,partial(fish,kind),"wood_plate")


def puffer():
    out = oval("gold",5.21,5.12,10.79,10.88,1.5,5.64,.89)
    out += oval("butter",6,6,10,10,5.64,6.36,.61)
    out += [b("fin",3.8,7.54,5.21,8.46,2.67,4.44),b("fin",10.79,7.34,11.45,8.66,2.62,3.24)]
    for z in (5.01,10.88):
        out += [b("sugar",8.63,z,9.71,z+.11,3.49,4.63),b("pip",9.04,z-.06 if z<8 else z+.11,
                9.61,z if z<8 else z+.17,3.84,4.39)]
    for x,z in ((6.43,6.67),(8.94,7.18),(7.52,9.13)):
        out.append(b("fin",x,z,x+.53,z+.53,6.36,7.23))
    for z in (4.44,10.88):
        for x in (6.37,7.52):
            out.append(b("fin",x,z,x+.49,z+.68,4.62,5.12))
    return out


serve("pufferfish",puffer,"wood_plate")


def fillet(salmon):
    flesh = "salmon" if salmon else "cod"
    out = oval("skin",4,5,12,11,1.5,1.92)
    out += oval(flesh,4.13,5.13,11.87,10.87,1.92,3.29)
    for i in range(3):
        x = 5.21+i*1.82
        out += [b("sugar" if salmon else "roast",x,5.61,x+.33,8,3.29,3.43),
                b("sugar" if salmon else "roast",x+.33,8,x+.66,10.31,3.29,3.43)]
    return out


for item,red in (("cooked_cod",False),("cooked_salmon",True)):
    serve(item,partial(fillet,red),marks=[("sugar" if red else "roast",2,
          [(5,6),(5,7),(6,8),(6,9),(7,6),(7,7),(8,8),(8,9),(9,6),(9,7),(10,8),(10,9)])])


def honey():
    # A squat bottle with clear blue edges, an amber fill line, a cork and two reflected glints.
    out = [b("glass",6,5,10,11,0,.55),b("glass",5,6,6,10,0,.55),b("glass",10,6,11,10,0,.55)]
    out += oval("honey",5,5,11,11,.55,5.31)
    out += oval("glass",5,5,11,11,5.31,5.88)
    out += oval("glass",5.83,5.83,10.17,10.17,5.88,6.47,.7)
    out += [b("glass",6.74,6.74,9.26,9.26,6.47,7.62),b("glass",6.21,6.21,9.79,9.79,7.62,8.44),
            b("cork",6.89,6.89,9.11,9.11,8.44,9.38)]
    for z in (4.89,11):
        out += [b("sugar",6.23,z,6.66,z+.11,2.72,4.82),b("sugar",6.23,z,6.66,z+.11,1.93,2.31)]
    return out


serve("honey_bottle",honey,"stand")

# Keep every namespaced serving in one catalog for the model and texture writers.
table_pantry.install(serve,COLORS,SIDES)
table_bakery.install(serve,COLORS,SIDES)
table_sweets.install(serve,COLORS,SIDES)
table_orchard.install(serve,COLORS,SIDES)
table_deli.install(serve,COLORS,SIDES)
table_catch.install(serve,COLORS,SIDES)
table_seafood.install(serve,COLORS,SIDES)
table_butcher.install(serve,COLORS,SIDES)
table_bowls.install(serve,COLORS,SIDES)


# Produce from the Moon, Mars, the Belt and the Venus sky farms. Each plate takes
# its palette from the harvest sprite. Irregular skin, seeds and crumbs live in
# the paint so that the cuts and stems can carry the silhouette.
COLORS.update({
    "moonpeel": "986080 c97887 ffb786 ffda9a", "moonleaf": "415170 61879a 86a8ac a5c6b9",
    "starpip": "bc6462 eda980 fff1c6 fffff4", "fig": "732343 9e2752 e84569 ff7075",
    "helix": "17403c 15564b 216f58 37875c", "sunfig": "7d2736 b54428 eb6926 ffd44b",
    "enamel": "262049 353572 355898 2694ac", "amber": "b05625 e89e3a f8c362 fff3ad",
    "date": "391934 672437 9d3830 ce792c", "root": "703c55 924d5b cc7f72 e49d82",
    "shoot": "30434b 405758 748b78 97a288", "gill": "604964 805b79 b59baa cdb7bd",
    "stipe": "433039 664545 945a43 bb834e", "orchid": "365e62 487c74 659680 bbd4a3",
    "juice": "824052 cc6c3f f7af53 ffce73",
    "dawnpeel": "844441 c9823f fac967 ffe6a3", "dawnleaf": "163349 276c71 49ac88 c2df80",
})
SIDES.update({
    "moonpeel": ("22232212","22122221","11112111"), "fig": ("21232212","12121222","11011111"),
    "sunfig": ("32223221","23222121","10111011"), "root": ("22122212","12110111","11101011"),
    "amber": ("23232222","21222121"), "date": ("11011101","12221212"),
    "dawnpeel": ("22232221","22332222","22222212","11121110"), "dawnleaf": ("22322212","11211101"),
    "gill": ("22322232","11212121"), "juice": ("32322232","22221222","12111211"),
})


def dawn_drop():
    # The tapered fruit has a bent green sprig and a glint on its left shoulder.
    return [
        *oval("dawnpeel", 5, 5, 11, 11, 1.5, 2.5),
        *oval("dawnpeel", 4, 4, 12, 12, 2.5, 5.75, 1.5),
        *oval("dawnpeel", 5, 5, 11, 11, 5.75, 7.25),
        *oval("dawnpeel", 6, 6, 10, 10, 7.25, 8.25),
        b("dawnleaf", 7.5, 7.5, 8.5, 8.5, 8.25, 9.75),
        b("dawnleaf", 8, 7.5, 9, 8.5, 9.75, 10.5),
        b("dawnleaf", 5, 7, 7.5, 9, 8.5, 9.25),
        b("dawnleaf", 4, 7.5, 5, 8.5, 8.5, 9.25),
    ]


def moon_pear():
    return [
        *oval("moonpeel", 4, 5, 10.5, 12, 1.5, 2.4, 1.3),
        *oval("moonpeel", 3.5, 4.5, 11, 12.5, 2.4, 5.5, 1.5),
        *oval("moonpeel", 4.5, 5.5, 10.5, 11.5, 5.5, 6.8),
        *oval("moonpeel", 5.75, 6, 9.75, 10, 6.8, 8.4, .75),
        b("stem", 7.5, 7, 8.25, 8, 8.4, 10),
        b("moonleaf", 8.25, 6.5, 11.25, 8.5, 9, 9.4),
        b("moonleaf", 11.25, 6.75, 12, 7.75, 9, 9.4),
    ]


def helix_fig():
    # Two ridged halves with offset, curling sepals.
    out = []
    for x, z in ((3, 4.5), (8, 6)):
        out += oval("fig", x, z, x+5, z+6, 1.5, 4.5, 1)
        out += oval("fig", x+.5, z+.5, x+4.5, z+5.5, 4.5, 5.5, .75)
        out += [b("helix", x+1, z+1, x+4, z+2, 5.5, 6),
                b("helix", x+1, z+2, x+2, z+4, 5.5, 6.4)]
    return out


def glass_fig():
    return [
        *oval("enamel", 4, 4, 12, 12, 1.5, 2.75, 1.5),
        *oval("sunfig", 4, 4, 12, 12, 2.75, 4.25, 1.5),
        *oval("amber", 5, 5, 11, 11, 4.25, 4.65, 1),
        *oval("sunfig", 6, 6, 10, 10, 4.65, 5, 1),
    ]


def date_square():
    return [b("amber", 4, 4, 12, 12, 1.5, 2.4), b("date", 4, 4, 12, 12, 2.4, 3.75),
            b("amber", 4, 4, 12, 12, 3.75, 4.75), b("amber", 9, 3, 10.5, 4, 1.5, 1.9),
            b("amber", 5, 12, 6, 13, 1.5, 2)]


def tether_root():
    return [
        *oval("root", 6, 5, 12, 11, 1.5, 5.25, 1),
        b("root", 4, 7, 6, 10, 1.5, 3.75), b("root", 2.5, 8, 4, 9.5, 1.5, 2.5),
        b("shoot", 11, 6, 12, 8, 5.25, 6.5), b("shoot", 12, 4.5, 13, 7, 6, 7),
        b("shoot", 10, 4, 12, 6, 6.5, 7.5),
    ]


def mica_fan():
    return [
        b("stipe", 6, 7, 10, 12, 1.5, 3), b("stipe", 5, 6, 11, 9, 3, 3.75),
        b("gill", 4, 4, 12, 9, 3.75, 4.75), b("gill", 5, 3, 11, 4, 3.75, 4.75),
        b("gill", 2.75, 5, 4, 8, 3.75, 4.75), b("gill", 12, 5, 13.25, 8, 3.75, 4.75),
        b("gill", 6, 9, 10, 10, 3.75, 4.75),
    ]


def orchid_nectar():
    return [
        *oval("orchid", 5, 5, 11, 11, 0, .75), *oval("juice", 5, 5, 11, 11, .75, 5.25),
        *oval("orchid", 5, 5, 11, 11, 5.25, 6), *oval("orchid", 6, 6, 10, 10, 6, 7.75, .75),
        b("cork", 6.75, 6.75, 9.25, 9.25, 7.75, 8.75), b("juice", 7, 4.75, 9, 5, 5, 6.5),
        b("starpip", 6, 4.9, 6.75, 5, 3, 4.75),
    ]


serve("jugcraft:moon_pear", moon_pear, "wood_plate", patterns={"moonpeel": ("222122","232222","222223","212222")})
serve("jugcraft:helix_fig", helix_fig, patterns={"fig": ("122221","212212","232232","212212")})
serve("jugcraft:glass_fig", glass_fig, patterns={"sunfig": ("2322","3123","2312","3223")})
serve("jugcraft:glazier_date_square", date_square, "wood_plate", patterns={"amber": ("223121","322232","212322","223223")})
serve("jugcraft:tether_root", tether_root, patterns={"root": ("122212","212221","222132","232212")})
serve("jugcraft:mica_fan", mica_fan, "wood_plate", patterns={"gill": ("32123212","23122312","12321232","11231231")})
serve("jugcraft:orchid_nectar", orchid_nectar, "stand")
serve("jugcraft:dawn_drop", dawn_drop, patterns={"dawnpeel": ("221222","222223","232222","122221")},
      marks=(("dawnpeel", 3, [(5, 6), (6, 5), (6, 6), (6, 7), (7, 6)]),))
