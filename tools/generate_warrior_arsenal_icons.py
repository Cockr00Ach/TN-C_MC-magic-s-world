"""32px inventory sprites. Source sheet is the original TN-C art from 84915d37a."""
from pathlib import Path
import re
import json
from PIL import Image, ImageDraw, ImageFont

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/tnc'
ICON_DIR=ASSETS/'textures/item/arsenal_icons'
SHEET=Image.open(ROOT/'tools/weapons/arsenal_pixel_source.png').convert('RGBA')
NAMES="""ashwood_jian black_iron_halberd bow bow_pulling_0 bow_pulling_1 bow_pulling_2 bronze_dagger bronze_dao bronze_ge_halberd bronze_greatsword
bronze_halberd bronze_spear cloudridge_jian coiled_dragon_spear crescent_guandao crimson_warblade doom_scythe dragon_sword earthshaker_hammer eclipse_scythe
ember_bow ember_bow_pulling_0 ember_bow_pulling_1 ember_bow_pulling_2 fangtian_ji field_scythe frost_katana greatsword hammer han_iron_jian
iron_crescent_scythe iron_jian_mace ironwood_mallet laminated_horn_bow laminated_horn_bow_pulling_0 laminated_horn_bow_pulling_1 laminated_horn_bow_pulling_2 militia_spear monk_spade moon_bow
moon_bow_pulling_0 moon_bow_pulling_1 moon_bow_pulling_2 qimei_staff red_tassel_spear ring_flange_hammer ring_pommel_dao silver_hook_spear single_crescent_halberd sky_halberd
spear star_rapier storm_bow storm_bow_pulling_0 storm_bow_pulling_1 storm_bow_pulling_2 thunder_bronze_hammer white_bone_scythe willow_leaf_dao yue_bronze_jian""".split()
# Six indexed shades, from the dark silhouette to the polished edge.
VARIANTS={
 'mythic_zhulong':('dragon_sword','2a1621 68202c a23e26 dd6630 ffb454 fff5bb'),
 'mythic_sumeru':('bronze_greatsword','251f31 62462e a27336 d4a653 fce293 fff9d4'),
 'mythic_thunder':('thunder_bronze_hammer','1b1a39 473777 7051af a786ef c7bdff e9fcff'),
 'mythic_yinglong':('coiled_dragon_spear','102233 154947 178775 39c8a0 8ce8bc eaffcf'),
 'mythic_solar_bow':('ember_bow','331b21 743023 c75e22 f69a31 ffdb61 fff8bf'),
 'stone_anvil_maul':('hammer','1d1c29 3b3444 635c62 8c8180 beafa3 f2e1cc'),
 'wind_relic_spear':('silver_hook_spear','102530 155055 277a71 54b49a 9ce4c2 e1ffed'),
 'wind_relic_sword':('cloudridge_jian','14283c 23506b 3788a0 66c7c8 b1f2db f2ffdb'),
 'skyfall_executioner':('greatsword','101b30 1f4057 2d686d 37b9ae 88efe2 f0fff5'),
 'leviathan_tide_spear':('sky_halberd','101b39 1d4065 2466b5 3bb7ea 8feaff f0fffa'),
 'ignis_solar_maul':('earthshaker_hammer','3b1821 802a1e bd511a e58a29 ffc755 fff7a3'),
 'netherite_core_hammer':('ironwood_mallet','1a1520 2e283a 434359 635e71 90899b c2b8ae'),
 'maledictus_blood_dao':('willow_leaf_dao','2c1321 641b2c 9b2136 d43a43 ff7472 ffd4b8'),
 'ancient_remnant_bone_scythe':('white_bone_scythe','231927 57404a 8b6551 bf9566 eed398 fff8df'),
 'ender_guardian_void_halberd':('black_iron_halberd','1c1332 422459 724592 b16bdd e7a2fc fef2ff'),
 'frostgrave_wither_jian':('frost_katana','1b163b 493768 6960a4 759fd0 ace8ff f5fbff'),
}
RANK=['#939393','#aeb9c6','#56ca8b','#54acfc','#c786fb','#ffc15b']
BLESS={'skyfall_executioner','leviathan_tide_spear','ignis_solar_maul','netherite_core_hammer'}
CURSE={'maledictus_blood_dao','ancient_remnant_bone_scythe','ender_guardian_void_halberd','frostgrave_wither_jian'}

def catalogue():
    src=(ROOT/'src/main/java/com/tnc/tnc/warrior/WarriorWeaponRanks.java').read_text(encoding='utf8')
    data={i:(b,int(r)) for i,b,r in re.findall(r'new Entry\("([^"]+)", Branch\.([A-Z]+), (\d)\)',src)}
    data.update(bronze_dagger=('LONGSWORD',2),bronze_dao=('LONGSWORD',2),bronze_halberd=('HALBERD',2),
                wind_relic_sword=('LONGSWORD',4),wind_relic_spear=('SPEAR',4))
    return data

def original(name):
    idx=NAMES.index(name)
    x,y=idx%10*32,idx//10*32
    return SHEET.crop((x,y,x+32,y+32))

def decorate(im,name):
    d=ImageDraw.Draw(im)
    gold='#edb955'
    def gem(x,y,color):
        d.line((x-1,y,x+1,y),color)
        d.line((x,y-1,x,y+1),color)
        d.point((x,y),'#fffad9')
    if name=='skyfall_executioner':
        d.line((8,16,15,23),gold,2)
        d.line((8,16,9,13),gold)
        d.line((15,23,18,22),gold)
        gem(12,20,'#26c6bb')
        d.line((14,17,24,7),'#ffe69e')
    elif name=='leviathan_tide_spear':
        d.line([(13,17),(19,17),(24,13)],'#70e7ff',2)
        d.line([(13,17),(19,17),(24,13)],'#3499d1')
        gem(13,17,gold)
    elif name=='ignis_solar_maul':
        for r,color in [(6,'#86331b'),(5,gold),(4,'#a33814'),(3,'#ff8019'),(2,'#ffe788')]:
            d.ellipse((19-r,13-r,19+r,13+r),fill=color)
        gem(19,13,'#fff4b1')
    elif name=='netherite_core_hammer':
        d.line([(14,8),(17,12),(21,11),(22,15),(25,17)],'#f4541f',2)
        gem(19,12,'#ffa733')
        d.line((11,11,19,19),'#ff7626')
    elif name=='maledictus_blood_dao':
        d.line([(5,25),(3,28),(1,27)],'#e33545')
        d.line((7,17,14,24),gold)
        gem(11,21,'#9d1835')
    elif name=='ancient_remnant_bone_scythe':
        gem(21,10,'#28cdb4')
        for x,y in [(18,14),(16,16),(14,18)]:
            d.line((x-1,y-1,x+1,y+1),'#dec89e')
    elif name=='ender_guardian_void_halberd':
        gem(15,16,'#cb70ff')
        d.line((17,14,26,5),'#f2c3ff')
    elif name=='frostgrave_wither_jian':
        d.line([(7,20),(7,16),(11,20),(15,24),(11,24)],'#bdefff')
        gem(11,20,'#c680fa')
    elif name=='stone_anvil_maul':
        d.line((14,9,23,18),gold)
        gem(18,13,'#57cbeb')
    elif name=='mythic_thunder':
        d.line([(21,7),(16,12),(21,12),(17,17)],'#effaff',2)
    elif name=='mythic_sumeru':
        d.line((13,18,24,7),'#834628')
        gem(11,21,'#63b8cb')
    elif name=='mythic_zhulong':
        gem(12,20,gold)
    elif name=='mythic_yinglong':
        gem(15,16,gold)
    elif name.startswith('wind_relic'):
        gem(11,20,'#7af5d8')

def icon(name,rank,stage=None):
    suffix='' if stage is None else f'_pulling_{stage}'
    if name in VARIANTS:
        source,palette=VARIANTS[name]
        im=original(source+suffix)
        ramp=[tuple(bytes.fromhex(v))+(255,) for v in palette.split()]
        for x in range(32):
            for y in range(32):
                r,g,b,a=im.getpixel((x,y))
                if a and (y-x<8 or 'bow' in name or 'scythe' in name):
                    im.putpixel((x,y),ramp[min(5,int((r*.28+g*.54+b*.18)/43))])
        decorate(im,name)
    else:
        im=original(name+suffix)
    frame=Image.new('RGBA',im.size)
    d=ImageDraw.Draw(frame)
    rare=name in BLESS|CURSE
    for x,y,s in [(1,1,1),(30,30,-1)]:
        size=7 if rare else 4
        d.line([(x,y+s*size),(x,y+s),(x+s,y),(x+s*size,y)],RANK[rank])
        if rare:
            col='#66eadc' if name in BLESS else '#ff536d'
            d.line((x+s,y+3*s,x+3*s,y+s),col,2)
            d.point((x+2*s,y+2*s),'#fff6ce')
            d.point((x+s*5,y+5*s),col)
    if "bow" in name:
        frame=frame.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    return Image.alpha_composite(frame,im)

def main():
    data=catalogue()
    names=json.loads((ASSETS/'lang/zh_cn.json').read_bytes())
    entries=[]
    for name,(branch,rank) in data.items():
        for stage in ([None,0,1,2] if branch=='BOW' else [None]):
            key=name if stage is None else f'{name}_pulling_{stage}'
            entries.append((key,icon(name,rank,stage)))
    assert {k for k,_ in entries}=={p.stem for p in ICON_DIR.glob('*.png')}
    for key,img in entries:
        img.save(ICON_DIR/f'{key}.png')
    groups={'LONGSWORD':'刀剑','GREATSWORD':'重剑','HAMMER':'战锤','SPEAR':'长枪','HALBERD':'战戟','SCYTHE':'战镰','BOW':'战弓'}
    rows=[]
    for branch,label in groups.items():
        ids=sorted([n for n,(b,r) in data.items() if b==branch],key=lambda n:(n in BLESS|CURSE,data[n][1]))
        for start in range(0,len(ids),10):
            rows.append((label if not start else '',ids[start:start+10]))
    board=Image.new('RGB',(1140,len(rows)*100+48),'#191f29')
    draw=ImageDraw.Draw(board)
    font=ImageFont.truetype('msyh.ttc',14)
    for j,(label,ids) in enumerate(rows):
        y=18+j*100
        draw.text((32,y+35),label,fill='#dfbd81',font=font,anchor='lm')
        for i,n in enumerate(ids):
            x=120+i*103
            img=icon(n,data[n][1]).resize((64,64),Image.Resampling.NEAREST)
            board.paste(img,(x,y),img)
            draw.text((x+32,y+79),names.get('item.tnc.'+n,n),font=font,fill='#d8dce4',anchor='mm')
    board.save(ROOT/'docs/previews/warrior-arsenal-pixel.png')
    print(len(data),len(entries))

if __name__=='__main__':
    main()
