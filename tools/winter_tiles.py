"""Seamless ceramic, textile and confectionery patterns."""
from asset_png import save_rgba
from home_art import color, noise, paint

P = {name:list(map(color,r.split())) for name,r in {
    "blue": "49649c 5c83bb 78a6d5 97c4ec b5dcfb d5edff f5faff",
    "lilac": "705a91 947db0 ae94c9 c4b1df dcc9f5 eadffb fdf5ff",
    "rose": "ab5577 ca7091 e08fa9 eda7c0 f5bfd4 ffdaea fff3f9",
    "milk": "422124 592b24 72362b 884936 a05b40 b6714e d99064",
    "dark": "201323 2e1925 40202b 572c32 683739 824741 99584d",
    "white": "a1765c bf9574 d6b38b e6cca0 f6dfb6 ffedcc fff8df",
    "mint": "378877 50a28e 6fbdab 97debf b6efcc d2ffe6 f0fff4",
    "gold": "a56532 c98b44 e5ad61 f8cb71 ffe094 ffe9a7 fff7c8",
}.items()}


def pat(kind,x,y):
    n = noise(x,y)
    fleck = (n>85)-(n<11)
    u,v = x%8,y%8
    i,j = min(x,15-x),min(y,15-y)
    if kind in ("porcelain","milk","dark","white"):
        a,t = (x+4*(y//4))%8,y%4
        c = P["blue" if kind=="porcelain" else kind]
        if a==7 or t==3 or a==0 and t==0:
            return P["blue"][5] if kind=="porcelain" else c[0]
        return c[min(6,max(1,3+(t==0)+(a==0)-(t==2)-(a==6)+fleck+(noise(x-a,y-t)>77)))]
    if kind=="boards":
        return P["blue"][1 if y%4==3 else 5 if y%4==0 else 2+noise(x//4,y)%3]
    if kind=="shingles":
        for row in (y//4,y//4-1):
            a=(x+4*row)%8
            t=y-row*4-[0,1,2,2,2,2,1,0][a]
            if t>=0:
                below=y-(row+1)*4-[0,1,2,2,2,2,1,0][(a+4)%8]
                return P["lilac"][5 if below==-1 else 0 if t==0 else min(4,1+t+fleck)]
    if kind=="bow_wallpaper":
        a=(x+4*(y//8))%16
        bow=["................","....pp....pp....","....php..php....","....pppgpppp....",
             "....pp.pp.pp....","......p..p......",".....pp..pp.....","................"]
        return {"p":P["rose"][3],"h":P["rose"][5],"g":P["gold"][3]}.get(bow[v][a],P["blue"][6 if a%4 else 5])
    if kind=="wainscot":
        if y<3 or y>13:return P["blue"][{0:5,1:3,2:1,14:5,15:2}[y]]
        edge=min(i-1,y-4,12-y)
        return P["blue"][4 if edge<0 else (1 if y<8 else 5) if edge==0 else 3+(n>91)]
    if kind=="lace":
        y0=[3,4,5,5,5,5,4,3][u]
        if y in (0,2,14,15,y0+1,y0+3) or (u in (3,4) and y==10):return P["blue"][6]
        if y==1 or y==y0+4 and u in (3,4):return P["gold"][4]
        return P["blue"][3+int(n>90)]
    if kind=="snow_star":
        if i==0 or j==0:return P["blue"][1 if i+j>2 else 3]
        if i==j==7 or i+j==3:return P["gold"][4]
        if i==7 or j==7 or i==j>=3 or (i,j) in ((5,3),(3,5),(6,4),(4,6)):return P["blue"][6]
        return P["blue"][2+int(n>76)]
    if kind=="quilt":
        d=min(u,8-u)+min(v,8-v)
        if d in (0,8):return P["gold"][4]
        if d==4:return P["blue"][6]
        return P["blue" if (x//8+y//8)%2==0 else "rose"][min(5,2+abs(4-d))]
    if kind=="candy_stripe":
        a=(x+y)%16
        return P[("blue","rose","mint","lilac")[a//4]][6 if a%4==0 else 2+a%4]
    if kind=="tablet":
        d=min(u,7-u,v,7-v)
        return P["milk"][0 if d==0 else (5 if u+v<7 else 1) if d==1 else 3+int(n>85)]
    if kind=="wafer":
        if y in (3,4,11,12):return P["milk"][1+v%2]
        if y in (0,7,8,15):return P["white"][3]
        return P["gold"][1+((x+y)%3==0)+((x-y)%3==0)]
    if kind=="mint_filling":
        return P["mint"][[3,5,2][v-3]] if 3<=v<=5 else P["dark"][[5,4,2,0,0,0,1,2][v]+fleck]
    if kind=="ganache":
        depth=[4,5,8,8,5,4,4,4,5,6,5,4,4,7,6,4][x]
        if y<=depth:return P["dark"][1 if y==depth else 5 if y==1 or y==depth-1 and n>55 else 3]
        return P["milk"][3+fleck]
    if kind=="truffle":
        d=abs(7.5-x)+abs(7.5-y)
        if d in (1,7,14):return P["gold"][4]
        return P["dark"][1 if d in (6,8) else 3+fleck]
    if kind=="neapolitan":
        return P[("rose","white","milk","white")[y//4]][[5,3+fleck,3,1][y%4]]
    if kind=="checker":
        return P["white" if (x//4+y//4)%2 else "dark"][1 if x%4==3 or y%4==3 else 4+fleck]
    raise ValueError(kind)


def write(assets, name, kind):
    save_rgba(paint(16,lambda x,y:pat(kind,x,y)),assets / f"textures/block/{name}.png")
