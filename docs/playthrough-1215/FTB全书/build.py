from pathlib import Path
import json,html,collections,re
D=Path('docs/playthrough-1215/FTB全书')
root=Path('src/main/resources/data/tnc')
def read(p):return json.loads(p.read_text('utf8'))
lang=read(Path('src/main/resources/assets/tnc/lang/zh_cn.json'))
labels=dict(stick='木棍',copper_ingot='铜锭',diamond='钻石',iron_ingot='铁锭',nether_star='下界之星',netherite_ingot='下界合金锭',blaze_rod='烈焰棒',shield='盾牌',water_bucket='水桶',ender_pearl='末影珍珠',golden_apple='金苹果',bow='弓',faith_essence='信仰精华',resonance_crystal='共鸣晶体',amber='琥珀',cooking_pot='烹饪锅',mythril_ingot='秘银锭')
def cn(k):
 a,b=k.split(':',1)
 return lang.get('item.'+a+'.'+b,lang.get('block.'+a+'.'+b,labels.get(b,b)))
recipes={}
for f in (root/'recipes').rglob('*.json'):
 v=read(f);r=v.get('result',{})
 if not isinstance(r,dict) or 'item' not in r:continue
 req=collections.Counter()
 def add(o,n=1):
  if isinstance(o,dict):req[o.get('item','#'+o.get('tag','?'))]+=o.get('count',1)*n
 for k,o in v.get('key',{}).items():add(o,''.join(v.get('pattern',[])).count(k))
 for o in v.get('ingredients',[]):add(o)
 if req:recipes.setdefault(r['item'],[]).append(' · '.join([v['type'].split(':')[-1]]+[cn(k)+' ×'+str(n) if ':' in k and not k.startswith('#') else k+' ×'+str(n) for k,n in req.items()]+([str(v['mana'])+' 魔力'] if 'mana'in v else [])))
rows=[]; counts=collections.Counter()
for line in (D/'routes.txt').read_text('utf8').splitlines():
 id,title,intro,main,opt,reward,links=line.split('|')
 if id=='启程':id='A'
 nodes=[]
 for lane,items in [('主',main),('旁',opt)]:
  for n,raw in enumerate(items.split(),1):
   tip=''
   if raw.startswith('!'):label=raw[1:];kind='事件设计';code='需对接记录或仅作说明'
   elif raw.startswith('@'):
    k=raw[1:];v=read(root/'commissions'/(k+'.json'));label=v['title'];kind='委托联动';code=k+' · '+v['target'];tip=v['story']+' '+v.get('goal','')+f" ｜ Lv.{v['level']} · {v['coins']}铜 · {v['xp']}经验。由委托结算。"
   elif raw.startswith('^'):
    t=int(raw[1]);label=['','冒险者法杖','精良法杖','王级法杖','传说法杖','神杖'][t];kind='任一元素';code='tnc:ftb_origin/wand_'+str(t);tip=f"冒险 Lv.{[0,1,10,25,50,85][t]} · 常规费用 {[0,30,250,1500,8000,50000][t]} 铜 · 等待 {[0,20,35,60,90,120][t]} 秒。木棍×4、铜锭×2"+['','。首次免单。','、同系材料×4','、同系材料×6、钻石×2','、同系材料×8、钻石×3、下界合金锭×1','、同系材料×10、钻石×4、下界合金锭×2、下界之星×1'][t]
   else:
    k,_,qty=raw.partition('*');code=k if ':' in k else 'tnc:'+k;label=cn(code)+(' ×'+qty if qty else '');kind='持有检查'
    tip=' 或 '.join(recipes.get(code,[])) or '核对正式服来源及 JEI。物品仅检查持有，未核来源前作旁线。'
   counts[kind]+=1
   nodes.append([lane+str(n),label,kind,code,tip])
 rows.append(dict(id=id,title=title,intro=intro,nodes=nodes,reward=reward,links=links.split()))
ids={p['id'] for p in rows}
assert all(set(p['links'])<=ids for p in rows)
print(len(rows),counts)
print([n[1] for p in rows for n in p['nodes'] if '_' in n[1]])
exec((D/'chart.py').read_text('utf8'))
exec((D/'flow.py').read_text('utf8'))
(D/'全书数据.json').write_text(json.dumps(rows,ensure_ascii=False,indent=1),'utf8')
(D/'全书总览.html').write_text((D/'layout.html').read_text('utf8').replace('FLOWJS',(D/'flow.js').read_text('utf8')).replace('DATASET',json.dumps(rows,ensure_ascii=False).replace('</','<\\/')),'utf8')


