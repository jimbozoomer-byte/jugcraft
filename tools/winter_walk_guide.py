"""Make the offline building guide from real client screenshots and current recipes."""
import argparse
import base64
import collections
import io
import json
import re
from pathlib import Path

from PIL import Image

import export_winter_walk as walk
import home_interiors

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
C = home_interiors.CATALOG
d = ROOT / "data/jugcraft"


def read(path):
    return json.loads(path.read_bytes())


lang = read(ROOT / "assets/jugcraft/lang/en_us.json")


def catalog():
    schools, workshops = walk.exhibits()
    groups = {"Midden": sum(workshops[:4], []), "Classrooms": sum(schools, []),
              "Stable": sum(workshops[4:], [])}
    for prefix, group in (("oriel", "Night Letter"), ("dome", "Observatory"),
                          ("market", "Rose & Rye"), ("works", "Current House"),
                          ("vesper", "Vesper Garden"), ("kettle", "Copper Kettle")):
        groups[group] = [k for k in C if k.startswith(prefix + "_") and k != "market_kitchen_shelf"]
    return {k: group for group, items in groups.items() for k in items}


pieces = catalog()


def photographs(folders):
    images = {}
    for folder in folders:
        for path in sorted(folder.glob("*.png")):
            images[re.sub(r"^[0-9]+_", "", path.stem)] = path
    needed = {"piece_" + k for k in pieces}
    for row in rooms:
        needed.update(row[-1].split())
    missing = sorted(needed - images.keys())
    if missing:
        raise ValueError(f"Missing {len(missing)} screenshots, starting with {missing[:6]}")
    return images


def encode(path,w=1100):
    with Image.open(path) as im:
        im=im.convert('RGB')
        im.thumbnail((w,w),Image.Resampling.LANCZOS)
        buf=io.BytesIO()
        im.save(buf,format='WEBP',quality=88,method=3)
        return 'data:image/webp;base64,'+base64.b64encode(buf.getvalue()).decode()

rooms=[
 ('','Walk through the exhibition','winter_walk:exhibition','121 × 28 × 109',
  'Install the optional Winter-Walk.zip in a spare creative Superflat world first. Stand on the ground in the middle of a clear site. The command starts you just north of the fountain. Open any recipe and expand its map to find that piece.',
  'walk_aerial walk_square walk_lessons walk_stable walk_garden walk_shop walk_evening'),
 ('Vesper Garden','Under the glass roof','vesper_garden','39 × 21 × 41',
  'Crouch and speak to Styx with an empty hand to study his flowers. Talk normally with eight inventory spaces to claim the cuttings. Grow a spare of each before crafting.',
  'vesper_door vesper_hall vesper_potting vesper_studio vesper_flowers vesper_teacher vesper_lesson vesper_court'),
 ('Copper Kettle','Bread by day, supper all night','copper_kettle','25 × 17 × 23',
  'Crouch and talk to the town baker from 7 am to 6 pm, or to an innkeeper at any hour. Normal conversation still gives the inn’s essentials menu. Read a chalkboard to see prices. The example inn is furnished and has no residents of its own.',
  'kettle_room kettle_front kettle_bread kettle_supper kettle_booth kettle_menu_bakery_counter kettle_menu_tavern_supper'),
 ('Observatory','The Meridian Observatory','observatory','33 × 28 × 37',
  'Read the public forecast for free. Connect one of six pattern clocks to a redstone lamp. Use a spyglass on the clock to make it respond to actual visibility.',
  'dome_midnight dome_front dome_instrument dome_lobby dome_dials dome_darkroom dome_slit'),
 ('Rose & Rye','Flowers and patisserie','rose_and_rye','31 × 19 × 23',
  'Mix four actual stems or four baked servings in a display. Aim at your preferred slot to fill it. Use an empty hand to take an item back. The two planters accept 28 flowers and the two stands accept 44 baked goods.',
  'market_street market_florist market_baker market_cafe market_cakes market_window market_twenty market_dusk'),
 ('Current House','Five minutes of light','current_house','29 × 19 × 27',
  'Turn the crank once, wait five seconds and read the meter. In this isolated circuit the pylon holds one charge plus 200 JE. Crouch and use the inspection lamp empty-handed to spend that charge.',
  'works_hall works_facade works_practical works_charged works_machines works_light works_guide'),
 ('Night Letter','House of the Night Letter','night_house','21 × 20 × 23',
  'Read an illustrated eight-night calendar at the desk. Buy letters from an astrologer. Crouch and use one at night for a two-minute blessing, once per night. The forecast is free.',
  'oriel_front oriel_shop oriel_astrologer oriel_calendar oriel_study oriel_evening'),
 ('Classrooms','Eight schools, eight practical lessons','','',
  'Visit a newly placed Frostward College. Work at each school’s demonstration bench and check the journal for your personal marks. You can share the benches and take the classes in any order.',
  'practical_ember practical_rime practical_strata practical_hollow practical_radiance practical_tempest practical_verdance practical_echo'),
 ('Midden','Below Frostward College','','',
  'The final two discoveries bring the campus total to twelve. Start with the numbered books. The gallery below includes views of the hidden rooms. Existing campuses keep their layouts.',
  'midden_hearth midden_survey midden_door midden_bunks'),
 ('Stable','At the stud farm','','',
  'Use the ledger near your mounts to read the closest three within six blocks. Six mount types now carry family lines. Watch for the new coats on grown goats and pigs.',
  'stud_yard stud_stall stud_ledger stud_tack stud_blankets fleece_grown fleece_clipped fleece_regrown'),
 ('','Wildlife at rest','','',
  'Young birds, cubs and pups have new local artwork where the archived art was incomplete. Animals also have more sleeping, feeding and defensive poses. These pictures show different moments in the animations.',
  'gesture_tiger_sleep gesture_capybara_sleep gesture_hedgehog_hide gesture_tortoise_hide gesture_clam_hide nursery_wildlife_bird_4 nursery_wildlife_black_bear_8 nursery_wildlife_capybara_12'),
 ('','Banking with the pilot','','',
  'The pilot view follows changes in heading and still allows free look. These are opposite turns in the same aircraft. The flight physics are unchanged.',
  'aircraft_oct25_biplane_turning cockpit_biplane_left aircraft_oct29_biplane_right cockpit_biplane_right')]
tips={
 'stable_ledger':'Set it near the gate and use it with an empty hand. It reads the three closest mounts within six blocks.',
 'works_meter':'Face the dial away from a Ley Pylon directly behind it. Use to read exact charge. A comparator reads the five bands.',
 'works_lamp':'Place directly above a Ley Pylon. Crouch and use empty-handed to spend one charge on five minutes of light.',
 'vesper_reader':'Place beside a living Nightglass flower at the same height. Face the dial away from the plant and use it with an empty hand.',
 'vesper_manual':'Open the same four field lessons offered by Styx. Reading leaves the flower gift available.',
 'vesper_lunar':'Use empty-handed to open the public eight-night forecast.',
 'dome_board':'Use empty-handed for a free eight-night forecast.',
 'kettle_bakery':'Read with an empty hand. Crouch and talk to the town baker to order during the day.',
 'kettle_supper':'Read with an empty hand. Crouch and talk to the innkeeper to order at any hour.',
 'kettle_bell':'Use empty-handed to ring the bell.',
 'market_windowbox':'Aim along the box to place up to four of the 28 supported flowers. Take a stem back with an empty hand.',
 'market_trough':'Aim along the trough to place up to four of the 28 supported flowers. Take a stem back with an empty hand.',
 'market_tray':'Aim at a corner to set down a pastry. Take it back with an empty hand.'}
def title(k):
    if isinstance(k,list):return ' or '.join(map(title,k))
    short=k.split(':')[-1]
    return lang.get('block.jugcraft.'+short,lang.get('item.jugcraft.'+short,short.replace('_',' ').title())) if k.startswith('jugcraft:') else short.replace('_',' ').title()
def build(destination, folders):
    layout=walk.build()
    spots=collections.defaultdict(list)
    for b in layout['blocks']:
        key=layout['palette'][b['state']]['id'].removeprefix('jugcraft:')
        if key in pieces:spots[key].append(b['pos'])
    assert set(spots)==set(pieces)
    pics=photographs(folders)
    cards=[]
    for k,g in pieces.items():
        r=read(d/'recipe'/(k+'.json'))
        assert r['type']=='minecraft:crafting_shapeless'
        grid=[title(v) for v in r['ingredients']]
        tip=tips.get(k,'')
        if k.startswith(('vesper_tile_','vesper_shade_','vesper_press_')):tip='Grow a spare of this flower before crafting. The recipe uses a real cutting.'
        if k.startswith('college_lab_'):tip='Visit the matching school at Frostward to try the practical lesson.'
        cards.append(dict(id=k,spots=spots[k],name=lang['block.jugcraft.'+k],group=g,grid=grid,count=r['result'].get('count',1),tool=C[k][2],tip=tip,img=encode(pics['piece_'+k],490)))
    tour=[]
    for g,name,template,size,desc,keys in rooms:
        tour.append(dict(group=g,title=name,template=template,size=size,desc=desc,photos=[encode(pics[k]) for k in keys.split()]))
    assert len(cards)==524 and len(set(c['id'] for c in cards))==524
    payload=json.dumps([cards,tour],ensure_ascii=False,separators=(',',':')).replace('</','<\\/')
    page=Path(__file__).with_name('winter_walk_guide.html').read_text(encoding='utf8').replace('/*COLLECTION*/',payload)
    destination.write_text(page,encoding='utf8')
    print(len(cards),'pieces',sum(len(t['photos']) for t in tour),'scene photographs')


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("screenshots", nargs="+", type=Path, help="Folders in order. Later shots replace earlier ones.")
    options = parser.parse_args()
    build(options.output, options.screenshots)
