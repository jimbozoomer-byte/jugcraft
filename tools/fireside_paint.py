"""Face-sized pixel art for the Christmas hearth. One painted texel per model unit
where possible. The thin rails get at least two tones to retain a lit and shaded edge.
Paint before splitting multiblocks so a knot, cushion or mortar joint crosses cells intact.
"""
from PIL import Image, ImageDraw
from random import Random
from math import sin, hypot

RAMPS={
 'oak':'543019 73411e 965924 b77938 d79850 e8b168',
 'warm':'63361a 824b20 a46a2c c68440 e09d52 f4bc74',
 'walnut':'351c17 502b1a 703e23 8d552a a46a38 c28a4e',
 'bark':'271b1c 40271b 53341f 674329 875632 a9743c',
 'stone':'535c67 757f88 929ea8 aebac2 c6cfd1 e1e6e4',
 'ash':'444957 697380 89939e a2aab3 b8c3cb d1d9de',
 'light':'586270 828e98 a2aeb6 bac4ca d1d8db e0e6e6',
 'soot':'21181c 392126 502c24 6d3826 844528 ab6336',
 'cinder':'632813 8d3e14 b85613 df7918 ef9226 f8b636',
 'coals':'842b15 b53b0e e4600c ff9420 ffd242 fff29c',
 'red':'831817 a32314 c93317 e64a24 ff6532 ff9354',
 'wine':'621918 93241d b43023 d0391f e44a21 ff7535',
 'steel':'312f36 464648 68686c 878786 a9a79d d1c8ac',
 'iron':'231f25 333037 454148 5d5957 78736a 99938a',
 'brass':'653517 925223 b87524 e49e36 ffc65c ffe399',
 'glass':'cc5313 f18115 ffb22c ffda55 ffed8c fff9bc',
 'leaf':'1b3421 2a491e 456223 64832d 87a63c acc554',
 'berry':'561618 841b16 a62413 ce3017 ef4924 ff7744',
 'cream':'946c56 b28c69 d1b698 e9d6b9 f4e8d0 fff5da',
 'mug':'332126 493032 604341 805e56 997569 c19780',
 'green':'273c20 3d591e 588027 719432 94ae45 bcc963',
}
def rgb(s):return tuple(bytes.fromhex(s))
def ramp(k):return [rgb(i) for i in RAMPS[k].split()]

def shaped(name,w,h,variant):
    rng=Random(f'{name}/{w}/{h}/{variant}')
    kind={'pillow':'red','pad':'red','sash':'red','pane':'glass','log':'warm'}.get(name,name)
    p=ramp(kind)
    im=Image.new('RGB',(w,h))
    # Low-frequency clusters. Long streaks follow each individual board.
    if kind in ('oak','warm','walnut','bark'):
        tone=[rng.choice((2,3,3,3,4)) for _ in range(h)]
        for y in range(h):
            x=0
            while x<w:
                n=rng.randint(2,5)
                value=round((tone[y]+3)/2)+rng.choice((-1,0,0,1))
                for i in range(x,min(w,x+n)):
                    v=value
                    if y==0:v+=1
                    if y==h-1:v-=1
                    if i==w-1:v-=1
                    if y==0 and i%7<2:v-=1
                    if i==0 and y>0:v-=rng.choice((0,1))
                    im.putpixel((i,y),p[max(0,min(5,v))])
                x+=n
        if w>=9 and h>=4 and variant%3==0:
            x=rng.randrange(2,w-3);y=rng.randrange(1,h-1)
            for dx,dy,k in [(-2,0,2),(-1,0,1),(0,0,0),(1,0,1),(2,0,2),(0,1,4),(1,1,4)]:
                im.putpixel((x+dx,y+dy),p[k])
        return im
    patches=[[rng.choice((-1,0,0,0,1)) for _ in range(w//3+2)] for _ in range(h//2+2)]
    for y in range(h):
        for x in range(w):
            n=patches[y//2][(x+(y//2)%2)//3]
            if kind in ('stone','light','ash','soot','coals'):
                v=3+n
                if rng.random()<.11:v-=1
                if y==0 or x==0:v=4+(n>0)
                if y==h-1 or x==w-1:v=2+(n>0)
                if (x in (0,w-1) and y in (0,h-1)):v=1
                if kind=='coals':v+=int(1.7-abs(x-w/2)*3/w)
            elif name=='pane':
                v=4-2*int(y==0)-int(x in (0,w-1))-int(y==h-1)
                if x+y==w-1:v+=1
            elif kind in ('iron','brass','steel','mug'):
                v=(4,3,2,3,4,3,2,1)[min(7,8*y//h)]+(n if w>4 else 0)
                if x==w-1:v-=1
                if x==0:v+=1
            else:
                v=3+n
                if x==0 or y==0:v+=1
                if x==w-1 or y==h-1:v-=1
            im.putpixel((x,y),p[max(0,min(5,v))])
    return im

# Painted front faces. The dark crease and light stitching give the pillow a pinch.
def sprite(rows,colors):
    im=Image.new('RGBA',(len(rows[0]),len(rows)))
    for y,row in enumerate(rows):
        assert len(row)==im.width,row
        for x,ch in enumerate(row):
            if ch!='.':im.putpixel((x,y),colors[int(ch,16)])
    return im
def motif(name):
    if name=='ribbon':
        return sprite(['33343433343334','22233332333332','11112222111121'],ramp('red'))
    if name=='pillow':
        return sprite(['23444433344332','34443333333343','34333233223333','33222154122233','23334555133232','23333322333322','12223333322221','01122222221110'],[rgb(k) for k in '8c1f13 b22d15 d33817 f04c20 ff7031 ffb07a'.split()])
    if name.startswith('slat'):
        # Five boards, each with its own highlight, checks and grain. The knots are
        # staggered so the top of the chair stays legible above the bolster.
        i=int(name[-1])
        rows=[
          ['344','233','233','324','324','323','223','233','332','332','233','234','234','233'],
          ['454','434','434','343','343','443','433','432','332','332','343','343','343','333'],
          ['334','233','232','322','322','323','333','333','332','332','321','322','332','332'],
          ['445','334','334','433','432','432','442','433','334','334','334','333','433','432'],
          ['443','332','323','323','213','223','233','233','233','232','332','332','322','322']]
        return sprite(rows[i],[rgb(k) for k in '432417 603019 824522 b27336 e09d51 f3bd70'.split()])
    if name=='pad':
        return sprite(['112222222211','234444344432','244433333432','243333333332','233322223332','233221122332','233214412332','233322223332','243333333332','233443344332','122333333221','011222222110'],ramp('red'))
    if name=='berries':
        return sprite(['..43...','..32.4.','43..332','32.1021','.243...','.321...','..1....'],ramp('berry'))
    if name.startswith('bough'):
        rows=['...........4..','........3.4...','.....4..344.3.','..3..34.33.34.','..32.3322233.4','...2221232333.','.321211222.32.','32201111223...','.111.1222.23..','01.2..12......']
        im=sprite(rows,ramp('leaf'))
        if name.endswith('r'):im=im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        return im
    if name in ('throw','fall'):
        im=Image.new('RGB',(16,12 if name=='throw' else 5))
        # The same warp crosses the seat and continues over each hanging end.
        colors=[ramp(n) for n in ('red','leaf','cream','wine')]
        for y in range(im.height):
            for x in range(16):
                col=(x if name=='throw' else (0 if x<1 else 1))
                row=y if name=='throw' else 11-int(x*12/16)
                k=2 if col in (4,11) or row in (3,9) else 1 if col in (5,10) or row in (4,8) else 0
                if name=='fall' and y==4:k=2
                v=3+((x//2+y//2)%3==0)-int(row in (5,8))-int(name=='fall' and y in (1,3))
                if k==2:v=4+int((x+y//2)%4!=0)
                if k==1:v=min(3,v)
                if k==0 and (x//2+y//3)%4==1:v-=1
                if name=='throw' and y==0:v-=1
                im.putpixel((x,y),colors[k][v])
        return im
    raise KeyError(name)

class Swatches:
    size=512
    def __init__(self):
        self.image=Image.new('RGBA',(self.size,self.size))
        self.cache={}
        self.x=self.y=self.row=0
    def get(self,name,w,h,variant=0,vertical=False):
        special=name.startswith('slat') or name in ('ribbon','pillow','pad','throw','fall','berries','bough','boughr')
        w,h=max(2,round(w)),max(2,round(h))
        key=(name,) if special else (name,w,h,variant,vertical)
        if key not in self.cache:
            if special:tile=motif(name)
            elif vertical:tile=shaped(name,h,w,variant).transpose(Image.Transpose.ROTATE_270)
            else:tile=shaped(name,w,h,variant)
            w,h=tile.size
            if self.x+w+2>self.size:self.x=0;self.y+=self.row;self.row=0
            x,y=self.x+1,self.y+1
            assert y+h<self.size,'Fireside texture overflow'
            # Duplicate the outside pixel into the gutter to keep atlas filtering clean.
            self.image.paste(tile,(x,y))
            for dx in range(-1,w+1):
                for dy in (-1,h):
                    self.image.putpixel((x+dx,y+dy),self.image.getpixel((x+min(w-1,max(0,dx)),y+max(0,dy-1))))
            for dy in range(h):
                for dx in (-1,w):
                    self.image.putpixel((x+dx,y+dy),self.image.getpixel((x+max(0,dx-1),y+dy)))
            self.cache[key]=[i*16/self.size for i in (x,y,x+w,y+h)]
            self.x+=w+2;self.row=max(self.row,h+2)
        return self.cache[key]
