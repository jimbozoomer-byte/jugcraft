"""Painted earthenware, rush basketry and loom work. Original Jugcraft art by OpenAI Codex (GPT-6)."""
from PIL import Image,ImageDraw
from random import Random
from canal_art import box,paint,JADE,FIG,TAN,WHEAT
from martian_art import BLUE,BROWN,CLAY,CREAM,GOLD,INK,RUBY,store
from lunar_masonry import model
from wayfarer import recipe,discovery
import lunar_groves as kit


def finish(key,maps,parts):
    model(key,dict(maps,particle=next(iter(maps.values()))),parts)
    kit.state(key,{"facing="+d:kit.ref(key,i*90) for i,d in enumerate(["north","east","south","west"])})
    kit.item(key)
    kit.loot(key)


def canvas(p):
    return Image.new("RGBA",(16,16),p+(255,))


def amphora(sea):
    key="sea_amphora" if sea else "sun_amphora"
    p=BLUE if sea else CLAY
    im=canvas(p[2])
    # Main belly, the painted slip catches the light on the left. Each pot has its own device.
    paint(im,0,0,"3456665443 2345665432 2457665432 2456655432 2345554432 2344544321 2234443321 1233433321 1233333221 1223332221",p)
    if sea:
        paint(im,0,1,"..5544.... .66..42... 57..5.3... 6..57.3..4 ...67.4.56 6...45467. 566...57..",CREAM)
    else:
        paint(im,0,1,"....77.... .6......5. ...6554... 7.677544.6 ..655543.. ...5544... .6......4.",GOLD)
    paint(im,0,0,"3445654432",GOLD)
    paint(im,0,8,"3455654432",GOLD)
    paint(im,0,10,"34556543 23445432 34556543 12333321 23454321 12233221",p)
    paint(im,0,11,"45676654",CREAM)
    paint(im,10,0,"556655 411113 410013 310012 311112 344443",p)
    paint(im,10,6,"456654 323432 234432 234432 122321",p)
    paint(im,10,11,"65432 54321 54321 54321 43221",GOLD if sea else BROWN)
    store(key,im)
    top=canvas(p[2])
    for i,col in enumerate([3,5,4,3,3]):
        ImageDraw.Draw(top).rectangle((i,i,9-i,9-i),outline=p[col])
    store(key+"_shoulder",top)
    def part(lo,hi,u,v,cap=None):
        return box(lo,hi,("pot",u,v),cap or ("lid",0,0))
    parts=[part((5,0,5),(11,1,11),10,6),part((4,1,4),(12,3,12),0,13),
           part((3,3,3),(13,11,13),0,1),part((4,11,4),(12,12,12),0,10),
           part((6,12,6),(10,15,10),11,8),part((5,15,5),(11,16,11),10,6,("pot",10,0))]
    for x,outer in [(1,1),(10,14)]:
        parts.extend([part((outer,9,7),(outer+1,14,9),11,11),
                      part((x,13,7),(x+5,14,9),10,11),part((1 if x==1 else 13,9,7),(3 if x==1 else 15,10,9),10,12)])
    finish(key,dict(pot=key,lid=key+"_shoulder"),parts)


def rush():
    rng=Random(7423)
    im=canvas(TAN[1])
    for y in range(16):
        for x in range(16):
            n=([5,4,2,3][(x+y//2*2)%4]+rng.choice([0,0,1])-int(y%2))
            if y in (0,6,12):n=[5,6,5,3][x%4]
            im.putpixel((x,y),WHEAT[n]+(255,))
    store("quay_rush",im)
    for fruit in [False,True]:
        key="helix_fig_basket" if fruit else "reed_grain_basket"
        im=canvas(FIG[1] if fruit else WHEAT[2])
        for i in range(4):
            x=4*i
            if fruit:
                paint(im,x,0,"4663 5754 3543 1232",FIG)
                paint(im,x,4,"4553 5654 4553 2342",FIG)
                paint(im,x,4,[".6.. ..5.","..76 .4..","..4. .56.","64.. .5.."][i],JADE)
            else:
                paint(im,x,0,["6453 5764 3526 2423","3574 4365 6524 2312"][i%2],WHEAT)
                paint(im,x,4,["3473 6254 5642 3436","5744 3256 6523 4645"][i%2],WHEAT)
        store(key,im)
        w=("reed",0,0)
        parts=[box((2,0,3),(14,6,13),("reed",1,1),("goods",0,0)),
               box((1,5,2),(15,7,3),w),box((1,5,13),(15,7,14),w),
               box((1,5,3),(2,7,13),w),box((14,5,3),(15,7,13),w)]
        for i,(x,y,z) in enumerate([(2,5,4),(6,5,3),(10,4,4),(3,5,9),(8,5,9),(6,7,7)]):
            u=4*(i%4)
            parts.append(box((x,y,z),(x+4,y+3,z+4),("goods",u,0),("goods",u,4)))
        finish(key,dict(reed="quay_rush",goods=key),parts)


def textiles():
    im=canvas(INK[0])
    for y in range(16):
        for x in range(16):
            i,j=min(x,15-x),min(y,15-y)
            d=i+j
            p,n=RUBY,3
            if i in (0,1):p,n=INK,2+i
            if i==2 or j==1:p,n=CREAM,5
            if d in (9,12):p,n=GOLD,5
            if d>=10 and d!=12:p,n=BLUE,4
            if d==14 or (j==3 and i%3==0):p,n=CREAM,6
            if j==0:p,n=(BROWN,1) if x%2 else (CREAM,4)
            im.putpixel((x,y),p[n+(x+3*y)%2]+(255,))
    store("woven_delta_mat",im)
    finish("woven_delta_mat",dict(w="woven_delta_mat"),[box((0,0,0),(16,1,16),("w",0,0))])
    im=canvas(WHEAT[1])
    for y in range(16):
        for x in range(16):
            p,n=WHEAT,[5,3,5,4,2][y%5]
            if y in (6,7,9):p,n=BLUE,3+y%2
            if x in (2,13):p,n=BROWN,4+y%2
            im.putpixel((x,y),p[n+(x*7+y*3)%5//4]+(255,))
    store("reed_sunshade",im)
    finish("reed_sunshade",dict(w="reed_sunshade",r="quay_rush"),[
        box((0,6,7),(16,15,8),("w",0,1)),box((0,14,6),(16,16,10),("r",0,0)),
        box((0,5,6),(16,7,9),("w",0,9))])


def generate():
    amphora(True)
    amphora(False)
    rush()
    textiles()
    for k,tile in [("sea_amphora","canal_wave_tile"),("sun_amphora","martian_sun_tile")]:
        recipe(k,[" T ","A A"," A "],dict(T=tile,A="canal_adobe"),2)
    for k,food in [("helix_fig_basket","helix_fig"),("reed_grain_basket","reed_grain")]:
        recipe(k,["FFF","GGG"],dict(F=food,G="reed_grain"))
    recipe("woven_delta_mat",["IRI"],dict(I="indigo_sailcloth",R="madder_sailcloth"),6)
    recipe("reed_sunshade",["GGG"," S "],dict(G="reed_grain",S="#minecraft:string"),2)
    discovery("canal_adobe","sea_amphora","sun_amphora")
    discovery("madder_sailcloth","woven_delta_mat")
