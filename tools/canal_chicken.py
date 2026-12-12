"""Stilt fowl, speckled delta eggs and sunrise custard. Original art by OpenAI Codex (GPT-6)."""
from PIL import Image
from lunar_residents import Atlas,P,bitmap
from martian_art import store,BLUE,CREAM,GOLD
from canal_art import box,paint,FIG,JADE,WHEAT
from lunar_masonry import model
from wayfarer import recipe,discovery
import lunar_groves as kit

P["coral"]=["#482133","#713039","#ac4344","#d15d43","#ef8652","#ffb767","#ffedaf"]
P["lagoon"]=["#172139","#183552","#195572","#187a86","#32a99b","#7be0bb","#e4ffc0"]
P["ochre"]=["#512636","#86352a","#b45a27","#dc892c","#f8bb41","#ffe17b","#fff8bf"]


def bird(blue):
    a=Atlas()
    main,accent=("lagoon","coral") if blue else ("coral","lagoon")
    pal=dict(zip("0123456",P[main]))
    pal.update(zip("abcdefg",P[accent]))
    pal.update(k="#141729",w="#fff5d7",y="#ffc653",o="#df7c28",h="#9c493a",p="#ed5560")

    def mask(d,f,w,h):
        if f=="front":
            bitmap(d,["3445543","45y4y54","6k636k6","kw434wk","kk535kk","3356533","2345432"],pal)
        if f in ("left","right"):
            rows=["4554332","yyy54ed","kkky5ed","wkk45dc","kkk35cb","65434ba","4332232"]
            bitmap(d,rows if f=="right" else [r[::-1] for r in rows],pal)
    def wing(d,f,w,h):
        if f in ("left","right"):
            rows=["3444443322","4554544432","3453435432","e454454432","de65de65ed","bdefcbdefc","abbcaabbba"]
            bitmap(d,rows if f=="right" else [r[::-1] for r in rows],pal)
    def breast(d,f,w,h):
        if f=="front":
            bitmap(d,["22344322","34566543","45355354","34566543","33455433","23444332","22333322","12222221"],pal)
        if f=="back":bitmap(d,["33444433","23deed32","3edccde3","dcbaabcd"],pal)
    def plume(d,f,w,h):
        if f in ("front","back"):bitmap(d,[".yy.","yeey","e44e","d33d","c22c","b11b"],pal)
    def bill(d,f,w,h):
        if f in ("left","right"):bitmap(d,["yyyyy","ooooh","hhkkk"],pal)
        if f=="front":bitmap(d,["yyy","ooo","hkh"],pal)
    def shank(d,f,w,h):
        for y in range(h):d.line((0,y,w-1,y),P["ochre"][2 if y%3==0 else 4])
    a.bone("body",pos=(0,10,0))
    a.part((-4,-4,-5),(8,8,11),main,breast)
    a.bone("neck","body",(0,-1,-4))
    a.part((-2,-6,-2),(4,7,4),main,level=4)
    a.part((-2.5,-2,-2.5),(5,2,5),accent)
    a.bone("head","neck",(0,-6,0))
    a.part((-3.5,-6,-4),(7,7,7),main,mask)
    a.part((-1.5,-2.5,-9),(3,3,5),"ochre",bill)
    a.part((-1,-1,-8.9),(2,2,1),"ochre",level=1)
    a.part((-1,0,-3),(2,2,1),"coral",level=2)
    a.bone("crest","head",(0,-5,1),(-24,0,0))
    a.part((-2,-6,-.5),(4,6,1),accent,plume)
    a.bone("signal","head",(0,-6,-2))
    a.part((-.5,-2,-.5),(1,2,1),"ochre",level=3)
    a.part((-1,-4,-1),(2,2,2),"ochre",level=6)
    a.bone("tail","body",(0,-1,5),(-32,0,0))
    a.part((-3,-1,0),(6,3,6),accent)
    a.part((-1,-1.25,4),(2,2,5),main,level=5)
    for sign,side in [(-1,"right"),(1,"left")]:
        a.bone(side+"Wing","body",(4*sign,-3,-3))
        a.part((-1,0,0),(2,7,10),main,wing)
        a.bone(side,pos=(sign*2.4,13,0))
        a.part((-1,0,-1),(2,5,2),main,level=2)
        a.part((-.5,4,-.5),(1,6,1),"ochre",shank)
        a.part((-1.5,10,-2.5),(3,1,4),"ochre")
    a.finish("canal_chicken_iris" if blue else "canal_chicken")


def eggs():
    for key,p in [("delta_egg",BLUE),("canal_chicken_spawn_egg",FIG)]:
        im=Image.new("RGBA",(16,16))
        paint(im,3,1,"....11.... ...1661... ..167661.. ..176651.. .16766541. .17665541. 1666554431 1655544431 1555444331 1544443321 .14333221. .13322221. ..122221.. ....11....",p)
        paint(im,3,1,".....4.... ...6...... .......... ......4... ....5..... ..7....3.. .....44... .....3.... ..4.....2. ...3..2... .....2....",GOLD if key=="delta_egg" else BLUE)
        store(key,im,"item")
        kit.item(key,flat=True,standalone=True)


def tart():
    # Fluted crust with a sun of cut figs on a deep yellow custard.
    im=Image.new("RGBA",(16,16))
    for y in range(10):
        for x in range(10):
            edge=min(x,9-x,y,9-y)
            col=WHEAT[4+(x+y)%2] if edge==0 else GOLD[5+(x*7+y*3)%3]
            im.putpixel((x,y),col+(255,))
    paint(im,1,1,"...34... ...46... .45..44. .6....6. 34....43 .4.55.5. ...46... ...3....",FIG)
    paint(im,4,4,"56 43",GOLD)
    paint(im,0,10,"5456545654 3334233432 2323232323",WHEAT)
    store("sunrise_tart",im)
    parts=[]
    for x,y,z,w,h,cut,tex,v in [(1,0,1,14,2,2,"dish",14),(3,2,3,10,3,2,"pie",10)]:
        for l,t,r,b in [(cut,0,w-cut,cut),(0,cut,w,w-cut),(cut,w-cut,w-cut,w)]:
            parts.append(box((x+l,y,z+t),(x+r,y+h,z+b),(tex,0,v),(tex,l,t)))
    model("sunrise_tart",dict(dish="canal_dish",pie="sunrise_tart",particle="sunrise_tart"),parts)
    kit.state("sunrise_tart",{"":kit.ref("sunrise_tart")})
    kit.item("sunrise_tart")
    kit.loot("sunrise_tart")


def generate():
    bird(True)
    bird(False)
    eggs()
    tart()
    key="reed_fence_gate"
    kit.fence_gate(key,"quay_rush")
    kit.item(key)
    kit.loot(key)
    for kind in ("block","item"):kit.tags(kind,[key],"fence_gates")
    kit.tags("block",[key],"mineable/axe","blocks_motion_no_leaves")
    recipe(key,["SGS","SGS"],dict(S="#minecraft:stick",G="reed_grain"))
    recipe("sunrise_tart",["FEF","GGG"],dict(F="helix_fig",E="delta_egg",G="reed_grain"),2)
    discovery("delta_egg","sunrise_tart")
    return {"entity.jugcraft.canal_chicken":"Canal Chicken",
            "mars.jugcraft.egg":"A speckled Delta Egg. Use it on solid ground to hatch a chick, or bake a Sunrise Tart.",
            "mars.jugcraft.rest":"This bird can forage again in %s seconds.",
            "mars.jugcraft.chick":"Feed the chick Reed Grain to help it grow.",
            "mars.jugcraft.forage":"Drain a nearby channel and let the bird peck. When its gold crest rises, collect the egg with an empty hand. Breed with Reed Grain.",
            "mars.jugcraft.hatch":"The chick needs clear space above a solid block."}
