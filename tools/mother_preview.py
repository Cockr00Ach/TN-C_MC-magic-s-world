from pathlib import Path
s=Path('tools/root_preview.py').read_text().split("(O/'roots.html')")[0]
s=s[:s.index("names=")]+"""names=['mother_case']
for k in names:
"""+s[s.index(' m=json.loads'):]
s=s.replace('models/block','models/item').replace('(i%3-1)*40,i<3?17:-18','0,0').replace('setScalar(1.38)','setScalar(3.85)').replace('((i%3+.5)*100/3)','50').replace('i<3?46:95','91').replace('生根的工坊 · 第二阶段','生根的工坊 · 母株保种匣').replace('裂颚粉碎机','母株保种匣')
s=s[:s.index('let jaw=')]+s[s.index('rx=.29'):]
s=s[:s.index(' const time=')]+s[s.index(' draw();request'):]
s=s.replace("document.querySelector('header').append(button)","").replace('点击暂停动作','拖动查看锁扣')
s=s.replace('ry=-.47','ry=2.67').replace('点击暂停动作','物品校样')
exec(s)
(O/'mother.html').write_text(doc,encoding='utf8')
