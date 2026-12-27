"""Render the smithy salvage icons and catalogue from the KubeJS source of truth."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from math import cos,sin,pi
import re, json
ROOT=Path(__file__).resolve().parents[1]
K=next((ROOT/'modpack').glob('*20260915/kubejs'))
OUT=K/'assets/kubejs/textures/item'
DATA=(K/'startup_scripts/warrior_boss_materials.js').read_text(encoding='utf-8-sig')
ROWS=re.findall(r"\['([^']+)','([^']+)','([^']+)',([123]),'([a-z]+)','([\da-f]{6})'\]",DATA)
EXTRA=[('magic_prism','魔·棱晶','prism','8b78f9'),('stock_elite','精英锋钉','nail','8bcbaa'),
       ('stock_epic','史诗魂钢','bar','639fdc'),('stock_sovereign','霸主王髓','jewel','e29246')]
def icon(shape,hue,grade):
    im=Image.new('RGBA',(32,32))
    draw=ImageDraw.Draw(im)
    base=bytes.fromhex(hue)
    c=[tuple(round(a*(1-t)+b*t) for a,b in zip(base,bytes.fromhex(target))) for target,t in
       [('0c0a1a',.89),('140c21',.62),('181223',.32),('000000',0),('fff4c9',.44),('fffce6',.82)]]
    c+=['#603729','#bd7b36','#ffd979','#fffaad']
    def poly(k,*points):draw.polygon(points,c[k])
    def line(k,*points,w=1):draw.line(points,c[k],w)
    def gem(x,y,r):
        poly(0,(x-r-1,y),(x,y-r-1),(x+r+1,y),(x,y+r+1))
        poly(8,(x-r,y),(x,y-r),(x+r,y),(x,y+r))
        poly(7,(x-r,y),(x,y+r),(x+r,y))
        line(9,(x-1,y),(x,y-1))
    def ring(x,y,r,k):
        draw.ellipse((x-r,y-r,x+r,y+r),fill=c[k])
    if shape=='fang':
        poly(0,(4,29),(11,20),(15,12),(15,5),(20,2),(27,6),(28,11),(22,20),(13,27))
        poly(3,(5,28),(14,18),(17,6),(25,8),(20,18),(12,25))
        poly(1,(7,28),(20,18),(25,8),(27,11),(21,20),(12,26))
        poly(5,(7,26),(14,18),(17,7),(19,10),(16,18))
        line(7,(15,8),(24,13),(28,10),w=3)
        line(8,(16,7),(24,11),(27,9))
        line(5,(19,4),(24,6))
    elif shape in ('plate','scale'):
        p=[(3,9),(15,2),(28,8),(26,19),(15,29),(6,22)]
        if shape=='scale':p=[(5,8),(18,2),(27,5),(29,15),(13,26),(3,29)]
        for k in (0,2,4,1,3):
            poly(k,*p)
            p=[(round(16+(x-16)*.85),round(15+(y-15)*.85)) for x,y in p]
        if shape=='scale':
            line(5,(7,24),(22,7),w=2)
            line(4,(13,18),(14,11))
            line(4,(13,18),(21,17))
        else:
            line(5,(8,10),(15,6),(23,10))
            line(1,(8,15),(15,21),(23,15),w=2)
            gem(15,14,3)
    elif shape in ('gear','orb'):
        if shape=='gear':
            p=[]
            for i in range(32):
                t=i*pi/16
                r=(15,15,11,11)[i%4]
                p.append((round(16+r*cos(t)),round(16+r*sin(t))))
            poly(2,*p)
            draw.line(p+[p[0]],c[0],2)
            for r,k in [(11,4),(9,1),(7,3),(5,0),(3,7)]:ring(16,16,r,k)
            gem(16,16,3)
        else:
            for x,y,r,k in [(16,16,12,0),(16,16,11,1),(15,15,10,2),(14,14,8,3),(12,12,5,4),(11,11,2,5)]:
                ring(x,y,r,k)
            line(6,(3,23),(3,26),(10,26),(24,15),(29,8),(27,6),w=2)
            line(8,(3,23),(5,25),(10,24),(24,14),(28,8))
            gem(23,15,2)
    elif shape=='crown':
        poly(0,(2,7),(11,14),(16,3),(21,14),(30,7),(26,25),(6,25))
        poly(3,(4,10),(11,17),(16,6),(21,17),(28,10),(24,23),(7,23))
        poly(1,(16,7),(16,22),(25,21),(27,12),(21,18))
        line(4,(5,12),(8,21),(24,21))
        line(8,(7,23),(25,23),w=2)
        gem(16,17,4)
    elif shape=='seal':
        for r,k in [(13,0),(12,7),(11,8),(10,1),(8,3),(6,2)]:
            poly(k,(16-r,16),(16,16-r),(16+r,16),(16,16+r))
        line(5,(12,14),(15,11),(19,15),(13,18),(16,21),(20,17))
        line(7,(9,23),(5,28),(12,25),w=2)
    elif shape=='feather':
        poly(0,(5,25),(6,16),(13,8),(13,11),(17,5),(29,2),(26,14),(21,16),(24,17),(16,24))
        poly(3,(7,23),(8,16),(12,11),(13,14),(18,6),(27,4),(20,14))
        poly(2,(8,24),(25,7),(24,13),(17,17),(21,17),(15,22))
        line(4,(8,18),(11,14))
        line(5,(15,12),(18,7),(24,5))
        line(7,(2,29),(24,7),w=2)
        line(8,(3,28),(22,9))
    elif shape=='nail':
        poly(0,(3,28),(13,11),(12,7),(20,2),(29,11),(24,19),(20,18))
        poly(2,(5,26),(14,12),(19,17))
        line(5,(6,25),(15,13),w=2)
        poly(3,(13,8),(20,4),(27,11),(23,17))
        line(5,(14,8),(20,5),(25,10))
        line(8,(12,13),(18,19),w=2)
    elif shape=='bar':
        poly(0,(2,18),(16,5),(26,7),(30,16),(14,27),(2,23))
        poly(3,(3,18),(17,6),(25,8),(13,20))
        poly(1,(14,20),(25,8),(28,16),(14,25))
        poly(2,(3,19),(13,21),(13,25),(3,22))
        line(5,(4,17),(17,7),(23,8))
        line(4,(13,20),(25,9))
        gem(15,14,2)
    else:
        poly(0,(3,14),(9,6),(17,2),(26,8),(29,16),(15,30))
        poly(2,(4,14),(10,7),(17,4),(25,9),(27,16),(15,28))
        poly(4,(4,14),(17,4),(12,14),(15,28))
        poly(1,(21,13),(25,10),(27,16),(15,28))
        poly(3,(12,14),(17,5),(21,13),(15,27))
        line(5,(6,13),(16,5),(12,14),(15,24))
        line(4,(13,14),(21,13),(17,23))
        if shape=='heart':
            poly(0,(7,6),(15,11),(24,5),(16,1))
            line(8,(8,7),(15,12),(24,6))
            gem(15,15,3)
        if shape=='prism':
            for col,p in zip(['#51daef','#ff7845','#fae262','#56e5a9','#dc9644','#fff9bd','#b356fa'],
                             [(7,14),(11,8),(17,5),(23,8),(26,15),(21,21),(15,26)]):
                draw.rectangle((p[0]-1,p[1]-1,p[0]+1,p[1]+1),fill=col)
            gem(16,15,3)
        if shape=='jewel':
            line(8,(5,16),(14,20),(25,14),w=2)
            gem(15,20,3)
    if grade>1:
        x,y=(26,25)
        line(5,(x-2,y),(x+2,y))
        line(5,(x,y-2),(x,y+2))
        if grade==3:line(8,(23,28),(24,28))
    return im

def main():
    tiers=json.loads((K/'data/tnc/boss_tiers.json').read_text(encoding='utf-8-sig'))
    assert set(tiers['s']+tiers['a']) <= {x[0] for x in ROWS}
    assert len(ROWS)==len({r[0] for r in ROWS})==len({r[2] for r in ROWS})
    art=[]
    for key,name,shape,hue in EXTRA:
        art.append((key,name,icon(shape,hue,3)))
    for boss,source,name,grade,shape,hue in sorted(ROWS,key=lambda r:-int(r[3])):
        art.append(('drop_'+boss.replace(':','_'),name,icon(shape,hue,int(grade))))
    assert len({im.tobytes() for key,name,im in art})==len(art)
    board=Image.new('RGB',(1100,100*((len(art)+9)//10)+16),'#191f29')
    d=ImageDraw.Draw(board)
    font=ImageFont.truetype('msyh.ttc',14)
    for i,(key,name,im) in enumerate(art):
        im.save(OUT/f'war_{key}.png')
        x,y=55+i%10*110,10+i//10*100
        im=im.resize((64,64),Image.Resampling.NEAREST)
        board.paste(im,(x-32,y),im)
        d.text((x,y+76),name,fill='#ffe4a7' if i<4 else '#d8e0e6',anchor='mm',font=font)
    board.save(ROOT/'docs/previews/warrior-boss-materials.png')
    print(len(art),'distinct assets')
if __name__=='__main__':main()
