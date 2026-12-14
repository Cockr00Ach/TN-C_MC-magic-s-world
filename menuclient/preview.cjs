// Render the same film + menu dissolve as the client for review outside Minecraft.
const fs=require('node:fs'),cp=require('node:child_process')
const film=fs.readFileSync('build/film/intro.bin')
let ptr=0,frames=[]
for (let i=0;i<180;i++) {
    const size=film.readUInt32BE(ptr)
    frames.push(film.subarray(ptr+4,ptr+4+size))
    ptr+=size+4
}
if(ptr!==film.length) throw Error('Bad stream')
const pixels=require('node:zlib').inflateSync(fs.readFileSync('build/frames/origin.bin'))
const size=1280*720*4
for(let i=size;i<pixels.length;i++)pixels[i]^=pixels[i-size]
const menu='build/preview-menu.mkv'
const labels=['Minecraft 1.20.1','Forge 47.4.22','TN-C 1.0.0'].map((s,i)=>
    "drawtext=fontfile='C\\:/Windows/Fonts/consola.ttf':fontsize=16:x=18:y="+(655+i*21)+":fontcolor="+(i===2?'0xfff5cf':'0xe0e8fd')+":text='"+s+"'").join(',')
cp.execFileSync('ffmpeg',['-v','error','-y','-f','rawvideo','-pix_fmt','rgba','-s','1280x720','-r','10','-i','-','-vf',
    'drawbox=x=0:y=646:w=170:h=74:color=0x0c1426:t=fill,drawbox=x=0:y=646:w=170:h=1:color=0xbda577:t=fill,'+labels,
    '-c:v','ffv1',menu],{input:pixels})
try {
    cp.execFileSync('ffmpeg',['-v','error','-y','-f','mjpeg','-r','30','-i','-','-stream_loop','2','-i',menu,
        '-i','src/main/resources/assets/tncmenu/sounds/opening.ogg','-filter_complex',
        "[0:v]format=yuv420p,settb=1/30,tpad=stop_mode=clone:stop_duration=2[a];[1:v]fps=30,format=yuv420p,settb=1/30[b];[a][b]blend=all_expr='A+(B-A)*pow(clip((T-5.12)/0.88,0,1),2)*(3-2*clip((T-5.12)/0.88,0,1))'[v]",
        '-map','[v]','-map','2:a','-af','apad','-t','8','-pix_fmt','yuv420p','-c:v','libx264','-crf','16','-preset','fast','-movflags','+faststart','-c:a','aac',process.argv[2]||'build/preview.mp4'],{input:Buffer.concat(frames)})
} finally {fs.unlinkSync(menu)}
