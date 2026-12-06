"""Six working prompts for the College. All models face north."""
from home_art import model, panel, paint, palette, noise
from blush_art import bar as b, disk, cut

W,H,D,G,P,C,B,J,R,L,V="walnut honey ebony gilt cream chalk bronze jade ruby college_lapis college_velvet".split()
DESIGNS=[
    ("relief","Miniature Frostward","compass stone_bricks spruce_slab amethyst_shard","axe","facing"),
    ("flower","Teaching Blossom","dandelion yellow_dye clay_ball spruce_slab","axe","facing"),
    ("cookbook","Heda's Kitchen Book","book wheat spruce_slab red_dye","axe","facing"),
    ("index","Quill's Turning Index","paper book dark_oak_slab feather","axe","facing"),
    ("orrery","Thale's Table Orrery","clock copper_ingot lapis_lazuli gold_nugget","axe","facing"),
    ("snow_dome","Winter Memory Globe","glass snowball amethyst_shard dark_oak_slab","axe","facing"),
]


def paintings():
    def recipes(x,y):
        if x==1 or y==1:return palette(R)[1]
        if 3<=y<=7 and abs(x-8)<=3-abs(y-5)//2:return palette(H)[(x+y)%3]
        if y in (9,11,13) and 2<x<13-y%3:return palette(W)[1]
        return palette(P)[1+(noise(x,y)>180)]
    return {"college_recipe_leaf":paint(16,recipes)}


def tower(x,y,z,w,h):
    return [b(x,y,z,w,h,w,"slate"),b(x,y+h,z,w+.4,.6,w+.4,L),
            b(x,y+h+.6,z,w*.75,.5,w*.75,L),b(x,y+h+1.1,z,w*.4,.46,w*.4,L),
            b(x,y+.42,z-w/2,.4,.63,.08,"butter")]


def campus():
    p=[b(8,0,8,15,.8,13,W),b(8,.8,8,14,.23,12,J),b(8,1.03,8,9,.8,7,P),
       b(8,1.03,3.25,1.42,.74,2.71,"slate"),b(8,1.83,8,.6,1,.6,V)]
    p+=tower(8,1.83,10,3,5)
    for x in (4.55,11.45):
        p+=tower(x,1.83,7,2,2.35)+tower(x,1.83,10,2,1.5)
    return p


def flower():
    p=disk(8,0,8,5,.8,W)+disk(8,.8,8,3,1,P)
    p.extend([b(8,1.8,8,.75,9,.75,"pine"),b(8,1.23,4.75,3,.4,.85,G)])
    p+=cut(["g......","gg.....",".gg...g","..gg.gg","...ggg."],8,8,8,1,.6,g="leaf")
    p+=cut(["..a.a..",".aagaa.","aagggat",".ggggg.","aagggat",".aagaa.","..a.a.."],8,15.45,8,1.18,1.4,a="butter",g=G,t=H)
    p+=disk(8,10.67,7,1,.78,B)
    return p


def cookbook():
    p=[b(8,0,8,13,.78,9,W),b(8,.78,9.4,2,9,1,W),b(8,1.45,8,14,9,.75,R),
       b(8,1.21,7.25,14,.71,1.7,H)]
    for x in (4.75,11.25):
        p.append(b(x,2,7.37,6.32,8,.55,panel(P,"north","college_recipe_leaf")))
    p.extend([b(8,3,7.12,.32,7.4,.41,G),b(11,1.92,6.99,.57,2.52,.24,R)])
    return p


def index():
    p=[b(8,0,8,14,.85,11,W),b(8,.85,8,13,2,10,"mahogany"),b(8,1.35,2.85,3,.58,.4,G)]
    for i,k in enumerate((R,G,J,V)):
        z=5+i*2
        p.extend([b(8,2.85,z,11,3+i*.47,1.42,P),b(4+2.6*i,5.85+i*.47,z,2,.68,.83,k)])
        for j in range(2):p.append(b(7,3.85+j*.74,z-.71,7-j*2,.19,.08,"coffee"))
    return p


def orrery():
    p=disk(8,0,8,4,.92,W)+disk(8,.92,8,3.25,.33,G)+[b(8,1.25,8,.82,9,.82,B)]
    p+=disk(8,9.1,8,1.76,2.5,"butter")+disk(8,11.6,8,1,.62,G)
    for x,z,y,k in ((2,8,4.5,L),(12.75,8,6.7,R),(8,3.15,7.9,J),(8,12.6,5,V)):
        p.extend([b((8+x)/2,y,(8+z)/2,abs(x-8)+.29,.35,abs(z-8)+.29,G),
                  b(x,y,z,.38,1.5,.38,B),b(x,y+1.5,z,1.65,1.62,1.65,k)])
    return p


def globe():
    p=disk(8,0,8,5.75,1.36,W)+disk(8,1.36,8,5.82,.35,G)+disk(8,1.71,8,5.5,.72,V)
    p+=disk(8,2.43,8,4.98,.73,C)+tower(9,3.16,9,2.6,3.6)
    p+=[b(8,2.43,8,10.8,10.8,10.8,{"*":"mc_glass!"}),b(5.5,3.16,7,.6,2,.6,W),
        b(5.5,4,7,2,1,2,"pine"),b(5.5,5,7,1.52,.81,1.52,C),b(5.5,5.81,7,.85,.7,.85,C)]
    for x,y,z in ((4,10,8),(8,6,5),(6,9,6),(11,7,7),(9,11,9),(6,8,10),(11,10,5),(7,4,6)):
        p.append(b(x,y,z,.34,.34,.34,C))
    return p


def models():
    return {"college_"+name:model(fn(),W,gui=1.05) for name,fn in
            (("relief",campus),("flower",flower),("cookbook",cookbook),("index",index),("orrery",orrery),("snow_dome",globe))}


def furnish(cells,put):
    from retro_game_shop import state
    for key,x,y,z,f in (("relief",27,25,73,"south"),("flower",111,25,90,"west"),
                        ("cookbook",26,18,74,"north"),("index",109,25,32,"east"),
                        ("orrery",157,37,26,"east"),("snow_dome",68,51,32,"south")):
        def at(h):return cells.get((x,h,z),("minecraft:air",()))[0]
        if at(y)=="minecraft:air":put(x,y,z,state("jugcraft:college_writing_desk",facing=f))
        elif at(y) not in ("minecraft:spruce_slab","jugcraft:college_butcher_table"):raise ValueError(key)
        if at(y+1)!="minecraft:air":raise ValueError(key)
        put(x,y+1,z,state("jugcraft:college_"+key,facing=f))
