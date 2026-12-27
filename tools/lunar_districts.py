"""Hand-drawn insignia and instruments of the three lunar districts. OpenAI Codex (GPT-6)."""
from PIL import Image, ImageDraw, ImageColor
from lunaryan import A, D, J, M, P, SIDES, box, model, read, save, tag, tile, store, bevel, loot

CITIES = {"bellmarket": ("Bellmarket", "ice"), "milkglass": ("Milkglass Terraces", "gold"),
          "closed_gate": ("The Closed Gate", "red")}
P["red"] = ["#290d29","#5f1938","#9c2441","#e13743","#ff7153","#ffc491","#fff7d5"]
MARKS = {
    "ice": ("....++....","...#++#...","..#++++#..","..+@@@++..","..+@++++..",
            "..++++++..",".++++++++.","##########","....@@....","....++...."),
    "gold": ("....++....","...+@@+...","...#++#...","....++....","++..++..++",
             "+@@.++.@@+","..++++++..","....++....","..#++++#..",".++++++++."),
    "red": ("...++++...","..++..++..",".++....++.",".+..##..+.","++.+@@+.++",
            "++.+@@+.++",".+..##..+.",".++....++.","..++..++..","...++++..."),
}
ROLES = dict(shorehand="Bellwater Shorehand", shellkeeper="Bellwater Shell Keeper", rancher="Milkglass Ranch Hand", charter="Lunaryan Chart Keeper", porter="Lunaryan Air Porter", tuner="Open Chime Tuner",
             dairy="Milkglass Herdkeeper", warden="Pale Warden")
BLOCKS = dict(guild_floor="Guild Parquet",crescent_chime="Crescent Chime Lamp",
              eclipse_beacon="Eclipse Beacon",inspection_west="West Inspection Seal",
              inspection_east="East Inspection Seal",inspection_south="South Inspection Seal",
              customs_ledger="Quarantine Customs Ledger")
ITEMS = dict(customs_reserve="Customs Reserve • EVA Expansion",quarantine_dispatch="Last Dispatch from the Closed Gate")
for key,(name,_) in CITIES.items():
    BLOCKS[key+"_crest"]=name+" Crest"
    BLOCKS[key+"_lift"]=name+" Lift"
    ITEMS[key+"_chart"]=name+" Chart"

TEXT = {k:v[0] for k,v in CITIES.items()} | {
    "shore_tally":"Skiff tally  %s  •  Full loads aboard %s",
    "shore_sell":"I marked the Shell Keeper in the red hat. Show one sample from your hand to sell one matching load for a selenite.",
    "shore_beds":"Bellwater baskets  •  %s ripe, %s growing, %s short of water, %s need seed.",
    "shore_north":"North row, X %s Z %s. See the sparks? Gather with an empty hand. Leave the young shells in place.",
    "shore_south":"South row, X %s Z %s. See the sparks across the slip? Gather with an empty hand.",
    "shore_water":"Keep each basket under water with an open water block beside it.",
    "shore_seed":"Plant a Bellwater Mussel in an empty wet basket. The Shell Keeper sells starters.",
    "shore_growing":"The shells are still growing. When the valves open, come back with an empty hand.",
    "shore_closed":"I need the willow jetty and the basket rows to call the catch.",
    "pens_west":"West pen, by the sparks. %s of %s cows ready, %s calves. Use an Empty Moon Milk Can on the marked cow.",
    "pens_east":"East pen, by the sparks. %s of %s cows ready, %s calves. Use an Empty Moon Milk Can on the marked cow.",
    "pens_wait":"All %s cows are resting. %s calves in the pens. Try an Empty Moon Milk Can again in %s seconds.",
    "pens_calves":"Only calves here, %s in all. Silver Clover helps them grow. Bring an Empty Moon Milk Can when they’re grown.",
    "pens_empty":"Nobody in the pens today. Lead a Moon cow in with Silver Clover. The herdkeepers sell supplies at the east stalls.",
    "danger":"%s below. Pale Wardens enforce quarantine. Keep your suit on. Sneak-use the red lift by the books to accept the risk. You can return at once.",
    "welcome":"%s is open for trade. Keep your suit on. Sneak-use the district lift beside the books to descend.",
    "return":"%s • Sneak-use here to return to the song archive.",
    "no_map":"Read this bearing on a Moon with districts enabled.",
    "far":"No matching court nearby. Try again farther out.",
    "bearing":"%s • Look for a crest near X %s, Z %s (%s blocks). Old terrain can lack a lift. Sneak-use a chart for an untuned court.",
    "locked":"Play the listening court's phrase yourself before taking its second lift.",
    "broken":"The matching lift, crest or archive is missing.",
    "blocked":"Clear a safe standing space beside the other lift.",
    "back":"Back in the archive. Sneak-use the Cantor to return to the surface.",
    "arrive_bellmarket":"Bellmarket • Keep your suit on. Cross west for air and charts, east for the tuner and dairy. Ring the cracked bell on the south stage. The north hall has a public airlock. Sneak-use this lift to leave.",
    "arrive_milkglass":"Milkglass Terraces • Air and charts west of the orchard. Visit the herders to the east and their pens to the south. Take the north steps for the tasting desk and the orbital crew’s order cart. Keep your suit on.",
    "arrive_closed_gate":"Quarantine • Stay by the lift for safe passage back. Stamp the two northern desks and the south checkpoint, then report to the north hall.",
    "off_duty":"This seal only works at its original inspection desk.",
    "stamp_0":"West seal • An empty convoy arrived from the red world. The bells kept ringing inside its hull.",
    "stamp_1":"East seal • The convoy was empty. So who was answering our music?",
    "stamp_2":"South seal • We sent the last families to Milkglass and closed the gate behind them.",
    "need_0":"□ West seal, inside the northwest stall.",
    "need_1":"□ East seal, inside the northeast stall.",
    "need_2":"□ South seal, beneath the striped gallery.",
    "clear":"All three seals. The patrol now grants you passage here. Collect your beacon in the north hall. Take either side stair down to the Keeper.",
    "filed":"Your beacon has already been issued at this hall. Another Closed Gate has its own ledger.",
    "room":"Make room for an Eclipse Beacon, then try the ledger again.",
    "reserve":"Customs issued you an empty reserve. Wear your EVA pack and use the fitting, then charge it with another full cylinder.",
    "wear":"Wear the EVA life pack you want to upgrade, then use this fitting.",
    "fitted":"That pack already has a reserve.",
    "installed":"Reserve fitted. Air %s / 24:00. Each full cylinder adds up to 12 minutes.",
    "dispatch":"Last dispatch • The rhythm repeats once for every shadow crossing the pyramids of Mars. We are keeping the beacon dark. If it answers on its own, leave.",
    "lunaryan_charter_market":"“We draw the Moon from the inside. Take a chart to the surface. The little towers mark our roofs.”",
    "lunaryan_charter_farm":"“See the ring on this chart? That's the quarantine seal. Never take a red lift without a way back.”",
    "lunaryan_tuner_market":"“That southern tower lost its voice on Earthrise. Bring me a fragment from the split bell between its keyboards.”",
    "lunaryan_porter_market":"“I refill empty cylinders. Want to rest? Take charcoal and water up the north steps. Look for the twin tanks on your left.”",
    "lunaryan_porter_farm":"“Even the cheese ages in a suit down here. Trade me an empty cylinder for a fresh fill.”",
    "lunaryan_dairy_market":"“My sister lives at Milkglass. Follow the gold sprout on the stones if you'd like to meet the herd.”",
    "lunaryan_dairy_farm":"“That second heartbeat under the Moon? My calves hear it before I do. All six feet go still.”",
}

def insignia(d,x,y,mat):
    p=P[mat]
    for dy in (1,0):
        for j,row in enumerate(MARKS[mat]):
            for i,c in enumerate(row):
                if c!=".":
                    d.point((x+i,y+j+dy),p[0 if dy else {"#":2,"+":4,"@":6}[c]])

def panel(key,mat,mark=True):
    im,d=tile(key,"night",2)
    g=P["gold"]
    bevel(d,0,0,15,15,"night",4)
    bevel(d,1,1,14,14,mat,3)
    for x in (1,13):
        for y in (1,13):
            d.rectangle((x,y,x+1,y+1),g[2])
            d.point((x,y),g[5])
    if mark:insignia(d,3,3,mat)
    return im,d

def instrument(key,mat):
    im,d=panel(key,mat)
    store(key,im)
    cap=key+"_cap"
    im,d=tile(cap,"night",3)
    for i,c in enumerate((P["night"][1],P["gold"][4],P["gold"][2],P["night"][1],P[mat][3])):
        d.rectangle((i,i,15-i,15-i),outline=c)
    for x in range(5,11):
        d.line((x,6,x,9),P[mat][4+int(x in (6,8))])
    store(cap,im)
    # Recessed luminous dial and bronze lips. A full glyph can be read from each side.
    model(key,[box((1,0,1),(15,3,15),cap),box((3,3,3),(13,13,13),key,full=SIDES,glow=9),
               box((1,13,1),(15,16,15),cap,full=("up",))],key)

def pendant(key,mat):
    im,d=tile(key,"night",2)
    p=P[mat];g=P["gold"]
    for y in range(2,16):
        for x in range(16):
            if x in (2,3,4,11,12,13):d.point((x,y),g[(x+y//7)%4+1])
            if abs(x-7.5)+abs(y-8)<4.1:d.point((x,y),p[6 if y in (7,8) else 4])
    for y in (0,14,15):d.line((0,y,15,y),g[4 if y==14 else 2])
    store(key,im)
    parts=[box((2,0,2),(14,2,14),key,top="night"),box((7,2,7),(9,5,9),"gold"),
           box((6,5,6),(10,11,10),key,glow=15),box((7,11,7),(9,13,9),"gold")]
    for x in (3,11):
        parts.extend([box((x,2,6),(x+2,12,10),key),box((x,12,6),(x+2,15,10),key),
                      box((x,4,3),(x+2,6,13),"gold")])
    parts.extend([box((4,13,6),(12,15,10),key),box((7,15,7),(9,16,9),"gold")])
    model(key,parts,key)

def cube(key):
    save(A/"models/block"/(key+".json"),dict(parent=M+"block/cube_all",textures=dict(all=J+"block/"+key)))

def icon(key,mat,letter=False):
    im=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(im)
    p=P["ivory"]
    d.polygon([(0,4),(5,1),(10,3),(15,0),(15,12),(10,15),(5,13),(0,15)],p[1])
    for x in range(1,15):
        y=3+(abs(x-5)//2 if x<=10 else 2-(x-10)//2)
        d.line((x,y,x,y+9),p[5 if x<5 or x>10 else 3])
        d.point((x,y+9),p[2])
    if letter:
        for y in (6,8,10):d.line((3,y,10,y),p[0])
        d.rectangle((9,9,13,13),P["red"][2]);d.rectangle((10,9,12,11),P["red"][4])
    else:
        d.rectangle((3,3,12,12),P["night"][2]);insignia(d,3,3,mat)
    im.save(A/"textures/item"/(key+".png"))
    save(A/"models/item"/(key+".json"),dict(parent=M+"item/generated",textures=dict(layer0=J+"item/"+key)))

def art():
    for k,(_,mat) in CITIES.items():
        name=k+"_crest"
        store(name,panel(name,mat)[0]);cube(name)
        instrument(k+"_lift",mat)
        icon(k+"_chart",mat)
    icon("quarantine_dispatch","red",True)
    key="customs_reserve"
    im=Image.new("RGBA",(16,16))
    colors={"k":"#201929","s":"#4b4966","i":"#98b9c5","w":"#e1fff2",
            "g":"#bf7130","y":"#ffce59","r":"#ac2a49","p":"#ff6760","b":"#20567f","c":"#66e1ee"}
    rows=["....kk....kk....","...kygk..kygk...","...ksikkkkisk...","..kiwiskksiwik..",
          ".kiwwiissiiwisk.",".kwcciskksiccbk.",".kwcbbsrrsbcbbk.",".kwcbsrpprsbcbk.",
          ".kwcbsrwyrsbcbk.",".kwcbbsggsbcbbk.",".kwiisskksiiisk.",".ksissskksisssk.",
          ".kyygggkkgyyggk.",".ksissskksisssk.","..ksssk..ksssk..","...kkk....kkk..."]
    for y,row in enumerate(rows):
        for x,ch in enumerate(row):
            if ch!=".":im.putpixel((x,y),ImageColor.getcolor(colors[ch],"RGBA"))
    im.save(A/"textures/item"/(key+".png"))
    save(A/"models/item"/(key+".json"),dict(parent=M+"item/generated",textures=dict(layer0=J+"item/"+key)))
    pendant("crescent_chime","ice");pendant("eclipse_beacon","red")
    im,d=tile("parquet","oak",2)
    for y in range(0,16,4):
        d.line((0,y,15,y),P["oak"][1])
        d.line((0,y+1,15,y+1),P["oak"][4])
    for i in range(4):d.line((0,i,i,0),P["gold"][4-i])
    store("guild_floor",im);cube("guild_floor")
    for name,symbol in zip(["inspection_west","inspection_east","inspection_south","customs_ledger"],["<",">","v","book"]):
        im,d=panel(name,"red",False)
        g=P["gold"]
        if symbol=="book":
            for x in (3,8):
                d.rectangle((x,4,x+4,11),P["ivory"][5],g[3])
                for y in (6,8):d.line((x+1,y,x+3,y),P["oak"][2])
        else:
            for i in range(4):
                x,y=(8-i,5+i) if symbol=="<" else (6+i,5+i)
                for v in (y,16-y):
                    u,h=(v,x) if symbol=="v" else (x,v)
                    d.rectangle((u,h,u+1,h+1),g[5]);d.point((u,h+2),P["red"][3])
        store(name,im);cube(name)

def resources():
    path=A/"lang/en_us.json"
    strings=read(path)
    for prefix,table in [("district",TEXT),("block",BLOCKS),("item",ITEMS),("entity",{"lunaryan_"+k:v for k,v in ROLES.items()})]:
        strings.update({prefix+".jugcraft."+k:v for k,v in table.items()})
    save(path,dict(sorted(strings.items())))
    for k in BLOCKS:
        save(A/"blockstates"/(k+".json"),dict(variants={"":dict(model=J+"block/"+k)}))
        loot(k)
    for k in BLOCKS|ITEMS:
        save(A/"items"/(k+".json"),dict(model=dict(type=M+"model",model=J+("item/" if k in ITEMS else "block/")+k)))
    tag("minecraft/tags/block/mineable/pickaxe",[k for k in BLOCKS if k!="guild_floor"])
    tag("minecraft/tags/block/mineable/axe",["guild_floor"])

if __name__=="__main__":
    art()
    resources()
