"""Optional December exhibition. No load hooks. Place on clear, level land in a spare creative world."""
import argparse
import json
import math
from pathlib import Path
import zipfile

from retro_game_shop import DATA_VERSION, nbt_bytes, state

SIZE = (127, 24, 91)
BLUE = "jugcraft:bluebell_"
TOY = "jugcraft:coquette_bluebell_"
SHOP = "jugcraft:chocolate_shop_"
HOLLOW = "jugcraft:krampus_"
LAMP = "ochre_froglight"
SNOW = "snow_block"


def lane(x,z):
    # The front straight follows the shops. The far side bows inward into an S bend.
    # A stadium distance field keeps the end turns wide enough for three boats.
    hump = 10*math.cos(math.pi*x/54)**2 if abs(x)<27 and z<0 else 0
    return math.hypot(max(0,abs(x)-20),z-hump)-33


class Plot:
    def __init__(self):
        self.cells = {}

    def put(self,x,y,z,name,**props):
        pos=(x+63,y,z+45)
        assert all(0<=i<n for i,n in zip(pos,SIZE)),pos
        self.cells[pos]=state(name if ":" in name else "minecraft:"+name,**props)

    def fill(self,x,y,z,X,Y,Z,name,**props):
        for i in range(x,X+1):
            for j in range(y,Y+1):
                for k in range(z,Z+1):
                    self.put(i,j,k,name,**props)

    def lamp(self,x,z,stem="stripped_spruce_log"):
        p=self.put
        p(x,1,z,"polished_deepslate")
        for y in range(2,5):p(x,y,z,stem)
        p(x,5,z,LAMP)
        p(x,6,z,"waxed_cut_copper_slab")

    def tree(self,x,z,h):
        p=self.put
        for y in range(1,h+1):
            r=0 if y==h else min(3,1+(h-y)//4)-(y%3==0)
            if y>=3:
                for i in range(-r,r+1):
                    for k in range(-r,r+1):
                        if abs(i)+abs(k)>r+1:continue
                        p(x+i,y,z+k,"spruce_leaves",persistent=True)
                        p(x+i,y+1,z+k,"snow",layers=2)
                        if abs(i)+abs(k)==r and (x+i+y*7+k*3)%13==0:
                            p(x+i,y,z+k,LAMP)
            if y<h:p(x,y,z,"spruce_log")

    def circuit(self):
        p,f=self.put,self.fill
        for x in range(-63,64):
            for z in range(-45,46):
                d=lane(x,z)
                if d>8:continue
                if abs(d)<=5.5:
                    ice="packed_ice"
                    if z>24 and -1<=x<=0:ice="blue_ice" if (x+z)%2 else "packed_ice"
                    elif abs(d)>4.6 and (x+z)//3%2:ice="blue_ice"
                    p(x,0,z,ice)
                else:
                    p(x,0,z,SNOW)
                    # Two walk-throughs face the grid. The racing line remains uninterrupted.
                    if abs(d)<7 and not (z>20 and abs(x)<=2):
                        p(x,1,z,("red_concrete" if (x+z)//4%2 else "white_concrete"))
        for z in (26,40):
            f(0,1,z,0,7,z,"stripped_dark_oak_log")
            for y in (2,4,6):p(0,y,z,"gold_block")
        for z in range(26,41):
            for y in (7,8):p(0,y,z,"black_concrete" if (y+z)%2 else "white_concrete")
            p(0,9,z,"snow")
            if z in (28,33,38):p(0,6,z,LAMP)
        for x,z in ((-20,41),(20,41),(-61,0),(61,0),(-20,-40),(20,-40),(0,-31),
                    (-45,32),(45,32),(-45,-32),(45,-32),(-38,17),(38,17)):
            p(x,0,z,SNOW)
            self.lamp(x,z)
        for x,z,h in [(-32,0,12),(32,0,11),(-36,-7,9),(36,-7,13),(-29,10,8),(29,10,10),
                      (-23,19,7),(23,19,8),(0,-10,13),(-4,-11,7),(4,-11,8),
                      (-41,3,7),(41,3,9),(-40,-14,9),(40,-14,7)]:
            self.tree(x,z,h)

    def shop(self,cx,toys):
        def p(x,y,z,k,**props):self.put(cx+x,y,z,k,**props)
        def f(x,y,z,X,Y,Z,k,**props):self.fill(cx+x,y,z,cx+X,Y,Z,k,**props)
        m=BLUE if toys else SHOP
        base=m+("porcelain" if toys else "milk")
        timber=m+("boards" if toys else "dark")
        icing=m+("lace" if toys else "ganache")
        roof=m+("shingles" if toys else "dark")
        trim=m+("snow_star" if toys else "truffle")
        accent=m+("candy_stripe" if toys else "mint_filling")
        floor=m+("quilt" if toys else "checker")
        white="smooth_quartz" if toys else SHOP+"white"
        pink="pink_terracotta" if toys else SHOP+"wafer"
        # Main room and an open arcade. Visitors face north from the race straight.
        f(-9,0,-11,9,0,2,base)
        f(-8,0,-10,8,0,1,floor)
        for x in (-9,9):f(x,1,-11,x,7,2,base)
        for z in (-11,2):f(-9,1,z,9,7,z,base)
        f(-2,1,2,2,5,2,"air")
        f(-8,7,-10,8,7,1,timber)
        for x in (-7,-3,3,7):
            for z in (-8,-3,0):p(x,7,z,LAMP)
        for x in range(-8,9):
            for y in range(1,7):
                p(x,y,-11,(BLUE+("wainscot" if y<3 else "bow_wallpaper")) if toys else
                  (SHOP+"tablet" if y<3 else SHOP+"white"))
        for sign in (-1,1):
            for z in (-8,-3,0):
                for dz in (-1,0,1):f(sign*9,2,z+dz,sign*9,5,z+dz,"glass")
                p(sign*9,5,z,LAMP)
            for x in range(4,9):
                f(sign*x,2,2,sign*x,4,2,"glass")
                p(sign*x,5,2,accent)
                p(sign*x,5,3,m+"awning",facing="south")
                p(sign*x,1,3,timber+"_slab",type="top")
                p(sign*x,6,2,icing)
            for x in (3,9):
                f(sign*x,1,2,sign*x,7,2,timber)
                p(sign*x,6,2,trim)
                p(sign*x,4,3,"wall_torch",facing="south")
            for z in (-11,-6,2):f(sign*9,1,z,sign*9,7,z,timber)
            for z in (-9,-4):p(sign*9,1,z,trim)
        f(-2,6,2,2,6,2,trim)
        for x in (-2,2):
            p(x,5,2,"lantern",hanging=True)
        # Snow-capped gable with contrasting bargeboards and a lit attic window.
        for x in range(-10,11):
            rise=(10-abs(x))//2
            y=8+rise
            for z in (-11,2):f(x,7,z,x,y-1,z,pink if not toys else BLUE+"bow_wallpaper")
            f(x,y,-12,x,y,3,roof)
            f(x,y+1,-12,x,y+1,3,"snow",layers=3)
            p(x,y,3,icing if x%2 else white)
            if x%3==0:p(x,y-1,3,"soul_lantern" if toys else "lantern",hanging=True)
        for x in range(-2,3):
            for y in range(8,11):
                p(x,y,2,LAMP if x and y!=9 else timber)
        p(0,11,2,trim)
        f(6,9,-8,7,14,-7,base)
        f(6,14,-8,7,14,-7,trim)
        p(6,15,-8,"campfire")
        # A projecting sign over each porch. The toy shop gets a steep little turret
        # and a pink bow. The café gets a flat, stepped cornice and a half-unwrapped bar.
        for x in (-2,2):f(x,1,5,x,5,5,timber)
        f(-2,6,3,2,6,5,white)
        f(-2,7,4,2,11,5,base)
        for x in (-2,2):f(x,7,5,x,11,5,timber)
        if toys:
            for i in range(5):
                r=max(0,3-i)
                f(-r,12+i,5-r,r,12+i,5+r,roof)
                f(-r,13+i,5-r,r,13+i,5+r,"snow",layers=2)
            p(0,17,5,"gold_block")
            p(0,18,5,"lantern")
            sign=("pp.....pp","pwp...pwp","ppppgpppp","pp.pgp.pp","..p...p..",".pp...pp.")
            ink={"p":"pink_concrete","w":LAMP,"g":"gold_block"}
        else:
            f(-4,12,3,4,12,6,white)
            f(-4,13,3,4,13,6,"snow")
            f(-2,13,4,2,13,6,trim)
            f(-2,14,4,2,14,6,"snow",layers=3)
            sign=("..bbb..","..bbb..","..ggb..","..wgg..","..rrr..","..www..")
            ink={"b":SHOP+"tablet","g":"gold_block","w":LAMP,"r":"red_concrete"}
        for i,row in enumerate(sign):
            for j,c in enumerate(row):
                if c!=".":p(j-len(row)//2,12-i,6,ink[c])
        for s in (-1,1):
            for y in range(1,6):
                p(s*2,y,5,white if y%2 else ("pink_concrete" if toys else SHOP+"milk"))
            for x in range(3,10):
                y=7+abs(x-6)//2
                p(s*x,y,3,"spruce_leaves",persistent=True)
                if x%2==0:p(s*x,y-1,3,"lantern",hanging=True)
            p(s*2,4,6,"wall_torch",facing="south")
            p(s*3,1,5,base)
            p(s*3,2,5,"flower_pot")
        # Warm pools of light over the café tables, paneled shelves, and a carpet down the aisle.
        for x in (-8,-3,3,8):
            f(x,1,-10,x,6,-10,timber)
            p(x,5,-10,trim)
        for x in range(-7,8):
            if abs(x)>3:
                p(x,3,-10,timber+"_slab",type="top")
                p(x,5,-10,timber+"_slab",type="top")
                if not toys or x not in (-6,6):
                    p(x,4,-10,("bookshelf" if toys else SHOP+"tins") if x%2 else
                      (TOY+"polar_bear" if toys else SHOP+"bars"),**({} if toys and x%2 else {"facing":"south"}))
                if x%2==0:p(x,6,-10,"lantern")
            elif abs(x)<3 and not toys:
                p(x,3,-11,timber)
                p(x,4,-11,LAMP if x%2 else SHOP+"tablet")
                p(x,5,-11,icing)
        for x in (-7,-4,4,7):
            p(x,6,-5,"lantern",hanging=True)
            p(x,2,-5,TOY+"cocoa_tray" if toys else SHOP+"fondue",facing="south")
        for z in range(-8,3):
            for x in range(-2,3):
                p(x,1,z,("white_carpet" if abs(x)==2 or z in (-8,2) else
                         ("light_blue_carpet" if toys else "red_carpet")))
        for s in (-1,1):
            for y in range(3,7):p(s*7,y,-1,"dark_oak_fence" if not toys else "birch_fence")
            f(min(4*s,7*s),5,-1,max(4*s,7*s),5,-1,timber+"_slab",type="top")
            p(s*5,4,-1,"lantern",hanging=True)
        p(0,5,5,"lantern",hanging=True)
        if not toys:p(-3,5,3,SHOP+"sign",facing="south")

        def display(x,y,z,k,d="south",lit=False):
            p(x,y,z,k,facing=d,**({"lit":True} if lit else {}))
        for x in range(-7,8):
            p(x,1,-9,m+"counter",facing="south")
            if x%2==0:p(x,1,-10,timber)
        for x in (-7,-4,4,7):
            p(x,1,-4,m+"chair",facing="north")
            p(x,1,-5,m+"counter",facing="south")
        for x in (-7,-6,-5,-4,4,5,6,7):
            display(x,1,-1,m+("counter" if toys or abs(x)%2==0 else "case"))
        if toys:
            for x,k in zip((-6,-4,-2,0,2,4,6),("parcels","drummer","swan","dollhouse","letters","reel","globe")):
                display(x,2,-9,BLUE+k,lit=k in ("dollhouse","globe"))
            for x,k in zip((-7,-5,4,6),("theatre","ballerina","carriage","piano")):
                display(x,2,-1,TOY+k)
            for x,k in zip((-6,-2,0,2,6),("stockings","bunny_wreath","cuckoo_chalet","rail","crest")):
                display(x,4,-10,(BLUE if k in ("rail","crest") else TOY)+k,lit=k=="crest")
            for x,k in zip((-5,0,5),("snow_mobile","moon","bells")):
                display(x,6,-5,TOY+k,lit=k!="snow_mobile")
            for x,k in zip((-7,-6,-5,5,6,7),("toy_train","polar_bear","seal_pup","macaron_stand","cocoa_tray","porcelain_fir")):
                display(x,2,3,TOY+k,lit=k in ("toy_train","porcelain_fir"))
        else:
            for x,k in zip((-6,-4,-2,0,2,4,6),("tins","bowl","scales","fountain","bars","wafers","till")):
                display(x,2,-9,SHOP+k,lit=k=="till")
            for x,k in zip((-6,-4,4,6),("fondue","heart_box","fountain","bars")):display(x,2,-1,SHOP+k)
            for x in (-6,0,6):display(x,6,-5,SHOP+"pendant",lit=True)
            for x in (-7,-5,5,7):display(x,2,3,SHOP+"heart_box")
            for x in range(-8,9):p(x,6,-11,SHOP+"neapolitan")
        # Border the forecourt with matching wall, stair and slab samples.
        for x,block in ([(-8,BLUE+"porcelain"),(5,BLUE+"porcelain")] if toys else
                        [(-8,SHOP+"milk"),(4,SHOP+"white"),(-5,SHOP+"dark")]):
            p(x,1,7,block+"_wall")
            p(x,2,7,"lantern")
            p(x+1,1,7,block+"_stairs",facing="north")
            p(x+2,1,7,block+"_slab")
        if toys:
            for x,k in zip((7,8,9,10),("boards_stairs","boards_slab","shingles_stairs","shingles_slab")):
                p(x,1,7,BLUE+k)


    def pavilion(self):
        p,f=self.put,self.fill
        # A freestanding bell pavilion with an accessible collection of all the Hollow prizes.
        f(-7,0,11,7,0,18,HOLLOW+"cloven_tiles")
        f(-7,1,11,7,5,11,HOLLOW+"bellstone")
        for x in (-7,7):
            f(x,1,18,x,5,18,HOLLOW+"mourning_planks")
            p(x,4,18,HOLLOW+"gilt_bellstone")
        f(-6,1,12,6,1,12,HOLLOW+"mourning_planks")
        for x,k in zip(range(-5,6),("letterbox","ledger","raven","spindle","imp","king","tower",
                                    "bent_fir","candelabrum","sleigh","coal_sack")):
            p(x,2,12,HOLLOW+k,facing="south",**({"lit":True} if k in ("tower","bent_fir","candelabrum") else {}))
        for x,k in zip(range(-4,5),("black_parcel","wine_ribbon","plum_parcel","winter_ledger","gilt_bellstone",
                                    "ash_mint","ember_glass","ghostlight","black_icing")):
            p(x,4,11,HOLLOW+k)
        p(0,4,12,HOLLOW+"wreath",facing="south")
        f(-8,6,10,8,6,19,HOLLOW+"black_icing")
        for j in range(1,5):
            f(-9+j,6+j,9+j,9-j,6+j,20-j,"snow",layers=3)
            f(-8+j,6+j,10+j,8-j,6+j,19-j,HOLLOW+"black_icing")
        f(-4,11,14,4,11,15,"snow")
        for x in (-6,-3,3,6):p(x,5,16,"lantern",hanging=True)
        for x in (-6,6):p(x,2,12,LAMP)
        p(0,5,18,HOLLOW+"toll_bell",facing="south")

    def build(self):
        self.circuit()
        for x in range(-26,27):
            for z in range(-12,24):
                if abs(lane(x,z))<8:continue
                if (abs(x)<=4 and z>=6) or (abs(x)<=24 and 1<=z<=9) or (abs(x)<=10 and 9<=z<=20):
                    self.put(x,0,z,"stone_bricks" if (x+z)%4 else "andesite")
        self.shop(-14,True)
        self.shop(14,False)
        self.pavilion()
        for x in (-24,-6,6,24):self.lamp(x,9)
        # Pit-side grandstands. Keep clear of the banking and both walk-throughs.
        for s in (-1,1):
            for x in range(8,20):
                for j in range(4):
                    self.fill(s*x,1,25-j,s*x,j+1,25-j,"spruce_planks")
                    self.put(s*x,j+2,25-j,"spruce_stairs",facing="north")
                if x in (8,19):
                    self.fill(s*x,5,22,s*x,9,22,"stripped_spruce_log")
                    self.put(s*x,10,22,LAMP)
                    self.fill(s*x,8,23,s*x,9,23,"light_blue_wool" if s<0 else "red_wool")
                    self.put(s*x,9,24,"white_wool")
        for x in (-20,20):
            self.lamp(x,25)
        palette=sorted(set(self.cells.values()))
        indices={s:i for i,s in enumerate(palette)}
        return dict(DataVersion=DATA_VERSION,size=list(SIZE),entities=[],
                    palette=[{"id":k,**({"properties":dict(props)} if props else {})} for k,props in palette],
                    blocks=[dict(pos=list(pos),state=indices[s]) for pos,s in sorted(self.cells.items(),key=lambda kv:kv[0][1])])


def export(path):
    pack=dict(description="Jugcraft Sugar Circuit • place on level land in a spare creative world",
              min_format=121,max_format=121)
    with zipfile.ZipFile(path,"w") as z:
        z.writestr(zipfile.ZipInfo("pack.mcmeta"),json.dumps({"pack":pack}).encode())
        z.writestr(zipfile.ZipInfo("data/sugar_circuit/structure/exhibition.nbt"),nbt_bytes(Plot().build()))


if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output",type=Path)
    export(parser.parse_args().output)
