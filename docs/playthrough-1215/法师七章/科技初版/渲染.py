from pathlib import Path
import subprocess
from PIL import Image
chrome=next((Path.home()/'.cache/puppeteer/chrome-headless-shell').rglob('chrome-headless-shell.exe'))
for s in sorted(Path.cwd().glob('*.svg')):
 out=s.with_suffix('.png')
 subprocess.run([str(chrome),'--disable-gpu','--disable-background-networking','--hide-scrollbars','--window-size=1920,1080','--default-background-color=00000000','--screenshot='+str(out),s.as_uri()],creationflags=subprocess.CREATE_NO_WINDOW,timeout=25,check=True,capture_output=True)
 im=Image.open(out);print(s.name,im.size,im.mode,im.getpixel((0,0)))
 if '审阅' in s.name:im.thumbnail((960,540));im.save(s.stem[:2]+'小样.png')
