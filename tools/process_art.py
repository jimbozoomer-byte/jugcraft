"""Small, loopable material sprites. The colour families are game identifiers."""
from math import sin, cos, tau
from PIL import Image

# Palette and surface motion belong to a named material, independent of registry order.
# A second cue distinguishes similar colours in the recipe viewer and the hotbar.
LIQUID = {
    "concentrated_sulfuric_acid": ("45361e 796121 b69a38 e2cd69 fff3ad", "heavy"),
    "dinitrogen_tetroxide": ("48211e 853a23 b55e30 e99750 ffd691", "fizz"),
    "electronic_sulfuric_acid": ("424530 808740 bdca68 e1ec98 ffffda", "clear"),
    "ethylene_dichloride": ("5d6140 939c52 c6ce80 e5e7a4 fffad4", "slick"),
    "hydrazine": ("303421 596337 809548 bdd16c f0efa3", "slick"),
    "hydrochloric_acid": ("374f29 639640 96cb5c d2ec85 f4ffd1", "fizz"),
    "liquid_hydrogen": ("212d53 374d8b 617fbb 9ac5ed e1f7ff", "cold"),
    "liquid_methane": ("163543 236371 33969c 83d7d1 d2ffec", "cold"),
    "monomethylhydrazine": ("203934 336553 548f62 96c872 d6f3b3", "heavy"),
    "phosphoric_acid": ("29443e 457769 73a594 a4d5b4 e1f8cc", "clear"),
}
GAS = {
    "biogas": "536246 758552 9ead73 c6d69b e6edbc",
    "carbon_dioxide": "59677e 8796aa b2becb d6e0e3 f4f6f5",
    "carbon_monoxide": "594e74 817399 a398bd cfc1da f4e8f4",
    "hydrogen_chloride": "586f6b 869e98 b6cdc2 d7e5d2 f9f8e3",
    "methane": "40787d 69a3a6 9bc8c1 bae4cf e5ffea",
    "methyl_chloride": "496947 699263 94bd80 b7dc9f e4efbc",
    "raw_syngas": "392f34 584c49 827264 af9673 d4b38b",
    "sulfur_dioxide": "837240 aa994e d5c669 ebde96 fbf2c5",
    "sulfur_trioxide": "8a6142 b89156 d5b775 f1daa1 fcf4d4",
}


def tones(s):
    return [tuple(bytes.fromhex(c))+(255,) for c in s.split()]


def surface(name, frame, flow=False):
    """Evaluate at integer cycles in x,y,time. Both the tile and the 16-frame strip wrap."""
    gas = name in GAS
    ramp, kind = (GAS[name],"gas") if gas else LIQUID[name]
    colors = tones(ramp)
    phase = sum((i+1)*ord(c) for i,c in enumerate(name))%97*tau/97
    t = tau*frame/16
    pixels = []
    for j in range(16):
        for i in range(16):
            x = tau*i/16+phase
            y = tau*j/16
            if gas:
                # Two broad rising ribbons curl around pockets of shadow.
                v = y+t+phase
                u = x+0.68*sin(v)+0.31*cos(2*v-t)
                a = sin(2*u+0.8*cos(v))+.56*cos(u+2*v)+.24*sin(3*v-u-t)
                edge = cos(2*u+v)
            elif flow:
                # Stagger the ends of glints on the long falling folds.
                v = y-t
                u = x+.28*sin(v+phase)+.14*cos(2*v-x)
                a = sin(3*u)+.48*cos(2*x+v+t)+.31*sin(4*x-v)
                edge = sin(2*v+u)+.2*cos(5*x)
            else:
                # Broad bands and short broken crests. Avoid boiling every pixel.
                freq = 2 if kind=="heavy" else 3
                v = freq*y+.42*sin(x+t)+.29*cos(2*x-y-t)+phase
                a = sin(v)+.45*cos(2*x+y+t)+.24*sin(x-2*y-t)
                edge = cos(3*x+t+.4*sin(y))
            idx = 0 if a < -1.41 else 1 if a < -.69 else 2 if a < .79 else 3
            if a>1.12 and edge>.56:idx=4
            pixels.append(colors[idx])
    img=Image.new("RGBA",(16,16))
    img.putdata(pixels)
    if kind in ("fizz","cold") and not flow:
        for x,y,offset in ((3,5,0),(11,12,7),(7,1,12)):
            life=(frame+offset)%16
            if life<10:
                img.putpixel((x,(y-life//4)%16),colors[4 if 2<=life<8 else 3])
                if 3<=life<7:img.putpixel((x,(y-life//4+1)%16),colors[1])
    return img


def sprite(ink, rows):
    assert len(rows)==16 and all(len(r)==16 for r in rows)
    img=Image.new("RGBA",(16,16))
    img.putdata([(0,0,0,0) if ch=="." else ink[ch] for ch in ''.join(rows)])
    return img


def bucket(name):
    ramp,kind=LIQUID[name]
    ink=dict(zip("kshlw",tones("272832 53586b 888fa1 c4cbd3 f4f6f5")))
    ink.update(zip("01234",tones(ramp)))
    shine={
        "fizz":  ("1234222321","1232224221","1222322221"),
        "cold":  ("1343322334","1422223223","1233222221"),
        "clear": ("1234422221","1322222331","1222222221"),
        "heavy": ("1222222221","1234322221","1322223321"),
        "slick": ("1232222341","1342223321","1222232221"),
    }[kind]
    return sprite(ink,[
        "................",".....kkkkkk.....","...kkwwlllhkk...",
        ".kw0111111110hk.", *[".kl"+s+"hk." for s in shine],
        ".khswlllllllhsk.","..khwllhhhhssk..","..klwllhhhhssk..",
        "..klwlhhhhhssk..","...klhhhhhssk...","...klhhhhsssk...",
        "....khhhhssk....",".....kkkkkk.....","................",
    ])


def cola():
    ink=dict(zip("kgibwnrdac",tones("203239 4e7277 8dbac0 b8e0df fff7dc 2e171b b72b26 69181c 73401d ef6640")))
    return sprite(ink,[
        ".....dddddd.....",".....rccrrd.....","......gwwg......","......gbig......",
        "......gwig......",".....gbabig.....","....gwiannng....","....gwnaanng....",
        "....dcrrrrrd....","....dcrrwwwd....","....drwwrrrd....",
        "....ddrrrrdd....","....giananng....","....gbnnnnng....","....ginnnnng....",".....kkkkkk....."])


def syrup():
    ink=dict(zip("kgibwadhc",tones("344147 547980 92c4c4 caece3 fffadc e5a72a 995419 f7cf54 89502c")))
    return sprite(ink,[
        "................",".....cccccc.....",".....chaaac.....",".....gggggg.....",
        "......gbig......",".....gbwwig.....","....gwbiiibg....","...gwhhhhhaag...",
        "...gwahhhhaag...","...gbahhwaaag...","...giahhwhdag...","...giahhhhadg...",
        "...giaaaaaadg...","....gbiiiiig....",".....kkkkkk.....","................"])


def assembly():
    ink=dict(zip("ksmlwgy",tones("20242e 414856 707d8d b2c3cc e7f2ed 916621 efbf50")))
    return sprite(ink,[
        ".....kkkkkk.....",".....kwllmk.....",".....km..sk.....","..kkkkmkkmkkkk..",
        ".kwlllllllllmmk.",".kmsgysgysgysmk.","..kkkkkkkkkkkk..","..klk.kmk.klk...",
        "..klk.kmk.klk...","..klk.kmk.klk...","..klk.kmk.klk...","..kmk.ksk.kmk...",
        "..ksk.ksk.ksk...","..kkk.ksk.kkk...","......kkk.......","................"])
