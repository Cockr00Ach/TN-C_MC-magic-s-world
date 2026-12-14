const fs=require('node:fs'),cp=require('node:child_process')
const film=fs.readFileSync('build/film/intro.bin')
let ptr=0,frames=[]
for (let i=0;i<180;i++) {
    const size=film.readUInt32BE(ptr)
    frames.push(film.subarray(ptr+4,ptr+4+size))
    ptr+=size+4
}
if(ptr!==film.length) throw Error('Bad stream')
const labels="drawtext=fontfile='C\\:/Windows/Fonts/consola.ttf':box=1:boxcolor=0x143472@0.71:boxborderw=9:fontsize=25:x=42:y=1380:shadowx=2:shadowy=2:shadowcolor=black:fontcolor=0xfffcf1:text='Minecraft 1.20.1    /    Forge 47.4.22    /    TN-C 1.0.0'"
const menu=process.argv[3]||'build/menu.png'
function ffmpeg(args,input) {
    cp.execFileSync('ffmpeg',['-v','error','-y',...args],{input})
}
ffmpeg(['-i','art/realm.png','-i','art/rows.png','-i','art/title.png','-i','art/elements.png','-filter_complex',
    '[0]scale=2560:1440:flags=lanczos,setsar=1[bg];[1]crop=1152:720:0:0,scale=768:480:flags=lanczos[rows];[2]scale=860:430:flags=lanczos[title];[bg][title]overlay=850:108:format=rgb[main];[3]crop=1120:160:0:0,scale=560:80:flags=lanczos[marks];[main][marks]overlay=1000:570:format=rgb[framed];[framed][rows]overlay=896:688:format=rgb,'+labels,
    '-frames:v','1',menu])
if (process.argv[2]==='--still') process.exit(0)
ffmpeg(['-f','mjpeg','-r','30','-i','-','-loop','1','-framerate','30','-i',menu,
    '-i','src/main/resources/assets/tncmenu/sounds/opening.ogg','-filter_complex',
    "[0:v]format=yuv420p,setsar=1,settb=1/30,tpad=stop_mode=clone:stop_duration=2[a];[1:v]scale=1920:1080,format=yuv420p,setsar=1,settb=1/30[b];[a][b]blend=all_expr='A+(B-A)*pow(clip((T-5.12)/0.88,0,1),2)*(3-2*clip((T-5.12)/0.88,0,1))'[v]",
    '-map','[v]','-map','2:a','-af','apad','-t','8','-pix_fmt','yuv420p','-c:v','libx264','-crf','16','-preset','fast','-movflags','+faststart','-c:a','aac',process.argv[2]||'build/preview.mp4'],Buffer.concat(frames))
