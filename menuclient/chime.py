"""Synthesize the book's six-second stereo cue, with no sampled music."""
import numpy as np
import subprocess
from pathlib import Path
sr=44100
t=np.arange(sr*6)/sr
mix=np.zeros((len(t),2))
rng=np.random.default_rng(781)
def add(x,pan=0):
    mix[:] += x[:,None]*np.sqrt([1-pan,1+pan])
def bell(at,f,amp,pan=0):
    u=np.maximum(t-at,0)
    x=0
    for harmonic,gain in [(1,1),(2.003,.36),(3.02,.115),(5.42,.058)]:
        x+=np.sin(u*2*np.pi*f*harmonic)*gain*np.exp(-u*harmonic*1.72)
    add(x*amp*(1-np.exp(-u*150)),pan)
for f in [73.416,110,146.83,220,293.66]:
    add(.064*np.sin(2*np.pi*t*f+.24*np.sin(4*t))*np.sin(np.pi*t/6)**1.4)
for k,f in enumerate([587.33,739.99,880,1108.73,1174.66,1479.98,1760]):
    bell(2.53+.158*k,f,.125,np.sin(2*np.pi*k/7)*.72)
bell(.34,440,.114)
bell(.73,659.26,.08,.34)
for k in range(17):
    noise=rng.normal(size=len(t))
    noise=np.convolve(noise,np.ones(10)/10,mode='same')
    add(.095*noise*np.exp(-((t-1.21-k*.09)/.076)**2),.6-.074*k)
for k,f in enumerate([146.83,220,293.66,440,554.36,880,1174.66]):
    bell(4.92+k*.025,f,.14,-.5+k*.15)
add(.115*np.sin(2*np.pi*(42*t+1.2*t*t))*np.exp(-((t-4.98)/.39)**2))
add(.15*np.convolve(rng.normal(size=len(t)),np.ones(34)/34,mode='same')*np.exp(-((t-4.86)/.48)**2))
for delay in [.112,.203,.31]:
    k=int(sr*delay)
    mix[k:]+=.2*mix[:-k,::-1]
mix*=np.clip((6-t)*2,0,1)[:,None]
out=Path('src/main/resources/assets/tncmenu/sounds')
out.mkdir(parents=True,exist_ok=True)
subprocess.run(['ffmpeg','-y','-v','error','-f','f32le','-ar',str(sr),'-ac','2','-i','-','-c:a','libvorbis','-q:a','5',str(out/'opening.ogg')],input=(mix*.78/np.max(abs(mix))).astype('f4').tobytes(),check=True)
