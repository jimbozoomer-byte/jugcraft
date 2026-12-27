"""Native block model paint. Lay out each face at world pixel scale before cutting
a large piece into cells. Motifs have their own art direction and can span a seam.
"""
from math import sin, hypot
from random import Random
from PIL import Image, ImageDraw
from christmas_fireside import box

def ramp(s):
    return [tuple(bytes.fromhex(k)) for k in s.split()]

PAINT={
 'oak':('wood','472918 683c20 8b532b ad733d cb914e e5b775'),
 'honey':('wood','643821 854c23 a36931 c88b43 e6b45e f9d68a'),
 'cedar':('wood','382126 512e20 734529 955b31 b77b43 d79f63'),
 'walnut':('wood','21181d 352025 4c2d24 673e2c 865337 a5794f'),
 'log':('wood','291c21 412925 55352b 724c31 92623b b3844a'),
 'fir':('wood','233427 354c1b 50681c 698423 88a939 b5c755'),
 'moss':('cloth','253522 3e511b 536c1d 739331 90af41 b6c959'),
 'sage':('cloth','192e25 2e441f 465d24 5d7627 81963c 9fb458'),
 'linen':('cloth','806445 a1845a bfa679 ddcda3 f2e7c8 fff6d9'),
 'paper':('plain','93663e b28652 cba66c e6cb90 f5e4ad fff3cc'),
 'iron':('metal','14151f 20232d 302f39 444450 5b6067 878e92'),
 'steel':('metal','313343 515561 777c86 979da4 c2c4be e3e1da'),
 'brass':('metal','743817 994b12 c87a19 eca230 ffce50 fff29b'),
 'bronze':('metal','542c1c 773e15 9c531e c57f2e e2a034 f8cf64'),
 'rope':('rope','5e412a 865d39 a77749 c99b62 e8c283 f9dea6'),
 'reed':('weave','5a341e 764321 955923 b47532 d2954f edbe74'),
 'amber':('lit','ad5315 cf741c f1a731 ffce62 ffe791 fff8cf'),
 'lens':('glass','253451 2b5185 457bb2 65a9da a4dff1 efffff'),
 'bone':('plain','6b5343 957b60 b5997d d4bfa1 e9d9bd fff2d8'),
 'scarlet':('cloth','591827 851c27 b02a21 cf3b24 ed5e2c ff9748'),
}
def sprite(rows,palette):
    """A literal pixel drawing. Dots are holes."""
    assert len(set(map(len,rows)))==1,rows
    out=Image.new('RGBA',(len(rows[0]),len(rows)))
    out.putdata([palette[int(c,16)] if c!='.' else (0,0,0,0) for row in rows for c in row])
    return out

def swatch(style,p,w,h,seed):
    """Short ramps keep cloth folds broad and metal highlights narrow."""
    rng=Random(f'{style}/{w}/{h}/{seed}')
    im=Image.new('RGB',(w,h))
    d=ImageDraw.Draw(im)
    def tone(i):return p[max(0,min(5,i))]
    patches=[[rng.choice((-1,0,0,0,0,1)) for _ in range(2+w//3)] for _ in range(2+h//2)]
    if style=='wood':
        # Each face belongs to a single plank. Grain bends around a pin knot.
        knot=w>=8 and h>=3 and seed%3!=1
        cx,cy=rng.randint(2,max(2,w-3)),rng.randint(1,max(1,h-2))
        grain=[[rng.choice((2,2,3,3,3,4)) for _ in range(w//6+3)] for _ in range(h+3)]
    for y in range(h):
        for x in range(w):
            n=patches[y//2][(x+y//2)%w//3]
            edge=(x==0)+(y==0)-(x==w-1)-(y==h-1)
            i=3+n+edge
            if style=='wood':
                wave=round(.46*sin(x*.43+seed)+.22*sin(y*.8+x*.18))
                if knot and abs(x-cx)<=2:wave+=int(y>cy)-int(y<cy)
                i=grain[y+1+wave][(x+(y*3)%6)//6]+edge
                if knot and abs(x-cx)<=2:
                    if y==cy:i=(0,1,2)[abs(x-cx)]
                    if y==cy+1 and abs(x-cx)<2:i=4
                if y==0 and x%9 in (1,2):i+=1
            elif style=='cloth':
                if w>=6 and h>=4:
                    # Stretched centre, pinched ends and a shaded seam.
                    i=3+n+(y==0)-(y==h-1)
                    a=min(x,w-1-x)
                    if a==0:i-=1
                    if a==1:i+=1
                    if a<3 and (y==a+1 or y==h-2-a):i-=1
                    if y==1 and a>=2:i+=1
            elif style=='metal':
                i=(4,3,2,2,3,4,3,1)[8*y//h]+(x==0)-(x==w-1)
                if (x+y//2+seed)%12==2:i+=1
            elif style=='rope':i=(2,4,3,1)[(x+y)%4]+(x==0)
            elif style=='weave':
                i=(2,4,3,1)[(x+y%2*2)%4]+(y==0)-(y==h-1)
            elif style=='lit':
                i=5-round(2.8*max(abs((x+.5)*2/w-1),abs((y+.5)*2/h-1)))+(n if w>4 else 0)
            elif style=='glass':
                i=3+(y*2>=h)-(x==0 or y==h-1)
                if x+y==w//2:i=5
                if x+y==w//2+1:i=4
                if x+y>=w+h-3:i=2
            im.putpixel((x,y),tone(i))
    return im

class Paint:
    """Small paged atlases with replicated edges. Explicit face motifs are never stretched across unrelated faces."""
    size=256
    def __init__(self,styles=None,motifs=None,prefix='paint'):
        self.styles={**PAINT,**(styles or {})}
        self.motifs=motifs or {}
        self.prefix=prefix
        self.cache={}
        self.pages=[]
        self.rows=[]
        self.elements=[]

    def uv(self,m,w,h,seed,vertical):
        w,h=max(2,round(w)),max(2,round(h))
        key=(m,) if m in self.motifs else (m,w,h,seed,vertical)
        if key in self.cache:return self.cache[key]
        if m in self.motifs:tile=self.motifs[m].copy()
        else:
            style,colors=self.styles[m]
            tile=swatch(style,ramp(colors),h if vertical else w,w if vertical else h,seed)
            if vertical:tile=tile.transpose(Image.Transpose.ROTATE_270)
        w,h=tile.size
        pad=2
        W,H=w+pad*2,h+pad*2
        assert max(W,H)<=self.size
        row=min((r for r in self.rows if r[2]>=H and r[3]+W<=self.size),key=lambda r:r[2],default=None)
        if row is None:
            if not self.rows or self.rows[-1][1]+self.rows[-1][2]+H>self.size:
                self.pages.append(Image.new('RGBA',(self.size,self.size)))
                y=0
            else:y=self.rows[-1][1]+self.rows[-1][2]
            row=[len(self.pages)-1,y,H,0]
            self.rows.append(row)
        page,y,_,x=row
        row[3]+=W
        sheet=self.pages[page]
        for dx,dx1,s,s1 in [(0,pad,0,1),(pad,pad+w,0,w),(pad+w,W,w-1,w)]:
            for dy,dy1,t,t1 in [(0,pad,0,1),(pad,pad+h,0,h),(pad+h,H,h-1,h)]:
                patch=tile.crop((s,t,s1,t1)).resize((dx1-dx,dy1-dy),Image.Resampling.NEAREST)
                sheet.paste(patch,(x+dx,y+dy))
        self.cache[key]=(f'{self.prefix}_{page}',[(u+pad)*16/self.size for u in (x,y,x+w,y+h)])
        return self.cache[key]

    def add(self,x,y,z,w,h,d,m,turn=None,*,faces=None,glow=0,grain=None,seed=None,only=None):
        e=box(x,y,z,x+w,y+h,z+d,m,turn=turn,glow=glow)
        if seed is None:seed=round(x*3+y*7+z*5)%6
        if grain is None:grain='xyz'[max(range(3),key=lambda i:(w,h,d)[i])]
        for f in list(e['faces']):
            if only and f not in only:
                del e['faces'][f]
                continue
            u,v=('z','y') if f in ('east','west') else ('x','z') if f in ('up','down') else ('x','y')
            lengths=dict(x=w,y=h,z=d)
            name,uv=self.uv((faces or {}).get(f,m),lengths[u],lengths[v],seed,grain==v)
            e['faces'][f]=dict(texture='#'+name,uv=uv)
        self.elements.append(e)
        return e

    def save(self,folder):
        folder.mkdir(parents=True,exist_ok=True)
        for i,im in enumerate(self.pages):im.save(folder/f'{self.prefix}_{i}.png')

def partition(elements,nx,ny,nz):
    # Angled boards can extend past the footprint before rotation. Keep them whole
    # in the nearest cell, including their pivot. Split flat panels with continuous UVs.
    from christmas_fireside import cells,move
    def fits(e):
        return all(0<=a<b<=16*n for a,b,n in zip(e['from'],e['to'],(nx,ny,nz)))
    result=cells([e for e in elements if fits(e)],nx,ny,nz)
    for e in elements:
        if fits(e):continue
        x,y,z=[max(0,min(n-1,int((a+b)//32))) for a,b,n in zip(e['from'],e['to'],(nx,ny,nz))]
        piece=next(move([e],-16*x,-16*y,-16*z))
        assert min(piece['from'])>=-16 and max(piece['to'])<=32,piece
        result[nx-1-x+nx*(y+ny*z)].append(piece)
    return result
