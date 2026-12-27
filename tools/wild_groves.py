"""Original Moon understory tiles, models and recipes. OpenAI Codex (GPT-6)."""
from random import Random
from PIL import Image, ImageDraw
from grove_paint import PAINT, ramp


def fringe():
    shades = PAINT["bell_willow"][2]
    rows = [
        ".12...12..21..2.",
        ".231..32..21.32.",
        "1.32.321.132.3.1",
        "2.34.43..23..324",
        "3..3.4..132.143.",
        "43.24...33..24..",
        ".4345..143..3.13",
        "..54.1.24..2434.",
        "..4.33.3...354..",
        ".14.4..43..4....",
        ".25...354..52...",
        ".3...45.4..63...",
        ".5..5...5...4...",
        "....6...52..5...",
        "........63......",
        ".........6......",
    ]
    im = Image.new("RGBA",(16,16))
    for y,row in enumerate(rows):
        assert len(row) == 16
        for x,c in enumerate(row):
            if c != ".": ImageDraw.Draw(im).point((x,y),fill=shades[int(c)])
    return im


def scatter():
    im = Image.new("RGBA",(16,16))
    ink = ImageDraw.Draw(im)
    # A dark underside and one folded peach edge give the pale stars depth on snow.
    pal = ramp("4d536e 848ca0 b9d4d1 fbe7c2 fff8dd fffff7 d79361 ffc653")
    def stamp(x,y,rows):
        for j,row in enumerate(rows):
            for i,k in enumerate(row):
                if k != ".": ink.point((x+i,y+j),fill=pal[int(k)])
    stamp(2,3,["..54..","4.42.5","354654",".16731","..4054",".53.1.",".2...."])
    stamp(9,9,["..4.5.","5.4451","2476..",".56443",".31.1."])
    stamp(10,2,[".54","431",".1."])
    stamp(2,12,["45","12"])
    stamp(13,6,["53"])
    stamp(7,1,["4"])
    stamp(8,11,["3"])
    return im


def seam():
    im = Image.new("RGB",(16,16))
    ink = ImageDraw.Draw(im)
    stone = ramp("242234 363448 454359 504f65 59596f 67667c 78748b")
    gold = ramp("342132 582339 90323c bf5034 ec8734 fbbc4b ffe685 fff4b0")
    rng = Random(187)
    for y in range(16):
        for x in range(16):
            row = (y + x//5 + (x+2)//6) % 9
            value = [4,4,3,3,3,2,3,3,2][row] + rng.choice([-1,0,0,0,1])
            ink.point((x,y),fill=stone[value])
    # Narrow hairlines run into two larger, faceted lenses. Continue over tile edges.
    for points in [[(0,9),(4,8),(8,6),(11,7),(15,9)],[(6,7),(7,5),(6,3),(8,0)],
                   [(11,8),(10,11),(8,13),(8,15)],[(4,8),(2,6),(1,6)]]:
        ink.line(points,fill=gold[0],width=3)
        ink.line(points,fill=gold[4])
    for x,y,rows in [(2,6,["..23.","25663","47642","3421.",".1..."]),
                     (9,6,[".34.","4753","3564",".431","..2."]),
                     (6,2,[".3","54","31"]),(7,12,[".4","53","2."])]:
        for j,row in enumerate(rows):
            for i,k in enumerate(row):
                if k != ".": ink.point((x+i,y+j),fill=gold[int(k)])
    return im


def generate(g):
    fringe_id, petals, amber = "willow_fringe","fallen_pear_blossoms","amber_seam_basalt"
    for key,art in [(fringe_id,fringe()),(petals,scatter()),(amber,seam())]:
        art.save(g.A/f"textures/block/{key}.png")
        if key == amber:
            g.cube(key)
            g.item(key)
            g.tags("block",[key],"mineable/pickaxe")
        else:
            art.save(g.A/f"textures/item/{key}.png")
            g.item(key,flat=True)
            if key == fringe_id:
                g.parent(key,"cross",cross=key)
            else:
                # Two faces just above the floor. The silhouette and folds are painted.
                tile = g.B+key
                face = dict(texture="#petals",uv=[0,0,16,16])
                g.save(g.A/f"models/block/{key}.json",dict(ambientocclusion=False,
                    textures=dict(particle=tile,petals=tile),
                    elements=[{"from":[0,.2,0],"to":[16,.2,16],"faces":dict(up=face,down=face)}]))
            g.state(key,{"":[g.ref(key,y) for y in range(0,360,90)]})
        g.loot(key)
    g.recipe(fringe_id,fringe_id,4,None,L=g.J+"bell_willow_leaves")
    g.recipe(petals,petals,4,None,F=g.J+"cream_star")
    g.recipe(amber,amber,4,[" B ","BRB"," B "],R=g.J+"ember_resin",B=g.J+"lunar_basalt")
