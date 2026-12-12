"""Reed skiff, sun charts and tuned strings. Original Jugcraft pixel art by OpenAI Codex (GPT-6)."""
from PIL import Image,ImageDraw
from canal_art import box,paint,WHEAT,TAN
from martian_art import store,BLUE,BROWN,CREAM,INK,GOLD,RUBY
from quay_ware import canvas,finish
from wayfarer import recipe,discovery
import lunar_groves as kit


def hull():
    # Lengthwise bundles, tarred seams, paired lashings and a painted eye.
    im=canvas(BROWN[2])
    for x in range(16):
        for y in range(16):
            p,n=WHEAT,[3,4,5,2,3,4,2,4][y%8]
            if (x*13+y*5)%23<4:n+=1
            if x in (2,3,12,13):p,n=TAN,1+x%2+(y%4==2)
            im.putpixel((x,y),p[n]+(255,))
    store("skiff_hull",im)
    im=canvas(BLUE[1])
    for x in range(16):
        paint(im,x,0,"5 3 2 3 4 2 1 0",BLUE)
        paint(im,x,8,"5 3 2 4 2 1 3 2",RUBY)
        if x%4==0:paint(im,x,8,"7 5 3 2",GOLD)
    paint(im,1,1,"..555... .67776.. 7665566. 65544556 .455554. ...44...",CREAM)
    paint(im,3,2,".00. 0700 0000 .00.",INK)
    paint(im,10,2,"...55 ..575 .575. 575..",GOLD)
    store("skiff_eye",im)
    paper=canvas(CREAM[5])
    paint(paper,0,0,"3445544433 4556656654 4666666664 4666666664 4666666664 4666666664 4666666664 4666666664 4556556654 2334333332",CREAM)
    paint(paper,1,1,"..3..... ..43...5 ...43... ...33... ..43.... .33..333 .43333.. 33......",BLUE)
    paint(paper,1,2,".....3. ....343 ...34443 ....... .3....3",RUBY)
    store("skiff_map",paper)
    textures=dict(h="skiff_hull",e="skiff_eye",p="skiff_map",b="sluice_bronze")
    def plank(x,y,z,r,t,b):
        part=box((x,y,z),(r,t,b),("h",0,0))
        # On the deck, turn the rushes fore and aft.
        for f in ("up","down"):
            part["faces"][f].update(uv=[0,0,b-z,r-x],rotation=90)
        return part
    parts=[plank(3,0,0,13,2,16),plank(1,2,0,15,5,16)]
    for x in (0,14):
        parts.extend([plank(x,5,0,x+2,8,16),box((x,8,0),(x+2,9,16),("e",0,8),("h",0,0))])
    parts.extend([plank(2,5,2,14,7,14),box((3,7,3),(13,7.5,13),("h",0,1),("p",0,0)),
                  plank(3,7.5,3,4,9,13),plank(12,7.5,3,13,9,13),
                  box((9,7.5,10),(11,8.5,12),("b",0,3))])
    finish("reed_chart_deck",textures,parts)
    parts=[plank(3,0,10,13,2,16),plank(1,2,9,15,5,16),plank(0,5,8,16,8,16),
           plank(2,4,4,14,10,8),plank(5,8,1,11,14,4),plank(6,14,1,10,16,5),
           box((1,8,8),(15,9,16),("e",0,8),("h",0,0)),
           box((3,10,4),(13,11,8),("e",0,8),("h",0,0))]
    # Gilded prow with the eye on both cheeks.
    for x in (3,12):
        parts.append(box((x,8,2),(x+1,15,12),("e",0,0),("h",0,0)))
    finish("reed_skiff_prow",textures,parts)


def string():
    im=canvas(BLUE[1])
    for y in range(16):
        paint(im,0,y,"3454",BLUE)
        paint(im,5,y,"65" if y%5 else "43",GOLD)
    paint(im,8,0,"344443 556655 234432 344443 455554 223322",WHEAT)
    paint(im,8,7,"345654 234543 1....1",GOLD)
    store("martian_wind_string",im)
    parts=[]
    for x in (6,9):parts.append(box((x,0,7),(x+1,16,9),("w",5,0)))
    for y in (0,14):parts.append(box((5,y,6),(11,y+2,10),("w",8,7),("w",8,0)))
    parts.append(box((6,6,6),(10,10,10),("w",0,0)))
    model_key="martian_wind_string"
    from lunar_masonry import model
    model(model_key,dict(w=model_key,particle=model_key),parts)
    kit.state(model_key,{"":kit.ref(model_key)})
    kit.item(model_key)
    kit.loot(model_key)


def charts():
    for i,name in enumerate(["water_stair","twin_sails","wind_harp"]):
        im=Image.new("RGBA",(16,16))
        paint(im,1,1,"..11111111111. .1666666666651 17655555555541 16566666666641 .1566666666641 .1566666666641 .1566666666641 .1566666666641 .1566666666641 .1566666666641 .1566666666641 .1555555555551 .1644444444431 ..11111111111.",CREAM)
        symbol=["......55 ......43 ....5543 ....4333 ..554333 ..433333 55433333 23333333",
                ".5....5. .54..45. .543345. .54..45. .5....5. .5....5. 34444443 .233332.",
                "5....... 454..... 4.454... 4.4.454. 4.4.4.45 4.4.4.44 4.4.4.44 34444443"][i]
        paint(im,5,4,symbol,[BLUE,RUBY,INK][i])
        paint(im,3,4,"4 3 2 . 4 . 3 2",BROWN)
        paint(im,10,11,".44. 4654 4533 .22.",[BLUE,RUBY,INK][i])
        store(name+"_chart",im,"item")
        kit.item(name+"_chart",flat=True,standalone=True)


def generate():
    hull()
    string()
    charts()
    kit.tags("block",["reed_chart_deck","reed_skiff_prow","martian_wind_string"],"mineable/axe","blocks_motion_no_leaves")
    recipe("reed_skiff_prow",["G  ","GG "," GG"],dict(G="reed_grain"),2)
    recipe("reed_chart_deck",[" P ","GGG","GGG"],dict(P="#minecraft:paper",G="reed_grain"))
    recipe("martian_wind_string",[" G ","SWS"," G "],dict(G="reed_grain",S="#minecraft:string",W="canal_wave_tile"),3)
    return {
        "mars.jugcraft.model":"The chart market opens on the moored deck just west of the first bridge in a Martian city.",
        "mars.jugcraft.chart_world":"Read this chart on Mars.",
        "mars.jugcraft.chart_empty":"No matching city in this survey. Try again farther away.",
        "mars.jugcraft.chart":"%s • Predicted plaza X %s, Z %s. Travel %s %s and %s %s. Sneak and use to plot another course.",
        **{"mars.jugcraft."+s:s for s in ("west","east","north","south")}
    }
