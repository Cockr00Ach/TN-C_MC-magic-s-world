const fs=require('node:fs'),cp=require('node:child_process')
const film=fs.readFileSync('build/film/intro.bin')
let ptr=0,frames=[]
for (let i=0;i<180;i++) {
    const size=film.readUInt32BE(ptr)
    frames.push(film.subarray(ptr+4,ptr+4+size))
    ptr+=size+4
}
if(ptr!==film.length) throw Error('Bad stream')
const labels=['Minecraft 1.20.1','Forge 47.4.22','TN-C 1.0.0'].map((s,i)=>
    "drawtext=fontfile='C\\:/Windows/Fonts/consola.ttf':fontsize=32:x=36:y="+(1310+i*42)+":fontcolor="+(i===2?'0xfff5cf':'0xe0e8fd')+":text='"+s+"'").join(',')
const menu=process.argv[3]||'build/menu.png'
function ffmpeg(args,input) {
    cp.execFileSync('ffmpeg',['-v','error','-y',...args],{input})
}
ffmpeg(['-i','art/realm.png','-i','art/rows.png','-filter_complex',
    '[0]scale=2560:1440:flags=lanczos,setsar=1[bg];[1]crop=1152:720:0:0,scale=768:480:flags=lanczos[rows];[bg][rows]overlay=896:688:format=rgb,drawbox=x=0:y=1292:w=340:h=148:color=0x0c1426@0.82:t=fill,drawbox=x=0:y=1292:w=340:h=2:color=0xbda577:t=fill,'+labels,
    '-frames:v','1',menu])
ffmpeg(['-f','mjpeg','-r','30','-i','-','-loop','1','-framerate','30','-i',menu,
    '-i','src/main/resources/assets/tncmenu/sounds/opening.ogg','-filter_complex',
    "[0:v]format=yuv420p,setsar=1,settb=1/30,tpad=stop_mode=clone:stop_duration=2[a];[1:v]scale=1920:1080,format=yuv420p,setsar=1,settb=1/30[b];[a][b]blend=all_expr='A+(B-A)*pow(clip((T-5.12)/0.88,0,1),2)*(3-2*clip((T-5.12)/0.88,0,1))'[v]",
    '-map','[v]','-map','2:a','-af','apad','-t','8','-pix_fmt','yuv420p','-c:v','libx264','-crf','16','-preset','fast','-movflags','+faststart','-c:a','aac',process.argv[2]||'build/preview.mp4'],Buffer.concat(frames))

