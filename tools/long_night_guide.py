"""Build an offline expedition guide from actual Minecraft captures and the shipped recipes.

Supply screenshot directories in capture order. Later shots with the same name win.
The guide contains no web requests or player data.
"""
import argparse
import base64
from io import BytesIO
import json
from pathlib import Path
import re

from PIL import Image
import hollow_keepsakes as decor
import hollow_registry as reg
import hollow_treasury as treasury
import krampus_data as data

ROOT=Path(__file__).resolve().parents[1]/"src/main/resources"
ASSETS=ROOT/"assets/jugcraft"
LANG=json.loads((ASSETS/"lang/en_us.json").read_bytes())
HOUSES={
    "theatre":("Sugarplum Theatre","Pink fanlights and a sugar rose above the door","The Sugarplum Diva marks three overlapping petals around a player. Leave the flower together before the third beat.","A Glass Sugar Rose makes the slippers. Look upstairs for the second cache."),
    "fort":("Clockwork Fort","Red turrets and a great parade clock","The Tin Regent draws two crossing lanes through your position. Step diagonally into a gap. A hit can throw you back.","A Winding Key makes the pocket watch. Check the upper floor for the pay chest."),
    "waxworks":("Hollow Waxworks","Copper gables and enormous burning candles","The Candle Miser marks the floor around you and the choir leader. Get outside both circles. Each successful hit heals the Miser.","A Living Wick makes the lantern. Search the gallery above the candle benches."),
    "depot":("Crooked Depot","A striped loading hall and boots in a chimney","Counterfeit Claus marks several players and throws extra circles around the first. Spread out, then move away from the parcels.","A Counterfeit Stamp makes the feast hamper. Look above the sorting floor for the hidden barrel."),
}
STOPS=[
    ("misfit_post","post","Misfit Post","The little red letter office","Start here for Stolen Ribbons, supplies, Black Marks and a local souvenir.","Pocket a ledger, letterbox or raven. One original and two Black Marks make two copies."),
    ("ribbon_mill","mill","Ribbon Mill","Look for a great wheel","The mill stocks extra ribbons for construction and invitations. The chest also holds parcels, a souvenir and two rolls for valuables.","Keep three ribbons for your first seal. Each house keeper costs one more to call."),
    ("silent_belfry","belfry","Silent Belfry","A tall tower with Gilt Bellstone","The main chest always has an ordinary seal. Use it on the gold bell block in the Hollow when you are ready for Krampus.","An ordinary victory earns a Rimeheart for the Midnight Star. The larger hall also accepts this seal."),
    *((site,h.trail,*HOUSES[h.trail]) for site,h in reg.HOUSES.items()),
    ("blackpine_hall","hall","Blackpine Hall","Four spires and a horned doorway","Take the central aisle to Gilt Bellstone. Both seals work here. The throne chest pays diamonds, Black Marks and more. Search both upper galleries for separate strongboxes.","The royal recipe spends one of each keeper token. Win the fights again if you already used the tokens for gifts."),
]


def name(item):
    for kind in ("block","item"):
        key=kind+"."+item.replace(":",".")
        if key in LANG:return LANG[key]
    return item.split(":")[-1].replace("_"," ").title()


def picture(path,mode="scene"):
    with Image.open(path) as src:
        out=BytesIO()
        if mode=="icon":
            src.save(out,"PNG")
            mime="png"
        else:
            im=src.convert("RGB")
            w,h=im.size
            if mode=="card":
                side=round(h*.89)
                im=im.crop(((w-side)//2,(h-side)//2,(w+side)//2,(h+side)//2))
            im.thumbnail((430,430) if mode=="card" else (1440,900),Image.Resampling.LANCZOS)
            im.save(out,"WEBP",quality=89,method=4)
            mime="webp"
        return "data:image/"+mime+";base64,"+base64.b64encode(out.getvalue()).decode()


def recipe(k):
    if k not in data.RECIPES:return None
    doc=json.loads((ROOT/f"data/jugcraft/recipe/krampus_{k}.json").read_bytes())
    rows=doc["pattern"]
    cells=[name(doc["key"][c]) if c!=" " else "" for row in rows for c in row.ljust(3)]
    return dict(cells=cells+[""]*(9-len(cells)),count=doc["result"]["count"])


def source(k):
    from hollow_snowfall import SITES, GLOBES, FINALE
    if k==FINALE:return "Lost carols","Copy your four globes before crafting. Play the concert with an empty hand. Finish within twelve blocks for five minutes of Speed, Haste II and night vision, plus a short heal."
    for site,(title,pieces) in SITES.items():
        if k in pieces:
            tip="Its barrel always contains this musical snow globe. Use an empty hand to play it." if k in GLOBES else "Look for the miniature on display or as the extra souvenir in the barrel."
            return title,"Explore the snowy gaps between halls for "+title+". "+tip
    for site,h in reg.HOUSES.items():
        if k==h.altar:return h.title,"Pick up this invitation stone in "+h.title+". Offer a Stolen Ribbon there or move the stone somewhere else in the Hollow."
        if k==h.effigy:return h.title,"Defeat "+h.title_lord+" for this guaranteed figurine."
        if k in treasury.SETS[site]:return h.title,"Search the main chest in "+h.title+" or defeat "+h.title_lord+". Each main chest contains two different pieces."
    if k=="throne":return "Royal trophies","Only crowned Krampus drops the miniature throne."
    for group,items in decor.GROUPS.items():
        if k in items:
            if group=="krampus":return "Royal trophies","Either Krampus encounter drops one of the three original trophies."
            title=group.replace("_"," ").title()
            return title,"Search the main chest in the "+title+"."
    import hollow_bands
    if k in hollow_bands.FLAGS:return "Elf patrol","Defeat the captain flying these colors. Each captain drops the matching standard."
    if k in treasury.CAMP:return "Elf patrol","Use Black Marks from patrols and landmark chests. Some pieces also furnish the small striped camps."
    if k=="coal_sack":return "Elf patrol","Each Cinder Elf and Bell Thief has a small chance to drop this sack."
    if k=="gilt_bellstone":return "Masonry","Find one in the Silent Belfry or Blackpine Hall. Both versions of Krampus also drop two."
    return "Masonry","Build with the materials of the Hollow."


def build(folders,out):
    shots={re.sub(r"^\d+_","",p.stem):p for d in folders for p in sorted(d.glob("*.png"))}
    art={}
    def photo(k):
        if k not in art:art[k]=picture(shots[k])
        return k
    places=[]
    for key,trail,title,sign,action,prize in STOPS:
        house=reg.HOUSES.get(key)
        slides=[photo(key),photo(key+"_inside")]
        if house:slides.append(photo(house.lord))
        if trail=="hall":slides.append(photo("krampus"))
        places.append(dict(trail=trail,title=title,sign=sign,action=action,prize=prize,slides=slides,
                           foe=house.title_lord if house else "",gift=house.favor if house else ""))
    cards=[]
    for k in [*data.TILES,*decor.PIECES]:
        group,tip=source(k)
        if k in decor.LIGHTS:tip+=" Use an empty hand to switch the light."
        if k in data.COPIES:tip+=" The recipe copies a piece you already own."
        art[k]=picture(shots["piece_krampus_"+k],"card")
        cards.append(dict(key=k,title=name("jugcraft:krampus_"+k),group=group,tip=tip,recipe=recipe(k)))
    keys=["crossing_bell","wayfinder","stolen_ribbon","black_mark","winter_seal","royal_seal",
          *(v for h in reg.HOUSES.values() for v in (h.token,h.favor)),"rimeheart","midnight_star","long_night_crown","aurora_bridle"]
    gear=[]
    for k in keys:
        art[k]=picture(ASSETS/f"textures/item/krampus_{k}.png","icon") if k!="long_night_crown" else picture(shots["royal"])
        gear.append(dict(key=k,title=name("jugcraft:krampus_"+k),tip=data.HINTS[k],recipe=recipe(k)))
    for k in ("hart_hall","camp1","royal","crew_runners","crew_tins","crew_choir","crew_stars"):photo(k)
    from hollow_snowfall import SITES
    carols=[dict(photo=photo(key),title=title,globe=next(iter(pieces)),pieces=list(pieces)[1:]) for key,(title,pieces) in SITES.items()]
    payload=json.dumps(dict(art=art,places=places,cards=cards,gear=gear,carols=carols),ensure_ascii=False).replace("</","<\\/")
    template=Path(__file__).with_suffix(".html").read_text(encoding="utf8")
    out.parent.mkdir(parents=True,exist_ok=True)
    out.write_text(template.replace("/*PAYLOAD*/null",payload),encoding="utf8")
    print(len(cards),"placeables,",len(gear),"items,",len(places),"landmarks,",out.stat().st_size,"bytes")


if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output",type=Path)
    parser.add_argument("screenshots",nargs="+",type=Path)
    args=parser.parse_args()
    build(args.screenshots,args.output)
