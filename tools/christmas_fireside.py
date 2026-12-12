"""Christmas fireside. Original Jugcraft joinery, textiles, ceramics and stained glass.
Run from the repository root with Pillow. Model north faces the viewer, so +X is the viewer's left.
"""
from pathlib import Path
from math import sin, hypot
import json, random
from PIL import Image
from fireside_paint import RAMPS, Swatches

swatches=Swatches()

R=Path('src/main/resources')
A=R/'assets/jugcraft'
D=R/'data/jugcraft'
N='jugcraft:'
HEARTH='winterberry_fireplace'
SPRAY='winterberry_mantel_spray'
RACK='brass_rail_firewood_stand'
CHAIR='cranberry_slatted_armchair'
SLED='tartan_sled_lounger'
TRAY='walnut_serving_tray'
MUG='fireside_cocoa_mug'
GREEN='holly_green_parcel'
RED='cranberry_parcel'
LIGHT='cranberry_carry_lantern'
palette=dict(oak='a96537',warm='c58446',edge='e0a565',walnut='784127',bark='502e23',dark='38222a',
             slate='545566',iron='353646',steel='818397',silver='a6a9b3',stone='93929a',light='b9b6af',ash='696777',
             gold='edb840',brass='b17327',honey='ffda66',coal='25202a',ember='ed4923',flame='ffb127',glass='ffe482',
             red='b72532',wine='73182c',scarlet='e84636',blush='ff8060',cream='ffedc8',sage='729945',fir='255039',
             leaf='447333',pine='173932',berry='d92435',mint='8ebd53',cocoa='562e26',mug='50333a',glaze='986061',
             foam='fff0d6',end='d99c59',plaid='b92830',stitch='ffcd7d',dimglass='715046')
wood={'oak','warm','edge','walnut','bark','dark'}
fabric={'red','wine','scarlet','cream','fir','sage','berry','mint'}
def furnishing_recipe(name,recipe):
    recipe['fabric:load_conditions']=[dict(condition=N+'feature_enabled',feature='agriculture')]
    save(D/'recipe'/(name+'.json'),recipe)

def save(p,obj,compact=False):
    # Item scaling and cutting a model into cells can bring painted faces
    # together. Finish the exported copy after both transforms.
    if 'models' in p.parts and isinstance(obj, dict) and obj.get('elements'):
        import model_writer
        obj = dict(obj, elements=list(obj['elements']))
        if p.stem.startswith(('den_drapes', 'den_landscape', 'den_print', 'snowy_pet_sign')):
            model_writer.finish_closed(obj['elements'])
        else:
            model_writer.finish_elements(obj['elements'])
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_text(json.dumps(obj,ensure_ascii=False,indent=None if compact else 2,
                 separators=(',',':') if compact else None)+'\n',encoding='utf8',newline='\n')
def textures():
    folder=A/'textures/block/fireside'
    folder.mkdir(parents=True,exist_ok=True)
    for k,v in palette.items():
        rng=random.Random(k)
        im=Image.new('RGB',(16,16))
        for y in range(16):
            for x in range(16):
                color=v
                d=rng.choice([-5,-2,0,0,1,4])
                if k in wood:
                    line=(y+round(sin(.43*x+.7*y)*.8))%7
                    d+=[-13,-4,5,0,12,4,0][line]+(7 if y==0 else 0)
                elif k=='end':
                    ring=round(hypot(x-7.5,y-8)+.5*sin(.9*y))
                    d+=[-29,-5,7][ring%3] if ring<7 else -64
                elif k=='plaid':
                    # Broad cranberry checks crossed by narrow fir and butter threads.
                    def band(u):return 2 if u in (3,4,11,12) else 1 if u in (0,7,8,15) else 0
                    color=[['d93c30','aa1c29','234835'],['aa1c29','741d2b','132e28'],['234835','132e28','46744b']][band(x)][band(y)]
                    if x==6 or y==6:color='ffe3b4'
                    if x==14 or y==14:color='d49236'
                    if (x+y)%2:d+=9
                elif k in fabric:d+=5 if (x+y)%2 else -4
                elif k in ('stone','light','ash','slate'):
                    d+=round(7*sin(x//3+3*(y//2)))+(-14 if rng.random()<.045 else 0)
                elif k in ('glass','flame'):d+=int(18*sin(.6*x)+14*sin(.5*y))
                im.putpixel((x,y),tuple(max(0,min(255,n+d)) for n in bytes.fromhex(color)))
        im.save(folder/(k+'.png'))

def box(x,y,z,X,Y,Z,mat,*,turn=None,glow=0,end=None,grain=False,uv=None):
    assert x<X and y<Y and z<Z,(x,y,z,X,Y,Z)
    faces={}
    for face in ('north','south','east','west','up','down'):
        side=face in ('east','west')
        cap=face in ('up','down')
        u,U=(z,Z) if side else (x,X)
        v,V=(z,Z) if cap else (-Y,-y)
        def span(a,b):
            size=min(16,max(.5,b-a))
            start=min(round(a*2)/2%16,16-size)
            return start,start+size
        u,U=span(u,U);v,V=span(v,V)
        cut=end and face in ('north','south')
        faces[face]=dict(texture='#'+(end if cut else mat),uv=uv or ([0,0,16,16] if cut else [u,v,U,V]))
        if grain and not cap:faces[face]['rotation']=90
    e={'from':[x,y,z],'to':[X,Y,Z],'faces':faces}
    if turn:
        axis,angle,*origin=turn
        e['rotation']=dict(axis=axis,angle=angle,origin=origin)
    if glow:e['light_emission']=glow
    return e

def move(es,x=0,y=0,z=0,k=1):
    def pt(v):return [round(a*k+b,5) for a,b in zip(v,(x,y,z))]
    for e in es:
        a=dict(e);a['from']=pt(e['from']);a['to']=pt(e['to'])
        if 'rotation' in e:a['rotation']=dict(e['rotation'],origin=pt(e['rotation']['origin']))
        yield a

def cells(es,nx,ny,nz):
    # Slice flat panels on the cell planes, retaining the texture coordinates at the cut.
    pieces=[[] for _ in range(nx*ny*nz)]
    for e in es:
        lo,hi=e['from'],e['to']
        for iz in range(nz):
            for iy in range(ny):
                for ix in range(nx):
                    offset=[16*ix,16*iy,16*iz]
                    a=[max(l,b) for l,b in zip(lo,offset)];b=[min(h,o+16) for h,o in zip(hi,offset)]
                    if any(l>=h for l,h in zip(a,b)):continue
                    faces={}
                    for f,face in e['faces'].items():
                        axis,positive={'west':(0,False),'east':(0,True),'down':(1,False),'up':(1,True),'north':(2,False),'south':(2,True)}[f]
                        if (b[axis]!=hi[axis] if positive else a[axis]!=lo[axis]):continue
                        u=(2 if axis==0 else 0,f in ('north','east'))
                        v=(2,f=='down') if axis==1 else (1,True)
                        if face.get('rotation')==90:u,v=v,(u[0],not u[1])
                        def crop(direction,i):
                            j,rev=direction
                            p,q=[(n-lo[j])/(hi[j]-lo[j]) for n in (a[j],b[j])]
                            if rev:p,q=1-q,1-p
                            l,h=face['uv'][i::2]
                            return [round(l+(h-l)*r,4) for r in (p,q)]
                        x,X=crop(u,0);y,Y=crop(v,1)
                        faces[f]=dict(face,uv=[x,y,X,Y])
                    part=dict(e,faces=faces);part['from']=a;part['to']=b
                    pieces[nx-1-ix+nx*(iy+ny*iz)].extend(move([part],*[-v for v in offset]))
    return pieces

def model(name,es,icon=False):
    es=list(es)
    assert es,name
    mats={face['texture'][1:] for e in es for face in e['faces'].values()}
    tex={k:('minecraft:block/fire_0' if k=='fire' else N+'block/fireside/'+k) for k in sorted(mats)}
    tex['particle']=N+'block/fireside/'+('stone' if name.startswith(HEARTH) else 'oak')
    data=dict(parent='minecraft:block/block',textures=tex,elements=es)
    if icon:
        low=[min(e['from'][i] for e in es) for i in range(3)]
        high=[max(e['to'][i] for e in es) for i in range(3)]
        k=15/max(b-a for a,b in zip(low,high))
        data['elements']=list(move(es,*[8-k*(a+b)/2 for a,b in zip(low,high)],k))
        data['display']={'gui':dict(rotation=[25,155,0],translation=[0,0,0],scale=[.83]*3)}
    path=('item/' if icon else 'block/fireside/')+name
    save(A/'models'/(path+'.json'),data,True)
    return N+path

def painted(e,face,name,variant=0,vertical=False):
    x,y,z=[b-a for a,b in zip(e['from'],e['to'])]
    w,h=(x,z) if face in ('up','down') else (z if face in ('east','west') else x,y)
    e['faces'][face]=dict(texture='#joinery',uv=swatches.get(name,w,h,variant,vertical))
    return e

def piece_box(x,y,z,X,Y,Z,mat,*,turn=None,glow=0,end=None,grain=False,uv=None):
    # Other collections import box() and supply their own texture dictionaries.
    e=box(x,y,z,X,Y,Z,mat,turn=turn,glow=glow,end=end,grain=grain,uv=uv)
    faces=e['faces']
    if mat in RAMPS and uv is None:
        variant=int(x*3+y*7+z*5)%5
        for face in faces:
            if end and face in ('north','south'):continue
            cap=face in ('up','down')
            vertical=(Z-z>X-x) if cap else grain
            painted(e,face,'pane' if mat=='glass' else mat,variant,vertical)
    return e

def leaf_card(x,y,z,width,height,art,turn=None):
    e=piece_box(x,y,z,x+width,y+height,z+.012,'leaf',turn=turn)
    for f in ('north','south'):painted(e,f,art)
    for f in ('up','down','west','east'):del e['faces'][f]
    return e

def spray(length=16):
    # Layer cutout sprays in three directions. Keep the silhouette broken at both ends.
    rng=random.Random(63)
    yield piece_box(1,.08,5,length-1,1.28,8.6,'leaf')
    for i in range(0,length,4):
        x=min(i,length-7)
        side=-1 if i<length/2 else 1
        z=rng.choice([5.2,6.3,7.2])
        yield piece_box(i+.1,.15,z-1,i+3.9,1.7+rng.random(),z+1.2,'leaf',turn=('y',side*22.5,i+2,1,z))
        for j in range(3):
            art='boughr' if (side>0)^(j==1) else 'bough'
            h=rng.choice([3.3,4.2,5.4])
            z=[3.6,5.3,8][j]+rng.random()*.38
            yield leaf_card(x,rng.uniform(.04,.65),z,7,h,art,('x',[-22.5,22.5,45][j],x+3,1,z))
        yield leaf_card(x,.1,5,7,4.2,'bough',('y',side*45,x+3,1,5))
    for x,y in ([(2,1),(14,2.1),(29,1.5),(42,.6)] if length>16 else [(2,.7),(10,1.5)]):
        yield leaf_card(x,y,2.35,4,3.6,'berries')
        yield piece_box(x+1.2,y+.9,2.05,x+2.65,y+2.23,3.5,'berry')
        yield piece_box(x+.3,y+1.9,2.16,x+1.55,y+3.1,3.7,'berry')

def masonry(x,y,z,X,Y,Z,step,rise,mat='stone'):
    # A continuous recessed mortar bed carries staggered, individually shaded faces.
    yield piece_box(x+.08,y,z+.24,X-.08,Y,Z,'iron' if mat!='soot' else 'bark')
    j=0
    while y<Y-.05:
        l=x
        while l<X-.05:
            r=min(X,l+(step*.5 if j%2 and l==x else step))
            k=mat if mat!='stone' else ('stone','light','stone','stone','ash','stone')[(int(l)+j*3)%6]
            yield piece_box(l+.04,y+.05,z,r-.04,min(y+rise,Y)-.05,Z-.03,k)
            l=r
        j+=1;y+=rise

def hearth():
    yield from masonry(.1,0,0,47.9,4,16,7.95,4)
    yield from masonry(12,4,13.7,36,29,16,8,4,'soot')
    for x in (2,35):
        yield from masonry(x,4,4,x+11,30,16,9,4.25)
        xx=7 if x==2 else 35
        yield piece_box(xx,4,1.9,xx+6,30,9,'oak',grain=True)
        yield piece_box(xx+.75,5,1.55,xx+5.25,28,2,'warm',grain=True)
        for y in (4,26.8):
            yield piece_box(xx-.4,y,1.1,xx+6.4,y+1.8,9,'walnut')
            yield piece_box(xx-.55,y+1.75,.95,xx+6.55,y+2.45,9,'oak')
    yield from masonry(13,26,3,35,30,16,7.33,4)
    yield piece_box(1,29,1.6,47,30.2,16,'bark')
    yield piece_box(.25,30,1,47.75,32.6,16,'oak')
    yield piece_box(0,32.5,.72,48,33.3,16,'warm')
    # Continuous raking timbers against the chimney, with inset masonry courses.
    for j in range(4):
        l=10+j*1.65
        yield from masonry(l,33.3+j*3.15,9,48-l,33.3+(j+1)*3.15,16,8,3.15)
    for x,angle in ((10,-22.5),(38,22.5)):
        rot=('z',angle,x,34,11)
        yield piece_box(x-1.65,33.3,8,x+1.65,46.6,15.7,'oak',grain=True,turn=rot)
    yield piece_box(12.6,45.1,7.6,35.4,46.3,16,'walnut')
    yield piece_box(12,46.2,7.4,36,47.95,16,'warm')
    yield piece_box(13.1,4.1,4,34.9,5.2,13.6,'coal')
    for x in (14,21,28):
        yield piece_box(x,5.3,5,x+6.2,8.5,12,'bark',end='end')
    for x in (13.5,20.1,26.8,33.5):
        yield piece_box(x,4,2.6,x+.86,11.7,3.5,'iron')
        yield piece_box(x-.08,11.6,2.5,x+.94,12.5,3.6,'steel')
    for y in (5.2,9.2):yield piece_box(13,y,2.8,35,y+.92,3.45,'steel')

def flames():
    # Warm reflected light exists only in the lit state. Keep the opening dark when cold.
    for j in range(5):
        for i in range(4+j%2):
            x=13+i*6-(3 if j%2 else 0)
            if x>=35:continue
            heat=max(0,4-abs(j-1)-int(abs(x+3-24)/5))
            yield piece_box(max(13,x)+.09,5+j*4,13.56,min(35,x+6)-.09,8.8+j*4,13.64,
                            ('soot','cinder','cinder','coals','coals')[heat],glow=6+2*heat)
    yield piece_box(14,8.54,5,34,8.8,12,'coals',glow=14)
    for x,y,z,w,h in ((14,7,10,19,18),(22,7,8,12,16),(14,7,6,12,13),(19,7,5,10,10)):
        e=piece_box(x,y,z,x+w,y+h,z+.01,'fire',uv=[0,0,16,16],glow=15)
        for f in ('up','down','east','west'):del e['faces'][f]
        yield e
    for x in range(15,34,3):
        yield piece_box(x,5.5,4.75,x+1.5,6.5,4.9,'coals',glow=14)

def chair():
    # Splayed feet and a light, open back. The weave and tuft are painted into one pad.
    for x in (1.35,12.65):
        for z in (2.55,11.45):
            # The leg leans outward across the chair, giving the seat a wider stance.
            lean=-11 if x<8 else 11
            yield piece_box(x,.15,z-.35,x+2.1,7.6,z+2.05,'oak',grain=True,turn=('z',lean,x+1,7,z))
        yield piece_box(x,3.1,2.7,x+1.95,4.55,13.2,'walnut')
        yield piece_box(x,7,2,x+1.75,13.3,3.75,'oak',grain=True)
        yield piece_box(x-.41,13,.66,x+2.34,14.5,14,'warm')
    yield piece_box(.63,6.4,.68,15.37,8.1,14.85,'oak')
    yield piece_box(1.1,5.94,1.1,14.9,6.4,14.4,'walnut')
    yield piece_box(1.03,8,1.18,14.97,9.75,13.5,'wine')
    e=piece_box(1.28,9.68,1.4,14.72,10.1,13.42,'red')
    yield painted(e,'up','pad')
    rot=('x',7,8,8,12.9)
    for x in (1.1,5.1,9.3,13.25):
        yield piece_box(x,8,12.1,x+1.65,24.8,13.9,'oak',grain=True,turn=rot)
    yield piece_box(1,24,12,15,25.6,14,'warm',turn=rot)
    yield piece_box(2,25.55,12.1,14,26.1,13.9,'oak',turn=rot)
    band=piece_box(.92,20.9,11.85,15.08,22.55,14.06,'red',turn=rot)
    yield painted(band,'north','ribbon')

def sled():
    for x in (1,13):
        yield piece_box(x,0,1,x+2,1.65,31,'oak')
        yield piece_box(x,.1,.15,x+2,3.1,2.2,'warm',turn=('x',22.5,x,1.5,1.1))
        for z in (4,14,24,28):
            yield piece_box(x,1,z,x+2,5.3,z+2,'walnut',grain=True)
    for z in (4,14,25):yield piece_box(.3,4.1,z,15.7,5.5,z+2,'walnut')
    # Long, individual planks continue up the tilted back, with no horizontal courses.
    rot=('x',22.5,8,7,25)
    for i,mat in enumerate(('oak','warm','walnut','warm','oak')):
        x=.35+3.07*i
        yield piece_box(x,5.45,1.1,x+3.04,7,26,mat)
        e=piece_box(x,6.9,24.15,x+3.04,20.95,25.9,mat,grain=True,turn=rot)
        yield painted(e,'north','slat'+str(i))
    yield piece_box(.7,17,25.91,15.3,18.3,26.65,'walnut',turn=rot)
    e=piece_box(.1,7,15.55,15.9,8.05,25.5,'red')
    yield painted(e,'up','throw')
    for x in (.08,15.19):
        e=piece_box(x,3.75,15.55,x+.73,8.04,25.5,'red')
        for f in ('east','west'):painted(e,f,'fall')
        yield e
        for j in range(5):
            yield piece_box(x+.04,2.1-(j%2)*.43,15.68+j*1.98,x+.68,3.83,17.05+j*1.98,'cream')
    # One softly shaded bolster with a continuous pinched front and a darker welt.
    yield piece_box(1.55,8.35,22.25,14.45,15.5,24.18,'red',turn=rot)
    e=piece_box(1.79,8.55,21.96,14.21,15.26,22.29,'red',turn=rot)
    # The north face is shaded in the artwork, including the shadow under the welt.
    e['shade']=False
    yield painted(e,'north','pillow')

def stand():
    yield piece_box(.6,1,2,15.4,2.2,14,'iron')
    for x in (.6,14.2):
        for z in (2,12.8):
            yield piece_box(x,0,z,x+1.2,15.4,z+1.2,'slate')
            yield piece_box(x+.15,2,z-.03,x+.48,15,z,'steel')
            yield piece_box(x-.2,14.8,z-.2,x+1.4,15.8,z+1.4,'silver')
            for y in (2.4,12.6):yield piece_box(x-.05,y,z-.05,x+1.25,y+.55,z+1.25,'brass')
        for y in (3,8,13):yield piece_box(x+.1,y,3,x+1.1,y+1.65,13,'oak')
    for z in (2.2,12.7):yield piece_box(1,2,z,15,2.6,z+1,'brass')
    yield piece_box(1,13,13,15,15,14,'walnut')
    yield piece_box(1,14.6,12.9,15,15,14.1,'warm')
def log(i):
    x=1.9+(i%4)*3.08
    y=2.27+i//4*3.15
    z=2.6+(i*7%5)*.24
    yield piece_box(x,y+.32,z,x+2.96,y+2.65,13,'bark')
    yield piece_box(x+.32,y,z+.03,x+2.64,y+2.98,12.96,'walnut')
    yield piece_box(x+.28,y+.27,z-.04,x+2.68,y+2.7,13.04,'bark',end='end')
    yield piece_box(x+.4,y+2.95,z+.12,x+.84,y+3,12.8,'oak')
def tray():
    yield piece_box(.6,.1,2.1,15.4,.88,13.9,'walnut')
    for i in range(5):yield piece_box(1+.08, .86,2.6+2.18*i,14.92,1,4.73+2.18*i,('oak','warm')[i%2])
    for z in (2,13.3):
        yield piece_box(.5,0,z,15.5,1.95,z+.7,'oak')
        yield piece_box(.5,1.94,z,15.5,2.13,z+.7,'edge')
    for x in (.5,14.8):
        yield piece_box(x,0,2.7,x+.7,1.8,13.3,'oak')
        for z in (4,11):yield piece_box(x,1.8,z,x+.7,3.1,z+1,'brass')
        yield piece_box(x,3,4,x+.7,3.55,12,'warm')
def mug():
    # Foot ring, hollow octagonal cup, glazed lip, squared handle, cocoa and floating marshmallows.
    yield piece_box(5.7,0,5.7,10.3,.48,10.3,'cream')
    yield piece_box(5.4,.46,5.4,10.6,1.1,10.6,'mug')
    for y,Y,mat in ((1,2,'mug'),(2,2.45,'glaze'),(2.45,5.5,'mug'),(5.5,5.95,'glaze'),(5.95,6.35,'cream')):
        for z in (5,10.5):yield piece_box(5.65,y,z,10.35,Y,z+.5,mat)
        for x in (5,10.5):yield piece_box(x,y,5.65,x+.5,Y,10.35,mat)
        for x in (5.25,10.05):
            for z in (5.25,10.05):yield piece_box(x,y,z,x+.7,Y,z+.7,mat)
    for y in (1.6,4.6):yield piece_box(10.85,y,7.4,12.9,y+.7,8.6,'glaze')
    yield piece_box(12.5,1.9,7.4,13.25,5,8.6,'mug')
    yield piece_box(5.5,5.1,5.5,10.5,5.72,10.5,'cocoa')
    for x,z in ((6.4,7.8),(8.1,6.7),(8.6,8.5)):
        yield piece_box(x,5.7,z,x+1.16,6.28,z+1.06,'foam',turn=('y',22.5,x+.5,6,z+.5))
    for z in (4.94,10.96):
        for x,y in ((0,0),(-1,0),(1,0),(0,1),(0,-1)):
            yield piece_box(7.72+x*.56,3.62+y*.56,z,8.28+x*.56,4.18+y*.56,z+.1,'gold')
def parcel(green):
    paper,lid,ribbon=('green','green','brass') if green else ('red','red','cream')
    yield piece_box(5.65,0,5.65,10.35,3.3,10.35,paper)
    yield piece_box(5.5,3.25,5.5,10.5,4.3,10.5,lid)
    yield piece_box(7.6,.02,5.47,8.4,4.36,10.53,ribbon)
    yield piece_box(5.46,.03,7.6,10.54,4.39,8.4,ribbon)
    for sign in (-1,1):
        x=8+sign*.87
        rot=('z',sign*22.5,x,4.85,8)
        for y in (4.4,5.23):yield piece_box(x-.8,y,7.62,x+.8,y+.22,8.38,ribbon,turn=rot)
        yield piece_box(x+sign*.72-.12,4.5,7.62,x+sign*.72+.12,5.36,8.38,ribbon,turn=rot)
    yield piece_box(7.5,4.35,7.5,8.5,5.25,8.5,'honey' if green else 'stitch')
def lantern(lit):
    yield piece_box(4,0,4,12,.8,12,'walnut')
    yield piece_box(4.55,.8,4.55,11.45,2,11.45,'red')
    yield piece_box(4.4,1.9,4.4,11.6,2.35,11.6,'brass')
    yield piece_box(5,2.3,5,11,8.45,11,'glass' if lit else 'dimglass',glow=15 if lit else 0)
    for x in (4.6,10.56):
        for z in (4.6,10.56):yield piece_box(x,2,z,x+.84,8.65,z+.84,'wine')
    for z in (4.78,11.02):
        yield piece_box(7.68,2.2,z,8.32,8.5,z+.22,'red')
        yield piece_box(4.9,5.1,z,11.1,5.65,z+.22,'red')
        yield piece_box(7.47,4.94,z-.06,8.53,5.93,z+.32,'gold')
    for x in (4.78,11.02):
        yield piece_box(x,2.2,7.68,x+.22,8.5,8.32,'red')
        yield piece_box(x,5.1,4.9,x+.22,5.65,11.1,'red')
    yield piece_box(4,8.3,4,12,8.8,12,'wine')
    yield piece_box(4.55,8.8,4.55,11.45,9.55,11.45,'red')
    yield piece_box(5.6,9.55,5.6,10.4,10.55,10.4,'walnut')
    for x in (5.2,8,10.5):yield piece_box(x,8.94,4.5,x+.55,9.31,4.55,'flame' if lit else 'coal',glow=11 if lit else 0)
    for x in (4.9,10.5):
        yield piece_box(x,9,7.7,x+.6,14.5,8.3,'red')
        yield piece_box(x-.15,9.4,7.5,x+.75,10.25,8.5,'gold')
    yield piece_box(4.9,14.3,7.7,11.1,15,8.3,'scarlet')
    yield piece_box(6,14.2,7.6,10,15.1,8.4,'walnut')

items={
 HEARTH:('Winterberry Fireplace',['SSS','WFW','BBB'],'Sstone_bricks Wspruce_log Fcampfire Bstone_brick_slab','Use the fire to light or extinguish it. Fit a winterberry spray, then touch the greenery to take it back. Needs three blocks across and three high.'),
 SPRAY:('Winterberry Mantel Spray',[' B ','FLF'],'Bsweet_berries Ffern Lspruce_leaves','Set on a shelf or use on the Winterberry Fireplace to dress the full mantel.'),
 RACK:('Brass Rail Firewood Stand',['I I','G G','ISI'],'Iiron_bars Ggold_nugget Sspruce_slab','Add up to sixteen logs. Use an empty hand to take the last one back.'),
 CHAIR:('Cranberry Slatted Armchair',['  F','WRF','S S'],'Fspruce_fence Wspruce_slab Rred_wool Sstick','Use the cushion or backrest to sit.'),
 SLED:('Tartan Sled Lounger',['  R','SGS','I I'],'Rred_wool Sspruce_slab Ggreen_carpet Iiron_nugget','Place at the foot with a clear block behind it. Sit on the pillow. Fit a walnut tray to the foot and lift it off once empty.'),
 TRAY:('Walnut Serving Tray',['G G','SSS'],'Ggold_nugget Sdark_oak_slab','Fits a side table or the foot of a tartan sled. Add a fireside mug and two parcels. Touch each with an empty hand to take it back.'),
 MUG:('Steaming Fireside Cocoa Mug',[' C ','BTB',' B '],'Ccocoa_beans Bbrick Twhite_dye','A decorative mug with marshmallows. Place alone or add to a walnut tray.'),
 GREEN:('Holly Green Parcel',[' G ','PYP'],'Ggreen_dye Ppaper Yyellow_dye','A display parcel. Place alone or add to a walnut tray.'),
 RED:('Cranberry Parcel',[' R ','PWP'],'Rred_dye Ppaper Wwhite_dye','A display parcel. Place alone or add to a walnut tray.'),
 LIGHT:('Cranberry Carry Lantern',[' I ','RLR',' G '],'Iiron_nugget Rred_dye Llantern Ggold_nugget','Set on a table or floor. Use an empty hand to switch the light.'),
}
def generate():
    global swatches
    swatches=Swatches()
    textures()
    lang_path=A/'lang/en_us.json'
    lang=json.loads(lang_path.read_bytes())
    for name,(title,pattern,keys,hint) in items.items():
        rules=[]
        def piece(suffix,es,**conditions):
            path=model(name+suffix,es)
            for f,y in zip(('north','east','south','west'),range(0,360,90)):
                rules.append(dict(when=dict(facing=f,**{k:str(v).lower() for k,v in conditions.items()}),apply=dict(model=path,y=y)))
        def split(es,dims,suffix='',**conditions):
            for part,els in enumerate(cells(es,*dims)):
                if els:piece(suffix+'_'+str(part),els,part=({0:0,2:1,3:2}[part] if name==SLED else part),**conditions)
        if name==HEARTH:
            base=list(hearth());fire=list(flames());green=list(move(spray(48),y=33.3,z=-1))
            split(base,(3,3,1))
            split(fire,(3,3,1),'_fire',lit=True)
            split(green,(3,3,1),'_spray',dressed=True)
            icon=base+fire+green
        elif name==CHAIR:
            icon=list(chair());split(icon,(1,2,1))
        elif name in (TRAY,SLED):
            high=7 if name==SLED else 0
            icon=[]
            extra={}
            if name==SLED:
                icon=list(sled());split(icon,(1,2,2));extra={'part':0}
            def mask(test):return '|'.join(str(i) for i in range(1,9) if test(i-1))
            base=list(move(tray(),y=high))
            if high:extra['serving']=mask(lambda n:True)
            piece('_board',base,**extra)
            extra.pop('serving',None)
            if not high:icon=base
            for j,(prop,x,y,z,k) in enumerate(((mug(),10.4,1,9,.84),(parcel(True),4.5,1,5.45,.92),(parcel(False),4.5,1,10.55,.92))):
                es=list(move(prop,x-8*k,y+high,z-8*k,k))
                piece('_top'+str(j),es,**extra,serving=mask(lambda n:n&(1<<j)))
        elif name==RACK:
            icon=list(stand());piece('',icon)
            for i in range(16):
                es=list(log(i));piece('_log'+str(i),es,logs='|'.join(map(str,range(i+1,17))))
                if i<10:icon+=es
        elif name==LIGHT:
            icon=list(lantern(True));piece('',icon,lit=True);piece('_off',lantern(False),lit=False)
        else:
            icon=list({SPRAY:spray,MUG:mug,GREEN:lambda:parcel(True),RED:lambda:parcel(False)}[name]())
            piece('',icon)
        save(A/'blockstates'/(name+'.json'),dict(multipart=rules))
        save(A/'items'/(name+'.json'),dict(model=dict(type='minecraft:model',model=model(name,icon,True))))
        lang['block.jugcraft.'+name]=title
        lang['tooltip.jugcraft.'+name]=hint
        loot=json.loads((D/'loot_table/blocks/giant_santa_hat.json').read_text().replace('giant_santa_hat',name))
        if name not in (HEARTH,CHAIR,SLED):loot['pools'][0]['condition']=dict(type='minecraft:survives_explosion')
        save(D/'loot_table/blocks'/(name+'.json'),loot)
        recipe=json.loads((D/'recipe/giant_santa_hat.json').read_text().replace('giant_santa_hat',name))
        recipe.update(pattern=pattern,key={k[0]:'minecraft:'+k[1:] for k in keys.split()},result=dict(id=N+name,count=1))
        save(D/'recipe'/(name+'.json'),recipe)
        save(D/'advancement/recipes/building_blocks'/(name+'.json'),dict(parent='minecraft:recipes/root',
             criteria=dict(material=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items=next(iter(recipe['key'].values())))]))),
             rewards=dict(recipes=[N+name])))
    swatches.image.save(A/'textures/block/fireside/joinery.png')
    save(lang_path,lang)
    tags=R/'data/minecraft/tags/block/mineable'
    for tool,names in [('axe',[RACK,CHAIR,SLED,TRAY]),('pickaxe',[LIGHT,MUG,HEARTH]),('hoe',[SPRAY])]:
        p=tags/(tool+'.json')
        data=json.loads(p.read_bytes()) if p.exists() else {'values':[]}
        for name in names:
            if not any(v==N+name or isinstance(v,dict) and v.get('id')==N+name for v in data['values']):
                data['values'].append(dict(id=N+name,required=False))
        save(p,data)
if __name__=='__main__':generate()
