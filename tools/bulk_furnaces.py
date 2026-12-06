"""OpenAI Codex (GPT-6). Two larger hearths for the existing coking and steel recipes.

Coordinates are pixels from the front left floor corner, right / up / back.
Carve a solid first. Emit the same disjoint boxes for baked models and physics.
Run this file directly. Use --check to compare without writing.
"""
from pathlib import Path
import io
import json
import sys
import random

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
A = RES / 'assets/jugcraft'
D = RES / 'data/jugcraft'
LIB = ROOT / 'art/owner-library/originals/Blocks'
CHECK = '--check' in sys.argv
WRITTEN = set()
OVEN, FOUNDRY = 'bulk_coke_oven', 'bulk_steel_foundry'
SIZES = {OVEN:(64,96,64), FOUNDRY:(80,96,96)}
STOCK = {'dial':'dp_gauge','vents':'dp_grille','warning':'dp_hazard','panel':'dp_olive','hatch':'dp_gunmetal'}
PALETTE = {
    'brick':'482528 713430 91432f b65d40 d08157',
    'clay':'675246 94745a b99973 d9bf92 f6e1b5',
    'soot':'151619 24242a 2d2c32 37373d 535259',
    'iron':'131a22 222c37 333f4b 475664 647380',
    'steel':'272f3b 424e59 5a6873 73838c 9cafb4',
    'brass':'553524 865027 af762f d6953d f5ca68',
    'copper':'542c27 8f4834 b9613b d98650 fab36e',
    'paint':'282d21 414c2e 59673a 6d7a49 879155',
    'black':'0c1016 11161d 171e29 1d2430 262f3b',
    'dull':'2d1818 3f2420 572b22 703424 843f29',
    'heat':'b43617 ed5813 ff9221 ffc345 fff293',
    'stone':'262733 383945 494854 57565e 726f75',
    'rivet':'364049 56606b 818c93 a1aeb5 c6d0d0',
    'jade':'104240 127064 199480 39c594 a6ffd8',
    'red':'62212a 892832 a93628 c24729 df7044',
}

def put(path, data):
    if not isinstance(data,bytes):
        data=(json.dumps(data,separators=(',',':'),ensure_ascii=False)+'\n').encode()
    WRITTEN.add(path)
    if path.exists() and path.read_bytes()==data:
        return
    if CHECK:
        raise ValueError(f'Outdated {path}')
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_bytes(data)

def tiles():
    directory=A/'textures/block/hearth'
    for name,colors in PALETTE.items():
        rng=random.Random(name)
        frames=8 if name=='heat' else 1
        im=Image.new('RGB',(16,16*frames))
        for t in range(frames):
            for y in range(16):
                for x in range(16):
                    v=2+rng.choice([0]*10+[-1,1])
                    if name in ('brick','clay','stone','soot'):
                        # Stagger stretchers. Worn upper edges and darker bed joints repeat cleanly.
                        h=4 if name in ('brick','soot') else 8
                        w=8 if h==4 else 16
                        i=(x+y//h*w//2)%w
                        j=y%h
                        v=2+((x//w+y//h*3)%5==1)+(rng.random()<.1)
                        if i==0 or j==0:v=0
                        elif i==1 or j==1:v=min(4,v+1)
                        elif j==h-1 or i==w-1:v=max(1,v-1)
                    elif name=='heat':
                        import math
                        v=round(2.5+math.sin(x*.7854+t*.7854)+.65*math.cos(y*.7854-t*.7854))
                    elif name in ('iron','steel','copper','paint'):
                        if y%8==1 and x%8<6:v+=1
                        if y%8==7:v-=1
                    elif name in ('brass','rivet','jade','red'):
                        v=[2,3,4,3,2,2,1,1][(x+y//3)%8]
                    im.putpixel((x,y+t*16),tuple(bytes.fromhex(colors.split()[max(0,min(4,v))])))
        buf=io.BytesIO()
        im.save(buf,format='PNG')
        put(directory/(name+'.png'),buf.getvalue())
        if frames>1:put(directory/(name+'.png.mcmeta'),{'animation':{'frametime':4,'interpolate':True}})
    # The small inspection tiles are unmodified copies of the owner's paired 48 px oven faces.
    for state in ['off','on']:
        name='coke_oven_'+state+'.png'
        put(directory/('eye_'+state+'.png'),(LIB/name).read_bytes())

class Solid:
    def __init__(self,size,lit):
        self.grid=np.zeros(size,np.uint8)
        self.names=['air']
        self.lit=lit

    def box(self,x,y,z,X,Y,Z,mat):
        assert all(0<=a<b<=m for a,b,m in zip((x,y,z),(X,Y,Z),self.grid.shape)),(x,y,z,X,Y,Z)
        if mat not in self.names:self.names.append(mat)
        self.grid[x:X,y:Y,z:Z]=self.names.index(mat)

    def drum(self,cx,cz,y,Y,r,mat,inside=0):
        # Chamfer the four corners without rounding away the large flat sides.
        for dz in range(-r,r):
            k=max(0,abs(2*dz+1)//2-int(r*.60))
            self.box(cx-r+k,y,cz+dz,cx+r-k,Y,cz+dz+1,mat)
        if inside:self.drum(cx,cz,y,Y,inside,'air')

    def arch(self,cx,y,z,Z,r,straight,mat):
        # Tall jambs and a stepped half-circle.
        self.box(cx-r,y,z,cx+r,y+straight,Z,mat)
        for j in range(0,r,2):
            a=max(1,round((r*r-(j+1)**2)**.5))
            self.box(cx-a,y+straight+j,z,cx+a,y+straight+min(j+2,r),Z,mat)

    def oven(self):
        b,d,a=self.box,self.drum,self.arch
        hot='heat' if self.lit else 'dull'
        b(1,0,2,63,4,62,'stone')
        b(2,4,3,62,7,61,'iron')
        # Broad courses, two raised belts, corbelled crown, narrow flue.
        for y,Y,r in [(7,42,27),(42,48,25),(48,53,22),(53,57,18),(57,60,14)]:
            d(32,34,y,Y,r,'brick')
        for y,r in [(10,28),(38,28),(47,24),(55,18)]:
            d(32,34,y,y+2,r,'iron')
        d(32,34,60,63,13,'steel')
        d(32,34,63,67,10,'soot')
        d(32,34,67,94,8,'brick')
        d(32,34,70,73,9,'iron')
        d(32,34,86,89,9,'iron')
        d(32,34,91,96,10,'soot')
        d(32,34,94,96,10,'steel')
        d(32,34,82,96,6,'air')
        d(32,34,81,82,6,'black')
        # Iron arch, refractory lining and recessed split door.
        a(32,7,3,16,21,14,'iron')
        a(32,8,2,14,18,13,'clay')
        a(32,9,1,13,15,12,'steel')
        a(32,10,0,10,13,11,'air')
        a(32,10,6,10,13,11,'iron')
        b(31,10,5,33,34,7,'black')
        for y in (14,24):
            for x,X in ((12,27),(37,52)):
                b(x,y,0,X,y+3,7,'soot')
                for k in (x+2,X-3):b(k,y+1,0,k+1,y+2,1,'rivet')
            for x in (12,49):b(x,y-1,0,x+3,y+4,4,'steel')
        b(24,18,5,40,23,7,'black')
        b(25,19,5,39,22,6,hot)
        for x in (27,31,35):b(x,18,4,x+1,23,6,'iron')
        b(26,14,2,38,16,7,'brass')
        b(36,12,1,39,18,4,'copper')
        b(16,5,0,48,9,10,'clay')
        b(21,1,0,43,5,6,'iron')
        for x in range(24,41,3):b(x,2,0,x+2,4,1,'black')
        # Crown key, retaining rods, anchored lugs and the draw chain.
        b(29,39,1,35,45,13,'clay')
        b(31,40,0,33,43,2,'brass')
        for x in (6,54):
            b(x,7,12,x+4,42,16,'iron')
            for y in (9,37):
                b(x-1,y,11,x+5,y+4,17,'steel')
                b(x+1,y+1,10,x+3,y+3,11,'rivet')
        for x in (4,58):
            for z in (22,44):
                b(x,12,z,x+2,38,z+3,'iron')
                for y in (11,37):b(x-1,y,z-1,x+3,y+3,z+4,'steel')
        # Side fire checks, framed service hatch on the back, top damper.
        for x in (3,59):
            b(x,19,26,x+2,34,42,'iron')
            b(x,23,29,x+2,30,39,'black')
            b(x,25,30,x+2,28,38,hot)
            for z in (31,34,37):b(x,23,z,x+2,30,z+1,'steel')
        b(20,14,60,44,36,63,'iron')
        b(24,16,62,40,32,64,'eye_on' if self.lit else 'eye_off')
        for x in (20,42):b(x,16,63,x+2,35,64,'brass')
        b(29,64,22,35,69,27,'iron')
        b(31,66,16,33,68,26,'steel')
        dx=6 if self.lit else -6
        b(min(32,32+dx),65,16,max(33,33+dx),68,18,'brass')
        b(31+dx,64,16,34+dx,70,18,'red')

    def foundry(self):
        b,d,a=self.box,self.drum,self.arch
        hot='heat' if self.lit else 'dull'
        # Separate front control island, casting bed, and a tall back shaft.
        b(0,0,32,80,4,96,'stone')
        b(0,4,33,80,7,95,'steel')
        b(22,0,1,58,4,36,'stone')
        b(0,0,2,19,4,34,'stone')
        b(0,4,4,18,24,35,'paint')
        b(0,24,3,18,27,36,'iron')
        b(0,27,8,18,45,31,'paint')
        b(0,45,7,19,47,32,'steel')
        b(0,32,7,16,48,8,'dial')
        b(1,29,6,16,31,9,'black')
        b(2,29,6,6,31,7,'jade' if self.lit else 'paint')
        b(10,29,6,14,31,7,'red' if not self.lit else 'soot')
        b(1,7,3,16,21,5,'iron')
        for y in range(9,20,2):b(3,y,2,14,y+1,4,'steel')
        b(12,22,1,15,26,5,'brass')
        b(13,23,0,14,28,2,'red')
        for z in (13,25):
            b(1,38,z,18,41,z+3,'iron')
            b(0,39,z+1,1,40,z+2,'brass')
        # Back stack with bands, a flared open charging hopper and wear lining.
        for y,Y,r,m in [(7,12,30,'iron'),(12,39,28,'soot'),(39,43,30,'steel'),
                        (43,56,25,'brick'),(56,60,26,'iron'),(60,75,21,'soot'),
                        (75,78,22,'steel'),(78,82,15,'iron'),(82,86,17,'steel'),
                        (86,91,21,'iron'),(91,94,25,'paint'),(94,96,26,'steel')]:
            d(38,64,y,Y,r,m)
        for y,r in [(95,23),(91,19),(87,16),(83,12),(80,11)]:
            d(38,64,y,96,r,'air')
        d(38,64,79,80,11,'black')
        for x in (18,54):
            b(x,12,40,x+4,56,44,'iron')
            b(x,12,84,x+4,56,88,'iron')
            for z in (39,86):
                for y in (14,37,53):
                    b(x-1,y,z,x+5,y+4,z+4,'steel')
                    b(x+1,y+1,z-1,x+3,y+3,z+5,'rivet')
        for x in (21,51):
            b(x,60,47,x+3,76,51,'steel')
            b(x,60,77,x+3,76,81,'steel')
        # Recessed tapping arch in front. Gate moves vertically when running.
        a(40,8,31,46,17,17,'iron')
        a(40,10,30,46,14,15,'clay')
        a(40,12,29,42,11,13,'air')
        a(40,12,38,44,10,13,'black')
        b(32,17,36,48,30,40,hot)
        gate=26 if self.lit else 19
        b(31,gate,34,49,33,37,'steel')
        b(31,gate,33,49,gate+2,38,'iron')
        b(38,gate,34,42,45,37,'rivet')
        b(35,39,32,45,48,41,'copper')
        b(34,47,31,46,50,42,'iron')
        for x in (24,54):
            for y in (14,25):
                b(x-1,y,29,x+4,y+4,35,'steel')
                b(x,y+1,28,x+2,y+3,29,'brass')
        # A lined runner feeds four permanent ingot recesses. No loose drop models.
        for x in (24,50):
            for z in (4,24):b(x,4,z,x+6,11,z+8,'iron')
        b(23,9,2,57,12,34,'steel')
        b(24,12,3,56,15,34,'clay')
        b(25,15,4,55,17,24,'iron')
        for x in (27,34,41,48):
            b(x,15,6,x+5,16,21,hot)
            b(x,16,6,x+5,17,21,'air')
            b(x+1,15,21,x+4,16,23,hot)
            b(x+1,16,21,x+4,17,23,'air')
        b(28,15,22,52,16,24,hot)
        b(28,16,22,52,17,24,'air')
        b(34,15,24,46,19,40,'clay')
        b(37,15,24,43,16,40,hot)
        b(37,16,24,43,19,40,'air')
        for x in (26,51):
            b(x,10,1,x+3,18,5,'copper')
            b(x,15,0,x+3,17,2,'rivet')
        b(32,10,1,48,15,3,'warning')
        # Riveted blower on the right. A hot air main returns to the upper shaft.
        b(63,7,42,78,24,69,'paint')
        b(61,7,40,79,11,71,'iron')
        b(64,13,41,77,22,43,'black')
        for y in range(14,22,2):b(65,y,40,76,y+1,42,'steel')
        b(68,24,51,75,66,58,'copper')
        b(55,63,51,75,70,58,'copper')
        for y in (24,39,57,66):
            b(67,y,50,76,y+3,59,'iron')
            b(76,y+1,53,77,y+2,56,'rivet')
        b(58,62,50,61,71,59,'steel')
        b(64,26,44,67,42,47,'rivet')
        b(62,20,43,68,28,49,'iron')
        # Fixed shaft, slide rails and safety hoop behind the animated crank.
        b(68,15,38,74,21,43,'iron')
        b(61,27,46,64,41,49,'steel')
        b(60,39,43,68,42,49,'iron')
        b(60,26,43,68,28,49,'iron')
        b(77,11,35,79,25,43,'steel')
        b(63,24,35,79,26,43,'iron')
        b(63,24,34,79,25,35,'brass')
        b(63,9,35,79,11,43,'iron')
        # Two large back service panels, condensate return and side inspection ports.
        b(26,14,90,50,37,93,'iron')
        for x in (27,39):
            b(x,15,92,x+10,35,94,'paint')
            for y in range(17,26,3):b(x+1,y,94,x+9,y+1,95,'steel')
            b(x+3,29,94,x+7,31,96,'brass')
        for x in (8,64):
            b(x,19,58,x+5,35,70,'steel')
            b(x,24,60,x+5,30,68,'black')
            b(x,26,61,x+5,28,67,hot)
        b(5,8,54,9,52,58,'copper')
        b(6,49,54,17,53,58,'copper')
        for y in (11,36,48):b(4,y,53,10,y+2,59,'iron')
        b(4,8,53,11,11,59,'iron')

FACES={'west':(0,-1),'east':(0,1),'down':(1,-1),'up':(1,1),'north':(2,-1),'south':(2,1)}
def rectangles(sub):
    """Greedy disjoint cuboids inside one cell, including its structural core."""
    vox=sub.copy()
    for a in zip(*np.nonzero(vox)):
        value=vox[a]
        if not value:continue
        hi=[int(k+1) for k in a]
        for axis in (0,2,1):
            while hi[axis]<16:
                face=[slice(i,j) for i,j in zip(a,hi)]
                face[axis]=hi[axis]
                if not np.all(vox[tuple(face)]==value):break
                hi[axis]+=1
        vox[tuple(slice(i,j) for i,j in zip(a,hi))]=0
        yield list(map(int,a)),hi,value

def uv(face,p,q):
    x,y,z=p
    X,Y,Z=q
    return {'down':[x,16-Z,X,16-z],'up':[x,z,X,Z],'north':[16-X,16-Y,16-x,16-y],
            'south':[x,16-Y,X,16-y],'west':[z,16-Y,Z,16-y],'east':[16-Z,16-Y,16-z,16-y]}[face]

def texture(m):
    return 'jugcraft:block/'+(STOCK[m] if m in STOCK else 'hearth/'+m)

def mesh(s, miniature=False):
    # Orient coordinates for north. Use the full grid to suppress buried surfaces across cell seams.
    world=s.grid[::-1,:,:]
    dims=world.shape
    pieces={}
    for y in range(0,dims[1],16):
        for z in range(0,dims[2],16):
            for x in range(dims[0]-16,-1,-16):
                cell=world[x:x+16,y:y+16,z:z+16]
                if not cell.any():continue
                elements=[]
                boxes=[]
                for lo,hi,i in rectangles(cell):
                    boxes.append(lo+hi)
                    material=s.names[i]
                    faces={}
                    for face,(axis,sign) in FACES.items():
                        at=[slice(v+a,v+b) for v,a,b in zip((x,y,z),lo,hi)]
                        k=at[axis].start-1 if sign<0 else at[axis].stop
                        if 0<=k<dims[axis]:
                            at[axis]=k
                            if np.all(world[tuple(at)]):continue
                        coords=uv(face,lo,hi)
                        mat=material
                        if mat.startswith('eye_'):
                            if face=='south':
                                # Map the complete owner tile across the 16-pixel inspection panel.
                                coords[0]+=x-24
                                coords[2]+=x-24
                            else:mat='iron'
                        elif mat=='dial' and face!='north':mat='iron'
                        faces[face]={'texture':'#'+mat,'uv':coords}
                        if mat=='heat':faces[face]['tintindex']=-1
                    if faces:
                        el={'from':lo,'to':hi,'faces':faces}
                        if material in ('heat','eye_on','jade'):el['light_emission']=12
                        elements.append(el)
                # Culling entire buried boxes can expose the back of an adjacent shell box.
                # Seal against the geometry actually emitted, including tile boundaries in
                # the one-piece icon. In-world seams are covered by the adjoining slice.
                occupied=np.zeros(cell.shape,bool)
                for el in elements:
                    occupied[tuple(slice(a,b) for a,b in zip(el['from'],el['to']))]=True
                for el in elements:
                    lo,hi=el['from'],el['to']
                    for face,(axis,sign) in FACES.items():
                        if face in el['faces']:continue
                        k=lo[axis]-1 if sign<0 else hi[axis]
                        if 0<=k<16:
                            at=[slice(a,b) for a,b in zip(lo,hi)]
                            at[axis]=k
                            if occupied[tuple(at)].all():continue
                        elif not miniature:continue
                        material=s.names[cell[tuple(lo)]]
                        if material.startswith('eye_') or material=='dial':material='iron'
                        el['faces'][face]={'texture':'#'+material,'uv':uv(face,lo,hi)}
                pieces[(1+(x-dims[0])//16,y//16,z//16)]=(elements,boxes)
    return pieces

def model(elements):
    used=sorted({f['texture'][1:] for e in elements for f in e['faces'].values()})
    return dict(parent='minecraft:block/block',textures={'particle':texture('iron'),**{s:texture(s) for s in used}},elements=elements)

def check_connected(grid):
    # Only face contact supports an attachment. Do not wrap around the grid.
    solid = grid != 0
    seen = np.zeros_like(solid)
    seen.flat[solid.argmax()] = True
    while True:
        before = seen.sum()
        for axis in range(3):
            v = np.moveaxis(seen, axis, 0)
            v[:-1] |= v[1:]
            v[1:] |= v[:-1]
            seen &= solid
        if seen.sum() == before:
            break
    loose = np.argwhere(solid & ~seen)
    if len(loose):
        raise ValueError(f'Detached voxel at {loose[0]}')

def parked_drive(s):
    # Rasterise the parked crank into the same solid. This cuts away hidden
    # interfaces between the slide and guides even at inventory scale.
    b=s.box
    b(66,14,37,76,21,39,'steel')
    b(68,12,37,74,23,39,'steel')
    b(69,16,36,73,20,37,'brass')
    b(70,21,36,72,23,37,'red')
    b(61,35,40,69,37,47,'brass')
    b(65,33,39,68,39,41,'red')
    b(66,26,42,68,35,44,'steel')

def machine(name):
    pair=[]
    for active in (False,True):
        s=Solid(SIZES[name],active)
        (s.oven if name==OVEN else s.foundry)()
        check_connected(s.grid)
        pair.append(mesh(s))
        if not active:
            if name==FOUNDRY:parked_drive(s)
            icon=mesh(s,miniature=True)
            assert icon.keys()==pair[0].keys()
    idle,active=pair
    assert list(idle)[0]==(0,0,0)
    assert idle.keys()==active.keys(),(idle.keys()-active.keys(),active.keys()-idle.keys())
    variants={}
    physics=[]
    miniature=[]
    width,height,depth=SIZES[name]
    scale=15/max(width,height,depth)
    for n,(offset,(els,boxes)) in enumerate(idle.items()):
        other,active_boxes=active[offset]
        different=els!=other
        rec=dict(at=offset,boxes=boxes)
        if different:
            rec['lit']=True
            if boxes!=active_boxes:rec['working']=active_boxes
        physics.append(rec)
        for lit,e in [(False,els),(True,other)]:
            key=f'hearth/{name}/{n}'+('_on' if different and lit else '')
            put(A/'models/block'/(key+'.json'),model(e))
            for rotation,side in enumerate(('north','east','south','west')):
                variants[f'facing={side},lit={str(lit).lower()},part={n}']={'model':'jugcraft:block/'+key,'y':rotation*90}
        dx,dy,dz=offset
        center=[dx*16+width/2-16,dy*16-height/2,dz*16-depth/2]
        for e in icon[offset][0]:
            coords={k:[round(8+(a+b)*scale,5) for a,b in zip(e[k],center)] for k in ('from','to')}
            miniature.append({**e,**coords})
    stale=set((A/'models/block/hearth'/name).glob('*.json'))-WRITTEN
    if stale:raise ValueError(f'Remove obsolete hearth slices {sorted(stale)}')
    put(A/'blockstates'/(name+'.json'),{'variants':variants})
    put(A/'models/item'/(name+'.json'),model(miniature))
    put(A/'items'/(name+'.json'),{'model':{'type':'minecraft:model','model':'jugcraft:item/'+name}})
    put(RES/'jugcraft/hearth'/(name+'.json'),physics)
    print(name,len(physics),'cells',sum(bool(c.get('lit')) for c in physics),'active',len(miniature),'visible boxes')

def drives():
    # The existing renderer takes master-relative pixels. Looking north, screen-right is -X.
    from machine_rotors import disc,prism,turned
    iron,metal,gold,red=['block/hearth/'+m for m in ('iron','steel','brass','red')]
    def bar(x,y,z,X,Y,Z,material):
        return prism('z',z,Z,[(x,y),(X,y),(X,Y),(x,Y)],material,material)
    c=(-55,17.5,38)
    wheel=disc('z',37,39,-55,17.5,5.75,metal,iron,16)
    spoke=bar(-55.65,18,36.5,-54.35,23,37,metal)
    for degree in range(0,360,60):wheel+=turned(spoke,'z',degree,c)
    wheel+=disc('z',35.7,36.8,-55,17.5,2,iron,gold,8)
    wheel+=disc('z',35.8,36.5,-55,21.8,.8,gold,red,8)
    slide=bar(-53,35,40.5,-45,37,46.5,gold)
    slide+=bar(-52,33,39,-49,39,40.5,red)
    slide+=bar(-51.5,26,42,-49.5,35,44,metal)
    def drive(center,quads,**options):
        return dict(block=FOUNDRY,axis='z',center=list(center),property='lit',speed=12,ease=14,
                    always=True,when={},quads=quads,**options)
    return {'foundry_blower':drive(c,wheel),'foundry_air_slide':drive((-49,34,43),slide,stroke=5)}

def integrate(write,assets,data):
    # Same path when running the full data generator or just these two hearths.
    lang=assets/'lang/en_us.json'
    names=json.loads(lang.read_text(encoding='utf8'))
    pick=data.parent/'minecraft/tags/block/mineable/pickaxe.json'
    tag=json.loads(pick.read_text(encoding='utf8'))
    for name,old,label,pattern,key in [
        (OVEN,'coke_oven','Bulk Coke Oven',['BIB','FOF','BIB'],
            dict(B='minecraft:bricks',I='#c:plates/iron',F='minecraft:blast_furnace')),
        (FOUNDRY,'steel_foundry','Bulk Steel Foundry',['SHS','FOF','BSB'],
            dict(B='minecraft:bricks',S='jugcraft:steel_block',H='minecraft:hopper',F='minecraft:blast_furnace'))]:
        ident='jugcraft:'+name
        names['block.jugcraft.'+name]=label
        span,rate = (('4 wide, 4 deep','One coke per 15 s') if name==OVEN else
                     ('5 wide, 6 deep','One steel per 10 s, or 5 s with oxygen'))
        names['block.jugcraft.'+name+'.site']=span+', 6 high. Place at front left.'
        names['block.jugcraft.'+name+'.rate']=rate+'. See Bulk furnaces in the guide.'
        if ident not in tag['values']:tag['values'].append(ident)
        condition={'condition':'jugcraft:feature_enabled','feature':'machines'}
        recipe={'fabric:load_conditions':[condition],'type':'minecraft:crafting_shaped','category':'misc',
                'pattern':pattern,'key':{**key,'O':'jugcraft:'+old},'result':{'id':ident,'count':1}}
        write(data/'recipe'/(name+'.json'),recipe)
        write(data/'advancement/recipes/misc'/(name+'.json'),{
            'fabric:load_conditions':[condition],'parent':'minecraft:recipes/root',
            'criteria':{'smelter':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'jugcraft:'+old}]}}},
            'rewards':{'recipes':[ident]}})
        loot=json.loads((data/'loot_table/blocks'/(old+'.json')).read_text().replace('jugcraft:'+old,ident).replace('blocks/'+old,'blocks/'+name))
        write(data/'loot_table/blocks'/(name+'.json'),loot)
    write(lang,names)
    if not CHECK:lang.write_text(json.dumps(names,ensure_ascii=False,indent=2)+"\n",encoding="utf8",newline="\n")
    write(pick,tag)

def formatted(path,value):
    put(path,(json.dumps(value,indent=2,ensure_ascii=False)+'\n').encode())

if __name__=='__main__':
    import numpy as np
    from PIL import Image
    tiles()
    for key in SIZES:machine(key)
    rotor_file=A/'machine_rotor_quads.json'
    motion=drives()
    formatted(rotor_file,{**motion,**{k:v for k,v in json.loads(rotor_file.read_text()).items() if k not in motion}})
    integrate(formatted,A,D)
    manifest=ROOT/'tools/data/generated-material-resources.json'
    paths=set(json.loads(manifest.read_text()))
    paths.update(p.relative_to(RES).as_posix() for p in WRITTEN if p.is_relative_to(D))
    formatted(manifest,sorted(paths))
