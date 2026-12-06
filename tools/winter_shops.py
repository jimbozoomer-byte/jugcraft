"""The chocolatier and the Bluebell toy shop. Original voxel models, north facing."""
import json
from asset_png import save_rgba
from home_art import color, noise, paint
from bluebell_art import b, bow, cut, disk, heart, star, bead, bake
from bluebell_data import recipe, piece
from model_writer import FACING_Y

PALETTES = {
    "cacao": "291526 321e2c 3c2530 482b32",
    "milkbar": "623328 743b2e 854635 99513b",
    "nougat": "b06942 c17b4a db9459 eba969",
    "vanilla": "f4cfa3 f9dfb8 fff0ce fff7df",
    "pistachio": "368572 4e9981 77bf98 a9d7a0",
    "foil": "b46526 d3913a f7bf55 ffe188",
    "cherry": "991634 b92338 d73142 fa5446",
    "raspberry": "76203b 97254c af3457 cb4167",
}


def ring(x,y,z,r,h,t,mat):
    return [b(x,y,z+s*(r-t/2),2*r,h,t,mat) for s in (-1,1)]+[
        b(x+s*(r-t/2),y,z,t,h,2*r-2*t,mat) for s in (-1,1)]


def sweet(x,y,z,i):
    coat=("milkbar","cacao","vanilla","raspberry","pistachio","cacao")[i%6]
    top=("vanilla","pistachio","milkbar","cherry","cacao","foil")[i%6]
    out=[b(x,y,z,2.55,.35,2.55,"foil"),b(x,y+.35,z,2.2,1.25,2.2,coat)]
    if i%3==0:
        out += [b(x+s*.38,y+1.6,z,.23,.22,1.94,top) for s in (-1,1)]
    elif i%3==1:
        out += [b(x,y+1.6,z,1.45,.36,1.45,coat),bead(x,y+2.24,z,.6,top)]
    else:
        out += [b(x,y+1.6,z,1.8,.25,1.8,top),b(x,y+1.85,z,.55,.23,.55,coat)]
    return out


def counter(toy=False):
    dark,mid,light,cap=("night","blue","silk","sugar") if toy else ("cacao","milkbar","nougat","vanilla")
    out=[b(8,0,8,16,1.8,15,dark),b(8,1.8,8,16,12,14,mid),
         b(8,13.8,8,16,.55,15.8,"foil"),b(8,14.35,8,16,1.65,16,cap)]
    for x in (4,12):
        out += [b(x,3,.9,7,9.8,.38,dark),b(x,3.6,.64,6,8.6,.24,light),
                b(x,4.1,.45,5,7.6,.18,mid),b(x,9,.22,2,.45,.36,"foil")]
    return out


def chocolate_case():
    # Open glass front with fine brass rails. Products occupy two levels under the worktop.
    out=[b(8,0,8,16,2,15,"cacao"),b(8,2,8,16,.5,15,"foil"),
         b(8,2.5,14.85,16,11.5,1,"milkbar"),b(8,14,8,16,.45,16,"foil"),
         b(8,14.45,8,16,1.55,16,"vanilla")]
    for s in (-1,1):
        out.append(b(8+s*7.51,2.5,1,.9,11.5,.9,"foil"))
    for j,y in enumerate((2.5,8.25)):
        out.extend([b(8,y,8,15,.6,13,"raspberry"),b(8,y,1.3,14,.55,.28,"foil")])
        for i,x in enumerate((3,6.35,9.65,13)):
            out.extend(sweet(x,y+.6,3.6,i+2*j))
            out.extend(sweet(x,y+1.6,9,i+2*j+1))
            out.append(b(x,y+.6,9,3,1,3.4,"cacao"))
    return out


def heart_box():
    out=[b(8,0,7,14,.8,9,"cherry"),b(8,.8,7,13.65,.45,8.6,"foil"),
         b(8,1.25,7,13.4,.45,8.4,"raspberry"),b(8,0,12,14,10,1.2,"cherry"),
         b(8,.55,11.34,13,9,.2,"foil"),b(8,.95,11.17,12,8.2,.18,"raspberry"),
         *heart(8,5.35,10.86,1.02,"vanilla")]
    for j,z in enumerate((4.9,8.6)):
        for i,x in enumerate((3,6.33,9.66,13)):out+=sweet(x,1.7,z,i+4*j)
    return out


def fountain():
    out=disk(8,0,8,6.7,1,"cacao")+disk(8,1,8,7,.55,"foil")+disk(8,1.55,8,6.8,.45,"milkbar")
    for y,r in ((2,5),(6,3.7),(10,2.5)):
        out+=disk(8,y,8,r,.65,"foil")+disk(8,y+.65,8,r+.2,.6,"milkbar")
        out+=disk(8,y+1.25,8,r*.51,2.75,"milkbar")
        for s in (-1,1):
            out.append(b(8+s*r*.42,y-.8,8-r,.68,2,.6,"milkbar"))
        out.append(b(8-r*.15,y+1.35,8-r*.51,.38,1.85,.2,"nougat"))
    out+=disk(8,14,8,1.36,.8,"milkbar")+[bead(8,15.3,8,1,"cherry")]
    return out


def tempering():
    out=[b(8,0,8,14,.9,11,"nougat"),b(8,.9,8,13,.35,10,"vanilla")]
    for y,r,h,m in [(1.25,3,1,"bronze"),(2.25,4.3,2.6,"nougat"),(4.85,4.9,1,"foil"),(5.85,4.5,.3,"milkbar")]:
        out+=disk(6.2,y,8,r,h,"milkbar" if m=="bronze" else m)
    out+=[b(5,6,8,2,2.6,.7,"milkbar"),b(5,8.6,8,2,1.2,.7,"vanilla"),b(5,9.8,8,.85,3.6,.7,"cacao")]
    for j in range(2):
        for i in range(3):out.append(b(12.4,1.25+j*.85,5.4+i*2.4,2.7,.82,2.15,("cacao","milkbar")[j]))
    return out


def scales():
    out=[b(8,0,8,9,1,5,"cacao"),b(8,1,8,8,.65,4,"foil"),
         b(8,1.65,8,1,10,1,"foil"),b(8,10.5,8,11,.7,1,"foil"),
         *disk(8,11.65,8,1.1,.9,"foil"),*heart(8,13.7,8,.44,"cherry")]
    for x in (3,13):
        out+=disk(x,4.1,8,2.9,.57,"foil")
        for s in (-1,1):out.append(b(x,4.67,8+2*s,.23,6,.23,"foil"))
        out.append(b(x,10.44,8,.26,.3,4.3,"foil"))
    return out+sweet(3,4.67,8,1)+[b(13,4.67,8,2.4,2,2.4,"slate"),b(13,6.67,8,1,.55,1,"foil")]


def cocoa_tin():
    out=[]
    for x,z,r,h,m in [(5,9,3.65,11,"raspberry"),(11.5,8,2.95,7.6,"pistachio")]:
        out+=disk(x,0,z,r,.6,"foil")+disk(x,.6,z,r-.13,h-.6,m)+disk(x,h,z,r,.8,"foil")
        out+=disk(x,h+.8,z,1.1,.7,"cacao")
        out+=[b(x,h*.26,z-r+.04,3.25,h*.46,.22,"vanilla"),b(x,h*.34,z-r-.1,1.8,h*.3,.14,"milkbar"),
              b(x,h*.36,z-r-.2,.32,h*.26,.1,"nougat")]
    return out


def pirouettes():
    out=disk(8,0,8,4.5,.8,"foil")+disk(8,.8,8,4.35,6,"pistachio")+disk(8,6.8,8,4.5,.48,"foil")
    out+=disk(8,7.28,8,4,.2,"cacao")
    for i,(x,z,h) in enumerate([(6,6,5),(8,6,4),(10,6,6),(5,8,6),(7,8,7),(9,8,6),(11,8,4),(7,10,5),(9,10,7)]):
        out.append(b(x,7.48,z,1.64,h,1.64,"vanilla"))
        for j in range(h//2):
            out.extend([b(x,7.8+2*j,z,1.69,.54,1.69,"milkbar"),b(x+.4,8.32+2*j,z,.89,.38,1.69,"milkbar")])
        out.append(b(x,7.48+h,z,.85,.1,.85,"cacao"))
    return out


def fondue():
    out=[b(8,0,8,15,.75,12,"milkbar"),b(8,.75,8,14,.35,11,"vanilla")]
    out+=disk(8,1.1,9,3.5,1,"cacao")+disk(8,2.1,9,2,1.3,"foil")+disk(8,3.4,9,4,2.4,"cherry")
    out+=disk(8,5.8,9,4.15,.5,"vanilla")+disk(8,6.3,9,3.8,.27,"milkbar")
    for i in range(6):
        x=3+i*2
        out.append(b(x,1.1,4,1.7,1.55,1.6,("cherry","vanilla","nougat")[i%3]))
        if i%3==0:out.append(b(x,2.65,4,.75,.32,.75,"pistachio"))
    for s in (-1,1):
        out += [b(8+s*5.25,4.5,9,2.5,.73,1,"foil"),b(8+s*1.6,6.5,9,.32,3.8,.32,"silver"),
                b(8+s*1.6,10.3,9,.65,2,.65,"pistachio" if s<0 else "cherry")]
    return out


def wrapped():
    out=[b(8,0,8,14,1,9,"cacao")]
    for j,m in enumerate(("pistachio","raspberry","blue")):
        x=3.8+j*4.2
        out.append(b(x,1,8,3.8,1,8,m))
        out.extend([b(x,2,7,3.85,.1,1.6,"foil"),b(x,2,10,3.85,.16,3,"foil")])
        for dx in (-.85,.85):
            for z in (9.35,10.9):out.append(b(x+dx,2.16,z,1.55,.48,1.4,("milkbar","cacao","vanilla")[j]))
    return out


def counter_sign():
    out=[b(8,14,10,1,1.3,12,"cacao"),b(8,12,15.3,3,4,1.4,"foil")]
    for z in (5.2,10.8):out.append(b(8,10.7,z,.38,3.4,.38,"foil"))
    for w,y,d,h,m in [(2,1,12,10,"cacao"),(2.2,1.6,10.8,8.8,"foil"),(2.4,2,10,8,"raspberry")]:
        out.append(b(8,y,8,w,h,d,m))
    for s in (-1,1):
        x=8+s*1.26
        for j in range(2):
            for i in range(3):out.append(b(x,4.2+j*1.72,6.3+i*1.72,.31,1.52,1.52,"milkbar" if j else "vanilla"))
        out.append(b(x,3.6,8,.5,.45,6,"foil"))
    return out


def awning(toy=False):
    out=[]
    for i in range(4):
        m=("silk" if toy else "vanilla") if i%2 else ("blue" if toy else "raspberry")
        x=2+4*i
        for j in range(5):
            out.append(b(x,13-j,14.4-j*3.2,4,1.35,3.2,m))
        out.extend([b(x,6.8,1,4,2.2,1.8,m),b(x,6.2,1,3,.6,1.8,m),b(x,5.84,1,3,.36,1.8,"foil")])
    out.append(b(8,11,15.5,16,2,1,"cacao" if not toy else "night"))
    return out


def pendant():
    out=[b(8,15,8,4,1,4,"foil"),b(8,10,8,.7,5,.7,"cacao")]
    for y,r,h,m in [(9,2,1,"foil"),(7,3,2,"raspberry"),(5,4,2,"raspberry"),(4.5,4.5,.5,"foil"),
                    (2,2.8,2.5,"glow"),(1.5,2,.5,"foil")]:out+=disk(8,y,8,r,h,m)
    return out


def seat(toy):
    base,pad,trim=("blue","blush","silk") if toy else ("milkbar","raspberry","nougat")
    out=[b(8,7,8,13,1.2,12,base),b(8,8.2,8,12,.3,11.6,"foil"),
         b(8,8.5,8,11.6,1.5,11,pad),b(8,10,13.5,11,2,1.4,trim),b(8,12,13.5,9,1.5,1.4,trim)]
    for s in (-1,1):
        for z in (3.5,12.5):
            out += [b(8+s*5,0,z,1.45,7,1.45,base),b(8+s*5,.5,z,1.65,.8,1.65,"foil")]
        out.append(b(8+s*5.6,8.2,13.5,1.2,4.6,1.35,base))
    out+=heart(8,13,12.52,.76,pad)
    return out


def till():
    out=[b(8,0,8,13,3,10,"milkbar"),b(8,3,8,13,.42,10,"foil"),
         b(8,3.42,8,12,2,9,"raspberry"),b(8,5.42,10,10,4,4,"raspberry"),
         b(8,9.42,10,10.5,.6,4.5,"foil"),b(8,1,2.8,4,.65,.6,"foil"),
         b(8,10,10,1,1.4,1,"foil"),b(8,11.4,10,8,3,1.2,"cacao")]
    for j in range(2):
        for i in range(6):
            out.append(b(3.35+1.86*i,5.42,4.6+j*1.8,1,.54,1,"foil" if i==5 else "vanilla"))
    return out+cut(["aaa.a.aaa","a.a.a.a..","a.a.a.aaa","a.a.a...a","aaa.a.aaa"],
                   8,14,9.28,.46,.27,a="glow")


def rabbit_drum():
    out=disk(8,0,8,4.6,.55,"foil")+disk(8,.55,8,4.35,4.5,"blue")+disk(8,5.05,8,4.6,.6,"foil")
    out+=disk(8,5.65,8,4.4,.3,"sugar")
    out+=[b(8,5.95,8,4.2,3.4,3.8,"silk"),b(8,9.35,8,5.5,3.8,4.2,"sugar"),
          b(8,10,5.73,1,.5,.44,"blush"),*bow(8,9.2,5.8,.55,"satin",False)]
    for s in (-1,1):
        x=8+s*1.4
        out += [b(x,13.15,8,1.42,2.8,1.4,"sugar"),b(x,13.3,7.2,.61,2.15,.28,"blush"),
                b(x,10.85,5.8,.56,.7,.29,"night"),b(x,6,5.6,1.6,1,1.3,"sugar"),
                b(x+s*1.25,7,8,1.22,1.7,1.8,"sugar"),b(x+s*1.25,7.8,6.6,.28,.3,3.8,"foil"),
                bead(x+s*1.25,8,4.6,.75,"blush")]
    return out+star(8,2.9,3.48,.42,"vanilla")


def swan():
    out=[]
    for s in (-1,1):
        z=8+3*s
        out += [b(8,0,z,11,1,1,"foil"),b(8,1,z,6,2,.84,"blue")]
        for sign in (-1,1):out.append(b(8+sign*6.2,1,z,1.9,1,1,"foil"))
    out += [b(8,3,8,11,3,7,"silk"),b(8,6,8,6,.6,5,"blush"),b(4,5.9,8,2,5.2,3,"sugar"),
            b(3.6,11,8,3.6,2.25,3.2,"sugar"),b(1.1,11,8,1.5,1,2.2,"peach"),
            b(4,13.25,8,2,.68,2,"foil"),b(4,13.93,8,.8,1,.8,"foil"),b(13,6,8,2,2,4,"sugar")]
    for s in (-1,1):
        out += [b(3,12,8+s*1.63,.48,.51,.18,"night")]
        for i in range(3):out.append(b(8+i*1.9,4.6+i,8+s*3.4,4,2.4,1,"sugar" if i%2==0 else "silk"))
    return out


def house():
    out=[b(8,0,8,14,.8,9,"foil"),b(8,.8,11.4,12,10,1,"blush"),b(8,5.4,8,12,.6,7,"sugar")]
    for x in (2.4,8,13.6):out.append(b(x,.8,8,.64,10,7,"silk"))
    for j in range(2):
        for x in (5,11):
            out.append(b(x,2+5*j,10.84,1.8,2,.2,"glow"))
            out.append(b(x,2+5*j,10.65,.19,2,.2,"blue"))
    for i in range(5):
        out.append(b(8,10.75+i,8,14-i*2.6,1,8,"blue" if i%2==0 else "silk"))
    out+=heart(8,12.6,3.8,.47,"blush")
    # Tiny bed, sofa, kitchen dresser and a little tea table, each in its own room.
    out.extend([b(5,6,7,4,1,3,"violet"),b(4,7,7,1,.47,2.6,"sugar"),
                b(11,6,8,3,2.8,1.8,"mint"),b(11,7.2,7,2,.25,.25,"foil"),
                b(5,.8,7,4,1.3,2.7,"blush"),b(5,2.1,8,4,1.25,.7,"blush"),
                b(11,.8,7,.75,1.7,.75,"foil"),b(11,2.5,7,3,.4,2,"sugar")])
    return out


def globe():
    # An open armillary frame keeps the tiny painted winter landscape visible.
    out=disk(8,0,8,5,1,"blue")+disk(8,1,8,4.7,.5,"foil")+disk(8,1.5,8,4.45,1,"silk")
    out+=disk(8,2.5,8,4.4,.5,"sugar")
    for s in (-1,1):
        for dx,y,h in [(4.45,3,1.4),(5.3,4.4,2),(5.9,6.4,4),(5.3,10.4,2),(4.45,12.4,1)]:
            out.append(b(8+s*dx,y,8,1,h,.65,"silver"))
        out.append(b(8+s*3,13.4,8,2,.6,.7,"silver"))
        out.append(bead(8+s*2,10,8,.6,"glow"))
    out += [b(8,14,8,5,.6,.7,"silver"),bead(8,15.1,8,1,"foil"),b(7,3,8,3.7,3.2,3.7,"blush"),
            b(7,3.2,6,1.35,2.1,.4,"glow"),b(7,6.2,8,4.6,.85,4.5,"sugar"),
            b(7,7.05,8,2.8,.85,4.5,"sugar"),b(7,7.9,8,1,.85,4.5,"sugar")]
    for j in range(4):out.append(b(10.3,3+j*1.3,8,2.6-.58*j,1.3,2.6-.58*j,"mint" if j%2==0 else "silk"))
    return out


def writing_set():
    out=[b(8,0,8,14,.8,10,"blue"),b(8,.8,8,13,.4,9,"silk"),b(6,1.2,7,8,.22,5,"sugar"),
         b(6,1.42,6,3,.12,.25,"violet"),b(6,1.42,7,5,.12,.25,"violet"),
         b(6,1.42,8,4,.12,.25,"violet"),b(12,1.2,9,3,2,3,"violet"),b(12,3.2,9,2,.5,2,"foil"),
         b(12,3.7,9,.36,1.5,.36,"foil"),b(5,1.2,11,6,.4,2.8,"blush"),bead(5,1.8,11,.8,"foil")]
    out+=cut(["....ppp","...ppps","..pppss",".pppss.",".ppss..",".pss...","ps.....","p......"],
             9.45,11.5,9,.81,.5,p="silk",s="blue")
    return out


def parcels():
    out=[]
    for x,y,z,w,h,d,m in [(8,0,8,13,4,10,"blue"),(6,4.2,8,8,4,7,"blush"),(6,8.4,8,5,3,5,"mint")]:
        out+=[b(x,y,z,w,h,d,m),b(x,y,z,1,h+.2,d+.2,"sugar"),b(x,y,z,w+.2,h+.18,1,"sugar")]
    return out+bow(6,12.6,8,.95,"satin",False)


def crest():
    out=[b(8,1,14.92,10,11,2.1,"blue"),b(8,1.75,13.76,8.8,9.6,.32,"foil"),
         b(8,2.25,13.5,7.9,8.6,.26,"night"),*star(8,6.52,13.25,.82,"glow")]
    return out+bow(8,12.2,13,1.2,"frost",False)


def stocking_rail():
    out=[b(8,12.5,15.25,15,1.25,1.5,"blue")]
    for x,m in [(3.1,"mint"),(8,"blush"),(12.9,"violet")]:
        out += [b(x,10.5,14,.55,2.7,.55,"foil"),b(x,9.4,13,3.45,1.4,2.8,"sugar"),
                b(x,5,13,2.7,4.4,2.3,m),b(x-.69,4,13,4,2,2.3,m),b(x-2.6,4,13,.7,2,2.3,"sugar"),
                bead(x,7.6,11.75,.86,"foil")]
    return out


def ribbon_reel():
    out=[b(8,0,8,15,1,7,"blue"),b(8,6,8,14,.6,.6,"foil")]
    for x in (1.5,14.5):out.append(b(x,1,8,.75,7,2,"silk"))
    for x,m in [(4,"blush"),(8,"mint"),(12,"violet")]:
        out.extend([b(x,4,8,2.8,4,4,m),b(x,1,5.93,2.4,5,.18,m),b(x,1,4.1,2.4,.16,3.6,m)])
        for s in (-1,1):out.append(b(x+s*1.46,3.6,8,.26,4.8,4.8,"foil"))
    return out



# Recipe order also chooses the recipe-book discovery ingredient.
COCOA = {
    "counter": ("Chocolatier's Marble Counter",counter,"milk smooth_quartz spruce_planks gold_nugget"),
    "case": ("Open Praline Display",chocolate_case,"counter cocoa_beans sugar gold_nugget"),
    "chair": ("Raspberry Café Chair",lambda:seat(False),"milk spruce_planks red_wool gold_nugget"),
    "heart_box": ("Heart Seal Chocolate Selection",heart_box,"milk cocoa_beans red_dye paper gold_nugget"),
    "fountain": ("Three Tier Chocolate Fountain",fountain,"dark cocoa_beans cocoa_beans gold_ingot sugar"),
    "bowl": ("Chocolate Tempering Bowl",tempering,"milk copper_ingot stick cocoa_beans"),
    "scales": ("Brass Praline Scales",scales,"dark gold_ingot iron_chain iron_nugget"),
    "tins": ("Pair of Gilded Cocoa Tins",cocoa_tin,"tablet iron_ingot gold_nugget cocoa_beans"),
    "wafers": ("Dipped Wafer Roll Tin",pirouettes,"wafer iron_ingot wheat cocoa_beans"),
    "fondue": ("Berry Chocolate Fondue",fondue,"milk sweet_berries bowl cocoa_beans stick"),
    "bars": ("Foil Wrapped Tasting Bars",wrapped,"tablet paper pink_dye lime_dye light_blue_dye"),
    "sign": ("Hanging Chocolatier Sign",counter_sign,"tablet spruce_planks gold_nugget iron_nugget"),
    "awning": ("Raspberry Stripe Awning",awning,"milk red_wool white_wool stick"),
    "pendant": ("Bonbon Pendant Lamp",pendant,"dark red_dye lantern gold_nugget"),
    "till": ("Cherry Red Shop Till",till,"milk copper_ingot red_dye gold_ingot glowstone_dust"),
}
TOYS = {
    "counter": ("Bluebell Gift Counter",lambda:counter(True),"boards smooth_quartz pink_dye gold_nugget"),
    "chair": ("Bluebell Heart Chair",lambda:seat(True),"boards pink_wool gold_nugget"),
    "drummer": ("Snow Bunny on a Drum",rabbit_drum,"boards white_wool pink_dye gold_nugget stick"),
    "swan": ("Porcelain Rocking Swan",swan,"porcelain gold_nugget pink_dye stick"),
    "dollhouse": ("Bluebell Dollhouse Lamp",house,"boards birch_planks pink_dye glowstone_dust"),
    "globe": ("Winter Village Silver Lantern",globe,"porcelain iron_nugget pink_dye glowstone_dust glass_pane"),
    "letters": ("Pastel Letter to Santa",writing_set,"boards feather paper ink_sac pink_dye"),
    "parcels": ("Bluebell Parcel Stack",parcels,"boards paper pink_dye lime_dye string"),
    "crest": ("Satin Star Wall Light",crest,"boards glowstone_dust pink_dye gold_nugget"),
    "rail": ("Pastel Stocking Rail",stocking_rail,"boards white_wool lime_dye purple_dye pink_dye"),
    "reel": ("Gift Wrapping Ribbon Stand",ribbon_reel,"boards string lime_dye purple_dye pink_dye"),
    "awning": ("Bluebell Stripe Awning",lambda:awning(True),"boards light_blue_wool white_wool stick"),
}
COLLECTIONS = {"chocolate_shop_":COCOA,"bluebell_":TOYS}
LIGHTS={"pendant","till","dollhouse","globe","crest"}
WALL={"sign","awning","crest","rail"}
HANG={"pendant"}


def generate(write,assets,data):
    for key,ramp in PALETTES.items():
        colors=list(map(color,ramp.split()))
        def shade(x,y):
            step=(noise(x//3,y//2)+noise(x,y))//52
            if key=="foil":step=(0,1,2,3,3,2,1,1)[(x+y//2)%8]
            return colors[min(3,step)]
        save_rgba(paint(16,shade),assets/f"textures/block/shops/{key}.png")
    lang=assets/"lang/en_us.json"
    labels=json.loads(lang.read_bytes())
    tag=data.parent/"minecraft/tags/block/mineable/axe.json"
    axes=json.loads(tag.read_bytes())
    for prefix,collection in COLLECTIONS.items():
        for k,(title,make,ingredients) in collection.items():
            key=prefix+k
            first,rest=ingredients.split(" ",1)
            recipe(write,data,key,"jugcraft:"+prefix+first+" "+rest,2 if k=="awning" else 1)
            states={}
            for lit in ([True,False] if k in LIGHTS else [True]):
                model=bake(make(),lit)
                for mat in PALETTES.keys() & model["textures"].keys():
                    model["textures"][mat]="jugcraft:block/shops/"+mat
                model["textures"]["particle"]="jugcraft:block/shops/milkbar" if collection is COCOA else "jugcraft:block/bluebell/blue"
                name=key+("" if lit else "_off")
                write(assets/f"models/block/{name}.json",model)
                for face,y in FACING_Y.items():
                    state="facing="+face+(",lit="+str(lit).lower() if k in LIGHTS else "")
                    states[state]={"model":"jugcraft:block/"+name,"y":y}
            piece(write,assets,data,labels,key,title,{"variants":states})
            if "jugcraft:"+key not in axes["values"]:axes["values"].append("jugcraft:"+key)
    write(tag,axes)
    write(lang,labels)
    lang.write_text(json.dumps(labels,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
