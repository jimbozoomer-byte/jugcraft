"""Nightbloom upholstery, joinery, glass and embroidery."""
from PIL import Image,ImageDraw
from furniture_paint import ramp,sprite,swatch,PAINT

styles={
 'oak':('wood','17111f 261c2b 382837 503847 69505a 865f63'),
 'ebony':('wood','100e19 1e1727 2a2030 392939 503c47 66505a'),
 'inlay':('wood','302030 493040 604151 815968 986e73 ad8481'),
 'plum':('cloth','301539 502050 752e70 994589 bd5aaf dc83c7'),
 'silk':('cloth','4f2659 6d3066 8e407e b6579c d57abc eea1dc'),
 'satin':('cloth','78577e 976d94 b28bab d6b2ce edd1e2 fff0f8'),
 'gilt':('metal','713816 934f0f b87314 dd9423 fcc846 fff28c'),
 'ivory':('plain','765260 967379 b9938a d6b6a2 f4ddaf fff7d5'),
 'violet':('glass','402348 643562 9c53a2 c16fcf e597ea ffe1ff'),
 'blush':('glass','6a2149 94386a c05a8a e980ab ffb3cb ffe3dc'),
 'purple':('plain','3a203f 573365 713c89 9752af c47ac9 f4a9e0'),
 'leaf':('plain','183437 364537 47603a 6d8037 94a142 bbc951'),
 'pumpkin':('plain','632216 8c2911 b44614 dc621a f08c23 ffb534'),
 'squash':('plain','39321a 50501c 677125 8b922d b2ad33 d8ce51'),
 'yellow':('plain','793c09 a85b10 cb7811 e29919 f6bb2b ffe15b'),
}
def palette(k):return ramp((styles.get(k) or PAINT[k])[1])
def art():
    m={}
    def draw(name,rows,colors):
        m[name]=sprite(rows.split(),palette(colors) if colors in styles else ramp(colors))
    draw('tuft',"""
      11111111111111 14444444444441 14333333333341 14323333332341
      14332333323341 14333211233341 14333200233341 14333414233341
      14334333433341 14343333343341 14433333334341 12222222222221
    """,'silk')
    draw('panel',"""
      111111111111 145444444441 143333333321 143233332321 143321123321 143320023321
      143334423321 143343334321 143333333321 122222222221
    """,'plum')
    draw('scroll',"""
      ....2332.... ..23233232.. .2432..2342. 242..22..242 342.2332.243
      .33.2442.33. ..2..33..2.. .23.3223.32. 3432....2343 232322223232
    """,'inlay')
    draw('curl',"""..3432. .442342 342.242 342.32. 242.... 2342222 .234443 ..12221""",'gilt')
    draw('crown',"""
       .......54....... ..45..5445..54.. .5435.4..4.5435. 54..445..544..45
       34.54.4554.45.43 .435...44...534. ..345544445543.. ...2333333332...
    """,'gilt')
    draw('bat',"""
       32........23 332.1..1.233 234222222432 .2332002332. .2.223322.2. ....2112....
    """,'oak')
    draw('chain',"""..54.. .4..3. .4..2. .34.2. ..432. ...4.. ..54.. .4..3. .4..2. .34.2. ..432. ...4..""",'gilt')
    draw('petal',"""..43.. .45432 432342 32.32. .232.. ..2...""",'purple')
    draw('orchid',"""..43.. .3543. 434543 342243 .3243. ..23..""",'silk')
    draw('leaf',"""....4. ..443. .44332 34221. 3221.. 21....""",'leaf')
    draw('flame',"""..3. .43. .543 4554 4553 .33.""",PAINT['amber'][1])
    draw('flacon',"""344433 453332 432232 423322 423322 432232 343322 122221""",'blush')
    draw('fringe',"""4545454545454545 3232323232323232 4.4.4.4.4.4.4.4. 3...3...3...3...""",'gilt')
    draw('gem',"""..2.. .342. 35432 35432 35432 34432 34322 34212 .321. .32.. ..2..""",'violet')
    draw('shade',"""
       111111111111 555333444333 434234434234 323123323123 434234434234
       545345545345 434234434234 323123323123 111111111111
    """,'plum')
    draw('drawer',"""
       1111111111111111 1444444444444441 1433333333333321 1432222222222321 1432333333332321
       1432333333332321 1432444444442321 1433333333333321 1222222222222221 1111111111111111
    """,'plum')
    # The ogee diamonds meet at every edge. Only exposed sides receive binding.
    for mask in range(16):
        tile=Image.new('RGB',(16,16));p=palette('plum')
        for x in range(16):
            for y in range(16):
                a,b=min(x,15-x),min(y,15-y)
                dist=a+b
                color=p[[3,2,2,3,3,2,1,0,1,2,3,3,2,2,3][dist]]
                if dist in (4,10) and min(a,b)>=1:color=p[4]
                for bit,t in enumerate((y,15-x,15-y,x)):
                    if mask&(1<<bit) and t<2:color=p[0] if t==0 else p[2]
                tile.putpixel((x,y),color)
        m[f'rug{mask}']=tile
    # Full-height woven drapery. The hems narrow into a sash, then fan back out.
    im=Image.new('RGBA',(16,43));p=palette('plum');gold=palette('gilt')
    for y in range(43):
        width=round(15-10*min(1,y/30)**1.65+max(0,y-31)*.39)
        for x in range(width):
            if y>=40+(x*5%4):continue
            pleat=round(x*15/width)
            i=[1,3,4,3,2,1,2,4,3,2,1,2,3,4,2][pleat%15]
            if y>36:i-=1
            if y in (28,32):i=1
            col=p[max(0,i)]
            if 29<=y<=31:col=gold[(3,4,2)[y-29] if x%3 else 2]
            im.putpixel((x,y),col)
    m['left']=im;m['right']=im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    im=Image.new('RGBA',(16,13))
    for x in range(16):
        fold=round(4*(1-((x-7.5)/8)**2))
        for y in range(9+fold):
            k=y-fold
            i=([3,4,3,2,1,4,3,2,0][k] if k>=0 else (3 if x%3 else 2))
            im.putpixel((x,y),p[i])
    m['swag']=im
    # Matched open pages with staff bars, note stems and a dark binding.
    for side in range(2):
        im=Image.new('RGB',(12,15),'#f4deb5');dr=ImageDraw.Draw(im)
        dr.rectangle((0,0,11,14),outline='#b18e79')
        dr.line((11*side,0,11*side,14),fill='#63444c')
        for v in (4,9):
            for y in (v,v+2):dr.line((2,y,9,y),fill='#b49080')
            for x in (2,5,8):
                y=v+(x+side+v)%3
                dr.line((x+1,y-2,x+1,y),fill='#4b3642');dr.point((x,y),fill='#4b3642')
        m['score'+str(side)]=im
    # Carved top with nested borders, corners, a lozenge and inset scrollwork.
    top=swatch('wood',palette('oak'),16,16,3);dr=ImageDraw.Draw(top)
    for inset,tone in [(0,0),(1,4),(2,1)]:dr.rectangle((inset,inset,15-inset,15-inset),outline=palette('oak')[tone])
    dr.line([(7,3),(12,8),(8,12),(3,7),(7,3)],fill='#986767')
    dr.rectangle((6,6,9,9),outline='#352233')
    for x in (4,11):
        for y in (4,11):dr.point((x,y),fill='#b78478')
    m['marquetry']=top
    for k in ('pumpkin','squash','yellow'):
        for lit in (False,True):
            im=Image.new('RGB',(13,11));p=palette(k)
            for y,row in enumerate(('.............','.............','..##.....##..','..###...###..','...##.#.##...',
                '.....###.....','.#.........#.','.###.###.###.','..####.####..','.............','.............')):
                for x,v in enumerate(row):
                    i=[1,3,4,2,3,4,2,3,4,2,3,4,1][x]-(y in (0,9,10))
                    color=p[i] if v=='.' else (palette('ivory')[5] if lit else palette('ebony')[0])
                    im.putpixel((x,y),color)
            m[k+str(lit)]=im
    draw('glass_panel', '''
      111111111111 134444444431 143333333341 143233332341 143324423341 143245542341
      143245542341 143324423341 143233332341 143333333341 134444444431 111111111111
    ''','violet')
    draw('foot_half','''
      ...........11111 .........1124433 ........12433222 .......143222111
      ......1432211333 .....14321133332 ...1143213332211 1114432133321144
      3443321333211442 3322213322114221 2211133211142211 1111332111422111
    ''','plum')
    m['foot_reverse']=m['foot_half'].transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    return m
