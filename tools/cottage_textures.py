"""Thirty-two pixel material tiles for the Christmas cottage. All coordinates belong to a repeating tile."""
import math
from PIL import Image, ImageDraw

ROSE = "#bd7183"
CREAM = "#f5e4ca"
PALE = "#fff4db"
PINK = "#eab5b5"
BERRY = "#9b344e"
WINE = "#6d2945"
BRASS = "#c49350"
GOLD = "#f1cd80"
IRON = "#453947"
SPRUCE = "#738174"


def canvas(color):
    image = Image.new("RGBA", (32, 32), color)
    return image, ImageDraw.Draw(image)


def bow(draw, x, y, size=1, shade=WINE, silk=BERRY, light=PINK):
    """Two folded loops, a square knot and forked ribbon ends."""
    def path(points):
        return [(x+px*size, y+py*size) for px, py in points]
    for side in (-1, 1):
        def mirrored(points):
            return path([(side*px, py) for px, py in points])
        draw.polygon(mirrored([(0,0),(2,-2),(5,-3),(5,0),(4,2),(1,1)]), fill=shade)
        draw.line(mirrored([(1,0),(3,-1),(4,-2)]), fill=light, width=size)
        draw.polygon(mirrored([(0,1),(2,1),(4,5),(2,4),(2,6)]), fill=silk)
    draw.rectangle(path([(-1,-1),(1,1)]), fill=silk)
    draw.point((x,y-1), fill=light)


def rose(draw, x, y):
    draw.polygon([(x-6,y+1),(x-3,y+1),(x,y+4),(x-4,y+3)], fill=SPRUCE)
    draw.polygon([(x+2,y),(x+6,y-2),(x+5,y+1),(x+2,y+3)], fill="#87947c")
    draw.polygon([(x-3,y-2),(x-1,y-4),(x+2,y-3),(x+4,y-1),(x+3,y+2),(x,y+4),(x-3,y+2)],
                 fill="#ae5469")
    draw.line([(x-2,y),(x-2,y-2),(x+1,y-3),(x+3,y-1)], fill="#da9195")
    draw.line([(x+2,y),(x,y+2),(x-1,y+1)], fill="#edb6ac")
    draw.point((x,y), fill=BERRY)


def beadboard():
    image, d = canvas("#e4a9ad")
    for x in range(0,32,8):
        d.line((x,0,x,31), fill="#b9707f")
        d.line((x+1,0,x+1,31), fill="#f1c0bd")
        d.line((x+6,0,x+6,31), fill="#db9ea5")
        d.line((x+7,0,x+7,31), fill="#ca8b97")
        y = x//2 + 4
        d.line((x+3,y,x+3,y+6),fill="#dda2a7")
    return image


def wallpaper():
    image, d = canvas("#f4e5d2")
    for x in range(-40,48,16):
        for y in range(-32,50,16):
            x0 = x+(8 if y%32 else 0)
            d.line([(x0-8,y-16),(x0-4,y-10),(x0-6,y-6),(x0,y)], fill="#d9c4a6")
            d.line([(x0+8,y-16),(x0+4,y-10),(x0+6,y-6),(x0,y)], fill="#e0cbb0")
            d.line([(x0-5,y-8),(x0-3,y-9)], fill="#93a08c")
            rose(d,x0,y)
    return image


def wainscot():
    image, d = canvas("#e7d4bb")
    for y,c in [(0,PALE),(1,GOLD),(2,BRASS),(3,"#b99a83"),(4,CREAM),(27,PALE),
                (28,"#c8ac94"),(29,"#ddc7aa"),(30,PALE),(31,"#c5a790")]:
        d.line((0,y,31,y), fill=c)
    for x in (0,16):
        d.rectangle((x+2,6,x+13,25), outline="#c4aa96")
        d.rectangle((x+3,7,x+12,24), outline="#fff1d6")
        d.rectangle((x+4,8,x+11,23), fill="#ecdbc3")
        d.line((x+4,8,x+4,23),fill="#ddc4af")
    return image


def frieze():
    image, d = canvas(CREAM)
    for y,c in [(1,BRASS),(2,GOLD),(28,"#d7bca4"),(29,BRASS),(30,PALE)]:
        d.line((0,y,31,y), fill=c)
    for offset in (-16,16,48):
        points=[(offset+x, 10+round(8*math.cos(x*math.pi/32)**2)) for x in range(-16,17)]
        for delta,color in ((1,"#bc7d88"),(0,ROSE),(-1,PINK)):
            d.line([(x,y+delta) for x,y in points],fill=color)
    for x in (0,32):
        bow(d,x,10)
    d.polygon([(15,20),(17,20),(17,22),(16,24),(15,22)],fill=GOLD)
    return image


def checkerboard():
    image, d = canvas("#ae8e86")
    for row in range(2):
        for col in range(2):
            x, y = col*16, row*16
            dark=(row+col)%2 == 1
            face,light,shadow = ("#c78792","#dda3a7","#b97886") if dark else ("#efdeca","#faebd7","#deccb9")
            d.rectangle((x+1,y+1,x+15,y+15), fill=face)
            d.line([(x+1,y+14),(x+1,y+1),(x+14,y+1)], fill=light)
            d.line([(x+14,y+15),(x+15,y+15),(x+15,y+2)], fill=shadow)
            d.line([(x+4,y+13),(x+6,y+12),(x+7,y+10)],fill=shadow)
    return image


def pearl():
    # Iridescent lozenges, with every half tile completed by the next block.
    image, d=canvas("#b6a7a4")
    nacre=(("#f0dace","#f9e9d6"),("#c7d5ce","#e2e5d6"),("#e0c7ce","#eee1de"),("#e0d9c1","#f9ebce"))
    for row in range(-1,6):
        for col in range(-1,4):
            x, y = col*16+(row%2)*8, row*8
            face, sheen=nacre[(col*2+row)%4]
            d.polygon([(x,y-7),(x+7,y),(x,y+7),(x-7,y)],fill=face)
            d.line([(x-6,y),(x,y-6),(x+4,y-2)],fill=sheen)
            d.line([(x-2,y+4),(x+4,y-2)],fill=sheen)
    return image


def parquet():
    image,d=canvas("#b1856f")
    for y in range(32):
        for x in range(32):
            # Chevron strips reverse direction after each eight-pixel stave.
            v = (y+(x%8 if (x//8)%2 else 7-x%8))%8
            c=("#986e5c","#cca18a","#c29a80","#bb927b","#c19880","#c49c84","#be957e","#b48b75")[v]
            d.point((x,y),fill=c)
    for x,y in ((8,8),(24,24)):
        bow(d,x,y,shade="#875a61",silk="#b97e78",light="#efd2a2")
    return image


def shingles():
    image,d=canvas(WINE)
    for row in range(-1,5):
        y=row*8-2
        for col in range(-1,3):
            x=col*16+(row%2)*8
            dark = (col+row)%2
            d.polygon([(x,y),(x+15,y),(x+15,y+4),(x+12,y+7),(x+10,y+8),(x+5,y+8),(x+1,y+6),(x,y+5)],
                      fill="#a9445d" if dark else "#b04c64",outline="#87384f")
            d.line([(x+1,y+4),(x+3,y+5),(x+6,y+7),(x+10,y+7),(x+13,y+5)],fill="#ce7881")
            d.line((x+3,y+1,x+8,y+1),fill="#bd5b70")
    return image


def window():
    image,d=canvas((0,0,0,0))
    d.rectangle((0,0,31,31),outline="#986b65",width=2)
    d.rectangle((1,1,30,30),outline=CREAM,width=1)
    # The lead channels turn near-clear glass into a central leaded rose.
    d.line((15,2,15,29),fill="#9e8276",width=2)
    d.line((2,15,29,15),fill="#9e8276",width=2)
    for x,y in [(10,10),(16,10),(10,16),(16,16)]:
        d.ellipse((x,y,x+5,y+5), fill="#e9a7b0",outline="#ab777f")
    d.rectangle((14,14,17,17),fill=GOLD)
    for x,y in [(5,5),(24,5),(5,24),(24,24)]:
        d.polygon([(x,y-2),(x+2,y),(x,y+2),(x-2,y)],fill="#dfb6b5")
    return image


def door():
    image=Image.new("RGBA",(32,64),"#d59aa3")
    d=ImageDraw.Draw(image)
    for left,top,right,bottom in [(4,4,27,29),(4,35,15,57),(17,35,27,57)]:
        d.rectangle((left,top,right,bottom),fill="#e8beb7",outline="#a9747f")
        d.line([(left+1,bottom-1),(left+1,top+1),(right-1,top+1)],fill=CREAM)
        d.rectangle((left+3,top+3,right-2,bottom-2),outline="#d09c9c")
    for x in (1,29):
        d.line((x,0,x,63), fill="#efc7bd")
    for y in (1,32,60):
        d.line((2,y,29,y), fill="#c28d94")
    bow(d,16,15,2,shade="#975767",silk="#b87580",light="#f9dbc0")
    d.rectangle((3,30,5,37),fill=BRASS,outline="#976c58")
    d.line((3,32,7,32),fill=GOLD)
    d.line((4,33,7,33),fill="#ac8055")
    return image


def rail_lace():
    # A half bow meets its mirror on the seam shared by neighboring fence arms.
    image=Image.new("RGBA",(16,16),(0,0,0,0)); d=ImageDraw.Draw(image)
    d.line([(0,7),(3,4),(8,2),(11,3),(10,6),(6,8),(1,8)], fill=IRON,width=2)
    d.line([(1,7),(4,5),(8,3)],fill="#9b776d")
    d.line([(1,8),(5,9),(9,12),(8,13)],fill=IRON,width=2)
    d.rectangle((0,6,1,9),fill=BRASS)
    d.line((14,0,14,15),fill=IRON,width=2)
    return image


def fascia_lace():
    image=Image.new("RGBA",(32,12),(0,0,0,0));d=ImageDraw.Draw(image)
    d.rectangle((0,0,31,3),fill=CREAM)
    d.line((0,1,31,1),fill=GOLD)
    for x in range(-8,34,8):
        d.polygon([(x,3),(x+8,3),(x+7,6),(x+5,8),(x+4,10),(x+3,8),(x+1,6)],fill="#e3c8b0")
        d.polygon([(x+1,3),(x+7,3),(x+6,6),(x+4,8),(x+2,6)],fill="#ffefd2")
        d.rectangle((x+3,4,x+4,5),fill=(0,0,0,0))
        d.point((x+4,9),fill=GOLD)
    # A square sprite avoids non-power-of-two resampling at block atlas stitch.
    square=Image.new("RGBA",(32,32),(0,0,0,0));square.paste(image,(0,0))
    return square


def column():
    image,d=canvas("#eddbc2")
    tone=("#ac9288","#d6bcab","#f6e3c8","#fff0d3","#f5e3c8","#e9d2b9","#dac0ad","#b99d90")
    for x in range(32):
        d.line((x,0,x,31),fill=tone[x%8])
    return image


def varnish(base, light, dark):
    image,d=canvas(base)
    for x,y,length in ((2,3,7),(7,17,5),(11,5,6),(14,24,5),(21,12,6),(28,20,7)):
        d.line((x,y,x,y+length),fill=light)
        d.line((x+2,y+2,x+2,y+length-1),fill=dark)
    return image


def draw_all(save):
    tiles={
        "blush_beadboard":beadboard(), "winter_rose_wallpaper":wallpaper(), "ivory_wainscot":wainscot(),
        "ribbon_frieze":frieze(), "checkerboard_tile":checkerboard(), "pearl_mosaic":pearl(), "bow_parquet":parquet(),
        "cranberry_shingles":shingles(), "rose_casement":window(), "fluted_column":column(),
        "lace_fascia":fascia_lace(), "bow_railing":rail_lace(), "ivory_enamel":varnish(CREAM,PALE,"#ddc9b4"),
        "brushed_brass":varnish(BRASS,"#dbb676","#b48648"), "iron":varnish(IRON,"#66505a","#40343f"),
        "cedar":varnish("#987365","#b18c73","#89685d")
    }
    leaf=door()
    tiles["ribbon_door_top"]=leaf.crop((0,0,32,32))
    tiles["ribbon_door_bottom"]=leaf.crop((0,32,32,64))
    for name,image in tiles.items():
        save(image,"block","cottage_"+name)
    icon=Image.new("RGBA",(32,32))
    icon.paste(leaf.resize((14,28),Image.Resampling.NEAREST),(9,2))
    save(icon,"item","cottage_ribbon_door")

