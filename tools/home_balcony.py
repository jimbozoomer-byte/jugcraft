"""Modular iron and brass balustrades. Side models extend north to the next post."""
from home_art import model
from blush_art import bar as b, cut

RAILS={"college_balustrade":("Frostward Iron Balustrade","iron_ingot","iron","gilt"),
       "college_ivory_rail":("Frostward Ivory Balustrade","quartz","linen","bronze")}
CATALOG={k:(title,mat+" iron_bars gold_nugget","pickaxe",4,"balustrade") for k,(title,mat,_,_) in RAILS.items()}
CATALOG["college_post_light"]=("Star Post Lantern","lantern gold_nugget amethyst_shard iron_nugget","pickaxe",1,"facing")


def post(iron,gold):
    return [b(8,0,8,5,1,5,iron),b(8,1,8,3,13,3,iron),b(8,1,8,4,.7,4,gold),
            b(8,13,8,4,.8,4,gold),b(8,14,8,4,1,4,iron),b(8,15,8,2,1,2,gold)]


def side(iron,gold):
    return [b(8,4,3.25,1.5,1.25,6.5,iron),b(8,12,3.25,1.8,1,6.5,iron),
            b(8,12.94,3.25,1.9,.26,6.5,gold),b(8,5.25,3.48,.73,6.75,.73,iron),
            b(8,8,3.48,1,1,1,gold)]


def lamp():
    p=[b(8,0,8,4,.9,4,"iron"),b(8,.9,8,2,1.2,2,"gilt"),b(8,2.1,8,8,.9,8,"iron"),
       b(8,3,8,6.8,7,6.8,"butter"),b(8,10,8,9,.8,9,"bronze"),
       b(8,10.8,8,7,.8,7,"iron"),b(8,11.6,8,4,.9,4,"iron"),b(8,12.5,8,1.6,1.1,1.6,"gilt")]
    for x in (4.4,11.6):
        for z in (4.4,11.6):p.append(b(x,3,z,.8,7,.8,"iron"))
    for z in (4.45,11.55):
        p+=cut(["..a..","..a..","aabaa","..a..","..a.."],8,9,z,.97,.22,a="bronze",b="college_velvet")
    return p


def models():
    out={"college_post_light":model(lamp(),"iron",gui=1.2)}
    for k,(_,_,iron,gold) in RAILS.items():
        out[k+"_post"]=model(post(iron,gold),iron)
        out[k+"_side"]=model(side(iron,gold),iron)
        display=post(iron,gold)
        for x in (3.25,12.75):
            display.extend([b(x,4,8,6.5,1.25,1.5,iron),b(x,12,8,6.5,1,1.8,iron),
                            b(x,12.94,8,6.5,.26,1.9,gold),b(x,5.25,8,.73,6.75,.73,iron),
                            b(x,8,8,1,1,1,gold)])
        out[k]=model(display,iron)
    return out
