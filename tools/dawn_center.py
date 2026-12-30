from pathlib import Path
import sys,re,json,nbtlib,itertools,math
src=Path(sys.argv[1]);dst=Path('questbook/dawn/om_review_welcome.snbt')
raw=src.read_text('utf8')
def parse(s):return nbtlib.parse_nbt(re.sub(r'(?<=[}\]"ebdLf0-9])\n(?=\s*[^}\]\s])',',\n',s))
before=parse(raw)
assert len(before['quests'])==15
def entry(title,icon,desc,x,y,old=None,number=0):
 global raw
 if old:
  block=next(m.group() for m in re.finditer(r'(?ms)^\t\t\{\n.*?^\t\t\}',raw) if old in m.group())
  uid=old
  tasks=block[block.index('\t\t\ttasks:'):block.index('\t\t\ttitle:')]
 else:
  uid=f'0D0B0000000000{number:02X}'
  tasks=f'''			tasks: [{{
				id: "0D0B0000000000{number+1:02X}"
				type: "checkmark"
			}}]
'''
 text=f'''		{{
			description: {json.dumps(desc,ensure_ascii=False)}
			entity_vis_size: 1.0f
			icon: "{icon}"
			id: "{uid}"
			shape: "diamond"
			size: 1.5d
{tasks}			title: "{title}"
			x: {x}d
			y: {y}d
		}}'''
 if old:raw=raw.replace(block,text)
 else:raw=raw.replace('\n\t]\n\ttitle:', '\n'+text+'\n\t]\n\ttitle:')
entry('酒馆里的委托','tnc:commission_board',['到云溪酒馆找艾琳登记，柜台旁的木板上钉着今天的委托。','挑一张看看报酬和骷髅标记。初次出门，先试试 E 级讨伐。','','&6安家以后&r，用六块深色橡木板夹住一排三张纸，家里也能挂一块委托栏。'],-1.4,0.65,'098FB1F08CD68175')
entry('个人资料 · J','tnc:dungeon_handbook',['按 &6J&r 打开 Whisper，翻到个人资料，看看自己的冒险等级、声望和职称。','','准备晋升前，先查下一阶还缺什么。已经接下的差事，可以去「委托」页回看。'],1.4,0.65,number=16)
entry('整理行囊','sophisticatedbackpacks:gold_backpack',['按 &6E&r 打开生存物品栏，点上方的「行囊」。钱袋里能存入钱币，也能按铜、银、金取出。','','出远门前，备一只&6旅途食物袋&r。它有五格，正好把口粮和战利品分开。'],-1.4,3.55,'0B98B2BCEAEA0B00')
entry('帽子与衣服','tnc:divine_outfit_5',['挑选本地护具时，记住两件就够了。','','&6帽子&r 戴在头部。','&6衣服&r 是一整套身甲，穿在胸甲位。','','制装时选好这两件就能出发，毋须另做配套的护腿和靴子。'],1.4,3.55,number=18)
raw=raw.replace('\t\t\tid: "0EBD7FA2676183AD"','\t\t\thide_dependency_lines: true\n\t\t\tid: "0EBD7FA2676183AD"')
doc=parse(raw)
a,b=[{str(q['id']):q for q in t['quests']} for t in [before,doc]]
assert len(b)==17 and a.keys()<=b.keys()
for k,q in a.items():
 assert q['tasks']==b[k]['tasks'] and q.get('rewards')==b[k].get('rewards')
 if k not in ['0B98B2BCEAEA0B00','098FB1F08CD68175','0EBD7FA2676183AD']:assert q==b[k]
for q in b.values():assert not q.get('dependencies') or q.get('hide_dependency_lines')
for x,y in itertools.combinations(b.values(),2):assert math.hypot(x['x']-y['x'],x['y']-y['y'])>(x['size']+y['size'])/2
for p in src.parent.glob('*.snbt'):
 assert '0D0B00000000001' not in p.read_text('utf8')
dst.write_text(raw,'utf8')
print(dst,len(b),'OK')
