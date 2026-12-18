"""Append one independent fieldwork chapter; never rewrite existing chapters/IDs."""
from pathlib import Path
import json,hashlib
ROOT=Path(__file__).resolve().parents[1]
def ident(s):return f"{int(hashlib.sha256(('tnc:sky_academy:'+s).encode()).hexdigest()[:16],16)&0x7fffffffffffffff:016X}"
lessons=[
 ('arrival','云上初见','minecraft:flowering_azalea','记住 Self 留下的口信。去协会典籍馆找庄鹊让，顺路找艾琳登记。'),
 ('stargaze','今夜，看看世界的另一面','minecraft:spyglass','入夜后登上观星山找瑟兰。戴上耳机，静静看着远方。初次开眼后，可用魔力视野键自由开关，默认 F8。'),
 ('wind','地下城之前：无形的路','minecraft:bell','沿观星山径去听风鞍部找岚。看一阵风穿过三座悬铃的刻纹。轮到你时打开魔力视野，留意风先后经过哪里，再按这个次序右键触碰风铃。听漏了可以等下一阵风。'),
 ('farm','田庄里的两种呼吸','tnc:dew_collector','到岛西南的露汀牧圃找园丁莉禾。打开魔力视野观察风帆花和跃泉蹄兽，在花旁同一高度放置集露盏，再用牧务杖选中蹄兽并绑定集息器。让两个收集器都收到魔力。'),
 ('workshop','让灯渠重新亮起来','tnc:mana_lantern','沿南门出城，到灯渠找诺恩。打开魔力视野，沿浅魔池追到光流停下的地方，补上缺口，看三盏灯依次亮起。完成后继续《魔导纪行》。')]
chapter={'id':ident('chapter'),'filename':'tnc_sky_academy','title':'&b云溪纪行 · 居民实地课堂','icon':'minecraft:spyglass','group':'544E434C49464531','order_index':-10,'default_hide_dependency_lines':True,'quests':[],'images':[]}
for i,(key,title,icon,desc) in enumerate(lessons):
 chapter['quests'].append({'id':ident(key),'title':title,'icon':icon,'x':0.,'y':float(i*3),'size':1.6,'description':[desc,'使用 /skylesson 查看下一站导师与实时坐标。跳过动画后仍要亲手完成实操。','每个人都有自己的课堂记录。'],'dependencies':[] if i==0 else [ident(lessons[i-1][0])],'tasks':[{'id':ident(key+'/task'),'type':'advancement','advancement':'tnc:onboarding/academy_'+key}],'rewards':[]})
 if key == 'arrival':
  chapter['quests'][-1]['description'].insert(0,'旅程从云溪界天空岛的酒馆开始。外出冒险时使用岛上原有传送门前往主世界；主世界对应传送门可返回。岛下玄潮魔海与农田使用的流动魔力不同。')
 path=ROOT/'src/main/resources/data/tnc/advancements/onboarding'/('academy_'+key+'.json');path.parent.mkdir(parents=True,exist_ok=True)
 path.write_text(json.dumps({'criteria':{'performed':{'trigger':'minecraft:impossible'}}},indent=2)+'\n','utf-8')
for folder in [ROOT/'questbook/ftbquests/chapters',ROOT/'modpack/元素觉醒1.4.3-魔改版-20260915/config/ftbquests/quests/chapters']:
 folder.mkdir(parents=True,exist_ok=True);(folder/'tnc_sky_academy.snbt').write_text(json.dumps(chapter,ensure_ascii=False,indent=2)+'\n','utf-8')
print('Added 5 actual-event quests; existing chapters unchanged')
