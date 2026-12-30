from pathlib import Path
import re,json,nbtlib
from collections import Counter

BASE=Path('D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions')
PACKS=[
 ('愚者',BASE/'愚者'),
 ('落幕曲 1.6.4',BASE/'Closing Song1.6.4'),
 ('香草纪元 2.6.0',Path('D:/龙之冒险/PCL/香草纪元：食旅纪行 Release2.6.0/overrides')),
]
def normalize(s):
 # FTB's writer omits separators on newlines, and permits comments.
 strings=r'"(?:[^"\\]|\\.)*"|\'(?:[^\'\\]|\\.)*\''
 token=re.compile(strings+r'|(?P<comment>//[^\n]*|#[^\n]*|/\*[\s\S]*?\*/)|\r?\n[\t ]*|[{}\[\],:;]|[^\s{}\[\],:;]+')
 source=[];last='';newline=False
 for m in token.finditer(s):
  value=m[0]
  if m['comment']:continue
  if value.startswith(('\r','\n')):
   newline=True
   continue
  if newline and last and last[-1] not in '[{,:;' and value[0] not in '}],':
   source.append(',')
  if value.startswith(('"', "'")):
   value=re.sub(r'\\(?:[\\nrt])',lambda m: {'n':'\n','r':'\r','t':'\t'}.get(m[0][1],m[0]),value)
  source.append(value)
  last=value;newline=False
 return re.sub(r'\[ ([BIL]) ;',r'[\1;', ' '.join(source))
def read(path):
 raw=path.read_text('utf-8-sig')
 return nbtlib.parse_nbt(normalize(raw))
def unpack(n):
 if isinstance(n,dict):return {str(k):unpack(v) for k,v in n.items()}
 if isinstance(n,list):return [unpack(x) for x in n]
 if hasattr(n,'unpack'):
  value=n.unpack()
  return value.tolist() if hasattr(value,'tolist') else value
 return n
def build():
 packs=[]
 for name,root in PACKS:
  questdir=root/'config/ftbquests/quests'
  pack={'name':name,'source':str(questdir),'errors':[],'chapters':[],'rewardTables':{}}
  groups={str(x['id']):[k,str(x.get('title',''))] for k,x in enumerate(read(questdir/'chapter_groups.snbt')['chapter_groups'])}
  for dir,key in [('chapters','chapters'),('reward_tables','rewardTables')]:
   for f in sorted((questdir/dir).glob('*.snbt')):
    try:obj=unpack(read(f))
    except Exception as e:
     pack['errors'].append(dict(file=str(f.relative_to(questdir)),error=str(e)))
     continue
    obj['file']=f.name
    if key=='chapters':
     for q in obj.get('quests',[]):
      for r in q.get('rewards',[]):
       value=r.get('table_id')
       if isinstance(value,int):
        r['table_id']=f'{value & ((1 << 64)-1):016X}'
    if key=='chapters':
     order,group=groups.get(str(obj.get('group','')),(1000,'未分组'))
     obj['groupName']=group
     obj['groupOrder']=order
     pack[key].append(obj)
    else:pack[key][str(obj.get('id',f.stem))]=obj
  pack['chapters'].sort(key=lambda c:(c['groupOrder'],c.get('order_index',0),c.get('title','')))
  print(name,len(pack['chapters']),sum(len(c.get('quests',[])) for c in pack['chapters']),len(pack['rewardTables']),len(pack['errors']))
  for e in pack['errors'][:5]:print(e['file'],e['error'][:160])
  packs.append(pack)
 return packs
if __name__=='__main__':
 data=build()
 encoded=json.dumps(data,ensure_ascii=False,separators=(',',':')).replace('</','<\\/')
 Path('三包任务数据.json').write_text(encoded,'utf8')
 template=Path('任务对照模板.html').read_text('utf-8-sig')
 Path('三包FTB完整任务对照.html').write_text(template.replace('DATASET',encoded),'utf8')
