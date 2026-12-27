"""Four angles recorded by the polished eye. Original Jugcraft art by OpenAI Codex (GPT-6)."""
from PIL import ImageDraw
from martian_art import colors,store,BLUE,GOLD
from quay_ware import canvas
from canal_art import paint
import lunar_groves as kit


def generate():
    inks=[colors(line) for line in [
        "221e41 413157 794571 ad5562 d37857 f6a161 ffd788 fff1b6",
        "382132 6a3531 994835 c75e39 e87b42 f39d5c fdd896 fff2bb",
        "191737 48203e 793248 ae3a37 dc5724 f48e29 ffc43b fffbc3",
        "0b1330 161e45 2a3263 404184 605cac 877ddb 8fcceb e0fff7"]]
    for i,p in enumerate(inks):
        # Mask left in shadow. The ridges exchange light and shade as the glass tilts.
        im=canvas(p[0])
        mask=["....333333....","..3344444433..",".334455445443.",
              ".344555555544.","23443344333442","24321045012342",
              "23333455333332","23444355444432","23433355333432",
              ".332325523233.",".332333333233.","..3234444432..",
              "..3221111122..","...33344333...","....234432....",".....2222....."]
        for y,row in enumerate(mask):
            for x,v in enumerate(row):
                if v==".":continue
                side=(1 if i==0 else -1 if i==2 else 0)*(1 if x<7 else -1)
                tone=max(0,min(7,int(v)+side-(1 if i==3 else 0)))
                im.putpixel((x+1,y),p[tone]+(255,))
        paint(im,9,5,"676 353",BLUE if i!=2 else GOLD)
        if i==2:paint(im,10,5,"7.... .7... ..7.. ...7. ....7",GOLD)
        if i==3:paint(im,0,0,"7..............6 ...5.........7.. .6..............",p)
        store("mesa_afterimage_"+str(i),im)

        # A brass bezel around an inset panorama. The gold line meets the
        # doorway only at the sunset setting. The latter half of the image
        # remains a real miniature landscape on all faces of the block.
        lens=canvas(BLUE[0])
        d=ImageDraw.Draw(lens)
        for n,c in enumerate([BLUE[2],BLUE[5],GOLD[3],BLUE[0]]):
            d.rectangle((n,n,15-n,15-n),outline=c)
        for y in range(4,12):d.line((4,y,11,y),p[min(5,y-2)])
        for x,y in [(2,2),(12,2),(2,12),(12,12)]:paint(lens,x,y,"76 42",GOLD)
        paint(lens,4,7,"....1... ...111.. ..12221. .1127211 11117111",p)
        x,y=[(4,6),(7,4),(10,6),(5,4)][i]
        paint(lens,x,y,"77 76",p)
        if i==2:paint(lens,8,7,"..7 .7. 7.. 7..",GOLD)
        store("polished_martian_eye_"+str(i),lens)
    for key in ("mesa_afterimage","polished_martian_eye"):
        states={}
        for i in range(4):
            tile=key+"_"+str(i)
            kit.parent(tile,"cube_all",all=tile)
            states["light_angle="+str(i)]=kit.ref(tile)
        kit.state(key,states)
        kit.item(key,key+"_2")
        kit.loot(key)
    kit.tags("block",["mesa_afterimage","polished_martian_eye"],"mineable/pickaxe","blocks_motion_no_leaves")
    return {
        "mars.jugcraft.mirror_0":"Dawn. A bright disc moves in the glass. Turn it forward by hand or sneak to turn back.",
        "mars.jugcraft.mirror_1":"Noon. The stair is in shadow. Turn the glass once more to catch the last light.",
        "mars.jugcraft.mirror_2":"Sunset. Follow the glints to the river temple entrance at X %s, Y %s, Z %s. Sneak and use to leave sunset.",
        "mars.jugcraft.mirror_3":"Night. Two moons shine in the glass. Seek the last ray before dark.",
        "mars.jugcraft.print":"You caught the face in a stone print. Place it and turn the light by hand.",
        "mars.jugcraft.print_0":"Dawn lights one cheek.",
        "mars.jugcraft.print_1":"At noon the face dissolves into ridges.",
        "mars.jugcraft.print_2":"At sunset one polished eye looks toward the stair.",
        "mars.jugcraft.print_3":"Night settles over the old sea."
    }
