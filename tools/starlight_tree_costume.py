"""A wearable fir in two pieces. The same fitted geometry supplies both inventory views."""
from festival_mesh import Mesh,rgb,mix
from functools import lru_cache
from christmas_fireside import A,D,N,save
import json,random

ID='starlight_tree_costume'
PAINT={
 'pine':'416a39 224534 102d2a','fir':'63963f 38632e 193d26','leaf':'8abd46 54832c 2b572c',
 'lime':'a7d74d 6fa134 3f6a22','dark':'31503a 163324 112221','red':'ff593e d4232b 811425',
 'wine':'cf3437 861128 501527','silk':'fff1a1 f3b329 c06c14','star':'fff898 ffd036 de801b',
 'white':'fffdec fbeacb d5aaa0','pink':'ffade9 e954ac 9f2879','blue':'9beaff 399ce9 2254ae',
 'orange':'ffd56a ff8a24 ca4817','ice':'b9fff0 4ed7c2 1f9287'
}

@lru_cache(None)
def needles(mat,phase,tip):
    light,base,shadow=map(rgb,PAINT[mat].split())
    # Broken, downward sprays, dark tucked-in branches and a few sunlit tips.
    def paint(face,u,v,w,h):
        if face=='bottom':return shadow
        x=(u+phase)%6
        y=(v+phase//2)%5
        level=('122321','211232','321123','232112','123211')[y][x]
        if tip:
            if face not in ('top','bottom') and w>1 and v==h-1 and u%2==phase%2:
                return (0,0,0,0)
            if v>=h-2:level='3'
        if face=='top':return mix(base,light,.47 if level=='3' else .24)
        if v==0 and not tip:return mix(base,shadow,.56)
        return {'1':mix(base,shadow,.48),'2':base,'3':mix(base,light,.6)}[level]
    return paint

class FirMesh(Mesh):
    def add(self,mat,x,y,z,w,h,d):
        if mat in ('pine','fir','leaf','lime'):
            mat=needles(mat,round(x+2*y+z)%6,min(w,d)==1 and h>=2)
        super().add(mat,x,y,z,w,h,d)

def ring(m,y,r,d,h,color,corner=2):
    # Stepped corners leave the arms and neckline free.
    m.add(color,-r+corner,y,-d,2*(r-corner),h,2*d)
    for side in (-1,1):
        x=-r if side<0 else r-corner
        m.add(color,x,y+.03,-d+corner,corner,h,2*(d-corner))

def tips(m,y,r,d,seed,front=True):
    rng=random.Random(seed)
    for side in (-1,1):
        if side>0 or front:
            for x in range(-r+2,r-2,2):
                h=rng.choice((2,3,4))
                m.add(rng.choice(('fir','leaf','lime')),x,y-h*.6,side*d-.51,2,h,1)
                if rng.randrange(2):m.add('fir',x+.25,y+.6,side*d-.48,1,2,1)
        for z in range(-d+2,d-2,2):
            h=rng.choice((2,3,4))
            m.add(rng.choice(('leaf','fir')),side*r-.51,y-h*.6,z,1,h,2)

def ribbon(m,y,r,d,mat):
    for side in (-1,1):
        z=side*(d+.43)-.5
        m.add(mat,-r+2,y,z,2*r-4,1,1)
        m.add(mat,side*(r+.43)-.5,y-.48,-d+2,1,1,2*d-4)
        for sx in (-1,1):
            for j in range(3):
                m.add(mat,sx*(r-2+j)-.49,y-.17*j,side*(d-j)-.5,1,1,1)
        for sx in (-1,1):
            m.add(mat,sx*(r-2.7)-.51,y-.43,z+.04,1,1,1)

def ball(m,color,x,y,z):
    m.add('silk',x-.49,y-1.7,z-.49,1,1,1)
    m.add(color,x-1,y-1,z-1,2,2,2)
    m.add('white',x+.22,y-.69,z-1.04,1,1,1)

def hood(m):
    m.part('hood')
    # Open face between the brow and the collar, with a deep green lining at the cheeks.
    m.add('pine',-5,-8,3.95,10,8,2)
    for x in (-5.55,4.55):m.add('fir',x,-7,-4.63,1,7,9)
    for j,(r,d) in enumerate(((5,5),(4,4),(3,3),(2,2))):
        y=-9.35-j*2.45
        ring(m,y,r,d,3,('leaf','fir','leaf','lime')[j],1)
        if j<3:tips(m,y+1.55,r,d,18+j,j>0)
    ribbon(m,-7.22,5,5,'silk')
    ribbon(m,-12.34,4,4,'red')
    ball(m,'pink',4,-10.2,-2.7)
    ball(m,'blue',-3,-12.5,-2.2)
    ball(m,'orange',1,-13.7,-3)
    ball(m,'ice',-3,-9,4.1)
    # Trailing sprigs break up the back of the hood and leave the eyes clear.
    for i,x in enumerate((-5,-3,-1,1,3)):
        m.add(('fir','leaf','fir')[i%3],x,-6.2+i%2,5.34,2,4,1)
        m.add('fir',x+.36,-3.35+i%2,5.39,1,3,1)
    for side in (-1,1):
        for i,z in enumerate((-3,-1,1,3)):
            m.add('leaf' if i%2 else 'fir',side*5.44-.5,-5.8+i%2,z,1,3+i%2,2)
    ball(m,'orange',-2,-3.1,6.48)
    m.add('silk',-.5,-18,0,1,3,1)
    m.add('white',-.5,-21.3,-1.07,1,1,1)
    m.add('white',-.5,-21.3,.07,1,1,1)
    for y,row in enumerate(('...#...','...#...','#######','.#####.','..###..','.##.##.','.#...#.')):
        for x,v in enumerate(row):
            if v=='#':m.add('star' if x>=3 or y<3 else 'silk',x-3.5,-23+y,-1,1,1,2)

def dress(m,seated):
    m.part('seated' if seated else 'dress')
    ring(m,-.28,5,4,4,'fir',1)
    tips(m,2,5,4,21)
    ribbon(m,.55,5,4,'red')
    ring(m,3,5,4,4,'pine',1)
    ring(m,5,6,5,5,'leaf')
    tips(m,8.8,6,5,19)
    ribbon(m,7.15,6,5,'silk')
    ring(m,9,7,6,4,'fir')
    ball(m,'pink',3.1,4,-4.64)
    ball(m,'blue',-3.9,8,-5.53)
    ball(m,'orange',-1.7,3,4.46)
    ball(m,'pink',3.25,8,5.5)
    if seated:
        tips(m,12,7,6,29)
        ribbon(m,11,7,6,'red')
        return
    m.part("skirt")
    ring(m,12,8,7,4,'leaf')
    tips(m,14,8,7,99)
    ring(m,15,9,8,4,'fir')
    tips(m,18.9,9,8,40)
    ribbon(m,16,9,8,'red')
    for col,x,y,z in [('orange',4.8,14,-7),('ice',-.5,17.9,-8.1),('pink',-7.9,16,-5.8),
                      ('blue',6,17,7.5),('orange',-4,13,7.3),('pink',-8.9,17,2.4),('blue',8,14,1)]:
        ball(m,col,x,y,z)

def sleeve(m,side):
    m.part('left' if side>0 else 'right')
    x=side*.77-2.5
    m.add('red',x,-2.35,-2.5,5,9,5)
    m.add('wine',x-.04,5.9,-2.54,5,1,5)
    m.add('white',x-.05,6.82,-2.55,5,2,5)
    m.add('fir',x-.08,-2.6,-2.58,5,2,5)
    for i in range(2):
        m.add('leaf',x+.13+i*2,-1.7,-2.65,2,2+i,1)

def icon(m,name,pieces):
    boxes=[]
    for part,dx,dy in pieces:
        for cube in m.parts[part]['cubes']:
            x,y,z,w,h,d=cube['box'];u,v=cube['uv']
            # Mirror the model into the inventory's upward, south-facing coordinate system.
            a=[x+dx,-y-h-dy,-z-d];b=[a[0]+w,a[1]+h,a[2]+d]
            rects={'south':(u+d,v+d,w,h),'east':(u+d+w,v+d,d,h),
                   'north':(u+d*2+w,v+d,w,h),'west':(u,v+d,d,h),
                   'up':(u+d,v,w,d),'down':(u+d+w,v,w,d)}
            faces={f:dict(texture='#cloth',uv=[16*t/m.atlas.size[i%2] for i,t in enumerate((a0,b0,a0+W,b0+H))]) for f,(a0,b0,W,H) in rects.items()}
            boxes.append({'from':a,'to':b,'faces':faces})
    from christmas_fireside import move
    low=[min(b['from'][i] for b in boxes) for i in range(3)]
    high=[max(b['to'][i] for b in boxes) for i in range(3)]
    k=15/max(b-a for a,b in zip(low,high))
    data=dict(parent='minecraft:block/block',textures=dict(cloth=N+'item/'+ID,particle='#cloth'),
              elements=list(move(boxes,*[8-k*(a+b)/2 for a,b in zip(low,high)],k)),
              display=dict(gui=dict(rotation=[14,-23,0],translation=[0,0,0],scale=[.92]*3)))
    save(A/'models/item'/(name+'.json'),data,True)
    save(A/'items'/(name+'.json'),dict(model=dict(type='minecraft:model',model=N+'item/'+name)))

def generate():
    m=FirMesh(PAINT,256)
    hood(m);dress(m,False);dress(m,True);sleeve(m,-1);sleeve(m,1)
    m.save(ID)
    height=1<<(m.y+m.row-1).bit_length()
    m.atlas=m.atlas.crop((0,0,m.atlas.width,height))
    m.atlas.save(A/'textures/item'/(ID+'.png'))
    names={'starlight_tree_hood':('Starlight Christmas Tree Hood',[' G ','LRL','L L']),
           'starlight_tree_dress':('Starlight Christmas Tree Dress',['L L','RGR','LLL'])}
    icon(m,'starlight_tree_hood',[('hood',0,0)])
    icon(m,'starlight_tree_dress',[('dress',0,0),('skirt',0,0),('left',5,2),('right',-5,2)])
    path=A/'lang/en_us.json'
    lang=json.loads(path.read_bytes())
    for name,(label,pattern) in names.items():
        lang['item.jugcraft.'+name]=label
        recipe=json.loads((D/'recipe/giant_santa_hat.json').read_bytes())
        recipe.update(pattern=pattern,key=dict(G='minecraft:gold_nugget',L='minecraft:spruce_leaves',R='minecraft:red_wool'),
                      category='equipment',result=dict(id=N+name,count=1))
        save(D/'recipe'/(name+'.json'),recipe)
        save(D/'advancement/recipes/tools'/(name+'.json'),dict(parent='minecraft:recipes/root',
             criteria=dict(fir=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items='minecraft:spruce_leaves')]))),
             rewards=dict(recipes=[N+name])))
    save(path,lang)

if __name__=='__main__':generate()
