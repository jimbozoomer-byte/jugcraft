"""Painted field notes, trail cloth and joinery for the explorer camp."""
from PIL import Image,ImageDraw
from math import hypot,sin,cos,pi
from furniture_paint import ramp,sprite,swatch,PAINT

def art():
    out={}
    def put(name,rows,colors):
        out[name]=sprite(rows.split(),ramp(colors))
    foliage='25402b 395522 587627 7e9d31 a0bd44 ccd95b'
    put('ivy',"""
      ..32..1... .431.332.. 342123421. .210.210.. ...2.1.43. .34221.321
      342113221. .21.112... ....21.32. ...432321. ..3421.1.. ...21.2...
      .....342.. ....34321. .....221.. ......1...
    """,foliage)
    out['ivy_r']=out['ivy'].transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    put('spray',"""
      ....43...2.. ..3.32..342. .432122.321. .321243221..
      ..124532234. .342321.3432 3421.1...21. .21.........
    """,foliage)
    put('tassels',"""3333333333333333 2442424424244242 23.2.234.2.23.23 .2....2....2...2""",PAINT['linen'][1])
    put('pillow',"""
      12333333333321 24455545555542 34244444444343 34434444443443
      34444444444443 24343333334342 13233333333231 01222222222210
    """,PAINT['linen'][1])
    put('throw',"""
      1111111111111111 3545555555555543 4666666666666664 4333333333333334
      4344344643443443 4346346663436343 4366634643466634 4346346663436343
      4344344643443443 4333333333333334 4666666666666664 3455555555555543
    """,PAINT['moss'][1]+' fcf1c5')
    put('pad',"""
      11111111111111 15555555555551 15222222222251 15243333334251
      15234444443251 15234333443251 15234333343251 15234444443251
      15243333334251 15222222222251 15555555555551 11111111111111
    """,'243c22 405b1b 54681d 71892c 94a535 c7b647')
    put('sling',"""
      2333333432 3444354443 3434454433 3434454433 3444454433
      3444454433 3434454443 3434454343 3445554443 2333433332
    """,PAINT['linen'][1])
    put('socket',"""
      3444445 4223443 1002233 1001342 2102432 4323431
    """,'2d2320 524135 8a7356 b79c79 d6c3a1 f6e9cb')
    out['socket_r']=out['socket'].transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    put('snout',"""344443 444344 343343 242242 201102 200002 120021 233332""",
        '2e2627 564536 998268 d3bfa0 f4e0be')
    put('horn',"""13323133 34434244 23423133 12312022""",PAINT['cedar'][1])
    put('slide',"""00000000 05555550 05334550 05323450 05222250 05111150 00000000""",
        'e8cf9c 5d9337 386438 5286be 8cc9eb fff4cd')
    put('ticket',"""44444444 42242334 43342334 44444444""",'512132 722334 852340 cd5683 ff99a7')
    put('note',"""55555555 54233345 55444455 53233245 55555555 53344555 55555555""",PAINT['paper'][1])
    put('seal',"""66666666 65545556 65464556 65323456 63232346 61111116 64444446 66666666""",
        '26283f a94927 547546 37513b f8e4ae 5290b3 eece7e')
    put('compass',"""0011100 0144410 1444241 1442441 1434441 0144410 0011100""",
        '202131 b97933 dc302b 305482 f4e6b9')
    put('bread',"""12343234321 24534534542 34434434443 34344344343 23333333332 12222222221""",PAINT['honey'][1])
    put('gingham',"""332331 332331 221220 332331 332331 110110""",'9e3032 d66043 ee9a73 ffe1a5')
    put('glint',"""11333333 15433333 14333333 13333333 13333333 13333343 13333453 11111111""",PAINT['lens'][1])
    # Transparent blue glass with separate rim, two broad reflections and a clear window.
    glass=Image.new('RGBA',(7,10),(93,173,224,66))
    dr=ImageDraw.Draw(glass)
    dr.rectangle((0,0,6,9),outline=(108,183,231,136))
    dr.line((1,1,1,4),fill=(218,248,255,190))
    dr.point((2,1),fill='white');dr.line((5,7,5,8),fill=(210,237,255,165))
    out['window']=glass
    for key,w,h in [('coast',30,30),('survey',32,18),('forest',16,16)]:
        im=Image.new('RGB',(w,h),'#437b99');dr=ImageDraw.Draw(im)
        for x in range(1,w-1):
            shore=round(h*(.45+.18*sin(6*x/w)+.09*cos(13*x/w))+.47*sin(2*x))
            for y in range(1,h-1):
                delta=y-shore
                if delta<0:
                    color=['#4a782e','#608438','#578339'][(x//4+y//3)%3]
                    if delta==-1:color='#bec780'
                else:color='#f2dd97' if delta==0 else '#85c8df' if delta<=2 else '#509ac6' if delta<=4 else '#447fb0'
                if delta>1 and (x+3*y)%17 in (0,1):color='#acdbea'
                im.putpixel((x,y),bytes_color(color))
            if x%5==3 and shore>5:
                y=2+(x*2)%(shore-4)
                dr.polygon([(x,y-1),(x-1,y+2),(x+1,y+2)],fill='#234d39')
                dr.point((x,y),fill='#8db045')
        for i in range(1,w-3,2):
            y=round(h*(.85-.65*i/w+.07*sin(9*i/w)))
            dr.point((i,y),fill='#382735')
        x=w-5;y=round(.28*h)
        for dx in (-1,0,1):
            for sign in (-1,1):dr.point((x+dx,y+dx*sign),fill='#ff4833')
        dr.rectangle((0,0,w-1,h-1),outline='#f6e5b7')
        if h>20:
            dr.line((w-3,h-4,w-9,h-4),fill='#faf4d0')
            for u in range(w-3,w-10,-3):dr.point((u,h-5),fill='#faf4d0')
        out[key]=im
    clock=Image.new('RGB',(16,16),'#f8e7be')
    dr=ImageDraw.Draw(clock);dr.rectangle((0,0,15,15),outline='#ac8551')
    for i in range(12):
        for r in ([6,5] if i%3==0 else [6]):
            dr.point((round(7.5+sin(i*pi/6)*r),round(7.5+cos(i*pi/6)*r)),fill='#494052')
    dr.polygon([(4,4),(8,6),(11,4),(9,8),(11,11),(8,9),(4,11),(6,8)],fill='#ebaf39')
    dr.rectangle((7,7,8,8),fill='#9e591f')
    out['dial']=clock
    for name,w,h in [('endcut',14,6),('sawn',16,16)]:
        im=Image.new('RGB',(w,h));p=ramp(PAINT['oak'][1])
        for y in range(h):
            for x in range(w):
                dist=max(abs(x-w*.44),abs(y-h*.58)*w/h)+.3*sin(x+y*.2)
                i=1 if min(x,y,w-1-x,h-1-y)==0 else (2,4,3)[round(dist)%3]
                im.putpixel((x,y),p[i])
        out[name]=im
    return out

def bytes_color(c):return tuple(bytes.fromhex(c[1:]))
