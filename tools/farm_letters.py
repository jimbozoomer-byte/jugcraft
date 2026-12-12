"""Original Milkglass and canal recipe cards and shared table dishes. OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw
from canal_art import box, paint, WHEAT
from martian_art import store, colors, BLUE, CREAM, RED, GOLD
from lunar_masonry import model
from wayfarer import D, J, save, discovery
import lunar_groves as kit

MINT=colors("172c43 214158 2c5967 287a77 389b79 64bc89 98e8a0 d3ffce")
MILK=colors("392840 604562 855e83 b58396 e7ac9d fbd7ac fff0d1 fffcef")
PLUM=colors("351833 582040 7d2851 a63255 d74357 f56358 ffa977 ffd486")


def letter(key,orchard):
    # Folded parchment, a colored binding, tiny ingredient illustration and wax seal.
    im=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(im)
    ink=MINT if orchard else RED
    d.rectangle((1,2,13,14),fill=CREAM[2],outline=ink[0])
    d.rectangle((2,1,12,12),fill=CREAM[6],outline=ink[0])
    d.line((3,2,11,2),fill=CREAM[7])
    d.line((3,3,3,11),fill=ink[4])
    d.line((4,11,11,11),fill=CREAM[4])
    paint(im,5,8,"3334433 433.334 3344...",CREAM)
    if orchard:
        paint(im,5,3,".65... 2345.. 26442. .332..",PLUM)
        paint(im,8,3,".7. 76. 652",MILK)
    else:
        paint(im,5,3,".5.6.. 6.5.6. 467654 234332",WHEAT)
    paint(im,10,9,".43. 5642 4532 .22. 4.3. 3.2.",ink)
    store(key,im,"item")
    kit.item(key,flat=True,standalone=True)


def dishes(key,orchard):
    # The first map is cut to a twelve-pixel dish with stepped corners.
    # The second reserves individual UV islands for the cut surfaces and rims.
    pot=Image.new("RGBA",(16,16))
    food=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(pot)
    clay=BLUE if orchard else RED
    for inset,color in enumerate([clay[1],clay[6],GOLD[5],clay[3],clay[2]]):
        d.rectangle((inset,inset,11-inset,11-inset),outline=color,fill=color)
    paint(pot,0,12,"565556655565 344344434443 232222322223 111111211111",clay)
    for x in (3,6,9):
        for z in (1,10):
            pot.putpixel((x,z),MILK[7]+(255,))
    parts=[]
    def piece(x,y,z,w,h,depth,side,top):
        parts.append(box((x,y,z),(x+w,y+h,z+depth),side,top,top))
    def dish(x,z,w,depth,h):
        piece(x,0,z,w,h,depth,("pot",0,12),("pot",x-2,z-2))
    dish(3,2,10,12,1 if orchard else 3)
    for x in (2,13):dish(x,3,1,10,1 if orchard else 3)
    if orchard:
        # Three halved, seed-speckled figs. Each has a soft white curl of cheese.
        paint(food,0,0,"2352 3674 4753 3623 2331",PLUM)
        paint(food,5,0,"2432 3753 4654 3763 1322",PLUM)
        paint(food,0,6,"34322 23212 12111",PLUM)
        paint(food,6,6,"6765 5543",MILK)
        paint(food,10,0,"65 47 56",MILK)
        paint(food,10,6,"3442 4663 2364 1232",MINT)
        for i,(x,z) in enumerate([(4,3),(9,4),(6,9)]):
            dep=4 if i==2 else 5
            piece(x,1,z,4,2,dep,("food",0,6),("food",(i%2)*5,0))
            piece(x+1,3,z+1,2,1,2,("food",6,6),("food",10,0))
            piece(x+(2 if i==1 else 0),1,z-1,2,1,1,("food",10,6),("food",11,7))
    else:
        # A broken golden crust exposes dark grains and a ribbon of melted cheese.
        paint(food,0,0,"2354553421 3566735652 4645526763 5653234542 3454675631 2365753642 3564325653 4652366542 3546653421 2234343211",WHEAT)
        paint(food,0,10,"3435554343 5653436554 2332343222",WHEAT)
        for x,z in [(2,3),(7,2),(4,6),(6,7),(3,1)]:
            food.putpixel((x,z),RED[3]+(255,))
            food.putpixel((x+1,z),MINT[3]+(255,))
        piece(3,3,3,10,1,10,("food",0,10),("food",0,0))
        for x,z,w,depth in [(1,1,4,3),(5,5,4,3),(2,6,2,3)]:
            piece(3+x,4,3+z,w,1,depth,("food",x,11),("food",x,z))
        for x in (0,14):piece(x,2,6,2,1,4,("pot",1,13),("pot",1,12))
    store(key+"_pot",pot)
    store(key+"_filling",food)
    model(key,dict(particle=key+"_pot",pot=key+"_pot",food=key+"_filling"),parts)
    kit.item(key)
    kit.state(key,{"":kit.ref(key)})
    kit.loot(key)


def generate():
    for orchard,card,meal,ingredients in [
            (True,"milkglass_recipe_card","crescent_figs",["crescent_cream_wedge","helix_fig","helix_fig"]),
            (False,"canal_recipe_card","sunward_gratin",["sunward_gold_wedge","reed_grain","reed_grain"])]:
        letter(card,orchard)
        dishes(meal,orchard)
        for name,items,count in [(card,[J+card,"minecraft:paper"],2),(meal,[J+i for i in ingredients],1)]:
            save(D/"recipe"/(name+".json"),dict(type="minecraft:crafting_shapeless",
                 category="misc",ingredients=items,result=dict(id=J+name,count=count)))
        discovery(card,card,meal)
    return {
        "mars.jugcraft.fig_recipe":"Milkglass • Split two Helix Figs and share one Crescent Cream Wedge between them. Craft in any order. Add paper to this card to make a second copy.",
        "mars.jugcraft.gratin_recipe":"Canal kitchen • Fold one Sunward Gold Wedge into two Reed Grain. Craft in any order. Add paper to this card to make a second copy.",
    }
