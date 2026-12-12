"""Machine faces, pressure indicators and a paired, directional airlock. OpenAI Codex (GPT-6)."""
from PIL import Image,ImageDraw
from wayfarer_art import P,plate,save


def machine():
    for face in ("","_on","_side","_top"):
        im=Image.new("RGB",(16,16))
        for y in range(16):
            for x in range(16):im.putpixel((x,y),plate('ivory',x,y,16,16))
        d=ImageDraw.Draw(im)
        d.rectangle((1,1,14,14),outline=P['steel'][2])
        if face in ("","_on"):
            color=P['teal'][1] if face else P['gold'][1]
            d.rectangle((2,2,13,13),P['ink'][3])
            # Two eyes above a recessed bank of directional vent vanes.
            d.rectangle((3,3,8,6),P['teal'][4])
            d.line([(3,5),(5,5),(6,3),(7,5),(8,5)],color)
            d.rectangle((10,3,12,5),color)
            for y in (8,10,12):
                d.line((3,y,12,y),P['steel'][2])
                d.line((4,y,10,y),P['steel'][1])
            for x in (1,14):d.line((x,5,x,10),color)
        elif face=="_side":
            d.rectangle((2,3,13,12),P['ink'][2],P['steel'][1])
            for x,pal in [(5,"teal"),(10,"gold")]:
                d.rectangle((x-1,4,x+1,11),P[pal][2])
                d.line((x-1,5,x-1,9),P[pal][0])
                for y in (6,10):d.line((x-1,y,x+1,y),P['steel'][2])
        else:
            d.rounded_rectangle((3,3,12,12),3,P['ink'][2],P['steel'][3])
            for y in range(5,12,2):d.line((5,y,10,y),P['steel'][1])
            d.line((6,1,9,1),P['red'][2])
        save(im,"block/station_life_support"+face)


def doors():
    for state,pal in [('closed','red'),('cycling','gold'),('open','teal')]:
        for back in (False,True):
            im=Image.new('RGB',(16,32))
            for y in range(32):
                for x in range(16):
                    color=plate("ivory",x%8,y,8,32)
                    if x in (0,15,7,8):color=P['ink'][2 if x in (0,8) else 3]
                    if x in (1,14):color=P['steel'][2]
                    if y in (0,31):color=P['steel'][3]
                    if x in (0,15) and y%16 in (4,5,6,7):color=P[pal][1]
                    if x in (2,13) and y in (2,29):color=P['steel'][3]
                    if 2<=x<=13 and 23<=y<=26:
                        color=P['ink'][2] if (x+y)%6<3 else P['steel' if back else 'gold'][1]
                    im.putpixel((x,y),color)
            d=ImageDraw.Draw(im)
            for x in (3,9):
                d.rectangle((x,5,x+3,12),P['teal'][4],P['ink'][2])
                d.line((x+1,6,x+1,10),P['teal'][2])
                d.point((x+2,6),P['ice'][1])
            for x in (4,10):
                d.rectangle((x,2,x+1,2),P[pal][1])
            for x,sign in [(5,-1),(10,1)]:
                d.line([(x,15),(x+2*sign,17),(x,19)],P['ink'][2])
                d.line([(x+sign,15),(x+3*sign,17),(x+sign,19)],P['steel'][2])
            d.rectangle((6,16,9,18),P['ink'][3])
            d.line((7,17,8,17),P[pal][1])
            for half,y in [('lower',16),('upper',0)]:
                save(im.crop((0,y,16,y+16)),f"block/pressure_bulkhead_{half}_{state}"+("_back" if back else ""))


if __name__=="__main__":
    machine()
    doors()
