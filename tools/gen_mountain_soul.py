"""Build the five self-cast definitions and draw their pixel-art peak seals."""
from pathlib import Path
from PIL import Image, ImageDraw
import json

root = Path(__file__).resolve().parents[1]
res = root/'src/main/resources'
assets = res/'assets/tnc'
template = next((root/'modpack').glob('*/kubejs/data/tnc/spells/earth_ring.json'))
names = ['root','bone','pulse','heart','crown']
translations = {}
for tier, key in enumerate(names, 1):
    name = 'mountain_'+key
    spell = json.loads(template.read_text(encoding='utf-8-sig'))
    spell['group']='earth_soul'
    spell['learn']['tier']=tier
    spell['cast']['duration']=.45
    spell['release']['sound']={'id':'minecraft:block.amethyst_block.resonate','volume':.8}
    spell['cost']['cooldown_duration']=15+3*tier
    spell['impact']=spell['impact'][:1]
    spell['impact'][0]['action']['status_effect'].update(effect_id='tnc:mountain_soul',duration=10+3*tier,amplifier=tier-1)
    (res/'data/tnc/spells'/f'{name}.json').write_text(json.dumps(spell,indent=2)+'\n',encoding='utf8')
    img=Image.new('RGBA',(32,32))
    d=ImageDraw.Draw(img)
    d.regular_polygon((15.5,15.5,15),8,22.5,fill='#211a25',outline='#a66731')
    d.regular_polygon((15.5,15.5,13),8,22.5,outline='#644335')
    for i in range(tier):
        x=15-2*(tier-1)+4*i
        d.polygon([(x,3),(x+1,5),(x,6),(x-1,5)],fill='#ffea97')
    for x,y in [(9,14),(22,12),(15,10-tier//2)]:
        d.polygon([(x-7,23),(x,y),(x+7,23)],fill='#99552d',outline='#392536')
        d.polygon([(x-6,22),(x,y),(x-1,17)],fill='#efac46')
        d.line([(x-3,y+5),(x,y),(x+2,y+3)],fill='#fff2ac')
    d.line([(5,22),(12,21),(16,23),(26,20)],fill='#ffcd67')
    d.line([(9,24),(16,26),(22,24)],fill='#a86532')
    if tier>=3:
        d.polygon([(15,13),(18,17),(15,21),(12,17)],fill='#633435',outline='#ffc94f')
        d.line([(15,16),(15,18)],fill='#fffddc')
    if tier>=4:
        for x in (5,25): d.line([(x,12),(x,16)],fill='#ffda76')
    for path in ['spell','gui/stone_spells']:
        img.save(assets/'textures'/path/f'{name}.png')
    if tier in (1,5):
        out=assets/'textures/mob_effect'
        out.mkdir(exist_ok=True)
        img.save(out/('rock_maul.png' if tier==1 else 'mountain_soul.png'))
    translations[f'spell.tnc.{name}.name']=['扎根','岩骨','群山脉搏','镇岳之心','万岳归身'][tier-1]
    translations[f'spell.tnc.{name}.description']=f'持续{10+3*tier}秒，护甲 +{tier}，抗击退 +{tier*12}%。岩铠杖击增强，额外回盾 {tier*.4:.1f} 点，震地减速半径 {1.5+.55*tier:.2f} 格。'
translations.update({'effect.tnc.mountain_soul':'山魂','effect.tnc.rock_maul':'岩铠 · 杖击'})
lang=assets/'lang/zh_cn.json'
text=lang.read_text(encoding='utf8')
existing=json.loads(text)
for key in ['earth_ring','earth_prison','rock_kingdom','all_things_grow','earth_god_blessing']:
    old=existing['spell.tnc.'+key+'.description']
    if '杖击' not in old:
        text=text.replace(json.dumps(old,ensure_ascii=False),json.dumps(old+' 主手持杖时锁定装备，杖击回盾，可与山魂共鸣。',ensure_ascii=False))
if 'effect.tnc.mountain_soul' not in existing:
    text=text.replace('{','{\n'+json.dumps(translations,ensure_ascii=False,indent=2)[2:-2]+',',1)
json.loads(text)
lang.write_bytes(text.encode('utf8'))
