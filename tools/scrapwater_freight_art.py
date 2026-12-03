"""Block models for Scrapwater's shipwright, boarding house and pilot station.

North faces the customer. A multipart model's first block is the easternmost one
in this view, matching MultiDecorationBlock's local right axis.
"""
from PIL import Image, ImageDraw

from asset_png import save_rgba
from model_writer import element, finish_elements, scaled_elements, split_model, texture_names, unpack
from scrapwater_cargo_art import ASSETS, box, write


SHOP = "jugcraft:block/goblin_ironworks/"
WHARF = "jugcraft:block/scrapwater_cargo/"
FREIGHT = "jugcraft:block/scrapwater_freight/"
MATERIAL = {
    **{key: SHOP + key for key in ("iron", "red_oxide", "oxide", "steel", "cable", "track", "shoe", "rim", "hub")},
    **{key: WHARF + key for key in ("oak", "oak_cross", "tar", "tar_cross", "pale", "pale_cross",
                                     "brass", "hoop", "rope")},
}


def paint(name, image):
    save_rgba(image, ASSETS / "textures/block/scrapwater_freight" / (name + ".png"))


def surfaces():
    for name, base, shade, glint in (
        ("sail", "#cebfa1", "#a2957e", "#e4d8ad"),
        ("stripe", "#9a4938", "#783c32", "#c06d4a"),
        ("canvas", "#357269", "#28564e", "#558b77"),
        ("felt", "#385955", "#31514a", "#4b695d"),
    ):
        im = Image.new("RGB", (16, 16), base)
        d = ImageDraw.Draw(im)
        for x, y in ((3, 2), (5, 12), (10, 4), (1, 9), (11, 14)):
            d.line((x, y, x+2, y), fill=shade)
            d.point((x, y+1), fill=glint)
        d.line((15, 0, 15, 15), fill=shade)
        for y in range(1, 16, 3):
            d.line((13, y, 14, y), fill=glint)
        paint(name, im)

    for name, shade, mid, bright in (
        ("jade", "#234c4a", "#3a8777", "#9dbda0"),
        ("blue", "#264757", "#3b7083", "#8ab9be"),
        ("honey", "#805037", "#ac7543", "#d9b67b"),
        ("lens", "#294551", "#5b9aaa", "#d0dec4"),
    ):
        im = Image.new("RGB", (16, 16), mid)
        d = ImageDraw.Draw(im)
        d.polygon([(0,10),(4,8),(7,9),(13,3),(15,4),(15,15),(0,15)], fill=shade)
        d.line((2,8,7,3), fill=bright, width=2)
        d.line((8,2,10,2), fill=bright)
        paint(name, im)

    # The boardwalk and leading lights are plotted at their template coordinates.
    im = Image.new("RGB", (32, 32), "#dbc896")
    d = ImageDraw.Draw(im)
    d.rectangle((1,1,30,30), outline="#ac9369")
    def chart_xy(x, z):
        return (2+round(.27*x), 2+round(.34*z))
    def line(points, ink, width=1):
        d.line([chart_xy(x,z) for x,z in points], fill=ink, width=width)
    land = [(0,0),(98,0),(98,35),(89,52),(78,37),(60,32),(38,34),(24,32),(11,51),(0,35)]
    d.polygon([chart_xy(x,z) for x,z in land], fill="#b4ac80")
    line(land[2:], "#8b855e")
    for dz in (0, 11, 22):
        line([(11,dz+2),(40,dz+4),(65,dz+1),(89,dz+4)], "#c6bd89")
    for x,z in ((5,69),(80,52),(82,61),(69,72),(46,69),(8,54)):
        px, py = chart_xy(x,z)
        d.line((px,py,px+2,py), fill="#96a99a")
    line([(3,36),(95,36)], "#785c41")
    line([(31,36),(31,68)], "#785c41")
    line([(67,36),(67,67)], "#785c41")
    line([(57,50),(67,50)], "#785c41")
    line([(39,47),(39,63)], "#665347", 2)
    for (x,z), ink in (((29,68),"#a34535"),((70,65),"#46735a")):
        px,py = chart_xy(x,z)
        d.rectangle((px-1,py-1,px+1,py+1), fill=ink)
    # Compass and piped soundings, with a pencilled arrival course through the lights.
    d.line((25,3,25,8), fill="#655b49")
    d.polygon(((25,2),(23,5),(27,5)), fill="#86553f")
    for x,z in ((50,76),(51,68),(52,60),(53,54),(55,48)):
        d.point(chart_xy(x,z), fill="#58766a")
    paint("basin_chart", im)

    im = Image.new("RGB",(16,16),"#dccfa6")
    d = ImageDraw.Draw(im)
    d.rectangle((0,0,15,15),outline="#a69976")
    for y in (3,6,9,12):
        d.line((2,y,13,y),fill="#beaf8a")
        d.line((2,y,4+(y%5),y),fill="#69594a")
        d.point((11,y-1),fill="#786858")
    d.arc((7,5,14,12),30,335,fill="#a67d53",width=1)
    paint("ledger_page",im)
    im = Image.new("RGB",(16,16),"#d7c99d")
    d = ImageDraw.Draw(im)
    d.rectangle((0,0,15,15),outline="#6c664f")
    for y in range(1,16,2):
        d.rectangle((2,y,8 if y%4==1 else 5,y),fill="#344d4b")
    d.rectangle((10,3,13,4),fill="#a14f3d")
    d.rectangle((10,11,13,12),fill="#a14f3d")
    paint("tide_marks",im)


def table(mesh, height, depth=13):
    front, back = (16-depth)/2, (16+depth)/2
    for x in (1.4,12.9):
        for z in (front+.5,back-2.3):
            box(mesh,x,0,z,x+1.7,height-1,z+1.8,"tar")
    for z in (front+.45,back-1.45):
        box(mesh,1.5,height-3.4,z,14.5,height-1.1,z+1,"oak_cross")
    box(mesh,.35,height-1.15,front,15.65,height,back,"oak_cross")


def eye(mesh, cx, y, z, width, height, depth, thickness, mat):
    """An open eight-corner shackle in the x/y plane."""
    x = cx-width/2
    bevel = thickness*.7
    for yy in (y, y+height-thickness):
        box(mesh,x+bevel,yy,z,x+width-bevel,yy+thickness,z+depth,mat)
    for xx in (x, x+width-thickness):
        box(mesh,xx,y+bevel,z,xx+thickness,y+height-bevel,z+depth,mat)


def beam(mesh, material, start, end, width, depth, axis):
    """Connect points in one plane with an oriented rectangular timber or fitting."""
    from math import atan2, degrees, dist
    cx,cy,cz = center = [(a+b)/2 for a,b in zip(start,end)]
    dx,dy,dz = [b-a for a,b in zip(start,end)]
    if axis == "z":
        angle = -degrees(atan2(dx,dy))
    elif axis == "x":
        angle = degrees(atan2(dz,dy))
    else:
        raise ValueError(axis)
    length = dist(start,end)
    box(mesh,cx-width/2,cy-length/2,cz-depth/2,cx+width/2,cy+length/2,cz+depth/2,
        material,(axis,round(angle,4),center))


def spliced_fluke_anchor():
    mesh = []
    # The frame has two sheers at the sides, high tie beam and feet bolted to the quay.
    for x in (1,28.65):
        box(mesh,x-.45,0,3.4,x+2.85,1.1,13.1,"hoop")
        box(mesh,x,1,7.9,x+2.4,44.6,10.5,"tar")
        box(mesh,x-.2,34,7.6,x+2.6,35.6,10.8,"rope")
        box(mesh,x+.2,1.1,3.8,x+2.2,2.4,12.7,"oak")
    box(mesh,.5,43,7.3,31.5,46.4,11,"oak_cross")
    for x in (3.9,26.9):
        box(mesh,x,42.9,7.05,x+1.4,46.6,11.2,"hoop")
    box(mesh,14.7,43,4.7,17.3,45.7,8,"iron")
    eye(mesh,16,38.6,4.98,3.5,5.3,1.35,.9,"hoop")
    eye(mesh,16,32.4,4.12,8.3,8,2.7,1.75,"iron")
    box(mesh,14.15,4.1,4.68,17.85,34.1,7.9,"iron")
    box(mesh,5.5,25.1,4.17,26.5,27.5,8.4,"tar_cross")
    for x in (7.1,14.2,22.8):
        box(mesh,x,24.85,3.95,x+1.75,27.72,8.65,"hoop")
    # Forged arms grow out of the crown. One replacement fluke carries an oxide patch and pins.
    for start,end in (((15,4.4,6.2),(6.4,10.3,6.2)),((17,4.4,6.2),(25.6,10.3,6.2))):
        beam(mesh,"iron",start,end,3.1,3.1,"z")
    box(mesh,13.5,2.5,4.3,18.5,6,8.1,"iron")
    for x,mat in ((4.4,"iron"),(25.3,"red_oxide")):
        box(mesh,x,9.1,4.1,x+2.5,14.1,8.55,mat)
        box(mesh,x-1,12.15,3.75,x+3.5,14.65,8.85,mat)
        box(mesh,x+.4,14.65,4.65,x+1.95,16.9,7.8,mat)
        box(mesh,x+.5,10.8,3.8,x+1.8,12,4.3,"steel")
    return mesh


def snatch_block_hook():
    m = []
    # The staple passes through a strip of iron screwed into the overhead timber.
    box(m,4.85,15.55,6.5,11.15,16,9.45,"iron")
    for x in (5.15,10.15):
        box(m,x,15.22,7.35,x+.7,15.61,8.13,"brass")
    eye(m,8,13.2,7.1,4,2.8,1.6,.8,"hoop")
    for z in (4.7,9.5):
        box(m,4.8,7.8,z,11.2,12.8,z+1.55,"red_oxide")
        box(m,5.7,12.75,z+.12,10.3,14.2,z+1.32,"red_oxide")
    box(m,4.4,8.7,6.1,11.6,11.7,9.6,"track")
    box(m,6,7.8,6.3,10,12.65,9.4,"track")
    box(m,6.55,9.15,4.2,9.45,11.9,5.1,{"*":"brass","north":"hub!"})
    box(m,6.7,6.45,6.8,9.3,8.5,9.15,"steel")
    box(m,6.85,2.74,6.9,8.8,6.5,9.05,"iron")
    box(m,7.45,1.85,6.85,11.8,3.75,9.12,"iron")
    box(m,10.7,3.45,7,12.2,5.8,8.94,"iron")
    box(m,10.55,5.45,7.4,11.7,6.5,8.6,"brass")
    return m


def hawser_coil():
    m = []
    # Octagonal rope turns are separate courses with a dark hole in the middle.
    for inset, bottom in ((0,.1),(2,.1),(.65,1.65),(2.75,1.65)):
        a,b = 1+inset,13.75-inset
        bevel,band = 2.1,1.42
        for z in (a,b-band):
            box(m,a+bevel,bottom,z,b-bevel,bottom+1.55,z+band,"rope")
        for x in (a,b-band):
            box(m,x,bottom,a+bevel,x+band,bottom+1.55,b-bevel,"rope")
        for x in (a+.75,b-2.05):
            for z in (a+.7,b-2):
                box(m,x,bottom+.03,z,x+1.4,bottom+1.5,z+1.45,"rope")
    box(m,11.6,.3,9.3,14.85,1.65,10.65,"rope")
    box(m,13.45,.3,10.4,14.75,1.65,13.7,"rope")
    for x in (12.3,14.65):
        box(m,x,.36,12.65,x+.85,1.45,15.15,"cable")
    box(m,12.55,.36,14.5,15.3,1.45,15.55,"cable")
    return m


def rivet_bucking_bench():
    m = []
    table(m,10,10)
    box(m,.73,9.98,4,15.27,10.55,11.88,"hoop")
    for x,y,w in ((3,12.65,2.3),(6.9,13.8,2),(10,12.35,1.7)):
        box(m,x,10.55,8.3,x+w,y-1,10.55,"iron")
        box(m,x-.25,y-1,8.05,x+w+.25,y,10.8,"steel")
    box(m,2,10.55,4.65,9.45,10.99,7.5,"oxide")
    for x in (2.6,5.1,7.7):
        box(m,x,10.99,5.3,x+.85,11.45,6.2,"brass")
    box(m,11.9,10.55,4.6,13.1,11.35,9,"tar")
    box(m,11.05,10.65,4.55,13.97,12.3,6.3,"iron")
    return m


def crawler_tread_rack():
    m = []
    for x in (1,13):
        box(m,x,0,1.35,x+2,1.6,14.65,"tar")
        box(m,x+.1,1.6,10.65,x+1.9,14.6,12.7,"oak")
    for y in (2.85,10.2):
        box(m,1.16,y,9.25,14.84,y+1.65,11,"tar_cross")
    # Nine pixels is the heavy machine's actual six-pixel tread shoe at 1.5× scale.
    for y in (3.9,10.95):
        for x in (4.2,10.65):
            box(m,x,y-1.3,6.35,x+.95,y,10.4,"iron")
        box(m,3.5,y,6.4,12.5,y+1.45,9.0,"shoe")
        box(m,3.75,y+1.45,7.1,12.25,y+2.2,8.2,"track")
        for x in (4.2,10.5):
            box(m,x,y+.18,5.85,x+1.35,y+1.25,6.6,"steel")
    return m


def bilge_pump_outlet():
    m = []
    box(m,3.45,4.35,14.85,12.55,13.5,16,"hoop")
    for x in (4.2,10.4):
        for y in (5.2,11.15):
            box(m,x,y,14.4,x+1.3,y+1.3,15.25,"steel")
    # A dark throat recessed within a square-edged discharge bell; the lip turns downward.
    box(m,5.5,7.05,8.65,10.5,11.95,15,"oxide")
    box(m,5.15,6.7,9.1,10.85,12.3,10.55,"jade")
    box(m,5.5,4.35,5.3,10.5,9.65,10.1,"oxide")
    box(m,5.25,3.25,5.1,10.75,4.55,10.3,{"*":"steel","down":"track"})
    for x in (4.95,10):
        box(m,x,2.95,4.8,x+1.05,4.35,10.55,"jade")
    for z in (4.8,9.65):
        box(m,5.95,2.95,z,10,4.35,z+.9,"jade")
    box(m,7.25,1.2,15.68,8.75,4.7,15.94,"jade")
    return m


def hull_rib_bar_front():
    m = []
    box(m,.1,1.85,4.2,15.9,10,12.8,"tar_cross")
    box(m,.3,3.3,3.65,15.7,8.85,4.4,"red_oxide")
    for x in (1.1,7.1,13.1):
        box(m,x,1.4,3.3,x+1.7,5,5.15,"oak")
        box(m,x-.1,4.85,2.8,x+1.8,8.2,4.35,"oak")
        box(m,x-.17,7.9,2.4,x+1.87,10.35,4,"oak")
    box(m,0,10,1.95,16,11.3,13.65,"oak_cross")
    box(m,0,11.3,1.8,16,11.85,13.8,"tar_cross")
    for x in (2.45,12.2):
        box(m,x,.18,1.2,x+1.25,3.2,2.4,"hoop")
        box(m,x,1.75,1.5,x+1.25,2.8,4.4,"hoop")
    box(m,.15,2.55,1.05,15.85,3.52,2.55,"brass")
    return m


def header_keg():
    m = []
    for z in (4,10):
        box(m,2.1,0,z,13.9,1.55,z+2,"tar_cross")
        for x in (3.1,10.75):
            box(m,x,1.55,z+.1,x+2.15,3.2,z+1.9,"oak")
    # The head recedes within the iron rims at either end.
    for y0,y1,inset in ((2.4,3.5,2),(3.5,5.1,.9),(5.1,9.5,0),(9.5,11,.9),(11,12.1,2)):
        box(m,2.1+inset,y0,3.3,13.9-inset,y1,12.6,{"*":"oak","north":"oak_cross","south":"oak_cross"})
        for z in (3.55,10.85):
            for x in (1.85+inset,13.55-inset):
                box(m,x,y0,z,x+.55,y1,z+1.15,"hoop")
    for z in (3.55,10.85):
        box(m,4,11.91,z,12,12.34,z+1.17,"hoop")
    box(m,7.65,5.85,2.62,10.9,8.05,3.55,"hoop")
    box(m,8.28,6.35,1.17,10.27,7.65,2.9,"brass")
    box(m,8.35,5.28,.85,9.9,6.9,2.1,"brass")
    box(m,9,7.55,1.97,9.8,8.8,2.65,"iron")
    box(m,7.77,8.56,1.7,11.05,9.3,2.82,"red_oxide")
    box(m,6.4,.05,.28,12.9,.55,3.28,"hoop")
    for x in (6.55,8.42,10.3,12.18):
        box(m,x,.55,.48,x+.47,.8,3.1,"brass")
    return m


def bottle(m, x, y, z, mat, width, height):
    box(m,x,y,z,x+width,y+height*.63,z+width,mat)
    step = width*.13
    box(m,x+step,y+height*.63,z+step,x+width-step,y+height*.76,z+width-step,mat)
    box(m,x+width*.31,y+height*.76,z+width*.31,x+width*.69,y+height,z+width*.69,mat)
    box(m,x+width*.24,y+height-.45,z+width*.24,x+width*.76,y+height+.14,z+width*.76,"pale")


def bottle_pigeonholes():
    m = []
    box(m,.55,.8,15,15.45,14.9,16,"tar_cross")
    for x in (.25,5.21,10.3,14.85):
        box(m,x,.5,9,x+.9,15.05,15.1,"oak")
    for y in (.4,7.5,14.8):
        box(m,.15,y,8.7,15.85,y+.85,15.7,"oak_cross")
    for x,y,z,c,w,h in ((1.7,1.25,10,"blue",1.95,4.8),(6.48,1.25,9.8,"honey",1.9,5.15),
                        (11.86,1.25,10.35,"jade",1.75,4.25),(1.55,8.35,10.5,"jade",2,5.2),
                        (11.6,8.35,9.65,"blue",2.2,4.7)):
        bottle(m,x,y,z,c,w,h)
    for y in (1.8,8.9):
        box(m,.6,y,9.05,15.4,y+.55,9.75,"brass")
    return m


def washer(m,x,y,z,size,mat):
    band=size*.25
    for xx in (x,x+size-band):
        box(m,xx,y,z,xx+band,y+.35,z+size,mat)
    for zz in (z,z+size-band):
        box(m,x+band,y,zz,x+size-band,y+.35,zz+band,mat)


def mess_table():
    m = []
    table(m,10.6)
    box(m,1.6,10.6,3.05,14.3,10.81,12.95,"felt")
    for x,z,mat in ((3,5.25,"brass"),(4.65,6.55,"steel"),(10.4,9.35,"brass")):
        washer(m,x,10.81,z,1.5,mat)
    # Goblin cup, with a recess and a little handle. Most of the green inset stays clear.
    box(m,11.1,10.81,4.15,13.2,12.75,6.25,{"*":"tar","up":"track"})
    box(m,11.5,12.75,4.52,12.8,12.88,5.86,"honey")
    box(m,13.2,11.15,4.75,13.9,12.2,5.63,"hoop")
    return m


def rag_hammock():
    m = []
    for x in (1.1,28.8):
        box(m,x-.6,0,3.5,x+2.7,1.2,12.5,"tar_cross")
        box(m,x,1.2,6.9,x+2.1,14.9,9.1,"oak")
        box(m,x-.15,12.15,6.67,x+2.25,13.65,9.32,"rope")
    # Broad sections make a double curvature: sag along its length, rolled sides across its width.
    stations = [(4.55,6.5,10.4,5.7),(6.5,8.65,9.05,4.5),(8.65,11.5,7.8,3.85),
                (11.5,14,6.98,3.65),(14,18,6.65,3.6),(18,20.5,6.98,3.65),
                (20.5,23.35,7.8,3.85),(23.35,25.5,9.05,4.5),(25.5,27.45,10.4,5.7)]
    for x,X,y,inset in stations:
        box(m,x,y,inset,X,y+.85,16-inset,"canvas")
        for z in (inset-.18,15.33-inset):
            box(m,x,y+.63,z,X,y+1.31,z+.85,"sail")
        if 8<x<12:
            box(m,x+.12,y+.84,6.7,X-.1,y+1,9.2,"stripe")
    for x,X in ((2.8,5.2),(26.8,29.25)):
        box(m,x,11.23,7.4,X,12.86,8.6,"rope")
        box(m,x+.38,10.98,6.45,X-.15,11.76,9.57,"rope")
    return m


def sailcloth_privacy_screen():
    m = []
    for x in (.75,13.65):
        box(m,x-.55,0,4.25,x+1.9,1.1,11.4,"tar_cross")
        box(m,x,1.1,7.35,x+1.4,30.3,8.92,"oak")
    box(m,.45,28.7,7.08,15.55,30.3,9.12,"tar_cross")
    box(m,.62,3.25,7.42,15.38,4.45,8.85,"oak_cross")
    for i,(x,X) in enumerate(((1.85,4.3),(4.3,6.85),(6.85,9.42),(9.42,12),(12,13.8))):
        z=6.55+(.88 if i%2 else 0)
        bottom=(3.4,3.8,3.3,4.15,4.5)[i]
        box(m,x,bottom,z,X,27.85,z+1.05,"sail" if i!=4 else "canvas")
        box(m,(x+X)/2-.28,27.85,z+.32,(x+X)/2+.28,29.28,8.65,"rope")
        box(m,x,bottom+1.1,z-.1,X,bottom+1.85,z+.04,"stripe")
    # A small frayed repair and peg rail on the changing side.
    box(m,2.3,10,6.32,4.08,13.15,6.6,"canvas")
    box(m,1.6,23,8.73,14.3,24.6,9.47,"oak_cross")
    for x in (3,7.75,12.55):
        box(m,x,23.66,9.4,x+.8,24.35,10.9,"brass")
    return m


def weighted_chart_table():
    m = []
    table(m,11.5)
    box(m,1.3,11.5,2.75,14.3,11.76,13.3,{"*":"pale","up":"basin_chart!"})
    # A toothed pressure washer pins the map's corner. The underlying chart remains visible in the bore.
    washer(m,1.65,11.76,3.03,2.65,"hoop")
    for x,z in ((1.39,3.85),(4.1,3.85),(2.5,2.78),(2.5,5.47)):
        box(m,x,11.78,z,x+.76,12.12,z+.76,"hoop")
    washer(m,11.66,11.76,10.89,1.88,"brass")
    box(m,13.95,11.5,3.31,15.13,12.3,8.24,"sail")
    for z in (4.05,7.13):
        box(m,13.87,11.53,z,15.21,12.39,z+.33,"rope")
    return m


def swivel_spyglass():
    m = []
    for start,end in (((2.65,.75,5.4),(7.45,8.65,5.4)),((13.35,.75,5.4),(8.55,8.65,5.4))):
        beam(m,"oak",start,end,1.36,1.4,"z")
    beam(m,"oak",(8,.78,13.55),(8,8.6,6.28),1.42,1.4,"x")
    for x,z in ((2.65,5.4),(13.35,5.4),(8,13.55)):
        box(m,x-.78,0,z-.8,x+.78,1.36,z+.8,"hoop")
    box(m,6.7,7.9,4.9,9.3,9.55,7.25,"brass")
    box(m,7.4,9.45,5.56,8.6,11.2,6.8,"iron")
    for x in (5.85,9.37):
        box(m,x,10.45,4.5,x+.78,12.65,8.3,"brass")
    # Telescoping tubes and stepped eyepiece with an inset aqua objective.
    tilt=("x",12.5,[8,12.4,7])
    for z,Z,w,mat in ((1.4,6.4,2.05,"tar"),(6.4,10.3,1.57,"brass"),
                      (10.3,13.1,1.06,"tar"),(13.1,14.35,1.3,"hoop")):
        box(m,8-w,12.45-w,z,8+w,12.45+w,Z,mat,tilt)
    box(m,5.76,10.21,1.05,10.24,14.69,2.1,{"*":"brass","north":"lens!"},tilt)
    for z in (4.7,8.7):
        w=2.13 if z<5 else 1.64
        box(m,8-w,12.45-w,z,8+w,12.45+w,z+.48,"hoop",tilt)
    return m


def tide_staff():
    m = []
    box(m,5.05,0,14.1,10.95,16,16,"tar")
    box(m,5.64,0,13.62,10.36,16,14.35,{"*":"pale","north":"tide_marks!"})
    for y in (.55,14.5):
        for x in (5.2,10.12):
            box(m,x,y,13.77,x+.65,y+.73,14.4,"brass")
    return m


def sounding_ledger():
    m = []
    box(m,1.15,.05,3.45,12.55,.65,13.55,"stripe")
    for x in (1.48,7.12):
        box(m,x,.65,3.8,x+5.3,1.43,13.16,{"*":"sail","up":"ledger_page!"})
    box(m,6.73,.65,3.56,7.13,1.6,13.29,"tar")
    box(m,12.65,.05,4.4,15.15,2.5,6.95,"blue")
    box(m,13,2.5,4.72,14.82,2.98,6.61,{"*":"hoop","up":"track"})
    beam(m,"pale",(14,2.6,5.75),(10.75,8.25,5.75),.48,.54,"z")
    for x,y,w in ((11.55,6.0,1.4),(10.85,7.05,1.55),(10.3,8.2,1.05),(9.93,9.22,.64)):
        box(m,x,y,5.39,x+w,y+1.17,6.05,"sail")
    return m


def parrot_perch():
    m = []
    box(m,2.65,0,4.6,13.35,1.3,11.9,"tar_cross")
    box(m,4.05,1.3,5.7,11.95,2.18,10.8,"oak_cross")
    box(m,7.05,2.18,7.2,8.95,13.75,9.15,"oak")
    box(m,2.25,12.8,6.9,13.75,14.2,9.2,"rope")
    box(m,8.5,8.3,7.7,13.4,9.2,8.75,"iron")
    box(m,11.25,9.2,6.75,14.65,10.65,9.9,{"*":"oxide","up":"tar"})
    for x,z in ((11.8,7.35),(12.88,7.8),(13.47,8.67)):
        box(m,x,10.65,z,x+.61,10.94,z+.58,"pale")
    box(m,3.83,10.35,7.6,4.47,12.85,8.42,"cable")
    box(m,3.15,9.45,6.95,5.15,10.62,9.05,"brass")
    box(m,2.85,8.74,6.67,5.45,9.62,9.33,{"*":"brass","down":"track"})
    box(m,3.8,8.18,7.72,4.48,8.86,8.35,"iron")
    return m


def rag_signal_pennants():
    m = []
    # Returning to the ceiling at both edges lets a run of these read as a single halyard.
    for x in (.12,15):
        box(m,x,14.3,7.35,x+.86,16,8.55,"iron")
    for a,b,h in ((.45,2.7,14.5),(2.65,5.5,13.8),(5.45,10.55,13.15),
                  (10.5,13.35,13.8),(13.3,15.55,14.5)):
        box(m,a,h,7.58,b,h+.8,8.39,"rope")
    # A swallowtail, a patched broad pendant and a long narrow triangular one.
    box(m,1.75,8.35,7.41,5.02,13.9,8.12,"stripe")
    box(m,1.75,6.95,7.44,2.72,8.45,8.12,"stripe")
    box(m,4.1,6.95,7.44,5.02,8.45,8.12,"stripe")
    box(m,1.75,10.55,7.28,5.02,11.55,7.54,"sail")
    box(m,6.15,7.1,7.61,10.12,13.48,8.35,"canvas")
    box(m,6.3,7.8,7.45,8.05,9.45,7.72,"sail")
    box(m,11.25,10.1,7.4,14.37,13.93,8.04,"sail")
    box(m,11.85,8.2,7.43,14.37,10.2,8.04,"sail")
    box(m,12.77,6.45,7.44,14.37,8.35,8.04,"stripe")
    return m


DESIGNS = (
    spliced_fluke_anchor, snatch_block_hook, hawser_coil, rivet_bucking_bench,
    crawler_tread_rack, bilge_pump_outlet, hull_rib_bar_front, header_keg,
    bottle_pigeonholes, mess_table, rag_hammock, sailcloth_privacy_screen,
    weighted_chart_table, swivel_spyglass, tide_staff, sounding_ledger,
    parrot_perch, rag_signal_pennants,
)
MULTIPART = {"spliced_fluke_anchor": (2,3), "rag_hammock": (2,1), "sailcloth_privacy_screen": (1,2)}


def model(name, mesh, elements):
    textures = {key: MATERIAL.get(key, FREIGHT + key) for key in sorted(texture_names(mesh))}
    particle = next((textures[k] for k in ("oak", "tar", "iron", "sail", "rope") if k in textures),
                    next(iter(textures.values())))
    write("models/block/"+name, {"parent":"minecraft:block/block", "textures":{"particle":particle, **textures},
                                 "elements":elements})


def generate():
    surfaces()
    for design in DESIGNS:
        name = design.__name__
        mesh = design()
        if name in MULTIPART:
            width,height = MULTIPART[name]
            cells = [(width-1-right,up,0) for up in range(height) for right in range(width)]
            for part,elements in enumerate(split_model(name,mesh,cells)):
                model(f"{name}_{part}",mesh,elements)
            elements = scaled_elements(mesh)
        else:
            elements = [element(f,t,mat,rotation=opts.get("rotation")) for f,t,mat,opts in map(unpack,mesh)]
        finish_elements(elements)
        model(name,mesh,elements)


if __name__ == "__main__":
    generate()


