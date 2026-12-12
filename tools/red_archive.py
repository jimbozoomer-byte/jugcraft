"""Old sea at the Singing Cut. Original mosaics, tide water and models.
OpenAI Codex (GPT-6). Regenerate with tools/mars.py.
"""
import math
from PIL import Image,ImageDraw
import lunar_groves as kit
from canal_art import box,paint
from martian_art import colors,store,GOLD,CREAM
from zero_studio import border,prop,stipple
from wayfarer import A,save

INK=colors("11132b 16213a 1c3551 215064 197382 2e9a9b 79d9be e1ffe0")
SALT=colors("453048 704953 976260 b88269 d6a475 edc592 f9dfae fff6d6")
RED=colors("270f2d 4b1531 781d39 ab263d cf3434 ee5641 ff9353 ffdf8a")


def stone():
    tile=stipple(INK,2,142)
    border(tile,INK,2)
    paint(tile,2,2,"34333....33 3.........2 3........... ............ ....3....... .....3...... .......3.... ............ ...........1 2..........1 .2211...1121",INK)
    store("deep_sea_tile",tile)
    im=stipple(SALT,5,163)
    border(im,SALT,4)
    paint(im,1,1,".....6776..... ...67422476... ..6426654246.. .643761165346. .437217631624. 64271653615236 62631523615236 62631665316236 63516111165346 .525166665325. .63252232246.. ..63265446356. ...64222356556 .....555..656.",SALT)
    store("ammonite_limestone",im)
    im=tile.copy()
    paint(im,0,2,"....6667........ ...674567....76. ..673..57....6.. .673.76...6..... 673.6766....5..6 53.573.46..46567 3.464..466665563 .455..454455463. 455.3443344463.4 43.3433233333.34 3.3332223222.233",INK)
    for y in (0,14):paint(im,0,y,"4445665444456654 2112332121123321",GOLD)
    store("whitecap_frieze",im)
    im=stipple(SALT,5,246)
    border(im,SALT,5)
    paint(im,1,1,"6655666.....65 6.........5... 5....6........ ......6......4",SALT)
    paint(im,1,11,"...54.....5..4 .....5.......4 4......55...54 54444545454443",SALT)
    store("pearl_ashlar",im)
    blocks=["pearl_ashlar","deep_sea_tile","ammonite_limestone","whitecap_frieze"]
    for i in range(3):
        im=tile.copy()
        border(im,GOLD,4,1)
        for j in range(i+1):
            paint(im,7-3*i+6*j if i<2 else 3+4*j,4,"66 75 65 55 54 43 43",GOLD)
        paint(im,3,11,"..66..66.. 66..66..66",INK)
        name="soundings_"+str(i+1)
        store(name,im)
        blocks.append(name)
    for name in blocks:
        kit.cube(name)
        kit.item(name)
        kit.loot(name)
    kit.tags("block",blocks+["conch_valve","red_broadcast","tidal_lining"],"mineable/pickaxe")


def water():
    # Two periodic travelling ripples tile across an entire basin. There
    # are no painted rims where adjacent trays meet.
    im=Image.new("RGBA",(16,16*16))
    for t in range(16):
        for y in range(16):
            for x in range(16):
                a,b,c=(v*math.tau/16 for v in (x,y,t))
                wave=math.sin(2*b+.62*math.sin(a+c)+c)+.55*math.sin(a-b+c)+.21*math.cos(4*b-3*a-c)
                v=6 if wave>1.54 else 5 if wave>1.26 else 4 if wave>.15 else 3 if wave>-.9 else 2
                im.putpixel((x,y+16*t),INK[v]+(255,))
    store("captive_tide",im)
    save(A/"textures/block/captive_tide.png.mcmeta",dict(animation=dict(frametime=5)))
    floor=stipple(INK,2,1325)
    border(floor,INK,2)
    paint(floor,3,6,".33....33. 3443..3443 3..3443..3 ....33....",INK)
    store("soundings_grate",floor)
    variants={}
    for i in range(4):
        parts=[box((0,0,0),(16,2,16),("grate",0,0))]
        if i:
            tide=box((0,2,0),(16,2+4*i,16),("water",0,0))
            del tide["faces"]["down"]
            del parts[0]["faces"]["up"]
            parts.append(tide)
        name="tidal_lining_"+str(i)
        save(A/f"models/block/{name}.json",dict(parent="minecraft:block/block",textures=dict(
            particle="jugcraft:block/soundings_grate",grate="jugcraft:block/soundings_grate",
            water="jugcraft:block/captive_tide"),elements=parts))
        variants["depth="+str(i)]=kit.ref(name)
    kit.state("tidal_lining",variants)
    kit.item("tidal_lining",model="tidal_lining_0")
    kit.loot("tidal_lining")


def horns():
    body=stipple(RED,3,817)
    for y in (0,7,14):
        paint(body,0,y,"5675456754567545 3212232122321223",GOLD)
    for x in (2,7,12):
        paint(body,x,3,".6. 545 .4.",GOLD)
        paint(body,x,10,".6. 545 .4.",GOLD)
    store("sounding_lacquer",body)
    horn=stipple(GOLD,4,671)
    paint(horn,0,0,"..677776.. .76211267. 7613443167 6236556326 6145225416 6145225416 6236556326 7613443167 .76211267. ..677776..",GOLD)
    paint(horn,0,10,"6767676767676767 5644546456445464 4533445345334453 5432343254323432 4321232143212321 2110011021100110",GOLD)
    store("listening_brass",horn)
    maps=dict(red="sounding_lacquer",gold="listening_brass",stone="deep_sea_tile",shell="ammonite_limestone")
    red=("red",0,0)
    brass=("gold",0,10)
    blue=("stone",0,0)
    foot=[box((1,0,1),(15,2,15),blue),box((3,2,3),(13,4,13),brass,red)]
    # A handwheel around an ammonite hub. Four real openings show the
    # floor behind the wheel. The brass lip is picked out in the texture.
    pieces=foot+[box((6,4,6),(10,10,10),red),box((5,9,5),(11,12,11),brass,("shell",4,3)),
                 box((3,10,7),(13,11,9),brass),box((7,10,3),(9,11,13),brass)]
    for x in (1,13):pieces.append(box((x,10,3),(x+2,12,13),red,brass))
    for z in (1,13):pieces.append(box((3,10,z),(13,12,z+2),red,brass))
    for x in (2,12):
        for z in (2,12):pieces.append(box((x,10,z),(x+2,12,z+2),brass))
    from model_writer import fit_uvs
    fit_uvs(pieces)
    prop("conch_valve",maps,pieces)
    # A shell radio with a flared north/south horn. Both visitors walking
    # around the lectern can see the dark throat and bright enamel ring.
    pieces=foot+[box((3,4,3),(13,9,13),red,blue),box((7,9,6),(9,12,10),brass),
                 box((6,10,5),(10,14,11),brass)]
    for z in (4,11):pieces.append(box((5,9,z),(11,15,z+1),brass))
    for z in (2,12):
        face=box((3,7,z),(13,17,z+2),brass,brass)
        for side in ("north","south"):face["faces"][side]=dict(texture="#gold",uv=[0,0,10,10])
        for side in ("west","east"):face["faces"][side]["uv"]=[11,0,13,10]
        pieces.append(face)
    fit_uvs(pieces)
    prop("red_broadcast",maps,pieces)


def generate():
    stone()
    water()
    horns()
    import tide_court
    tide_court.generate()
    return {
        "entity.jugcraft.keeper_of_tides":"Keeper of Tides",
        "entity.jugcraft.red_archivist":"Red Archivist",
        "block.jugcraft.soundings_1":"First Sounding",
        "block.jugcraft.soundings_2":"Second Sounding",
        "block.jugcraft.soundings_3":"Third Sounding",
        "mars.jugcraft.red_display":"A silent replica. Follow the shell stair east of the glass market to hear the broadcast.",
        "mars.jugcraft.red_story":"The Red Archivists call the Moon. “Send back our sea. We will drown every quay to hear it again.” Match the three gold marks, then use this horn to challenge the Keeper.",
        "mars.jugcraft.red_levels":"West %s/1   •   South %s/2   •   East %s/3. Turn a wheel to send one measure west → south → east → west. Sneak to send it back.",
        "mars.jugcraft.red_full":"That pour needs water here and space in the next chamber.",
        "mars.jugcraft.red_locked":"You need permission to change the lining in both chambers.",
        "mars.jugcraft.red_prime":"The levels disagree. Sneak and use the broadcast horn to refill the repaired basins.",
        "mars.jugcraft.red_repair":"Check the fitting at X %s, Y %s, Z %s. Bring the chamber into view. The glazier sells replacements.",
        "mars.jugcraft.red_ready":"The three marks agree. Prepare for a fight, then use the red broadcast horn.",
        "mars.jugcraft.red_busy":"The Keeper has the water. Finish the encounter or leave the chamber to let it settle.",
        "mars.jugcraft.red_room":"Clear the round floor and the two positions beside the horn. Let the room settle, then try again.",
        "mars.jugcraft.red_peace":"The Keeper sleeps on Peaceful. Pair a lunar recording with Memory of the Sea to hear the same reply.",
        "mars.jugcraft.red_alarm":"Red Archivists • Move out of marked water. The Keeper opens its shell during each call and briefly afterward.",
        "mars.jugcraft.red_ring":"High tide! Step inside the small ring or beyond the large one.",
        "mars.jugcraft.red_step":"A column is rising under you. Move clear of the circle.",
        "mars.jugcraft.red_quiet":"The broadcast falls silent. Each visitor can recover the reply at the red horn.",
        "mars.jugcraft.red_copy":"Use the Shore Projector to see the lost coast and receive the Station Zero chart.",
        "mars.jugcraft.red_paper":"Bring a sheet of paper to the horn for another projector."
    }
