from pathlib import Path
import sys,zipfile,base64
z=zipfile.ZipFile(next(Path(sys.argv[1],'mods').glob('beyonddim*.jar')))
p=Path('tools/leaf-panel.html');t=p.read_text(encoding='utf8')
for k in 'top_base top_slots bottom_slots mid_slots craft_slots player_inv leaf'.split():
 data=z.read('assets/beyonddimensions/textures/gui/'+k+'.png') if k!='leaf' else Path('questbook/dawn/tech/assets/tnc/textures/item/aurum/verdant_branch.png').read_bytes()
 t=t.replace('@'+k+'@','data:image/png;base64,'+base64.b64encode(data).decode())
p.with_name('leaf-local.html').write_text(t,encoding='utf8')
