"""Walnut reading room. Run with python tools/walnut_library.py."""
from room_collection import Room
from furniture_paint import partition
from walnut_paint import art,styles

room=Room('walnut_library',styles,art())
b=room.b
W,C,D='burr','chestnut','shadow'
ON=[dict(lit=True),dict(lit=False)]
OPEN=[dict(open=False),dict(open=True)]

def panel(x,y,z,w,h,d):
    b(x,y,z,w,h,d,W,faces={f:'panel' for f in ('east','west','south','north')})

def book(x,y,z,w,h,i,angle=0,flat=False):
    turn=('z',angle,x+w/2,y+.2,z) if angle else None
    edges=dict(north='spine'+str(i),up='vellum',down='vellum',south='vellum',
               east='cover'+str(i),west='cover'+str(i))
    if flat:edges.update(up='cover'+str(i),down='cover'+str(i),east='vellum',west='vellum')
    e=b(x,y,z,w,h,7,D,turn,faces=edges)
    if flat:e['faces']['north']['rotation']=90

def cube(layout=None):
    for y in (0,14.6):b(0,y,0,16,1.4,16,W)
    panel(1.4,1.4,14,13.2,13.2,2)
    for x in (0,14.6):b(x,1.4,0,1.4,13.2,16,W,faces=dict(east='panel',west='panel'))
    if layout is None:return
    rows=[
        [(2,2,10,0),(4,2,11,1),(6,2,10,2),(8,2,9,3),(12,2,8,4,13)],
        [(2,3,11,1),(5,2,10,2),(7,2,10,7),(11,2,9,5,14)],
        [(2,2,8,3),(4,2,9,0),(8,3,9,4,17)],[(2,2,9,5),(5,2,8,6,7)],
        [(2,2,10,4),(4,3,11,0),(7,2,11,5),(11,2,9,1,14)],
        [(2,2,11,3),(4,2,10,4),(8.5,3,10,1,17)],[(11,3,10,5)],
        [(2,3,10,1),(5,2,10,7),(7,2,11,0),(11,2,9,3,15)],
        [(10,2,10,5),(12,2,11,6)],[(3,2,8,5,-12),(7,2,10,0),(9,3,10,3),(12,2,9,4)]]
    for x,w,h,i,*angle in rows[layout]:
        book(x,1.42+(.27 if angle else 0),1.1+i%3*.58,w,h,i,*angle)
    stacks={3:(7,(4,2)),6:(2,(1,0,3)),8:(2,(5,7,4,2))}
    if layout in stacks:
        x,ids=stacks[layout]
        for j,i in enumerate(ids):book(x+.35*(j%2),1.42+2*j,1.6+.4*(i%3),7,1.96,i,flat=True)

def dresser(open=False,doors=False):
    panel(0,0,1,16,16,15)
    if doors:
        for x in (0,8):
            xx=7.9 if open and not x else x+.1
            z=-.99 if open and not x else .02
            b(xx,.2,z,7.8,15.6,.96,W,faces={'north':'panel'})
            b(xx+(1.1 if x else 5.5),7,z-.56,1,2,.6,'brass')
        if open:b(.2,.3,.974,7.4,15.4,.024,D)
    else:
        for i in range(3):
            z=-2.2 if open and i==2 else 0
            b(.15,.25+5.2*i,z,15.7,4.95,1-z,C)
            b(5.9,2.1+5.2*i,z-.7,4.2,.85,.8,'bronze')

def ladder(n=1):
    for x in (2,12.35):b(x,0,13,1.65,16*n,2,W)
    for y in range(2,16*n,4):b(3.65,y,13.3,8.7,1.25,1.55,C)
    for x in (2.4,12.75):
        for y in (2,16*n-2):b(x,y,12.89,.8,.8,.14,'bronze')

def chair(plush=False):
    if plush:
        for x in (2,11.5):
            for z in (2,11.5):b(x,0,z,2.5,2.5,2.5,W)
        b(.7,2,1,14.6,4.5,14,'azure')
        b(2.6,6.45,.8,10.8,2,10.85,'silk',faces={'up':'cushion'})
        b(.7,6.5,11.7,14.6,13.9,3.2,'azure',('x',4,8,6.5,12),faces={'north':'tufts'})
        for x in (.6,13.55):
            b(x,6.42,.86,1.85,5.6,11.1,'azure')
            b(x-.18,12,.74,2.21,.65,11.4,'silk')
    else:
        for x in (1,13.3):
            for z in (1.4,12.7):b(x,0,z,1.7,12.1 if z<2 else 19.1,1.7,W)
            b(x-.13,11.8,1.15,1.96,1.35,12.4,C)
            b(x-.07,18.9,12.63,1.84,.8,1.84,C)
        b(2.7,6,1.5,10.6,1.55,12.8,W)
        b(2.67,7.55,1.48,10.66,1.4,11.15,'silk',faces={'up':'cushion'})
        b(2.7,17.3,12.8,10.6,1.5,1.5,C)
        b(2.7,11.3,12.37,10.6,6,2,'silk',faces={'north':'tufts'})

def tabletop(w):
    b(.5,13.55,.55,w-1,.85,14.9,D)
    for i in range(4):b(0,14.4,i*4,w,1.6,3.98,C if i in (0,3) else W,grain='x',seed=i)

def reading():
    tabletop(48)
    for x in (5,38):
        b(x-1.5,0,.65,8,2.25,14.7,W)
        b(x,2.25,4,5,10,8,C)
        b(x-1,11.9,2,7,1.65,12,W)
    b(4,4,6.8,40,2.3,2.4,D)
    for x in (4.5,42.8):b(x,3.1,7.3,.7,4,1.4,'honey')

def desk(open=False):
    tabletop(48)
    for x in (1,33):
        b(x,0,1,14,1.4,14,W)
        panel(x+.7,1.4,2.2,12.6,12.15,12.1)
        for i in range(2):
            z=-1.5 if open and i else 1.45
            b(x+1,1.75+5.8*i,z,12,5.6,2.3-z,C)
            b(x+5.1,4+5.8*i,z-.68,3.8,.8,.75,'bronze')
    b(14,11.6,2,20,1.95,12,W)
    b(21.8,12,1.44,4.4,.8,.57,'bronze')

def plinth():
    for x in (1.6,12):
        for z in (1.6,12):b(x,0,z,2.4,3,2.4,D)
    b(.7,2,.7,14.6,1.4,14.6,C)
    panel(1.4,3.4,1.4,13.2,10.2,13.2)
    tabletop(16)

def clock():
    b(1,0,2.8,14,1.3,10.4,W)
    panel(1.7,1.3,3.4,12.6,3.9,9.2)
    b(2,5.2,4,12,1,8,C)
    panel(3,6.2,9,10,12,3)
    for x in (2.8,11.55):b(x,6.2,4.2,1.65,11.8,7.8,W)
    b(1.15,18,2.7,13.7,1.5,10.6,C)
    panel(1.7,19.5,3.3,12.6,10.9,9.4)
    b(2.5,19.6,3.15,11,10.7,.2,D,faces={'north':'dial'})
    b(1,30.4,2.65,14,1.15,10.7,W)
    b(2,31.55,3.6,12,.45,8.8,'bronze')

def chess():
    b(.5,0,.5,15,1.65,15,W)
    b(1,1.64,1,14,.17,14,C,faces={'up':'board'})
    for side,mat in enumerate(('shadow','bone')):
        for col,rank,h in [(0,0,2),(2,0,2.5),(4,0,3.4),(5,0,2.8),(7,0,2),
                           (0,1,1.5),(2,2,1.5),(3,3,1.5),(5,1,1.5),(7,2,1.5),(6,3,2)]:
            x=1.875+1.75*(7-col if side else col);z=1.875+1.75*(7-rank if side else rank)
            b(x-.63,1.81,z-.63,1.26,.43,1.26,mat)
            b(x-.32,2.23,z-.32,.64,h-.61,.64,mat)
            b(x-.5,1.81+h-.49,z-.5,1,.51,1,mat)
            if h>3:b(x-.22,1.81+h,z-.22,.44,.58,.44,'brass')

def quill():
    b(4,0,3,7,4,7,'ink')
    b(5,4,4,5,1,5,'iron')
    b(5.6,4.98,4.6,3.8,.5,3.8,'ink')
    for ang in (0,38):b(-1.8,4.95,6.36,10,10,.04,'feather',('y',ang,7,5,6.4),only=('north','south'))

def easel():
    b(.5,1,5,15,13,1.4,W,('x',9,8,1,5))
    for i in range(6):
        x=1.43+4.55*(i%3);y=2+5.75*(i//3)
        b(x,y,4.6,3.9,5,.5,'vellum',('x',9,8,1,5))
        b(x+.31,y+.32,4.45,3.28,4.36,.17,D,('x',9,8,1,5),faces={'north':'cover'+str(i)})
    for x in (1.4,13.4):b(x,0,4.9,1.2,1.3,1.7,D)
    b(7,0,11.5,2,12,1.35,W,('x',-21,8,0,12))
    b(1,.9,4,14,.6,2,C)

def sign():
    b(7,16,14.5,2,15,1.5,'iron')
    b(7.45,22,.1,1.1,1.15,14.6,'iron')
    b(7.93,20,.25,.1,11,14.25,'scroll',only=('east','west'))
    for z in (3,12):
        b(7.65,3,z,.7,19,.65,'bronze')
    b(6.95,8.1,.3,2.1,11.4,14.7,C,faces=dict(east='quarto',west='quarto'))
    b(6.85,1.4,.12,2.3,5.25,15.15,W,faces=dict(east='letters',west='letters'))

def globe(hemisphere=False):
    b(3,0,3,10,1.45,10,W);b(5,1.45,5,6,.85,6,C)
    b(7,2.3,7,2,2,2,'bronze')
    faces={f:'world'+str((i+2*hemisphere)%4) for i,f in enumerate(('north','east','south','west'))}
    b(2.8,4.3,2.8,10.4,9.7,10.4,'world2',faces=faces)
    b(7.2,14,7.2,1.6,.65,1.6,'brass')

def vase():
    for y,w,h,m in ((0,7,1.6,'bronze'),(1.6,5,4,'honey'),(5.6,3,3,'bronze'),(8.6,4,1,'honey')):
        b(8-w/2,y,8-w/2,w,h,w,m)
    for angle in (0,63,127):b(1,9.5,7.95,14,11,.1,'fern',('y',angle,8,10,8),only=('north','south'))

def boxlight(x,y,z,w,h,lit):
    b(x,y,z,w,h,w,'light' if lit else 'shade',glow=10 if lit else 0,
      faces={'down':'grid'+str(int(lit))})
    for dy in (0,h-.6):b(x-.17,y+dy,z-.17,w+.34,.6,w+.34,W)
    for dx in (-.08,w-.48):
        for dz in (-.08,w-.48):b(x+dx,y+.6,z+dz,.56,h-1.2,.56,C)

def ceiling(lit,stem=False):
    if stem:
        b(5.5,15,5.5,5,1,5,W);b(7.3,7,7.3,1.4,8,1.4,C)
    boxlight(1,1 if stem else 10,1,14,6,lit)

def wall(lit):
    b(5,2,14.5,6,8,1.5,W);b(7,4,7,2,2,7.5,C)
    boxlight(3.5,6,3.25,9,9,lit)

def lamp(lit):
    b(3.5,0,3.5,9,1.2,9,W);b(5,1.2,5,6,1.5,6,C);b(6.5,2.7,6.5,3,3.3,3,W)
    boxlight(3,6,3,10,10,lit)

def pendant(lit):
    b(13,31,6,6,1,4,'iron')
    for sign in (-1,1):
        for i in range(9):
            x=16+sign*(1+i*1.37);y=30.9-i*.94
            b(x-.83,y-.3,7.65,1.66,.6,.7,'iron',('z',-sign*34,x,y,8))
            if not i%2:b(x-.24,y-.49,7.51,.48,.98,.98,'steel')
    b(.35,19,5.8,31.3,4.2,4.4,W)
    for i,y in enumerate((7,3,6,1,5)):
        x=2.75+i*6.6
        b(x-.62,18.85,5.68,1.24,4.5,4.64,'bronze')
        b(x-.22,y+4,7.78,.44,15-y,.44,'brass')
        b(x-1.85,y,6.15,3.7,4.1,3.7,'light' if lit else 'shade',glow=12 if lit else 0)
        b(x-2,y+4,6,4,.72,4,'bronze')
        b(x-1,y+4.72,7,2,.7,2,'brass')

def fixture(name,title,draw,recipe,**opts):
    ingredients=dict(W='dark_oak_planks',S='stick',T='dark_oak_slab',B='book',C='chest',L='lantern',
        G='gold_nugget',I='iron_nugget',F='feather',K='ink_sac',Y='blue_wool',H='iron_chain',A='glass',
        P='paper',D='clock',E='emerald',N='snowball',R='flower_pot',V='warped_roots',O='blue_dye')
    room.piece('folio_'+name,'Walnut Library '+title,draw,recipe,{k:ingredients[k] for k in sorted(set(recipe)-set('/ '))},**opts)

def build():
    tall=(1,2,1)
    fixture('cubby','Open Cubby',cube,'TTT/W W/TTT',count=2)
    fixture('books','Gilt Bookcase',cube,' B /BWB/TTT',states=[dict(layout=i) for i in range(10)],
        tags=['enchantment_power_provider'],hint='Use an empty hand to rearrange the books. Sneak to go back. Counts as a bookshelf.')
    fixture('drawer','Drawer Base',dresser,'TGT/WCW/TGT',states=OPEN)
    fixture('cupboard','Sliding Cabinet',lambda open:dresser(open,True),'WWW/CGC/TTT',states=OPEN)
    fixture('steps','Short Ladder',ladder,'S S/STS/S S',tags=['climbable'],count=2)
    fixture('ladder','Tall Ladder',lambda:ladder(2),'STS/SGS/STS',dims=tall,tags=['climbable'])
    fixture('armchair','Wing Chair',lambda:chair(True),' Y /YYY/WTW',dims=tall)
    fixture('chair','Guest Chair',chair,'SYS/SYS/T T',dims=tall)
    fixture('table','Trestle Table',reading,'TTT/WSW/T T',dims=(3,1,1))
    fixture('desk','Writing Desk',desk,'TTT/CGC/W W',dims=(3,1,1),states=OPEN,
        hint='Open each pedestal and the shallow center drawer separately.')
    fixture('plinth','Display Plinth',plinth,' T / W / G ')
    fixture('clock','Longcase Clock',clock,'WDW/WGW/TTT',dims=tall)
    fixture('chess','Chess Match',chess,'KNK/NTN',tool=None)
    fixture('quill','Quill and Ink',quill,' F/KI',tool=None)
    fixture('easel','Cover Display',easel,'BPB/PBP/S S')
    fixture('sign','Bookshop Sign',sign,'III/SBS/ T ',dims=tall)
    fixture('globe','Turning Globe',globe,' O /PEP/ T ',states=[dict(hemisphere=v) for v in (False,True)],
        hint='Use an empty hand to turn the globe.')
    fixture('vase','Turquoise Sprigs',vase,' V /GRG/ G ',tool=None)
    fixture('flush','Ceiling Light',ceiling,'TTT/ALA',states=ON)
    fixture('hanging','Drop Light',lambda lit:ceiling(lit,True),' S /TTT/ALA',states=ON)
    fixture('sconce','Wall Lantern',wall,'ALW/ TS',states=ON)
    fixture('lamp','Desk Lamp',lamp,'ALA/ S / T ',states=ON)
    fixture('pendant','Five Light Chandelier',pendant,'HGH/WWW/LLL',states=ON,dims=(2,2,1),
        split=lambda es,s:[(dict(part=i),chunk) for i,chunk in enumerate(rotate_rows(es))])
    room.finish()

def rotate_rows(es):
    a,b,c,d=partition(es,2,2,1)
    return c,d,a,b

if __name__=='__main__':build()
