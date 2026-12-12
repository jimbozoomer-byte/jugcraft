"""Hand-drawn prints, woven checks, cane, grilles, rosewood and milk glass."""
from PIL import Image,ImageDraw
from furniture_paint import sprite,ramp
from nightbloom_paint import art as music
from walnut_paint import art as library

styles={
 'rosewood':('wood','27191c 3e231e 583226 794432 995e40 bb865d'),
 'molding':('wood','301d1e 502d24 683927 904f32 af6b43 d29967'),
 'stain':('wood','20151a 2b1b1c 3a2322 4d3026 643d2c 865737'),
 'cream':('cloth','726454 97836c b19c7c cab996 e3d3b0 f8ebcd'),
 'milk':('lit','aa6f4d c99374 e6b394 f4d4b0 ffeada fff6e8'),
 'nickel':('metal','373743 434e5a 606a76 8995a1 bbc6ce e4edeb'),
 'casing':('plain','111421 1c1b26 2a2b3d 41435b 626882 838699'),
 'pot':('plain','372525 523638 744b47 935e52 ad8272 c4a18c'),
 'frond':('plain','1a2819 2f4421 415921 60782b 829638 a5b852')
}
def art():
    out={k:v for k,v in music().items() if k.startswith('score')}
    out.update({k:v for k,v in library().items() if k.startswith(('cover','spine','dial'))})
    def icon(k,s,c):out[k]=sprite(s.split(),ramp(c))
    # Sample every face from a common eight-pixel repeat, including the cut
    # seat widths. Folds shift the value without changing the check's phase.
    warp=[-19,4,12,6,-9,23,20,8]
    for name,w,h in [('back',16,10),('skirt',16,5),('arm',3,5),('rail',12,5),('welt',16,2),('cap',3,12)]:
        out[name]=plaid(warp,name,w,h,0)
    for lo in (0,3):
        for hi in (13,16):
            out[f'seat{lo}_{hi}']=plaid(warp,'seat',hi-lo,12,lo)
    icon('grille','''
    333333333333 301010101013 310101010103 301010101013 310101010103
    301010101013 310101010103 301010101013 310101010103 333333333333
    ''',styles['casing'][1])
    icon('radio','''
    5555555555555555 4000000000000003 4010101010333333 4101010100532533
    4010101010333333 4101010100000003 4010101010320323 4101010100230233
    4000000000000003 3333333333333333
    ''',styles['nickel'][1])
    icon('speaker','''
    111111111111 133333333331 132222222231 132200002231
    132011110231 132012210231 132012210231 132011110231
    132200002231 132222222231 133333333331 111111111111
    ''',styles['casing'][1])
    icon('off','''
    011111111110 122211111111 121111111111 111111111111
    111111111111 111111111111 111111111111 011111111110
    ''','0e0f17 181823 232533')
    icon('broadcast','''
    011111111110 133222222221 122222226621 122224226621 122244422221
    125447442251 154777774551 155553355551 188833338881 088888888880
    ''','1d263d 34465d 7898b8 e3c391 d5ddd9 24554a ffca6c 465569 367d7a')
    icon('orchid','''
    000000000000 011111111110 012211111610 012321115610 011232156510
    011123151110 016612423210 015561232310 011156343210 011116232110
    012321151110 013432156610 012321156510 011111111110 000000000000
    ''','bfa98e f7ead6 d786a8 edb5d7 923d69 497357 8eab61')
    icon('hills','''
    00000000000000000000 01111111111111111110 01222222333222222210
    01222333333333322210 01223333333333333210 01444333334443333410
    01454433444544444410 01555444455554455510 01555555555555555510
    01111111111111111110 00000000000000000000
    ''','b69b81 f7ead6 c4c7b2 eae0c8 77856f 444f46')
    icon('palm','''
    ....4........ ...543....... ..44343...... ..534232.....
    .4421323..... .34113332.... .421.232..... 32.1.1223....
    3..1..122.... ...1..12..... ...1...2..... ...0.........
    ''',styles['frond'][1])
    # Transparent openings and diagonal specular streaks keep a rug visible.
    glass=Image.new('RGBA',(16,16))
    p=ImageDraw.Draw(glass)
    p.rectangle((0,0,15,15),outline='#879198')
    for x,y in ((1,1),(2,1),(1,2),(2,5),(3,4),(4,3),(10,14),(11,13),(12,12),(13,11),(14,10),(13,14),(14,13)):
        p.point((x,y),'#d8d9da')
    out['glass_inlay']=glass
    for lit in (0,1):
        im=Image.new('RGB',(12,8))
        p=ImageDraw.Draw(im);pal=ramp(styles['milk' if lit else 'cream'][1])
        for x in range(12):
            for y in range(8):
                k=(3 if x%3==0 else 5)-(1 if y in (0,7) else 0)
                if y in (1,6) and x%4==2:k=2
                p.point((x,y),pal[k])
        out['pleats'+str(lit)]=im
    for mask in range(16):
        im=Image.new('RGBA',(16,16));p=ImageDraw.Draw(im)
        for x in range(16):
            for y in range(16):
                borders=[v for i,v in enumerate((y,15-x,15-y,x)) if mask&(1<<i)]
                dist=min(borders or [10])
                c=['#bdac86','#554332','#b9a16b','#394b27','#827e45'][dist] if dist<5 else (
                    '#465c31' if (x+y)%4==0 else '#324829' if (x-y)%4 else '#223c29')
                if dist or (x+y)%2:p.point((x,y),c)
        out['rug'+str(mask)]=im
    face=out['dial'].copy()
    face.putdata([((230,233,235,255) if r>190 else (40,43,56,255)) for r,g,b,a in face.getdata()])
    out['clockface']=face
    icon('fringe',"""
    344443........... 23454433......... 2324354423.......
    ..22323434432.... .2322232343432... .22.222.2232323..
    .2..22..223.2323. ....2...22..22.22 ....2...2...22..2
    ........2....2... .............2...
    """,styles['frond'][1])
    out['fringe']=out['fringe'].transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    out['fringe_back']=out['fringe'].transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    fabric=Image.new('RGBA',(16,30))
    for y in range(30):
        width=round(6+10*(1-min(y,20)/20)**.77+max(y-20,0)*.14)
        for x in range(width):
            k=[2,4,5,3,2,3,5,4,3,2,4,5,4,3,2,4][int(x*16/width)]
            fabric.putpixel((x,y),ramp(styles['cream'][1])[max(0,k-int(y in (0,19,29))-int(y==20))])
    out['drape0']=fabric
    out['drape1']=fabric.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    return out

def plaid(warp,kind,w,h,lo):
    im=Image.new('RGB',(w,h))
    for x in range(w):
        for y in range(h):
            v=warp[(lo+x)%8]+warp[y%8]+(3 if (x+y)%2 else -3)
            if kind=='skirt':
                v+=(-22,7,0,0,0,0,8,-8)[x%8]-16*(y==0)-12*(y==h-1)
            elif kind=='welt':v-=30 if y else 12
            elif kind=='back':v+=(14,9,3,0,0,0,0,-5,-15,-24)[y]
            else:
                v+=13 if y==0 else -21 if y==h-1 else 0
                if kind=='seat' and (x in (0,w-1)) and w<16:v-=9
            im.putpixel((x,y),tuple(a+v for a in (151,137,108)))
    return im
