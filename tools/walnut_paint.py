"""Painted details for the walnut reading room. Keep the inlay, printed
lettering, tooling, piping and embroidery on the surface of the furniture."""
from furniture_paint import sprite,ramp,swatch
from PIL import Image,ImageDraw

styles={
 'burr':('wood','311e1b 4c2b1a 683c21 8b542f ab7242 d49b5c'),
 'chestnut':('wood','482715 633918 865124 a36a34 c48947 e4b678'),
 'shadow':('wood','21151b 37201b 472821 5c3424 71452b 925e39'),
 'azure':('cloth','18273f 223c60 315982 497db0 6da1ca a2c9dc'),
 'silk':('cloth','253851 32547f 4575a2 6897be 91bccf b7d2df'),
 'light':('lit','a87741 c69357 dfb878 ffde9c fff0cc fff8e4'),
 'shade':('cloth','77513b 967357 b79a76 cdb892 e3cfaa f3e3c8'),
 'vellum':('plain','855c3a a27548 c3975f dcb377 f2d49e fff0c9'),
 'ink':('glass','0f1220 18172b 222039 333452 505277 747597'),
 'jade':('plain','11333b 165550 1e7774 34aaa2 6dd1b9 b5f3d1')
}
leather=['ad2440','3062a2','167566','7e3580','d57e23','572d85','a74f24','3593bb']
def tint(hex_,f):
    return tuple(min(255,round(c*f)) for c in bytes.fromhex(hex_))

def art():
    out={}
    def icon(name,rows,colors):
        out[name]=sprite(rows.split(),ramp(colors))
    wood=ramp(styles['burr'][1])
    panel=swatch('wood',wood,16,16,2)
    p=ImageDraw.Draw(panel)
    for i,j in ((1,4),(2,1),(3,2),(4,3)):
        p.rectangle((i,i,15-i,15-i),outline=wood[j])
    p.line((3,12,12,12),wood[4]);p.line((2,2,13,2),wood[0])
    out['panel']=panel
    # Light along the top welt. Pinches around each covered button.
    icon('tufts','''
    3445555445544443 4554444454444454 3444333433344443 3433333333333343
    3332233333223333 3320133332013332 3331433333143332 3334333433433332
    3433333333333342 3433322333332232 3333201333320132 3333314333331432
    3333343333333432 2323333333333322 2223222222232221 1111111111111110
    ''',styles['azure'][1])
    icon('cushion','''
    123333333332 345555444443 344333333343 343333333333
    343323332333 333313332332 333343334332 343333333332
    333333333322 344333333432 233444444321 122222222211
    ''',styles['azure'][1])
    icon('dial','''
    012222222210 134445544431 243335533342 243555555342
    243555555342 255555555552 255555555552 243555555342
    243555555342 243335533342 134445544431 012222222210
    ''','3f251c 8d521c d49644 f3d39a 372326 fff2ce')
    # Wide cardinal hour marks and small dark ticks.
    p=ImageDraw.Draw(out['dial'])
    p.rectangle((1,1,10,10),'#fff0c9')
    for x,y in ((3,2),(8,2),(2,3),(9,3),(2,8),(9,8),(3,9),(8,9)):
        p.point((x,y),'#63402c')
    for xy in ((5,1,6,2),(5,9,6,10),(1,5,2,6),(9,5,10,6)):p.rectangle(xy,'#392322')
    icon('feather','''
    ..........43.. ........45543. .......45553.. ......445522..
    ......4553.... .....455322... ....41542..... ....45432.....
    ...35322...... ...33......... ..2........... .1............
    0.............
    ''',styles['vellum'][1])
    icon('fern','''
    ...4........... ...53.......54. ...443.....54.. 5...332...43...
    54...31..43..54 .442..1..2..44. ..332.1.2.233.. ....211.1.1....
    .443..1211..54. ..232.121.243.. ....111111..... ......11.......
    .......1....... .......0.......
    ''',styles['jade'][1])
    icon('scroll','''
    ..........10...... .321.....3430..21. 43.10..243.2023.10
    2.010..30..103.010 01....20..10.01.0. .011110..1........
    ...10...10........ 433333333333333331 010100000000000000
    .010.............. .00...............
    ''','19191e 303344 53616d 70868a 9aaba7')
    icon('quarto','''
    0000000000000000 0555555005555550 1544444554444441 1542224554222241
    1544444554444441 1542224554222241 1544444554444441 1542244554422241
    1544444554444441 1555555445555551 1111111221111111
    ''',styles['vellum'][1])
    letters=['111101110101111','111101101101111','111101101101111','101101110101101','111100111001111']
    label=swatch('wood',wood,24,8,4)
    p=ImageDraw.Draw(label)
    for i,ch in enumerate(letters):
        for j,v in enumerate(ch):
            if v=='1':p.point((3+4*i+j%3,1+j//3),'#fff3ce')
    out['letters']=label
    for on,key in enumerate(('shade','light')):
        shade=swatch(styles[key][0],ramp(styles[key][1]),10,10,3)
        p=ImageDraw.Draw(shade);p.rectangle((0,0,9,9),outline=wood[2])
        p.line((4,0,4,9),wood[3]);p.line((0,4,9,4),wood[3])
        out['grid'+str(on)]=shade
    sea='214976 387cb5 64b6d4 92d1d5 355636 638e3c a3be45 ebde9c'
    world=['223333322222','225666221552','256666125662','215554112562','112541112251','111211221111','111156122111','121566522112','111155412211','011141111110','001111111100','000033330000']
    for i in range(4):
        out['world'+str(i)]=sprite([row[i*3:]+row[:i*3] for row in world],ramp(sea))
    for i,color in enumerate(leather):
        # Clothbound books with gold bands, title slips and individual cover art.
        for j,key in enumerate(('spine','cover')):
            w=4 if not j else 9
            im=Image.new('RGB',(w,12),tint(color,.92));p=ImageDraw.Draw(im)
            p.line((0,0,0,11),tint(color,1.35));p.line((w-1,0,w-1,11),tint(color,.58))
            p.line((0,0,w-1,0),tint(color,1.4))
            gold=['#ffc53f','#efd592','#eba92d'][i%3]
            for y in (1,9,10):p.line((0,y,w-1,y),gold)
            if j:
                p.rectangle((2,3,6,7),outline=gold)
                p.point((4,4+i%3),'#ffffdb')
                p.line((2,8,5,8),'#fbeac1')
            else:
                p.line((1,4,2,4),gold)
                if i%2:p.point((2,6),'#ffffdf')
                if i%3==0:p.line((1,5,2,5),'#ffdf82')
            out[key+str(i)]=im
    # The board is inlaid. Pieces have actual height and contrasting profiles.
    board=Image.new('RGB',(16,16))
    p=ImageDraw.Draw(board)
    for i in range(8):
        for j in range(8):
            p.rectangle((2*i,2*j,2*i+1,2*j+1),['#5a3926','#f0d29b'][(i+j)%2])
    out['board']=board
    return out
