from pathlib import Path
import csv,json,zipfile,re,hashlib
from PIL import Image
D=Path('.')
K={'M1':'主4 原木 木斧 主2 石镐 熔炉 主3 主1 旁6 选择元素 主5 旁1 旁2 旁3 旁4 旁5 原协会 主6','M4':'主4 主2 材1 材2 主1 铁镐 深层矿道 回看七系源头 选定元素 原信仰 旁2 勇者印 主3 星眠幻庭界门 地宫三十层 法术镜像 静默剑盾 主5 旁1 旁3 旁4 旁5 旁6 原协会 主6','T2':'主1 主2 主3 主4 主5 矿1 矿2 旁6 主6 投影左 投影右 材1 材2 主7 旁1 旁2 旁3 旁4 旁5'}
src=Path('../FTB全书')
coords=json.loads(Path('坐标.json').read_text('utf8'))
book=json.loads((src/'全书数据.json').read_text('utf8'))
G=Path('D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions/元素觉醒1.4.3-魔改版-20260915')
report=[];entries=[];plan={}
with open('坐标对照.tsv','w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f,delimiter='\t');w.writerow(['页','交接位','交接名称','图示','来源','状态','真实任务ID','仅原档依赖','真实判定','原检测数量','px','py','FTB x','FTB y','建议size'])
 for key,order in K.items():
  code=order.split();q=[r for r in coords if r['page']==key]
  n={r[0]:r for p in book if p['id']==key for r in p['nodes']}
  assert len(q)==len(code)==len(set(code)) and set(n)<=set(code)
  fname='om_review_'+dict(M1='mage',M4='mage_king',T2='workshop_storage')[key]+'.snbt'
  raw=(G/'config/ftbquests/quests/chapters'/fname).read_bytes()
  s=raw.decode('utf8')
  qs={r['id']:r for r in q if r.get('id')}
  assert set(re.findall(r'^\t{3}id: "(\w+)"',s.split('quests: [')[-1],re.M))==set(qs)
  for i,r in zip(code,q):
   ref=n.get(i);status='现有任务' if r.get('id') else '重复配方投影，无任务' if i.startswith('投影') else '交接规划，本页未实装为任务'
   if (key,i) in [('T2','主6'),('M4','主1')]:status+='，任务只查1，图示为制作总量'
   source=('第四稿 · '+key+' / '+i+' · '+ref[3] if ref else '配方示意' if i.startswith('投影') else fname)
   r.update(slot=i,source=source,status=status)
   w.writerow([key,i,ref[1] if ref else '',r['label'],source,status,r.get('id',''),','.join(r.get('requires',[])),','.join(r.get('check',[])),r.get('count',''),r['x'],r['y'],r['ftbX'],r['ftbY'],r['size']])
  plan[fname]=dict(sha256=hashlib.sha256(raw).hexdigest(),positions={i:dict(x=r['ftbX'],y=r['ftbY'],size=r['size']) for i,r in qs.items()},image=dict(image='origin_miracle:textures/quest/'+key.lower()+'.png',x=0,y=0,width=24,height=13.5,rotation=0,corner=False,dev=False,click='',hover=[],order=0))
  im=Image.open(key+'透明装饰.png');assert im.mode=='RGBA' and im.size==(1920,1080)
  print(key,len(n),len(qs),[im.getpixel((r['x'],r['y']))[-1] for r in qs.values()])
for name,obj in [('坐标.json',coords),('仅布局变更.json',plan)]:Path(name).write_text(json.dumps(obj,ensure_ascii=False,indent=2),'utf8')
Path('三页预览.html').write_text('<!doctype html><meta charset="utf-8"><title>云溪界 · 三页审阅</title><style>body{margin:0;background:#070e18;color:wheat;font:16px/2 system-ui;text-align:center}img{display:block;width:100%;max-width:1920px;margin:auto}a{color:wheat;margin:1rem}section{margin-bottom:3vh}</style><p>静态视觉审阅　·　金框为原任务位置，细框与虚线仅作说明　·　点击整页查看原图</p>'+''.join(f'<section><a href="{k}审阅.png"><img src="{k}审阅.png"></a><a href="{k}审阅.svg">可编辑 SVG</a><a href="{k}透明装饰.png">透明素材</a></section>' for k in K),'utf8')
