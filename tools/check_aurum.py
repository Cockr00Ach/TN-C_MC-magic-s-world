import sys,zipfile,json,re
from pathlib import Path as P
from PIL import Image
sys.path.insert(0,'tools')
from aurum import A,D,ids
g=P(sys.argv[1]);z=zipfile.ZipFile(g/'mods/tnc-1.0.0.jar')
files={};t=json.loads(z.read('assets/tnc/lang/zh_cn.json'));rows=['序号,物品ID,物品名,分类']
for i,n in enumerate(ids,1):
 key='assets/tnc/models/item/'+n+'.json'
 old=json.loads(z.read(key))
 now=json.loads((D/f'models/item/{n}.json').read_bytes())
 base=json.loads((D/f'models/item/aurum_held/{n}.json').read_bytes())
 if 'overrides' in now:base['overrides']=now['overrides']
 assert base==old,n
 assert now['perspectives']['gui']['textures']['layer0']=='tnc:item/aurum/'+n
 png=D/f'textures/item/aurum/{n}.png'
 img=Image.open(png);assert img.size==(64,64) and img.mode=='RGBA'
 if img.tobytes() in files:print('duplicate',n,files[img.tobytes()])
 files[img.tobytes()]=n
 rows.append(f"{i},tnc:{n},"+t.get('item.tnc.'+n,t.get('block.tnc.'+n,n))+','+('设备' if i<=51 else '兼容旧件' if 68<=i<=77 else '钱币' if 78<=i<=80 else '液位' if 81<=i<=88 else '工坊及材料'))
print('images',len(files))
P('questbook/dawn/icons.csv').write_text('\n'.join(rows),'utf-8-sig')
