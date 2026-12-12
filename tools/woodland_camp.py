"""The Woodland Explorer collection. Dimensions are in model pixels, front faces north.
Run with Python + Pillow. Moving blades and hands use the same palette as the baked parts.
"""
import json,math
from christmas_fireside import furnishing_recipe,A,D,R,N,box,move,save
from festival_mesh import Mesh

colors={
 'ash':'d69e61','cut':'dfa664','oak':'a46539','bark':'67412e','rim':'754729','dark':'402a24',
 'pine':'657f28','moss':'8aa437','olive':'506026','leaf':'547a29','sprout':'92b342','fern':'315730',
 'canvas':'68832e','linen':'ede1bc','hem':'fff1ce','tan':'c3a678','stripe':'cbb673',
 'brass':'df9628','gold':'ffcc55','bronze':'a3581e','iron':'39343b','ebony':'1b1d28',
 'steel':'797c82','tin':'b5b3a6','white':'ffffed','ink':'203348','blue':'357eab','lens':'84d6fc',
 'lake':'6eacd2','sea':'3b728c','red':'d4503c','pink':'d66392','violet':'7462a2','wax':'ffed94',
 'straw':'d89b54','reed':'ab662c','paper':'f1dcac','cork':'b27c48','rope':'c69b63','mist':'acdff5',
 'map':'3f7b40','clock':'efe2c1','plank':'9c6536','end':'b68552','blanket':'648635','sticker':'e0bc62'
}
from furniture_paint import Paint,partition
from woodland_paint import art

paint=Paint(motifs=art(),prefix='field')
E=paint.elements

def p(*args,**kwargs):return paint.add(*args,**kwargs)
def vine(x,y,z,h,flip=False):
    w=h*.625
    p(x-w/2,y-h,z,w,h,.06,'ivy_r' if flip else 'ivy',only=('north','south'))
def sprig(x,y,z):
    p(x-2.4,y-.2,z,4.8,3.2,.04,'spray',only=('north','south'))
def stud(x,y,z):p(x-.35,y-.35,z-.18,.7,.7,.19,'brass')
def cot():
    for z in (5.4,25):
        for angle in (-26,26):
            turn=('z',angle,8,3.48,z)
            p(.3,2.82,z+(1.38 if angle>0 else 0),15.4,1.32,1.38,'cedar',turn)
        stud(8,3.48,z)
    for x in (.1,14.6):p(x,6,0,1.3,2,32,'oak')
    p(1.4,6.5,0,13.2,1.5,32,'sage')
    p(.9,8,.65,14.2,2.15,7,'linen',('x',-6,8,9,4),faces={'up':'pillow'})
    p(.6,8,8,14.8,1.1,23.65,'moss')
    p(.54,8.02,8,14.92,1.24,1.1,'sage')
    p(.5,9.1,19.7,15,.31,12.2,'linen',faces={'up':'throw'})
    p(.5,7,31.48,15,2.4,.48,'linen')
    p(.5,4.88,31.91,15,3,.07,'tassels',only=('north','south'))
def director():
    for x in (1,13.5):
        for z in (2,12.5):
            p(x,.4,z,1.5,11.6,1.5,'steel',grain='x')
            p(x,0,z,1.53,1.45,1.53,'iron')
            p(x-.06,7,z-.06,1.62,1.1,1.62,'iron')
            stud(x+.75,7.55,z-.06)
        p(x-.43,12,1.7,2.36,1,12.65,'oak')
        turn=('x',9,8,13,13)
        p(x,13,12.4,1.5,8,1.5,'sage',turn)
        p(x-.05,20.2,12.35,1.6,.9,1.6,'iron',turn)
    p(2.5,7.24,2,11,.76,11,'moss')
    p(2.5,13.55,12.45,11,6.25,.98,'moss',turn)
    for z in (3,11):
        for angle in (28,-28):
            p(1.18,3.74,z+(.6 if angle>0 else 0),13.64,.66,.58,'steel',('z',angle,8,4,z))
        stud(8,4,z)
def bench():
    for x in (2,26):p(x,0,2,4,3,12,'walnut')
    p(0,1.95,1,32,4.95,14,'log',faces={'east':'endcut','west':'endcut'})
    for z,m in zip((1,4.5,8,11.5),('oak','honey','oak','oak')):
        p(0,6.9,z,32,1.1,3.46,m)
    turn=('x',14,16,8,12)
    for x in (.7,16.65):
        for u in (x,x+12.5):
            p(u,6.7,11.9,2,12.3,1.75,'cedar',turn)
            p(u+.6,16.2,11.64,.8,.8,.27,'bronze',turn)
            p(u+.6,10.1,11.64,.8,.8,.27,'bronze',turn)
        for y in (9.35,14.26):p(x+2,y,12.15,10.5,4.75,1.17,'oak',turn)
        p(x+2,13.27,12.1,10.5,1,1.28,'sage',turn)
    vine(28.3,7.95,.91,7.85);vine(25.9,7.9,.84,4.8,True)
    p(.55,14.4,11.79,2.62,4.2,.06,'ivy_r',turn,only=('north','south'))
def shelter():
    for x in (2,27):
        for z in (3,11):p(x,0,z,3,6,3,'cedar')
    p(2,4,1,28,2,13,'oak')
    for x in (2.35,16.3):p(x,6,1.35,13.35,2,12,'sage',faces={'up':'pad'})
    # Backboards end inside the roof. Broad painted grain runs up the back.
    for x in range(2,30,4):
        top=30+min(x,28-x)
        p(x,6,14,4,top-6,2,'cedar' if x in (2,22) else 'oak')
        p(x+(2 if x<16 else 0),top,14,2,2,2,'oak')
    p(2,8,13.64,28,2,1,'cedar')
    p(2,29,13.64,28,1.6,1,'cedar')
    for side in (-1,1):
        x=0 if side<0 else 30
        p(x,0,0,2,31,16,'fir')
        p(x+.05,0,0,1.9,31,.42,'steel',grain='x')
        p(x+(1.62 if side<0 else .06),.1,.52,.32,29.4,13.45,'oak')
        for z in (1.1,5.6,10.1,14.6):
            p(x+(-.16 if side<0 else 1.86),.1,z,.3,30.6,.55,'fir')
        cx=16+side*7.72
        turn=('z',-45*side,cx,37.81,8)
        p(cx-11.38,36.76,.42,22.76,2.1,15.58,'fir',turn)
        p(cx-11.38,36.76,0,22.76,2.1,.42,'steel',turn,grain='y')
        p(cx-11,36.12,.43,22,.65,13.55,'cedar',turn)
        for z in (1.1,5.6,10.1,14.6):p(cx-11.28,38.82,z,22.56,.31,.55,'fir',turn)
    p(15.25,45,0,1.5,1.48,16,'fir')
    p(15.24,45,-.01,1.52,1.48,.42,'steel')
def sling():
    p(1,4,1,14,3.95,14,'sage')
    turn=('x',7,8,8,12)
    p(1,7.6,12,14,13,1.75,'moss',turn)
    for x in (1,13.1):
        p(x,7.95,1,1.9,4.15,11.7,'moss')
        p(x,10.9,6,1.9,4.9,6.55,'moss',('x',34,8,12,9))
    p(3.35,7.95,1,9.3,.48,11,'linen',faces={'up':'sling'})
    p(3.35,8,11.6,9.3,8,.45,'linen',turn,faces={'north':'sling'})
    p(3.35,4.32,.88,9.3,4.11,.45,'linen')
    p(3.35,2.83,.81,9.3,2.28,.08,'tassels',only=('north','south'))
    # Two wooden spreaders take the load from four straight corner cords.
    for sign in (-1,1):
        x=8+sign*6
        for z in (3,11):p(x-.34,11.95,z,.68,8.1,.68,'rope')
        p(x-.73,19.75,2.55,1.46,1.18,9.54,'cedar')
        p(7.58,18.64,6.92,.84,13.52,.84,'rope',('z',sign*26.565,8,32,7.34))
    p(6.8,31.36,6.45,2.4,2,2.4,'steel')
    p(7.42,33.36,7,1.16,13.14,1.16,'rope')
    for y in (34,43):p(7.18,y,6.78,1.64,1.3,1.64,'steel')
    p(6,46.5,5.6,4,1.5,4,'cedar')
def board():
    for x in (2,26):
        p(x,1.3,3,4,1.2,10,'steel');p(x+1,2.5,7,2,3,2,'iron')
        for z in (3.3,10.7):p(x+1,0,z,2,1.95,2,'iron')
    p(1,4,6,30,27,4,'steel')
    p(2,5,5.8,28,25,.25,'cedar')
    p(3,14,5.51,26,15,.31,'paper',faces={'north':'survey'})
    for x,y,w,h,mat,a in [(4,6,6,7,'slide',-7),(12,8,6,4,'note',3),(20,6,8,7,'note',-4),(8,13,6,2,'ticket',12),(16,5.8,3,2,'paper',-12)]:
        turn=('z',a,x+w/2,y+h/2,5.3)
        p(x,y,5.21,w,h,.6,'paper',turn,faces={'north':mat})
        p(x+w/2-.36,y+h-.68,5,.72,.72,.22,'scarlet',turn)
    for x in (1.48,30.52):
        for y in (4.48,30.52):stud(x,y,6)
def shelf():
    p(0,14,0,16,2,16,'oak',faces={'up':'sawn'})
    p(6,1,13,4,13,3,'cedar')
    p(6.7,5,8.1,2.6,11,2.2,'oak',('x',-45,8,10,9.2))
    vine(9,13.96,5.42,6)
def skull():
    p(4,4,14,8,11,2,'cedar');p(4.5,4.5,13.6,7,10,.4,'oak')
    p(6,8,10,4,3,4,'iron')
    turn=('x',30,8,10,8)
    for i,s in enumerate((-1,1)):
        p(8+3.3*i-3.3,7.35,5.86,3.3,5.6,5.9,'bone',turn,faces={'north':['socket_r','socket'][i]})
        p(8+s*2.4-.98,11.1,5.58,1.96,.83,1.1,'bone',turn)
        # Tapered swept horns with bands of dark keratin.
        p(8+s*4.32-2,11,7.8,4,2.24,2.45,'cedar',('z',s*32,8+s*4.32,12,9),faces={'north':'horn'})
        p(8+s*6.25-.93,12.25,8,1.86,2.95,2,'oak',('x',20,8,13,9))
        p(8+s*6.25-.73,13.85,9,1.46,1.45,2.75,'cedar',('x',-19,8,14,10))
        p(8+s*6.25-.47,12.32,11,.94,2.23,1,'walnut',('x',-14,8,14,11))
    p(6.05,2.25,5.46,3.9,6.55,3.64,'bone',turn,faces={'north':'snout'})
    p(5.57,6.46,6.14,4.86,2.6,3.4,'bone',turn)
def scroll(x,y,z):
    p(x,y,z,1.8,1.8,6,'paper')
    p(x-.1,y-.1,z+2.35,2,2,1,'cedar')
    p(x+.4,y+.4,z-.05,1,1,.05,'oak')
    p(x+.7,y+.7,z-.12,.4,.4,.1,'walnut')
def drawers(opened):
    p(2,0,2,12,1.3,12,'cedar')
    p(2.3,1.3,2.4,11.4,11.8,11.3,'cedar',grain='y')
    p(2,13,2,12,1,12,'oak')
    for i in range(4):
        y=1.7+2.8*i;z=1.94-(1.55 if opened and i==3 else 0)
        p(3,y,z,10,2.55,2.3,'oak')
        p(4,y+.92,z-.35,2.25,.77,.36,'brass')
    for x in (4,6.1):scroll(x,14,5)
    vine(11.67,14,1.52,10);vine(10,13.9,1.48,5,True)
    sprig(11.3,13.96,3)
def bottle():
    p(5,0,5,6,.6,6,'lens');p(5,8.5,5,6,.5,6,'window')
    p(5,.6,5,6,7.9,6,'window',only=('north','south','east','west'))
    p(6.5,9,6.5,3,2.4,3,'window')
    p(6.1,10.8,6.1,3.8,.8,3.8,'lens')
    p(6.75,11.6,6.75,2.5,1.5,2.5,'oak')
    turn=('z',22.5,8,4.5,8)
    p(6.9,1.25,7,2.2,6.5,2,'paper',turn)
    p(6.8,3.9,6.9,2.4,1,2.2,'cedar',turn)
    p(7.75,4,6.8,.7,.7,.12,'scarlet',turn)
def basket(opened):
    p(1,0,2,14,6.95,12,'reed',grain='x')
    p(1,6.95,2,14,1,12,'honey')
    p(2,7.95,3,12,.16,10,'walnut')
    for x in (1.5,13.5):
        p(x,7,7,1,6.8,2,'reed')
        stud(x+.5,8.28,7)
    p(1.5,13.8,7,13,1.2,2,'honey')
    if not opened:
        # A bound wicker lid sits down on the rim. The contents are visible only when open.
        p(1.35,7.95,2.28,13.3,.55,11.44,'oak')
        for z in (2.55,8.12):p(1.68,8.5,z,12.64,.34,5.35,'reed',grain='x')
        return
    p(3,8.11,4,2,2,2,'scarlet');p(3.7,10.11,4.6,.36,.5,.36,'fir')
    p(5.6,8.11,3.6,5,1.7,2.7,'honey',faces={'up':'bread'})
    p(10.8,8.11,9,1.4,2.6,1.4,'fir');p(11,10.71,9.2,1,.8,1,'oak')
    p(2.1,8.11,9,7.5,1.1,3,'gingham')
def trunk(opened):
    p(0,0,0,16,12,16,'cedar')
    p(0,12,0,16,4,16,'oak')
    for x in (.25,13.75):
        p(x,0,-.09,2,16,.1,'bronze');p(x,15.92,0,2,.16,16,'brass')
        for y in (.3,10,13.3):p(x-.1,y,-.26,2.2,2,.18,'brass');stud(x+.94,y+1,-.26)
    for y in (.1,11.8,15.3):p(0,y,-.14,16,.55,.18,'bronze')
    p(6.85,10.7,-.44,2.3,2.8,.32,'iron')
    p(7.5,11.6,-.65,1,1,.24,'brass' if opened else 'bronze')
    p(4,3,-.21,4.8,4.8,.22,'paper',('z',-8,6,5,0),faces={'north':'seal'})
    p(9.7,6,-.22,2.9,2,.24,'paper',('z',11,11,7,0),faces={'north':'ticket'})
    p(-.12,2,2,.15,5,5,'paper',faces={'west':'slide'})
    p(15.98,4,2,.18,12,12,'paper',faces={'east':'forest'})
    p(5,15.97,2,11,.16,12,'paper',faces={'up':'forest'})
def binoculars():
    for x in (3.4,9):
        p(x,0,5.5,3.6,1,4,'iron');p(x,1,5.6,3.6,6,3.8,'cedar')
        p(x,6.8,5.5,3.6,1,4,'iron');p(x+.4,7.8,5.9,2.8,.18,3.2,'lens',faces={'up':'glint'})
        p(x+.4,.65,5.38,2.8,.4,.2,'brass')
    p(7,4,6.7,2,1,1.5,'steel')
    for s in (-1,1):
        p(8+5.9*s-.4,.34,9,.8,6.4,.64,'cedar',('z',s*22,8+5.9*s,3.54,9))
        p(8+6.94*s-1,.09,9,2,.57,.64,'cedar')
def scope():
    for axis,angle in [('z',-29),('z',29),('x',-29)]:
        # The front pair splay sideways. The third leg extends directly back.
        z=7 if axis=='z' else 9
        turn=(axis,angle,8,10,z)
        p(7.29,-.8,z-.71,1.42,10.96,1.42,'cedar',turn)
        for y in (-1.02,6.42):p(7.2,y,z-.8,1.6,1.1,1.6,'bronze',turn)
    p(6,9,6,4,2,4,'brass');p(7,11,7,2,1,2,'bronze')
    turn=('x',12,8,13.5,8)
    p(6,11.32,2,4,4,9,'fir',turn)
    for z in (2,6,10):p(5.85,11.17,z,4.3,4.3,.81,'brass',turn)
    p(5.6,10.92,.55,4.8,4.8,1.5,'bronze',turn)
    p(6,11.32,.41,4,4,.15,'lens',turn,faces={'north':'glint'})
    p(6.8,12.12,11,2.4,2.4,3,'cedar',turn)
    p(6.5,11.82,14,3,3,1,'brass',turn)
def chart():
    p(.2,0,.2,15.6,.22,15.6,'paper',faces={'up':'coast'})
    p(1,.22,1,3,.08,4,'paper',('y',-12,2,.22,3),faces={'up':'note'})
    p(3,.22,9,3,.7,3,'iron',faces={'up':'compass'})
    p(10,.22,2,3,.64,3,'iron',faces={'up':'glint'})
    p(11.15,.28,5,.7,.5,3.3,'oak')
def lantern(on):
    p(6,9,14,4,7,2,'cedar');p(7,13,5,2,2,9,'oak')
    p(7.5,10,5.45,1,3,1,'iron')
    for y in (1,9):p(4,y,2,8,1,8,'iron')
    p(5,10,3,6,.55,6,'iron')
    p(5,2,3,6,7,6,'amber' if on else 'steel',glow=13 if on else 0)
    for x in (4.3,10.94):
        for z in (2.3,8.94):p(x,2,z,.76,7,.76,'iron')
    for y in (3.35,7.25):p(4.42,y,2.42,7.16,.42,7.16,'iron')
    vine(9.3,15,12.96,4);sprig(8,14.9,12.95)
def face():
    p(2,5,11,12,11,5,'cedar');p(2.35,5.36,10.85,11.3,10.28,.2,'oak')
    p(3.1,5.6,10.76,9.8,9.8,.12,'paper',faces={'north':'dial'})
    p(6.6,15.85,12,2.8,.15,2,'brass')
    vine(13.2,15.9,10.54,6.2);sprig(12.3,15.7,10.58)
def fan(on):
    p(5.5,15,5.5,5,1,5,'oak');p(7,9,7,2,6,2,'cedar')
    p(6,7,6,4,2,4,'bronze');p(5.7,6.25,5.7,4.6,.75,4.6,'brass')
    p(6,2,6,4,4.25,4,'amber' if on else 'paper',glow=14 if on else 0)
    p(5.84,1.6,5.84,4.32,.4,4.32,'brass')

# Entity mesh and inventory share the same small moving parts.
def b(x,y,z,w,h,d,m):E.append(box(x,y,z,x+w,y+h,z+d,m))
# Moving parts use the same coordinates in the inventory miniature and the renderer.
def moving(name):
    if name=='den_blades':
        for axis in (0,1):
            for sign in (-1,1):
                lo=1.45 if sign>0 else -7.7
                if axis:b(lo,-.25,-1.2,6.25,.5,2.4,'iron')
                else:b(-1.2,-.25,lo,2.4,.5,6.25,'iron')
    if name=='blades':
        for axis in (0,1):
            for sign in (-1,1):
                for i,(start,length,width,h,m) in enumerate([(1,6.7,2,.54,'oak'),(3,4,1.92,.65,'pine'),(3.4,3,.38,.72,'moss'),(1.8,.7,1.91,.76,'brass')]):
                    lo=start if sign>0 else -start-length
                    if axis:b(lo,-.26,-width/2,length,h,width,m)
                    else:b(-width/2,-.26,lo,width,h,length,m)
    if name=='pendulum':
        b(-.22,-4,-.21,.44,4.1,.42,'bronze');b(-1,-4.4,-.35,2,1.9,.7,'brass')
        b(-.57,-4,-.42,1.14,1.1,.12,'gold')
    if name in ('hour','minute'):
        b(-.19,-.42,-.11,.38,2.72 if name=='hour' else 4,.22,'iron')
        if name=='minute':b(-.46,-.46,-.19,.92,.92,.38,'brass')
parts={'blades':(8,8,8),'pendulum':(8,5.5,13.3),'hour':(8,10.5,10.8),'minute':(8,10.5,10.45)}
def mechanisms():
    mesh=Mesh({k:v+' '+v+' '+v for k,v in colors.items()},128)
    for name in (*parts,"den_blades"):
        mesh.part(name);E.clear();moving(name)
        for e in E:
            x,y,z=e['from'];X,Y,Z=e['to']
            dimensions=[X-x,Y-y,Z-z];sizes=[math.ceil(n) for n in dimensions]
            inflate=[round((n-i)/2,5) for n,i in zip(dimensions,sizes)]
            mesh.add(e['faces']['up']['texture'][1:],x+inflate[0],-Y+inflate[1],-Z+inflate[2],*sizes)
            mesh.current[-1]['inflate']=inflate
    mesh.save('woodland_mechanisms')

def model(name,es,icon=False):
    mats=sorted({f['texture'][1:] for e in es for f in e['faces'].values()})
    tex={k:N+'block/woodland/'+k for k in mats}
    tex['particle']=N+'block/woodland/oak'
    data=dict(parent='minecraft:block/block',textures=tex,elements=es)
    if icon:
        lo=[min(e['from'][i] for e in es) for i in range(3)]
        hi=[max(e['to'][i] for e in es) for i in range(3)]
        k=min(1.52,15/max(b-a for a,b in zip(lo,hi)))
        data['elements']=list(move(es,*[8-(a+b)*k/2 for a,b in zip(lo,hi)],k))
        data['display']=dict(gui=dict(rotation=[26,145,0],translation=[0,0,0],scale=[.88]*3))
    path=('item/' if icon else 'block/woodland/')+name
    save(A/'models'/(path+'.json'),data,True)
    return N+path

# recipe characters are vanilla ingredient paths. The first ingredient unlocks discovery.
pieces=[
 ('trail_cot','Woodland Folding Cot',cot,(1,1,2),'PWW/S S',dict(W='green_wool',P='white_wool',S='stick')),
 ('trail_director_chair',"Woodland Director’s Chair",director,(1,2,1),' W /SWS/I I',dict(W='green_wool',S='spruce_slab',I='iron_nugget')),
 ('ivy_log_bench','Ivy Log Bench',bench,(2,2,1),'S S/LLV',dict(L='spruce_log',V='vine',S='spruce_slab')),
 ('gabled_trail_shelter','Gabled Trail Shelter',shelter,(2,3,1),' G /GPG/LWL',dict(P='spruce_planks',G='green_terracotta',L='spruce_log',W='green_wool')),
 ('canvas_sling_chair','Canvas Sling Chair',sling,(1,3,1),' S /RWR/GWG',dict(W='white_wool',G='green_wool',R='string',S='iron_chain')),
 ('leaf_ceiling_fan','Leaf Ceiling Fan',fan,None,' S /GCG/ L ',dict(C='copper_ingot',G='moss_carpet',L='lantern',S='stick')),
 ('bracket_cage_lantern','Bracket Cage Lantern',lantern,None,'SV/LI',dict(L='lantern',S='spruce_slab',V='vine',I='iron_nugget')),
 ('trail_compass_clock','Trail Compass Clock',face,None,'VSC/ G ',dict(C='clock',S='spruce_planks',G='gold_nugget',V='vine')),
 ('ram_skull_mount','Carved Ram Skull Mount',skull,None,'B B/BSB/ Q ',dict(B='bone',Q='quartz',S='spruce_planks')),
 ('trail_map_drawers','Trail Map Drawers',drawers,None,'PVP/GCG/GSG',dict(C='chest',V='vine',G='gold_nugget',P='paper',S='spruce_planks')),
 ('ivy_bracket_shelf','Ivy Bracket Shelf',shelf,None,'SS/VF',dict(S='spruce_slab',V='vine',F='spruce_fence')),
 ('blue_message_bottle','Blue Message Bottle',bottle,None,' P /DGB',dict(G='glass_bottle',P='paper',D='light_blue_dye',B='brown_dye')),
 ('trail_picnic_basket','Trail Picnic Basket',basket,None,' S /WBW/PCP',dict(W='wheat',S='stick',B='bread',P='bamboo',C='chest')),
 ('expedition_trunk','Expedition Trunk',trunk,None,'PGP/GCG/PLP',dict(C='chest',P='spruce_planks',G='gold_nugget',L='leather')),
 ('trail_binoculars','Trail Binoculars',binoculars,None,'G G/CIC/S S',dict(G='glass_pane',C='copper_ingot',I='iron_nugget',S='string')),
 ('brass_trail_telescope','Brass Trail Telescope',scope,None,' GT/ C /S S',dict(T='spyglass',G='green_dye',C='copper_ingot',S='stick')),
 ('expedition_board','Wheeled Expedition Board',board,(2,2,1),'PPP/SCS/I I',dict(P='paper',S='stick',C='brown_wool',I='iron_nugget')),
 ('expedition_floor_chart','Expedition Floor Chart',chart,None,'PCP/ PG',dict(P='paper',C='compass',G='glass_pane'))
]
def generate():
    mechanisms()
    en=A/'lang/en_us.json';lang=json.loads(en.read_text(encoding='utf8'))
    lang['hint.jugcraft.trail_optics']='%s× • Walk away or sneak to lower the lens'
    for name,title,make,dims,pattern,key in pieces:
        lang['block.jugcraft.'+name]=title
        prop='lit' if make in (fan,lantern) else 'open' if make in (trunk,basket,drawers) else None
        entries=[]
        for setting in ([True,False] if prop=='lit' else [False,True] if prop else [None]):
            E.clear()
            if prop:make(setting)
            else:make()
            if not entries:
                icon=list(E)
                for part in (['blades'] if make==fan else ['hour','minute','pendulum'] if make==face else []):
                    E.clear();moving(part);icon.extend(move(E,*parts[part]))
                save(A/'items'/(name+'.json'),dict(model=dict(type='minecraft:model',model=model(name,icon,True))))
                E.clear()
                if prop:make(setting)
                else:make()
            piecesByCell=partition(E,*dims) if dims else [E]
            if make==sling:piecesByCell.reverse()
            for i,es in enumerate(piecesByCell):
                state={}
                if prop:state[prop]=str(setting).lower()
                if dims:state['part']=('head','foot')[i] if make==cot else str(i)
                suffix=''.join('_'+x for x in state.values())
                path=model(name+suffix,es)
                for j,f in enumerate(('north','east','south','west')):
                    entries.append(dict(when=dict(facing=f,**state),apply=dict(model=path,y=j*90)))
        save(A/'blockstates'/(name+'.json'),dict(multipart=entries))
        item=N+name
        cond=dict(type='minecraft:survives_explosion')
        if dims:cond=dict(type='minecraft:all_of',terms=[cond,dict(type='minecraft:match_block',blocks=item,state=dict(part='head' if make==cot else '0'))])
        save(D/'loot_table/blocks'/(name+'.json'),dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name=item)],condition=cond)]))
        key={k:'minecraft:'+v for k,v in key.items()}
        furnishing_recipe(name,dict(type='minecraft:crafting_shaped',category='building',pattern=pattern.split('/'),key=key,result=dict(id=item,count=1)))
        save(D/'advancement/recipes/building_blocks'/(name+'.json'),dict(parent='minecraft:recipes/root',
             criteria=dict(material=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items=next(iter(key.values())))]))),rewards=dict(recipes=[item])))
    lang['block.jugcraft.leaf_ceiling_fan.hint']='Use for light. Sneak and use to start or stop the blades.'
    lang['block.jugcraft.canvas_sling_chair.hint']='Hang under a beam with three clear blocks below it.'
    for name,power in [('brass_trail_telescope',6),('trail_binoculars',3)]:
        lang['block.jugcraft.'+name+'.hint']=f'Place and use empty-handed for {power}x zoom. Sneak to look away.'
    paint.save(A/"textures/block/woodland")
    save(en,lang)
    for tag,items in [('mineable/axe',[N+row[0] for row in pieces]),('beds',[N+'trail_cot'])]:
        f=R/'data/minecraft/tags/block'/(tag+'.json')
        v=json.loads(f.read_text()) if f.exists() else dict(replace=False,values=[])
        v['values']+=sorted(set(items)-{x if isinstance(x,str) else x['id'] for x in v['values']});save(f,v)

if __name__=='__main__':generate()
